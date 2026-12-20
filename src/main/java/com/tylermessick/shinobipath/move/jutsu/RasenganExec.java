package com.tylermessick.shinobipath.move.jutsu;

import com.tylermessick.shinobipath.entity.SpellFx;
import com.tylermessick.shinobipath.move.Clones;
import com.tylermessick.shinobipath.move.Ctx;
import com.tylermessick.shinobipath.move.MoveExecutor;
import com.tylermessick.shinobipath.move.SpellKit;
import com.tylermessick.shinobipath.move.TerrainChange;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Rasengan: hold to spin the sphere up in the right palm (it grows with the charge; at Master it is a Big Ball
 * Rasengan), release to lunge and drive it in. The first creature in front is ground against the sphere for a few
 * ticks, then thrown away spinning; driven into the ground it leaves a small crater. Params: damage, radius, lunge,
 * knock, grind_t.
 */
public final class RasenganExec implements MoveExecutor {
    private SpellFx held;
    private LivingEntity victim;
    private int hitAt = -1;
    private boolean landed;

    @Override
    public void chargeTick(Ctx ctx) {
        if (held == null) {
            held = ctx.fx("rasengan_held").follow(ctx.caster()).size(ctx.tiered("radius")).life(0).spawn();
            ctx.onCleanup(held::discard);
        }
        held.setLen(ctx.charge());
        if (ctx.chargeTicks() % 10 == 1) ctx.sound("travel", ctx.caster().position().add(0, 1.2, 0), 0.7f, 1.2f + ctx.charge() * 0.4f);
    }

    @Override
    public void start(Ctx ctx) {
        if (held == null) chargeTick(ctx);
        held.setLen(1f);
    }

    @Override
    public boolean tick(Ctx ctx) {
        int t = ctx.activeTicks();
        LivingEntity c = ctx.caster();
        Vec3 look = SpellKit.look(ctx);
        float radius = ctx.tiered("radius") * (0.6f + 0.4f * ctx.charge());
        if (t <= ctx.contactTick() && victim == null) {
            if (t <= 3) SpellKit.shove(c, look.multiply(1, 0.15, 1).scale(ctx.f("lunge", 1.1f)));
            Vec3 hand = c.getEyePosition().add(look.scale(1.1 + radius)).add(0, -0.4, 0);
            for (LivingEntity e : ctx.around(hand, radius + 1.0)) {
                if (Clones.sameSide(c, e)) continue;
                victim = e;
                hitAt = t;
                ctx.fx("rasengan_grind").follow(e).size(radius).dir(look).life(ctx.i("grind_t", 8) + 4).spawn();
                ctx.sound("travel", e.position(), 1.2f, 1.6f);
                break;
            }
            if (victim == null && t == ctx.contactTick()) {
                BlockHitResult bh = SpellKit.clip(ctx.level(), c.getEyePosition(), c.getEyePosition().add(look.scale(2.5 + radius)), c);
                if (bh != null) crater(ctx, bh.getLocation(), radius);
                ctx.fx("rasengan_burst").at(hand).dir(look).size(radius * 1.6f).life(18).spawn();
                ctx.sound("impact", hand, 0.9f, 1.3f);
                landed = true;
            }
        }
        if (victim != null && !landed) {
            int grind = ctx.i("grind_t", 8);
            Vec3 front = c.position().add(SpellKit.bodyFwd(c).scale(1.3 + radius)).add(0, 0.1, 0);
            if (victim.isAlive()) {
                victim.setDeltaMovement(front.subtract(victim.position()).scale(0.5));
                victim.hurtMarked = true;
                if ((t - hitAt) % 2 == 0) ctx.hit(victim, ctx.tiered("damage") * 0.08f);
            }
            if (t - hitAt >= grind) {
                landed = true;
                float knock = ctx.tiered("knock") * (0.6f + 0.4f * ctx.charge());
                if (victim.isAlive()) {
                    ctx.hit(victim, ctx.tiered("damage") * (0.6f + 0.4f * ctx.charge()));
                    SpellKit.shove(victim, look.multiply(1, 0, 1).normalize().scale(knock).add(0, 0.45, 0));
                }
                Vec3 at = victim.position().add(0, victim.getBbHeight() * 0.5, 0);
                ctx.fx("rasengan_burst").at(at).dir(look).size(radius * 2.4f).life(22).spawn();
                ctx.sound("impact", at, 1.4f, 1.0f);
                Feel.shake(ctx.level(), at, 0.9f + radius * 0.6f, 14);
                if (ctx.master()) crater(ctx, SpellKit.ground(ctx.level(), at), radius * 1.6f);
            }
        }
        if (landed && held != null) { held.discard(); held = null; }
        return !landed || t < ctx.contactTick() + 6;
    }

    static void crater(Ctx ctx, Vec3 at, float r) {
        List<BlockPos> dig = new ArrayList<>();
        int ir = (int) Math.ceil(r);
        BlockPos c = BlockPos.containing(at);
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-ir, -ir, -ir), c.offset(ir, 0, ir))) {
            if (p.distToCenterSqr(at) <= r * r) dig.add(p.immutable());
        }
        TerrainChange.apply(ctx.level(), dig, TerrainChange.Mode.config(), ctx.caster(), 3f);
        ctx.fx("debris").at(at).size(r).life(24).spawn();
    }

    @Override
    public void stop(Ctx ctx, StopReason reason) {
        if (held != null) held.discard();
        if (reason == StopReason.BACKFIRE) {
            ctx.fx("rasengan_burst").at(ctx.caster().position().add(0, 1.1, 0)).size(1.2f).life(16).spawn();
        }
    }
}
