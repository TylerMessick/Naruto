package com.tylermessick.shinobipath.invasion;

import com.tylermessick.shinobipath.village.Role;
import com.tylermessick.shinobipath.village.TownNpc;
import com.tylermessick.shinobipath.village.VillageReg;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Mount Myoboku (GDD: Sage Mode, toads): a hidden grove of tall moss-green rock spires crowned with giant leaves, a pool
 * of glistening toad oil and a sitting stone. The toad elder waits there to teach a toad-contract Jonin to gather
 * natural energy. Built by code when the mission brings you near.
 */
public final class Myoboku {
    private Myoboku() {}

    static void set(ServerLevel l, BlockPos p, BlockState s) { l.setBlock(p, s, 2); }

    public static BlockPos build(ServerLevel l, BlockPos c) {
        SageGrounds.toadsAt(l.getServer(), c);
        int R = 18;
        for (int x = -R; x <= R; x++) for (int z = -R; z <= R; z++) {
            if (x * x + z * z > R * R) continue;
            for (int y = 0; y < 30; y++) set(l, c.offset(x, y, z), Blocks.AIR.defaultBlockState());
            set(l, c.offset(x, -1, z), (x * 3 + z) % 5 == 0 ? Blocks.MOSS_BLOCK.defaultBlockState() : Blocks.GRASS_BLOCK.defaultBlockState());
            for (int y = -6; y < -1; y++) set(l, c.offset(x, y, z), Blocks.DIRT.defaultBlockState());
        }
        int[][] spires = {{-12, -6, 16}, {-8, 10, 20}, {6, -13, 18}, {13, 4, 22}, {2, 14, 14}, {-14, 6, 12}};
        for (int[] sp : spires) {
            BlockPos b = c.offset(sp[0], 0, sp[1]);
            int h = sp[2];
            for (int y = 0; y < h; y++) {
                int r = y < h - 3 ? 2 : 1;
                for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++)
                    if (Math.abs(dx) + Math.abs(dz) <= r + 1) set(l, b.offset(dx, y, dz), (y + dx) % 4 == 0 ? Blocks.MOSSY_COBBLESTONE.defaultBlockState() : Blocks.MOSSY_STONE_BRICKS.defaultBlockState());
            }
            // a giant leaf on top
            for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++)
                if (dx * dx + dz * dz <= 16 && !(dx == 0 && dz > 0)) set(l, b.offset(dx, h, dz), (dx + dz) % 3 == 0 ? Blocks.LIME_WOOL.defaultBlockState() : Blocks.GREEN_WOOL.defaultBlockState());
        }
        // the oil pool and the sitting stone
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) if (x * x + z * z <= 14) {
            set(l, c.offset(x - 6, -1, z), Blocks.WATER.defaultBlockState());
            set(l, c.offset(x - 6, -2, z), Blocks.HONEY_BLOCK.defaultBlockState());
        }
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) set(l, c.offset(x + 5, 0, z), Blocks.SMOOTH_STONE_SLAB.defaultBlockState());
        // a squat toad statue of blocks
        BlockPos st = c.offset(0, 0, -8);
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) for (int y = 0; y < 3; y++)
            if (Math.abs(x) + Math.abs(z) <= 3 - y / 2) set(l, st.offset(x, y, z), Blocks.GREEN_TERRACOTTA.defaultBlockState());
        set(l, st.offset(-1, 3, 1), Blocks.GOLD_BLOCK.defaultBlockState());
        set(l, st.offset(1, 3, 1), Blocks.GOLD_BLOCK.defaultBlockState());
        return c;
    }

    public static void staff(ServerLevel l, BlockPos c) {
        BlockPos p = c.offset(2, 0, -4);
        if (!l.isLoaded(p)) return;
        if (!l.getEntitiesOfClass(TownNpc.class, new AABB(p).inflate(8), t -> t.role() == Role.TOAD_ELDER).isEmpty()) return;
        TownNpc t = VillageReg.TOWN_NPC.get().create(l);
        if (t == null) return;
        t.setup(Role.TOAD_ELDER, 0, p, 180f);
        t.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 180f, 0);
        l.addFreshEntity(t);
    }
}
