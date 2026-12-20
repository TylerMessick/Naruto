package com.tylermessick.shinobipath.village;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.tylermessick.shinobipath.ShinobiPath;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.io.Reader;
import java.util.HashMap;
import java.util.Map;

/**
 * The Hidden Leaf village (GDD: Villages): placed by code once per world near world spawn, from per-piece templates
 * (data/shinobipath/structure/leaf/*.nbt, written by tools/structures/gen_leaf.py) laid out by
 * data/shinobipath/shinobipath/leaf_site.json. World spawn moves to the village square. Remembers its markers and keeps
 * its villagers and training dummies stocked.
 */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID)
public final class LeafSite extends SavedData {
    public static final int RING_MIN = 40, RING_MAX = 260;
    static volatile BlockPos CENTER;

    private boolean placed;
    private BlockPos origin = BlockPos.ZERO;
    private int sx, sz;
    private final Map<String, BlockPos> markers = new HashMap<>();

    private static final Factory<LeafSite> FACTORY = new Factory<>(LeafSite::new, LeafSite::load, null);

    public static LeafSite get(MinecraftServer server) {
        LeafSite s = server.overworld().getDataStorage().computeIfAbsent(FACTORY, "shinobipath_leaf_site");
        if (s.placed) CENTER = s.origin.offset(s.sx / 2, 0, s.sz / 2);
        return s;
    }

    private static LeafSite load(CompoundTag t, HolderLookup.Provider p) {
        LeafSite s = new LeafSite();
        s.placed = t.getBoolean("placed");
        s.origin = BlockPos.of(t.getLong("origin"));
        s.sx = t.getInt("sx");
        s.sz = t.getInt("sz");
        CompoundTag m = t.getCompound("markers");
        for (String k : m.getAllKeys()) s.markers.put(k, BlockPos.of(m.getLong(k)));
        return s;
    }

    @Override
    public CompoundTag save(CompoundTag t, HolderLookup.Provider p) {
        t.putBoolean("placed", placed);
        t.putLong("origin", origin.asLong());
        t.putInt("sx", sx);
        t.putInt("sz", sz);
        CompoundTag m = new CompoundTag();
        markers.forEach((k, v) -> m.putLong(k, v.asLong()));
        t.put("markers", m);
        return t;
    }

    public boolean placed() { return placed; }
    /** The built Hidden Leaf, or a Leaf-style Minecraft village standing in for it: markers point somewhere real. */
    public boolean ready() { return placed || VanillaVillages.LEAF_CENTER != null; }
    public BlockPos origin() { return origin; }
    public BlockPos marker(String name) {
        // no Hidden Leaf built: the first Leaf-style Minecraft village stands in (its bell is the square)
        if (!placed && VanillaVillages.LEAF_CENTER != null) {
            BlockPos c = VanillaVillages.LEAF_CENTER;
            return switch (name) { case "gate" -> c.offset(24, 0, 0); case "arena" -> c.offset(0, 0, -20); default -> c; };
        }
        return markers.getOrDefault(name, origin);
    }

    /** True within {@code r} blocks of the village centre (no bandits spawn there). */
    public static boolean nearVillage(LevelAccessor level, BlockPos pos, int r) {
        BlockPos c = CENTER;
        if (c == null) c = VanillaVillages.LEAF_CENTER;
        if (c == null) return false;
        long dx = pos.getX() - c.getX(), dz = pos.getZ() - c.getZ();
        return dx * dx + dz * dz < (long) r * r;
    }

    // ---------------------------------------------------------------- placement

    @SubscribeEvent
    static void onStarted(ServerStartedEvent e) {
        MinecraftServer server = e.getServer();
        CENTER = null;
        VanillaVillages.LEAF_CENTER = null;
        if (server instanceof net.minecraft.gametest.framework.GameTestServer || Boolean.getBoolean("shinobipath.novillage")) return;
        VanillaVillages.get(server);
        if (!com.tylermessick.shinobipath.config.ShinobiConfig.customVillages()) return;
        LeafSite s = get(server);
        if (!s.placed) {
            try {
                s.place(server.overworld(), null, true);
            } catch (Exception ex) {
                ShinobiPath.LOG.error("Hidden Leaf placement failed", ex);
            }
        }
    }

    static JsonObject layout(MinecraftServer server) {
        var res = server.getResourceManager().getResource(ShinobiPath.id("shinobipath/leaf_site.json"));
        if (res.isEmpty()) throw new IllegalStateException("missing data/shinobipath/shinobipath/leaf_site.json");
        try (Reader r = res.get().openAsReader()) {
            return JsonParser.parseReader(r).getAsJsonObject();
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    /** Levels the site and places every piece. {@code at} forces the ground-level north-west corner. */
    public void place(ServerLevel level, BlockPos at, boolean moveSpawn) {
        JsonObject lay = layout(level.getServer());
        sx = lay.get("size_x").getAsInt();
        sz = lay.get("size_z").getAsInt();
        int depth = lay.get("foundation").getAsInt();
        BlockPos o = at != null ? at : pickSite(level, sx, sz);
        long t0 = System.currentTimeMillis();
        prepare(level, o, sx, sz, depth);
        StructurePlaceSettings set = new StructurePlaceSettings().setIgnoreEntities(false);
        RandomSource rnd = RandomSource.create(o.asLong());
        for (JsonElement el : lay.getAsJsonArray("pieces")) {
            JsonObject pc = el.getAsJsonObject();
            JsonArray off = pc.getAsJsonArray("offset");
            BlockPos p = o.offset(off.get(0).getAsInt(), off.get(1).getAsInt() - depth, off.get(2).getAsInt());
            StructureTemplate tpl = level.getStructureManager().getOrCreate(ShinobiPath.id("leaf/" + pc.get("template").getAsString()));
            tpl.placeInWorld(level, p, p, set, rnd, 2 | 16);
        }
        markers.clear();
        JsonObject mk = lay.getAsJsonObject("markers");
        for (String k : mk.keySet()) {
            JsonArray a = mk.getAsJsonArray(k);
            markers.put(k, o.offset(a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt()));
        }
        origin = o;
        placed = true;
        CENTER = o.offset(sx / 2, 0, sz / 2);
        setDirty();
        restock(level);
        if (moveSpawn) level.setDefaultSpawnPos(marker("square"), 0);
        ShinobiPath.LOG.info("Hidden Leaf placed at {} in {} ms", o, System.currentTimeMillis() - t0);
    }

    /** Puts back missing villagers and training dummies. Every minute while loaded, and from /shinobi village restock. */
    public int restock(ServerLevel level) {
        if (!placed) return 0;
        JsonObject lay = layout(level.getServer());
        int n = 0;
        for (JsonElement el : lay.getAsJsonArray("npcs")) {
            JsonObject o = el.getAsJsonObject();
            JsonArray a = o.getAsJsonArray("at");
            BlockPos p = origin.offset(a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt());
            if (!level.isLoaded(p)) continue;
            Role r = Role.byId(o.get("role").getAsString());
            int skin = o.has("skin") ? o.get("skin").getAsInt() : 0;
            var near = level.getEntitiesOfClass(TownNpc.class, new net.minecraft.world.phys.AABB(p).inflate(r == Role.VILLAGER ? 20 : 3),
                    t -> t.role() == r && t.skin() == Math.floorMod(skin, r.skins));
            if (!near.isEmpty()) continue;
            TownNpc t = VillageReg.TOWN_NPC.get().create(level);
            if (t == null) continue;
            float yaw = a.get(3).getAsFloat();
            t.setup(r, skin, p, yaw);
            t.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, yaw, 0);
            t.setYHeadRot(yaw);
            t.setYBodyRot(yaw);
            level.addFreshEntity(t);
            n++;
        }
        for (JsonElement el : lay.getAsJsonArray("dummies")) {
            JsonArray a = el.getAsJsonArray();
            BlockPos p = origin.offset(a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt());
            if (!level.isLoaded(p)) continue;
            var box = new net.minecraft.world.phys.AABB(p).inflate(0.8, 1, 0.8);
            if (!level.getEntitiesOfClass(com.tylermessick.shinobipath.entity.TrainingDummy.class, box).isEmpty()) continue;
            var d = com.tylermessick.shinobipath.registry.ModRegistries.TRAINING_DUMMY.get().create(level);
            if (d == null) continue;
            float yaw = a.get(3).getAsFloat();
            d.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, yaw, 0);
            d.setYHeadRot(yaw);
            d.setYBodyRot(yaw);
            d.setPersistenceRequired();
            level.addFreshEntity(d);
            n++;
        }
        return n;
    }

    @SubscribeEvent
    static void onServerTick(ServerTickEvent.Post e) {
        MinecraftServer server = e.getServer();
        if (server.getTickCount() % 1200 != 600 || server instanceof net.minecraft.gametest.framework.GameTestServer) return;
        LeafSite s = get(server);
        if (s.placed) s.restock(server.overworld());
    }

    private static BlockPos pickSite(ServerLevel level, int sx, int sz) {
        BlockPos spawn = level.getSharedSpawnPos();
        BlockPos best = null;
        double bestScore = Double.MAX_VALUE;
        for (int ring = RING_MIN; ring <= RING_MAX && (best == null || bestScore > 5); ring += 55) {
            for (int k = 0; k < 12; k++) {
                double a = Math.PI * 2 * k / 12;
                int cx = spawn.getX() + (int) Math.round(Math.cos(a) * ring), cz = spawn.getZ() + (int) Math.round(Math.sin(a) * ring);
                double score = siteScore(level, cx - sx / 2, cz - sz / 2, sx, sz);
                if (score < bestScore) {
                    bestScore = score;
                    best = new BlockPos(cx - sx / 2, 0, cz - sz / 2);
                }
            }
        }
        if (best == null) best = spawn.offset(-sx / 2, 0, -RING_MIN - sz / 2);
        int y = medianHeight(level, best.getX(), best.getZ(), sx, sz);
        return new BlockPos(best.getX(), Math.max(level.getSeaLevel() + 1, y), best.getZ());
    }

    private static double siteScore(ServerLevel level, int x0, int z0, int sx, int sz) {
        double sum = 0, sum2 = 0;
        int n = 0, wet = 0;
        var gen = level.getChunkSource().getGenerator();
        var rs = level.getChunkSource().randomState();
        for (int i = 0; i <= 4; i++) {
            for (int j = 0; j <= 4; j++) {
                int x = x0 + sx * i / 4, z = z0 + sz * j / 4;
                int h = gen.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, rs);
                int hw = gen.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, level, rs);
                if (hw > h + 1) wet++;
                var b = level.getBiome(new BlockPos(x, h, z));
                if (b.is(BiomeTags.IS_OCEAN) || b.is(BiomeTags.IS_RIVER)) wet++;
                if (b.is(BiomeTags.IS_FOREST)) sum -= 0; // forests are fine; the village sits in Fire Country woods
                sum += h;
                sum2 += (double) h * h;
                n++;
            }
        }
        double mean = sum / n;
        return Math.sqrt(Math.max(0, sum2 / n - mean * mean)) + wet * 40;
    }

    private static int medianHeight(ServerLevel level, int x0, int z0, int sx, int sz) {
        int[] hs = new int[25];
        int n = 0;
        var gen = level.getChunkSource().getGenerator();
        var rs = level.getChunkSource().randomState();
        for (int i = 0; i <= 4; i++)
            for (int j = 0; j <= 4; j++)
                hs[n++] = gen.getBaseHeight(x0 + sx * i / 4, z0 + sz * j / 4, Heightmap.Types.WORLD_SURFACE_WG, level, rs);
        java.util.Arrays.sort(hs);
        return hs[12];
    }

    /** Flattens the footprint to ground level o.y and blends a 12-block skirt back to the natural ground. */
    private static void prepare(ServerLevel level, BlockPos o, int sx, int sz, int depth) {
        int skirt = 12;
        BlockState air = Blocks.AIR.defaultBlockState(), dirt = Blocks.DIRT.defaultBlockState(), grass = Blocks.GRASS_BLOCK.defaultBlockState();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int x = -skirt; x < sx + skirt; x++) {
            for (int z = -skirt; z < sz + skirt; z++) {
                int wx = o.getX() + x, wz = o.getZ() + z;
                level.getChunk(wx >> 4, wz >> 4);
                int natural = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, wx, wz);
                int dOut = Math.max(Math.max(-x, x - (sx - 1)), Math.max(-z, z - (sz - 1)));
                int target;
                if (dOut <= 0) target = o.getY();
                else {
                    double f = Math.min(1, dOut / (double) skirt);
                    f = f * f * (3 - 2 * f);
                    target = (int) Math.round(o.getY() + (natural - 1 - o.getY()) * f) + 1;
                }
                for (int y = Math.min(natural, target) - (dOut <= 0 ? depth : 0); y < target; y++) {
                    m.set(wx, y, wz);
                    BlockState cur = level.getBlockState(m);
                    if (cur.isAir() || cur.canBeReplaced() || cur.is(BlockTags.LEAVES) || cur.is(BlockTags.LOGS) || !cur.getFluidState().isEmpty())
                        level.setBlock(m, y == target - 1 ? grass : dirt, 2 | 16);
                    else if (y == target - 1 && cur.is(Blocks.DIRT)) level.setBlock(m, grass, 2 | 16);
                }
                int top = Math.max(natural, target) + (dOut <= 0 ? 60 : 30);
                for (int y = target; y < top; y++) {
                    m.set(wx, y, wz);
                    if (!level.getBlockState(m).isAir()) level.setBlock(m, air, 2 | 16);
                }
                if (dOut > 0) {
                    m.set(wx, target - 1, wz);
                    if (level.getBlockState(m).is(Blocks.DIRT)) level.setBlock(m, grass, 2 | 16);
                }
            }
        }
    }
}
