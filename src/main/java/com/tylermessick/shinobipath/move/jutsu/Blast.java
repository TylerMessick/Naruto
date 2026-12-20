package com.tylermessick.shinobipath.move.jutsu;

import com.tylermessick.shinobipath.move.Clones;
import com.tylermessick.shinobipath.move.Ctx;
import com.tylermessick.shinobipath.move.SpellKit;
import com.tylermessick.shinobipath.move.TerrainChange;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Shared impact helpers: area damage with knockback, setting the ground alight, putting fire out, scorch marks. */
public final class Blast {
    private Blast() {}

    /**
     * Hits every creature within {@code radius} of {@code at} except the caster's side: full damage in the inner
     * 40%, falling to half at the edge, and a shove away from the centre (and a little up). Returns those hit.
     */
    public static List<LivingEntity> burst(Ctx ctx, Vec3 at, float radius, float damage, float knock, String... tags) {
        List<LivingEntity> hit = new ArrayList<>();
        if (radius <= 0) return hit;
        for (LivingEntity e : ctx.around(at, radius + 0.6)) {
            if (Clones.sameSide(ctx.caster(), e)) continue;
            Vec3 c = e.position().add(0, e.getBbHeight() * 0.5, 0);
            double d = Math.max(0, c.distanceTo(at) - e.getBbWidth() * 0.5);
            if (d > radius) continue;
            float f = d < radius * 0.4 ? 1f : 1f - 0.5f * (float) ((d - radius * 0.4) / (radius * 0.6));
            ctx.hit(e, damage * f, tags);
            if (knock > 0) {
                Vec3 away = c.subtract(at);
                away = away.lengthSqr() < 1e-4 ? ctx.look() : away.normalize();
                SpellKit.shove(e, away.scale(knock * 0.45 * f).add(0, 0.25 + knock * 0.08, 0));
            }
            hit.add(e);
        }
        return hit;
    }

    /** Sets fire on top of the ground within {@code radius} (about every other spot), restored after {@code restoreT}. */
    public static void ignite(Ctx ctx, Vec3 at, float radius, int restoreT) {
        ServerLevel level = ctx.level();
        TerrainChange.Mode mode = TerrainChange.Mode.config();
        if (mode == TerrainChange.Mode.OFF) return;
        Map<BlockPos, BlockState> fire = new LinkedHashMap<>();
        int r = (int) Math.ceil(radius);
        BlockPos c = BlockPos.containing(at);
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                if (dx * dx + dz * dz > radius * radius) continue;
                if (((dx * 31 + dz * 17 + ctx.seed()) & 1) == 0) continue;
                for (int dy = 2; dy >= -3; dy--) {
                    BlockPos p = c.offset(dx, dy, dz);
                    if (level.getBlockState(p).isAir() && level.getBlockState(p.below()).isFaceSturdy(level, p.below(), net.minecraft.core.Direction.UP)) {
                        fire.put(p, BaseFireBlock.getState(level, p));
                        break;
                    }
                }
            }
        }
        TerrainChange.set(level, fire, mode, ctx.caster(), 0f, restoreT);
    }

    /** Puts out fire blocks and burning creatures within {@code radius}. */
    public static void douse(Ctx ctx, Vec3 at, float radius) {
        ServerLevel level = ctx.level();
        int r = (int) Math.ceil(radius);
        BlockPos c = BlockPos.containing(at);
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-r, -2, -r), c.offset(r, 3, r))) {
            if (level.getBlockState(p).getBlock() instanceof BaseFireBlock) level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
        }
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(radius))) e.clearFire();
    }

    /** A scorch mark (or another decal kind) on the ground under {@code at}. */
    public static void decal(Ctx ctx, String kind, Vec3 at, float radius, int life) {
        Vec3 g = SpellKit.ground(ctx.level(), at.add(0, 0.5, 0));
        if (g.distanceTo(at) > radius + 3) return;
        ctx.fx(kind).at(g).size(radius).life(life).spawn();
    }
}
