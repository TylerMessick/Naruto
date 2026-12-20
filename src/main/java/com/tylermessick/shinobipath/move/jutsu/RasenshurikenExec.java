package com.tylermessick.shinobipath.move.jutsu;

import com.tylermessick.shinobipath.entity.SpellFx;
import com.tylermessick.shinobipath.move.Clones;
import com.tylermessick.shinobipath.move.Ctx;
import com.tylermessick.shinobipath.move.Hit;
import com.tylermessick.shinobipath.move.MoveExecutor;
import com.tylermessick.shinobipath.move.SpellKit;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Rasenshuriken: hold to spin it up over the raised hand (a Rasengan with four blades of wind), release to throw it.
 * Where it lands it bursts into a dome of cutting wind that shreds everything inside for dome_t ticks. Thrown below
 * Adept, the wind cuts the caster's own arm. Params: speed, damage, dome, dome_t, tick_damage, range, self_damage.
 */
public final class RasenshurikenExec implements MoveExecutor {
    private SpellFx held;
    private boolean thrown;

    @Override
    public void chargeTick(Ctx ctx) {
        if (held == null) {
            held = ctx.fx("rasenshuriken").follow(ctx.caster()).size(1.0f).style(1).life(0).spawn();
            ctx.onCleanup(held::discard);
        }
        held.setLen(ctx.charge());
        if (ctx.chargeTicks() % 8 == 1) ctx.sound("travel", ctx.caster().position().add(0, 2.2, 0), 0.8f, 1.6f);
    }

    @Override
    public void start(Ctx ctx) {
        if (held == null) chargeTick(ctx);
    }

    @Override
    public boolean tick(Ctx ctx) {
        if (thrown) return false;
        if (ctx.activeTicks() < ctx.contactTick()) return true;
        thrown = true;
        if (held != null) { held.discard(); held = null; }
        LivingEntity c = ctx.caster();
        Vec3 look = SpellKit.look(ctx);
        Vec3 from = c.getEyePosition().add(look.scale(1.2)).add(0, 0.2, 0);
        double range = ctx.f("range") * ctx.range();
        SpellFx fx = ctx.fx("rasenshuriken").at(from).size(1.0f).len(1f).life(0).spawn();
        Proj p = new Proj(ctx, fx, from, look, ctx.f("speed"), 1.0f, range);
        p.element = "wind";
        float dome = ctx.tiered("dome") * (0.7f + 0.3f * ctx.charge());
        float dmg = ctx.tiered("damage") * (0.7f + 0.3f * ctx.charge());
        int domeT = ctx.i("dome_t", 40);
        float tickDmg = ctx.f("tick_damage");
        p.onBurst = pr -> {
            Vec3 at = pr.pos;
            ctx.fx("rasenshuriken_dome").at(at).size(dome).life(domeT + 14).spawn();
            ctx.sound("impact", at, 2f, 0.7f);
            Feel.shake(ctx.level(), at, 1.6f, dome * 4 + 10);
            for (LivingEntity e : Blast.burst(ctx, at, dome, dmg, 0f, Hit.PIERCE)) e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, domeT, 3));
            ctx.repeat(4, domeT / 4, i -> {
                for (LivingEntity e : ctx.around(at, dome)) {
                    if (Clones.sameSide(c, e)) continue;
                    ctx.hit(e, tickDmg, Hit.PIERCE);
                    e.setDeltaMovement(at.subtract(e.position()).scale(0.08));
                    e.hurtMarked = true;
                }
            });
            ctx.schedule(domeT, () -> ctx.sound("impact", at, 1.2f, 1.4f));
        };
        p.start();
        if (ctx.tier() < 2) {
            c.hurt(ctx.level().damageSources().magic(), ctx.f("self_damage", 6));
        }
        return false;
    }

    @Override
    public void stop(Ctx ctx, StopReason reason) {
        if (held != null) held.discard();
    }
}
