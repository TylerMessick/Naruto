package com.tylermessick.shinobipath.move.war;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.core.ModAttachments;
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
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 1.0 jutsu (GDD: Six Paths Sage Mode, Tenseigan, Jogan).
 * <ul>
 *   <li>Six Paths Sage Mode: a minute of flight, toughness and strength with nine black orbs at your back. In it you can
 *   throw Truth-Seeking Balls, strike with the Six Paths Rasengan and heal anyone you look at.</li>
 *   <li>Tenseigan: Truth-Seeking Balls without the mode, a gravity well that drags foes in and throws them out, and the
 *   golden Tenseigan Chakra Mode (slow fall, speed, orbs that fire on their own).</li>
 *   <li>Jogan: sight that lights up every creature around you through walls, a rift step through anything, and a pair of
 *   linked rifts anyone can walk through.</li>
 * </ul>
 */
public final class WarExecs10 {
    private WarExecs10() {}

    /** Six Paths Sage Mode holders, until game time. */
    public static final Map<UUID, Long> SIX = new ConcurrentHashMap<>();
    public static final Map<UUID, Long> TENSEI = new ConcurrentHashMap<>();

    public static boolean six(LivingEntity e) { Long t = SIX.get(e.getUUID()); return t != null && e.level().getGameTime() < t; }

    public static void register() {
        Executors.register("six_paths_mode", SixMode::new);
        Executors.register("truth_orbs", TruthOrbs::new);
        Executors.register("six_rasengan", SixRasengan::new);
        Executors.register("six_heal", SixHeal::new);
        Executors.register("tenseigan_gravity", Gravity::new);
        Executors.register("tenseigan_mode", TenseiMode::new);
        Executors.register("jogan_sight", JoganSight::new);
        Executors.register("rift_step", RiftStep::new);
        Executors.register("rift_gate", RiftGate::new);
    }

    static CastPipeline.Reject needSix(ServerPlayer p) { return six(p) ? CastPipeline.Reject.NONE : CastPipeline.Reject.NEEDS; }

    // ------------------------------------------------------------- Six Paths Sage Mode

    public static final class SixMode implements MoveExecutor {
        static final ResourceLocation DMG = ShinobiPath.id("six_paths_damage");

        @Override
        public void start(Ctx ctx) {
            LivingEntity c = ctx.caster();
            int life = (int) ctx.tiered("life_t");
            SIX.put(c.getUUID(), ctx.level().getGameTime() + life);
            SpellKit.modify(c, Attributes.ATTACK_DAMAGE, DMG, 0.6, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
            c.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, life, 1, false, false));
            c.addEffect(new MobEffectInstance(MobEffects.REGENERATION, life, 0, false, false));
            if (c instanceof ServerPlayer p) { p.getAbilities().mayfly = true; p.onUpdateAbilities(); }
            ctx.fx("six_paths_orbs").follow(c).size(1f).life(life).spawn();
            ctx.fx("six_paths_cloak").follow(c).size(1f).life(life).spawn();
            ctx.sound("cast", c.position(), 1.4f, 0.6f);
            ctx.schedule(life, () -> {
                SIX.remove(c.getUUID());
                SpellKit.unmodify(c, Attributes.ATTACK_DAMAGE, DMG);
                if (c instanceof ServerPlayer p && !p.isCreative() && !p.isSpectator()) {
                    p.getAbilities().mayfly = false;
                    p.getAbilities().flying = false;
                    p.onUpdateAbilities();
                    p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 100, 0));
                }
            });
        }

        @Override
        public boolean tick(Ctx ctx) { return false; }
    }

    /** Truth-Seeking Balls: black orbs that bend toward your target and pin what they hit. Needs the mode unless it's Tenseigan's. */
    public static final class TruthOrbs implements MoveExecutor {
        @Override
        public CastPipeline.Reject precheck(ServerPlayer caster, JutsuDef j) {
            return j.params().containsKey("need_six") ? needSix(caster) : CastPipeline.Reject.NONE;
        }

        @Override
        public void start(Ctx ctx) {
            int n = (int) ctx.tiered("count");
            LivingEntity target = Fx.lookTarget(ctx.caster(), ctx.look(), ctx.f("range", 32f));
            fire(ctx, n, target);
        }

        static void fire(Ctx ctx, int n, LivingEntity target) {
            Vec3 look = ctx.look();
            for (int i = 0; i < n; i++) {
                final int k = i;
                ctx.schedule(i * 4, () -> {
                    Vec3 side = SpellKit.bodyRight(ctx.caster()).scale((k - (n - 1) / 2.0) * 0.5);
                    Vec3 from = ctx.eye().add(side).add(0, 0.3, 0);
                    Vec3 d = target != null ? target.position().add(0, 1, 0).subtract(from).normalize() : look;
                    Proj p = new Proj(ctx, ctx.fx("truth_orb").at(from).dir(d).size(0.35f).life(0).spawn(), from, d, 1.1, 0.45f, ctx.f("range", 32f));
                    p.home = 0.15;
                    p.homing = target;
                    p.pierce = true;
                    p.onEntity = (pr, e) -> {
                        Hit.strike(ctx, e, ctx.tiered("damage") * ctx.power(), Hit.PIERCE);
                        Fx.root(e, (int) ctx.f("root_t", 20f));
                    };
                    p.start();
                });
            }
            ctx.sound("cast", ctx.caster().position(), 1f, 0.6f);
        }

        @Override
        public boolean tick(Ctx ctx) { return false; }
    }

    public static final class SixRasengan implements MoveExecutor {
        @Override
        public CastPipeline.Reject precheck(ServerPlayer caster, JutsuDef j) { return needSix(caster); }

        @Override
        public void start(Ctx ctx) {
            LivingEntity c = ctx.caster();
            Vec3 at = Fx.lookPoint(c, ctx.look(), ctx.f("reach", 5f));
            ctx.fx("six_rasengan").at(at).dir(ctx.look()).size(ctx.tiered("radius")).life(20).spawn();
            for (LivingEntity e : Blast.burst(ctx, at, ctx.tiered("radius"), ctx.tiered("damage") * ctx.power(), 2.5f)) Fx.root(e, 20);
            ctx.sound("cast", at, 1.4f, 0.7f);
        }

        @Override
        public boolean tick(Ctx ctx) { return false; }
    }

    public static final class SixHeal implements MoveExecutor {
        @Override
        public CastPipeline.Reject precheck(ServerPlayer caster, JutsuDef j) { return needSix(caster); }

        @Override
        public void start(Ctx ctx) {
            LivingEntity c = ctx.caster();
            LivingEntity t = Fx.lookTarget(c, ctx.look(), ctx.f("range", 16f));
            if (!(t instanceof Player)) t = c;
            t.heal(ctx.tiered("heal"));
            for (var eff : new java.util.ArrayList<>(t.getActiveEffects())) if (!eff.getEffect().value().isBeneficial()) t.removeEffect(eff.getEffect());
            t.clearFire();
            ctx.fx("six_heal").follow(t).size(1f).life(30).spawn();
            ctx.sound("cast", t.position(), 1f, 1.4f);
        }

        @Override
        public boolean tick(Ctx ctx) { return false; }
    }

    // ------------------------------------------------------------- Tenseigan

    public static final class Gravity implements MoveExecutor {
        Vec3 core;

        @Override
        public void start(Ctx ctx) {
            core = Fx.lookPoint(ctx.caster(), ctx.look(), ctx.f("range", 16f)).add(0, 1, 0);
            ctx.fx("tensei_well").at(core).size(ctx.tiered("radius")).life(42).spawn();
            ctx.sound("cast", core, 1.2f, 0.6f);
        }

        @Override
        public boolean tick(Ctx ctx) {
            int t = ctx.activeTicks();
            float r = ctx.tiered("radius");
            if (t < 30) {
                for (LivingEntity e : Fx.around(ctx.level(), core, r, ctx.caster())) Fx.pull(e, core, 0.35);
                return true;
            }
            for (LivingEntity e : Fx.around(ctx.level(), core, r * 0.6, ctx.caster())) {
                Hit.strike(ctx, e, ctx.tiered("damage") * ctx.power(), Hit.RAW);
                Fx.knock(e, e.position().subtract(core).normalize().add(0, 0.6, 0), 2.2);
            }
            ctx.fx("tensei_burst").at(core).size(r).life(16).spawn();
            ctx.sound("end", core, 1.4f, 0.8f);
            return false;
        }
    }

    public static final class TenseiMode implements MoveExecutor {
        static final ResourceLocation SPD = ShinobiPath.id("tensei_speed");
        com.tylermessick.shinobipath.entity.SpellFx fx;

        @Override
        public void start(Ctx ctx) {
            LivingEntity c = ctx.caster();
            TENSEI.put(c.getUUID(), Long.MAX_VALUE);
            SpellKit.modify(c, Attributes.MOVEMENT_SPEED, SPD, 0.3, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
            fx = ctx.fx("tensei_cloak").follow(c).size(1f).life(0).spawn();
            ctx.sound("cast", c.position(), 1.2f, 1.1f);
        }

        @Override
        public boolean tick(Ctx ctx) {
            LivingEntity c = ctx.caster();
            c.fallDistance = 0;
            if (!c.onGround() && c.getDeltaMovement().y < -0.15) c.setDeltaMovement(c.getDeltaMovement().multiply(1, 0.6, 1));
            if (ctx.activeTicks() % (int) ctx.f("fire_t", 40f) == 0) {
                LivingEntity near = null;
                double best = 400;
                for (LivingEntity e : Fx.around(ctx.level(), c.position(), 16, c)) {
                    if (e instanceof Player pl && pl.isCreative()) continue;
                    double d = e.distanceToSqr(c);
                    if (d < best && e instanceof net.minecraft.world.entity.monster.Enemy || d < best && c.getLastHurtByMob() == e) { best = d; near = e; }
                }
                if (near != null) TruthOrbs.fire(ctx, 1, near);
            }
            return true;
        }

        @Override
        public void stop(Ctx ctx, MoveExecutor.StopReason r) {
            TENSEI.remove(ctx.caster().getUUID());
            SpellKit.unmodify(ctx.caster(), Attributes.MOVEMENT_SPEED, SPD);
            if (fx != null) fx.discard();
        }
    }

    // ------------------------------------------------------------- Jogan

    public static final class JoganSight implements MoveExecutor {
        com.tylermessick.shinobipath.entity.SpellFx fx;

        @Override
        public void start(Ctx ctx) {
            fx = ctx.fx("jogan_eye").follow(ctx.caster()).size(1f).life(0).spawn();
            ctx.sound("cast", ctx.caster().position(), 1f, 1.5f);
        }

        @Override
        public boolean tick(Ctx ctx) {
            LivingEntity c = ctx.caster();
            if (ctx.activeTicks() % 20 == 0) {
                c.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 260, 0, false, false));
                for (LivingEntity e : ctx.level().getEntitiesOfClass(LivingEntity.class, c.getBoundingBox().inflate(ctx.tiered("radius")), e -> e != c))
                    e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 30, 0, false, false));
            }
            return true;
        }

        @Override
        public void stop(Ctx ctx, MoveExecutor.StopReason r) {
            ctx.caster().removeEffect(MobEffects.NIGHT_VISION);
            if (fx != null) fx.discard();
        }
    }

    /** A step through a rift: straight to where you look, through walls, onto the nearest open ground. */
    public static final class RiftStep implements MoveExecutor {
        @Override
        public void start(Ctx ctx) {
            LivingEntity c = ctx.caster();
            Vec3 from = c.position();
            Vec3 to = open(ctx, c.getEyePosition().add(ctx.look().scale(ctx.tiered("range"))));
            if (to == null) return;
            ctx.fx("rift").at(from.add(0, 1, 0)).size(1.2f).life(16).spawn();
            Fx.teleport(c, to);
            c.fallDistance = 0;
            ctx.fx("rift").at(to.add(0, 1, 0)).size(1.2f).life(16).spawn();
            ctx.sound("cast", to, 1f, 1.2f);
        }

        /** Nearest spot at or below {@code p} where a body fits, scanning a few blocks down then up. */
        static Vec3 open(Ctx ctx, Vec3 p) {
            BlockPos b = BlockPos.containing(p);
            for (int dy = 0; dy <= 6; dy++) for (int s = -1; s <= 1; s += 2) {
                BlockPos q = b.offset(0, dy * s, 0);
                if (ctx.level().getBlockState(q).isAir() && ctx.level().getBlockState(q.above()).isAir() && !ctx.level().getBlockState(q.below()).isAir())
                    return Vec3.atBottomCenterOf(q);
            }
            return null;
        }

        @Override
        public boolean tick(Ctx ctx) { return false; }
    }

    /** Two linked rifts: one in front of you and one where you look. Anyone who steps into one comes out of the other. */
    public static final class RiftGate implements MoveExecutor {
        Vec3 a, b;
        final Map<UUID, Long> recent = new HashMap<>();

        @Override
        public void start(Ctx ctx) {
            LivingEntity c = ctx.caster();
            a = c.position().add(Fx.flat(ctx.look()).scale(2));
            Vec3 far = RiftStep.open(ctx, Fx.lookPoint(c, ctx.look(), ctx.tiered("range")));
            b = far != null ? far : a;
            int life = (int) ctx.tiered("life_t");
            ctx.fx("rift_portal").at(a.add(0, 1, 0)).size(1f).life(life).spawn();
            ctx.fx("rift_portal").at(b.add(0, 1, 0)).size(1f).life(life).spawn();
            ctx.data();
            ctx.sound("cast", a, 1.2f, 0.9f);
        }

        @Override
        public boolean tick(Ctx ctx) {
            long now = ctx.level().getGameTime();
            for (int side = 0; side < 2; side++) {
                Vec3 from = side == 0 ? a : b, to = side == 0 ? b : a;
                for (Entity e : ctx.level().getEntitiesOfClass(LivingEntity.class, new AABB(from, from).inflate(0.8, 1.5, 0.8))) {
                    Long last = recent.get(e.getUUID());
                    if (last != null && now - last < 30) continue;
                    recent.put(e.getUUID(), now);
                    Fx.teleport(e, to);
                    e.fallDistance = 0;
                }
            }
            return ctx.activeTicks() < (int) ctx.tiered("life_t");
        }
    }

    static boolean unused() { return ModAttachments.SHINOBI == null; }
}
