package com.tylermessick.shinobipath.invasion;

import com.tylermessick.shinobipath.core.Chakra;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.ShinobiData;
import com.tylermessick.shinobipath.entity.SpellFx;
import com.tylermessick.shinobipath.move.Fx;
import com.tylermessick.shinobipath.move.NpcCast;
import com.tylermessick.shinobipath.village.NinjaFoe;
import com.tylermessick.shinobipath.village.Role;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * What the 0.3 foes and bosses do beyond their jutsu (all original characters):
 * Sound ninja and elites send a blocky shock of sound down a cone (dizzy, thrown back). Puppeteers raise two battle
 * puppets. The Serpent Sage calls snakes, lashes out with snake hands, and his bite can leave the Curse Mark. The Sand
 * Warden hides behind his sand; beaten down, he lets Shukaku loose if it is free. The Bone Wraith raises a bone forest.
 * Kuro, the defector, burns with a curse of his own at half health.
 */
public final class ArcFoes {
    private ArcFoes() {}

    public static boolean hasSpecial(Role r) {
        return r == Role.SOUND || r == Role.SOUND_ELITE || r == Role.PUPPETEER;
    }

    /** Health fraction where this foe stops fighting, or 0 if it fights to the end. */
    public static float yieldAt(NinjaFoe f) {
        return switch (f.role()) {
            case SAND_WARDEN -> 0.3f;
            case DEFECTOR, AWAKENED -> 0.12f;
            default -> 0f;
        };
    }

    static void fx(ServerLevel sl, String kind, Vec3 at, float size, int life, Vec3 dir) {
        SpellFx f = SpellFx.create(sl, kind, "arc", at);
        f.setSize(size).setLife(life);
        if (dir != null) f.setDir(dir);
        sl.addFreshEntity(f);
    }

    public static void special(NinjaFoe f, LivingEntity t) {
        ServerLevel sl = (ServerLevel) f.level();
        switch (f.role()) {
            case SOUND, SOUND_ELITE -> soundWave(f, t, f.role() == Role.SOUND_ELITE ? 8 : 6);
            case PUPPETEER -> puppets(f, t);
            case SERPENT -> {
                if (serpentPhase(f, t)) break;
                switch (f.getRandom().nextInt(4)) {
                    case 0 -> snakes(f, t);
                    case 1 -> snakeHands(f, t);
                    case 2 -> kusanagi(f, t);
                    default -> curseBite(f, t);
                }
            }
            case SAND_WARDEN -> NpcCast.cast(f, f.getRandom().nextBoolean() ? "sand_coffin" : "sand_burial", t);
            case BONE_WRAITH -> {
                var tag = f.getPersistentData();
                if (f.getHealth() < f.getMaxHealth() * 0.5f && !tag.getBoolean("mark2")) {
                    tag.putBoolean("mark2", true);
                    f.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20 * 120, 1));
                    f.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 120, 1));
                    f.heal(f.getMaxHealth() * 0.15f);
                    fx(sl, "curse_marks", f.position(), 1.3f, 20 * 120, null);
                    say(sl, f, "arc.shinobipath.wraith.mark2", ChatFormatting.DARK_PURPLE);
                } else {
                    String[] kit = tag.getBoolean("mark2") ? new String[]{"bracken_dance", "clematis_dance", "larch_dance"} : new String[]{"bracken_dance", "finger_bullets", "larch_dance"};
                    NpcCast.cast(f, kit[f.getRandom().nextInt(kit.length)], t);
                }
            }
            case DEFECTOR -> {
                if (f.getHealth() < f.getMaxHealth() * 0.5f && !f.getPersistentData().getBoolean("cursed")) {
                    f.getPersistentData().putBoolean("cursed", true);
                    f.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20 * 60, 1));
                    f.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 60, 1));
                    fx(sl, "curse_marks", f.position(), 1f, 20 * 60, null);
                    for (ServerPlayer p : sl.getEntitiesOfClass(ServerPlayer.class, f.getBoundingBox().inflate(32)))
                        p.displayClientMessage(Component.translatable("arc.shinobipath.defector.curse").withStyle(ChatFormatting.DARK_PURPLE), false);
                } else NpcCast.cast(f, "chidori", t);
            }
            case AWAKENED -> awakened(f, t);
            case CLAY_ARTIST, STITCHED, ZEALOT, CROW, SHARK -> AkatsukiFoes.special(f, t);
            default -> {}
        }
    }

    /**
     * The Valley rematch (0.4): Kuro, grown and cold. Below half health the mark takes him to stage 2 (grey skin, hand
     * wings, a burst of chakra that heals him once); then he alternates Chidori Stream (lightning out of his whole body),
     * Chidori lunges and Kirin.
     */
    static void awakened(NinjaFoe f, LivingEntity t) {
        ServerLevel sl = (ServerLevel) f.level();
        var tag = f.getPersistentData();
        if (ValleyClash.check(f)) return;
        if (f.getHealth() < f.getMaxHealth() * 0.5f && !tag.getBoolean("stage2")) {
            tag.putBoolean("stage2", true);
            f.heal(f.getMaxHealth() * 0.15f);
            f.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20 * 120, 2));
            f.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 120, 1));
            SpellFx w = SpellFx.create(sl, "curse_wings", "arc", f.position());
            w.setSize(1f).setLife(20 * 120);
            w.setFollow(f);
            sl.addFreshEntity(w);
            fx(sl, "air_burst", f.position().add(0, 1, 0), 3f, 14, null);
            sl.playSound(null, f.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 1f, 0.8f);
            for (ServerPlayer p : sl.getEntitiesOfClass(ServerPlayer.class, f.getBoundingBox().inflate(40)))
                p.displayClientMessage(Component.translatable("arc.shinobipath.awakened.stage2").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD), false);
            return;
        }
        int roll = f.getRandom().nextInt(tag.getBoolean("stage2") ? 4 : 3);
        switch (roll) {
            case 0 -> NpcCast.cast(f, "chidori", t);
            case 1 -> NpcCast.cast(f, f.getRandom().nextBoolean() ? "great_fire_annihilation" : "lightning_hound", t);
            case 2 -> {
                // Chidori Stream: lightning pours out of the whole body
                fx(sl, "bolt_burst", f.position().add(0, 1, 0), 5f, 16, null);
                for (LivingEntity e : Fx.around(sl, f.position().add(0, 1, 0), 5.5, f)) {
                    e.hurt(f.damageSources().mobAttack(f), tag.getBoolean("stage2") ? 12f : 8f);
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 3));
                }
                sl.playSound(null, f.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.HOSTILE, 1f, 1.4f);
            }
            default -> NpcCast.cast(f, "kirin", t);
        }
    }

    static void soundWave(NinjaFoe f, LivingEntity t, float len) {
        if (f.distanceTo(t) > len) return;
        ServerLevel sl = (ServerLevel) f.level();
        Vec3 dir = t.position().subtract(f.position()).normalize();
        fx(sl, "sound_wave", f.position().add(0, 1.2, 0), len, 14, dir);
        sl.playSound(null, f.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 0.6f, 1.8f);
        for (LivingEntity e : Fx.cone(sl, f.getEyePosition(), dir, 30, len, f)) {
            e.hurt(f.damageSources().mobAttack(f), 4f);
            e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 120, 0));
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
            e.setDeltaMovement(dir.scale(1.1).add(0, 0.3, 0));
            e.hurtMarked = true;
        }
    }

    static void puppets(NinjaFoe f, LivingEntity t) {
        ServerLevel sl = (ServerLevel) f.level();
        long alive = sl.getEntitiesOfClass(Puppet.class, f.getBoundingBox().inflate(32), p -> f.getUUID().equals(p.master)).size();
        if (alive >= 2) return;
        for (int i = 0; i < 2 - alive; i++) {
            Puppet p = InvasionReg.PUPPET.get().create(sl);
            if (p == null) return;
            Vec3 at = f.position().add(i == 0 ? 1.5 : -1.5, 0, 1);
            p.master = f.getUUID();
            p.moveTo(at.x, at.y, at.z, f.getYRot(), 0);
            p.setTarget(t);
            sl.addFreshEntity(p);
            fx(sl, "smoke_puff", at.add(0, 1, 0), 1.2f, 14, null);
        }
        sl.playSound(null, f.blockPosition(), SoundEvents.CHAIN_PLACE, SoundSource.HOSTILE, 1f, 1.5f);
    }

    static void say(ServerLevel sl, NinjaFoe f, String key, ChatFormatting c) {
        for (ServerPlayer p : sl.getEntitiesOfClass(ServerPlayer.class, f.getBoundingBox().inflate(40)))
            p.displayClientMessage(Component.translatable(key).withStyle(c), false);
    }

    /**
     * The Serpent's later phases (GDD: body-shedding regen, Eight-Branches giant snake). Below 40% he sheds his skin once
     * and comes back with a third of his health; below 20% he calls a giant eight-headed snake. True when a phase fired.
     */
    static boolean serpentPhase(NinjaFoe f, LivingEntity t) {
        ServerLevel sl = (ServerLevel) f.level();
        var tag = f.getPersistentData();
        float hp = f.getHealth() / f.getMaxHealth();
        if (hp < 0.4f && !tag.getBoolean("shed")) {
            tag.putBoolean("shed", true);
            f.heal(f.getMaxHealth() * 0.33f);
            f.removeAllEffects();
            fx(sl, "summon_smoke", f.position().add(0, 1, 0), 2.2f, 24, null);
            sl.playSound(null, f.blockPosition(), SoundEvents.SLIME_SQUISH, SoundSource.HOSTILE, 1.5f, 0.5f);
            say(sl, f, "arc.shinobipath.serpent.shed", ChatFormatting.DARK_GREEN);
            return true;
        }
        if (hp < 0.2f && !tag.getBoolean("eight")) {
            tag.putBoolean("eight", true);
            Summon s = InvasionReg.GIANT_SNAKE.get().create(sl);
            if (s != null) {
                s.wild = true;
                Vec3 at = f.position().add(f.getLookAngle().scale(-4));
                s.moveTo(at.x, at.y, at.z, f.getYRot(), 0);
                s.setTarget(t);
                sl.addFreshEntity(s);
                fx(sl, "summon_smoke", at.add(0, 2, 0), 5f, 30, null);
            }
            say(sl, f, "arc.shinobipath.serpent.eight", ChatFormatting.DARK_GREEN);
            return true;
        }
        return false;
    }

    /** The grass-cutter sword thrusts out from the Serpent's mouth, a long straight line. */
    static void kusanagi(NinjaFoe f, LivingEntity t) {
        if (f.distanceTo(t) > 12) return;
        ServerLevel sl = (ServerLevel) f.level();
        Vec3 from = f.getEyePosition(), dir = t.getEyePosition().subtract(from).normalize();
        Vec3 to = from.add(dir.scale(12));
        fx(sl, "kusanagi", from, 12f, 10, dir);
        for (LivingEntity e : com.tylermessick.shinobipath.move.Fx.line(sl, from, to, 0.9, f)) {
            if (e instanceof NinjaFoe nf && nf.role() == Role.SERPENT) continue;
            e.hurt(f.damageSources().mobAttack(f), 11f);
        }
        sl.playSound(null, f.blockPosition(), SoundEvents.TRIDENT_THROW.value(), SoundSource.HOSTILE, 1.5f, 0.6f);
    }

    static void snakes(NinjaFoe f, LivingEntity t) {
        ServerLevel sl = (ServerLevel) f.level();
        for (int i = 0; i < 2; i++) {
            Summon s = InvasionReg.SNAKE.get().create(sl);
            if (s == null) return;
            s.wild = true;
            Vec3 at = f.position().add(f.getRandom().nextGaussian() * 2, 0, f.getRandom().nextGaussian() * 2);
            s.moveTo(at.x, at.y, at.z, 0, 0);
            s.setTarget(t);
            sl.addFreshEntity(s);
            fx(sl, "summon_smoke", at.add(0, 0.6, 0), 1.4f, 20, null);
        }
    }

    /** Hidden Shadow Snake Hands: snakes shoot from the sleeve, bite and drag the target in. */
    static void snakeHands(NinjaFoe f, LivingEntity t) {
        if (f.distanceTo(t) > 14) return;
        ServerLevel sl = (ServerLevel) f.level();
        Vec3 from = f.position().add(0, 1.3, 0);
        fx(sl, "snake_hands", from, (float) from.distanceTo(t.position().add(0, 1, 0)), 14, t.position().add(0, 1, 0).subtract(from));
        t.hurt(f.damageSources().mobAttack(f), 7f);
        t.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 1));
        t.setDeltaMovement(from.subtract(t.position()).normalize().scale(1.2).add(0, 0.3, 0));
        t.hurtMarked = true;
        sl.playSound(null, f.blockPosition(), SoundEvents.SILVERFISH_AMBIENT, SoundSource.HOSTILE, 1.5f, 0.6f);
    }

    /** A lunge and a bite on the neck. One time in three it leaves the Curse Mark on a shinobi who has none. */
    static void curseBite(NinjaFoe f, LivingEntity t) {
        if (f.distanceTo(t) > 10) return;
        Vec3 to = t.position().subtract(f.position());
        f.teleportTo(t.getX() - to.normalize().x * 1.2, t.getY(), t.getZ() - to.normalize().z * 1.2);
        f.doHurtTarget(t);
        if (t instanceof ServerPlayer p && f.getRandom().nextInt(3) == 0) {
            ShinobiData d = p.getData(ModAttachments.SHINOBI);
            if (d.curseMark == 0) {
                d.curseMark = 1;
                p.displayClientMessage(Component.translatable("arc.shinobipath.curse_mark").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD), false);
                com.tylermessick.shinobipath.guide.Guide.hint(p, "curse");
                Chakra.sync(p, true);
            }
        }
    }

    public static void yielded(NinjaFoe f) {
        if (f.isRemoved() || !(f.level() instanceof ServerLevel sl)) return;
        if (f.role() == Role.SAND_WARDEN) {
            fx(sl, "sand_collapse", f.position().add(0, 1, 0), 2f, 30, null);
            boolean free = !BijuuSite.held(sl.getServer(), "shukaku");
            for (ServerPlayer p : sl.getEntitiesOfClass(ServerPlayer.class, f.getBoundingBox().inflate(48)))
                p.displayClientMessage(Component.translatable(free ? "arc.shinobipath.warden.unleash" : "arc.shinobipath.warden.yield")
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
            if (free) {
                Bijuu b = InvasionReg.SHUKAKU.get().create(sl);
                if (b != null) {
                    b.moveTo(f.getX(), f.getY(), f.getZ(), f.getYRot(), 0);
                    b.setMode(Bijuu.Mode.WILD);
                    sl.addFreshEntity(b);
                    sl.playSound(null, f.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 1.2f, 0.5f);
                }
            }
            InvasionArc.bossDown(sl, f);
            f.discard();
        } else if (f.role() == Role.DEFECTOR || f.role() == Role.AWAKENED) {
            fx(sl, "smoke_puff", f.position().add(0, 0.9, 0), 1.6f, 16, null);
            InvasionArc.bossDown(sl, f);
            f.discard();
        }
    }

    public static void down(NinjaFoe f, DamageSource src) {
        if (f.level() instanceof ServerLevel sl) InvasionArc.foeDown(sl, f, src);
    }
}
