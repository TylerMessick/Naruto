package com.tylermessick.shinobipath.core;

import java.util.Locale;

/** Ninja ranks (GDD: Ninja ranks). Each rank has 10 levels; the exam unlocks at level 10 of the current rank. */
public enum Rank {
    ACADEMY(0, 2, 0xB8B0A0),
    GENIN(5, 4, 0x6FA8DC),
    CHUNIN(6, 6, 0x6AA84F),
    JONIN(7, 8, 0x3D85C6),
    ANBU(7, 8, 0x9E9E9E),
    SANNIN(8, 9, 0xB45F06),
    KAGE(10, 10, 0xCC0000);

    public static final int MAX_LEVEL = 10;

    /** Stat points granted per level gained inside this rank. */
    public final int statPerLevel;
    /** Jutsu loadout slots at this rank. */
    public final int slots;
    /** Badge colour. */
    public final int color;

    Rank(int statPerLevel, int slots, int color) {
        this.statPerLevel = statPerLevel;
        this.slots = slots;
        this.color = color;
    }

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    public String langKey() {
        return "rank.shinobipath." + key();
    }

    /**
     * Power order for jutsu gates: ANBU counts as Jonin (it is a side branch), Sannin sits between Jonin and Kage.
     * A jutsu with rank R is learnable when tier() >= R.tier().
     */
    public int tier() {
        return switch (this) {
            case ACADEMY -> 0;
            case GENIN -> 1;
            case CHUNIN -> 2;
            case JONIN, ANBU -> 3;
            case SANNIN -> 4;
            case KAGE -> 5;
        };
    }

    /** The main-ladder rank after this one (ANBU is a side branch of Jonin and leads to Sannin as well). */
    public Rank next() {
        return switch (this) {
            case ACADEMY -> GENIN;
            case GENIN -> CHUNIN;
            case CHUNIN -> JONIN;
            case JONIN, ANBU -> SANNIN;
            case SANNIN, KAGE -> KAGE;
        };
    }

    /**
     * Shinobi XP needed to go from {@code level} to level + 1 inside this rank. The Academy is quick (about 350 XP for all
     * ten levels, so a few missions and some fights make Genin); every rank after that is a real climb.
     */
    public long xpToNext(int level) { return xpFor(level); }

    /** Highest Shinobi level: one track from 1 to 60 that never resets on promotion. */
    public static final int LEVEL_CAP = 60;

    /**
     * XP from {@code level} to the next. Levels 1-9 (the Academy stretch) are quick, about 380 XP in all; each band of
     * ten after that costs more.
     */
    public static long xpFor(int level) {
        if (level < 10) return 20L + 4L * level;
        int t = Math.min(5, level / 10), l = level % 10;
        return 120L + 45L * l + 200L * t + 25L * t * l;
    }

    /** The level a jutsu of this rank opens at: Academy 1, Genin 10, Chunin 20, Jonin 30, Sannin 40, Kage 50. */
    public int unlockLevel() { return this == ACADEMY ? 1 : tier() * 10; }

    /** The level this rank's next exam opens at: Academy 10, Genin 20, Chunin 30, Jonin and ANBU 40, Sannin 50. */
    public int examLevel() { return (tier() + 1) * 10; }

    public static Rank byName(String s) {
        for (Rank r : values()) if (r.key().equalsIgnoreCase(s) || r.name().equalsIgnoreCase(s)) return r;
        return ACADEMY;
    }
}
