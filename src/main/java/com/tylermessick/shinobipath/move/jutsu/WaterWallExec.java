package com.tylermessick.shinobipath.move.jutsu;

import com.tylermessick.shinobipath.move.Clones;
import com.tylermessick.shinobipath.move.Ctx;
import com.tylermessick.shinobipath.move.MoveExecutor;
import com.tylermessick.shinobipath.move.SpellKit;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Water Wall: a spiral of water rises around the caster. Jutsu projectiles and arrows that reach it burst on it, fire
 * streams stop at it, and creatures pressing against it are pushed back. Params: radius, height, life_t, knock.
 */
public final class WaterWallExec implements MoveExecutor {
    /** Live walls, for fire streams to stop against. */
    public record Wall(LivingEntity owner, float radius, float height, long until) {
        public Vec3 center() { return owner.position(); }
    }

    public static final List<Wall> WALLS = new ArrayList<>();
    private Wall wall;

    @Override
    public void start(Ctx ctx) {}

    @Override
    public boolean tick(Ctx ctx) {
        int t = ctx.activeTicks() - ctx.contactTick();
        if (t < 0) return true;
        LivingEntity c = ctx.caster();
        float r = ctx.tiered("radius"), h = ctx.f("height", 4);
        int life = Math.round(ctx.tiered("life_t"));
        if (wall == null) {
            wall = new Wall(c, r, h, ctx.level().getGameTime() + life);
            WALLS.add(wall);
            ctx.fx("water_wall").follow(c).size(r).len(h).life(life + 10).spawn();
            ctx.sound("travel", c.position(), 1.5f, 0.8f);
            c.clearFire();
        }
        Vec3 at = c.position();
        for (Proj p : new ArrayList<>(Proj.LIVE)) {
            if (p.ctx.caster() == c) continue;
            if (p.pos.distanceTo(at.add(0, h * 0.5, 0)) < r + 1.0) p.burstNow();
        }
        for (Projectile pr : ctx.level().getEntitiesOfClass(Projectile.class, new AABB(at, at).inflate(r + 1, h, r + 1))) {
            if (pr.getOwner() == c) continue;
            if (Math.abs(pr.position().subtract(at).horizontalDistance() - r) < 1.2) pr.setDeltaMovement(pr.getDeltaMovement().scale(-0.2));
        }
        for (LivingEntity e : ctx.around(at, r + 1.0)) {
            if (Clones.sameSide(c, e)) continue;
            Vec3 out = e.position().subtract(at).multiply(1, 0, 1);
            if (out.length() < r + 0.8 && out.length() > r - 1.2 && out.lengthSqr() > 1e-4) {
                SpellKit.shove(e, out.normalize().scale(ctx.f("knock", 1f)).add(0, 0.2, 0));
                e.clearFire();
            }
        }
        if (t % 5 == 0) Blast.douse(ctx, at, r + 0.5f);
        if (t >= life) {
            WALLS.remove(wall);
            return false;
        }
        return true;
    }

    @Override
    public void stop(Ctx ctx, StopReason reason) {
        if (wall != null) WALLS.remove(wall);
    }

    /** Where a segment from {@code a} to {@code b} first meets a wall not owned by {@code by}, or null. */
    public static Vec3 blocks(LivingEntity by, Vec3 a, Vec3 b) {
        long now = by.level().getGameTime();
        WALLS.removeIf(w -> w.until() < now || !w.owner().isAlive());
        Vec3 best = null;
        double bestD = Double.MAX_VALUE;
        for (Wall w : WALLS) {
            if (w.owner() == by) continue;
            Vec3 c = w.center();
            Vec3 d = b.subtract(a);
            int n = Math.max(2, (int) (d.length() * 3));
            for (int i = 0; i <= n; i++) {
                Vec3 p = a.add(d.scale(i / (double) n));
                if (p.y < c.y - 0.5 || p.y > c.y + w.height()) continue;
                if (p.subtract(c).horizontalDistance() <= w.radius() + 0.3) {
                    double dist = a.distanceTo(p);
                    if (dist < bestD) { bestD = dist; best = p; }
                    break;
                }
            }
        }
        return best;
    }
}
