package com.tylermessick.shinobipath.invasion;

import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;

import java.util.List;
import java.util.function.Supplier;

/** The tailed beasts in play and what sets each apart: its body, its attacks, its colors. All designs are our own. */
public enum BeastKind {
    SHUKAKU("shukaku", 1, BossEvent.BossBarColor.YELLOW, List.of("sand_coffin", "drilling_air_bullet"), "drilling_air_bullet",
            "sand_slam", "sand_collapse", "sand_burst", () -> InvasionReg.SHUKAKU.get(), 900),
    GYUKI("gyuki", 8, BossEvent.BossBarColor.PURPLE, List.of("tentacle_grab", "tailed_beast_bomb"), "tailed_beast_bomb",
            "ink_slam", "ink_collapse", "ink_burst", () -> InvasionReg.GYUKI.get(), 1500),
    KURAMA("kurama", 9, BossEvent.BossBarColor.RED, List.of("tailed_beast_bomb", "fox_fire"), "tailed_beast_bomb",
            "chakra_slam", "chakra_collapse", "chakra_burst", () -> InvasionReg.KURAMA.get(), 1800);

    public final String id;
    public final int tails;
    public final BossEvent.BossBarColor bar;
    public final List<String> ranged;
    public final String riderJutsu, slamFx, collapseFx, burstFx;
    private final Supplier<EntityType<Bijuu>> type;
    public final int hp;

    BeastKind(String id, int tails, BossEvent.BossBarColor bar, List<String> ranged, String riderJutsu, String slamFx, String collapseFx,
              String burstFx, Supplier<EntityType<Bijuu>> type, int hp) {
        this.id = id; this.tails = tails; this.bar = bar; this.ranged = ranged; this.riderJutsu = riderJutsu;
        this.slamFx = slamFx; this.collapseFx = collapseFx; this.burstFx = burstFx; this.type = type; this.hp = hp;
    }

    public EntityType<Bijuu> type() { return type.get(); }

    public static BeastKind of(String id) {
        for (BeastKind k : values()) if (k.id.equals(id)) return k;
        return SHUKAKU;
    }

    public static BeastKind of(EntityType<?> t) {
        for (BeastKind k : values()) if (k.type() == t) return k;
        return SHUKAKU;
    }
}
