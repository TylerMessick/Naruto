package com.tylermessick.shinobipath.move.war;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.move.Ctx;
import com.tylermessick.shinobipath.move.Executors;
import com.tylermessick.shinobipath.move.Fx;
import com.tylermessick.shinobipath.move.Hit;
import com.tylermessick.shinobipath.move.MoveExecutor;
import com.tylermessick.shinobipath.move.SpellKit;
import com.tylermessick.shinobipath.move.TerrainChange;
import com.tylermessick.shinobipath.move.jutsu.Proj;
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
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 1.1 jutsu, the next generation (GDD: Karma, new generation rare abilities).
 * <ul>
 *   <li>Karma (taken from the Hollow Heir): Karma Absorb drinks jutsu that hit you and stores their power; Karma Release
 *   fires it back as a beam; Karma Mark spreads the seal over your body for thirty seconds of strength and speed.</li>
 *   <li>Iron Sand (rare): lines of black spikes, a giant iron arm, and a wall of black iron.</li>
 *   <li>Purple Lightning (rare): a straight purple bolt, a lightning hound that hunts your target, and a storm of bolts.</li>
 * </ul>
 */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID)
public final class WarExecs11 {
    private WarExecs11() {}

    public static final Map<UUID, Float> KARMA = new ConcurrentHashMap<>();
    public static final Map<UUID, Boolean> ABSORBING = new ConcurrentHashMap<>();
    static final float KARMA_CAP = 80f;

    public static void register() {
        Executors.register("karma_absorb", KarmaAbsorb::new);
        Executors.register("karma_release", KarmaRelease::new);
        Executors.register("karma_mark", KarmaMark::new);
        Executors.register("iron_spikes", IronSpikes::new);
        Executors.register("iron_arm", IronArm::new);
        Executors.register("iron_wall", IronWall::new);
        Executors.register("purple_bolt", PurpleBolt::new);
        Executors.register("lightning_hound", Hound::new);
        Executors.register("purple_storm", Storm::new);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    static void onHurt(LivingIncomingDamageEvent e) {
        LivingEntity v = e.getEntity();
        if (!ABSORBING.containsKey(v.getUUID())) return;
        if (!(e.getSource().is(Hit.JUTSU) || e.getSource().is(Hit.JUTSU_PIERCE))) return;
        KARMA.merge(v.getUUID(), e.getAmount(), (a, b) -> Math.min(KARMA_CAP, a + b));
        e.setCanceled(true);
        if (v.level() instanceof ServerLevel sl)
            sl.playSound(null, v.blockPosition(), net.minecraft.sounds.SoundEvents.BEACON_POWER_SELECT, net.minecraft.sounds.SoundSource.PLAYERS, 0.6f, 1.8f);
    }

    // ------------------------------------------------------------- Karma

    public static final class KarmaAbsorb implements MoveExecutor {
        com.tylermessick.shinobipath.entity.SpellFx fx;

        @Override
        public void start(Ctx ctx) {
            ABSORBING.put(ctx.caster().getUUID(), true);
            fx = ctx.fx("karma_palm").follow(ctx.caster()).size(1f).life(0).spawn();
            ctx.sound("cast", ctx.caster().position(), 1f, 0.8f);
        }

        @Override
        public boolean tick(Ctx ctx) { return true; }

        @Override
        public void stop(Ctx ctx, MoveExecutor.StopReason r) {
            ABSORBING.remove(ctx.caster().getUUID());
            if (fx != null) fx.discard();
        }
    }

    public static final class KarmaRelease implements MoveExecutor {
        @Override
        public void start(Ctx ctx) {
            LivingEntity c = ctx.caster();
            float stored = KARMA.getOrDefault(c.getUUID(), 0f);
            KARMA.remove(c.getUUID());
            float dmg = Math.max(ctx.tiered("damage"), stored * ctx.f("ratio", 1.2f)) * ctx.power();
            Vec3 from = ctx.eye(), to = Fx.rayEnd(c, ctx.look(), ctx.tiered("range"));
            for (LivingEntity e : Fx.line(ctx.level(), from, to, 1.2, c)) {
                Hit.strike(ctx, e, dmg, Hit.PIERCE);
                Fx.knock(e, ctx.look().add(0, 0.3, 0), 1.6);
            }
            ctx.fx("karma_beam").at(from).dir(ctx.look()).len((float) from.distanceTo(to)).size(0.6f + Math.min(1f, stored / KARMA_CAP)).life(14).spawn();
            ctx.sound("cast", c.position(), 1.4f, 0.7f);
        }

        @Override
        public boolean tick(Ctx ctx) { return false; }
    }

    public static final class KarmaMark implements MoveExecutor {
        static final ResourceLocation DMG = ShinobiPath.id("karma_damage"), SPD = ShinobiPath.id("karma_speed");

        @Override
        public void start(Ctx ctx) {
            LivingEntity c = ctx.caster();
            int life = (int) ctx.tiered("life_t");
            SpellKit.modify(c, Attributes.ATTACK_DAMAGE, DMG, 0.4, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
            SpellKit.modify(c, Attributes.MOVEMENT_SPEED, SPD, 0.3, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
            c.addEffect(new MobEffectInstance(MobEffects.JUMP, life, 1, false, false));
            ctx.fx("karma_mark").follow(c).size(1f).life(life).spawn();
            ctx.sound("cast", c.position(), 1.2f, 0.5f);
            ctx.schedule(life, () -> {
                SpellKit.unmodify(c, Attributes.ATTACK_DAMAGE, DMG);
                SpellKit.unmodify(c, Attributes.MOVEMENT_SPEED, SPD);
                c.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 0));
            });
        }

        @Override
        public boolean tick(Ctx ctx) { return false; }
    }

    // ------------------------------------------------------------- Iron Sand

    public static final class IronSpikes implements MoveExecutor {
        @Override
        public void start(Ctx ctx) {
            LivingEntity c = ctx.caster();
            Vec3 dir = Fx.flat(ctx.look());
            List<Vec3> path = Fx.groundPath(ctx.level(), c.position().add(dir), dir, ctx.tiered("range"), 1.2);
            ctx.fx("iron_spikes").at(c.position()).dir(dir).len(ctx.tiered("range")).size(1f).life(30).spawn();
            for (LivingEntity e : Fx.alongGround(ctx.level(), path, 1.1, 2.5, c)) {
                Hit.strike(ctx, e, ctx.tiered("damage") * ctx.power(), Hit.PIERCE);
                Fx.knock(e, new Vec3(0, 1, 0), 0.8);
            }
            ctx.sound("cast", c.position(), 1f, 0.7f);
        }

        @Override
        public boolean tick(Ctx ctx) { return false; }
    }

    public static final class IronArm implements MoveExecutor {
        @Override
        public void start(Ctx ctx) {
            LivingEntity c = ctx.caster();
            Vec3 dir = Fx.flat(ctx.look());
            ctx.fx("iron_arm").follow(c).dir(dir).size(ctx.tiered("reach")).life(18).spawn();
            ctx.schedule(6, () -> {
                for (LivingEntity e : Fx.cone(ctx.level(), c.position().add(0, 1, 0), dir, 50, ctx.tiered("reach"), c)) {
                    Hit.strike(ctx, e, ctx.tiered("damage") * ctx.power(), Hit.MELEE);
                    Fx.knock(e, dir.add(0, 0.4, 0), 1.8);
                }
                ctx.sound("end", c.position(), 1.2f, 0.6f);
            });
            ctx.sound("cast", c.position(), 1f, 0.6f);
        }

        @Override
        public boolean tick(Ctx ctx) { return false; }
    }

    public static final class IronWall implements MoveExecutor {
        @Override
        public void start(Ctx ctx) {
            LivingEntity c = ctx.caster();
            Vec3 dir = Fx.flat(ctx.look()), side = new Vec3(-dir.z, 0, dir.x);
            BlockPos base = BlockPos.containing(c.position().add(dir.scale(3)));
            int w = (int) ctx.tiered("width"), h = (int) ctx.f("height", 4f);
            Map<BlockPos, BlockState> wall = new HashMap<>();
            for (int i = -w / 2; i <= w / 2; i++) for (int y = 0; y < h; y++)
                wall.put(BlockPos.containing(Vec3.atBottomCenterOf(base).add(side.scale(i))).above(y), (i + y) % 2 == 0 ? Blocks.BLACK_CONCRETE.defaultBlockState() : Blocks.BLACKSTONE.defaultBlockState());
            TerrainChange.set(ctx.level(), wall, TerrainChange.Mode.TEMPORARY, c, 0f, (int) ctx.tiered("life_t"));
            ctx.fx("iron_rise").at(Vec3.atBottomCenterOf(base)).dir(dir).size(w).life(12).spawn();
            ctx.sound("cast", c.position(), 1f, 0.5f);
        }

        @Override
        public boolean tick(Ctx ctx) { return false; }
    }

    // ------------------------------------------------------------- Purple Lightning

    public static final class PurpleBolt implements MoveExecutor {
        @Override
        public void start(Ctx ctx) {
            LivingEntity c = ctx.caster();
            Vec3 from = ctx.eye(), to = Fx.rayEnd(c, ctx.look(), ctx.tiered("range"));
            for (LivingEntity e : Fx.line(ctx.level(), from, to, 1.0, c)) {
                Hit.strike(ctx, e, ctx.tiered("damage") * ctx.power(), Hit.RAW);
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 2));
            }
            ctx.fx("purple_bolt").at(from).dir(ctx.look()).len((float) from.distanceTo(to)).size(1f).life(10).spawn();
            ctx.sound("cast", c.position(), 1.2f, 1.4f);
        }

        @Override
        public boolean tick(Ctx ctx) { return false; }
    }

    public static final class Hound implements MoveExecutor {
        @Override
        public void start(Ctx ctx) {
            LivingEntity c = ctx.caster();
            LivingEntity t = Fx.lookTarget(c, ctx.look(), ctx.tiered("range"));
            Vec3 from = c.position().add(0, 0.6, 0), d = Fx.flat(ctx.look());
            Proj p = new Proj(ctx, ctx.fx("lightning_hound").at(from).dir(d).size(0.6f).life(0).spawn(), from, d, 0.9, 0.7f, ctx.tiered("range"));
            p.home = 0.2;
            p.homing = t;
            p.groundHug = true;
            p.onEntity = (pr, e) -> {
                Hit.strike(ctx, e, ctx.tiered("damage") * ctx.power(), Hit.RAW);
                Fx.root(e, (int) ctx.f("stun_t", 30f));
                ctx.fx("purple_burst").at(e.position().add(0, 1, 0)).size(1.4f).life(10).spawn();
            };
            p.start();
            ctx.sound("cast", c.position(), 1f, 1.2f);
        }

        @Override
        public boolean tick(Ctx ctx) { return false; }
    }

    public static final class Storm implements MoveExecutor {
        @Override
        public void start(Ctx ctx) {
            LivingEntity c = ctx.caster();
            Vec3 center = Fx.lookPoint(c, ctx.look(), ctx.f("range", 28f));
            int n = (int) ctx.tiered("bolts");
            List<LivingEntity> foes = Fx.around(ctx.level(), center, ctx.f("radius", 8f), c);
            for (int i = 0; i < n; i++) {
                final Vec3 spot = i < foes.size() ? foes.get(i).position() : Fx.surface(ctx.level(), center.add((i % 3 - 1) * 3, 0, (i / 3 - 1) * 3));
                ctx.fx("purple_mark").at(spot).size(1.2f).life(16).spawn();
                ctx.schedule(16 + i * 3, () -> {
                    ctx.fx("purple_strike").at(spot).size(1f).life(10).spawn();
                    for (LivingEntity e : Fx.around(ctx.level(), spot, 1.8, c)) Hit.strike(ctx, e, ctx.tiered("damage") * ctx.power(), Hit.RAW);
                    ctx.sound("end", spot, 1f, 1.3f);
                });
            }
            ctx.sound("cast", c.position(), 1.2f, 0.9f);
        }

        @Override
        public boolean tick(Ctx ctx) { return false; }
    }
}
