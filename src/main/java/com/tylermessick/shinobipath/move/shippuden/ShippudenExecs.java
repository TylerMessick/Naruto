package com.tylermessick.shinobipath.move.shippuden;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.data.JutsuDef;
import com.tylermessick.shinobipath.entity.SpellFx;
import com.tylermessick.shinobipath.move.CastPipeline;
import com.tylermessick.shinobipath.move.Ctx;
import com.tylermessick.shinobipath.move.Executors;
import com.tylermessick.shinobipath.move.Fx;
import com.tylermessick.shinobipath.move.Hit;
import com.tylermessick.shinobipath.move.MoveExecutor;
import com.tylermessick.shinobipath.move.SpellKit;
import com.tylermessick.shinobipath.move.TerrainChange;
import com.tylermessick.shinobipath.move.chunin.GatesExec;
import com.tylermessick.shinobipath.move.jutsu.Feel;
import com.tylermessick.shinobipath.core.Chakra;
import com.tylermessick.shinobipath.core.ShinobiData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** 0.4 moves: Gate 6 taijutsu, Wood Release, Lava Release, Boil Release. */
public final class ShippudenExecs {
    private ShippudenExecs() {}

    public static void register() {
        Executors.register("peacock", Peacock::new);
        Executors.register("pillar_house", PillarHouse::new);
        Executors.register("deep_forest", DeepForest::new);
        Executors.register("wood_dragon", WoodDragon::new);
        Executors.register("melting", Melting::new);
        Executors.register("acid_mist", AcidMist::new);
        Executors.register("unrivaled", Unrivaled::new);
        Executors.register("chidori_stream", ChidoriStream::new);
    }

    /** Morning Peacock: a fan of burning fists in front of you, many quick hits, then a final burst. Needs gates 4 to 6 open. */
    public static final class Peacock implements MoveExecutor {
        int hits;
        List<LivingEntity> caught = List.of();

        @Override
        public CastPipeline.Reject precheck(ServerPlayer caster, JutsuDef j) {
            return GatesExec.high(caster) ? CastPipeline.Reject.NONE : CastPipeline.Reject.NEEDS;
        }

        @Override
        public void start(Ctx ctx) {
            hits = ctx.i("hits", 12);
            ctx.fx("peacock_fists").follow(ctx.caster()).dir(ctx.look()).len(ctx.f("reach", 7f)).size(1f).life(hits * 2 + 14).spawn();
        }

        @Override
        public boolean tick(Ctx ctx) {
            int t = ctx.activeTicks();
            LivingEntity c = ctx.caster();
            Vec3 look = SpellKit.look(ctx);
            if (t % 2 == 0 && t / 2 < hits) {
                caught = Fx.cone(ctx.level(), ctx.eye(), look, ctx.f("cone", 40), ctx.f("reach", 7f), c);
                for (LivingEntity e : caught) {
                    Hit.strike(ctx, e, ctx.tiered("damage") * ctx.power() * 0.6f, Hit.MELEE);
                    e.invulnerableTime = 0;
                    e.igniteForTicks(ctx.i("burn_t", 60));
                    e.setDeltaMovement(look.scale(0.15).add(0, 0.05, 0));
                }
                if (t % 6 == 0) ctx.sound("travel", c.position(), 0.6f, 1.4f);
            }
            if (t == hits * 2 + 2) {
                for (LivingEntity e : Fx.cone(ctx.level(), ctx.eye(), look, ctx.f("cone", 40), ctx.f("reach", 7f) + 1, c)) {
                    Hit.strike(ctx, e, ctx.tiered("damage") * ctx.power() * 2.5f, Hit.MELEE);
                    Fx.knock(e, look.add(0, 0.4, 0), 2.2);
                }
                ctx.fx("peacock_burst").at(ctx.eye().add(look.scale(ctx.f("reach", 7f) * 0.6))).dir(look).size(2.4f).life(16).spawn();
                ctx.sound("impact", c.position(), 1f, 0.9f);
                Feel.shake(ctx.level(), c.position(), 0.7f, 16);
                c.setHealth(Math.max(2f, c.getHealth() - ctx.f("self_hp", 3f)));
                return false;
            }
            return true;
        }
    }

    /** Chidori Stream: lightning out of the whole body; everything close is shocked and stunned. Stronger under Curse Mark 2. */
    public static final class ChidoriStream implements MoveExecutor {
        @Override
        public void start(Ctx ctx) {
            LivingEntity c = ctx.caster();
            float r = ctx.tiered("radius"), mult = com.tylermessick.shinobipath.invasion.RareExecs.Curse.CM2.contains(c.getUUID()) ? 1.5f : 1f;
            ctx.fx("chidori_stream").at(c.position()).size(r).life(16).spawn();
            for (LivingEntity e : Fx.around(ctx.level(), c.position().add(0, 1, 0), r, c)) {
                Hit.strike(ctx, e, ctx.tiered("damage") * ctx.power() * mult, Hit.RAW);
                Fx.root(e, ctx.i("stun_t", 40));
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ctx.i("stun_t", 40), 3));
            }
            ctx.sound("cast", c.position(), 1f, 1.4f);
            ctx.sound("impact", c.position(), 0.8f, 1.6f);
            Feel.shake(ctx.level(), c.position(), 0.6f, 12);
        }

        @Override
        public boolean tick(Ctx ctx) { return false; }
    }

    /** Four Pillar House: a wooden house grows up around the caster; allies inside heal. Sinks away after its life. */
    public static final class PillarHouse implements MoveExecutor {
        BlockPos base;
        int life;

        @Override
        public void start(Ctx ctx) {
            LivingEntity c = ctx.caster();
            base = BlockPos.containing(SpellKit.ground(ctx.level(), c.position()));
            life = ctx.i("life_t", 2400);
            Map<BlockPos, BlockState> m = new HashMap<>();
            BlockState log = Blocks.STRIPPED_OAK_LOG.defaultBlockState(), plank = Blocks.OAK_PLANKS.defaultBlockState(),
                    roof = Blocks.SPRUCE_SLAB.defaultBlockState(), window = Blocks.OAK_FENCE.defaultBlockState();
            Direction face = c.getDirection();
            for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) for (int y = 0; y <= 4; y++) {
                boolean corner = Math.abs(x) == 3 && Math.abs(z) == 3, wall = Math.abs(x) == 3 || Math.abs(z) == 3;
                BlockPos p = base.offset(x, y, z);
                BlockState s;
                if (y == 4) s = (Math.abs(x) + Math.abs(z)) % 2 == 0 ? plank : roof;
                else if (corner) s = log;
                else if (wall) {
                    boolean door = (face.getStepX() * x + face.getStepZ() * z == 3) && Math.abs(face.getStepX() == 0 ? x : z) <= 0 && y < 2;
                    s = door ? Blocks.AIR.defaultBlockState() : y == 1 && (x + z) % 2 == 0 ? window : plank;
                } else s = y == 0 ? null : Blocks.AIR.defaultBlockState();
                if (s == null) continue;
                if (y == 0 && !wall) continue;
                BlockState cur = ctx.level().getBlockState(p);
                if (s.isAir() ? !cur.canBeReplaced() : !cur.canBeReplaced() && !cur.is(Blocks.SHORT_GRASS)) continue;
                if (!s.isAir()) m.put(p, s);
            }
            for (int y = 5; y <= 6; y++) for (int x = -2 + (y - 5); x <= 2 - (y - 5); x++) for (int z = -2 + (y - 5); z <= 2 - (y - 5); z++)
                if (ctx.level().getBlockState(base.offset(x, y, z)).canBeReplaced()) m.put(base.offset(x, y, z), Blocks.SPRUCE_PLANKS.defaultBlockState());
            m.put(base.offset(0, 3, 0), Blocks.LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true));
            TerrainChange.set(ctx.level(), m, TerrainChange.Mode.TEMPORARY, c, 0f, life);
            ctx.fx("wood_burst").at(Vec3.atBottomCenterOf(base)).size(3.5f).life(24).spawn();
            ctx.sound("cast", c.position(), 1f, 0.8f);
            Feel.shake(ctx.level(), c.position(), 0.5f, 12);
        }

        @Override
        public boolean tick(Ctx ctx) {
            // the house stands on its own: healing runs as a background task so the caster is free to act at once
            if (ctx.i("regen", 1) > 0) {
                LivingEntity c = ctx.caster();
                net.minecraft.server.level.ServerLevel lvl = ctx.level();
                BlockPos at = base;
                com.tylermessick.shinobipath.move.Scheduler.repeat(40, Math.min(life, 2400) / 40, k -> {
                    for (LivingEntity e : lvl.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(at).inflate(3, 4, 3).move(0, 2, 0),
                            e -> e.isAlive() && (e == c || e instanceof Player || e.isAlliedTo(c))))
                        e.heal(1.5f);
                });
            }
            return false;
        }
    }

    /** Deep Forest Emergence: a field of trees bursts up at the aim point, spearing then binding everyone inside. */
    public static final class DeepForest implements MoveExecutor {
        @Override
        public void start(Ctx ctx) {
            LivingEntity c = ctx.caster();
            Vec3 at = SpellKit.ground(ctx.level(), Fx.lookPoint(c, ctx.look(), ctx.f("range", 24f)));
            float r = ctx.tiered("radius");
            Random rnd = new Random(ctx.level().getGameTime());
            Map<BlockPos, BlockState> m = new HashMap<>();
            int trees = Math.round(r * 2.2f);
            for (int i = 0; i < trees; i++) {
                double a = rnd.nextDouble() * Math.PI * 2, d = Math.sqrt(rnd.nextDouble()) * r;
                BlockPos b = BlockPos.containing(SpellKit.ground(ctx.level(), at.add(Math.cos(a) * d, 0, Math.sin(a) * d)));
                int h = 4 + rnd.nextInt(4);
                for (int y = 0; y < h; y++) if (ctx.level().getBlockState(b.above(y)).canBeReplaced()) m.put(b.above(y), Blocks.OAK_LOG.defaultBlockState());
                for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) for (int y = h - 1; y <= h; y++) {
                    BlockPos l = b.offset(dx, y, dz);
                    if ((dx != 0 || dz != 0 || y == h) && ctx.level().getBlockState(l).canBeReplaced())
                        m.put(l, Blocks.OAK_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true));
                }
            }
            TerrainChange.set(ctx.level(), m, TerrainChange.Mode.TEMPORARY, c, 0f, ctx.i("restore_t", 400));
            ctx.fx("wood_burst").at(at).size(r).life(30).spawn();
            for (LivingEntity e : Fx.around(ctx.level(), at, r, c)) {
                Hit.strike(ctx, e, ctx.tiered("damage") * ctx.power(), Hit.PIERCE);
                Fx.root(e, ctx.i("root_t", 60));
                ctx.fx("wood_bind").follow(e).size(e.getBbWidth() + 0.4f).life(ctx.i("root_t", 60)).spawn();
            }
            ctx.sound("cast", at, 1.2f, 0.7f);
            Feel.shake(ctx.level(), at, 0.9f, 28);
        }

        @Override
        public boolean tick(Ctx ctx) { return false; }
    }

    /** Wood Dragon: a dragon of wood coils out to the target and wraps it, crushing and draining chakra while it holds. */
    public static final class WoodDragon implements MoveExecutor {
        LivingEntity held;
        Vec3 head;
        SpellFx fx;

        @Override
        public void start(Ctx ctx) {
            LivingEntity c = ctx.caster();
            head = c.position().add(Fx.flat(ctx.look()).scale(1.5)).add(0, 0.5, 0);
            held = Fx.lookTarget(c, ctx.look(), ctx.f("range", 30f) * ctx.range());
            fx = ctx.fx("wood_dragon").at(c.position()).dir(ctx.look()).size(1.2f).life(ctx.i("life_t", 120) + 20).spawn();
            ctx.sound("cast", c.position(), 1f, 0.6f);
        }

        @Override
        public boolean tick(Ctx ctx) {
            int t = ctx.activeTicks();
            LivingEntity c = ctx.caster();
            if (held == null || !held.isAlive()) {
                // no target: the dragon lunges straight ahead and strikes whatever it passes
                Vec3 end = c.position().add(ctx.look().scale(Math.min(t * 1.2, ctx.f("range", 30f))));
                for (LivingEntity e : Fx.around(ctx.level(), end, 2, c)) { Hit.strike(ctx, e, ctx.tiered("damage") * ctx.power() * 0.5f, Hit.RAW); held = e; }
                if (fx != null) fx.setLen((float) end.distanceTo(c.position()));
                return t < 30;
            }
            Vec3 to = held.position().add(0, held.getBbHeight() * 0.5, 0);
            if (fx != null) { fx.setLen((float) to.distanceTo(c.position())); fx.setDir(to.subtract(c.position()).normalize()); fx.setStyle(1); }
            int holdT = ctx.i("hold_t", 80);
            if (t < 12) return true;
            Fx.root(held, 10);
            if (held.isVehicle()) held.ejectPassengers();
            if (t % 20 == 0) {
                Hit.strike(ctx, held, ctx.tiered("damage") * ctx.power() * 20f / holdT, Hit.RAW);
                held.invulnerableTime = 0;
                if (held instanceof Player p) {
                    ShinobiData d = p.getData(ModAttachments.SHINOBI);
                    d.chakra = Math.max(0, d.chakra - ctx.f("drain", 3f) * 4);
                    if (p instanceof ServerPlayer sp) Chakra.sync(sp, false);
                }
                // the wood holds a tailed beast too: its cloak is pressed out while it's wrapped
                if (held instanceof com.tylermessick.shinobipath.invasion.Bijuu b) b.suppress(40);
                ctx.sound("travel", to, 0.8f, 0.7f);
            }
            return t < 12 + holdT;
        }

        @Override
        public void stop(Ctx ctx, StopReason r) {
            if (fx != null && !fx.isRemoved()) fx.setLife(fx.tickCount + 10);
        }
    }

    /** Melting Apparition: a rolling wave of lava down a ground path; burns, strips armor, leaves magma that cools. */
    public static final class Melting implements MoveExecutor {
        List<Vec3> path;
        Vec3 dir;

        @Override
        public void start(Ctx ctx) {
            dir = Fx.flat(ctx.look());
            path = Fx.groundPath(ctx.level(), ctx.caster().position().add(dir.scale(1.5)), dir, ctx.tiered("length"), 1.0);
            ctx.fx("lava_wave").at(ctx.caster().position()).dir(dir).len(ctx.tiered("length")).size(ctx.f("width", 5f)).life(path.size() + 30).spawn();
        }

        @Override
        public boolean tick(Ctx ctx) {
            int t = ctx.activeTicks();
            if (t >= path.size()) return false;
            Vec3 p = path.get(t);
            float w = ctx.f("width", 5f);
            for (LivingEntity e : Fx.around(ctx.level(), p, w * 0.6, ctx.caster())) {
                if (e.invulnerableTime > 10) continue;
                Hit.strike(ctx, e, ctx.tiered("damage") * ctx.power() * 0.35f, Hit.RAW);
                e.igniteForTicks(100);
                e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ctx.i("armor_t", 200), 1));
                SpellKit.modify(e, Attributes.ARMOR, ShinobiPath.id("melting_armor"), -0.5, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
                com.tylermessick.shinobipath.move.Scheduler.schedule(ctx.i("armor_t", 200), () -> SpellKit.unmodify(e, Attributes.ARMOR, ShinobiPath.id("melting_armor")));
            }
            if (t % 2 == 0) LavaKit.pool(ctx, p, w * 0.35f);
            if (t % 4 == 0) ctx.sound("travel", p, 0.7f, 0.8f);
            return true;
        }
    }

    /** Skilled Mist: an acid cloud at the aim point that burns and strips armor from whoever stands in it. */
    public static final class AcidMist implements MoveExecutor {
        @Override
        public void start(Ctx ctx) {
            Vec3 at = SpellKit.ground(ctx.level(), Fx.lookPoint(ctx.caster(), ctx.look(), ctx.f("range", 16f)));
            int life = ctx.i("life_t", 160), every = ctx.i("every_t", 10);
            float r = ctx.tiered("radius"), dmg = ctx.tiered("damage") * ctx.power(), armor = ctx.f("armor", 0.4f);
            ctx.fx("acid_mist").at(at).size(r).life(life).spawn();
            ctx.sound("cast", at, 1f, 0.8f);
            LivingEntity c = ctx.caster();
            net.minecraft.server.level.ServerLevel lvl = ctx.level();
            // the cloud lingers on its own; the caster is free at once
            com.tylermessick.shinobipath.move.Scheduler.repeat(every, life / every, k -> {
                for (LivingEntity e : Fx.around(lvl, at.add(0, 1, 0), r, c)) {
                    e.invulnerableTime = 0;
                    e.hurt(c.damageSources().indirectMagic(c, c), dmg);
                    SpellKit.modify(e, Attributes.ARMOR, ShinobiPath.id("acid_armor"), -armor, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
                    com.tylermessick.shinobipath.move.Scheduler.schedule(60, () -> SpellKit.unmodify(e, Attributes.ARMOR, ShinobiPath.id("acid_armor")));
                }
            });
        }

        @Override
        public boolean tick(Ctx ctx) { return false; }
    }

    /** Unrivaled Strength (toggle): steam pours off you; harder, knocking punches and armor while it boils. */
    public static final class Unrivaled implements MoveExecutor {
        static final ResourceLocation DMG = ShinobiPath.id("boil_damage"), KB = ShinobiPath.id("boil_knock"), ARM = ShinobiPath.id("boil_armor");
        SpellFx steam;

        @Override
        public void start(Ctx ctx) {
            LivingEntity c = ctx.caster();
            SpellKit.modify(c, Attributes.ATTACK_DAMAGE, DMG, ctx.f("damage", 0.5f), AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
            SpellKit.modify(c, Attributes.ATTACK_KNOCKBACK, KB, ctx.f("knock", 1.6f), AttributeModifier.Operation.ADD_VALUE);
            SpellKit.modify(c, Attributes.ARMOR, ARM, ctx.f("armor", 6f), AttributeModifier.Operation.ADD_VALUE);
            steam = ctx.fx("boil_steam").follow(c).size(1f).life(0).spawn();
            ctx.sound("cast", c.position(), 1f, 0.7f);
        }

        @Override
        public boolean tick(Ctx ctx) { return true; }

        @Override
        public void stop(Ctx ctx, StopReason r) {
            LivingEntity c = ctx.caster();
            SpellKit.unmodify(c, Attributes.ATTACK_DAMAGE, DMG);
            SpellKit.unmodify(c, Attributes.ATTACK_KNOCKBACK, KB);
            SpellKit.unmodify(c, Attributes.ARMOR, ARM);
            if (steam != null) steam.discard();
        }
    }
}
