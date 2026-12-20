package com.tylermessick.shinobipath.move.chunin;

import com.tylermessick.shinobipath.data.JutsuDef;
import com.tylermessick.shinobipath.move.CastPipeline;
import com.tylermessick.shinobipath.move.Ctx;
import com.tylermessick.shinobipath.move.Fx;
import com.tylermessick.shinobipath.move.Hit;
import com.tylermessick.shinobipath.move.MoveExecutor;
import com.tylermessick.shinobipath.move.SpellKit;
import com.tylermessick.shinobipath.move.jutsu.Cc;
import com.tylermessick.shinobipath.move.jutsu.Feel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Reverse Lotus (gates open): kick the target high, flash after it striking from every side, then smash it into the
 * ground. Costs {@code self_hp} health. Params: damage, reach, height, hits, self_hp.
 */
public final class ReverseLotusExec implements MoveExecutor {
    private LivingEntity t;
    private int hits, phase;

    @Override
    public CastPipeline.Reject precheck(ServerPlayer caster, JutsuDef jutsu) {
        return GatesExec.open(caster) ? CastPipeline.Reject.NONE : CastPipeline.Reject.NEEDS;
    }

    @Override
    public void start(Ctx ctx) {
        t = SpellKit.pick(ctx, SpellKit.look(ctx), ctx.f("reach"), 35);
        hits = ctx.i("hits", 6);
    }

    @Override
    public boolean tick(Ctx ctx) {
        LivingEntity c = ctx.caster();
        if (t == null || !t.isAlive()) return false;
        int a = ctx.activeTicks() - ctx.contactTick();
        if (a < 0) return true;
        float per = ctx.tiered("damage") * ctx.power() / (hits + 2);
        if (a == 0) {
            SpellKit.shove(t, new Vec3(0, SpellKit.launchSpeed(ctx.f("height")), 0));
            Cc.stun(ctx, t, 40);
            Hit.strike(ctx, t, per, Hit.MELEE);
            ctx.fx("kick_arc").at(t.position()).dir(new Vec3(0, 1, 0)).size(1.4f).life(10).spawn();
            c.setHealth(Math.max(1f, c.getHealth() - ctx.f("self_hp", 4f)));
            ctx.sound("cast", c.position(), 1f, 0.8f);
            return true;
        }
        if (a >= 8 && a < 8 + hits * 3 && (a - 8) % 3 == 0) {
            double ang = (a - 8) / 3.0 * 2.4;
            Vec3 at = t.position().add(Math.cos(ang) * 1.6, 0.2, Math.sin(ang) * 1.6);
            ctx.fx("dash_blur").at(c.position()).dir(at.subtract(c.position()).normalize()).len((float) at.distanceTo(c.position())).size(1f).life(6).spawn();
            Fx.teleport(c, at);
            c.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, t.getEyePosition());
            c.setDeltaMovement(Vec3.ZERO);
            c.fallDistance = 0;
            t.setDeltaMovement(t.getDeltaMovement().multiply(0.2, 0, 0.2).add(0, 0.12, 0));
            Hit.strike(ctx, t, per, Hit.MELEE);
            ctx.fx("air_burst").at(t.position().add(0, 0.9, 0)).size(0.8f).life(8).spawn();
            ctx.sound("impact", t.position(), 0.7f, 1.4f);
            return true;
        }
        if (a == 8 + hits * 3) {
            Fx.teleport(c, t.position().add(0, 1.6, 0));
            SpellKit.shove(t, new Vec3(0, -3.2, 0));
            return true;
        }
        if (phase == 0 && (t.onGround() || a > 8 + hits * 3 + 30)) {
            phase = 1;
            Hit.strike(ctx, t, per * 2, Hit.MELEE);
            ctx.fx("debris").at(t.position()).size(2.2f).life(30).spawn();
            ctx.fx("air_burst").at(t.position()).size(2.4f).life(14).spawn();
            Feel.shake(ctx.level(), t.position(), 1f, 16);
            ctx.sound("impact", t.position(), 1.2f, 0.7f);
            c.fallDistance = 0;
            return false;
        }
        return a < 8 + hits * 3 + 40;
    }
}
