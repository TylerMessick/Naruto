package com.tylermessick.shinobipath.invasion;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** Places built by code for the 0.3 arc: the Serpent Sage's lab and the Valley of the End. Original designs. */
public final class Structures03 {
    private Structures03() {}

    static void set(ServerLevel l, BlockPos p, BlockState s) { l.setBlock(p, s, 2); }

    static int ground(ServerLevel l, int x, int z) {
        l.getChunk(x >> 4, z >> 4);
        return l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
    }

    /**
     * The Serpent Lab: a stone shrine on the surface over a stair down to a long dim hall lined with glass tanks and
     * cages, lit green, ending in the Sage's chamber. Returns the hall's floor centre.
     */
    public static BlockPos serpentLab(ServerLevel l, BlockPos top) {
        BlockPos floor = top.below(12);
        int hw = 5, len = 26, h = 6;
        BlockState wall = Blocks.DEEPSLATE_TILES.defaultBlockState(), floorB = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
        for (int x = -hw - 1; x <= hw + 1; x++) for (int z = -len / 2 - 1; z <= len / 2 + 1; z++) for (int y = -1; y <= h; y++) {
            boolean shell = Math.abs(x) > hw || Math.abs(z) > len / 2 || y == -1 || y == h;
            set(l, floor.offset(x, y, z), shell ? (y == -1 ? floorB : wall) : Blocks.AIR.defaultBlockState());
        }
        // tanks of green water down both sides, cages between them, lights in the ceiling
        for (int z = -len / 2 + 2; z <= len / 2 - 2; z += 4) for (int sx = -1; sx <= 1; sx += 2) {
            BlockPos b = floor.offset(sx * (hw - 1), 0, z);
            if ((z / 4) % 2 == 0) {
                for (int y = 0; y < 3; y++) set(l, b.above(y), Blocks.GREEN_STAINED_GLASS.defaultBlockState());
                set(l, b.above(3), Blocks.SEA_LANTERN.defaultBlockState());
            } else {
                for (int y = 0; y < 3; y++) set(l, b.above(y), Blocks.IRON_BARS.defaultBlockState());
            }
            set(l, floor.offset(0, h - 1, z), Blocks.VERDANT_FROGLIGHT.defaultBlockState());
        }
        set(l, floor.offset(0, 0, -len / 2 + 1), Blocks.ENCHANTING_TABLE.defaultBlockState());
        set(l, floor.offset(2, 0, -len / 2 + 1), Blocks.BREWING_STAND.defaultBlockState());
        set(l, floor.offset(-2, 0, -len / 2 + 1), Blocks.LECTERN.defaultBlockState());
        // the stair up through the south end to a small shrine with a snake-carved door frame
        for (int k = 0; k <= 12; k++) for (int dx = -1; dx <= 1; dx++) {
            BlockPos s = floor.offset(dx, k, len / 2 + 1 + k);
            set(l, s.below(), wall);
            set(l, s, Blocks.DEEPSLATE_TILE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH));
            for (int y = 1; y <= 3; y++) set(l, s.above(y), Blocks.AIR.defaultBlockState());
            set(l, floor.offset(-2, k + 1, len / 2 + 1 + k), wall);
            set(l, floor.offset(2, k + 1, len / 2 + 1 + k), wall);
        }
        for (int dx = -1; dx <= 1; dx++) for (int y = 0; y <= 3; y++) set(l, floor.offset(dx, y, len / 2 + 1), Blocks.AIR.defaultBlockState());
        BlockPos shrine = floor.offset(0, 12, len / 2 + 13);
        for (int dx = -3; dx <= 3; dx++) for (int y = 0; y <= 4; y++) if (Math.abs(dx) == 3 || y == 4)
            set(l, shrine.offset(dx, y, 0), y == 4 ? Blocks.DARK_PRISMARINE.defaultBlockState() : Blocks.MOSSY_STONE_BRICKS.defaultBlockState());
        set(l, shrine.offset(0, 5, 0), Blocks.GREEN_CANDLE.defaultBlockState());
        return floor;
    }

    /**
     * The Valley of the End: a river running through a cut between two cliffs, a waterfall at its head, and two
     * towering blocky stone figures facing each other across the water, each with a hand raised in a sign.
     * Returns the duel spot on the island in the middle of the river below the falls.
     */
    public static BlockPos valley(ServerLevel l, BlockPos c) {
        int y0 = c.getY();
        RandomSource r = RandomSource.create(c.asLong());
        // carve the gorge (along x), fill the river, raise the falls' lip at the west end
        for (int x = -30; x <= 30; x++) for (int z = -16; z <= 16; z++) {
            int g = ground(l, c.getX() + x, c.getZ() + z);
            boolean river = Math.abs(z) <= 7;
            int floorY = river ? y0 - 3 : y0;
            for (int y = floorY; y <= Math.max(g, y0 + 24); y++) {
                BlockPos p = new BlockPos(c.getX() + x, y, c.getZ() + z);
                boolean cliff = Math.abs(z) >= 13 && y < y0 + 18 + (x + 30) / 6;
                boolean lip = x < -24 && y < y0 + 14;
                set(l, p, cliff || lip ? (r.nextInt(5) == 0 ? Blocks.ANDESITE : Blocks.STONE).defaultBlockState()
                        : y <= y0 - 1 && river ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState());
            }
            set(l, new BlockPos(c.getX() + x, floorY - 1, c.getZ() + z), Blocks.GRAVEL.defaultBlockState());
        }
        // the falls: a sheet of water pouring off the lip
        for (int z = -6; z <= 6; z++) for (int y = y0 - 1; y < y0 + 14; y++) set(l, new BlockPos(c.getX() - 24, y, c.getZ() + z), Blocks.WATER.defaultBlockState());
        // the island in the middle
        for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) if (x * x + z * z <= 10)
            for (int y = y0 - 3; y < y0; y++) set(l, new BlockPos(c.getX() + x, y, c.getZ() + z), y == y0 - 1 ? Blocks.MOSSY_COBBLESTONE.defaultBlockState() : Blocks.STONE.defaultBlockState());
        statue(l, new BlockPos(c.getX() - 20, y0, c.getZ() - 11), Direction.SOUTH);
        statue(l, new BlockPos(c.getX() - 20, y0, c.getZ() + 11), Direction.NORTH);
        return new BlockPos(c.getX(), y0, c.getZ());
    }

    /** A 22-block stone figure: legs, robed body, square head, one arm raised before the face in a sign. */
    static void statue(ServerLevel l, BlockPos base, Direction face) {
        int f = face == Direction.SOUTH ? 1 : -1;
        BlockState st = Blocks.STONE_BRICKS.defaultBlockState(), robe = Blocks.POLISHED_ANDESITE.defaultBlockState(), dark = Blocks.DEEPSLATE_BRICKS.defaultBlockState();
        for (int y = 0; y < 22; y++) for (int x = -4; x <= 4; x++) for (int z = -2; z <= 2; z++) {
            boolean put = false;
            BlockState s = st;
            if (y < 8) { put = Math.abs(x) >= 1 && Math.abs(x) <= 3 && Math.abs(z) <= 1; s = dark; }
            else if (y < 16) { put = Math.abs(x) <= 4 && Math.abs(z) <= 2; s = robe; }
            else if (y < 21) { put = Math.abs(x) <= 2 && Math.abs(z) <= 2; s = st; }
            else put = Math.abs(x) <= 1 && Math.abs(z) <= 1;
            if (put) set(l, base.offset(x, y, z * f), s);
        }
        // the raised arm and hand in front of the face
        for (int y = 12; y <= 18; y++) set(l, base.offset(3, y, 3 * f), robe);
        for (int y = 17; y <= 19; y++) for (int x = 1; x <= 2; x++) set(l, base.offset(x, y, 3 * f), st);
        // eyes
        set(l, base.offset(-1, 19, 3 * f), Blocks.BLACKSTONE.defaultBlockState());
        set(l, base.offset(1, 19, 3 * f), Blocks.BLACKSTONE.defaultBlockState());
    }
}
