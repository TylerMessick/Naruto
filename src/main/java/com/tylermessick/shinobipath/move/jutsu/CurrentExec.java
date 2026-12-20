package com.tylermessick.shinobipath.move.jutsu;

import com.tylermessick.shinobipath.move.Clones;
import com.tylermessick.shinobipath.move.Ctx;
import com.tylermessick.shinobipath.move.MoveExecutor;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Lightning Current: a pulse of lightning runs out over the ground around the caster and stuns everything it
 * reaches. Standing in water carries it half as far again and it hits harder there. Params: radius, damage, stun_t,
 * water_bonus.
 */
public final class CurrentExec implements MoveExecutor {
    private boolean done;

    @Override
    public void start(Ctx ctx) {}

    @Override
    public boolean tick(Ctx ctx) {
        if (done || ctx.activeTicks() < ctx.contactTick()) return !done;
        done = true;
        LivingEntity c = ctx.caster();
        boolean wet = c.isInWaterOrRain();
        float bonus = ctx.f("water_bonus", 1.5f);
        float r = ctx.tiered("radius") * (c.isInWater() ? bonus : 1f);
        Vec3 at = c.position();
        ctx.fx("current").at(at).size(r).life(18).style(wet ? 1 : 0).spawn();
        ctx.sound("impact", at, 1.2f, 1.4f);
        Feel.shake(ctx.level(), at, 0.5f, r + 6);
        for (LivingEntity e : ctx.around(at.add(0, 1, 0), r)) {
            if (Clones.sameSide(c, e)) continue;
            float dmg = ctx.tiered("damage") * (e.isInWater() ? bonus : 1f);
            ctx.hit(e, dmg);
            Cc.stun(ctx, e, Math.round(ctx.tiered("stun_t")));
            ctx.fx("bolt_burst").at(e.position().add(0, e.getBbHeight() * 0.5, 0)).size(0.6f).life(10).spawn();
        }
        return false;
    }
}
