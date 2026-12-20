package com.tylermessick.shinobipath.move.jutsu;

import com.tylermessick.shinobipath.entity.SpellFx;
import com.tylermessick.shinobipath.move.Ctx;
import com.tylermessick.shinobipath.move.Fx;
import com.tylermessick.shinobipath.move.MoveExecutor;
import com.tylermessick.shinobipath.move.SpellKit;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Water Prison: the target is sealed in a sphere of water for as long as the caster holds the cast and keeps a hand
 * in it (the caster cannot walk away). It cannot move and slowly drowns. Params: range, radius, damage, hit_every_t,
 * max_t.
 */
public final class PrisonExec implements MoveExecutor {
    private LivingEntity target;
    private SpellFx fx;
    private Vec3 hold;
    private int maxT;

    @Override
    public void start(Ctx ctx) {}

    @Override
    public boolean tick(Ctx ctx) {
        int t = ctx.activeTicks() - ctx.contactTick();
        if (t < 0) return true;
        LivingEntity c = ctx.caster();
        if (target == null) {
            target = SpellKit.pick(ctx, SpellKit.look(ctx), ctx.f("range", 8), 20);
            if (target == null) {
                ctx.fx("water_burst").at(c.getEyePosition().add(SpellKit.look(ctx).scale(2))).size(1f).life(16).spawn();
                return false;
            }
            maxT = Cc.scale(ctx, target, Math.round(ctx.tiered("max_t")));
            hold = target.position();
            fx = ctx.fx("water_prison").follow(target).size(Math.max(ctx.f("radius", 1.2f), target.getBbHeight() * 0.65f)).life(0).spawn();
            ctx.sound("impact", target.position(), 1.3f, 0.7f);
        }
        boolean broken = !target.isAlive() || c.distanceTo(target) > ctx.f("range", 8) + 3 || t > maxT || (ctx.released() && t > 4);
        if (broken) {
            ctx.fx("water_burst").at(target.position().add(0, target.getBbHeight() * 0.5, 0)).size(1.6f).life(20).spawn();
            ctx.sound("impact", target.position(), 1f, 1.1f);
            return false;
        }
        Fx.root(target, 3);
        Fx.root(c, 3);
        Fx.teleport(target, hold);
        target.setAirSupply(Math.max(-10, target.getAirSupply() - 8));
        target.clearFire();
        if (t % ctx.i("hit_every_t", 20) == 0) ctx.hit(target, ctx.tiered("damage"));
        return true;
    }

    @Override
    public void stop(Ctx ctx, StopReason reason) {
        if (fx != null) fx.discard();
    }
}
