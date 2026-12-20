package com.tylermessick.shinobipath.village;

import java.util.Locale;

/**
 * Who an NPC is. Town roles run a service when you talk to them; foe roles fight. Skins: textures/entity/npc/&lt;id&gt;_&lt;n&gt;.png.
 * All characters here are original designs.
 */
public enum Role {
    VILLAGER(false, 3), SENSEI(false, 1), SHOP(false, 1), RAMEN(false, 1), CLERK(false, 1), PROCTOR(false, 1),
    BANDIT(true, 2), ROGUE(true, 2), SPAR(true, 1), SWORDSMAN(true, 1), MIRROR(true, 1), EXAMINEE(true, 3), AMBUSHER(true, 1);

    public final boolean foe;
    public final int skins;

    Role(boolean foe, int skins) {
        this.foe = foe;
        this.skins = skins;
    }

    public String id() { return name().toLowerCase(Locale.ROOT); }

    public String langKey() { return "npc.shinobipath." + id(); }

    public boolean boss() { return this == SWORDSMAN || this == MIRROR || this == AMBUSHER; }

    public static Role byId(String s) {
        for (Role r : values()) if (r.id().equals(s)) return r;
        return VILLAGER;
    }
}
