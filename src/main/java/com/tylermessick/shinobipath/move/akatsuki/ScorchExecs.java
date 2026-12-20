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
        @Override
        public void start(Ctx ctx) {
            LivingEntity c = ctx.caster();
            int life = ctx.i("life_t", 200), every = ctx.i("every_t", 15), dryT = ctx.i("dry_t", 80);
            float r = ctx.f("radius", 6f), dmg = ctx.tiered("damage") * ctx.power();
            ctx.fx("scorch_orbs").follow(c).size(1f).style(Math.round(ctx.tiered("count"))).life(life).spawn();
            ctx.sound("cast", c.position(), 1f, 0.8f);
            net.minecraft.server.level.ServerLevel lvl = ctx.level();
            // the orbs circle on their own; the caster is free at once
            com.tylermessick.shinobipath.move.Scheduler.repeat(every, life / every, k -> {
                if (!c.isAlive()) return;
                List<LivingEntity> near = Fx.around(lvl, c.position().add(0, 1, 0), r, c);
                if (near.isEmpty()) return;
                LivingEntity e = near.get(k % near.size());
                e.invulnerableTime = 0;
                e.hurt(c.damageSources().indirectMagic(c, c), dmg);
                dry(e, dryT);
                com.tylermessick.shinobipath.entity.SpellFx f = com.tylermessick.shinobipath.entity.SpellFx.create(lvl, "ember_burst", "scorch_release", e.position().add(0, 1, 0));
                f.setSize(1f).setLife(10);
                lvl.addFreshEntity(f);
            });
        }

        @Override
        public boolean tick(Ctx ctx) { return false; }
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
