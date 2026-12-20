package com.tylermessick.shinobipath.invasion;

import com.tylermessick.shinobipath.move.Ctx;
import com.tylermessick.shinobipath.move.Executors;
import com.tylermessick.shinobipath.move.Fx;
import com.tylermessick.shinobipath.move.Hit;
import com.tylermessick.shinobipath.move.MoveExecutor;
import com.tylermessick.shinobipath.move.SpellKit;
import com.tylermessick.shinobipath.move.TerrainChange;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Jutsu of the six 0.6 tailed beasts (and their jinchuriki): claws and powders, rams, coral. */
public final class BeastJutsu06 {
    private BeastJutsu06() {}

    public static void register() {
        Executors.register("claw_swipe", ClawSwipe::new);
        Executors.register("beast_ram", Ram::new);
        Executors.register("coral_spikes", Coral::new);
    }

    /**
     * A wide sweep in front: blue fire claws, blinding scale powder or a wing gust. Params: reach, angle, damage, knock,
     * burn_t, blind_t, poison_t, fx.
     */
    public static final class ClawSwipe implements MoveExecutor {
        @Override
        public void start(Ctx ctx) {
            LivingEntity c = ctx.caster();
            Vec3 dir = Fx.flat(ctx.look());
            float reach = ctx.tiered("reach") + c.getBbWidth() * 0.5f, dmg = ctx.tiered("damage") * ctx.power();
            Vec3 from = c.position().add(0, c.getBbHeight() * 0.5, 0);
            ctx.fx(ctx.s("fx")).at(from).dir(dir).len(reach).size(ctx.f("angle", 70f)).life(14).spawn();
            ctx.sound("cast", from, 1f, 1f);
            for (LivingEntity e : Fx.cone(ctx.level(), from, dir, ctx.f("angle", 70f), reach, c)) {
                if (dmg > 0) Hit.strike(ctx, e, dmg, Hit.RAW);
                float k = ctx.f("knock", 0f);
                if (k > 0) Fx.knock(e, dir.add(0, 0.35, 0), k);
                int burn = ctx.i("burn_t", 0), blind = ctx.i("blind_t", 0), poison = ctx.i("poison_t", 0);
                if (burn > 0) e.igniteForTicks(burn);
                if (blind > 0) { e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, blind, 0)); e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, blind, 0)); }
                if (poison > 0) e.addEffect(new MobEffectInstance(MobEffects.POISON, poison, 1));
            }
        }

        @Override
        public boolean tick(Ctx ctx) { return false; }
    }

    /**
     * A charge straight ahead that tramples the path: Steam Ram (scalding), Shell Spin (a rolling shell) or Magma Fist
     * (leaves magma). Params: length, damage, knock, trail, fx.
     */
    public static final class Ram implements MoveExecutor {
        Vec3 dir;
        double gone;

        @Override
        public void start(Ctx ctx) {
            dir = Fx.flat(ctx.look());
            ctx.fx(ctx.s("fx")).follow(ctx.caster()).dir(dir).size(ctx.caster().getBbWidth() + 1f).life(16).spawn();
            ctx.sound("cast", ctx.caster().position(), 1f, 0.9f);
        }

        @Override
        public boolean tick(Ctx ctx) {
            LivingEntity c = ctx.caster();
            double len = ctx.tiered("length");
            double step = Math.min(1.5 + c.getBbWidth() * 0.15, len - gone);
            Vec3 from = c.position(), to = from.add(dir.scale(step));
            double w = 1.2 + c.getBbWidth() * 0.5;
            for (LivingEntity e : SpellKit.swept(ctx.level(), from.add(0, 1, 0), to.add(0, 1, 0), w, c)) {
                if (e.invulnerableTime > 0) continue;
                Hit.strike(ctx, e, ctx.tiered("damage") * ctx.power(), Hit.MELEE);
                Fx.knock(e, dir.add(0, 0.6, 0), ctx.f("knock", 2.2f));
                if ("steam".equals(ctx.s("trail"))) e.igniteForTicks(60);
                if ("magma".equals(ctx.s("trail"))) e.igniteForTicks(100);
            }
            if ("magma".equals(ctx.s("trail")) && ((int) gone) % 4 == 0)
                com.tylermessick.shinobipath.move.shippuden.LavaKit.pool(ctx, SpellKit.ground(ctx.level(), to), 1.2f);
            if ("steam".equals(ctx.s("trail")))
                ctx.fx("boil_steam").at(to.add(0, 0.5, 0)).size(1.2f).life(20).spawn();
            SpellKit.shove(c, dir.scale(step).add(0, 0.05, 0));
            gone += step;
            return gone < len && ctx.activeTicks() < 20;
        }
    }

    /** Coral Spikes: a line of jagged coral bursts out of the ground; anything on it is speared and stuck in place. */
    public static final class Coral implements MoveExecutor {
        @Override
        public void start(Ctx ctx) {
            LivingEntity c = ctx.caster();
            Vec3 dir = Fx.flat(ctx.look());
            float len = ctx.tiered("length");
            List<Vec3> path = Fx.groundPath(ctx.level(), c.position(), dir, len, 1.0);
            Map<BlockPos, BlockState> m = new HashMap<>();
            BlockState[] mix = {Blocks.BRAIN_CORAL_BLOCK.defaultBlockState(), Blocks.FIRE_CORAL_BLOCK.defaultBlockState(), Blocks.BONE_BLOCK.defaultBlockState()};
            int i = 0;
            for (Vec3 p : path) {
                BlockPos b = BlockPos.containing(p);
                int h = 1 + (i * 7 % 3) + (i % 4 == 0 ? 1 : 0);
                for (int y = 0; y < h; y++) {
                    BlockPos at = b.above(y);
                    if (ctx.level().getBlockState(at).canBeReplaced()) m.put(at, mix[(i + y) % 3]);
                }
                i++;
            }
            TerrainChange.set(ctx.level(), m, TerrainChange.Mode.TEMPORARY, c, 0f, ctx.i("restore_t", 140));
            ctx.fx("coral_burst").at(c.position().add(dir.scale(len * 0.5))).dir(dir).len(len).size(1.5f).life(20).spawn();
            ctx.sound("cast", c.position(), 1f, 0.8f);
            for (LivingEntity e : Fx.alongGround(ctx.level(), path, 1.4, 3, c)) {
                Hit.strike(ctx, e, ctx.tiered("damage") * ctx.power(), Hit.PIERCE);
                Fx.root(e, ctx.i("root_t", 40));
                Fx.knock(e, new Vec3(0, 1, 0), 0.6);
            }
        }

        @Override
        public boolean tick(Ctx ctx) { return false; }
    }
}
