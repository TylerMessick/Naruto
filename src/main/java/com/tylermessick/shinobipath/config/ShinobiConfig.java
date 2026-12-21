package com.tylermessick.shinobipath.config;

import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.Arrays;
import java.util.List;

/** Server (shinobipath-server.toml, synced) and client (shinobipath-client.toml) settings. */
public final class ShinobiConfig {
    private ShinobiConfig() {}

    public static final ModConfigSpec SERVER_SPEC;
    public static final ModConfigSpec CLIENT_SPEC;

    // server
    public static ModConfigSpec.ConfigValue<String> JUTSU_BLOCK_DAMAGE;
    public static ModConfigSpec.ConfigValue<String> CINEMATIC_MAX_MODE;
    public static ModConfigSpec.DoubleValue PVP_MAX_SHARE;

    // client
    public static ModConfigSpec.ConfigValue<String> CINEMATIC_MODE;
    public static ModConfigSpec.BooleanValue REDUCED_FLASHING;
    public static ModConfigSpec.BooleanValue KANJI_TITLES;
    public static ModConfigSpec.DoubleValue SCREEN_SHAKE_SCALE;
    public static ModConfigSpec.BooleanValue CUSTOM_VILLAGES;
    public static ModConfigSpec.BooleanValue EYE_DROPS;
    public static ModConfigSpec.BooleanValue SHOW_GOAL, SHOW_HINTS;
    public static ModConfigSpec.DoubleValue HUNGER_RATE;
    public static ModConfigSpec.ConfigValue<String> EFFECTS_QUALITY;
    public static ModConfigSpec.BooleanValue DAMAGE_NUMBERS;
    public static ModConfigSpec.BooleanValue FIRST_PERSON_SIGNS;

    private static final List<String> OFF_TEMP_PERM = Arrays.asList("off", "temporary", "permanent");
    private static final List<String> CINE = Arrays.asList("full", "short", "off");

    static {
        ModConfigSpec.Builder s = new ModConfigSpec.Builder();
        JUTSU_BLOCK_DAMAGE = s.comment("What big jutsu do to terrain: off (no blocks change), temporary (blocks grow back), permanent.")
                .defineInList("jutsu_block_damage", "temporary", OFF_TEMP_PERM);
        CINEMATIC_MAX_MODE = s.comment("Server cap on jutsu cinematics: full | short | off").defineInList("cinematic_max_mode", "full", CINE);
        CUSTOM_VILLAGES = s.comment("Build the mod's own Hidden Leaf, Sand, Mist, Cloud and Stone villages. Off: shinobi live in ordinary Minecraft villages.")
                .define("custom_villages", false);
        HUNGER_RATE = s.comment("How fast hunger drains, as a share of vanilla (1.0 = vanilla, 0.3 = a full bar lasts over three times as long).")
                .defineInRange("hunger_rate", 0.3, 0.0, 1.0);
        EYE_DROPS = s.comment("Players drop a preserved eye when killed by another player: their clan dojutsu (Mythic eyes excluded), every transplanted eye, and a Mangekyo if awakened. Off: only shinobi NPCs drop eyes.")
                .define("eye_drops", true);
        PVP_MAX_SHARE = s.comment("Most of a player's max health one jutsu hit can take in PvP.")
                .defineInRange("pvp_max_share", 0.4, 0.05, 1.0);
        SERVER_SPEC = s.build();

        ModConfigSpec.Builder c = new ModConfigSpec.Builder();
        CINEMATIC_MODE = c.comment("Jutsu cinematics on your screen: full | short | off").defineInList("cinematic_mode", "full", CINE);
        REDUCED_FLASHING = c.comment("Removes invert and white frames, halves color split.").define("reduced_flashing", false);
        KANJI_TITLES = c.comment("Show the kanji title card on big jutsu.").define("kanji_titles", true);
        SCREEN_SHAKE_SCALE = c.defineInRange("screen_shake_scale", 1.0, 0.0, 1.5);
        DAMAGE_NUMBERS = c.comment("Show element-colored damage numbers on your jutsu hits.").define("damage_numbers", true);
        EFFECTS_QUALITY = c.comment("Jutsu effects: low (fewest blocks, short view range), medium, high (every block, far range).")
                .defineInList("effects_quality", "medium", java.util.Arrays.asList("low", "medium", "high"));
        FIRST_PERSON_SIGNS = c.comment("Draw your own hand signs in first person.").define("first_person_signs", true);
        SHOW_GOAL = c.comment("Show the 'Next' goal line at the top left of the screen.").define("show_goal", true);
        SHOW_HINTS = c.comment("Show guide pop-ups the first time something new opens up.").define("show_hints", true);
        CLIENT_SPEC = c.build();
    }

    /** 0 low, 1 medium, 2 high. */
    public static int fxQuality() {
        if (!CLIENT_SPEC.isLoaded()) return 1;
        return switch (EFFECTS_QUALITY.get()) { case "low" -> 0; case "high" -> 2; default -> 1; };
    }

    public static boolean customVillages() {
        return SERVER_SPEC.isLoaded() && CUSTOM_VILLAGES.get();
    }

    public static float hungerRate() {
        return SERVER_SPEC.isLoaded() ? HUNGER_RATE.get().floatValue() : 0.3f;
    }

    public static boolean showGoal() { return !CLIENT_SPEC.isLoaded() || SHOW_GOAL.get(); }

    public static boolean showHints() { return !CLIENT_SPEC.isLoaded() || SHOW_HINTS.get(); }

    public static boolean eyeDrops() {
        return !SERVER_SPEC.isLoaded() || EYE_DROPS.get();
    }

    public static float pvpMaxShare() {
        return SERVER_SPEC.isLoaded() ? PVP_MAX_SHARE.get().floatValue() : 0.4f;
    }
}
