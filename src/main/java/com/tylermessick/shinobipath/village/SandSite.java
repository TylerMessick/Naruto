package com.tylermessick.shinobipath.village;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.invasion.BijuuSite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * The Hidden Sand village (GDD 0.3, Wind Country): built by code the first time a player stands in a desert. A sandstone
 * wall ring with one gate, round domed houses, and the domed Kazekage tower in the middle, where the Kazekage's aide
 * runs the stall and the mission board. A broker keeps a back-alley stall by the wall. Shukaku's den, a sunken ruin, lies
 * about 150 blocks out in the dunes.
 */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID)
public final class SandSite extends SavedData {
    public static final int R = 34;
    private boolean placed;
    private BlockPos center = BlockPos.ZERO, den = BlockPos.ZERO;

    private static final Factory<SandSite> FACTORY = new Factory<>(SandSite::new, SandSite::load, null);

    public static SandSite get(ServerLevel l) {
        return l.getServer().overworld().getDataStorage().computeIfAbsent(FACTORY, "shinobipath_sand_site");
    }

    private static SandSite load(CompoundTag t, HolderLookup.Provider p) {
        SandSite s = new SandSite();
        s.placed = t.getBoolean("placed");
        s.center = BlockPos.of(t.getLong("center"));
        s.den = BlockPos.of(t.getLong("den"));
        return s;
    }

    @Override
    public CompoundTag save(CompoundTag t, HolderLookup.Provider p) {
        t.putBoolean("placed", placed);
        t.putLong("center", center.asLong());
        t.putLong("den", den.asLong());
        return t;
    }

    public boolean placed() { return placed; }
    public BlockPos center() { return center; }

    public static boolean desert(Level l, BlockPos p) { return l.getBiome(p).is(Tags.Biomes.IS_DESERT); }

    @SubscribeEvent
    static void onTick(ServerTickEvent.Post e) {
        ServerLevel l = e.getServer().overworld();
        if (l.getGameTime() % 100 != 7) return;
        SandSite s = get(l);
        for (ServerPlayer p : l.players()) {
            if (!s.placed) {
                if (!desert(l, p.blockPosition())) continue;
                BlockPos c = find(l, p.blockPosition());
                if (c == null) continue;
                if (!com.tylermessick.shinobipath.config.ShinobiConfig.customVillages()) {
                    // no Hidden Sand: only Shukaku's den goes into the dunes
                    s.center = c;
                    s.den = buildDen(l, c);
                    s.placed = true;
                    s.setDirty();
                    BijuuSite.setDen(e.getServer(), "shukaku", s.den);
                    continue;
                }
                build(l, c);
                s.center = c;
                s.den = buildDen(l, c);
                s.placed = true;
                s.setDirty();
                BijuuSite.setDen(e.getServer(), "shukaku", s.den);
            }
            if (com.tylermessick.shinobipath.config.ShinobiConfig.customVillages() && p.blockPosition().closerThan(s.center, 96)) staff(l, s.center);
        }
    }

    /** A spot 48..120 blocks ahead of the player where the dunes are fairly level. */
    static BlockPos find(ServerLevel l, BlockPos from) {
        for (int d = 48; d <= 120; d += 12) for (int a = 0; a < 8; a++) {
            double ang = a * Math.PI / 4;
            int x = from.getX() + (int) (Math.cos(ang) * d), z = from.getZ() + (int) (Math.sin(ang) * d);
            BlockPos p = new BlockPos(x, ground(l, x, z), z);
            if (!desert(l, p)) continue;
            int lo = 999, hi = -999;
            for (int dx = -R; dx <= R; dx += R / 2) for (int dz = -R; dz <= R; dz += R / 2) {
                int y = ground(l, x + dx, z + dz);
                lo = Math.min(lo, y); hi = Math.max(hi, y);
            }
            if (hi - lo <= 7) return p.atY(lo + 1);
        }
        return null;
    }

    static int ground(ServerLevel l, int x, int z) {
        l.getChunk(x >> 4, z >> 4);
        return l.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
    }

    static void set(ServerLevel l, BlockPos p, BlockState s) { l.setBlock(p, s, 2); }

    static void build(ServerLevel l, BlockPos c) {
        BlockState ss = Blocks.SMOOTH_SANDSTONE.defaultBlockState(), cut = Blocks.CUT_SANDSTONE.defaultBlockState(),
                chis = Blocks.CHISELED_SANDSTONE.defaultBlockState(), air = Blocks.AIR.defaultBlockState(), sand = Blocks.SAND.defaultBlockState();
        // level the ground: sandstone fill below, air above, a packed-sand floor
        for (int x = -R - 2; x <= R + 2; x++) for (int z = -R - 2; z <= R + 2; z++) {
            if (x * x + z * z > (R + 2) * (R + 2)) continue;
            for (int y = -6; y <= 20; y++) set(l, c.offset(x, y, z), y < -1 ? Blocks.SANDSTONE.defaultBlockState() : y == -1 ? sand : air);
        }
        // the wall ring, 7 high, with a gate on the south
        for (int a = 0; a < 720; a++) {
            double ang = a * Math.PI / 360;
            for (int t = 0; t < 3; t++) {
                int x = (int) Math.round(Math.cos(ang) * (R - t)), z = (int) Math.round(Math.sin(ang) * (R - t));
                boolean gate = z > 0 && Math.abs(x) <= 2;
                for (int y = 0; y < 7; y++) set(l, c.offset(x, y, z), gate && y < 5 ? air : y == 6 ? cut : ss);
            }
        }
        // round domed houses around a central plaza
        int[][] houses = {{-20, -12}, {-22, 6}, {-10, -24}, {12, -22}, {22, -8}, {20, 10}, {-8, 20}, {10, 22}};
        for (int[] h : houses) dome(l, c.offset(h[0], 0, h[1]), 4, ss, cut, true);
        // the Kazekage tower: a wide drum and dome, a round window band, and the kanji-less disk on its face
        dome(l, c, 9, ss, cut, false);
        for (int y = 0; y < 3; y++) for (int dx = -1; dx <= 1; dx++) set(l, c.offset(dx, y, 9), air);
        for (int dx = -2; dx <= 2; dx++) for (int dy = 8; dy <= 10; dy++) set(l, c.offset(dx, dy, 9), (dx + dy) % 2 == 0 ? chis : Blocks.ORANGE_TERRACOTTA.defaultBlockState());
        set(l, c.offset(0, 4, 0), Blocks.LANTERN.defaultBlockState());
        // market awnings in the plaza and a well
        for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) set(l, c.offset(i, -1, 16 + j), Blocks.WATER.defaultBlockState());
        for (int x = -16; x <= 16; x += 8) for (int dz = 14; dz <= 18; dz++) set(l, c.offset(x, 3, dz), Blocks.RED_WOOL.defaultBlockState());
    }

    /** A blocky round house: a drum of radius r and height 4 (or 6 for the tower) capped by a stepped dome, door to the south. */
    static void dome(ServerLevel l, BlockPos c, int r, BlockState wall, BlockState rim, boolean door) {
        int drum = r > 6 ? 7 : 4;
        for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
            double d = Math.sqrt(x * x + z * z);
            if (d > r + 0.4) continue;
            boolean edge = d > r - 0.8;
            for (int y = 0; y < drum; y++) if (edge) set(l, c.offset(x, y, z), y == drum - 1 ? rim : wall);
            for (int y = 0; y <= r; y++) {
                double top = Math.sqrt(Math.max(0, r * r - y * y * 1.0));
                if (d <= top + 0.4 && d > top - 1.2) set(l, c.offset(x, drum + y, z), wall);
            }
        }
        if (door) for (int y = 0; y < 2; y++) set(l, c.offset(0, y, r), Blocks.AIR.defaultBlockState());
        for (int a = 0; a < 4; a++) {
            int x = a % 2 == 0 ? r : -r, z = 0;
            if (a > 1) { x = 0; z = -r; }
            set(l, c.offset(x, 2, z), Blocks.ORANGE_STAINED_GLASS_PANE.defaultBlockState());
        }
    }

    /** Shukaku's den: a sunken sandstone ruin with a sealed tea-kettle-shaped urn of blocks at its heart, ~150 blocks out. */
    static BlockPos buildDen(ServerLevel l, BlockPos c) {
        int x = c.getX() + 150, z = c.getZ() - 40;
        BlockPos b = new BlockPos(x, ground(l, x, z) - 4, z);
        for (int dx = -10; dx <= 10; dx++) for (int dz = -10; dz <= 10; dz++) {
            if (dx * dx + dz * dz > 100) continue;
            for (int y = 0; y <= 8; y++) set(l, b.offset(dx, y, dz), Blocks.AIR.defaultBlockState());
            set(l, b.offset(dx, -1, dz), Blocks.SANDSTONE.defaultBlockState());
            if (dx * dx + dz * dz > 80) for (int y = 0; y < 3; y++) set(l, b.offset(dx, y, dz), (dx + y) % 3 == 0 ? Blocks.CHISELED_SANDSTONE.defaultBlockState() : Blocks.CUT_SANDSTONE.defaultBlockState());
        }
        for (int y = 0; y < 4; y++) for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++)
            if (Math.abs(dx) + Math.abs(dz) <= (y == 3 ? 1 : 3)) set(l, b.offset(dx, y, dz), y == 3 ? Blocks.SOUL_SAND.defaultBlockState() : Blocks.TERRACOTTA.defaultBlockState());
        return b.above(5);
    }

    /** Keep the aide, the broker, a ramen cook and a few villagers in place. */
    static void staff(ServerLevel l, BlockPos c) {
        Object[][] who = {{Role.KAZEKAGE_AIDE, 0, 0, 3, 180f}, {Role.BROKER, 0, 26, 0, 90f}, {Role.RAMEN, 0, 12, 16, 270f},
                {Role.VILLAGER, 0, -14, 4, 0f}, {Role.VILLAGER, 1, 14, -4, 90f}, {Role.VILLAGER, 2, -4, 14, 180f}};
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
