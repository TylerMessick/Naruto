package com.tylermessick.shinobipath.invasion;

import com.tylermessick.shinobipath.entity.SpellFx;
import com.tylermessick.shinobipath.move.Ctx;
import com.tylermessick.shinobipath.move.Executors;
import com.tylermessick.shinobipath.move.Fx;
import com.tylermessick.shinobipath.move.Hit;
import com.tylermessick.shinobipath.move.MoveExecutor;
import com.tylermessick.shinobipath.move.SpellKit;
import com.tylermessick.shinobipath.move.jutsu.Blast;
import com.tylermessick.shinobipath.move.jutsu.Feel;
import com.tylermessick.shinobipath.move.jutsu.Proj;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** 0.5 tailed-beast moves: the Tailed Beast Bomb, the Eight-Tails' tentacle grab and Lariat. */
public final class BeastJutsu {
    private BeastJutsu() {}

    public static void register() {
        Executors.register("beast_bomb", Bomb::new);
        Executors.register("tentacle_grab", Grab::new);
        Executors.register("lariat", Lariat::new);
    }

    static Vec3 mouth(LivingEntity c) {
        return c instanceof Bijuu b ? b.position().add(b.getLookAngle().multiply(1, 0, 1).normalize().scale(b.getBbWidth() * 0.55)).add(0, b.getBbHeight() * 0.62, 0)
                : c.getEyePosition().add(c.getLookAngle().scale(0.8));
    }

    /** Tailed Beast Bomb: a dark sphere gathers at the mouth while charging, then flies and blows a crater-sized blast. */
    public static final class Bomb implements MoveExecutor {
        SpellFx orb;

        @Override
        public void chargeTick(Ctx ctx) {
            if (orb == null) {
                orb = ctx.fx("beast_bomb_charge").at(mouth(ctx.caster())).size(0.4f).life(0).spawn();
                ctx.onCleanup(orb::discard);
            }
            orb.setPos(mouth(ctx.caster()));
            orb.setSize(0.4f + ctx.charge() * (ctx.caster() instanceof Bijuu ? 3f : 1.2f));
            if (ctx.chargeTicks() % 8 == 1) ctx.sound("travel", ctx.caster().position(), 0.8f, 0.6f + ctx.charge() * 0.4f);
        }

        @Override
        public void start(Ctx ctx) {
            if (orb != null) orb.discard();
            LivingEntity c = ctx.caster();
            boolean beast = c instanceof Bijuu;
            Vec3 from = mouth(c), dir = SpellKit.look(ctx);
            float charge = ctx.charge(), scale = beast ? 2.2f : 1f;
            float radius = ctx.tiered("radius") * scale;
            SpellFx fx = ctx.fx("beast_bomb").at(from).size(radius).life(0).spawn();
            Proj p = new Proj(ctx, fx, from, dir, ctx.f("speed", 1.4f), radius, ctx.f("range", 60f) * ctx.range());
            float dmg = ctx.tiered("damage") * (0.5f + 0.5f * charge) * (beast ? 1.6f : 1f), blast = ctx.tiered("blast") * (beast ? 1.8f : 1f) * (0.6f + 0.4f * charge);
            p.onBurst = pr -> {
                Blast.burst(ctx, pr.pos, blast, dmg, 1.6f);
                ctx.fx("beast_bomb_blast").at(pr.pos).size(blast).life(26).spawn();
                ctx.sound("impact", pr.pos, 2f, 0.6f);
                Feel.shake(ctx.level(), pr.pos, 1.2f, 50);
            };
            ctx.sound("cast", from, 1.5f, 0.6f);
            p.start();
        }

        @Override
        public boolean tick(Ctx ctx) { return false; }
    }

    /** Tentacle Grab: a tentacle lashes to the target, wraps it and hauls it in. */
    public static final class Grab implements MoveExecutor {
        LivingEntity held;
        SpellFx fx;

        @Override
        public void start(Ctx ctx) {
            LivingEntity c = ctx.caster();
            held = Fx.lookTarget(c, ctx.look(), ctx.f("range", 16f) * (c instanceof Bijuu ? 2.5 : 1) * ctx.range());
            Vec3 from = c.position().add(0, c.getBbHeight() * 0.5, 0);
            Vec3 to = held != null ? held.position().add(0, held.getBbHeight() * 0.5, 0) : Fx.lookPoint(c, ctx.look(), ctx.f("range", 16f));
            fx = ctx.fx("tentacle").at(from).target(to).size(c instanceof Bijuu ? 1.4f : 0.5f).life(ctx.i("hold_t", 40) + 8).spawn();
            if (held != null) {
                Hit.strike(ctx, held, ctx.tiered("damage") * ctx.power(), Hit.RAW);
                ctx.sound("impact", to, 1f, 0.8f);
            }
        }

        @Override
        public boolean tick(Ctx ctx) {
            if (held == null || !held.isAlive()) return false;
            LivingEntity c = ctx.caster();
            Vec3 want = c.position().add(c.getLookAngle().multiply(1, 0, 1).normalize().scale(c.getBbWidth() * 0.5 + 1.5)).add(0, 0.2, 0);
            Fx.pull(held, want, 0.35);
            if (fx != null) fx.setTarget(held.position().add(0, held.getBbHeight() * 0.5, 0));
            if (fx != null) fx.setPos(c.position().add(0, c.getBbHeight() * 0.5, 0));
            return ctx.activeTicks() < ctx.i("hold_t", 40) && held.distanceTo(c) > c.getBbWidth() * 0.5 + 1.2;
        }
    }

    /** Lariat: a lightning-wrapped charge straight ahead; everything in the path is clotheslined and thrown. */
    public static final class Lariat implements MoveExecutor {
        Vec3 dir;
        double gone;

        @Override
        public void start(Ctx ctx) {
            dir = com.tylermessick.shinobipath.move.Fx.flat(ctx.look());
            ctx.fx("lariat").follow(ctx.caster()).dir(dir).size(1f).life(14).spawn();
            ctx.sound("cast", ctx.caster().position(), 1f, 1.2f);
        }

        @Override
        public boolean tick(Ctx ctx) {
            LivingEntity c = ctx.caster();
            double len = ctx.f("length", 14f);
            double step = Math.min(1.6, len - gone);
            Vec3 from = c.position(), to = from.add(dir.scale(step));
            for (LivingEntity e : SpellKit.swept(ctx.level(), from.add(0, 1, 0), to.add(0, 1, 0), 1.4, c)) {
                if (e.invulnerableTime > 0) continue;
                Hit.strike(ctx, e, ctx.tiered("damage") * ctx.power(), Hit.MELEE);
                Fx.knock(e, dir.add(0, 0.5, 0), ctx.f("knock", 2.8f));
                ctx.fx("bolt_burst").at(e.position().add(0, 1, 0)).size(1.4f).life(10).spawn();
            }
            SpellKit.shove(c, dir.scale(step).add(0, 0.05, 0));
            gone += step;
            return gone < len && ctx.activeTicks() < 14;
        }
    }
}
