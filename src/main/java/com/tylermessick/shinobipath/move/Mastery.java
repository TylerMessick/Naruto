package com.tylermessick.shinobipath.move;

import com.tylermessick.shinobipath.core.ShinobiData;

/**
 * Jutsu mastery (GDD: Jutsu mastery): five tiers, Novice, Practiced, Adept, Expert, Master. Each tier gives about +10%
 * power, -8% chakra cost and a cooldown cut. XP comes from casting (and landing) the jutsu and from training it.
 */
public final class Mastery {
    private Mastery() {}

    public static final String[] TIERS = {"novice", "practiced", "adept", "expert", "master"};
    public static final int[] XP = {0, 100, 300, 700, 1500};
    public static final int MASTER = 4;
    public static final int CAST_XP = 6, HIT_XP = 3;

    public static int tier(int xp) {
        int t = 0;
        for (int i = 0; i < XP.length; i++) if (xp >= XP[i]) t = i;
        return t;
    }

    public static int tier(ShinobiData d, String id) {
        return tier(d.masteryXp(id));
    }

    /** 0..1 progress inside the current tier (1 at Master). */
    public static float progress(int xp) {
        int t = tier(xp);
        if (t >= MASTER) return 1f;
        return (xp - XP[t]) / (float) (XP[t + 1] - XP[t]);
    }

    public static float power(int tier) {
        return 1f + 0.10f * tier;
    }

    public static float costMult(int tier) {
        return 1f - 0.08f * tier;
    }

    public static float cooldownMult(int tier) {
        return 1f - 0.08f * tier;
    }

    public static String langKey(int tier) {
        return "mastery.shinobipath." + TIERS[Math.max(0, Math.min(MASTER, tier))];
    }

    /** Tells the player a jutsu reached a new mastery tier (fewer signs, stronger, cheaper). */
    public static void tierUp(net.minecraft.server.level.ServerPlayer p, ShinobiData d, com.tylermessick.shinobipath.data.JutsuDef j) {
        p.displayClientMessage(net.minecraft.network.chat.Component.translatable("shinobipath.mastery_up", net.minecraft.network.chat.Component.translatable(j.langKey()),
                net.minecraft.network.chat.Component.translatable(langKey(tier(d, j.id())))).withStyle(net.minecraft.ChatFormatting.AQUA), false);
        com.tylermessick.shinobipath.guide.Guide.hint(p, "mastery");
    }

    /** Adds XP; returns true when the tier went up. */
    public static boolean add(ShinobiData d, String id, int amount) {
        int before = tier(d, id);
        d.mastery.merge(id, Math.round(amount * (1f + com.tylermessick.shinobipath.core.Perks.global(d, "mastery"))), Integer::sum);
        return tier(d, id) > before;
    }
}
