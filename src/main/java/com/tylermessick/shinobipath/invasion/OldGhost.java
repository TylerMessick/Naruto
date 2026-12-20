package com.tylermessick.shinobipath.invasion;

import com.tylermessick.shinobipath.move.Fx;
import com.tylermessick.shinobipath.move.Scheduler;
import com.tylermessick.shinobipath.move.TerrainChange;
import com.tylermessick.shinobipath.village.Bosses;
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
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The Old Ghost (0.8 boss, an original stand-in for the war's legendary founder; GDD: Bosses). He fights on the war
 * battlefield in four acts, each with a telegraphed signature attack:
 * <ol>
 *   <li>Wood Golem: a giant of logs rises behind him; every few seconds its fist comes down where a shadow marks the ground.</li>
 *   <li>(below 70%) Meteor: a shadow spreads over a shinobi for three seconds, then a burning stone crashes there.</li>
 *   <li>(below 45%) Perfect Susanoo: armored in blue, he cuts wide arcs in front of him.</li>
 *   <li>(below 20%) Six Paths: once, he rises again with black orbs at his back. Only Sage Mode, sealing or jutsu hurt him
 *   fully now; plain blows do a quarter.</li>
 * </ol>
 * Drops the Ancient War Fan and a Rinnegan boost.
 */
public final class OldGhost {
    private OldGhost() {}

    static CompoundTag tag(NinjaFoe f) {
        if (!f.getPersistentData().contains("shinobipath_ghost")) f.getPersistentData().put("shinobipath_ghost", new CompoundTag());
        return f.getPersistentData().getCompound("shinobipath_ghost");
    }

    public static int act(NinjaFoe f) { return Math.max(1, tag(f).getInt("act")); }

    public static List<String> jutsu(NinjaFoe f) {
        return switch (act(f)) {
            case 1 -> List.of("great_fire_annihilation", "wood_dragon", "deep_forest");
            case 2 -> List.of("great_fire_annihilation", "wood_dragon", "great_fireball");
            case 3 -> List.of("great_fire_annihilation", "amaterasu", "wood_dragon");
            default -> List.of("tailed_beast_bomb", "great_fire_annihilation", "wood_dragon");
        };
    }

    static void say(ServerLevel sl, NinjaFoe f, String key, ChatFormatting c) {
        for (ServerPlayer p : sl.getEntitiesOfClass(ServerPlayer.class, f.getBoundingBox().inflate(64)))
            p.displayClientMessage(Component.translatable("war.shinobipath.ghost." + key).withStyle(c), false);
    }

    public static void tick(NinjaFoe f) {
        if (f.allyOf != null) return;
        ServerLevel sl = (ServerLevel) f.level();
        CompoundTag t = tag(f);
        long now = sl.getGameTime();
        float hp = f.getHealth() / f.getMaxHealth();
        int act = t.getInt("act");
        if (act == 0) {
            t.putInt("act", 1);
            Bosses.fxPublic(sl, "wood_golem_boss", f, 0);
            say(sl, f, "golem", ChatFormatting.DARK_GREEN);
        } else if (act == 1 && hp < 0.7f) {
            t.putInt("act", 2);
            say(sl, f, "meteor", ChatFormatting.GOLD);
        } else if (act == 2 && hp < 0.45f) {
            t.putInt("act", 3);
            f.getAttribute(Attributes.ARMOR).setBaseValue(18);
            Bosses.fxPublic(sl, "perfect_susanoo", f, 0);
            say(sl, f, "susanoo", ChatFormatting.BLUE);
            sl.playSound(null, f.blockPosition(), SoundEvents.WARDEN_EMERGE, SoundSource.HOSTILE, 1.5f, 0.6f);
        } else if (act == 3 && hp < 0.2f) {
            t.putInt("act", 4);
            f.setHealth(f.getMaxHealth() * 0.4f);
            f.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.48);
            Bosses.fxPublic(sl, "six_paths_orbs", f, 0);
            f.setCustomName(Component.translatable("npc.shinobipath.old_ghost.six"));
            say(sl, f, "six", ChatFormatting.DARK_PURPLE);
            sl.playSound(null, f.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 1.5f, 0.4f);
        }
        LivingEntity tg = f.getTarget();
        if (tg == null || !tg.isAlive()) return;
        act = act(f);
        // the golem's fist
        if (act <= 2 && now % 90 == 0) fist(sl, f, tg.position());
        // meteor, every 20 seconds from act 2
        if (act >= 2 && now % 400 == 100) meteor(sl, f, tg.position());
        // Susanoo arcs
        if (act == 3 && now % 70 == 0 && f.distanceTo(tg) < 9) {
            Vec3 dir = Fx.flat(tg.position().subtract(f.position()));
            Bosses.fx(sl, "susanoo_cut", f.position().add(0, 1.5, 0), 8f, 14, dir);
            for (LivingEntity e : Fx.cone(sl, f.position().add(0, 1, 0), dir, 70, 9, f)) {
                if (e instanceof NinjaFoe nf && nf.role() == com.tylermessick.shinobipath.village.Role.REANIMATED) continue;
                e.hurt(f.damageSources().mobAttack(f), 18f);
                Fx.knock(e, dir.add(0, 0.3, 0), 1.3);
            }
            sl.playSound(null, f.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.5f, 0.5f);
        }
        // Six Paths: seeking black orbs, and the meteor comes twice as often
        if (act == 4 && now % 50 == 0) {
            Bosses.fx(sl, "seeker_orb", f.position().add(0, 2, 0), tg.distanceTo(f), 12, tg.position().add(0, 1, 0).subtract(f.position().add(0, 2, 0)).normalize());
            tg.hurt(f.damageSources().mobAttack(f), 12f);
            com.tylermessick.shinobipath.move.Fx.effect(tg, "minecraft:slowness", 40, 1);
        }
        if (act == 4 && now % 400 == 300) meteor(sl, f, tg.position());
    }

    /** A shadow on the ground, then the golem's fist slams down there. */
    static void fist(ServerLevel sl, NinjaFoe f, Vec3 at) {
        Vec3 g = Fx.surface(sl, at);
        Bosses.fxAt(sl, "golem_fist_mark", g, 3.5f, 24);
        Scheduler.schedule(24, () -> {
            if (!f.isAlive()) return;
            Bosses.fxAt(sl, "golem_fist", g, 3.5f, 20);
            for (LivingEntity e : Fx.around(sl, g, 3.5, f)) {
                e.hurt(f.damageSources().mobAttack(f), 16f);
                Fx.knock(e, e.position().subtract(g).normalize().add(0, 0.6, 0), 1.2);
            }
            sl.playSound(null, BlockPos.containing(g), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.4f, 0.6f);
        });
    }

    /** A spreading shadow for three seconds, then a burning stone: a big blast and a crater that heals later. */
    static void meteor(ServerLevel sl, NinjaFoe f, Vec3 at) {
        Vec3 g = Fx.surface(sl, at);
        Bosses.fxAt(sl, "meteor_fall", g, 7f, 60);
        say(sl, f, "meteor_warn", ChatFormatting.RED);
        Scheduler.schedule(60, () -> {
            if (!f.isAlive()) return;
            Bosses.fxAt(sl, "meteor_impact", g, 7f, 40);
            for (LivingEntity e : Fx.around(sl, g, 7, f)) {
                if (e instanceof NinjaFoe nf && nf.role() == com.tylermessick.shinobipath.village.Role.REANIMATED) continue;
                e.hurt(f.damageSources().explosion(f, f), 28f);
                e.igniteForSeconds(4);
                Fx.knock(e, e.position().subtract(g).normalize().add(0, 0.8, 0), 1.8);
            }
            Map<BlockPos, BlockState> crater = new HashMap<>();
            BlockPos c = BlockPos.containing(g);
            for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) {
                int d = x * x + z * z;
                if (d > 16) continue;
                int depth = d < 4 ? 2 : 1;
                for (int y = 0; y > -depth; y--) crater.put(c.offset(x, y - 1, z), Blocks.AIR.defaultBlockState());
                crater.put(c.offset(x, -depth - 1, z), (x + z) % 3 == 0 ? Blocks.MAGMA_BLOCK.defaultBlockState() : Blocks.BLACKSTONE.defaultBlockState());
            }
            TerrainChange.set(sl, crater, TerrainChange.Mode.config(), f, 3f, 1200);
            sl.playSound(null, c, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 3f, 0.4f);
        });
    }

    /** In Six Paths, plain blows from shinobi outside Sage Mode only land for a quarter. */
    public static float onHurt(NinjaFoe f, DamageSource src, float amount) {
        if (f.allyOf != null || act(f) < 4 || !(src.getEntity() instanceof ServerPlayer p)) return amount;
        boolean jutsu = src.is(com.tylermessick.shinobipath.move.Hit.JUTSU) || src.is(com.tylermessick.shinobipath.move.Hit.JUTSU_PIERCE);
        if (com.tylermessick.shinobipath.move.akatsuki.SageExecs.active(p) || jutsu) return amount;
        if (f.level().getGameTime() % 40 == 0)
            p.displayClientMessage(Component.translatable("war.shinobipath.ghost.sage").withStyle(ChatFormatting.GRAY), true);
        return amount * 0.25f;
    }
}
