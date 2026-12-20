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
            "chakra_slam", "chakra_collapse", "chakra_burst", () -> InvasionReg.KURAMA.get(), 1800),
    MATATABI("matatabi", 2, BossEvent.BossBarColor.BLUE, List.of("cat_claws", "will_o_wisp", "tailed_beast_bomb"), "will_o_wisp",
            "blue_slam", "blue_collapse", "blue_burst", () -> InvasionReg.MATATABI.get(), 1000),
    ISOBU("isobu", 3, BossEvent.BossBarColor.GREEN, List.of("coral_spikes", "tailed_beast_bomb"), "coral_spikes",
            "coral_slam", "coral_collapse", "coral_burst", () -> InvasionReg.ISOBU.get(), 1300),
    SON_GOKU("son_goku", 4, BossEvent.BossBarColor.RED, List.of("magma_fist", "lava_spit", "tailed_beast_bomb"), "lava_spit",
            "magma_slam", "magma_collapse", "magma_burst", () -> InvasionReg.SON_GOKU.get(), 1350),
    KOKUO("kokuo", 5, BossEvent.BossBarColor.WHITE, List.of("steam_ram", "tailed_beast_bomb"), "steam_ram",
            "steam_slam", "steam_collapse", "steam_burst", () -> InvasionReg.KOKUO.get(), 1350),
    SAIKEN("saiken", 6, BossEvent.BossBarColor.GREEN, List.of("acid_bubbles", "tailed_beast_bomb"), "acid_bubbles",
            "slime_slam", "slime_collapse", "slime_burst", () -> InvasionReg.SAIKEN.get(), 1400),
    CHOMEI("chomei", 7, BossEvent.BossBarColor.GREEN, List.of("scale_powder", "wing_gust", "tailed_beast_bomb"), "wing_gust",
            "scale_slam", "scale_collapse", "scale_burst", () -> InvasionReg.CHOMEI.get(), 1450),
    TEN_TAILS("ten_tails", 10, BossEvent.BossBarColor.PURPLE, List.of("tailed_beast_bomb", "wood_dragon", "tailed_beast_bomb"), "tailed_beast_bomb",
            "ten_slam", "ten_collapse", "ten_burst", () -> InvasionReg.TEN_TAILS.get(), 6000);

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
