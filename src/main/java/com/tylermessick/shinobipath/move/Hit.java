package com.tylermessick.shinobipath.move;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.cinematic.CinematicLock;
import com.tylermessick.shinobipath.core.Chakra;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.ShinobiData;
import com.tylermessick.shinobipath.data.JutsuDef;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Every jutsu hit goes through {@link #strike}. Damage = base x mastery and Ninjutsu power, then PvP rules when both
 * sides are players (GDD: Core PvP rules): the jutsu's PvP multiplier, -30% against a player two or more ranks below,
 * and no single hit over 40% of the target's max health. Then {@link Blocker}s get a say, then the hit lands as a
 * {@link JutsuDamageSource} carrying the jutsu id and tags. A landed hit grants mastery XP and tags combat.
 *
 * <p>Tags: {@link #MELEE} a body hit; {@link #PROJECTILE}; {@link #RAW} skip the scaling (already scaled);
 * {@link #PIERCE} ignores armor.
 */
public final class Hit {
    private Hit() {}

    public static final String MELEE = "melee", PROJECTILE = "projectile", RAW = "raw", PIERCE = "pierce";

    public static final ResourceKey<DamageType> JUTSU = ResourceKey.create(Registries.DAMAGE_TYPE, ShinobiPath.id("jutsu"));
    public static final ResourceKey<DamageType> JUTSU_PIERCE = ResourceKey.create(Registries.DAMAGE_TYPE, ShinobiPath.id("jutsu_pierce"));

    /** Ticks after a respawn during which a player takes no jutsu damage from players. */
    public static final int RESPAWN_PROTECTION_T = 200;
    /** GDD: no single jutsu deals over 40% of max HP to a player. */
    public static final float PVP_MAX_FRACTION = 0.40f;

    public record Info(@Nullable LivingEntity attacker, LivingEntity target, @Nullable JutsuDef jutsu, float damage, Set<String> tags) {
        public boolean has(String tag) {
            return tags.contains(tag);
        }
    }

    @FunctionalInterface
    public interface Blocker {
        boolean blocks(Info hit);
    }

    private static final List<Blocker> BLOCKERS = new CopyOnWriteArrayList<>();

    public static void addBlocker(Blocker b) {
        BLOCKERS.add(b);
    }

    /** Damage source of a jutsu hit: carries the jutsu and tags for listeners. */
    public static final class JutsuDamageSource extends DamageSource {
        public final @Nullable JutsuDef jutsu;
        public final Set<String> tags;

        public JutsuDamageSource(Holder<DamageType> type, @Nullable Entity direct, @Nullable Entity cause, @Nullable JutsuDef jutsu, Set<String> tags) {
            super(type, direct, cause);
            this.jutsu = jutsu;
            this.tags = tags;
        }
    }

    public static Set<String> tags(DamageSource src) {
        return src instanceof JutsuDamageSource j ? j.tags : Set.of();
    }

    /** From an executor: the hit belongs to the cast in {@code ctx}. Returns the health the target actually lost. */
    public static float strike(Ctx ctx, Entity target, float damage, String... tags) {
        float dealt = strike(ctx.caster(), ctx.move(), target, damage * ctx.power(), add(Arrays.asList(tags), RAW_SCALED), ctx.inCinematic());
        if (dealt > 0 && ctx.player() != null) ctx.hitLanded();
        return dealt;
    }

    private static final String RAW_SCALED = "__scaled";

    private static Collection<String> add(Collection<String> c, String t) {
        List<String> l = new java.util.ArrayList<>(c);
        l.add(t);
        return l;
    }

    public static float strike(@Nullable LivingEntity attacker, @Nullable JutsuDef jutsu, Entity target, float damage, Collection<String> tags) {
        return strike(attacker, jutsu, target, damage, tags, false);
    }

    static float strike(@Nullable LivingEntity attacker, @Nullable JutsuDef jutsu, Entity target, float damage, Collection<String> extra,
                        boolean cinematic) {
        if (!(target instanceof LivingEntity living) || !living.isAlive() || target.level().isClientSide) return 0f;
        if (target == attacker) return 0f;
        if (attacker != null && Clones.sameSide(attacker, living)) return 0f;
        Set<String> tags = new HashSet<>(extra);
        boolean prescaled = tags.remove(RAW_SCALED);
        if (jutsu != null) tags.addAll(jutsu.tags());
        float dmg = damage;
        if (!tags.contains(RAW) && !prescaled && attacker instanceof Player p && jutsu != null) {
            dmg *= Jutsus.powerMult(p.getData(ModAttachments.SHINOBI), jutsu);
        }
        // Lightning peaks (GDD: biomes): lightning jutsu hit 15% harder on the mountains and in thunderstorms
        if (!tags.contains(RAW) && attacker != null && jutsu != null && jutsu.elemental() && jutsu.element() == com.tylermessick.shinobipath.core.Element.LIGHTNING
                && (attacker.level().isThundering() || attacker.level().getBiome(attacker.blockPosition()).is(net.minecraft.tags.BiomeTags.IS_MOUNTAIN))) {
            dmg *= 1.15f;
        }
        // elemental advantage (GDD: Element cycle): fire > wind > lightning > earth > water > fire, against the target's main nature
        int adv = 0;
        if (!tags.contains(RAW) && jutsu != null && jutsu.elemental()) {
            adv = jutsu.element().against(nature(living));
            if (adv > 0) dmg *= 1.2f;
            else if (adv < 0) dmg *= 0.85f;
        }
        dmg = pvp(attacker, living, jutsu, dmg);
        if (dmg <= 0) return 0f;
        Info info = new Info(attacker, living, jutsu, dmg, Set.copyOf(tags));
        for (Blocker b : BLOCKERS) if (b.blocks(info)) return 0f;
        var types = target.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE);
        Holder<DamageType> type = types.getHolderOrThrow(tags.contains(PIERCE) ? JUTSU_PIERCE : JUTSU);
        Entity owner = attacker != null ? Clones.owner(attacker) : null;
        DamageSource src = new JutsuDamageSource(type, attacker, owner != null ? owner : attacker, jutsu, info.tags());
        float before = living.getHealth() + living.getAbsorptionAmount();
        living.invulnerableTime = 0; // jutsu hits are timed by their executors, not vanilla i-frames
        boolean prev = CinematicLock.applying;
        if (cinematic) CinematicLock.applying = true;
        try {
            living.hurt(src, dmg);
        } finally {
            CinematicLock.applying = prev;
        }
        float dealt = Math.max(0f, before - (living.getHealth() + living.getAbsorptionAmount()));
        if (dealt > 0) {
            Entity credit = owner != null ? owner : attacker;
            if (credit instanceof net.minecraft.server.level.ServerPlayer sp) {
                int color = jutsu == null ? 0xFFFFFF : jutsu.elemental() ? jutsu.element().mid : jutsu.isRare() ? 0xE070FF : 0xD8ECFF;
                color |= adv > 0 ? 0x01000000 : adv < 0 ? 0x02000000 : 0;
                net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(sp, new com.tylermessick.shinobipath.net.S2CDamageNumber(
                        (float) living.getX(), (float) (living.getY() + living.getBbHeight() + 0.3), (float) living.getZ(), dealt, color));
            }
            if (attacker instanceof Player p) { Chakra.markCombat(p); com.tylermessick.shinobipath.core.Perks.onHit(p, living, jutsu); }
            if (living instanceof Player p) Chakra.markCombat(p);
        }
        return dealt;
    }

    /** A target's main chakra nature: a player's first element, a rogue ninja's first jutsu's element, else none. */
    public static com.tylermessick.shinobipath.core.Element nature(LivingEntity e) {
        if (e instanceof Player p) {
            var els = p.getData(ModAttachments.SHINOBI).elements;
            return els.isEmpty() ? com.tylermessick.shinobipath.core.Element.NONE : els.get(0);
        }
        if (e instanceof com.tylermessick.shinobipath.village.NinjaFoe f) return f.nature();
        return com.tylermessick.shinobipath.core.Element.NONE;
    }

    /** PvP rules for one hit (1x unless both sides are players). */
    public static float pvp(@Nullable LivingEntity attacker, LivingEntity target, @Nullable JutsuDef jutsu, float dmg) {
        LivingEntity src = attacker;
        if (src != null && Clones.owner(src) instanceof LivingEntity o) src = o;
        if (!(src instanceof Player ap) || !(target instanceof Player tp)) return dmg;
        if (tp.tickCount < RESPAWN_PROTECTION_T) return 0f;
        float m = jutsu != null ? jutsu.pvp().damageMult() : 1f;
        ShinobiData a = ap.getData(ModAttachments.SHINOBI), t = tp.getData(ModAttachments.SHINOBI);
        if (a.rank.tier() - t.rank.tier() >= 2) m *= 0.7f;
        return Math.min(dmg * m, tp.getMaxHealth() * com.tylermessick.shinobipath.config.ShinobiConfig.pvpMaxShare());
    }

    public static boolean isPlayer(Entity e) {
        return e instanceof ServerPlayer;
    }
}
