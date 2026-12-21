package com.tylermessick.shinobipath.core;

import java.util.Set;

/** Content versions that are playable in this build (GDD: Roadmap). */
public final class Versions {
    private Versions() {}

    public static final Set<String> LIVE = Set.of("0.1", "0.2", "0.3", "0.4", "0.5", "0.6", "0.7", "0.8", "0.9", "1.0", "1.1", "1.3");

    public static boolean live(String v) {
        return LIVE.contains(v);
    }
}
