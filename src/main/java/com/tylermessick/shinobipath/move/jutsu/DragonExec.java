package com.tylermessick.shinobipath.move.jutsu;

import com.tylermessick.shinobipath.entity.SpellFx;
import com.tylermessick.shinobipath.move.Ctx;
import com.tylermessick.shinobipath.move.Fx;
import com.tylermessick.shinobipath.move.MoveExecutor;
import com.tylermessick.shinobipath.move.SpellKit;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Water Dragon: a great dragon of water rises from the nearest water (or the ground) in front of the caster, rears
 * up, then dives on the target and crashes into it. Near water it costs half. Params: speed, length, radius, damage,
 * blast, range, turn, near_water_cost, knock.
 */
public final class DragonExec implements MoveExecutor {
    private boolean fired;

    @Override
    public void start(Ctx ctx) {
        if (ctx.data() != null && nearWater(ctx, 7)) {
            ctx.data().chakra += ctx.spent() * (1 - ctx.f("near_water_cost", 0.5f));
        }
    }

    static boolean nearWater(Ctx ctx, int r) {
        BlockPos c = ctx.caster().blockPosition();
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-r, -3, -r), c.offset(r, 1, r))) {
            if (ctx.level().getFluidState(p).is(FluidTags.WATER)) return true;
        }
        return ctx.caster().isInWaterOrRain();
    }

    @Override
    public boolean tick(Ctx ctx) {
        if (fired || ctx.activeTicks() < ctx.contactTick()) return !fired;
        fired = true;
        LivingEntity c = ctx.caster();
        Vec3 look = SpellKit.look(ctx);
        Vec3 flat = Fx.flat(look);
        Vec3 from = SpellKit.ground(ctx.level(), c.position().add(flat.scale(2.5))).add(0, 0.2, 0);
        LivingEntity target = SpellKit.pick(ctx, look, ctx.f("range"), 20);
        float radius = ctx.tiered("radius");
        SpellFx fx = ctx.fx("water_dragon").at(from).dir(new Vec3(0, 1, 0)).size(radius).len(ctx.f("length", 14)).life(0).spawn();
        Proj p = new Proj(ctx, fx, from, new Vec3(flat.x * 0.3, 1, flat.z * 0.3), ctx.f("speed"), radius, ctx.f("range") * ctx.range() + 10);
        p.element = "water";
        Vec3 rearUp = from.add(0, 6 + radius * 2, 0).add(flat.scale(2));
        int[] age = {0};
        Vec3 aimPoint = target == null ? c.getEyePosition().add(look.scale(ctx.f("range") * 0.7)) : null;
        p.onFly = pr -> {
            age[0]++;
            double speed = ctx.f("speed");
            if (age[0] < 9) pr.vel = SpellKit.steer(pr.vel, rearUp.subtract(pr.pos), 0.35, speed * 0.9);
            else {
                Vec3 goal = target != null && target.isAlive() ? target.position().add(0, target.getBbHeight() * 0.5, 0) : aimPoint;
                pr.vel = SpellKit.steer(pr.vel, goal.subtract(pr.pos), ctx.f("turn", 0.12f) + age[0] * 0.004, speed * 1.15);
            }
            if (age[0] % 6 == 0) ctx.sound("travel", pr.pos, 1.2f, 0.7f);
        };
        float dmg = ctx.tiered("damage"), blast = ctx.f("blast", 4);
        p.onBurst = pr -> {
            Blast.burst(ctx, pr.pos, blast, dmg, ctx.f("knock", 2f));
            Blast.douse(ctx, pr.pos, blast + 1.5f);
            ctx.fx("water_burst").at(pr.pos).dir(pr.vel).size(blast * 1.2f).life(34).spawn();
            ctx.sound("impact", pr.pos, 2f, 0.6f);
            Feel.shake(ctx.level(), pr.pos, 1.1f, 20);
        };
        p.start();
        ctx.fx("water_burst").at(from).dir(new Vec3(0, 1, 0)).size(radius * 1.5f).life(20).spawn();
        return false;
    }
}
