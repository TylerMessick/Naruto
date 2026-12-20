package com.tylermessick.shinobipath.move.war;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.core.Chakra;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.ShinobiData;
import com.tylermessick.shinobipath.data.JutsuDef;
import com.tylermessick.shinobipath.move.CastPipeline;
import com.tylermessick.shinobipath.move.Ctx;
import com.tylermessick.shinobipath.move.Executors;
import com.tylermessick.shinobipath.move.Fx;
import com.tylermessick.shinobipath.move.Hit;
import com.tylermessick.shinobipath.move.MoveExecutor;
import com.tylermessick.shinobipath.move.SpellKit;
import com.tylermessick.shinobipath.move.jutsu.Blast;
import com.tylermessick.shinobipath.move.jutsu.Proj;
import com.tylermessick.shinobipath.village.NinjaFoe;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 0.8 (Fourth Great Ninja War, part 2): the Rinnegan's six paths, the eighth gate and Night Guy, the Reaper Death Seal,
 * Wood Golem and the Thousand-Armed Kannon.
 */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID)
public final class WarExecs08 {
    private WarExecs08() {}

    /** Players with the eighth gate open, until game time. */
    public static final Map<UUID, Long> GATE8 = new ConcurrentHashMap<>();
    /** Preta Path absorbing jutsu, until game time. */
    static final Map<UUID, Long> PRETA = new ConcurrentHashMap<>();
    /** Bodies whose chakra is sealed (no jutsu), until game time: Reaper Death Seal, Chakra Receivers. */
    public static final Map<UUID, Long> SEALED = new ConcurrentHashMap<>();

    public static boolean sealed(LivingEntity e) { Long t = SEALED.get(e.getUUID()); return t != null && e.level().getGameTime() < t; }

    /** After the eighth gate closes: no taijutsu for ten minutes (game time). */
    public static final Map<UUID, Long> TAI_LOCK = new ConcurrentHashMap<>();

    /** Test helper: ends the eighth gate without backlash and lifts every 0.8 lock on {@code e}. */
    public static void clear(LivingEntity e) {
        GATE8.remove(e.getUUID());
        TAI_LOCK.remove(e.getUUID());
        SEALED.remove(e.getUUID());
    }

    public static boolean taiLocked(LivingEntity e) { Long t = TAI_LOCK.get(e.getUUID()); return t != null && e.level().getGameTime() < t; }

    public static boolean gate8(LivingEntity e) { Long t = GATE8.get(e.getUUID()); return t != null && e.level().getGameTime() < t; }

    public static void register() {
        Executors.register("almighty_push", Push::new);
        Executors.register("universal_pull", Pull::new);
        Executors.register("asura_path", Asura::new);
        Executors.register("human_path", Human::new);
        Executors.register("animal_path", Animal::new);
        Executors.register("preta_path", Preta::new);
        Executors.register("naraka_path", Naraka::new);
        Executors.register("gate_8", Gate8::new);
        Executors.register("night_guy", NightGuy::new);
        Executors.register("reaper_seal", Reaper::new);
        Executors.register("wood_golem", Golem::new);
        Executors.register("thousand_arms", Kannon::new);
    }

    static boolean big(LivingEntity e) { return e instanceof NinjaFoe nf && nf.role().boss() || e instanceof com.tylermessick.shinobipath.invasion.Bijuu; }

    /** Deva Path: Almighty Push. Everything around you is thrown away; charged, it tears a crater (filled back in later). */
    public static final class Push implements MoveExecutor {
        @Override
        public void start(Ctx ctx) {
            LivingEntity c = ctx.caster();
            float r = ctx.tiered("radius") * (0.6f + 0.4f * ctx.charge());
            Vec3 at = c.position().add(0, 1, 0);
            for (LivingEntity e : Fx.around(ctx.level(), at, r, c)) {
                Hit.strike(ctx, e, ctx.tiered("damage") * ctx.power() * (0.5f + 0.5f * ctx.charge()), Hit.RAW);
                Fx.knock(e, e.position().subtract(c.position()).normalize().add(0, 0.5, 0), ctx.f("knock", 3f) * (0.6f + 0.6f * ctx.charge()));
            }
            ctx.fx("deva_push").at(at).size(r).life(20).spawn();
            ctx.sound("cast", at, 1.2f, 0.7f);
            if (ctx.charge() >= 1f && ctx.tier() >= 3) {
                java.util.List<net.minecraft.core.BlockPos> blocks = new java.util.ArrayList<>();
                net.minecraft.core.BlockPos b = c.blockPosition();
                int R = Math.round(r * 0.6f);
                for (int x = -R; x <= R; x++) for (int z = -R; z <= R; z++) for (int y = -3; y <= 3; y++)
                    if (x * x + z * z + y * y * 3 <= R * R && !(x == 0 && z == 0 && y <= 0)) blocks.add(b.offset(x, y, z));
                com.tylermessick.shinobipath.move.TerrainChange.apply(ctx.level(), blocks, com.tylermessick.shinobipath.move.TerrainChange.Mode.config(), c, 20f);
            }
        }

        @Override
        public void chargeTick(Ctx ctx) {}

        @Override
        public boolean tick(Ctx ctx) { return false; }
    }

    /** Deva Path: Universal Pull. Drag one foe (or everything in a cone) straight to you. */
    public static final class Pull implements MoveExecutor {
        @Override
        public void start(Ctx ctx) {
            LivingEntity c = ctx.caster();
            List<LivingEntity> hit = Fx.cone(ctx.level(), ctx.eye(), ctx.look(), ctx.f("cone", 25f), ctx.tiered("range"), c);
            for (LivingEntity e : hit) {
                Fx.pull(e, c.position().add(Fx.flat(ctx.look()).scale(1.5)), big(e) ? 0.6 : 2.2);
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 3));
            }
            ctx.fx("universal_pull").at(ctx.eye()).dir(ctx.look()).len(ctx.tiered("range")).size(1f).life(16).spawn();
            ctx.sound("cast", c.position(), 1f, 1.3f);
        }

        @Override
        public boolean tick(Ctx ctx) { return false; }
    }

    /** Asura Path: the arm opens into a launcher. A spread of blocky missiles. */
    public static final class Asura implements MoveExecutor {
        @Override
        public void start(Ctx ctx) {
            int n = (int) ctx.tiered("count");
            Vec3 look = ctx.look();
            for (int i = 0; i < n; i++) {
                final int k = i;
                ctx.schedule(i * 3, () -> {
                    Vec3 d = look.add((ctx.random().nextDouble() - 0.5) * 0.25, 0.05 + ctx.random().nextDouble() * 0.1, (ctx.random().nextDouble() - 0.5) * 0.25).normalize();
                    Vec3 from = ctx.eye().add(SpellKit.bodyRight(ctx.caster()).scale(0.4));
                    Proj p = new Proj(ctx, ctx.fx("asura_missile").at(from).dir(d).size(0.4f).life(0).style(k).spawn(), from, d, 1.3, 0.5f, ctx.f("range", 36f));
                    p.home = 0.12;
                    p.homing = Fx.lookTarget(ctx.caster(), look, ctx.f("range", 36f));
                    p.onBurst = pr -> {
                        Blast.burst(ctx, pr.pos, ctx.f("blast", 2.2f), ctx.tiered("damage") * ctx.power(), 1f);
                        ctx.fx("clay_blast").at(pr.pos).size(ctx.f("blast", 2.2f)).life(12).spawn();
                    };
                    p.start();
                });
            }
            ctx.sound("cast", ctx.caster().position(), 1f, 0.8f);
        }

        @Override
        public boolean tick(Ctx ctx) { return false; }
    }

    /** Human Path: a hand on the head pulls the soul out. Heavy damage that ignores armor and drains chakra; bosses resist. */
    public static final class Human implements MoveExecutor {
        @Override
        public void start(Ctx ctx) {
            LivingEntity c = ctx.caster();
            LivingEntity t = Fx.lookTarget(c, ctx.look(), ctx.f("reach", 4f));
            if (t == null) return;
            float dmg = ctx.tiered("damage") * ctx.power() * (big(t) ? 0.5f : 1f);
            t.invulnerableTime = 0;
            Hit.strike(ctx, t, dmg, Hit.PIERCE);
            Fx.root(t, 30);
            if (t instanceof ServerPlayer tp) {
                ShinobiData td = tp.getData(ModAttachments.SHINOBI);
                td.chakra = Math.max(0, td.chakra - ctx.f("drain", 40f));
                Chakra.sync(tp, true);
            }
            ctx.fx("soul_pull").at(t.position().add(0, t.getBbHeight() * 0.8, 0)).size(1f).life(24).spawn();
            ctx.sound("cast", t.position(), 1f, 0.5f);
        }

        @Override
        public boolean tick(Ctx ctx) { return false; }
    }

    /** Animal Path: call a beast through the ringed seal (a wild giant summon that fights for you for a while). */
    public static final class Animal implements MoveExecutor {
        @Override
        public void start(Ctx ctx) {
            LivingEntity c = ctx.caster();
            var type = ctx.random().nextBoolean() ? com.tylermessick.shinobipath.invasion.InvasionReg.GIANT_TOAD.get() : com.tylermessick.shinobipath.invasion.InvasionReg.GIANT_SNAKE.get();
            var s = type.create(ctx.level());
            if (s == null) return;
            Vec3 at = c.position().add(Fx.flat(ctx.look()).scale(3));
            s.moveTo(at.x, at.y, at.z, c.getYRot(), 0);
            if (c instanceof Player p) s.tame(p);
            s.wildLife = (int) ctx.tiered("life_t");
            ctx.level().addFreshEntity(s);
            ctx.fx("summon_smoke").at(at.add(0, 1, 0)).size(3f).life(20).spawn();
            ctx.sound("cast", at, 1f, 0.8f);
            ctx.schedule((int) ctx.tiered("life_t"), () -> { if (s.isAlive()) { ctx.fx("summon_smoke").at(s.position().add(0, 1, 0)).size(3f).life(20).spawn(); s.discard(); } });
        }

        @Override
        public boolean tick(Ctx ctx) { return false; }
    }

    /** Preta Path (toggle): jutsu that reach you are drunk instead, refilling your chakra. Plain blows still land. */
    public static final class Preta implements MoveExecutor {
        com.tylermessick.shinobipath.entity.SpellFx fx;

        @Override
        public void start(Ctx ctx) {
            PRETA.put(ctx.caster().getUUID(), Long.MAX_VALUE);
            fx = ctx.fx("preta_field").follow(ctx.caster()).size(1f).life(0).spawn();
        }

        @Override
        public boolean tick(Ctx ctx) { return true; }

        @Override
        public void stop(Ctx ctx, StopReason r) {
            PRETA.remove(ctx.caster().getUUID());
            if (fx != null) fx.discard();
        }
    }

    /** Naraka Path: the King of Hell rises behind you and mends your body (and allies' close by). */
    public static final class Naraka implements MoveExecutor {
        @Override
        public void start(Ctx ctx) {
            LivingEntity c = ctx.caster();
            float h = ctx.tiered("heal");
            c.heal(h);
            for (var eff : new java.util.ArrayList<>(c.getActiveEffects())) if (!eff.getEffect().value().isBeneficial()) c.removeEffect(eff.getEffect());
            for (LivingEntity e : Fx.around(ctx.level(), c.position(), 6, c)) if (e instanceof Player) e.heal(h * 0.5f);
            ctx.fx("naraka_king").at(c.position().subtract(Fx.flat(ctx.look()).scale(1.5))).dir(Fx.flat(ctx.look())).size(1f).life(40).spawn();
            ctx.sound("cast", c.position(), 1f, 0.6f);
        }

        @Override
        public boolean tick(Ctx ctx) { return false; }
    }

    /**
     * Eight Gates: the Gate of Death. Fifteen seconds of enormous power and red steam; then the body gives out: you're
     * left at one heart and badly weakened. Unlocks Night Guy.
     */
    public static final class Gate8 implements MoveExecutor {
        static final ResourceLocation DMG = ShinobiPath.id("gate8_damage"), SPD = ShinobiPath.id("gate8_speed");
        com.tylermessick.shinobipath.entity.SpellFx fx;

        @Override
        public CastPipeline.Reject precheck(ServerPlayer caster, JutsuDef j) {
            return "strong_fist".equals(caster.getData(ModAttachments.SHINOBI).style) ? CastPipeline.Reject.NONE : CastPipeline.Reject.NEEDS;
        }

        @Override
        public void start(Ctx ctx) {
            LivingEntity c = ctx.caster();
            int life = ctx.i("life_t", 300);
            final long until = ctx.level().getGameTime() + life;
            GATE8.put(c.getUUID(), until);
            SpellKit.modify(c, Attributes.ATTACK_DAMAGE, DMG, ctx.f("damage", 1.5f), AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
            SpellKit.modify(c, Attributes.MOVEMENT_SPEED, SPD, ctx.f("speed", 0.8f), AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
            fx = ctx.fx("gate_steam_eight").follow(c).size(1f).life(life).spawn();
            ctx.fx("air_burst").at(c.position().add(0, 1, 0)).size(4f).life(16).spawn();
            com.tylermessick.shinobipath.move.jutsu.Feel.shake(ctx.level(), c.position(), 1f, 30);
            ctx.sound("cast", c.position(), 1.4f, 0.5f);
            ctx.schedule(life, () -> {
                SpellKit.unmodify(c, Attributes.ATTACK_DAMAGE, DMG);
                SpellKit.unmodify(c, Attributes.MOVEMENT_SPEED, SPD);
                Long still = GATE8.get(c.getUUID());
                GATE8.remove(c.getUUID());
                // cleared early (by the test command): no backlash
                if (still == null || still != until || !c.isAlive()) return;
                TAI_LOCK.put(c.getUUID(), ctx.level().getGameTime() + 12000);
                c.setHealth(1f);
                c.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 2400, 2));
                c.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 2400, 2));
                c.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 2400, 1));
                if (c instanceof ServerPlayer p) p.displayClientMessage(Component.translatable("gate.shinobipath.eight_close").withStyle(ChatFormatting.DARK_RED), false);
            });
        }

        @Override
        public boolean tick(Ctx ctx) { return false; }
    }

    /** Night Guy: with the eighth gate open, one kick that bends the air into a dragon. Leaves a player at 1 HP. */
    public static final class NightGuy implements MoveExecutor {
        Vec3 dir;
        double gone;

        @Override
        public CastPipeline.Reject precheck(ServerPlayer caster, JutsuDef j) {
            return gate8(caster) ? CastPipeline.Reject.NONE : CastPipeline.Reject.NEEDS;
        }

        @Override
        public void start(Ctx ctx) {
            dir = ctx.look();
            ctx.fx("night_guy").follow(ctx.caster()).dir(dir).size(1f).life(20).spawn();
            ctx.sound("cast", ctx.caster().position(), 1.4f, 0.4f);
        }

        @Override
        public boolean tick(Ctx ctx) {
            LivingEntity c = ctx.caster();
            double len = ctx.f("length", 24f), step = Math.min(2.4, len - gone);
            Vec3 from = c.position(), to = from.add(dir.scale(step));
            for (LivingEntity e : SpellKit.swept(ctx.level(), from.add(0, 1, 0), to.add(0, 1, 0), 2.2, c)) {
                if (e.invulnerableTime > 0) continue;
                float dmg = ctx.tiered("damage") * ctx.power();
                if (e instanceof Player) dmg = Math.min(dmg, e.getHealth() - 1f);
                if (dmg > 0) Hit.strike(ctx, e, dmg, Hit.RAW);
                Fx.knock(e, dir.add(0, 0.6, 0), 4.5);
            }
            SpellKit.shove(c, dir.scale(step));
            c.fallDistance = 0;
            gone += step;
            return gone < len && ctx.activeTicks() < 16;
        }
    }

    /**
     * Reaper Death Seal: the Death God's arm reaches through you and tears out the target's soul. Bosses lose a huge
     * part of their life (a tailed beast is torn back to its will); a player is left at 1 HP with their chakra sealed.
     * The price is your own life.
     */
    public static final class Reaper implements MoveExecutor {
        @Override
        public CastPipeline.Reject precheck(ServerPlayer caster, JutsuDef j) {
            return com.tylermessick.shinobipath.village.Arena.inMatch(caster.getUUID()) ? CastPipeline.Reject.STATE : CastPipeline.Reject.NONE;
        }

        @Override
        public void start(Ctx ctx) {
            LivingEntity c = ctx.caster();
            LivingEntity t = Fx.lookTarget(c, ctx.look(), ctx.f("range", 8f));
            ctx.fx("reaper").at(c.position()).dir(Fx.flat(ctx.look())).size(1f).life(50).spawn();
            ctx.sound("cast", c.position(), 1.2f, 0.4f);
            if (t == null) return;
            if (t instanceof Player tp) {
                if (tp.getHealth() > 1) tp.setHealth(1f);
                SEALED.put(tp.getUUID(), ctx.level().getGameTime() + 600);
                if (tp instanceof ServerPlayer sp) { sp.getData(ModAttachments.SHINOBI).chakra = 0; Chakra.sync(sp, true); }
            } else {
                float cut = t.getMaxHealth() * (big(t) ? ctx.f("boss_cut", 0.4f) : 1.1f);
                t.invulnerableTime = 0;
                t.hurt(c.damageSources().magic(), cut);
            }
            ctx.schedule(30, () -> {
                if (c instanceof ServerPlayer p && !p.getAbilities().instabuild && !Dims.inPocket(p)) {
                    p.hurt(p.damageSources().fellOutOfWorld(), Float.MAX_VALUE);
                } else if (!(c instanceof Player)) c.kill();
            });
        }

        @Override
        public boolean tick(Ctx ctx) { return false; }
    }

    /** Wood Golem: a giant armored figure of living wood rises and brings both fists down ahead of you. */
    public static final class Golem implements MoveExecutor {
        @Override
        public void start(Ctx ctx) {
            LivingEntity c = ctx.caster();
            Vec3 f = Fx.flat(ctx.look()), at = c.position().add(f.scale(6));
            ctx.fx("wood_golem").at(c.position().subtract(f.scale(2))).dir(f).size(1f).life(50).spawn();
            ctx.sound("cast", c.position(), 1.2f, 0.6f);
            ctx.schedule(20, () -> {
                for (LivingEntity e : Fx.around(ctx.level(), at, ctx.tiered("radius"), c)) {
                    Hit.strike(ctx, e, ctx.tiered("damage") * ctx.power(), Hit.RAW);
                    Fx.knock(e, new Vec3(0, 1, 0).add(f.scale(0.3)), 1.5);
                    if (e instanceof com.tylermessick.shinobipath.invasion.Bijuu b) b.suppress(100);
                }
                ctx.fx("wood_burst").at(at).size(ctx.tiered("radius")).life(20).spawn();
                com.tylermessick.shinobipath.move.jutsu.Feel.shake(ctx.level(), at, 1f, 20);
            });
        }

        @Override
        public boolean tick(Ctx ctx) { return false; }
    }

    /** Thousand-Armed Kannon: a towering wooden figure behind you, and a storm of giant palms hammering down ahead. */
    public static final class Kannon implements MoveExecutor {
        @Override
        public void start(Ctx ctx) {
            LivingEntity c = ctx.caster();
            Vec3 f = Fx.flat(ctx.look());
            int n = (int) ctx.tiered("hits");
            float r = ctx.f("area", 10f);
            ctx.fx("kannon").at(c.position().subtract(f.scale(4))).dir(f).size(1f).life(n * 4 + 40).spawn();
            ctx.sound("cast", c.position(), 1.4f, 0.4f);
            for (int i = 0; i < n; i++) {
                ctx.schedule(10 + i * 4, () -> {
                    Vec3 at = c.position().add(f.scale(6 + ctx.random().nextDouble() * r)).add(SpellKit.bodyRight(c).scale((ctx.random().nextDouble() - 0.5) * r));
                    Vec3 g = SpellKit.ground(ctx.level(), at);
                    ctx.fx("kannon_palm").at(g).size(2f).life(16).spawn();
                    for (LivingEntity e : Fx.around(ctx.level(), g.add(0, 1, 0), 2.6, c)) {
                        e.invulnerableTime = 0;
                        Hit.strike(ctx, e, ctx.tiered("damage") * ctx.power(), Hit.RAW);
                        Fx.knock(e, new Vec3(0, -0.4, 0), 0.6);
                    }
                });
            }
        }

        @Override
        public boolean tick(Ctx ctx) { return false; }
    }

    /** Preta drinks jutsu; the eighth gate can't be stopped by a lesser blow. */
    @SubscribeEvent
    static void onHurt(LivingIncomingDamageEvent e) {
        LivingEntity v = e.getEntity();
        Long until = PRETA.get(v.getUUID());
        if (until != null && e.getSource().is(com.tylermessick.shinobipath.move.Hit.JUTSU) || until != null && e.getSource().is(com.tylermessick.shinobipath.move.Hit.JUTSU_PIERCE)) {
            e.setCanceled(true);
            if (v instanceof ServerPlayer p) {
                ShinobiData d = p.getData(ModAttachments.SHINOBI);
                d.chakra = Math.min(Chakra.max(d), d.chakra + e.getAmount() * 2);
                Chakra.sync(p, false);
            }
        }
    }
}
