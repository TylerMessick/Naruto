package com.tylermessick.shinobipath.move.jutsu;

import com.tylermessick.shinobipath.move.Clones;
import com.tylermessick.shinobipath.move.Ctx;
import com.tylermessick.shinobipath.move.Fx;
import com.tylermessick.shinobipath.move.MoveExecutor;
import com.tylermessick.shinobipath.move.SpellKit;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Mind Transfer. "disturb" (Mind Disturbance): a pulse of the caster's mind scrambles the target. A mob turns on the
 * nearest other creature; a player reels. "transfer" (toggle): the caster's mind enters the mob under the crosshair.
 * The view moves into it and the caster steers it and attacks with it, while the caster's own body lies still and
 * defenceless. "switch" (Mind Clone Switch): several minds at once, all turned on each other.
 * Params: range, confuse_t, max_t, player_t, targets, turn_t.
 */
public final class MindExec implements MoveExecutor {
    /** caster -> the mob it is driving */
    static final Map<UUID, Mob> DRIVING = new ConcurrentHashMap<>();

    private final String mode;
    private Mob host;

    public MindExec(String mode) {
        this.mode = mode;
    }

    @Override
    public void start(Ctx ctx) {}

    @Override
    public boolean tick(Ctx ctx) {
        LivingEntity c = ctx.caster();
        int t = ctx.activeTicks() - ctx.contactTick();
        if (t < 0) return true;
        switch (mode) {
            case "disturb" -> {
                if (t > 0) return false;
                LivingEntity e = SpellKit.pick(ctx, SpellKit.look(ctx), ctx.f("range", 16), 12);
                if (e == null) return false;
                ctx.fx("mind_wave").at(c.getEyePosition()).target(e.getEyePosition()).size(0.5f).life(14).spawn();
                ctx.fx("mind_mark").follow(e).size(e.getBbHeight()).life(Math.round(ctx.tiered("confuse_t"))).spawn();
                confuse(ctx, e, Math.round(ctx.tiered("confuse_t")));
                return false;
            }
            case "switch" -> {
                if (t > 0) return false;
                List<LivingEntity> cone = Fx.cone(ctx.level(), c.getEyePosition(), SpellKit.look(ctx), 50, ctx.f("range", 18), c);
                List<Mob> mobs = cone.stream().filter(e -> e instanceof Mob && !Clones.sameSide(c, e)).map(e -> (Mob) e)
                        .limit(Math.round(ctx.tiered("targets"))).toList();
                for (int i = 0; i < mobs.size(); i++) {
                    Mob m = mobs.get(i);
                    ctx.fx("mind_wave").at(c.getEyePosition()).target(m.getEyePosition()).size(0.5f).life(14).spawn();
                    ctx.fx("mind_mark").follow(m).size(m.getBbHeight()).life(ctx.i("turn_t", 200)).spawn();
                    LivingEntity foe = mobs.size() > 1 ? mobs.get((i + 1) % mobs.size()) : nearestOther(m, c);
                    if (foe != null) m.setTarget(foe);
                    int turn = ctx.i("turn_t", 200);
                    ctx.repeat(10, turn / 10, k -> {
                        if (m.isAlive() && m.getTarget() == c) m.setTarget(nearestOther(m, c));
                    });
                }
                return false;
            }
            default -> { // transfer
                if (host == null) {
                    LivingEntity e = SpellKit.pick(ctx, SpellKit.look(ctx), ctx.f("range", 20), 10);
                    if (e instanceof Player p) {
                        int pt = Cc.scale(ctx, p, ctx.i("player_t", 60));
                        p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, pt + 40, 0));
                        Fx.root(p, pt);
                        ctx.fx("mind_wave").at(c.getEyePosition()).target(e.getEyePosition()).size(0.5f).life(14).spawn();
                        return false;
                    }
                    if (!(e instanceof Mob m)) return false;
                    host = m;
                    ctx.fx("mind_wave").at(c.getEyePosition()).target(m.getEyePosition()).size(0.5f).life(14).spawn();
                    ctx.fx("mind_mark").follow(m).size(m.getBbHeight()).life(0).spawn();
                    m.setTarget(null);
                    if (c instanceof ServerPlayer sp) {
                        DRIVING.put(sp.getUUID(), m);
                        sp.setCamera(m);
                    }
                }
                if (!host.isAlive() || t > ctx.tiered("max_t") || !c.isAlive()) return false;
                Fx.root(c, 3);
                host.setYRot(c.getYRot());
                host.setYHeadRot(c.getYHeadRot());
                host.setXRot(c.getXRot());
                host.yBodyRot = c.getYRot();
                host.setTarget(null);
                return true;
            }
        }
    }

    static void confuse(Ctx ctx, LivingEntity e, int t) {
        if (e instanceof Player p) {
            int pt = Cc.scale(ctx, p, t);
            p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, pt + 20, 0));
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, pt, 1));
            return;
        }
        if (e instanceof Mob m) {
            LivingEntity foe = nearestOther(m, ctx.caster());
            if (foe != null) m.setTarget(foe);
            ctx.repeat(10, Math.max(1, t / 10), k -> {
                if (m.isAlive() && m.getTarget() == ctx.caster()) m.setTarget(nearestOther(m, ctx.caster()));
            });
        }
    }

    static LivingEntity nearestOther(Mob m, LivingEntity caster) {
        LivingEntity best = null;
        double bd = 400;
        for (LivingEntity e : m.level().getEntitiesOfClass(LivingEntity.class, m.getBoundingBox().inflate(16), x -> x != m && x != caster && x.isAlive())) {
            if (Clones.sameSide(caster, e)) continue;
            double d = e.distanceToSqr(m);
            if (d < bd) { bd = d; best = e; }
        }
        return best;
    }

    /** Steering from the client while its view is inside a host: strafe x, jump y, forward z, attack num. */
    public static void input(ServerPlayer p, float x, float y, float z, int attack) {
        Mob m = DRIVING.get(p.getUUID());
        if (m == null || !m.isAlive()) return;
        double yaw = Math.toRadians(p.getYRot());
        Vec3 fwd = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw)), right = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
        double speed = m.getAttributeValue(Attributes.MOVEMENT_SPEED) * 1.6;
        Vec3 mv = fwd.scale(z).add(right.scale(-x));
        if (mv.lengthSqr() > 1) mv = mv.normalize();
        Vec3 v = m.getDeltaMovement();
        m.setDeltaMovement(mv.x * speed, y > 0 && m.onGround() ? 0.45 : v.y, mv.z * speed);
        m.hurtMarked = true;
        if (attack != 0) {
            LivingEntity hit = Fx.lookTarget(m, p.getLookAngle(), 3.5);
            if (hit != null && hit != p) {
                m.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                m.doHurtTarget(hit);
            }
        }
    }

    @Override
    public void stop(Ctx ctx, StopReason reason) {
        if (ctx.caster() instanceof ServerPlayer sp) {
            DRIVING.remove(sp.getUUID());
            sp.setCamera(sp);
        }
        if (host != null && host.isAlive()) {
            host.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 60, 0));
            host.setTarget(null);
        }
    }
}
