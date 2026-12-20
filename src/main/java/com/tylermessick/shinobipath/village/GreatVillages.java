package com.tylermessick.shinobipath.village;

import com.tylermessick.shinobipath.ShinobiPath;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.List;

/**
 * The other great villages (GDD 0.4): the Hidden Mist on foggy coasts, the Hidden Cloud up on mountain peaks and the
 * Hidden Stone in badland canyons. Each is built by code the first time a player stands in its kind of land, with
 * houses in its own style, its Kage tower, and the Kage's aide at the foot of the tower (registration, stall, missions).
 */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID)
public final class GreatVillages extends SavedData {
    public static final int R = 30;

    /** Palette and placement for one village. */
    public record Style(String id, List<TagKey<Biome>> lands, Role aide, BlockState wall, BlockState trim, BlockState roof, BlockState floor,
                        BlockState glass, BlockState light, int slope) {}

    public static final List<Style> STYLES = List.of(
            new Style("mist", List.of(Tags.Biomes.IS_BEACH, Tags.Biomes.IS_SWAMP), Role.MIST_AIDE,
                    Blocks.DARK_OAK_PLANKS.defaultBlockState(), Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState(), Blocks.BLUE_TERRACOTTA.defaultBlockState(),
                    Blocks.SPRUCE_PLANKS.defaultBlockState(), Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState(), Blocks.SOUL_LANTERN.defaultBlockState(), 5),
            new Style("cloud", List.of(Tags.Biomes.IS_MOUNTAIN_PEAK, Tags.Biomes.IS_MOUNTAIN_SLOPE), Role.CLOUD_AIDE,
                    Blocks.CALCITE.defaultBlockState(), Blocks.SMOOTH_QUARTZ.defaultBlockState(), Blocks.YELLOW_TERRACOTTA.defaultBlockState(),
                    Blocks.POLISHED_DIORITE.defaultBlockState(), Blocks.YELLOW_STAINED_GLASS.defaultBlockState(), Blocks.LANTERN.defaultBlockState(), 14),
            new Style("stone", List.of(Tags.Biomes.IS_BADLANDS), Role.STONE_AIDE,
                    Blocks.TERRACOTTA.defaultBlockState(), Blocks.MUD_BRICKS.defaultBlockState(), Blocks.BROWN_TERRACOTTA.defaultBlockState(),
                    Blocks.PACKED_MUD.defaultBlockState(), Blocks.BROWN_STAINED_GLASS.defaultBlockState(), Blocks.LANTERN.defaultBlockState(), 9));

    private final CompoundTag placed = new CompoundTag();
    private static final Factory<GreatVillages> FACTORY = new Factory<>(GreatVillages::new, GreatVillages::load, null);

    public static GreatVillages get(ServerLevel l) {
        return l.getServer().overworld().getDataStorage().computeIfAbsent(FACTORY, "shinobipath_great_villages");
    }

    private static GreatVillages load(CompoundTag t, HolderLookup.Provider p) {
        GreatVillages g = new GreatVillages();
        g.placed.merge(t.getCompound("placed"));
        return g;
    }

    @Override
    public CompoundTag save(CompoundTag t, HolderLookup.Provider p) {
        t.put("placed", placed.copy());
        return t;
    }

    /** The centre of a village, or null if it is not built yet. */
    public BlockPos center(String id) { return placed.contains(id) ? BlockPos.of(placed.getLong(id)) : null; }

    static boolean land(ServerLevel l, BlockPos p, Style s) {
        for (TagKey<Biome> t : s.lands()) if (l.getBiome(p).is(t)) return true;
        return false;
    }

    @SubscribeEvent
    static void onTick(ServerTickEvent.Post e) {
        ServerLevel l = e.getServer().overworld();
        if (l.getGameTime() % 100 != 37 || !com.tylermessick.shinobipath.config.ShinobiConfig.customVillages()) return;
        GreatVillages g = get(l);
        for (ServerPlayer p : l.players()) for (Style s : STYLES) {
            BlockPos c = g.center(s.id());
            if (c == null) {
                if (!land(l, p.blockPosition(), s)) continue;
                c = find(l, p.blockPosition(), s);
                if (c == null) continue;
                build(l, c, s);
                g.placed.putLong(s.id(), c.asLong());
                g.setDirty();
            }
            if (p.blockPosition().closerThan(c, 96)) staff(l, c, s);
        }
    }

    static int ground(ServerLevel l, int x, int z) {
        l.getChunk(x >> 4, z >> 4);
        return l.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z) - 1;
    }

    static BlockPos find(ServerLevel l, BlockPos from, Style s) {
        for (int d = 24; d <= 120; d += 12) for (int a = 0; a < 8; a++) {
            double ang = a * Math.PI / 4;
            int x = from.getX() + (int) (Math.cos(ang) * d), z = from.getZ() + (int) (Math.sin(ang) * d);
            BlockPos p = new BlockPos(x, ground(l, x, z), z);
            if (!land(l, p, s)) continue;
            int lo = 999, hi = -999;
            for (int dx = -R; dx <= R; dx += R / 2) for (int dz = -R; dz <= R; dz += R / 2) {
                int y = ground(l, x + dx, z + dz);
                lo = Math.min(lo, y); hi = Math.max(hi, y);
            }
            if (hi - lo <= s.slope()) return p.atY(Math.max(lo + 1, l.getSeaLevel() + 1));
        }
        return null;
    }

    static void set(ServerLevel l, BlockPos p, BlockState s) { l.setBlock(p, s, 2); }

    static void build(ServerLevel l, BlockPos c, Style s) {
        BlockState air = Blocks.AIR.defaultBlockState();
        // a raised round platform: fill below with the village's floor block, clear above
        for (int x = -R - 1; x <= R + 1; x++) for (int z = -R - 1; z <= R + 1; z++) {
            if (x * x + z * z > (R + 1) * (R + 1)) continue;
            for (int y = -8; y <= 24; y++) set(l, c.offset(x, y, z), y < -1 ? s.trim() : y == -1 ? s.floor() : air);
        }
        // the Kage tower: a broad drum with a band of windows and a crowned top
        tower(l, c, 7, 16, s, true);
        int[][] houses = {{-18, -10}, {-20, 8}, {-6, -21}, {14, -18}, {21, -2}, {16, 15}, {-6, 20}, {-16, 19}};
        for (int i = 0; i < houses.length; i++) house(l, c.offset(houses[i][0], 0, houses[i][1]), s, i);
        // Mist: stilt walkways and a mist pond; Cloud: a waterfall pool for training; Stone: rock bridges and spires
        switch (s.id()) {
            case "mist" -> {
                for (int x = -4; x <= 4; x++) for (int z = 18; z <= 26; z++) if ((x * x + (z - 22) * (z - 22)) < 14) set(l, c.offset(x, -1, z), Blocks.WATER.defaultBlockState());
                for (int x = -R + 3; x <= R - 3; x += 6) set(l, c.offset(x, 0, 0), Blocks.DARK_OAK_FENCE.defaultBlockState());
            }
            case "cloud" -> {
                for (int y = 0; y < 10; y++) for (int dz = -1; dz <= 1; dz++) set(l, c.offset(R - 3, y, dz), y < 9 ? Blocks.WATER.defaultBlockState() : s.trim());
                for (int x = R - 8; x <= R - 4; x++) for (int dz = -2; dz <= 2; dz++) set(l, c.offset(x, -1, dz), Blocks.WATER.defaultBlockState());
            }
            default -> {
                for (int[] sp : new int[][]{{-24, -14}, {24, 12}, {-10, -26}, {12, 24}})
                    for (int y = 0; y < 12; y++) for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++)
                        if (Math.abs(dx) + Math.abs(dz) <= 2 - y / 5) set(l, c.offset(sp[0] + dx, y, sp[1] + dz), (y % 3 == 0) ? Blocks.RED_TERRACOTTA.defaultBlockState() : Blocks.ORANGE_TERRACOTTA.defaultBlockState());
            }
        }
        for (int a = 0; a < 16; a++) {
            double ang = a * Math.PI / 8;
            set(l, c.offset((int) (Math.cos(ang) * (R - 2)), 0, (int) (Math.sin(ang) * (R - 2))), s.trim());
            set(l, c.offset((int) (Math.cos(ang) * (R - 2)), 1, (int) (Math.sin(ang) * (R - 2))), s.light());
        }
    }

    static void tower(ServerLevel l, BlockPos c, int r, int h, Style s, boolean door) {
        for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
            double d = Math.sqrt(x * x + z * z);
            if (d > r + 0.4) continue;
            boolean edge = d > r - 0.8;
            for (int y = 0; y < h; y++) {
                if (!edge) { if (y == h / 2 || y == h - 1) set(l, c.offset(x, y, z), s.floor()); continue; }
                set(l, c.offset(x, y, z), y % 5 == 2 && (x + z) % 2 == 0 ? s.glass() : y == h - 1 ? s.trim() : s.wall());
            }
            set(l, c.offset(x, h, z), s.roof());
            if (edge && (x + z) % 2 == 0) set(l, c.offset(x, h + 1, z), s.roof());
        }
        if (door) for (int y = 0; y < 3; y++) for (int dx = -1; dx <= 1; dx++) set(l, c.offset(dx, y, r), Blocks.AIR.defaultBlockState());
        set(l, c.offset(0, 3, 0), s.light());
    }

    static void house(ServerLevel l, BlockPos b, Style s, int i) {
        int w = 3 + i % 2, h = 4;
        for (int x = -w; x <= w; x++) for (int z = -w; z <= w; z++) {
            boolean edge = Math.abs(x) == w || Math.abs(z) == w, corner = Math.abs(x) == w && Math.abs(z) == w;
            for (int y = 0; y < h; y++) if (edge) set(l, b.offset(x, y, z), corner ? s.trim() : y == 1 && (x + z) % 2 == 0 ? s.glass() : s.wall());
        }
        for (int k = 0; k <= w; k++) for (int x = -w - 1 + k; x <= w + 1 - k; x++) for (int z = -w - 1 + k; z <= w + 1 - k; z++)
            if (Math.abs(x) == w + 1 - k || Math.abs(z) == w + 1 - k) set(l, b.offset(x, h + k, z), s.roof());
        for (int y = 0; y < 2; y++) set(l, b.offset(0, y, w), Blocks.AIR.defaultBlockState());
    }

    static void staff(ServerLevel l, BlockPos c, Style s) {
        Object[][] who = {{s.aide(), 0, 0, 9, 0f}, {Role.RAMEN, 0, -10, 6, 90f}, {Role.VILLAGER, 0, 10, -4, 270f}, {Role.VILLAGER, 1, -4, -12, 0f}};
        for (Object[] w : who) {
            Role r = (Role) w[0];
            int skin = (int) w[1];
            BlockPos p = c.offset((int) w[2], 0, (int) w[3]);
            if (!l.isLoaded(p)) continue;
            if (!l.getEntitiesOfClass(TownNpc.class, new AABB(p).inflate(r == Role.VILLAGER ? 20 : 4), t -> t.role() == r && t.skin() == skin % r.skins).isEmpty()) continue;
            TownNpc t = VillageReg.TOWN_NPC.get().create(l);
            if (t == null) continue;
            float yaw = (float) w[4];
            t.setup(r, skin, p, yaw);
            t.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, yaw, 0);
            l.addFreshEntity(t);
        }
    }
}
