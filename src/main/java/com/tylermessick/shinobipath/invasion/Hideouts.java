package com.tylermessick.shinobipath.invasion;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * The Akatsuki hideout (GDD: Structures, 0.5): a hall cut into the rock under a low mound, a long entrance tunnel, and at
 * the far end the sealing statue, a hunched stone giant with its hands raised and nine pillars in front of it, one for
 * each tailed beast. Built when a player on the hideout mission comes close.
 */
public final class Hideouts {
    private Hideouts() {}

    static void set(ServerLevel l, BlockPos p, BlockState s) { l.setBlock(p, s, 2); }

    /** Builds the hideout at {@code at}; returns the middle of the hall floor. */
    public static BlockPos akatsuki(ServerLevel l, BlockPos at) {
        int top = l.getHeight(Heightmap.Types.WORLD_SURFACE_WG, at.getX(), at.getZ());
        BlockPos floor = new BlockPos(at.getX(), top - 10, at.getZ());
        BlockState rock = Blocks.DEEPSLATE_BRICKS.defaultBlockState(), crack = Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState(),
                ground = Blocks.POLISHED_BLACKSTONE.defaultBlockState(), air = Blocks.AIR.defaultBlockState();
        int R = 12, H = 9;
        // the hall: a shell of deepslate bricks around a square room
        for (int x = -R - 1; x <= R + 1; x++) for (int z = -R - 1; z <= R + 1; z++) for (int y = -1; y <= H; y++) {
            boolean shell = Math.abs(x) == R + 1 || Math.abs(z) == R + 1 || y == -1 || y == H;
            BlockPos p = floor.offset(x, y, z);
            if (shell) set(l, p, y == -1 ? ground : ((x * 3 + z * 7 + y) % 5 == 0 ? crack : rock));
            else set(l, p, air);
        }
        // the floor's red stripe runs from the tunnel to the statue
        for (int z = -R; z <= R; z++) for (int x = -1; x <= 1; x++) set(l, floor.offset(x, -1, z), Blocks.RED_NETHER_BRICKS.defaultBlockState());
        // lanterns hang from the ceiling in a grid
        for (int x = -8; x <= 8; x += 8) for (int z = -8; z <= 8; z += 8) {
            set(l, floor.offset(x, H - 1, z), Blocks.CHAIN.defaultBlockState());
            set(l, floor.offset(x, H - 2, z), Blocks.SOUL_LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true));
        }
        // the sealing statue at the north end: legs, body, head, and two raised arms
        BlockPos s = floor.offset(0, 0, -R + 2);
        BlockState stone = Blocks.POLISHED_DEEPSLATE.defaultBlockState(), dark = Blocks.DEEPSLATE_TILES.defaultBlockState();
        for (int y = 0; y < 3; y++) for (int sx = -1; sx <= 1; sx += 2) set(l, s.offset(sx * 2, y, 0), stone);
        for (int x = -3; x <= 3; x++) for (int y = 3; y < 7; y++) for (int z = -1; z <= 0; z++) set(l, s.offset(x, y, z), (x + y) % 3 == 0 ? dark : stone);
        for (int x = -1; x <= 1; x++) for (int y = 7; y < 9; y++) set(l, s.offset(x, y, 0), stone);
        set(l, s.offset(-1, 8, 1), Blocks.SHROOMLIGHT.defaultBlockState());
        set(l, s.offset(1, 8, 1), Blocks.SHROOMLIGHT.defaultBlockState());
        for (int sx = -1; sx <= 1; sx += 2) for (int y = 5; y < 9; y++) set(l, s.offset(sx * 4, y, 0), stone);
        // nine pillars in front of it in a square, three by three, each topped with a beast-colored block
        BlockState[] tops = {Blocks.SAND.defaultBlockState(), Blocks.BLUE_ICE.defaultBlockState(), Blocks.PRISMARINE.defaultBlockState(),
                Blocks.MAGMA_BLOCK.defaultBlockState(), Blocks.WHITE_CONCRETE.defaultBlockState(), Blocks.SLIME_BLOCK.defaultBlockState(),
                Blocks.LIME_CONCRETE.defaultBlockState(), Blocks.PURPLE_CONCRETE.defaultBlockState(), Blocks.ORANGE_CONCRETE.defaultBlockState()};
        for (int i = 0; i < 9; i++) {
            BlockPos base = floor.offset(-4 + (i % 3) * 4, 0, -4 + (i / 3) * 3);
            for (int y = 0; y < 2; y++) set(l, base.above(y), Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
            set(l, base.above(2), tops[i]);
        }
        // the entrance tunnel from the south wall up to the surface
        for (int k = 0; k <= 14; k++) {
            BlockPos t = floor.offset(0, Math.min(k, 10), R + 1 + k);
            for (int x = -2; x <= 2; x++) for (int y = -1; y <= 4; y++) {
                boolean wall = Math.abs(x) == 2 || y == -1 || y == 4;
                set(l, t.offset(x, y, 0), wall ? rock : air);
            }
        }
        // the door: a rock face with a paper seal on it, at the hall end of the tunnel
        set(l, floor.offset(0, 3, R + 1), Blocks.RED_WOOL.defaultBlockState());
        return floor;
    }
}
