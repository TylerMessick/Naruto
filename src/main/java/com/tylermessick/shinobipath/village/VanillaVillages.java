package com.tylermessick.shinobipath.village;

import com.tylermessick.shinobipath.ShinobiPath;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.PoiTypeTags;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Shinobi in ordinary Minecraft villages. The first time a player comes near a village's bell, the village becomes a
 * shinobi village: plains and other villages are Leaf villages, desert ones Sand, taiga Cloud, snowy Mist and savanna
 * Stone. Its Mission Desk (or Kage's aide), shop, ramen stand, sensei, exam proctor, broker (and in Leaf villages the arena
 * master) each take a spot by one of the village's workstations, or around the bell when there are too few, and live
 * there. Anyone missing is put back every minute while the village is loaded.
 */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID)
public final class VanillaVillages extends SavedData {
    /** village bell (as a long) -> {id: leaf/sand/..., spots: {role: pos}} */
    private final CompoundTag villages = new CompoundTag();
    /** The first Leaf-style village found, standing in for the Hidden Leaf square when the custom village isn't built. */
    public static volatile BlockPos LEAF_CENTER;

    private static final Factory<VanillaVillages> FACTORY = new Factory<>(VanillaVillages::new, VanillaVillages::load, null);

    public static VanillaVillages get(MinecraftServer s) {
        VanillaVillages v = s.overworld().getDataStorage().computeIfAbsent(FACTORY, "shinobipath_vanilla_villages");
        if (LEAF_CENTER == null) LEAF_CENTER = v.center("leaf");
        return v;
    }

    private static VanillaVillages load(CompoundTag t, HolderLookup.Provider p) {
        VanillaVillages v = new VanillaVillages();
        v.villages.merge(t.getCompound("villages"));
        return v;
    }

    @Override
    public CompoundTag save(CompoundTag t, HolderLookup.Provider p) {
        t.put("villages", villages.copy());
        return t;
    }

    /** The bell of the first village of this kind (leaf, sand, mist, cloud, stone), or null. */
    @Nullable
    public BlockPos center(String id) {
        for (String k : villages.getAllKeys()) if (villages.getCompound(k).getString("id").equals(id)) return BlockPos.of(Long.parseLong(k));
        return null;
    }

    /** True within {@code r} blocks of any shinobi village's bell. */
    public boolean near(BlockPos p, int r) {
        for (String k : villages.getAllKeys()) if (BlockPos.of(Long.parseLong(k)).closerThan(p, r)) return true;
        return false;
    }

    static String kind(ServerLevel l, BlockPos bell) {
        var b = l.getBiome(bell);
        if (b.is(Tags.Biomes.IS_DESERT)) return "sand";
        if (b.is(Tags.Biomes.IS_SNOWY)) return "mist";
        if (b.is(Tags.Biomes.IS_TAIGA)) return "cloud";
        if (b.is(Tags.Biomes.IS_SAVANNA)) return "stone";
        return "leaf";
    }

    static Role aide(String id) {
        return switch (id) {
            case "sand" -> Role.KAZEKAGE_AIDE;
            case "mist" -> Role.MIST_AIDE;
            case "cloud" -> Role.CLOUD_AIDE;
            case "stone" -> Role.STONE_AIDE;
            default -> Role.CLERK;
        };
    }

    static List<Role> cast(String id) {
        List<Role> r = new ArrayList<>(List.of(aide(id), Role.SHOP, Role.RAMEN, Role.SENSEI, Role.PROCTOR, Role.BROKER));
        if (id.equals("leaf")) r.add(Role.ARENA_MASTER);
        return r;
    }

    @SubscribeEvent
    static void onTick(ServerTickEvent.Post e) {
        MinecraftServer s = e.getServer();
        if (s instanceof net.minecraft.gametest.framework.GameTestServer) return;
        ServerLevel l = s.overworld();
        long t = l.getGameTime();
        if (t % 100 != 23) return;
        VanillaVillages v = get(s);
        for (ServerPlayer p : l.players()) {
            Optional<BlockPos> bell = l.getPoiManager().findClosest(h -> h.is(PoiTypes.MEETING), p.blockPosition(), 96, PoiManager.Occupancy.ANY);
            if (bell.isEmpty()) continue;
            String key = Long.toString(bell.get().asLong());
            if (!v.villages.contains(key)) v.settle(l, bell.get(), p);
        }
        if (t % 1200 == 23) for (String k : v.villages.getAllKeys()) v.restock(l, BlockPos.of(Long.parseLong(k)));
    }

    /** Makes a village a shinobi village: picks each role's spot and puts everyone there. */
    void settle(ServerLevel l, BlockPos bell, ServerPlayer by) {
        String id = kind(l, bell);
        List<BlockPos> sites = new ArrayList<>(l.getPoiManager().findAll(h -> h.is(PoiTypeTags.ACQUIRABLE_JOB_SITE), x -> true, bell, 48,
                PoiManager.Occupancy.ANY).toList());
        sites.sort(Comparator.comparingDouble(x -> x.distSqr(bell)));
        CompoundTag spots = new CompoundTag();
        List<Role> roles = cast(id);
        int ring = 0;
        for (int i = 0; i < roles.size(); i++) {
            Role r = roles.get(i);
            BlockPos at = null;
            // the desk stands by the bell; everyone else by a workstation of their own
            if (i > 0) while (at == null && !sites.isEmpty()) at = beside(l, sites.remove(0));
            if (at == null) {
                double a = ring++ * Math.PI * 2 / 7;
                int x = bell.getX() + (int) Math.round(Math.cos(a) * (i == 0 ? 2 : 6)), z = bell.getZ() + (int) Math.round(Math.sin(a) * (i == 0 ? 2 : 6));
                at = new BlockPos(x, l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            }
            spots.putLong(r.id(), at.asLong());
        }
        CompoundTag c = new CompoundTag();
        c.putString("id", id);
        c.put("spots", spots);
        villages.put(Long.toString(bell.asLong()), c);
        setDirty();
        if (id.equals("leaf") && LEAF_CENTER == null) LEAF_CENTER = bell;
        restock(l, bell);
        by.displayClientMessage(net.minecraft.network.chat.Component.translatable("village.shinobipath.vanilla_found",
                net.minecraft.network.chat.Component.translatable("village.shinobipath." + id)).withStyle(net.minecraft.ChatFormatting.GOLD), false);
    }

    /** A standing spot next to a workstation: an open block on solid ground beside it. */
    @Nullable
    static BlockPos beside(ServerLevel l, BlockPos site) {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos p = site.relative(d);
            if (l.getBlockState(p).isAir() && l.getBlockState(p.above()).isAir() && l.getBlockState(p.below()).isFaceSturdy(l, p.below(), Direction.UP)) return p;
        }
        return null;
    }

    /** Puts back anyone missing from a loaded village. */
    void restock(ServerLevel l, BlockPos bell) {
        if (!l.isLoaded(bell)) return;
        CompoundTag c = villages.getCompound(Long.toString(bell.asLong()));
        CompoundTag spots = c.getCompound("spots");
        for (String rid : spots.getAllKeys()) {
            Role r = Role.byId(rid);
            BlockPos p = BlockPos.of(spots.getLong(rid));
            if (!l.isLoaded(p)) continue;
            if (!l.getEntitiesOfClass(TownNpc.class, new AABB(p).inflate(24), t -> t.role() == r).isEmpty()) continue;
            TownNpc t = VillageReg.TOWN_NPC.get().create(l);
            if (t == null) continue;
            float yaw = (float) Math.toDegrees(Math.atan2(-(bell.getX() - p.getX()), bell.getZ() - p.getZ()));
            t.setup(r, 0, p, yaw);
            t.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, yaw, 0);
            t.setYHeadRot(yaw);
            t.setYBodyRot(yaw);
            l.addFreshEntity(t);
        }
    }
}
