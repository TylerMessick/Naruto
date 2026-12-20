package com.tylermessick.shinobipath.move.jutsu;

import com.tylermessick.shinobipath.entity.SpellFx;
import com.tylermessick.shinobipath.move.Clones;
import com.tylermessick.shinobipath.move.Ctx;
import com.tylermessick.shinobipath.move.MoveExecutor;
import com.tylermessick.shinobipath.move.SpellKit;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

/**
 * Lightning Hound: a hound of lightning leaps from the caster's palm and runs over the ground after the target,
 * turning to follow it. When it bites it stuns, then leaps on to the next creature nearby (one at Novice, two at
 * Master). Params: speed, damage, chain, chain_range, stun_t, range, turn.
 */
public final class HoundExec implements MoveExecutor {
    private boolean fired;

    @Override
    public void start(Ctx ctx) {}

    @Override
    public boolean tick(Ctx ctx) {
        if (fired || ctx.activeTicks() < ctx.contactTick()) return !fired;
        fired = true;
        Vec3 look = SpellKit.look(ctx);
        LivingEntity target = SpellKit.pick(ctx, look, ctx.f("range"), 25);
        Vec3 from = SpellKit.ground(ctx.level(), ctx.caster().position().add(Fx2.flat(look).scale(1.2))).add(0, 0.6, 0);
        run(ctx, from, Fx2.flat(look), target, Math.round(ctx.tiered("chain")), new HashSet<>());
        return false;
    }

    static void run(Ctx ctx, Vec3 from, Vec3 dir, LivingEntity target, int chainsLeft, Set<Integer> bitten) {
        double range = ctx.f("range") * ctx.range();
        SpellFx fx = ctx.fx("hound").at(from).dir(dir).size(1f).life(0).spawn();
        Proj p = new Proj(ctx, fx, from, dir, ctx.f("speed"), 0.8f, range);
        p.element = "lightning";
        p.groundHug = true;
        p.homing = target;
        p.home = ctx.f("turn", 0.25f);
        float dmg = ctx.tiered("damage");
        p.onEntity = (pr, e) -> bitten.add(e.getId());
        p.onBurst = pr -> {
            for (LivingEntity e : Blast.burst(ctx, pr.pos, 1.6f, dmg, 0.5f)) Cc.stun(ctx, e, ctx.i("stun_t", 20));
            ctx.fx("bolt_burst").at(pr.pos).size(1.0f).life(12).spawn();
            ctx.sound("impact", pr.pos, 1f, 1.5f);
            if (chainsLeft <= 0) return;
            LivingEntity next = null;
            double best = ctx.f("chain_range", 10);
            for (LivingEntity e : ctx.around(pr.pos, best)) {
                if (Clones.sameSide(ctx.caster(), e) || bitten.contains(e.getId())) continue;
                double d = e.distanceTo(pr.fx);
                if (d < best) { best = d; next = e; }
            }
            if (next != null) {
                LivingEntity n = next;
                Vec3 at = pr.pos;
                ctx.schedule(3, () -> run(ctx, at, n.position().subtract(at).normalize(), n, chainsLeft - 1, bitten));
            }
        };
        p.start();
    }

    /** Tiny local helper so this file reads alone. */
    static final class Fx2 {
        static Vec3 flat(Vec3 v) {
            Vec3 f = new Vec3(v.x, 0, v.z);
            return f.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : f.normalize();
        }
    }
}
