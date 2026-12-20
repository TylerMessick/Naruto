package com.tylermessick.shinobipath.move.jutsu;

import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.data.JutsuDef;
import com.tylermessick.shinobipath.move.CastPipeline;
import com.tylermessick.shinobipath.move.Clones;
import com.tylermessick.shinobipath.move.Ctx;
import com.tylermessick.shinobipath.move.Fx;
import com.tylermessick.shinobipath.move.Hit;
import com.tylermessick.shinobipath.move.MoveExecutor;
import com.tylermessick.shinobipath.move.SpellKit;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Strong Fist techniques (taijutsu: they scale with Taijutsu and need the Strong Fist style).
 * hurricane: Leaf Hurricane, a spinning kick that strikes everyone around. rising: Leaf Rising Wind, a kick from below
 * that launches the target. lotus: Primary Lotus, kick the target skyward, follow it up, wrap it and drive it
 * headfirst into the ground. Params: move, damage, radius, reach, launch, height, knock.
 */
public final class TaijutsuExec implements MoveExecutor {
    private LivingEntity target;
    private boolean done;
    private int liftAt = -1;

    @Override
    public CastPipeline.Reject precheck(ServerPlayer caster, JutsuDef jutsu) {
        if (jutsu.tags().contains("strong_fist") && !"strong_fist".equals(caster.getData(ModAttachments.SHINOBI).style)) return CastPipeline.Reject.NEEDS;
        return CastPipeline.Reject.NONE;
    }

    @Override
    public void start(Ctx ctx) {}

    @Override
    public boolean tick(Ctx ctx) {
        LivingEntity c = ctx.caster();
        int t = ctx.activeTicks();
        String move = ctx.s("move");
        if (!done && t == ctx.contactTick()) {
            done = true;
            Vec3 f = SpellKit.bodyFwd(c);
            float dmg = ctx.tiered("damage");
            switch (move) {
                case "hurricane" -> {
                    for (LivingEntity e : ctx.around(c.position().add(0, 0.8, 0), ctx.f("radius", 3))) {
                        if (Clones.sameSide(c, e)) continue;
                        ctx.hit(e, dmg, Hit.MELEE);
                        Vec3 away = e.position().subtract(c.position()).multiply(1, 0, 1);
                        SpellKit.shove(e, (away.lengthSqr() < 1e-3 ? f : away.normalize()).scale(ctx.f("knock", 1.4f)).add(0, 0.3, 0));
                    }
                    ctx.fx("kick_sweep").follow(c).size(ctx.f("radius", 3)).life(10).spawn();
                    ctx.sound("cast", c.position(), 1f, 1f);
                }
                case "rising" -> {
                    target = SpellKit.pick(ctx, f, ctx.f("reach", 3.2f), 40);
                    if (target != null) {
                        ctx.hit(target, dmg, Hit.MELEE);
                        SpellKit.shove(target, new Vec3(0, SpellKit.launchSpeed(ctx.f("launch", 9)), 0));
                        ctx.fx("kick_arc").at(target.position()).size(1.4f).life(10).spawn();
                        ctx.sound("impact", target.position(), 1f, 1f);
                    }
                }
                case "lotus" -> {
                    target = SpellKit.pick(ctx, f, ctx.f("reach", 3f), 40);
                    if (target == null) return false;
                    ctx.hit(target, dmg * 0.25f, Hit.MELEE);
                    double v = SpellKit.launchSpeed(ctx.f("height", 10));
                    SpellKit.shove(target, new Vec3(0, v, 0));
                    c.setDeltaMovement(0, v * 1.02, 0);
                    c.hurtMarked = true;
                    liftAt = t;
                    ctx.fx("kick_arc").at(target.position()).size(1.6f).life(10).spawn();
                    ctx.sound("impact", target.position(), 1f, 0.9f);
                }
                default -> {}
            }
        }
        if ("lotus".equals(move) && target != null && liftAt >= 0) {
            int since = t - liftAt;
            if (since == 9 && target.isAlive()) {
                Fx.teleport(c, target.position().add(0, target.getBbHeight() + 0.1, 0));
                ctx.fx("lotus_wrap").follow(target).size(1f).life(30).spawn();
            }
            if (since > 9 && since < 30 && target.isAlive()) {
                target.setDeltaMovement(0, -2.2, 0);
                target.hurtMarked = true;
                c.setDeltaMovement(0, -2.2, 0);
                c.hurtMarked = true;
                c.fallDistance = 0;
                if (target.onGround() || since == 29) {
                    ctx.hit(target, ctx.tiered("damage"), Hit.MELEE);
                    Vec3 at = target.position();
                    RasenganExec.crater(ctx, at, 1.6f);
                    ctx.fx("debris").at(at).size(2f).life(24).spawn();
                    ctx.sound("travel", at, 1.4f, 0.8f);
                    ctx.sound("impact", at, 1.6f, 0.7f);
                    Feel.shake(ctx.level(), at, 1.4f, 16);
                    liftAt = -1;
                    c.fallDistance = 0;
                    return false;
                }
            }
            return since < 34;
        }
        return t < ctx.contactTick() + 2;
    }
}
