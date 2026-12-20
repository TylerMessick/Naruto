package com.tylermessick.shinobipath.move.war;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.move.Ctx;
import com.tylermessick.shinobipath.move.Executors;
import com.tylermessick.shinobipath.move.Fx;
import com.tylermessick.shinobipath.move.Hit;
import com.tylermessick.shinobipath.move.MoveExecutor;
import com.tylermessick.shinobipath.move.TerrainChange;
import com.tylermessick.shinobipath.move.SpellKit;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 0.9 jutsu (GDD: Rinnegan, Steel Release):
 * <ul>
 *   <li>Chibaku Tensei: a black core flies up over your target and drags the ground and everyone near it into a rough ball
 *   of rock in the sky, then crushes it. The rock falls back and the land heals later.</li>
 *   <li>Steel Skin (toggle): standing still you take no damage at all; on the move, a third less, and you're slower.</li>
 *   <li>Steel Limbs: your arms and legs turn to steel for a while: heavy, armor-cracking blows.</li>
 *   <li>Steel Spear Kick: a straight lunge that drives a steel leg through the first foe in the way.</li>
 * </ul>
 */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID)
public final class WarExecs09 {
    private WarExecs09() {}

    /** Steel Skin holders: game time when they last moved. */
    public static final Map<UUID, Long> STEEL = new ConcurrentHashMap<>();

    public static void register() {
        Executors.register("chibaku_tensei", Chibaku::new);
        Executors.register("steel_skin", SteelSkin::new);
        Executors.register("steel_limbs", SteelLimbs::new);
        Executors.register("steel_spear", SteelSpear::new);
    }

    /** Still for half a second (ten ticks) or longer. */
    public static boolean still(LivingEntity e) {
        Long moved = STEEL.get(e.getUUID());
        return moved != null && e.level().getGameTime() - moved >= 10;
    }

    @SubscribeEvent
    static void onHurt(LivingIncomingDamageEvent e) {
        LivingEntity v = e.getEntity();
        if (!STEEL.containsKey(v.getUUID()) || e.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        if (still(v)) {
            e.setCanceled(true);
            if (v.level() instanceof ServerLevel sl)
                sl.playSound(null, v.blockPosition(), net.minecraft.sounds.SoundEvents.ANVIL_LAND, net.minecraft.sounds.SoundSource.PLAYERS, 0.5f, 1.6f);
        } else e.setAmount(e.getAmount() * 0.67f);
    }

    // ------------------------------------------------------------- Chibaku Tensei

    public static final class Chibaku implements MoveExecutor {
        Vec3 core;
        int life;
        float r;
        final List<UUID> caught = new ArrayList<>();
        com.tylermessick.shinobipath.entity.SpellFx ball;

        @Override
        public void start(Ctx ctx) {
            LivingEntity c = ctx.caster();
            float charge = Math.max(0.35f, ctx.charge());
            Vec3 ground = Fx.lookPoint(c, ctx.look(), ctx.f("range", 40f));
            core = ground.add(0, ctx.f("height", 16f), 0);
            life = ctx.i("life_t", 100);
            r = ctx.tiered("radius") * charge;
            final float r = this.r;
            ctx.fx("chibaku_core").at(c.getEyePosition()).dir(core.subtract(c.getEyePosition()).normalize()).len((float) c.getEyePosition().distanceTo(core)).size(1f).life(14).spawn();
            ball = ctx.fx("chibaku_sphere").at(core).size(r * 0.55f).life(life + 20).spawn();
            ctx.sound("cast", c.position(), 1.4f, 0.4f);
            // the ground under it is torn away (temporary, capped by the server's terrain setting)
            ctx.schedule(10, () -> {
                Map<BlockPos, BlockState> torn = new HashMap<>();
                BlockPos g = BlockPos.containing(ground);
                int R = Math.max(2, Math.round(r * 0.5f));
                for (int x = -R; x <= R; x++) for (int z = -R; z <= R; z++) for (int y = -2; y <= 1; y++)
                    if (x * x + z * z <= R * R && torn.size() < 260) torn.put(g.offset(x, y, z), Blocks.AIR.defaultBlockState());
                TerrainChange.set(ctx.level(), torn, TerrainChange.Mode.config(), c, 6f, 1200);
            });
        }

        @Override
        public boolean tick(Ctx ctx) {
            LivingEntity c = ctx.caster();
            int t = ctx.activeTicks();
            // everyone near the core's shadow is dragged up into it and held
            for (LivingEntity e : Fx.around(ctx.level(), core, r * 1.6, c)) {
                if (!caught.contains(e.getUUID())) caught.add(e.getUUID());
                Vec3 to = core.subtract(e.position());
                if (to.length() > 1.5) e.setDeltaMovement(to.normalize().scale(Math.min(1.2, 0.25 + to.length() * 0.06)));
                else e.setDeltaMovement(Vec3.ZERO);
                e.hurtMarked = true;
                e.fallDistance = 0;
                if (t % 20 == 0) Hit.strike(ctx, e, ctx.tiered("damage") * ctx.power(), Hit.RAW);
            }
            if (t % 20 == 0) ctx.sound("loop", core, 1.2f, 0.5f);
            if (t >= life) {
                // the crush
                for (LivingEntity e : Fx.around(ctx.level(), core, r * 1.2, c)) {
                    Hit.strike(ctx, e, ctx.tiered("crush") * ctx.power(), Hit.RAW);
                    e.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 80, 0));
                }
                ctx.fx("chibaku_crush").at(core).size(r).life(30).spawn();
                ctx.sound("end", core, 2f, 0.5f);
                return false;
            }
            return true;
        }
    }

    // ------------------------------------------------------------- Steel Release

    public static final class SteelSkin implements MoveExecutor {
        static final ResourceLocation SLOW = ShinobiPath.id("steel_skin_slow");
        com.tylermessick.shinobipath.entity.SpellFx fx;
        Vec3 last;

        @Override
        public void start(Ctx ctx) {
            LivingEntity c = ctx.caster();
            STEEL.put(c.getUUID(), ctx.level().getGameTime());
            last = c.position();
            SpellKit.modify(c, Attributes.MOVEMENT_SPEED, SLOW, -0.25, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
            fx = ctx.fx("steel_skin").follow(c).size(1f).life(0).spawn();
            ctx.sound("cast", c.position(), 1f, 0.8f);
        }

        @Override
        public boolean tick(Ctx ctx) {
            LivingEntity c = ctx.caster();
            if (c.position().distanceToSqr(last) > 0.0004) STEEL.put(c.getUUID(), ctx.level().getGameTime());
            last = c.position();
            if (fx != null) fx.setStyle(still(c) ? 1 : 0);
            return true;
        }

        @Override
        public void stop(Ctx ctx, MoveExecutor.StopReason r) {
            STEEL.remove(ctx.caster().getUUID());
            SpellKit.unmodify(ctx.caster(), Attributes.MOVEMENT_SPEED, SLOW);
            if (fx != null) fx.discard();
        }
    }

    public static final class SteelLimbs implements MoveExecutor {
        static final ResourceLocation DMG = ShinobiPath.id("steel_limbs_damage"), KB = ShinobiPath.id("steel_limbs_knock"), ARM = ShinobiPath.id("steel_limbs_armor");

        @Override
        public void start(Ctx ctx) {
            LivingEntity c = ctx.caster();
            int life = (int) ctx.tiered("life_t");
            SpellKit.modify(c, Attributes.ATTACK_DAMAGE, DMG, ctx.tiered("damage"), AttributeModifier.Operation.ADD_VALUE);
            SpellKit.modify(c, Attributes.ATTACK_KNOCKBACK, KB, 1.0, AttributeModifier.Operation.ADD_VALUE);
            SpellKit.modify(c, Attributes.ARMOR, ARM, 6.0, AttributeModifier.Operation.ADD_VALUE);
            ctx.fx("steel_limbs").follow(c).size(1f).life(life).spawn();
            ctx.sound("cast", c.position(), 1f, 1f);
            ctx.schedule(life, () -> {
                SpellKit.unmodify(c, Attributes.ATTACK_DAMAGE, DMG);
                SpellKit.unmodify(c, Attributes.ATTACK_KNOCKBACK, KB);
                SpellKit.unmodify(c, Attributes.ARMOR, ARM);
            });
        }

        @Override
        public boolean tick(Ctx ctx) { return false; }
    }

    public static final class SteelSpear implements MoveExecutor {
        double gone;
        boolean hit;

        @Override
        public void start(Ctx ctx) {
            gone = 0;
            ctx.fx("steel_spear").follow(ctx.caster()).dir(Fx.flat(ctx.look())).size(1f).life(14).spawn();
            ctx.sound("cast", ctx.caster().position(), 1.2f, 0.7f);
        }

        @Override
        public boolean tick(Ctx ctx) {
            LivingEntity c = ctx.caster();
            Vec3 dir = Fx.flat(ctx.look());
            double len = ctx.tiered("range"), step = Math.min(1.6, len - gone);
            Vec3 from = c.position(), to = from.add(dir.scale(step));
            if (!hit) for (LivingEntity e : SpellKit.swept(ctx.level(), from.add(0, 1, 0), to.add(0, 1, 0), 1.4, c)) {
                Hit.strike(ctx, e, ctx.tiered("damage") * ctx.power(), Hit.PIERCE);
                Fx.knock(e, dir.add(0, 0.7, 0), 2.2);
                ctx.fx("steel_spark").at(e.position().add(0, 1, 0)).size(1.2f).life(10).spawn();
                ctx.sound("end", e.position(), 1.2f, 1.2f);
                hit = true;
                break;
            }
            SpellKit.shove(c, dir.scale(step));
            c.fallDistance = 0;
            gone += step;
            return !hit && gone < len && ctx.activeTicks() < 12;
        }
    }
}
