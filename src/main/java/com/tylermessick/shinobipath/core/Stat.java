package com.tylermessick.shinobipath.core;

import java.util.Locale;

/** The eight stats (GDD: Stats). Each soft-caps at 100: past the cap a point is worth half. */
public enum Stat {
    CAPACITY, CONTROL, NINJUTSU, TAIJUTSU, GENJUTSU, SPEED, ENDURANCE, FUINJUTSU;

    public static final int SOFT_CAP = 100;

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    public String langKey() {
        return "stat.shinobipath." + key();
    }

    /** Points after the soft cap (100 + half of anything above it). */
    public static float effective(int points) {
        return points <= SOFT_CAP ? points : SOFT_CAP + (points - SOFT_CAP) * 0.5f;
    }

    public static Stat byName(String s) {
        for (Stat st : values()) if (st.key().equalsIgnoreCase(s)) return st;
        return null;
    }
}
