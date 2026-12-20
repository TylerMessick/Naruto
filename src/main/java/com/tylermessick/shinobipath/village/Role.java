package com.tylermessick.shinobipath.village;

import java.util.Locale;

/**
 * Who an NPC is. Town roles run a service when you talk to them; foe roles fight. Skins: textures/entity/npc/&lt;id&gt;_&lt;n&gt;.png.
 * All characters here are original designs.
 */
public enum Role {
    VILLAGER(false, 3), SENSEI(false, 1), SHOP(false, 1), RAMEN(false, 1), CLERK(false, 1), PROCTOR(false, 1),
    BANDIT(true, 2), ROGUE(true, 2), SPAR(true, 1), SWORDSMAN(true, 1), MIRROR(true, 1), EXAMINEE(true, 3), AMBUSHER(true, 1),
    SOUND(true, 2), PUPPETEER(true, 1), SOUND_ELITE(true, 2), SERPENT(true, 1), SAND_WARDEN(true, 1), BONE_WRAITH(true, 1), DEFECTOR(true, 1),
    SAND_SHINOBI(true, 2), BROKER(false, 1), KAZEKAGE_AIDE(false, 1),
    MIST_AIDE(false, 1), CLOUD_AIDE(false, 1), STONE_AIDE(false, 1), AWAKENED(true, 1),
    CLAY_ARTIST(true, 1), STITCHED(true, 1), ZEALOT(true, 1), CROW(true, 1), SHARK(true, 1), TOAD_ELDER(false, 1),
    SNAKE_SAGE(false, 1), SLUG_SAGE(false, 1), ARENA_MASTER(false, 1),
    VESSEL(true, 6), RAIN_LORD(true, 1), RAIN_SHINOBI(true, 2),
    DARK_SELF(true, 1), MASKED_MAN(true, 1), SPORE(true, 2),
    OLD_GHOST(true, 1), REANIMATED(true, 3), SENTINEL(true, 1),
    EMPRESS(true, 1), DREAM_ECHO(true, 3), HOLLOW_HEIR(true, 1), HOLLOW_ELDER(true, 1);

    public final boolean foe;
    public final int skins;

    Role(boolean foe, int skins) {
        this.foe = foe;
        this.skins = skins;
    }

    public String id() { return name().toLowerCase(Locale.ROOT); }

    public String langKey() { return "npc.shinobipath." + id(); }

    public boolean boss() { return this == SWORDSMAN || this == MIRROR || this == AMBUSHER || this == SERPENT || this == SAND_WARDEN || this == BONE_WRAITH || this == DEFECTOR || this == AWAKENED || akatsuki() || this == VESSEL || this == RAIN_LORD || this == MASKED_MAN || this == OLD_GHOST || this == SENTINEL || this == EMPRESS || this == HOLLOW_HEIR || this == HOLLOW_ELDER; }

    /** The 0.5 Akatsuki stand-ins (all original designs). */
    public boolean akatsuki() { return this == CLAY_ARTIST || this == STITCHED || this == ZEALOT || this == CROW || this == SHARK; }

    public static Role byId(String s) {
        for (Role r : values()) if (r.id().equals(s)) return r;
        return VILLAGER;
    }
}
