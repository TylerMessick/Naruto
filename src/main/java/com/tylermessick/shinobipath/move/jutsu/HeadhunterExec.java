package com.tylermessick.shinobipath.move.jutsu;

import com.tylermessick.shinobipath.move.Ctx;
import com.tylermessick.shinobipath.move.Fx;
import com.tylermessick.shinobipath.move.MoveExecutor;
import com.tylermessick.shinobipath.move.SpellKit;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Headhunter: the caster sinks into the ground (out of sight and untouchable), travels under the target, bursts up
 * beside it and drags it down into the earth up to the neck, where it is stuck for bury_t ticks.
 * Params: range, damage, bury_t, travel_t.
 */
public final class HeadhunterExec implements MoveExecutor {
    private LivingEntity target;
    private Vec3 start;
    private boolean emerged;

    @Override
    public void start(Ctx ctx) {
        target = SpellKit.pick(ctx, SpellKit.look(ctx), ctx.tiered("range") * ctx.range(), 20);
    }

    @Override
    public boolean tick(Ctx ctx) {
        LivingEntity c = ctx.caster();
        int t = ctx.activeTicks();
        int sink = ctx.contactTick(), travel = ctx.i("travel_t", 14);
        if (t == sink) {
            start = c.position();
            ctx.fx("burrow").at(SpellKit.ground(ctx.level(), start)).size(1.2f).life(20).spawn();
            ctx.sound("travel", start, 1.2f, 0.7f);
            if (target == null) return false;
            c.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, travel + 2, 0, false, false));
            c.setInvulnerable(true);
            ctx.fx("burrow_trail").at(SpellKit.ground(ctx.level(), start)).target(SpellKit.ground(ctx.level(), target.position())).size(0.8f).life(travel + 6).spawn();
        }
        if (t > sink && t < sink + travel && target != null) {
            Fx.root(c, 2);
            c.setDeltaMovement(Vec3.ZERO);
        }
        if (t == sink + travel && target != null && !emerged) {
            emerged = true;
            c.setInvulnerable(false);
            c.removeEffect(MobEffects.INVISIBILITY);
            if (target.isAlive()) {
                Vec3 side = target.position().subtract(start).multiply(1, 0, 1);
                side = side.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : side.normalize();
                Vec3 at = SpellKit.ground(ctx.level(), target.position().subtract(side.scale(1.4)));
                Fx.teleport(c, at);
                ctx.fx("burrow").at(at).size(1.4f).life(20).spawn();
                ctx.hit(target, ctx.tiered("damage"));
                int bury = Cc.scale(ctx, target, Math.round(ctx.tiered("bury_t")));
                if (bury > 0) {
                    Fx.root(target, bury);
                    target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, bury, 2, false, false));
                    ctx.fx("earth_mound").follow(target).size(target.getBbWidth()).len(target.getBbHeight()).life(bury).spawn();
                }
                ctx.sound("impact", target.position(), 1.4f, 0.7f);
                Feel.shake(ctx.level(), target.position(), 0.6f, 10);
            }
        }
        return t < sink + travel + 4;
    }

    @Override
    public void stop(Ctx ctx, StopReason reason) {
        ctx.caster().setInvulnerable(false);
    }
}
