package com.tylermessick.shinobipath.invasion;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.village.LeafSite;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Dens of the 0.5 beasts (GDD: Bijuu): the Nine-Tails sleeps under a sealed shrine in the forest past the Leaf (it only
 * rises for a Jonin), the Eight-Tails on a rock island off a stony shore. Built by code the first time they're needed.
 */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID)
public final class Dens {
    private Dens() {}

    static void set(ServerLevel l, BlockPos p, BlockState s) { l.setBlock(p, s, 2); }

    static int ground(ServerLevel l, int x, int z) {
        l.getChunk(x >> 4, z >> 4);
        return l.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z);
    }

    @SubscribeEvent
    static void onTick(ServerTickEvent.Post e) {
        MinecraftServer server = e.getServer();
        if (server.getTickCount() % 200 != 51) return;
        ServerLevel l = server.overworld();
        BijuuSite s = BijuuSite.get(server);
        if (!s.beast("kurama").getBoolean("hasDen")) {
            LeafSite leaf = LeafSite.get(server);
            if (leaf.placed() || com.tylermessick.shinobipath.village.VanillaVillages.LEAF_CENTER != null) {
                BlockPos c = leaf.marker("square").offset(360, 0, -260);
                BlockPos den = shrine(l, c);
                BijuuSite.setDen(server, "kurama", den);
            }
        }
        if (!s.beast("gyuki").getBoolean("hasDen")) {
            for (ServerPlayer p : l.players()) {
                if (!l.getBiome(p.blockPosition()).is(Tags.Biomes.IS_STONY_SHORES)) continue;
                BlockPos den = island(l, p.blockPosition().offset(40, 0, 40));
                BijuuSite.setDen(server, "gyuki", den);
                break;
            }
        }
    }

    /** A square stone court with a dark sealing gate and a great sealed door in a mound behind it. */
    static BlockPos shrine(ServerLevel l, BlockPos at) {
        BlockPos c = new BlockPos(at.getX(), ground(l, at.getX(), at.getZ()), at.getZ());
        for (int x = -12; x <= 12; x++) for (int z = -12; z <= 12; z++) {
            for (int y = 0; y < 18; y++) set(l, c.offset(x, y, z), Blocks.AIR.defaultBlockState());
            set(l, c.offset(x, -1, z), (x + z) % 4 == 0 ? Blocks.CRACKED_STONE_BRICKS.defaultBlockState() : Blocks.STONE_BRICKS.defaultBlockState());
        }
        for (int y = 0; y < 7; y++) { set(l, c.offset(-4, y, 8), Blocks.DARK_OAK_LOG.defaultBlockState()); set(l, c.offset(4, y, 8), Blocks.DARK_OAK_LOG.defaultBlockState()); }
        for (int x = -6; x <= 6; x++) { set(l, c.offset(x, 7, 8), Blocks.RED_TERRACOTTA.defaultBlockState()); if (Math.abs(x) <= 4) set(l, c.offset(x, 5, 8), Blocks.DARK_OAK_PLANKS.defaultBlockState()); }
        for (int x = -6; x <= 6; x++) for (int y = 0; y <= 6 - Math.abs(x) / 2; y++) set(l, c.offset(x, y, -10), Blocks.DEEPSLATE_BRICKS.defaultBlockState());
        for (int x = -2; x <= 2; x++) for (int y = 0; y <= 4; y++) set(l, c.offset(x, y, -9), (x == 0 && y == 2) ? Blocks.CHISELED_DEEPSLATE.defaultBlockState() : Blocks.IRON_BARS.defaultBlockState());
        for (int x = -10; x <= 10; x += 20) for (int z = -10; z <= 10; z += 20) set(l, c.offset(x, 0, z), Blocks.LANTERN.defaultBlockState());
        return c;
    }

    /** A craggy rock island rising out of the sea, a pool of black water at its heart. */
    static BlockPos island(ServerLevel l, BlockPos at) {
        int sea = l.getSeaLevel();
        BlockPos c = new BlockPos(at.getX(), sea, at.getZ());
        for (int x = -14; x <= 14; x++) for (int z = -14; z <= 14; z++) {
            double d = Math.sqrt(x * x + z * z);
            if (d > 14) continue;
            int top = (int) (3 + (14 - d) * 0.35 + ((x * 7 + z * 13) & 3));
            int floor = ground(l, c.getX() + x, c.getZ() + z);
            for (int y = Math.min(floor, sea - 4); y <= sea + top; y++)
                set(l, new BlockPos(c.getX() + x, y, c.getZ() + z), y > sea + top - 1 ? Blocks.TUFF.defaultBlockState() : (x + y) % 5 == 0 ? Blocks.ANDESITE.defaultBlockState() : Blocks.STONE.defaultBlockState());
            for (int y = sea + top + 1; y < sea + 20; y++) set(l, new BlockPos(c.getX() + x, y, c.getZ() + z), Blocks.AIR.defaultBlockState());
        }
        for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) if (x * x + z * z <= 9) set(l, c.offset(x, 8, z), Blocks.WATER.defaultBlockState());
        return c.above(10);
    }
}
