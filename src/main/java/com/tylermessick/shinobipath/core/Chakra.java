package com.tylermessick.shinobipath.core;

import com.tylermessick.shinobipath.net.ShinobiSync;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The chakra pool (GDD: Chakra system). Starts at 100, +10 per Chakra Capacity point, +rank bonus. Regen: 1% of max per
 * second out of combat, 0.25% in combat; Charge Chakra adds 4% per second while rooted (a hit cancels it). Running out
 * triggers Chakra Exhaustion: Slowness II, no jutsu and no wall-walking for 8 seconds.
 */
public final class Chakra {
    private Chakra() {}

    public static final int EXHAUST_T = 160;
    public static final float CHARGE_PER_S = 0.04f;

    public static float max(ShinobiData d) {
        float rankBonus = switch (d.rank) {
            case ACADEMY -> 0;
            case GENIN -> 40;
            case CHUNIN -> 100;
            case JONIN, ANBU -> 180;
            case SANNIN -> 260;
            case KAGE -> 350;
        };
        float base = 100 + d.eff(Stat.CAPACITY) * 10 + rankBonus + (d.level - 1) * 2;
        base *= 1f + Perks.global(d, "chakra_max");
        return d.ring.isEmpty() ? base : base * 1.25f;
    }

    /** Regen per tick (fraction of max per second / 20). */
    public static float regenPerTick(ShinobiData d, long now) {
        float m = max(d);
        float pct = (d.inCombat(now) ? 0.0025f : 0.01f) * (1f + Perks.global(d, "regen"));
        if (d.charging) pct += CHARGE_PER_S * (1f + Perks.global(d, "charge"));
        return m * pct / 20f;
    }

    /** One server tick: regen, clamp, exhaustion. */
    public static void step(Player p, ShinobiData d, long now) {
        float m = max(d);
        if (!d.exhausted(now) || d.charging) d.chakra = Math.min(m, d.chakra + regenPerTick(d, now));
        if (d.chakra > m) d.chakra = m;
        if (d.chakra < 0) d.chakra = 0;
    }

    /** Spends chakra; going to 0 starts exhaustion. Returns false (spending nothing) if the pool is short. */
    public static boolean spend(Player p, ShinobiData d, float amount) {
        if (amount <= 0) return true;
        if (d.chakra < amount) return false;
        d.chakra -= amount;
        if (d.chakra <= 0.01f) exhaust(p, d);
        return true;
    }

    /** Drains up to {@code amount}; hits exhaustion at 0. Returns false when the pool ran dry. */
    public static boolean drain(Player p, ShinobiData d, float amount) {
        d.chakra -= amount;
        if (d.chakra <= 0) {
            d.chakra = 0;
            exhaust(p, d);
            return false;
        }
        return true;
    }

    public static void exhaust(Player p, ShinobiData d) {
        long now = p.level().getGameTime();
        d.chakra = 0;
        int exT = Math.round(EXHAUST_T * Perks.cut(Perks.global(d, "exhaust")));
        d.exhaustedUntil = now + exT;
        if (p instanceof net.minecraft.server.level.ServerPlayer sp) com.tylermessick.shinobipath.guide.Guide.hint(sp, "chakra");
        d.charging = false;
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, exT, 1, false, true, true));
    }

    public static void markCombat(Player p) {
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        d.lastCombatTick = p.level().getGameTime();
    }

    public static void serverTick(ServerPlayer p) {
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        step(p, d, p.level().getGameTime());
        sync(p, false);
    }

    /** Sends the owner their data when chakra moved by a visible amount or any HUD-visible field changed. */
    public static void sync(ServerPlayer p, boolean force) {
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        long now = p.level().getGameTime();
        int hash = d.visibleHash(now);
        float m = max(d);
        boolean moved = Float.isNaN(d.sentChakra) || Math.abs(d.chakra - d.sentChakra) >= 0.5f
                || (d.chakra != d.sentChakra && (d.chakra == 0 || d.chakra >= m));
        if (!force && !moved && hash == d.sentHash) return;
        d.sentChakra = d.chakra;
        if (!force && hash == d.sentHash) {
            // only chakra moved: a few bytes instead of the whole save
            PacketDistributor.sendToPlayer(p, new com.tylermessick.shinobipath.net.S2CChakra(d.chakra, m));
            return;
        }
        d.sentHash = hash;
        PacketDistributor.sendToPlayer(p, new ShinobiSync(d.serializeNBT(p.registryAccess()), m, now));
    }
}
