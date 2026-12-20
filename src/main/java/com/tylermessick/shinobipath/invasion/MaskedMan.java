package com.tylermessick.shinobipath.invasion;

import com.tylermessick.shinobipath.move.Fx;
import com.tylermessick.shinobipath.village.NinjaFoe;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * The Spiral Mask (0.7 boss, an original stand-in for the Masked Man; GDD: Bosses). He fights on the war battlefield.
 * Kamui: he is intangible most of the time and only solid in short windows (his mask glows when he's solid), so you
 * time your blows. He slips behind his target while phased. Below 30% he takes the Ten-Tails into himself: no more
 * phasing, but black rods, a beast-bomb and fast healing.
 */
public final class MaskedMan {
    private MaskedMan() {}

    static final int CYCLE = 100, SOLID = 40;

    static CompoundTag tag(NinjaFoe f) {
        if (!f.getPersistentData().contains("shinobipath_mask")) f.getPersistentData().put("shinobipath_mask", new CompoundTag());
        return f.getPersistentData().getCompound("shinobipath_mask");
    }

    public static boolean tenTails(NinjaFoe f) { return tag(f).getBoolean("ten"); }

    public static boolean solid(NinjaFoe f) {
        if (tenTails(f)) return true;
        return (f.level().getGameTime() % CYCLE) >= CYCLE - SOLID;
    }

    public static List<String> jutsu(NinjaFoe f) {
        return tenTails(f) ? List.of("tailed_beast_bomb", "great_fire_annihilation", "wood_dragon")
                : List.of("great_fireball", "great_fire_annihilation", "deep_forest");
    }

    static void say(ServerLevel sl, NinjaFoe f, String key, ChatFormatting c) {
        for (ServerPlayer p : sl.getEntitiesOfClass(ServerPlayer.class, f.getBoundingBox().inflate(64)))
            p.displayClientMessage(Component.translatable("war.shinobipath." + key).withStyle(c), false);
    }

    public static void tick(NinjaFoe f) {
        ServerLevel sl = (ServerLevel) f.level();
        long now = sl.getGameTime();
        LivingEntity t = f.getTarget();
        CompoundTag tg = tag(f);
        if (!tenTails(f)) {
            long phase = now % CYCLE;
            if (phase == 0) com.tylermessick.shinobipath.village.Bosses.fxPublic(sl, "kamui_phase_boss", f, 60);
            if (phase == CYCLE - SOLID) say(sl, f, "mask.solid", ChatFormatting.GOLD);
            // while phased, he swirls away and reappears behind his target
            if (phase == 30 && t != null && f.distanceTo(t) < 24) {
                Vec3 behind = t.position().subtract(Fx.flat(t.getLookAngle()).scale(2));
                com.tylermessick.shinobipath.village.Bosses.fxAt(sl, "kamui_swirl", f.position().add(0, 1, 0), 2f, 16);
                f.teleportTo(behind.x, behind.y, behind.z);
                com.tylermessick.shinobipath.village.Bosses.fxAt(sl, "kamui_swirl", behind.add(0, 1, 0), 2f, 16);
            }
            if (f.getHealth() < f.getMaxHealth() * 0.3f) {
                tg.putBoolean("ten", true);
                f.getAttribute(Attributes.ARMOR).setBaseValue(10);
                f.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.46);
                f.setCustomName(Component.translatable("npc.shinobipath.masked_man.ten"));
                say(sl, f, "mask.ten", ChatFormatting.DARK_RED);
                com.tylermessick.shinobipath.village.Bosses.fxPublic(sl, "ten_tails_orbs", f, 0);
                sl.playSound(null, f.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 1.5f, 0.5f);
            }
        } else {
            if (now % 20 == 0) f.heal(4f);
            // black rods out of the ground under his target
            if (now % 70 == 0 && t != null && f.distanceTo(t) < 30) {
                for (int i = 0; i < 3; i++) {
                    Vec3 at = t.position().add((sl.random.nextDouble() - 0.5) * 3, 0, (sl.random.nextDouble() - 0.5) * 3);
                    com.tylermessick.shinobipath.village.Bosses.fxAt(sl, "black_rod", at, 1f, 30);
                    for (LivingEntity e : Fx.around(sl, at, 1.6, f)) { e.hurt(f.damageSources().mobAttack(f), 9f); Fx.root(e, 30); }
                }
            }
        }
    }

    /** Phased: blows pass through him. Solid or Ten-Tails: he takes them. */
    public static float onHurt(NinjaFoe f, DamageSource src, float amount) {
        if (src.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return amount;
        if (!solid(f)) return 0;
        return amount;
    }

    // ------------------------------------------------------------- the war battlefield

    static void set(ServerLevel l, BlockPos p, BlockState s) { l.setBlock(p, s, 2); }

    /** A torn plain: craters, broken earth walls, a dead forest of stone pillars and an allied camp at the edge. */
    public static BlockPos battlefield(ServerLevel l, BlockPos at) {
        int R = 46;
        BlockPos c = new BlockPos(at.getX(), l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ()), at.getZ());
        java.util.Random r = new java.util.Random(c.asLong());
        for (int x = -R; x <= R; x++) for (int z = -R; z <= R; z++) {
            if (x * x + z * z > R * R) continue;
            int gy = c.getY();
            for (int y = 0; y < 18; y++) set(l, new BlockPos(c.getX() + x, gy + y, c.getZ() + z), Blocks.AIR.defaultBlockState());
            for (int y = -3; y < 0; y++) set(l, new BlockPos(c.getX() + x, gy + y, c.getZ() + z), Blocks.DIRT.defaultBlockState());
            BlockState top = (x * 7 + z * 13) % 11 == 0 ? Blocks.GRAVEL.defaultBlockState() : (x + z) % 5 == 0 ? Blocks.COARSE_DIRT.defaultBlockState() : Blocks.PACKED_MUD.defaultBlockState();
            set(l, new BlockPos(c.getX() + x, gy - 1, c.getZ() + z), top);
        }
        for (int i = 0; i < 9; i++) {
            int cx = r.nextInt(R * 2) - R, cz = r.nextInt(R * 2) - R, cr = 3 + r.nextInt(5);
            if (cx * cx + cz * cz > (R - 8) * (R - 8)) continue;
            for (int x = -cr; x <= cr; x++) for (int z = -cr; z <= cr; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > cr) continue;
                int depth = (int) ((cr - d) * 0.6) + 1;
                for (int y = 1; y <= depth; y++) set(l, c.offset(cx + x, -y, cz + z), Blocks.AIR.defaultBlockState());
                set(l, c.offset(cx + x, -depth - 1, cz + z), Blocks.COARSE_DIRT.defaultBlockState());
            }
        }
        for (int i = 0; i < 14; i++) {
            int px = r.nextInt(R * 2) - R, pz = r.nextInt(R * 2) - R, h = 3 + r.nextInt(8);
            if (px * px + pz * pz > (R - 4) * (R - 4) || px * px + pz * pz < 100) continue;
            for (int y = 0; y < h; y++) set(l, c.offset(px, y, pz), y % 3 == 2 ? Blocks.COBBLESTONE.defaultBlockState() : Blocks.STONE.defaultBlockState());
        }
        for (int k = 0; k < 4; k++) {
            int wx = r.nextInt(50) - 25, wz = r.nextInt(50) - 25, len = 6 + r.nextInt(6);
            boolean along = r.nextBoolean();
            for (int s = 0; s < len; s++) for (int y = 0; y < 2 + (s % 3 == 0 ? 0 : 1); y++)
                set(l, c.offset(wx + (along ? s : 0), y, wz + (along ? 0 : s)), Blocks.MUD_BRICKS.defaultBlockState());
        }
        // the allied camp: tents of white wool and banners
        BlockPos camp = c.offset(-R + 8, 0, 0);
        for (int t = 0; t < 3; t++) {
            BlockPos b = camp.offset(0, 0, -8 + t * 8);
            for (int y = 0; y < 4; y++) for (int x = -2 + y / 2; x <= 2 - y / 2; x++) for (int z = -2; z <= 2; z++)
                set(l, b.offset(x, y, z), (Math.abs(x) == 2 - y / 2 || z == -2) ? Blocks.WHITE_WOOL.defaultBlockState() : Blocks.AIR.defaultBlockState());
            set(l, b.offset(3, 0, 0), Blocks.CAMPFIRE.defaultBlockState());
        }
        return c;
    }
}
