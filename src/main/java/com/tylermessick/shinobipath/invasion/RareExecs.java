package com.tylermessick.shinobipath.invasion;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.entity.SpellFx;
import com.tylermessick.shinobipath.move.*;
import com.tylermessick.shinobipath.move.jutsu.Blast;
import com.tylermessick.shinobipath.move.jutsu.Feel;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** Executors for the 0.3 rare abilities and the Curse Mark. */
public final class RareExecs {
    private RareExecs() {}

    /** C3: a great clay figure is thrown, lands at the look point, ticks, then levels the area (temporary crater). */
    public static final class C3 implements MoveExecutor {
        Vec3 at;
        SpellFx doll;

        @Override
        public void start(Ctx ctx) {
            at = Fx.lookPoint(ctx.caster(), ctx.look(), ctx.f("range", 30));
            doll = ctx.fx("clay_c3").at(at).size(1.6f).life(ctx.i("fuse_t", 40) + 2).spawn();
            ctx.sound("cast", at, 1f, 0.6f);
        }

        @Override
        public boolean tick(Ctx ctx) {
            if (ctx.activeTicks() < ctx.i("fuse_t", 40)) return true;
            float r = ctx.tiered("radius");
            Blast.burst(ctx, at, r, ctx.tiered("damage") * ctx.power(), 3f);
            ctx.fx("clay_blast").at(at).size(r).life(30).spawn();
            ctx.sound("impact", at, 3f, 0.6f);
            Feel.shake(ctx.level(), at, 1f, r * 6);
            Map<BlockPos, BlockState> crater = new HashMap<>();
            int ri = (int) (r * 0.6f);
            BlockPos c = BlockPos.containing(at);
            for (int x = -ri; x <= ri; x++) for (int y = -ri; y <= ri / 2; y++) for (int z = -ri; z <= ri; z++)
                if (x * x + y * y * 2 + z * z <= ri * ri) crater.put(c.offset(x, y, z), Blocks.AIR.defaultBlockState());
            TerrainChange.set(ctx.level(), crater, TerrainChange.Mode.config(), ctx.caster(), 6f, 1200);
            return false;
        }
    }

    /** Iron Sand Spikes: a line of black spikes erupts along the ground, each pinning what it pierces. */
    public static final class Spikes implements MoveExecutor {
        @Override
        public void start(Ctx ctx) {
            LivingEntity c = ctx.caster();
            Vec3 dir = Fx.flat(ctx.look());
            float len = ctx.tiered("length"), w = ctx.f("width", 2.5f);
            ctx.fx("iron_spikes").at(c.position()).dir(dir).len(len).size(w).life(40).spawn();
            for (LivingEntity e : Fx.alongGround(ctx.level(), c.position(), dir, len, w, c)) {
                Hit.strike(ctx, e, ctx.tiered("damage") * ctx.power(), Hit.PIERCE);
                Fx.root(e, ctx.i("root_t", 30));
            }
            ctx.sound("cast", c.position(), 1.2f, 0.7f);
        }

        @Override
        public boolean tick(Ctx ctx) { return false; }
    }

    /** World Order: iron sand gathers into a sphere over the target, then spears out. */
    public static final class WorldOrder implements MoveExecutor {
        Vec3 at;

        @Override
        public void start(Ctx ctx) {
            LivingEntity t = ctx.target() instanceof LivingEntity le ? le : Fx.lookTarget(ctx.caster(), ctx.look(), ctx.f("range", 30));
            at = t != null ? t.position().add(0, 1, 0) : Fx.lookPoint(ctx.caster(), ctx.look(), ctx.f("range", 30)).add(0, 1, 0);
            ctx.fx("world_order").at(at).size(ctx.tiered("radius")).life(ctx.i("gather_t", 30) + 16).spawn();
        }

        @Override
        public boolean tick(Ctx ctx) {
            if (ctx.activeTicks() < ctx.i("gather_t", 30)) {
                for (LivingEntity e : Fx.around(ctx.level(), at, ctx.tiered("radius") * 1.5f, ctx.caster()))
                    e.setDeltaMovement(e.getDeltaMovement().add(at.subtract(e.position()).normalize().scale(0.08)));
                return true;
            }
            for (LivingEntity e : Fx.around(ctx.level(), at, ctx.tiered("radius"), ctx.caster())) {
                Hit.strike(ctx, e, ctx.tiered("damage") * ctx.power(), Hit.PIERCE);
                Fx.root(e, 30);
            }
            ctx.sound("impact", at, 2f, 0.7f);
            Feel.shake(ctx.level(), at, 0.8f, 30);
            return false;
        }
    }

    /** Dance of the Larch: bone spikes burst from the whole body. */
    public static final class Larch implements MoveExecutor {
        @Override
        public void start(Ctx ctx) {
            LivingEntity c = ctx.caster();
            float r = ctx.tiered("radius");
            ctx.fx("larch_dance").follow(c).size(r).life(24).spawn();
            for (LivingEntity e : Fx.around(ctx.level(), c.position().add(0, 1, 0), r, c)) {
                Hit.strike(ctx, e, ctx.tiered("damage") * ctx.power(), Hit.PIERCE);
                Fx.root(e, ctx.i("root_t", 20));
            }
            ctx.sound("cast", c.position(), 1f, 0.8f);
        }

        @Override
        public boolean tick(Ctx ctx) { return false; }
    }

    /** Dance of the Bracken: a forest of great bones (real bone blocks, put back later) erupts ahead. */
    public static final class Bracken implements MoveExecutor {
        @Override
        public void start(Ctx ctx) {
            LivingEntity c = ctx.caster();
            Vec3 dir = Fx.flat(ctx.look());
            float len = ctx.tiered("length"), w = ctx.f("width", 4f);
            List<Vec3> path = Fx.groundPath(ctx.level(), c.position().add(dir.scale(2)), dir, len, 1.6);
            Map<BlockPos, BlockState> bones = new HashMap<>();
            Random r = new Random(ctx.level().getGameTime());
            for (Vec3 p : path) for (int k = 0; k < 2; k++) {
                Vec3 side = new Vec3(-dir.z, 0, dir.x).scale((r.nextDouble() * 2 - 1) * w);
                BlockPos base = BlockPos.containing(p.add(side));
                int h = 2 + r.nextInt(4);
                for (int y = 0; y < h; y++) {
                    BlockPos b = base.above(y);
                    if (ctx.level().getBlockState(b).canBeReplaced()) bones.put(b, Blocks.BONE_BLOCK.defaultBlockState());
                }
            }
            TerrainChange.set(ctx.level(), bones, TerrainChange.Mode.TEMPORARY, c, 0f, ctx.i("restore_t", 400));
            ctx.fx("bone_forest").at(c.position()).dir(dir).len(len).size(w).life(30).spawn();
            for (LivingEntity e : Fx.alongGround(ctx.level(), path, w, 4, c)) {
                Hit.strike(ctx, e, ctx.tiered("damage") * ctx.power(), Hit.PIERCE);
                Fx.root(e, ctx.i("root_t", 50));
                e.setDeltaMovement(0, 0.6, 0);
                e.hurtMarked = true;
            }
            Feel.shake(ctx.level(), c.position(), 0.9f, 30);
        }

        @Override
        public boolean tick(Ctx ctx) { return false; }
    }

    /** Curse Mark, stage 1 (toggle): black flame marks spread over the body; stronger and faster, paid in health. */
    public static final class Curse implements MoveExecutor {
        static final ResourceLocation DMG = ShinobiPath.id("curse_damage"), SPD = ShinobiPath.id("curse_speed");
        SpellFx fx;
        float owed;

        @Override
        public void start(Ctx ctx) {
            LivingEntity c = ctx.caster();
            SpellKit.modify(c, Attributes.ATTACK_DAMAGE, DMG, ctx.f("damage", 0.25f), AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
            SpellKit.modify(c, Attributes.MOVEMENT_SPEED, SPD, ctx.f("speed", 0.2f), AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
            boolean two = ctx.i("stage", 1) >= 2;
            fx = ctx.fx(two ? "curse_wings" : "curse_marks").follow(c).size(1f).life(0).spawn();
            if (two) { CM2.add(c.getUUID()); ctx.fx("air_burst").at(c.position().add(0, 1, 0)).size(2f).life(14).spawn(); }
        }

        /** Shinobi with Curse Mark 2 active (Chidori grows stronger). */
        public static final java.util.Set<java.util.UUID> CM2 = java.util.concurrent.ConcurrentHashMap.newKeySet();

        @Override
        public boolean tick(Ctx ctx) {
            LivingEntity c = ctx.caster();
            owed += ctx.f("hp_per_s", 0.5f) / 20f;
            if (owed >= 0.5f) {
                if (c.getHealth() - owed <= 4f) return false;
                c.setHealth(c.getHealth() - owed);
                owed = 0;
            }
            return true;
        }

        @Override
        public void stop(Ctx ctx, StopReason r) {
            SpellKit.unmodify(ctx.caster(), Attributes.ATTACK_DAMAGE, DMG);
            SpellKit.unmodify(ctx.caster(), Attributes.MOVEMENT_SPEED, SPD);
            if (fx != null) fx.discard();
            LivingEntity c = ctx.caster();
            if (CM2.remove(c.getUUID())) c.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WEAKNESS, ctx.i("weak_t", 200), 1));
            // mastering stage 1 (Expert) lets the mark go further: Curse Mark Stage 2
            if (ctx.i("stage", 1) == 1 && ctx.tier() >= 3 && c instanceof net.minecraft.server.level.ServerPlayer sp) {
                var d = sp.getData(com.tylermessick.shinobipath.core.ModAttachments.SHINOBI);
                if (d.curseMark == 1) {
                    d.curseMark = 2;
                    sp.displayClientMessage(net.minecraft.network.chat.Component.translatable("arc.shinobipath.curse_mark_2").withStyle(net.minecraft.ChatFormatting.DARK_PURPLE), false);
                    com.tylermessick.shinobipath.core.Chakra.sync(sp, true);
                }
            }
        }
    }
}
