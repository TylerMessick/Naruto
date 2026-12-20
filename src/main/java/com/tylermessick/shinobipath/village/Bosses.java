package com.tylermessick.shinobipath.village;

import com.tylermessick.shinobipath.entity.SpellFx;
import com.tylermessick.shinobipath.move.Scheduler;
import com.tylermessick.shinobipath.move.TerrainChange;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/**
 * The Land of Waves pair (original characters): Raizen, a mist swordsman with a giant cleaver, and Yukine, who fights
 * from mirrors of ice. Also Substitution for any foe.
 */
public final class Bosses {
    private Bosses() {}

    public static void fx(ServerLevel sl, String kind, Vec3 at, float size, int life, Vec3 dir) {
        SpellFx f = SpellFx.create(sl, kind, "boss", at);
        f.setSize(size).setLife(life);
        if (dir != null) f.setDir(dir);
        sl.addFreshEntity(f);
    }

    public static void fxAt(ServerLevel sl, String kind, Vec3 at, float size, int life) { fx(sl, kind, at, size, life, null); }

    /** An effect that follows {@code e} (life 0 = until the entity is gone). */
    public static void fxPublic(ServerLevel sl, String kind, Entity e, int life) {
        SpellFx f = SpellFx.create(sl, kind, "boss", e.position());
        f.setFollow(e);
        f.setSize(1f).setLife(life);
        sl.addFreshEntity(f);
    }

    /** Swaps with a log: puff of smoke where it stood, reappears behind the attacker. */
    public static void substitute(NinjaFoe foe, Entity attacker) {
        ServerLevel sl = (ServerLevel) foe.level();
        Vec3 was = foe.position();
        fx(sl, "smoke_puff", was.add(0, 0.9, 0), 1.4f, 16, null);
        fx(sl, "sub_log", was, 1f, 60, attacker.position().subtract(was).normalize());
        Vec3 back = attacker.position().subtract(attacker.getLookAngle().multiply(1, 0, 1).normalize().scale(2.5));
        BlockPos bp = BlockPos.containing(back);
        if (!sl.getBlockState(bp).isAir() || !sl.getBlockState(bp.above()).isAir()) back = was.add(foe.getRandom().nextGaussian() * 4, 0, foe.getRandom().nextGaussian() * 4);
        foe.teleportTo(back.x, back.y, back.z);
        foe.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, attacker.getEyePosition());
        fx(sl, "smoke_puff", foe.position().add(0, 0.9, 0), 1.1f, 14, null);
        sl.playSound(null, was.x, was.y, was.z, SoundEvents.FIRE_EXTINGUISH, SoundSource.HOSTILE, 0.7f, 1.6f);
    }

    static void special(NinjaFoe foe, LivingEntity t) {
        if (foe.role() == Role.SWORDSMAN) {
            switch (foe.getRandom().nextInt(3)) {
                case 0 -> hiddenMist(foe);
                case 1 -> waterClones(foe, t);
                default -> silentStrike(foe, t);
            }
        } else if (foe.role() == Role.MIRROR) {
            iceMirrors(foe, t);
        } else {
            com.tylermessick.shinobipath.invasion.ArcFoes.special(foe, t);
        }
    }

    /** Hidden Mist: a thick mist rolls out; everyone near loses sight for a few seconds while Raizen moves. */
    static void hiddenMist(NinjaFoe foe) {
        ServerLevel sl = (ServerLevel) foe.level();
        fx(sl, "smoke_cloud", foe.position(), 11f, 160, null);
        sl.playSound(null, foe.getX(), foe.getY(), foe.getZ(), SoundEvents.WEATHER_RAIN_ABOVE, SoundSource.HOSTILE, 1.2f, 0.6f);
        for (Player p : sl.getEntitiesOfClass(Player.class, foe.getBoundingBox().inflate(14))) {
            p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 70, 0, false, false));
        }
        foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 100, 1, false, false));
    }

    /** Two water clones that copy his strikes and burst into water when hit once. */
    static void waterClones(NinjaFoe foe, LivingEntity t) {
        ServerLevel sl = (ServerLevel) foe.level();
        for (int i = 0; i < 2; i++) {
            NinjaFoe c = VillageReg.SHINOBI.get().create(sl);
            if (c == null) return;
            c.setup(Role.SWORDSMAN, 0, 2);
            c.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1);
            c.setHealth(1);
            c.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE).setBaseValue(5);
            c.setCustomNameVisible(false);
            c.waterClone = true;
            Vec3 side = t.position().subtract(foe.position()).normalize().cross(new Vec3(0, 1, 0)).scale(i == 0 ? 2.5 : -2.5);
            Vec3 at = foe.position().add(side);
            c.moveTo(at.x, at.y, at.z, foe.getYRot(), 0);
            c.setTarget(t);
            sl.addFreshEntity(c);
            fx(sl, "water_burst", at.add(0, 0.8, 0), 1.2f, 14, null);
            Scheduler.schedule(c.getUUID(), 400, () -> { if (c.isAlive()) c.discard(); });
        }
        sl.playSound(null, foe.getX(), foe.getY(), foe.getZ(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.HOSTILE, 1f, 1f);
    }

    /** Silent Killing: vanishes and reappears behind the target mid-swing. */
    static void silentStrike(NinjaFoe foe, LivingEntity t) {
        ServerLevel sl = (ServerLevel) foe.level();
        fx(sl, "smoke_puff", foe.position().add(0, 0.9, 0), 1.2f, 14, null);
        Vec3 back = t.position().subtract(t.getLookAngle().multiply(1, 0, 1).normalize().scale(1.8));
        foe.teleportTo(back.x, t.getY(), back.z);
        foe.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, t.getEyePosition());
        Scheduler.schedule(foe.getUUID(), 6, () -> {
            if (foe.isAlive() && t.isAlive() && foe.distanceTo(t) < 3.5) foe.doHurtTarget(t);
        });
        sl.playSound(null, back.x, back.y, back.z, SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.HOSTILE, 1f, 0.6f);
    }

    /**
     * Demonic Ice Mirrors: tall panels of ice rise around the target. Yukine slips from mirror to mirror and throws
     * needles from each until the mirrors melt or are broken.
     */
    static void iceMirrors(NinjaFoe foe, LivingEntity t) {
        ServerLevel sl = (ServerLevel) foe.level();
        Vec3 c = t.position();
        int n = 6;
        Map<BlockPos, BlockState> ice = new HashMap<>();
        Vec3[] spots = new Vec3[n];
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n + foe.getRandom().nextDouble() * 0.3;
            Vec3 d = new Vec3(Math.cos(a), 0, Math.sin(a));
            Vec3 at = c.add(d.scale(4.5));
            spots[i] = c.add(d.scale(3.6));
            Vec3 side = d.cross(new Vec3(0, 1, 0));
            for (int w = -1; w <= 1; w++) {
                for (int h = 0; h < 4; h++) {
                    BlockPos bp = BlockPos.containing(at.add(side.scale(w * 0.7)).add(0, h, 0));
                    if (sl.getBlockState(bp).isAir() || sl.getBlockState(bp).canBeReplaced()) ice.put(bp, Blocks.PACKED_ICE.defaultBlockState());
                }
            }
        }
        TerrainChange.set(sl, ice, TerrainChange.Mode.TEMPORARY, foe, 0, 200);
        sl.playSound(null, c.x, c.y, c.z, SoundEvents.GLASS_PLACE, SoundSource.HOSTILE, 1.4f, 0.6f);
        sl.playSound(null, c.x, c.y, c.z, SoundEvents.POWDER_SNOW_STEP, SoundSource.HOSTILE, 1.4f, 0.5f);
        Scheduler.repeat(foe.getUUID(), 16, 10, i -> {
            if (!foe.isAlive() || !t.isAlive()) return;
            Vec3 s = spots[(i * 4) % n];
            foe.teleportTo(s.x, s.y, s.z);
            foe.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, t.getEyePosition());
            fx(sl, "water_burst", s.add(0, 1, 0), 0.6f, 8, null);
            foe.throwAt(t, 3);
        });
    }
}
