package com.tylermessick.shinobipath.core;

import java.util.Locale;

/**
 * The five base chakra natures plus NONE for non-elemental jutsu. Advantage follows the canon cycle:
 * Fire beats Wind, Wind beats Lightning, Lightning beats Earth, Earth beats Water, Water beats Fire.
 */
public enum Element {
    FIRE(0xFF6A1F, 0xFFD27A), WIND(0x7FE3C2, 0xE8FFF6), LIGHTNING(0x7FB8FF, 0xF2F8FF),
    WATER(0x2F7BEA, 0xBFE6FF), EARTH(0x9A6B3F, 0xE0C59A), NONE(0x5DA9FF, 0xD8ECFF);

    public static final Element[] BASE = {FIRE, WIND, LIGHTNING, WATER, EARTH};

    public final int mid, light;

    Element(int mid, int light) {
        this.mid = mid;
        this.light = light;
    }

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    public String langKey() {
        return "element.shinobipath." + key();
    }

    /** The element this one beats, or null for NONE. */
    public Element beats() {
        return switch (this) {
            case FIRE -> WIND;
            case WIND -> LIGHTNING;
            case LIGHTNING -> EARTH;
            case EARTH -> WATER;
            case WATER -> FIRE;
            case NONE -> null;
        };
    }

    /** +1 when this beats {@code o}, -1 when {@code o} beats this, 0 for an even matchup. */
    public int against(Element o) {
        if (beats() == o) return 1;
        if (o.beats() == this) return -1;
        return 0;
    }

    public static Element byName(String s) {
        if (s == null) return NONE;
        for (Element e : values()) if (e.key().equalsIgnoreCase(s)) return e;
        return NONE;
    }

    public boolean isBase() {
        return this != NONE;
    }
}
