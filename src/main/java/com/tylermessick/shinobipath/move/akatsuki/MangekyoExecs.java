package com.tylermessick.shinobipath.move.akatsuki;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.entity.SpellFx;
import com.tylermessick.shinobipath.move.Ctx;
import com.tylermessick.shinobipath.move.Executors;
import com.tylermessick.shinobipath.move.Fx;
import com.tylermessick.shinobipath.move.Hit;
import com.tylermessick.shinobipath.move.Mastery;
import com.tylermessick.shinobipath.move.MoveExecutor;
import com.tylermessick.shinobipath.move.SpellKit;
import com.tylermessick.shinobipath.move.jutsu.Feel;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Mangekyo Sharingan powers (GDD 0.5): Amaterasu, Tsukuyomi, Susanoo and Blaze Release: Kagutsuchi. */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID)
public final class MangekyoExecs {
    private MangekyoExecs() {}

    public static void register() {
        Executors.register("amaterasu", Amaterasu::new);
        Executors.register("tsukuyomi", Tsukuyomi::new);
        Executors.register("susanoo", Susanoo::new);
        Executors.register("kagutsuchi", Kagutsuchi::new);
    }

    /** Black flames burning on an entity: ticks left and damage per second; water does not put them out. */
    record Burn(LivingEntity source, long until, float dps) {}
    static final Map<LivingEntity, Burn> BURNING = new ConcurrentHashMap<>();

    public static void blackFire(Ctx ctx, LivingEntity e, int ticks, float dps) {
        BURNING.put(e, new Burn(ctx.caster(), ctx.level().getGameTime() + ticks, dps));
        SpellFx f = ctx.fx("amaterasu_flame").follow(e).size(e.getBbWidth() + 0.3f).life(ticks).spawn();
    }

    @SubscribeEvent
    static void tick(ServerTickEvent.Post e) {
        if (BURNING.isEmpty()) return;
        long now = e.getServer().overworld().getGameTime();
        BURNING.entrySet().removeIf(en -> {
            LivingEntity v = en.getKey();
            Burn b = en.getValue();
            if (!v.isAlive() || now > b.until()) return true;
            if (now % 20 == 0) {
                v.invulnerableTime = 0;
                v.hurt(v.damageSources().indirectMagic(b.source(), b.source()), b.dps());
            }
            return false;
        });
    }

    /** Amaterasu: black flames ignite on whatever you look at, and on the ground around it. */
    public static final class Amaterasu implements MoveExecutor {
        @Override
        public void start(Ctx ctx) {
            LivingEntity c = ctx.caster();
            LivingEntity t = Fx.lookTarget(c, ctx.look(), ctx.f("range", 32f) * ctx.range());
            Vec3 at = t != null ? t.position() : SpellKit.ground(ctx.level(), Fx.lookPoint(c, ctx.look(), ctx.f("range", 32f)));
            int burn = (int) ctx.tiered("burn_t");
            float dps = ctx.tiered("damage") * ctx.power();
            if (t != null) blackFire(ctx, t, burn, dps);
            for (LivingEntity e : Fx.around(ctx.level(), at, 2.5, c)) if (e != t) blackFire(ctx, e, burn / 2, dps * 0.6f);
            ctx.fx("black_fire_tiles").at(at).size(2.5f).life(burn / 2).spawn();
            ctx.fx("mangekyo_eye").follow(c).size(1f).life(20).spawn();
            Eyes.wear(c, ctx.f("eyesight", 6f));
            c.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 40, 0, true, false));
            ctx.sound("cast", at, 1f, 0.6f);
        }

        @Override
        public boolean tick(Ctx ctx) { return false; }
    }

    /** Tsukuyomi: meet the target's eyes; they stand frozen and blind in your world while their mind is torn. */
    public static final class Tsukuyomi implements MoveExecutor {
        LivingEntity t;
        int hold, broke;
        boolean wasSneaking;

        @Override
        public void start(Ctx ctx) {
            LivingEntity c = ctx.caster();
            t = Fx.lookTarget(c, ctx.look(), ctx.f("range", 16f));
            ctx.fx("mangekyo_eye").follow(c).size(1f).life(30).spawn();
            Eyes.wear(c, ctx.f("eyesight", 8f));
            if (t == null) return;
            hold = (int) ctx.tiered("hold_t");
            // the Sharingan and Byakugan see through genjutsu: the trap breaks in a second
            if (t instanceof net.minecraft.server.level.ServerPlayer tp && com.tylermessick.shinobipath.move.chunin.Eyes.resistsGenjutsu(tp)) hold = 20;
            Fx.root(t, hold);
            // 0.7: a player caught for real is pulled into the Tsukuyomi world for the length of the hold
            if (hold > 20 && t instanceof net.minecraft.server.level.ServerPlayer && com.tylermessick.shinobipath.core.Versions.live("0.7"))
                com.tylermessick.shinobipath.move.war.Dims.send(t, com.tylermessick.shinobipath.move.war.Dims.TSUKUYOMI, new Vec3(0.5, 64, -8.5), hold);
            t.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, hold, 0));
            t.addEffect(new MobEffectInstance(MobEffects.DARKNESS, hold, 0));
            t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, hold, 9));
            ctx.fx("tsukuyomi").follow(t).size(t.getBbHeight()).life(hold).spawn();
            ctx.sound("cast", t.position(), 1f, 0.5f);
        }

        @Override
        public boolean tick(Ctx ctx) {
            if (t == null || !t.isAlive()) return false;
            int k = ctx.activeTicks();
            // the escape (GDD: Tsukuyomi QTE): a caught player taps sneak to tear free; every tap cuts the hold short
            if (t instanceof net.minecraft.server.level.ServerPlayer tp && hold > 20) {
                boolean sn = tp.isShiftKeyDown();
                if (sn && !wasSneaking) {
                    broke += 8;
                    tp.level().playSound(null, tp.blockPosition(), net.minecraft.sounds.SoundEvents.GLASS_HIT, net.minecraft.sounds.SoundSource.PLAYERS, 0.6f, 0.6f + broke * 0.004f);
                }
                wasSneaking = sn;
                int left = Math.max(0, hold - k - broke);
                tp.displayClientMessage(net.minecraft.network.chat.Component.translatable("mangekyo.shinobipath.tsukuyomi_qte", (left + 19) / 20)
                        .withStyle(net.minecraft.ChatFormatting.DARK_RED), true);
                if (left <= 0) {
                    tp.removeEffect(MobEffects.BLINDNESS);
                    tp.removeEffect(MobEffects.DARKNESS);
                    tp.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
                    Fx.unroot(tp);
                    if (tp.level().dimension() == com.tylermessick.shinobipath.move.war.Dims.TSUKUYOMI) com.tylermessick.shinobipath.move.war.Dims.bringBack(tp);
                    tp.displayClientMessage(net.minecraft.network.chat.Component.translatable("mangekyo.shinobipath.tsukuyomi_broken").withStyle(net.minecraft.ChatFormatting.GOLD), true);
                    return false;
                }
            }
            if (k % 20 == 10) {
                Hit.strike(ctx, t, ctx.tiered("damage") * ctx.power() * 20f / Math.max(20, hold), Hit.RAW);
                t.invulnerableTime = 0;
            }
            return k < hold;
        }
    }

    /** Who stands inside a Susanoo and how strong it is (stage 1 ribcage, 2 skeletal with an arm, 3 warrior with sword). */
    static final Map<UUID, Integer> SUSANOO = new ConcurrentHashMap<>();

    public static int susanoo(LivingEntity e) { return SUSANOO.getOrDefault(e.getUUID(), 0); }

    /** Bosses keep a Susanoo up for good. */
    public static void giveSusanoo(LivingEntity e, int stage) { SUSANOO.put(e.getUUID(), stage); }

    /** Susanoo (toggle): the spectral warrior grows with mastery; it soaks damage, and its arm and sword strike foes nearby. */
    public static final class Susanoo implements MoveExecutor {
        SpellFx fx;
        int stage;
        float worn;

        @Override
        public void start(Ctx ctx) {
            stage = ctx.tier() >= Mastery.MASTER ? 3 : ctx.tier() >= 2 ? 2 : 1;
            // Perfect Susanoo (0.7): the Eternal Mangekyo at full mastery raises the whole armored giant
            if (stage == 3 && ctx.data() != null && ctx.data().eternal() && com.tylermessick.shinobipath.core.Versions.live("0.7")) stage = 4;
            SUSANOO.put(ctx.caster().getUUID(), stage);
            fx = ctx.fx(stage == 4 ? "perfect_susanoo" : "susanoo").follow(ctx.caster()).size(1f).style(stage).life(0).spawn();
            ctx.fx("air_burst").at(ctx.caster().position().add(0, 1, 0)).size(2.4f).life(14).spawn();
            ctx.sound("cast", ctx.caster().position(), 1f, 0.7f);
        }

        @Override
        public boolean tick(Ctx ctx) {
            LivingEntity c = ctx.caster();
            int t = ctx.activeTicks();
            worn += ctx.f("eyesight_per_s", 0.25f) / 20f;
            if (worn >= 1f) { Eyes.wear(c, worn); worn = 0; }
            if (stage == 4) {
                c.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 30, 0, false, false));
                c.addEffect(new MobEffectInstance(MobEffects.JUMP, 30, 3, false, false));
                if (t % 20 == 0) {
                    List<LivingEntity> near = Fx.around(ctx.level(), c.position().add(0, 2, 0), 11, c);
                    for (LivingEntity v : near) {
                        Hit.strike(ctx, v, 26f * ctx.power(), Hit.PIERCE);
                        Fx.knock(v, v.position().subtract(c.position()).normalize().add(0, 0.5, 0), 2.2);
                    }
                    if (!near.isEmpty()) { fx.setStyle(14); ctx.sound("impact", c.position(), 1.2f, 0.5f);
                        com.tylermessick.shinobipath.move.Scheduler.schedule(10, () -> { if (!fx.isRemoved()) fx.setStyle(4); }); }
                }
                return t < 1200;
            }
            if (stage >= 2 && t % (stage == 3 ? 24 : 34) == 0) {
                List<LivingEntity> near = Fx.around(ctx.level(), c.position().add(0, 1, 0), stage == 3 ? 6.5 : 5, c);
                if (!near.isEmpty()) {
                    LivingEntity v = near.get(0);
                    Hit.strike(ctx, v, (stage == 3 ? 16f : 9f) * ctx.power(), stage == 3 ? Hit.PIERCE : Hit.MELEE);
                    Fx.knock(v, v.position().subtract(c.position()).normalize().add(0, 0.4, 0), 1.4);
                    fx.setStyle(stage + 10);
                    ctx.sound("impact", v.position(), 0.9f, 0.7f);
                    com.tylermessick.shinobipath.move.Scheduler.schedule(8, () -> { if (!fx.isRemoved()) fx.setStyle(stage); });
                }
            }
            return true;
        }

        @Override
        public void stop(Ctx ctx, StopReason r) {
            SUSANOO.remove(ctx.caster().getUUID());
            if (fx != null) fx.discard();
        }
    }

    @SubscribeEvent
    static void shield(LivingIncomingDamageEvent e) {
        int s = susanoo(e.getEntity());
        if (s == 0 || e.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        e.setAmount(e.getAmount() * (s == 4 ? 0.15f : s == 3 ? 0.3f : s == 2 ? 0.45f : 0.6f));
    }

    /** Blaze Release: Kagutsuchi: black flames shaped into a line of spikes that tears up the ground ahead. */
    public static final class Kagutsuchi implements MoveExecutor {
        @Override
        public void start(Ctx ctx) {
            LivingEntity c = ctx.caster();
            Vec3 dir = Fx.flat(ctx.look());
            float len = ctx.tiered("length");
            List<Vec3> path = Fx.groundPath(ctx.level(), c.position().add(dir.scale(1.5)), dir, len, 1.2);
            ctx.fx("kagutsuchi").at(c.position()).dir(dir).len(len).size(ctx.f("width", 2.5f)).life(40).spawn();
            for (LivingEntity e : Fx.alongGround(ctx.level(), path, ctx.f("width", 2.5f), 4, c)) {
                Hit.strike(ctx, e, ctx.tiered("damage") * ctx.power(), Hit.PIERCE);
                blackFire(ctx, e, ctx.i("burn_t", 160), 2f * ctx.power());
                e.setDeltaMovement(0, 0.7, 0);
                e.hurtMarked = true;
            }
            Eyes.wear(c, ctx.f("eyesight", 6f));
            Feel.shake(ctx.level(), c.position(), 0.8f, 24);
            ctx.sound("cast", c.position(), 1f, 0.5f);
        }

        @Override
        public boolean tick(Ctx ctx) { return false; }
    }
}
