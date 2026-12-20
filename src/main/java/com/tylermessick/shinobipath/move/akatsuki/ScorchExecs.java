package com.tylermessick.shinobipath.move.akatsuki;

import com.tylermessick.shinobipath.entity.SpellFx;
import com.tylermessick.shinobipath.move.Ctx;
import com.tylermessick.shinobipath.move.Executors;
import com.tylermessick.shinobipath.move.Fx;
import com.tylermessick.shinobipath.move.Hit;
import com.tylermessick.shinobipath.move.MoveExecutor;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;

/** Scorch Release (GDD 0.5): orbs of searing heat that circle you, and Extreme Steaming Murder. */
public final class ScorchExecs {
    private ScorchExecs() {}

    public static void register() {
        Executors.register("scorch_orbs", Orbs::new);
        Executors.register("scorch_strike", Strike::new);
    }

    static void dry(LivingEntity e, int t) {
        e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, t, 1));
        e.addEffect(new MobEffectInstance(MobEffects.HUNGER, t, 2));
        e.addEffect(new MobEffectInstance(MobEffects.WITHER, Math.min(t, 80), 0));
    }

    /** Orbs circle the caster for their life; every few ticks one sears the nearest foe in range. */
    public static final class Orbs implements MoveExecutor {
        SpellFx fx;

        @Override
        public void start(Ctx ctx) {
            fx = ctx.fx("scorch_orbs").follow(ctx.caster()).size(1f).style(Math.round(ctx.tiered("count"))).life(ctx.i("life_t", 200)).spawn();
            ctx.sound("cast", ctx.caster().position(), 1f, 0.8f);
        }

        @Override
        public boolean tick(Ctx ctx) {
            int t = ctx.activeTicks();
            if (t % ctx.i("every_t", 15) == 0) {
                List<LivingEntity> near = Fx.around(ctx.level(), ctx.caster().position().add(0, 1, 0), ctx.f("radius", 6f), ctx.caster());
                if (!near.isEmpty()) {
                    LivingEntity e = near.get(t / 15 % near.size());
                    Hit.strike(ctx, e, ctx.tiered("damage") * ctx.power(), Hit.RAW);
                    e.invulnerableTime = 0;
                    dry(e, ctx.i("dry_t", 80));
                    ctx.fx("ember_burst").at(e.position().add(0, 1, 0)).size(1f).life(10).spawn();
                    ctx.sound("impact", e.position(), 0.6f, 1.3f);
                }
            }
            return t < ctx.i("life_t", 200);
        }

        @Override
        public void stop(Ctx ctx, StopReason r) { if (fx != null) fx.discard(); }
    }

    /** Extreme Steaming Murder: orbs fly into one foe and boil it. */
    public static final class Strike implements MoveExecutor {
        LivingEntity t;

        @Override
        public void start(Ctx ctx) {
            t = Fx.lookTarget(ctx.caster(), ctx.look(), ctx.f("range", 24f) * ctx.range());
            if (t == null) return;
            ctx.fx("scorch_strike").at(ctx.caster().position().add(0, 1.2, 0)).target(t.position().add(0, t.getBbHeight() * 0.5, 0)).size(1f).life(20).spawn();
        }

        @Override
        public boolean tick(Ctx ctx) {
            if (t == null) return false;
            if (ctx.activeTicks() == 10 && t.isAlive()) {
                Hit.strike(ctx, t, ctx.tiered("damage") * ctx.power(), Hit.RAW);
                dry(t, ctx.i("dry_t", 200));
                ctx.fx("steam_burst").at(t.position().add(0, 1, 0)).size(2f).life(20).spawn();
                ctx.sound("impact", t.position(), 1f, 0.8f);
                return false;
            }
            return ctx.activeTicks() < 12;
        }
    }
}
