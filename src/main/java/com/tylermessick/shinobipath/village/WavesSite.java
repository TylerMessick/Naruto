package com.tylermessick.shinobipath.village;

import com.tylermessick.shinobipath.ShinobiPath;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;

/**
 * The Land of Waves (GDD: Land of Waves): an unfinished bridge reaching out from a coast, placed by code the first time
 * someone takes the bridge mission. The mist pair waits on its deck. Coasts are the Land of Waves in 0.1; no new terrain.
 */
public final class WavesSite extends SavedData {
    /**
     * Template (tools/structures/gen_leaf.py): the bridge runs along +x; template y 6 is sea level and x 6 the shoreline;
     * the deck's walking level is template y 10; its unfinished end is past x LEN - 10.
     */
    public static final int LEN = 56, WIDTH = 9, WALK_Y = 10;

    private boolean placed;
    private BlockPos deck = BlockPos.ZERO;
    private Rotation rot = Rotation.NONE;

    private static final Factory<WavesSite> FACTORY = new Factory<>(WavesSite::new, WavesSite::load, null);

    static WavesSite get(ServerLevel l) {
        return l.getServer().overworld().getDataStorage().computeIfAbsent(FACTORY, "shinobipath_waves_site");
    }

    private static WavesSite load(CompoundTag t, HolderLookup.Provider p) {
        WavesSite s = new WavesSite();
        s.placed = t.getBoolean("placed");
        s.deck = BlockPos.of(t.getLong("deck"));
        s.rot = Rotation.values()[t.getInt("rot")];
        return s;
    }

    @Override
    public CompoundTag save(CompoundTag t, HolderLookup.Provider p) {
        t.putBoolean("placed", placed);
        t.putLong("deck", deck.asLong());
        t.putInt("rot", rot.ordinal());
        return t;
    }

    /** The bridge deck's centre, placing the bridge first if needed (nearest coast to {@code from}). */
    public static BlockPos ensure(ServerLevel level, BlockPos from) {
        WavesSite s = get(level);
        if (!s.placed) s.place(level, find(level, from));
        return s.deck;
    }

    record Spot(BlockPos shore, Rotation rot) {}

    /** Rings outward from the village: a land point whose neighbour 40 blocks along an axis is open ocean. */
    static Spot find(ServerLevel level, BlockPos from) {
        Rotation[] rots = {Rotation.NONE, Rotation.CLOCKWISE_90, Rotation.CLOCKWISE_180, Rotation.COUNTERCLOCKWISE_90};
        int[][] dirs = {{1, 0}, {0, 1}, {-1, 0}, {0, -1}};
        int sea = level.getSeaLevel();
        for (int ring = 300; ring <= 3000; ring += 150) {
            for (int k = 0; k < 24; k++) {
                double a = Math.PI * 2 * k / 24;
                int x = from.getX() + (int) (Math.cos(a) * ring), z = from.getZ() + (int) (Math.sin(a) * ring);
                if (level.getBiome(new BlockPos(x, sea, z)).is(BiomeTags.IS_OCEAN)) continue;
                for (int d = 0; d < 4; d++) {
                    boolean open = true;
                    for (int step = 24; step <= 64 && open; step += 20)
                        open = level.getBiome(new BlockPos(x + dirs[d][0] * step, sea, z + dirs[d][1] * step)).is(BiomeTags.IS_OCEAN);
                    if (open) return new Spot(new BlockPos(x, sea, z), rots[d]);
                }
            }
        }
        return new Spot(from.offset(400, 0, 0).atY(sea), Rotation.NONE);
    }

    void place(ServerLevel level, Spot spot) {
        StructureTemplate tpl = level.getStructureManager().getOrCreate(ShinobiPath.id("waves/bridge"));
        // shore end of the template sits a few blocks inland so the bridge starts on land
        BlockPos o = spot.shore().offset(new BlockPos(-6, -6, -WIDTH / 2).rotate(spot.rot()));
        StructurePlaceSettings set = new StructurePlaceSettings().setRotation(spot.rot());
        tpl.placeInWorld(level, o, o, set, RandomSource.create(o.asLong()), 2 | 16);
        deck = o.offset(new BlockPos(LEN - 16, WALK_Y, WIDTH / 2).rotate(spot.rot()));
        rot = spot.rot();
        placed = true;
        setDirty();
        ShinobiPath.LOG.info("Land of Waves bridge placed at {}", deck);
    }

    /** Raizen and Yukine appear on the deck when a holder of the bridge mission comes within 48 blocks. */
    static void maybeSpawnPair(ServerPlayer p, BlockPos deck) {
        if (p.blockPosition().distSqr(deck) > 48 * 48) return;
        ServerLevel sl = p.serverLevel();
        if (!sl.isLoaded(deck)) return;
        AABB box = new AABB(deck).inflate(64);
        if (!sl.getEntitiesOfClass(NinjaFoe.class, box, f -> f.role() == Role.SWORDSMAN && !f.waterClone).isEmpty()) return;
        NinjaFoe a = VillageReg.SHINOBI.get().create(sl), b = VillageReg.SHINOBI.get().create(sl);
        if (a == null || b == null) return;
        a.setup(Role.SWORDSMAN, 0, 3);
        b.setup(Role.MIRROR, 0, 3);
        a.moveTo(deck.getX() + 0.5, deck.getY(), deck.getZ() + 0.5, p.getYRot() + 180, 0);
        b.moveTo(deck.getX() + 0.5, deck.getY(), deck.getZ() + 3.5, p.getYRot() + 180, 0);
        a.setTarget(p);
        b.setTarget(p);
        if (a instanceof NinjaFoe mf) mf.asMissionFoe();
        sl.addFreshEntity(a);
        if (b instanceof NinjaFoe mf) mf.asMissionFoe();
        sl.addFreshEntity(b);
        Bosses.hiddenMist(a);
        p.displayClientMessage(Component.translatable("mission.shinobipath.waves.arrive"), false);
    }
}
