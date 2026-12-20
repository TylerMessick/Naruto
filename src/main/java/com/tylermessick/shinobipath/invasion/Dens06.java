package com.tylermessick.shinobipath.invasion;

import com.tylermessick.shinobipath.ShinobiPath;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import static com.tylermessick.shinobipath.invasion.Dens.ground;
import static com.tylermessick.shinobipath.invasion.Dens.set;

/**
 * Dens of the six 0.6 beasts (GDD: Bijuu), built the first time a player walks their biome: a blue-lantern shrine in
 * the mountains (the Two-Tails only wakes at night), a coral atoll in the deep ocean, a volcano in the savanna, a hot
 * spring in the plains, a slime pit in the swamp and a hollow giant tree in the jungle.
 */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID)
public final class Dens06 {
    private Dens06() {}

    record Spot(String id, TagKey<Biome> biome, Builder build) {}
    interface Builder { BlockPos build(ServerLevel l, BlockPos at); }

    static final Spot[] SPOTS = {
            new Spot("matatabi", Tags.Biomes.IS_MOUNTAIN, Dens06::shrine),
            new Spot("isobu", Tags.Biomes.IS_DEEP_OCEAN, Dens06::atoll),
            new Spot("son_goku", Tags.Biomes.IS_SAVANNA, Dens06::volcano),
            new Spot("kokuo", Tags.Biomes.IS_PLAINS, Dens06::spring),
            new Spot("saiken", Tags.Biomes.IS_SWAMP, Dens06::pit),
            new Spot("chomei", Tags.Biomes.IS_JUNGLE, Dens06::tree),
    };

    @SubscribeEvent
    static void onTick(ServerTickEvent.Post e) {
        MinecraftServer server = e.getServer();
        if (server.getTickCount() % 200 != 77 || !com.tylermessick.shinobipath.core.Versions.live("0.6")) return;
        ServerLevel l = server.overworld();
        BijuuSite s = BijuuSite.get(server);
        for (Spot sp : SPOTS) {
            if (s.beast(sp.id).getBoolean("hasDen")) continue;
            for (ServerPlayer p : l.players()) {
                if (!l.getBiome(p.blockPosition()).is(sp.biome)) continue;
                BlockPos at = p.blockPosition().offset(p.getRandom().nextBoolean() ? 70 : -70, 0, p.getRandom().nextBoolean() ? 70 : -70);
                BijuuSite.setDen(server, sp.id, sp.build.build(l, at));
                break;
            }
        }
    }

    static BlockState b(net.minecraft.world.level.block.Block k) { return k.defaultBlockState(); }

    static BlockPos top(ServerLevel l, BlockPos at) { return new BlockPos(at.getX(), ground(l, at.getX(), at.getZ()), at.getZ()); }

    static void clear(ServerLevel l, BlockPos c, int r, int h) {
        for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) for (int y = 0; y < h; y++) set(l, c.offset(x, y, z), b(Blocks.AIR));
    }

    /** A flat blackstone court cut into the slope with soul-fire braziers and a gate of blue-lit pillars. */
    static BlockPos shrine(ServerLevel l, BlockPos at) {
        BlockPos c = top(l, at);
        clear(l, c, 11, 16);
        for (int x = -11; x <= 11; x++) for (int z = -11; z <= 11; z++)
            for (int y = -4; y < 0; y++) set(l, c.offset(x, y, z), (x * x + z * z) % 7 == 0 ? b(Blocks.POLISHED_BLACKSTONE_BRICKS) : b(Blocks.BLACKSTONE));
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int y = 0; y < 8; y++) set(l, c.offset(sx * 5, y, 9), b(Blocks.POLISHED_BLACKSTONE));
            set(l, c.offset(sx * 5, 8, 9), b(Blocks.SOUL_LANTERN));
            for (int z = -8; z <= 8; z += 4) { set(l, c.offset(sx * 9, 0, z), b(Blocks.SOUL_SOIL)); set(l, c.offset(sx * 9, 1, z), b(Blocks.SOUL_FIRE)); }
        }
        for (int x = -6; x <= 6; x++) set(l, c.offset(x, 7, 9), b(Blocks.BLUE_TERRACOTTA));
        return c;
    }

    /** A ring of brain and fire coral rising out of deep water around a shallow lagoon. */
    static BlockPos atoll(ServerLevel l, BlockPos at) {
        int sea = l.getSeaLevel();
        BlockPos c = new BlockPos(at.getX(), sea, at.getZ());
        BlockState[] coral = {b(Blocks.BRAIN_CORAL_BLOCK), b(Blocks.FIRE_CORAL_BLOCK), b(Blocks.TUBE_CORAL_BLOCK), b(Blocks.PRISMARINE)};
        for (int x = -16; x <= 16; x++) for (int z = -16; z <= 16; z++) {
            double d = Math.sqrt(x * x + z * z);
            if (d > 16) continue;
            int floor = ground(l, c.getX() + x, c.getZ() + z);
            boolean ring = d > 10;
            int topY = ring ? sea + 1 + ((x * 5 + z * 3) & 1) : sea - 3;
            for (int y = floor; y <= topY; y++) set(l, new BlockPos(c.getX() + x, y, c.getZ() + z), ring ? coral[(x + z + y) & 3] : b(Blocks.SAND));
            for (int y = topY + 1; y <= sea; y++) set(l, new BlockPos(c.getX() + x, y, c.getZ() + z), b(Blocks.WATER));
        }
        return c.above(2);
    }

    /** A basalt cone with a lava crater and magma streaks down its flanks. */
    static BlockPos volcano(ServerLevel l, BlockPos at) {
        BlockPos c = top(l, at);
        for (int x = -18; x <= 18; x++) for (int z = -18; z <= 18; z++) {
            double d = Math.sqrt(x * x + z * z);
            if (d > 18) continue;
            int h = (int) ((18 - d) * 1.1);
            for (int y = 0; y < h; y++)
                set(l, c.offset(x, y, z), ((x + z * 3 + y) % 9 == 0) ? b(Blocks.MAGMA_BLOCK) : (y % 3 == 0 ? b(Blocks.SMOOTH_BASALT) : b(Blocks.BASALT)));
        }
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) {
            if (x * x + z * z > 16) continue;
            for (int y = 15; y < 22; y++) set(l, c.offset(x, y, z), b(Blocks.AIR));
            set(l, c.offset(x, 14, z), b(Blocks.LAVA));
        }
        clear(l, c.offset(0, 0, 22), 8, 12);
        return c.offset(0, 0, 22);
    }

    /** Bubbling pools over magma, ringed with calcite. */
    static BlockPos spring(ServerLevel l, BlockPos at) {
        BlockPos c = top(l, at);
        clear(l, c, 12, 10);
        for (int x = -12; x <= 12; x++) for (int z = -12; z <= 12; z++) set(l, c.offset(x, -1, z), b(Blocks.CALCITE));
        int[][] pools = {{-5, -4}, {5, 3}, {0, 7}};
        for (int[] pl : pools)
            for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) {
                if (x * x + z * z > 9) continue;
                set(l, c.offset(pl[0] + x, -3, pl[1] + z), b(Blocks.MAGMA_BLOCK));
                set(l, c.offset(pl[0] + x, -2, pl[1] + z), b(Blocks.WATER));
                set(l, c.offset(pl[0] + x, -1, pl[1] + z), b(Blocks.WATER));
            }
        return c;
    }

    /** A sunken pit of slime and moss under hanging roots. */
    static BlockPos pit(ServerLevel l, BlockPos at) {
        BlockPos c = top(l, at);
        clear(l, c, 12, 10);
        for (int x = -12; x <= 12; x++) for (int z = -12; z <= 12; z++) {
            double d = Math.sqrt(x * x + z * z);
            int depth = d < 7 ? 3 : d < 10 ? 1 : 0;
            for (int y = -depth; y < 0; y++) set(l, c.offset(x, y, z), b(Blocks.AIR));
            set(l, c.offset(x, -depth - 1, z), d < 5 ? b(Blocks.SLIME_BLOCK) : (x + z) % 3 == 0 ? b(Blocks.MOSS_BLOCK) : b(Blocks.MUD));
        }
        return c.below(3);
    }

    /** A giant hollow jungle tree with a mossy floor inside. */
    static BlockPos tree(ServerLevel l, BlockPos at) {
        BlockPos c = top(l, at);
        for (int y = 0; y < 30; y++) for (int x = -6; x <= 6; x++) for (int z = -6; z <= 6; z++) {
            double d = Math.sqrt(x * x + z * z);
            if (d > 6) continue;
            boolean wall = d > 4.6, door = z > 3 && Math.abs(x) <= 2 && y < 6;
            set(l, c.offset(x, y, z), wall && !door ? b(Blocks.JUNGLE_WOOD) : b(Blocks.AIR));
        }
        for (int x = -11; x <= 11; x++) for (int z = -11; z <= 11; z++) for (int y = 28; y < 33; y++)
            if (x * x + z * z + (y - 30) * (y - 30) * 4 < 121) set(l, c.offset(x, y, z), b(Blocks.JUNGLE_LEAVES).setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true));
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) set(l, c.offset(x, -1, z), b(Blocks.MOSS_BLOCK));
        clear(l, c.offset(0, 0, 14), 8, 14);
        return c.offset(0, 0, 14);
    }
}
