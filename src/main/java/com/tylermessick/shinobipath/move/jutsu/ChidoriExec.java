package com.tylermessick.shinobipath.move.jutsu;

import com.tylermessick.shinobipath.entity.SpellFx;
import com.tylermessick.shinobipath.move.Clones;
import com.tylermessick.shinobipath.move.Ctx;
import com.tylermessick.shinobipath.move.Fx;
import com.tylermessick.shinobipath.move.Hit;
import com.tylermessick.shinobipath.move.MoveExecutor;
import com.tylermessick.shinobipath.move.SpellKit;
import com.tylermessick.shinobipath.move.TerrainChange;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Chidori: hold to gather lightning in the right hand (it chirps and claws at the ground), release to lunge along the
 * aim. The lunge punches through soft blocks and stops in the first creature, which takes a piercing hit and is
 * stunned. At Master the lightning also shoots out as a Chidori Spear along the aim. Params: damage, dash,
 * pierce_blocks, spear_len.
 */
public final class ChidoriExec implements MoveExecutor {
    private SpellFx held;
    private Vec3 dir;
    private double dashed, dash;
    private boolean hit;

    @Override
    public void chargeTick(Ctx ctx) {
        if (held == null) {
            held = ctx.fx("chidori_hand").follow(ctx.caster()).size(0.5f).life(0).spawn();
            ctx.onCleanup(held::discard);
        }
        held.setLen(ctx.charge());
        if (ctx.chargeTicks() % 6 == 1) ctx.sound("travel", ctx.caster().position().add(0, 1, 0), 0.9f, 1.8f + ctx.charge() * 0.2f);
    }

    @Override
    public void start(Ctx ctx) {
        if (held == null) chargeTick(ctx);
        dir = SpellKit.look(ctx).multiply(1, 0.35, 1).normalize();
        dash = ctx.tiered("dash") * (0.6f + 0.4f * ctx.charge());
        float spear = ctx.tiered("spear_len");
        if (spear > 0.5f) {
            Vec3 from = Origins.rightHand(ctx.caster(), 0.5f, 1.2f);
            Vec3 to = from.add(SpellKit.look(ctx).scale(spear));
            ctx.fx("chidori_spear").at(from).target(to).size(0.3f).life(12).spawn();
            for (LivingEntity e : Fx.line(ctx.level(), from, to, 0.7, ctx.caster())) {
                if (Clones.sameSide(ctx.caster(), e)) continue;
                ctx.hit(e, ctx.tiered("damage") * 0.6f, Hit.PIERCE);
            }
        }
    }

    @Override
    public boolean tick(Ctx ctx) {
        LivingEntity c = ctx.caster();
        int t = ctx.activeTicks();
        if (!hit && dashed < dash && t <= 10) {
            double step = Math.min(dash - dashed, Math.max(1.2, dash / 5));
            Vec3 from = c.position();
            Vec3 to = from.add(dir.scale(step));
            if (ctx.i("pierce_blocks") > 0) pierce(ctx, from, to);
            for (LivingEntity e : SpellKit.swept(ctx.level(), from.add(0, 1, 0), to.add(0, 1, 0), 1.0, c)) {
                if (Clones.sameSide(c, e)) continue;
                hit = true;
                float dmg = ctx.tiered("damage") * (0.6f + 0.4f * ctx.charge()) * (com.tylermessick.shinobipath.invasion.RareExecs.Curse.CM2.contains(ctx.caster().getUUID()) ? 1.5f : 1f);
                ctx.hit(e, dmg, Hit.PIERCE);
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 6));
                SpellKit.shove(e, dir.scale(0.8).add(0, 0.25, 0));
                Vec3 at = e.position().add(0, e.getBbHeight() * 0.5, 0);
                ctx.fx("chidori_impact").at(at).dir(dir).size(1.2f).life(16).spawn();
                ctx.sound("impact", at, 1.4f, 1.2f);
                Feel.shake(ctx.level(), at, 1.0f, 12);
                to = e.position().subtract(dir.scale(e.getBbWidth() * 0.5 + 0.6));
                break;
            }
            Fx.teleport(c, to);
            c.setDeltaMovement(dir.scale(0.3));
            c.hurtMarked = true;
            c.fallDistance = 0;
            dashed += step;
        }
        boolean more = t < ctx.contactTick() + 6;
        if (!more && held != null) { held.discard(); held = null; }
        return more;
    }

    /** Soft blocks on the lunge's path give way (restored later with the usual temporary change). */
    private static void pierce(Ctx ctx, Vec3 from, Vec3 to) {
        List<BlockPos> hole = new ArrayList<>();
        Vec3 d = to.subtract(from);
        int n = (int) Math.ceil(d.length() * 2);
        for (int i = 0; i <= n; i++) {
            Vec3 p = from.add(d.scale(i / (double) Math.max(1, n)));
            hole.add(BlockPos.containing(p.x, p.y + 0.5, p.z));
            hole.add(BlockPos.containing(p.x, p.y + 1.5, p.z));
        }
        TerrainChange.apply(ctx.level(), hole, TerrainChange.Mode.config(), ctx.caster(), 3f);
    }

    @Override
    public void stop(Ctx ctx, StopReason reason) {
        if (held != null) held.discard();
    }
}
