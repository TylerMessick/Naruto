package com.tylermessick.shinobipath.move.jutsu;

import com.tylermessick.shinobipath.move.Clones;
import com.tylermessick.shinobipath.move.Ctx;
import com.tylermessick.shinobipath.move.Fx;
import com.tylermessick.shinobipath.move.MoveExecutor;
import com.tylermessick.shinobipath.move.SpellKit;
import com.tylermessick.shinobipath.move.TerrainChange;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Exploding Water Shockwave: the caster spews a flood. A wall of water rolls forward, sweeping creatures along with
 * it, and leaves a shallow lake that lasts water_t ticks, which a water-walking ninja can fight on.
 * Params: length, radius, damage, knock, water_t.
 */
public final class ShockwaveExec implements MoveExecutor {
    private Vec3 origin, dir;
    private final Set<Integer> hit = new HashSet<>();

    @Override
    public void start(Ctx ctx) {}

    @Override
    public boolean tick(Ctx ctx) {
        int t = ctx.activeTicks() - ctx.contactTick();
        if (t < 0) return true;
        float len = ctx.tiered("length"), r = ctx.tiered("radius");
        int travel = 22;
        if (origin == null) {
            dir = Fx.flat(SpellKit.look(ctx));
            origin = ctx.caster().position();
            ctx.fx("wave").at(origin).dir(dir).len(len).size(r).life(travel + 30).spawn();
            ctx.sound("travel", origin, 2f, 0.6f);
            Feel.shake(ctx.level(), origin, 1.0f, len + 10);
        }
        float front = len * Math.min(1f, t / (float) travel);
        Vec3 right = dir.cross(new Vec3(0, 1, 0)).normalize();
        for (LivingEntity e : ctx.around(origin.add(dir.scale(front * 0.5)), front * 0.5 + r)) {
            if (Clones.sameSide(ctx.caster(), e)) continue;
            Vec3 rel = e.position().subtract(origin);
            double along = rel.dot(dir), side = Math.abs(rel.dot(right));
            double half = r * (0.4 + 0.6 * Math.min(1, along / Math.max(1, len * 0.5)));
            if (along < 0 || along > front + 1 || side > half) continue;
            SpellKit.shove(e, dir.scale(ctx.f("knock", 2.4f) * 0.35).add(0, 0.15, 0));
            e.clearFire();
            if (hit.add(e.getId())) ctx.hit(e, ctx.tiered("damage"));
        }
        if (t == travel) flood(ctx, origin.add(dir.scale(len * 0.55)), r, len, Math.round(ctx.tiered("water_t")));
        return t < travel + 2;
    }

    /** A one-block-deep lake over the ground in front of the caster, restored after {@code life} ticks. */
    static void flood(Ctx ctx, Vec3 center, float r, float len, int life) {
        Map<BlockPos, BlockState> water = new LinkedHashMap<>();
        int ir = (int) Math.ceil(Math.max(r, len * 0.5f));
        BlockPos c = BlockPos.containing(center);
        for (int dx = -ir; dx <= ir; dx++) {
            for (int dz = -ir; dz <= ir; dz++) {
                if (dx * dx + dz * dz > ir * ir) continue;
                for (int dy = 3; dy >= -4; dy--) {
                    BlockPos p = c.offset(dx, dy, dz);
                    if (ctx.level().getBlockState(p).isAir() && ctx.level().getBlockState(p.below()).isFaceSturdy(ctx.level(), p.below(), Direction.UP)) {
                        water.put(p, Blocks.WATER.defaultBlockState());
                        break;
                    }
                }
            }
        }
        TerrainChange.set(ctx.level(), water, TerrainChange.Mode.config() == TerrainChange.Mode.OFF ? TerrainChange.Mode.OFF : TerrainChange.Mode.TEMPORARY,
                ctx.caster(), 0f, life);
    }
}
