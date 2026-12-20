package com.tylermessick.shinobipath.move.chunin;

import com.tylermessick.shinobipath.core.Chakra;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.ShinobiData;
import com.tylermessick.shinobipath.move.Ctx;
import com.tylermessick.shinobipath.move.Hit;
import com.tylermessick.shinobipath.move.MoveExecutor;
import com.tylermessick.shinobipath.move.SpellKit;
import com.tylermessick.shinobipath.move.jutsu.Cc;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Eight Trigrams Sixty-Four Palms: the target is held in place while palms land in doubling bursts (2, 4, 8, 16, 32,
 * 64 counted out over two seconds). Each palm drains chakra from a player; at the end their chakra points are closed:
 * Weakness and Slowness for {@code seal_t}. Params: reach, damage (per palm burst), drain, seal_t.
 */
public final class PalmsExec implements MoveExecutor {
    private LivingEntity t;
    private int burst;
    static final int[] AT = {0, 6, 12, 18, 24, 32};

    @Override
    public void start(Ctx ctx) {
        t = SpellKit.pick(ctx, SpellKit.look(ctx), ctx.f("reach"), 35);
        if (t != null) Cc.stun(ctx, t, 44);
    }

    @Override
    public boolean tick(Ctx ctx) {
        if (t == null || !t.isAlive()) return false;
        int a = ctx.activeTicks();
        if (burst < AT.length && a >= AT[burst]) {
            int palms = 2 << burst;
            Hit.strike(ctx, t, ctx.tiered("damage") * (1 + burst * 0.5f) * ctx.power(), Hit.MELEE);
            Vec3 hit = t.position().add(0, t.getBbHeight() * 0.55, 0);
            ctx.fx("palm_strike").at(hit).dir(hit.subtract(ctx.caster().getEyePosition()).normalize()).size(0.6f + burst * 0.12f).style(palms).life(10).spawn();
            ctx.sound("impact", hit, 0.6f + burst * 0.08f, 1.6f - burst * 0.1f);
            if (t instanceof ServerPlayer sp) {
                ShinobiData d = sp.getData(ModAttachments.SHINOBI);
                d.chakra = Math.max(0, d.chakra - ctx.f("drain", 1.5f) * palms / 4f);
                Chakra.sync(sp, false);
            }
            t.setDeltaMovement(Vec3.ZERO);
            burst++;
            if (burst == AT.length) {
                int seal = ctx.i("seal_t", 200);
                t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, seal, 1));
                t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, seal, 1));
                SpellKit.shove(t, t.position().subtract(ctx.caster().position()).normalize().scale(1.2).add(0, 0.3, 0));
                return false;
            }
        }
        return a < 60;
    }
}
