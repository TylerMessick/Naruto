package com.tylermessick.shinobipath.move.jutsu;

import com.tylermessick.shinobipath.entity.SpellFx;
import com.tylermessick.shinobipath.move.Clones;
import com.tylermessick.shinobipath.move.Ctx;
import com.tylermessick.shinobipath.move.Fx;
import com.tylermessick.shinobipath.move.MoveExecutor;
import com.tylermessick.shinobipath.move.SpellKit;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Fire breathed out. "stream" (Dragon Flame): a channelled jet that follows the caster's aim, stops at walls and
 * burns what it touches every few ticks. "sea" (Great Fire Annihilation, Majestic Destroyer Flame): a wall of fire
 * that rolls out from the caster across a widening area and burns everything the front passes.
 * Params: shape, length, width, damage, hit_every_t, max_t, ignite, burn_t, giant.
 */
public final class BreathExec implements MoveExecutor {
    private SpellFx fx;
    private Vec3 origin, dir;
    private float length, width;

    @Override
    public void start(Ctx ctx) {
        length = ctx.tiered("length") * ctx.range();
        width = ctx.tiered("width");
    }

    @Override
    public boolean tick(Ctx ctx) {
        int t = ctx.activeTicks() - ctx.contactTick();
        if (t < 0) return true;
        return "stream".equals(ctx.s("shape")) ? stream(ctx, t) : sea(ctx, t);
    }

    private boolean stream(Ctx ctx, int t) {
        if (t > 0 && (ctx.released() || t > ctx.i("max_t", 100))) return false;
        Vec3 look = SpellKit.look(ctx);
        Vec3 from = Origins.mouth(ctx.caster(), look);
        float reach = Math.min(length, length * (t + 1) / 6f);
        BlockHitResult bh = SpellKit.clip(ctx.level(), from, from.add(look.scale(reach)), ctx.caster());
        if (bh != null) reach = (float) from.distanceTo(bh.getLocation());
        Vec3 wall = WaterWallExec.blocks(ctx.caster(), from, from.add(look.scale(reach)));
        if (wall != null) {
            reach = (float) from.distanceTo(wall);
            if (t % 4 == 0) ctx.fx("steam").at(wall).size(1.2f).life(20).spawn();
        }
        if (fx == null || fx.isRemoved()) {
            fx = ctx.fx("flame_stream").follow(ctx.caster()).size(width).len(reach).life(0).spawn();
            ctx.onCleanup(fx::discard);
        }
        fx.setDir(look);
        fx.setLen(reach);
        if (t % ctx.i("hit_every_t", 4) == 0) {
            float dmg = ctx.tiered("damage");
            for (LivingEntity e : Fx.line(ctx.level(), from, from.add(look.scale(reach)), width * 0.6, ctx.caster())) {
                if (Clones.sameSide(ctx.caster(), e)) continue;
                ctx.hit(e, dmg);
                e.igniteForTicks(ctx.i("burn_t", 60));
                SpellKit.shove(e, look.scale(0.25).add(0, 0.05, 0));
            }
        }
        if (bh != null && t % 10 == 0 && ctx.i("ignite") > 0) Blast.ignite(ctx, bh.getLocation(), 1.6f, 120);
        if (bh != null && t % 20 == 0) Blast.decal(ctx, "scorch", bh.getLocation(), 1.4f, 240);
        if (t % 8 == 0) ctx.sound("travel", from, 0.8f, 0.9f);
        return true;
    }

    private boolean sea(Ctx ctx, int t) {
        int max = ctx.i("max_t", 50);
        if (fx == null) {
            dir = Fx.flat(SpellKit.look(ctx));
            origin = ctx.caster().position().add(dir.scale(1.2));
            fx = ctx.fx("flame_sea").at(origin).dir(dir).size(width).len(length).life(max + 50).style(ctx.i("giant")).spawn();
            ctx.sound("travel", origin, 2f, 0.6f);
            Feel.shake(ctx.level(), origin, ctx.i("giant") > 0 ? 1.4f : 0.8f, length + 8);
        }
        if (t > max) return false;
        float grow = Math.min(1f, t / (max * 0.55f));
        float front = length * grow;
        if (t % ctx.i("hit_every_t", 5) == 0) {
            float dmg = ctx.tiered("damage");
            Vec3 right = dir.cross(new Vec3(0, 1, 0)).normalize();
            for (LivingEntity e : ctx.around(origin.add(dir.scale(front * 0.5)), front * 0.5 + width)) {
                if (Clones.sameSide(ctx.caster(), e)) continue;
                Vec3 rel = e.position().subtract(origin);
                double along = rel.dot(dir), side = Math.abs(rel.dot(right));
                if (along < -0.5 || along > front + 0.5) continue;
                double half = width * 0.5 * (0.35 + 0.65 * Math.min(1, along / Math.max(1, length * 0.6)));
                if (side > half + 0.5) continue;
                ctx.hit(e, dmg);
                e.igniteForTicks(ctx.i("burn_t", 100));
                SpellKit.shove(e, dir.scale(0.35).add(0, 0.08, 0));
            }
        }
        if (ctx.i("ignite") > 0 && t % 6 == 0 && grow < 1f) {
            Vec3 right = dir.cross(new Vec3(0, 1, 0)).normalize();
            double half = width * 0.5 * (0.35 + 0.65 * Math.min(1, front / Math.max(1, length * 0.6)));
            for (int k = -2; k <= 2; k++) Blast.ignite(ctx, origin.add(dir.scale(front)).add(right.scale(half * k / 2.5)), 1.2f, 200);
        }
        if (t % 6 == 0) ctx.sound("travel", origin.add(dir.scale(front)), 1.4f, 0.7f);
        return true;
    }

    @Override
    public void stop(Ctx ctx, StopReason reason) {
        if (fx != null && "stream".equals(ctx.s("shape"))) fx.discard();
    }
}
