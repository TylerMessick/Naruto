package com.tylermessick.shinobipath.move.shippuden;

import com.tylermessick.shinobipath.move.Ctx;
import com.tylermessick.shinobipath.move.SpellKit;
import com.tylermessick.shinobipath.move.TerrainChange;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/** Lava Release ground: magma blocks (they burn whoever stands on them) that cool back to what was there. */
public final class LavaKit {
    private LavaKit() {}

    public static void pool(Ctx ctx, Vec3 at, float r) {
        Map<BlockPos, BlockState> m = new HashMap<>();
        BlockPos c = BlockPos.containing(SpellKit.ground(ctx.level(), at)).below();
        int ri = (int) Math.ceil(r);
        for (int x = -ri; x <= ri; x++) for (int z = -ri; z <= ri; z++) {
            if (x * x + z * z > r * r + 0.5) continue;
            BlockPos p = c.offset(x, 0, z);
            BlockState s = ctx.level().getBlockState(p);
            if (s.isAir() || !s.isSolidRender(ctx.level(), p) || s.hasBlockEntity()) continue;
            if (!ctx.level().getBlockState(p.above()).canBeReplaced()) continue;
            m.put(p, Blocks.MAGMA_BLOCK.defaultBlockState());
        }
        TerrainChange.set(ctx.level(), m, TerrainChange.Mode.TEMPORARY, ctx.caster(), 3f, 200);
    }
}
