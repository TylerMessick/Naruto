package com.tylermessick.shinobipath.data;

import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.tylermessick.shinobipath.core.Element;
import com.tylermessick.shinobipath.core.Rank;
import net.minecraft.util.ExtraCodecs;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * data/shinobipath/shinobipath/jutsu/&lt;id&gt;.json (GDD: Jutsu definition). Balance numbers live here, so tuning never
 * needs a recompile. {@code category}: an element key (fire, wind, lightning, water, earth), "none" (non-elemental),
 * "rare" (a rare ability's move, cast from the Rare bar) or "taijutsu".
 * {@code input}: instant, charge, channel, placed or toggle.
 */
public record JutsuDef(String id, String category, String rank, String version, Requires requires, SignSpec signSpec,
                       String input, int chargeT, Cost cost, int cooldownT, String executor,
                       Map<String, JsonElement> params, List<String> tags, Look look, Pvp pvp) {

    /** signs (canon sequence), sign time at Novice and at Master (ticks), the mastery tier at which it needs no signs. */
    public record SignSpec(List<String> signs, int signNovice, int signMaster, int signlessTier) {
        public static final MapCodec<SignSpec> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.STRING.listOf().optionalFieldOf("signs", List.of()).forGetter(SignSpec::signs),
                Codec.INT.optionalFieldOf("sign_novice_t", 24).forGetter(SignSpec::signNovice),
                Codec.INT.optionalFieldOf("sign_master_t", 6).forGetter(SignSpec::signMaster),
                Codec.INT.optionalFieldOf("signless_tier", 9).forGetter(SignSpec::signlessTier)
        ).apply(i, SignSpec::new));
    }

    /** anim, vfx and sounds (flat fields in the JSON). */
    public record Look(Anim anim, String vfx, Sounds sounds) {
        public static final MapCodec<Look> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Anim.CODEC.fieldOf("anim").forGetter(Look::anim),
                Codec.STRING.optionalFieldOf("vfx", "").forGetter(Look::vfx),
                Sounds.CODEC.optionalFieldOf("sounds", new Sounds("", "", "")).forGetter(Look::sounds)
        ).apply(i, Look::new));
    }

    public List<String> signs() { return signSpec.signs(); }
    public int signNovice() { return signSpec.signNovice(); }
    public int signMaster() { return signSpec.signMaster(); }
    public int signlessTier() { return signSpec.signlessTier(); }
    public Anim anim() { return look.anim(); }
    public String vfx() { return look.vfx(); }
    public Sounds sounds() { return look.sounds(); }

    public record Requires(int control, Map<String, Integer> masteryTier, Optional<String> rare, int rareStage, int ninjutsu) {
        public static final Requires NONE = new Requires(0, Map.of(), Optional.empty(), 0, 0);
        public static final Codec<Requires> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.optionalFieldOf("control", 0).forGetter(Requires::control),
                Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("mastery_tier", Map.of()).forGetter(Requires::masteryTier),
                Codec.STRING.optionalFieldOf("rare").forGetter(Requires::rare),
                Codec.INT.optionalFieldOf("rare_stage", 0).forGetter(Requires::rareStage),
                Codec.INT.optionalFieldOf("ninjutsu", 0).forGetter(Requires::ninjutsu)
        ).apply(i, Requires::new));
    }

    /** chakra (one-off), chakra_per_s (channel, toggle) */
    public record Cost(float chakra, float chakraPerS) {
        public static final MapCodec<Cost> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.FLOAT.optionalFieldOf("chakra", 0f).forGetter(Cost::chakra),
                Codec.FLOAT.optionalFieldOf("chakra_per_s", 0f).forGetter(Cost::chakraPerS)
        ).apply(i, Cost::new));
    }

    /** cast: the Epic Fight clip played when the jutsu releases; hold: the loop for charge and channel holds. */
    public record Anim(String cast, Optional<String> hold) {
        public static final Codec<Anim> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("cast").forGetter(Anim::cast),
                Codec.STRING.optionalFieldOf("hold").forGetter(Anim::hold)
        ).apply(i, Anim::new));
    }

    public record Sounds(String cast, String travel, String impact) {
        public static final Codec<Sounds> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.optionalFieldOf("cast", "").forGetter(Sounds::cast),
                Codec.STRING.optionalFieldOf("travel", "").forGetter(Sounds::travel),
                Codec.STRING.optionalFieldOf("impact", "").forGetter(Sounds::impact)
        ).apply(i, Sounds::new));
    }

    /** PvP: damage multiplier, the longest crowd-control lock (ticks) on a player, and a PvP cooldown (0 = same). */
    public record Pvp(float damageMult, int ccCapT, int cooldownT) {
        public static final Pvp DEFAULT = new Pvp(0.6f, 40, 0);
        public static final Codec<Pvp> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.FLOAT.optionalFieldOf("damage_mult", 0.6f).forGetter(Pvp::damageMult),
                Codec.INT.optionalFieldOf("cc_cap_t", 40).forGetter(Pvp::ccCapT),
                Codec.INT.optionalFieldOf("cooldown_t", 0).forGetter(Pvp::cooldownT)
        ).apply(i, Pvp::new));
    }

    public Element element() {
        return Element.byName(category);
    }

    public boolean elemental() {
        return element().isBase();
    }

    public boolean isRare() {
        return "rare".equals(category);
    }

    public Rank rankReq() {
        return Rank.byName(rank);
    }

    public boolean isToggle() {
        return "toggle".equals(input);
    }

    public boolean isCharge() {
        return "charge".equals(input);
    }

    public boolean isChannel() {
        return "channel".equals(input);
    }

    public boolean isPlaced() {
        return "placed".equals(input);
    }

    /** Charge, channel and placed jutsu send a release when the key comes up. */
    public boolean holds() {
        return isCharge() || isChannel() || isPlaced();
    }

    public String langKey() {
        return "jutsu.shinobipath." + id;
    }

    public static final Codec<JutsuDef> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("id").forGetter(JutsuDef::id),
            Codec.STRING.fieldOf("category").forGetter(JutsuDef::category),
            Codec.STRING.fieldOf("rank").forGetter(JutsuDef::rank),
            Codec.STRING.optionalFieldOf("version", "0.1").forGetter(JutsuDef::version),
            Requires.CODEC.optionalFieldOf("requires", Requires.NONE).forGetter(JutsuDef::requires),
            SignSpec.MAP_CODEC.forGetter(JutsuDef::signSpec),
            Codec.STRING.fieldOf("input").forGetter(JutsuDef::input),
            Codec.INT.optionalFieldOf("charge_t", 0).forGetter(JutsuDef::chargeT),
            Cost.MAP_CODEC.forGetter(JutsuDef::cost),
            Codec.INT.fieldOf("cooldown_t").forGetter(JutsuDef::cooldownT),
            Codec.STRING.fieldOf("executor").forGetter(JutsuDef::executor),
            Codec.unboundedMap(Codec.STRING, ExtraCodecs.JSON).optionalFieldOf("params", Map.of()).forGetter(JutsuDef::params),
            Codec.STRING.listOf().optionalFieldOf("tags", List.of()).forGetter(JutsuDef::tags),
            Look.MAP_CODEC.forGetter(JutsuDef::look),
            Pvp.CODEC.optionalFieldOf("pvp", Pvp.DEFAULT).forGetter(JutsuDef::pvp)
    ).apply(i, JutsuDef::new));
}
