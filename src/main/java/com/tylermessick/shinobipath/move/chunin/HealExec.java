package com.tylermessick.shinobipath.move.chunin;

import com.tylermessick.shinobipath.entity.SpellFx;
import com.tylermessick.shinobipath.move.Ctx;
import com.tylermessick.shinobipath.move.MoveExecutor;
import com.tylermessick.shinobipath.move.SpellKit;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.monster.Enemy;

/**
 * Mystical Palm (channel): green chakra pours from the palms into the ally you look at (or yourself), healing every
 * {@code every_t} ticks while held. Params: reach, heal, every_t, max_t.
 */
public final class HealExec implements MoveExecutor {
    private LivingEntity target;
    private SpellFx glow, hands;

    @Override
    public void start(Ctx ctx) {
        LivingEntity c = ctx.caster();
        LivingEntity t = SpellKit.pick(ctx, SpellKit.look(ctx), ctx.f("reach"), 25);
        target = t != null && !(t instanceof Enemy) && t.isAlive() ? t : c;
        glow = ctx.fx("heal_glow").follow(target).size(target.getBbWidth() + 0.4f).life(0).spawn();
        if (target != c) hands = ctx.fx("heal_glow").follow(c).size(0.5f).style(1).life(0).spawn();
    }

    @Override
    public boolean tick(Ctx ctx) {
        if (ctx.released() || target == null || !target.isAlive() || target.distanceTo(ctx.caster()) > ctx.f("reach") + 2) return false;
        if (ctx.activeTicks() > ctx.i("max_t", 200)) return false;
        if (ctx.activeTicks() % Math.max(1, ctx.i("every_t", 10)) == 0) {
            target.heal(ctx.tiered("heal") * (target instanceof Player ? 1f : 1.5f));
            if (target.getHealth() >= target.getMaxHealth()) target.removeEffect(net.minecraft.world.effect.MobEffects.POISON);
        }
        return true;
    }

    @Override
    public void stop(Ctx ctx, StopReason reason) {
        if (glow != null) glow.discard();
        if (hands != null) hands.discard();
    }
}
