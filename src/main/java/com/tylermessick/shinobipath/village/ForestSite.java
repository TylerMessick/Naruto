package com.tylermessick.shinobipath.village;

import com.tylermessick.shinobipath.ShinobiPath;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * The Forest of Death (GDD: Forest of Death, 0.2): a fenced ring of giant dark trees with the Chunin Exam tower at its
 * centre. Built by code the first time an examinee needs it, on flat land a few hundred blocks from the Leaf. While
 * anyone is inside, giant centipedes, tigers and leeches prowl it (kept to a handful near each player).
 */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID)
public final class ForestSite extends SavedData {
    public static final int R = 64, TOWER_HALF = 5, TOWER_H = 22;

    private boolean placed;
    private BlockPos center = BlockPos.ZERO;

    private static final Factory<ForestSite> FACTORY = new Factory<>(ForestSite::new, ForestSite::load, null);

    static ForestSite get(ServerLevel l) {
        return l.getServer().overworld().getDataStorage().computeIfAbsent(FACTORY, "shinobipath_forest_site");
    }

    private static ForestSite load(CompoundTag t, HolderLookup.Provider p) {
        ForestSite s = new ForestSite();
        s.placed = t.getBoolean("placed");
        s.center = BlockPos.of(t.getLong("center"));
        return s;
    }

    @Override
    public CompoundTag save(CompoundTag t, HolderLookup.Provider p) {
        t.putBoolean("placed", placed);
        t.putLong("center", center.asLong());
        return t;
    }

    public boolean placed() { return placed; }
    public BlockPos center() { return center; }

    /** The forest's centre (tower base), building the forest first if needed. */
    public static BlockPos ensure(ServerLevel level, BlockPos from) {
        ForestSite s = get(level);
        if (!s.placed) {
            BlockPos c = find(level, from);
            build(level, c);
            s.center = c;
            s.placed = true;
            s.setDirty();
        }
        return s.center;
    }

    public boolean inside(Vec3 p) {
        double dx = p.x - center.getX() - 0.5, dz = p.z - center.getZ() - 0.5;
        return placed && dx * dx + dz * dz < R * R;
    }

    /** True when the position is inside the tower's ground floor. */
    public boolean inTower(Vec3 p) {
        return placed && Math.abs(p.x - center.getX() - 0.5) < TOWER_HALF - 0.5 && Math.abs(p.z - center.getZ() - 0.5) < TOWER_HALF - 0.5
                && p.y > center.getY() - 1 && p.y < center.getY() + TOWER_H;
    }

    /** One of the four gates, a few steps outside the fence. */
    public BlockPos gate(ServerLevel level, int i) {
        Direction d = Direction.from2DDataValue(i & 3);
        int x = center.getX() + d.getStepX() * (R + 4), z = center.getZ() + d.getStepZ() * (R + 4);
        return new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
    }

    // ------------------------------------------------------------- placement

    static BlockPos find(ServerLevel level, BlockPos from) {
        for (int ring = 260; ring <= 1600; ring += 120) {
            for (int k = 0; k < 16; k++) {
                double a = Math.PI * 2 * k / 16 + ring * 0.01;
                int x = from.getX() + (int) (Math.cos(a) * ring), z = from.getZ() + (int) (Math.sin(a) * ring);
                if (flatLand(level, x, z)) return new BlockPos(x, surface(level, x, z), z);
            }
        }
        int x = from.getX() + 300, z = from.getZ();
        return new BlockPos(x, surface(level, x, z), z);
    }

    static boolean flatLand(ServerLevel level, int x, int z) {
        int lo = Integer.MAX_VALUE, hi = Integer.MIN_VALUE;
        for (int dx = -R; dx <= R; dx += R / 2) for (int dz = -R; dz <= R; dz += R / 2) {
            BlockPos p = new BlockPos(x + dx, level.getSeaLevel(), z + dz);
            if (level.getBiome(p).is(BiomeTags.IS_OCEAN) || level.getBiome(p).is(BiomeTags.IS_RIVER)) return false;
            int y = surface(level, x + dx, z + dz);
            if (y <= level.getSeaLevel()) return false;
            lo = Math.min(lo, y); hi = Math.max(hi, y);
        }
        return hi - lo <= 12;
    }

    static int surface(ServerLevel level, int x, int z) {
        level.getChunk(x >> 4, z >> 4);
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
    }

    static void set(ServerLevel l, BlockPos p, BlockState s) { l.setBlock(p, s, 2); }

    static void build(ServerLevel level, BlockPos c) {
        RandomSource r = RandomSource.create(c.asLong());
        BlockState leaves = Blocks.DARK_OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        BlockState log = Blocks.DARK_OAK_LOG.defaultBlockState();
        // ground: darker floor under the canopy, cleared of the old trees
        for (int dx = -R; dx <= R; dx++) for (int dz = -R; dz <= R; dz++) {
            if (dx * dx + dz * dz > R * R) continue;
            int x = c.getX() + dx, z = c.getZ() + dz, y = surface(level, x, z);
            for (int k = 0; k < 24; k++) {
                BlockPos p = new BlockPos(x, y + k, z);
                BlockState s = level.getBlockState(p);
                if (s.is(net.minecraft.tags.BlockTags.LOGS) || s.is(net.minecraft.tags.BlockTags.LEAVES) || s.canBeReplaced()) {
                    if (!s.isAir()) set(level, p, Blocks.AIR.defaultBlockState());
                }
            }
            int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
            BlockPos g = new BlockPos(x, ground, z);
            if (level.getBlockState(g).is(net.minecraft.tags.BlockTags.DIRT)) {
                int n = r.nextInt(10);
                set(level, g, n < 5 ? Blocks.PODZOL.defaultBlockState() : n < 8 ? Blocks.COARSE_DIRT.defaultBlockState() : Blocks.MOSS_BLOCK.defaultBlockState());
                if (r.nextInt(6) == 0) set(level, g.above(), Blocks.FERN.defaultBlockState());
            }
        }
        // the fence: dark iron bars on a mossy stone footing, with an open gate on each side
        int steps = (int) (Math.PI * 2 * R);
        for (int i = 0; i < steps; i++) {
            double a = Math.PI * 2 * i / steps;
            int x = c.getX() + (int) Math.round(Math.cos(a) * R), z = c.getZ() + (int) Math.round(Math.sin(a) * R);
            boolean gap = false;
            for (int g = 0; g < 4; g++) {
                double ga = Math.PI / 2 * g;
                double da = Math.abs(Math.atan2(Math.sin(a - ga), Math.cos(a - ga)));
                if (da * R < 2.5) gap = true;
            }
            int y = surface(level, x, z);
            set(level, new BlockPos(x, y - 1, z), Blocks.MOSSY_STONE_BRICKS.defaultBlockState());
            if (gap) continue;
            for (int k = 0; k < 4; k++) set(level, new BlockPos(x, y + k, z), Blocks.IRON_BARS.defaultBlockState());
        }
        // giant trees on a jittered grid, clear of the tower
        List<BlockPos> trunks = new ArrayList<>();
        for (int gx = -R + 12; gx <= R - 12; gx += 21) for (int gz = -R + 12; gz <= R - 12; gz += 21) {
            int x = c.getX() + gx + r.nextInt(9) - 4, z = c.getZ() + gz + r.nextInt(9) - 4;
            int ddx = x - c.getX(), ddz = z - c.getZ();
            if (ddx * ddx + ddz * ddz > (R - 9) * (R - 9) || ddx * ddx + ddz * ddz < 18 * 18) continue;
            trunks.add(new BlockPos(x, surface(level, x, z), z));
        }
        for (BlockPos t : trunks) tree(level, t, 26 + r.nextInt(14), log, leaves, r);
        tower(level, c);
    }

    static void tree(ServerLevel level, BlockPos base, int h, BlockState log, BlockState leaves, RandomSource r) {
        // trunk: a 5-wide disc that narrows to 3 above the roots
        for (int y = -3; y < h; y++) {
            int rad = y < 4 ? 3 : y < h - 6 ? 2 : 1;
            for (int dx = -rad; dx <= rad; dx++) for (int dz = -rad; dz <= rad; dz++) {
                if (dx * dx + dz * dz > rad * rad + 1) continue;
                set(level, base.offset(dx, y, dz), log);
            }
        }
        // buttress roots in four directions
        for (Direction d : Direction.Plane.HORIZONTAL) {
            for (int k = 3; k < 7; k++) {
                int y = 3 - k;
                BlockPos p = base.offset(d.getStepX() * k, Math.max(-1, y), d.getStepZ() * k);
                set(level, p, Blocks.MANGROVE_ROOTS.defaultBlockState());
                set(level, p.below(), log);
            }
        }
        // branches with leaf crowns, then the top crown
        int branches = 3 + r.nextInt(2);
        for (int b = 0; b < branches; b++) {
            double a = Math.PI * 2 * b / branches + r.nextDouble();
            int y = h - 12 + b * 3, len = 6 + r.nextInt(4);
            BlockPos end = base;
            for (int k = 2; k <= len; k++) {
                end = base.offset((int) Math.round(Math.cos(a) * k), y + k / 3, (int) Math.round(Math.sin(a) * k));
                set(level, end, log.setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS,
                        Math.abs(Math.cos(a)) > Math.abs(Math.sin(a)) ? Direction.Axis.X : Direction.Axis.Z));
            }
            blob(level, end.above(), 4 + r.nextInt(2), 3, leaves, r);
        }
        blob(level, base.above(h), 8 + r.nextInt(2), 4, leaves, r);
    }

    static void blob(ServerLevel level, BlockPos c, int rx, int ry, BlockState leaves, RandomSource r) {
        for (int dx = -rx; dx <= rx; dx++) for (int dy = -ry; dy <= ry; dy++) for (int dz = -rx; dz <= rx; dz++) {
            double e = (dx * dx + dz * dz) / (double) (rx * rx) + dy * dy / (double) (ry * ry);
            if (e > 1.0 || (e > 0.8 && r.nextInt(3) == 0)) continue;
            BlockPos p = c.offset(dx, dy, dz);
            if (level.getBlockState(p).isAir()) set(level, p, leaves);
        }
    }

    static void tower(ServerLevel level, BlockPos c) {
        int h = TOWER_HALF;
        BlockState wall = Blocks.STONE_BRICKS.defaultBlockState(), trim = Blocks.CHISELED_STONE_BRICKS.defaultBlockState();
        for (int dx = -h - 2; dx <= h + 2; dx++) for (int dz = -h - 2; dz <= h + 2; dz++) {
            set(level, c.offset(dx, -1, dz), Blocks.POLISHED_ANDESITE.defaultBlockState());
            for (int y = 0; y < TOWER_H + 6; y++) if (Math.abs(dx) > h || Math.abs(dz) > h) {
                if (y < 4) set(level, c.offset(dx, y, dz), Blocks.AIR.defaultBlockState());
            }
        }
        for (int y = 0; y <= TOWER_H; y++) for (int dx = -h; dx <= h; dx++) for (int dz = -h; dz <= h; dz++) {
            boolean edge = Math.abs(dx) == h || Math.abs(dz) == h;
            BlockPos p = c.offset(dx, y, dz);
            if (y == 0 || y == TOWER_H || (y % 7 == 0 && !edge)) set(level, p, Blocks.POLISHED_ANDESITE.defaultBlockState());
            else if (edge) set(level, p, (y % 7 == 6) ? trim : (Math.abs(dx) == h && Math.abs(dz) == h) ? Blocks.DEEPSLATE_BRICKS.defaultBlockState() : wall);
            else set(level, p, Blocks.AIR.defaultBlockState());
        }
        // windows, the south door, a ladder to every floor and the roof, lanterns
        for (int y = 3; y < TOWER_H; y += 7) for (int k = -1; k <= 1; k += 2) {
            set(level, c.offset(k * 2, y, -h), Blocks.AIR.defaultBlockState());
            set(level, c.offset(k * 2, y, h), Blocks.AIR.defaultBlockState());
            set(level, c.offset(-h, y, k * 2), Blocks.AIR.defaultBlockState());
            set(level, c.offset(h, y, k * 2), Blocks.AIR.defaultBlockState());
        }
        for (int dx = -1; dx <= 1; dx++) for (int y = 1; y <= 3; y++) set(level, c.offset(dx, y, h), Blocks.AIR.defaultBlockState());
        for (int y = 1; y <= TOWER_H; y++) {
            set(level, c.offset(0, y, -h + 1), Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH));
        }
        for (int y = 0; y < TOWER_H; y += 7) {
            set(level, c.offset(-h + 1, y + 1, h - 1), Blocks.LANTERN.defaultBlockState());
            set(level, c.offset(h - 1, y + 1, h - 1), Blocks.LANTERN.defaultBlockState());
        }
        // a big plaque over the door: heaven and earth
        set(level, c.offset(0, 5, h + 1), Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
        set(level, c.offset(-1, 5, h + 1), Blocks.BLUE_TERRACOTTA.defaultBlockState());
        set(level, c.offset(1, 5, h + 1), Blocks.BROWN_TERRACOTTA.defaultBlockState());
        for (int dx = -h; dx <= h; dx += 2 * h) for (int dz = -h; dz <= h; dz += 2 * h)
            set(level, c.offset(dx, TOWER_H + 1, dz), Blocks.LANTERN.defaultBlockState());
    }

    // ------------------------------------------------------------- beasts

    @SubscribeEvent
    static void onTick(ServerTickEvent.Post e) {
        if (e.getServer().getTickCount() % 60 != 7) return;
        ServerLevel level = e.getServer().overworld();
        ForestSite s = get(level);
        if (!s.placed) return;
        for (ServerPlayer p : level.players()) {
            if (!s.inside(p.position()) || p.isSpectator() || s.inTower(p.position())) continue;
            AABB near = p.getBoundingBox().inflate(40, 20, 40);
            if (level.getEntitiesOfClass(ForestBeast.class, near).size() >= 5) continue;
            RandomSource r = level.random;
            for (int tries = 0; tries < 6; tries++) {
                double a = r.nextDouble() * Math.PI * 2, d = 20 + r.nextDouble() * 16;
                int x = (int) (p.getX() + Math.cos(a) * d), z = (int) (p.getZ() + Math.sin(a) * d);
                Vec3 at = new Vec3(x + 0.5, 0, z + 0.5);
                if (!s.inside(at) || s.inTower(at.add(0, center(s).getY(), 0))) continue;
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                // in the open air under the canopy, not on top of a crown
                if (y > s.center.getY() + 8) continue;
                EntityType<ForestBeast> type = switch (r.nextInt(3)) { case 0 -> VillageReg.CENTIPEDE.get(); case 1 -> VillageReg.TIGER.get(); default -> VillageReg.LEECH.get(); };
                ForestBeast b = type.create(level);
                if (b == null) break;
                b.moveTo(x + 0.5, y, z + 0.5, r.nextFloat() * 360, 0);
                if (!level.noCollision(b)) continue;
                b.finalizeSpawn(level, level.getCurrentDifficultyAt(b.blockPosition()), MobSpawnType.EVENT, null);
                level.addFreshEntity(b);
                break;
            }
        }
    }

    private static BlockPos center(ForestSite s) { return s.center; }
}
