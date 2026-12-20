package com.tylermessick.shinobipath.move.jutsu;

import com.tylermessick.shinobipath.entity.SpellFx;
import com.tylermessick.shinobipath.move.Ctx;
import com.tylermessick.shinobipath.move.Scheduler;
import com.tylermessick.shinobipath.move.SpellKit;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * A jutsu projectile driven by the scheduler, so the caster is free to act once it leaves the hand: a SpellFx shape
 * that moves each tick, steers toward a target when it homes, and stops on the first block or creature it touches
 * (or passes through creatures when it pierces). Live projectiles are listed in {@link #LIVE} so walls and gusts can
 * stop them.
 */
public final class Proj {
    public static final List<Proj> LIVE = new ArrayList<>();

    public final Ctx ctx;
    public final SpellFx fx;
    public Vec3 pos, vel;
    public float radius;
    public double range, travelled;
    public double home;
    @Nullable public Entity homing;
    public boolean pierce, groundHug, alive = true;
    public String element = "none";
    private final Set<Integer> hitIds = new HashSet<>();
    private Scheduler.Task task;
    /** Called on a creature the projectile touches (pierce: each once; otherwise it then bursts there). */
    public BiConsumer<Proj, LivingEntity> onEntity = (p, e) -> {};
    /** Called once where it bursts (block, creature or end of range). */
    public Consumer<Proj> onBurst = p -> {};
    /** Called every tick it flies. */
    public Consumer<Proj> onFly = p -> {};

    public Proj(Ctx ctx, SpellFx fx, Vec3 pos, Vec3 dir, double speed, float radius, double range) {
        this.ctx = ctx;
        this.fx = fx;
        this.pos = pos;
        this.vel = dir.normalize().scale(speed);
        this.radius = radius;
        this.range = range;
    }

    public Proj start() {
        LIVE.add(this);
        fx.setPos(pos);
        fx.setDir(vel);
        fx.setDeltaMovement(vel);
        int maxT = (int) Math.ceil(range / Math.max(0.05, vel.length())) + 40;
        task = ctx.repeat(1, maxT, i -> step());
        ctx.onCleanup(this::kill);
        return this;
    }

    public void kill() {
        if (!alive) return;
        alive = false;
        LIVE.remove(this);
        if (task != null) task.cancel();
        fx.discard();
    }

    /** Stops the projectile where it is and bursts it (a wall or a gust met it). */
    public void burstNow() {
        if (!alive) return;
        onBurst.accept(this);
        kill();
    }

    private void step() {
        if (!alive) return;
        if (fx.isRemoved() || ctx.caster().isRemoved()) { kill(); return; }
        double speed = vel.length();
        if (homing != null && homing.isAlive() && home > 0) {
            Vec3 want = homing.position().add(0, homing.getBbHeight() * 0.55, 0).subtract(pos);
            vel = SpellKit.steer(vel, want, home, speed);
        }
        Vec3 next = pos.add(vel);
        if (groundHug) {
            Vec3 g = SpellKit.ground(ctx.level(), next);
            next = new Vec3(next.x, g.y + radius * 0.6, next.z);
        }
        BlockHitResult bh = SpellKit.clip(ctx.level(), pos, next, ctx.caster());
        Vec3 end = bh != null ? bh.getLocation() : next;
        if (clash(end)) return;
        for (LivingEntity e : SpellKit.swept(ctx.level(), pos, end, radius, ctx.caster())) {
            if (!hitIds.add(e.getId())) continue;
            if (ownSide(e)) continue;
            onEntity.accept(this, e);
            if (!pierce) {
                pos = e.position().add(0, e.getBbHeight() * 0.5, 0);
                burstNow();
                return;
            }
        }
        travelled += pos.distanceTo(end);
        pos = end;
        fx.setPos(pos);
        fx.setDir(vel);
        fx.setDeltaMovement(vel);
        onFly.accept(this);
        if (bh != null && !groundHug) { pos = bh.getLocation().subtract(vel.normalize().scale(0.3)); burstNow(); return; }
        if (travelled >= range) burstNow();
    }

    /**
     * Jutsu clash (GDD: elemental advantage at the clash point): two big projectiles from opposing sides that meet in
     * the air. The element that beats the other breaks through and the loser bursts; an even match bursts both. A small
     * block mark shows at the clash point. Needles and bullets (radius under 0.5) fly past each other.
     */
    private boolean clash(Vec3 end) {
        if (radius < 0.5f) return false;
        for (Proj o : List.copyOf(LIVE)) {
            if (o == this || !o.alive || o.radius < 0.5f || o.ctx.level() != ctx.level()) continue;
            if (o.ctx.caster() == ctx.caster() || com.tylermessick.shinobipath.move.Clones.sameSide(ctx.caster(), o.ctx.caster())) continue;
            if (o.pos.distanceToSqr(end) > Math.pow(radius + o.radius + 0.4, 2)) continue;
            var a = com.tylermessick.shinobipath.core.Element.byName(element);
            var b = com.tylermessick.shinobipath.core.Element.byName(o.element);
            int r = a.against(b);
            Vec3 at = o.pos.add(end).scale(0.5);
            Proj win = r > 0 ? this : r < 0 ? o : null;
            (win != null ? win : this).ctx.fx("clash_mark").at(at.add(0, Math.max(radius, o.radius) + 0.6, 0)).size(1f).style(win != null ? 1 : 0).life(18).spawn();
            ctx.level().playSound(null, at.x, at.y, at.z, net.minecraft.sounds.SoundEvents.ANVIL_LAND, net.minecraft.sounds.SoundSource.PLAYERS, 0.7f, 1.4f);
            if (r > 0) { o.burstNow(); return false; }
            pos = end;
            if (r < 0) { burstNow(); return true; }
            o.burstNow();
            burstNow();
            return true;
        }
        return false;
    }

    private boolean ownSide(LivingEntity e) {
        return com.tylermessick.shinobipath.move.Clones.sameSide(ctx.caster(), e);
    }
}
