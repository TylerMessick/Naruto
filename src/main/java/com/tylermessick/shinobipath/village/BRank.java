package com.tylermessick.shinobipath.village;

import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.Rank;
import com.tylermessick.shinobipath.core.ShinobiData;
import com.tylermessick.shinobipath.data.JutsuDef;
import com.tylermessick.shinobipath.data.SpRegistries;
import com.tylermessick.shinobipath.gear.GearReg;
import com.tylermessick.shinobipath.gear.JutsuScrollItem;
import com.tylermessick.shinobipath.move.Jutsus;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * B-rank missions (GDD: Missions, 0.2), for Chunin and up:
 * - Rogue ninja hideout: a bunker dug into the ground at the marked spot. Its rogue ninja (one a leader) wake when you
 *   come within 64 blocks. Defeat five. The hideout's chest holds a jutsu scroll, and the desk pays another.
 * - Guard a border outpost: reach the palisade at the marked spot and hold it through three waves of rogue ninja.
 */
final class BRank {
    private BRank() {}

    static final String OUTPOST_TAG = "shinobipath_outpost";

    static void set(ServerLevel l, BlockPos p, BlockState s) { l.setBlock(p, s, 2); }

    static int ground(ServerLevel l, int x, int z) {
        l.getChunk(x >> 4, z >> 4);
        return l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
    }

    /** A jutsu scroll the player can use: a Genin or Chunin jutsu they have not learned (any, if none is left). */
    static ItemStack scrollFor(ServerPlayer p) {
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        List<JutsuDef> pool = new ArrayList<>();
        for (JutsuDef j : SpRegistries.jutsu(p.registryAccess())) {
            if (j.isRare() || d.learned.contains(j.id()) || !com.tylermessick.shinobipath.core.Versions.live(j.version())) continue;
            if (j.rankReq().tier() > Rank.CHUNIN.tier() || j.rankReq().tier() < Rank.GENIN.tier()) continue;
            if (Jutsus.learnBlock(p.registryAccess(), d, j) != null && !"element".equals(Jutsus.learnBlock(p.registryAccess(), d, j))) continue;
            pool.add(j);
        }
        if (pool.isEmpty()) return new ItemStack(GearReg.SOLDIER_PILL.get(), 4);
        return JutsuScrollItem.of(pool.get(p.getRandom().nextInt(pool.size())).id());
    }

    // ------------------------------------------------------------- hideout

    static void wakeHideout(ServerPlayer p, CompoundTag t) {
        ServerLevel sl = p.serverLevel();
        BlockPos at = BlockPos.of(t.getLong("at"));
        int y = ground(sl, at.getX(), at.getZ());
        BlockPos room = buildHideout(sl, new BlockPos(at.getX(), y, at.getZ()), p);
        RandomSource r = p.getRandom();
        for (int i = 0; i < 5; i++) {
            NinjaFoe f = VillageReg.ROGUE_NINJA.get().create(sl);
            if (f == null) continue;
            f.setup(Role.ROGUE, r.nextInt(2), i == 0 ? 3 : 2);
            if (i == 0) f.setCustomName(Component.translatable("npc.shinobipath.rogue_leader"));
            f.setPersistenceRequired();
            f.moveTo(room.getX() + 0.5 + (i % 3 - 1) * 2.5, room.getY(), room.getZ() + 0.5 + (i / 3 - 0.5) * 3, r.nextFloat() * 360, 0);
            if (f instanceof NinjaFoe mf) mf.asMissionFoe();
            sl.addFreshEntity(f);
        }
        t.putBoolean("spawned", true);
        t.putLong("at", room.asLong());
        p.displayClientMessage(Component.translatable("mission.shinobipath.hideout.near").withStyle(ChatFormatting.DARK_RED), false);
    }

    /** Digs the bunker below {@code top} (a surface block); returns the room's floor centre. */
    static BlockPos buildHideout(ServerLevel l, BlockPos top, ServerPlayer p) {
        int half = 6, h = 5;
        BlockPos floor = top.below(9);
        BlockState wall = Blocks.DEEPSLATE_BRICKS.defaultBlockState(), cracked = Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState();
        RandomSource r = RandomSource.create(top.asLong());
        for (int dx = -half - 1; dx <= half + 1; dx++) for (int dz = -half - 1; dz <= half + 1; dz++) for (int y = -1; y <= h; y++) {
            boolean shell = Math.abs(dx) > half || Math.abs(dz) > half || y == -1 || y == h;
            BlockPos q = floor.offset(dx, y, dz);
            if (shell) set(l, q, y == -1 ? Blocks.POLISHED_BLACKSTONE.defaultBlockState() : r.nextInt(5) == 0 ? cracked : wall);
            else set(l, q, Blocks.AIR.defaultBlockState());
        }
        // stairwell up the south side to a low stone arch at the surface
        for (int k = 0; k <= 9; k++) {
            int z = half + 1 + k;
            for (int dx = -1; dx <= 1; dx++) {
                BlockPos s = floor.offset(dx, k, z);
                set(l, s.below(), wall);
                set(l, s, Blocks.DEEPSLATE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH));
                for (int y = 1; y <= 3; y++) set(l, s.above(y), Blocks.AIR.defaultBlockState());
                set(l, floor.offset(-2, k + 1, z), wall);
                set(l, floor.offset(2, k + 1, z), wall);
            }
            set(l, floor.offset(0, k, z).below(), wall);
        }
        for (int dx = -1; dx <= 1; dx++) set(l, floor.offset(dx, 0, half + 1), Blocks.AIR.defaultBlockState());
        for (int dx = -1; dx <= 1; dx++) for (int y = 1; y <= 3; y++) set(l, floor.offset(dx, y, half + 1), Blocks.AIR.defaultBlockState());
        BlockPos arch = floor.offset(0, 10, half + 10);
        for (int dx = -2; dx <= 2; dx++) set(l, arch.offset(dx, 3, 0), Blocks.MOSSY_STONE_BRICKS.defaultBlockState());
        for (int y = 0; y <= 2; y++) { set(l, arch.offset(-2, y, 0), Blocks.MOSSY_STONE_BRICKS.defaultBlockState()); set(l, arch.offset(2, y, 0), Blocks.MOSSY_STONE_BRICKS.defaultBlockState()); }
        // furnishings: lanterns, scroll shelves, bedrolls, barrels and the loot chest
        for (int dx = -half + 1; dx <= half - 1; dx += half - 1) for (int dz = -half + 1; dz <= half - 1; dz += half - 1)
            set(l, floor.offset(dx, h - 1, dz), Blocks.SOUL_LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true));
        for (int dx = -half; dx <= half; dx++) if (dx % 2 == 0) { set(l, floor.offset(dx, 1, -half), Blocks.BOOKSHELF.defaultBlockState()); set(l, floor.offset(dx, 0, -half), Blocks.BOOKSHELF.defaultBlockState()); }
        for (int i = 0; i < 4; i++) {
            set(l, floor.offset(-half + 1, 0, -2 + i * 2), Blocks.RED_CARPET.defaultBlockState());
            set(l, floor.offset(half - 1, 0, -2 + i * 2), Blocks.BROWN_CARPET.defaultBlockState());
        }
        set(l, floor.offset(-half + 1, 0, half - 1), Blocks.BARREL.defaultBlockState());
        set(l, floor.offset(half - 1, 0, half - 1), Blocks.BARREL.defaultBlockState());
        BlockPos chest = floor.offset(0, 0, -half + 1);
        set(l, chest, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.SOUTH));
        if (l.getBlockEntity(chest) instanceof ChestBlockEntity cb) {
            Container c = cb;
            c.setItem(13, scrollFor(p));
            c.setItem(4, new ItemStack(GearReg.KUNAI.get(), 8));
            c.setItem(22, new ItemStack(GearReg.SOLDIER_PILL.get(), 3));
            c.setItem(11, new ItemStack(GearReg.SENBON.get(), 16));
            c.setItem(15, new ItemStack(GearReg.CHAKRA_METAL_INGOT.get(), 3));
        }
        return floor;
    }

    // ------------------------------------------------------------- border outpost

    static void buildOutpost(ServerLevel l, BlockPos c) {
        BlockState post = Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState(), plank = Blocks.SPRUCE_PLANKS.defaultBlockState();
        int r = 6;
        for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
            int y = ground(l, c.getX() + dx, c.getZ() + dz);
            BlockPos g = new BlockPos(c.getX() + dx, y, c.getZ() + dz);
            boolean edge = Math.abs(dx) == r || Math.abs(dz) == r;
            for (int k = 0; k < 6; k++) if (!l.getBlockState(g.above(k)).isAir() && !edge) set(l, g.above(k), Blocks.AIR.defaultBlockState());
            set(l, g.below(), Blocks.COARSE_DIRT.defaultBlockState());
            if (edge && !(dz == r && Math.abs(dx) <= 1)) for (int k = 0; k < 3; k++) set(l, g.above(k), post);
        }
        // a watchtower in the north-east corner, ladder up to a railed platform
        int y0 = c.getY();
        BlockPos t = new BlockPos(c.getX() + r - 2, y0, c.getZ() - r + 2);
        for (int dx = -1; dx <= 1; dx += 2) for (int dz = -1; dz <= 1; dz += 2) for (int k = 0; k < 6; k++) set(l, t.offset(dx, k, dz), post);
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) set(l, t.offset(dx, 6, dz), plank);
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) if (dx != 0 || dz != 0) set(l, t.offset(dx, 7, dz), Blocks.SPRUCE_FENCE.defaultBlockState());
        for (int k = 0; k <= 6; k++) set(l, t.offset(0, k, 2), Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH));
        set(l, t.offset(0, 6, 1), Blocks.AIR.defaultBlockState());
        set(l, new BlockPos(c.getX(), y0, c.getZ()), Blocks.CAMPFIRE.defaultBlockState());
        set(l, new BlockPos(c.getX() - 3, y0, c.getZ() - 3), Blocks.BARREL.defaultBlockState());
    }

    static void outpostTick(ServerPlayer p, CompoundTag t) {
        ServerLevel sl = p.serverLevel();
        BlockPos at = BlockPos.of(t.getLong("at"));
        int wave = t.getInt("wave");
        if (wave == 0) {
            double dx = p.getX() - at.getX(), dz = p.getZ() - at.getZ();
            if (dx * dx + dz * dz > 14 * 14) return;
            BlockPos c = new BlockPos(at.getX(), ground(sl, at.getX(), at.getZ()), at.getZ());
            buildOutpost(sl, c);
            t.putLong("at", c.asLong());
            p.displayClientMessage(Component.translatable("mission.shinobipath.outpost.arrived").withStyle(ChatFormatting.GOLD), false);
            spawnWave(p, t, 1);
            return;
        }
        AABB box = new AABB(at).inflate(80, 40, 80);
        String me = p.getUUID().toString();
        int alive = sl.getEntitiesOfClass(NinjaFoe.class, box, f -> me.equals(f.getPersistentData().getString(OUTPOST_TAG))).size();
        if (alive > 0) return;
        if (t.getInt("have") < wave) {
            t.putInt("have", wave);
            p.displayClientMessage(Component.translatable("mission.shinobipath.outpost.wave_done", wave, t.getInt("need")).withStyle(ChatFormatting.YELLOW), false);
            t.putLong("next", sl.getGameTime() + 100);
            if (wave >= t.getInt("need")) {
                p.displayClientMessage(Component.translatable("mission.shinobipath.return").withStyle(ChatFormatting.GOLD), false);
                return;
            }
        }
        if (wave < t.getInt("need") && sl.getGameTime() >= t.getLong("next")) spawnWave(p, t, wave + 1);
    }

    static void spawnWave(ServerPlayer p, CompoundTag t, int wave) {
        ServerLevel sl = p.serverLevel();
        BlockPos at = BlockPos.of(t.getLong("at"));
        RandomSource r = p.getRandom();
        double a0 = r.nextDouble() * Math.PI * 2;
        for (int i = 0; i < 2 + wave; i++) {
            double a = a0 + (i - wave / 2.0) * 0.35;
            int x = at.getX() + (int) (Math.cos(a) * 26), z = at.getZ() + (int) (Math.sin(a) * 26);
            NinjaFoe f = VillageReg.ROGUE_NINJA.get().create(sl);
            if (f == null) continue;
            f.setup(Role.ROGUE, r.nextInt(2), wave >= 3 && i == 0 ? 3 : 1 + wave / 2);
            f.setPersistenceRequired();
            f.getPersistentData().putString(OUTPOST_TAG, p.getUUID().toString());
            f.moveTo(x + 0.5, ground(sl, x, z), z + 0.5, 0, 0);
            f.setTarget(p);
            if (f instanceof NinjaFoe mf) mf.asMissionFoe();
            sl.addFreshEntity(f);
        }
        t.putInt("wave", wave);
        p.displayClientMessage(Component.translatable("mission.shinobipath.outpost.wave", wave, t.getInt("need")).withStyle(ChatFormatting.RED), false);
        sl.playSound(null, at, SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 0.6f, 0.8f);
    }
}
