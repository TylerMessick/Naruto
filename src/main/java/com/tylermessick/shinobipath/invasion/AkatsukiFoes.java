package com.tylermessick.shinobipath.invasion;

import com.tylermessick.shinobipath.core.Chakra;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.ShinobiData;
import com.tylermessick.shinobipath.entity.SpellFx;
import com.tylermessick.shinobipath.move.Fx;
import com.tylermessick.shinobipath.move.NpcCast;
import com.tylermessick.shinobipath.move.akatsuki.MangekyoExecs;
import com.tylermessick.shinobipath.village.NinjaFoe;
import com.tylermessick.shinobipath.village.Role;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * The five Akatsuki stand-ins of 0.5 (GDD: Bosses). All original designs and names.
 * - Hibana, the Clay Artist: rides a clay bird above the field. Hit him three times from range to bring the bird down.
 * - Zeni, the Stitched: five hearts, one per nature; each time he falls, the next heart starts him again.
 * - Kegare, the Zealot: paints a square ritual seal; while he stands in it, harm done to him is turned back on whoever hit him.
 * - Ugetsu, the Crow: genjutsu crows, black flames, Tsukuyomi; past half health a Susanoo rises around him.
 * - Fukame, the Shark: water prisons and sharks; past half health he fuses with his living blade and feeds on chakra.
 */
public final class AkatsukiFoes {
    private AkatsukiFoes() {}

    static final String[] HEARTS = {"fire", "wind", "lightning", "water", "earth"};

    static CompoundTag tag(NinjaFoe f) { return f.getPersistentData(); }

    static void fx(ServerLevel sl, String kind, Vec3 at, float size, int life, LivingEntity follow) {
        SpellFx f = SpellFx.create(sl, kind, "akatsuki", at);
        f.setSize(size).setLife(life);
        if (follow != null) f.setFollow(follow);
        sl.addFreshEntity(f);
    }

    /**
     * The Totsuka Blade (GDD: the Crow's Susanoo): a long liquid blade drawn from the Susanoo's gourd. It is raised for
     * a second, so it can be dodged, then thrusts 12 blocks straight ahead; whoever it runs through is sealed: heavy
     * damage, half their chakra drained, and slowed and weakened for four seconds.
     */
    public static void totsuka(ServerLevel sl, NinjaFoe f, LivingEntity t) {
        Vec3 dir = t.getEyePosition().subtract(f.getEyePosition()).multiply(1, 0.4, 1).normalize();
        Vec3 from = f.position().add(0, 2.2, 0);
        SpellFx s = SpellFx.create(sl, "totsuka", "akatsuki", from);
        s.setSize(12f).setLife(34);
        s.setDir(dir);
        sl.addFreshEntity(s);
        say(sl, f, "crow.totsuka", ChatFormatting.DARK_PURPLE);
        f.getNavigation().stop();
        Fx.root(f, 34);
        com.tylermessick.shinobipath.move.Scheduler.schedule(f.getUUID(), 20, () -> {
            if (!f.isAlive()) return;
            sl.playSound(null, f.blockPosition(), SoundEvents.TRIDENT_RIPTIDE_3.value(), SoundSource.HOSTILE, 1.4f, 0.7f);
            for (LivingEntity e : Fx.line(sl, from, from.add(dir.scale(12)), 1.4, f)) {
                if (e instanceof NinjaFoe nf && nf.allyOf == null) continue;
                com.tylermessick.shinobipath.move.Hit.strike(f, null, e, f.hard() ? 26f : 18f, List.of(com.tylermessick.shinobipath.move.Hit.PIERCE));
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 2));
                e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 1));
                if (e instanceof ServerPlayer p) {
                    ShinobiData d = p.getData(ModAttachments.SHINOBI);
                    d.chakra *= 0.5f;
                    Chakra.sync(p, true);
                    p.displayClientMessage(Component.translatable("crow.shinobipath.sealed").withStyle(ChatFormatting.DARK_RED), true);
                }
            }
        });
    }

    static void say(ServerLevel sl, NinjaFoe f, String key, ChatFormatting col) {
        for (ServerPlayer p : sl.getEntitiesOfClass(ServerPlayer.class, f.getBoundingBox().inflate(48)))
            p.displayClientMessage(Component.translatable("akatsuki.shinobipath." + key).withStyle(col), false);
    }

    public static List<String> heartJutsu(NinjaFoe f) {
        int h = 5 - tag(f).getInt("hearts_used");
        return switch (HEARTS[Math.max(0, Math.min(4, 5 - h))]) {
            case "fire" -> List.of("great_fireball", "great_fire_annihilation");
            case "wind" -> List.of("vacuum_blade", "vacuum_sphere_barrage");
            case "lightning" -> List.of("lightning_hound", "kirin");
            case "water" -> List.of("water_dragon", "water_shark_bomb");
            default -> List.of("earth_dragon_bullets", "mud_wall_rampart");
        };
    }

    /** Every server tick for an Akatsuki stand-in. */
    public static void tick(NinjaFoe f) {
        ServerLevel sl = (ServerLevel) f.level();
        CompoundTag t = tag(f);
        switch (f.role()) {
            case CLAY_ARTIST -> {
                boolean flying = sl.getGameTime() >= t.getLong("grounded_until");
                f.setNoGravity(flying);
                if (flying) {
                    int ground = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, f.getBlockX(), f.getBlockZ());
                    double want = ground + 7;
                    LivingEntity tg = f.getTarget();
                    Vec3 drift = tg == null ? Vec3.ZERO : tg.position().subtract(f.position()).multiply(1, 0, 1);
                    if (drift.length() > 10) drift = drift.normalize().scale(0.12); else drift = drift.normalize().scale(-0.06);
                    f.setDeltaMovement(drift.x, (want - f.getY()) * 0.1, drift.z);
                    f.fallDistance = 0;
                    if (!t.getBoolean("bird") || f.tickCount % 200 == 0) { fx(sl, "clay_mount", f.position(), 2.2f, 210, f); t.putBoolean("bird", true); }
                } else t.putBoolean("bird", false);
            }
            case ZEALOT -> {
                long until = t.getLong("ritual_until");
                if (until > sl.getGameTime()) {
                    Vec3 r = new Vec3(t.getDouble("rx"), t.getDouble("ry"), t.getDouble("rz"));
                    t.putBoolean("in_ritual", f.position().distanceToSqr(r) < 2.5 * 2.5);
                } else t.putBoolean("in_ritual", false);
            }
            default -> {}
        }
    }

    /** Damage about to land on a stand-in; returns the amount to apply, or 0 to cancel. */
    public static float onHurt(NinjaFoe f, DamageSource src, float amount) {
        ServerLevel sl = (ServerLevel) f.level();
        CompoundTag t = tag(f);
        switch (f.role()) {
            case CLAY_ARTIST -> {
                boolean flying = sl.getGameTime() >= t.getLong("grounded_until");
                if (flying && src.getDirectEntity() != src.getEntity() || flying && src.getEntity() != null && src.getEntity().distanceTo(f) > 4) {
                    int hits = t.getInt("bird_hits") + 1;
                    t.putInt("bird_hits", hits);
                    if (hits >= 3) {
                        t.putInt("bird_hits", 0);
                        t.putLong("grounded_until", sl.getGameTime() + 240);
                        f.setNoGravity(false);
                        fx(sl, "clay_blast", f.position(), 3f, 20, null);
                        say(sl, f, "clay.grounded", ChatFormatting.GOLD);
                    }
                } else if (flying) return amount * 0.25f;
            }
            case STITCHED -> {
                if (amount >= f.getHealth() && t.getInt("hearts_used") < 4) {
                    int used = t.getInt("hearts_used") + 1;
                    t.putInt("hearts_used", used);
                    f.setHealth(f.getMaxHealth());
                    fx(sl, "smoke_puff", f.position().add(0, 1, 0), 2f, 16, null);
                    sl.playSound(null, f.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 2f, 0.8f);
                    for (ServerPlayer p : sl.getEntitiesOfClass(ServerPlayer.class, f.getBoundingBox().inflate(48)))
                        p.displayClientMessage(Component.translatable("akatsuki.shinobipath.stitched.heart", 5 - used,
                                Component.translatable("element.shinobipath." + HEARTS[used])).withStyle(ChatFormatting.DARK_RED), false);
                    return 0;
                }
            }
            case ZEALOT -> {
                if (t.getBoolean("in_ritual") && src.getEntity() instanceof LivingEntity hitter && hitter != f) {
                    hitter.hurt(f.damageSources().magic(), amount * 0.9f);
                    fx(sl, "zealot_mark", hitter.position(), 1f, 12, hitter);
                    return amount * 0.25f;
                }
            }
            case SHARK -> {
                if (t.getBoolean("fused") && src.getEntity() instanceof Player p) return amount * 0.8f;
            }
            default -> {}
        }
        return amount;
    }

    /** Special moves, every ten seconds or so. */
    public static void special(NinjaFoe f, LivingEntity t) {
        ServerLevel sl = (ServerLevel) f.level();
        CompoundTag tg = tag(f);
        switch (f.role()) {
            case CLAY_ARTIST -> {
                if (f.getHealth() < f.getMaxHealth() * 0.3f && !tg.getBoolean("c4")) {
                    tg.putBoolean("c4", true);
                    say(sl, f, "clay.c4", ChatFormatting.RED);
                    // C4: an invisible swarm; anyone close takes damage over a few seconds unless they leave the area
                    for (int i = 1; i <= 4; i++) com.tylermessick.shinobipath.move.Scheduler.schedule(i * 20, () -> {
                        if (!f.isAlive()) return;
                        for (LivingEntity e : Fx.around(sl, f.position(), 9, f)) { e.hurt(f.damageSources().mobAttack(f), 5f); e.invulnerableTime = 0; }
                        fx(sl, "clay_blast", f.position(), 2f, 10, null);
                    });
                } else NpcCast.cast(f, "c3", t);
            }
            case ZEALOT -> {
                // paint the ritual square at his feet
                tg.putLong("ritual_until", sl.getGameTime() + 200);
                tg.putDouble("rx", f.getX()); tg.putDouble("ry", f.getY()); tg.putDouble("rz", f.getZ());
                fx(sl, "zealot_ritual", f.position(), 2.5f, 200, null);
                say(sl, f, "zealot.ritual", ChatFormatting.DARK_RED);
                f.getNavigation().stop();
                Fx.root(f, 100);
            }
            case CROW -> {
                if (f.getHealth() < f.getMaxHealth() * 0.5f && !tg.getBoolean("susanoo")) {
                    tg.putBoolean("susanoo", true);
                    MangekyoExecs.giveSusanoo(f, 3);
                    SpellFx s = SpellFx.create(sl, "susanoo", "akatsuki", f.position());
                    s.setSize(1f).setLife(20 * 600);
                    s.setStyle(3);
                    s.setFollow(f);
                    sl.addFreshEntity(s);
                    say(sl, f, "crow.susanoo", ChatFormatting.DARK_PURPLE);
                    return;
                }
                switch (f.getRandom().nextInt(tg.getBoolean("susanoo") ? 4 : 3)) {
                    case 3 -> totsuka(sl, f, t);
                    case 0 -> {
                        // genjutsu crows: a burst of blocky crows; everyone near is blinded and turned around
                        fx(sl, "crow_swarm", f.position().add(0, 1, 0), 4f, 30, null);
                        for (LivingEntity e : Fx.around(sl, f.position(), 10, f)) {
                            e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0));
                            e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 120, 0));
                        }
                    }
                    case 1 -> NpcCast.cast(f, "tsukuyomi", t);
                    default -> NpcCast.cast(f, "amaterasu", t);
                }
            }
            case SHARK -> {
                if (f.getHealth() < f.getMaxHealth() * 0.5f && !tg.getBoolean("fused")) {
                    tg.putBoolean("fused", true);
                    f.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 600, 1));
                    f.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 20 * 600, 0));
                    fx(sl, "water_burst", f.position().add(0, 1, 0), 3f, 20, null);
                    say(sl, f, "shark.fused", ChatFormatting.AQUA);
                    return;
                }
                if (tg.getBoolean("fused") && t instanceof ServerPlayer p) {
                    // the living blade feeds: it bites into the target's chakra and heals him
                    ShinobiData d = p.getData(ModAttachments.SHINOBI);
                    float took = Math.min(d.chakra, 30f);
                    d.chakra -= took;
                    Chakra.sync(p, false);
                    f.heal(took);
                    fx(sl, "water_burst", p.position().add(0, 1, 0), 1.5f, 14, null);
                } else NpcCast.cast(f, "water_prison", t);
            }
            case STITCHED -> NpcCast.cast(f, heartJutsu(f).get(1), t);
            default -> {}
        }
    }
}
