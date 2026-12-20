package com.tylermessick.shinobipath.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.List;

/**
 * data/shinobipath/shinobipath/rare_ability/&lt;id&gt;.json (GDD: Rare abilities). {@code stages}: one entry per
 * awakening stage, each the jutsu ids it adds to the Rare bar and the rank it needs. {@code weight} is the roll weight;
 * only abilities in this build can be rolled.
 */
public record RareDef(String id, String tier, int weight, String version, Palette palette, List<Stage> stages) {
    public record Stage(String rank, List<String> jutsu) {
        public static final Codec<Stage> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("rank").forGetter(Stage::rank),
                Codec.STRING.listOf().fieldOf("jutsu").forGetter(Stage::jutsu)
        ).apply(i, Stage::new));
    }

    public static final Codec<RareDef> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("id").forGetter(RareDef::id),
            Codec.STRING.fieldOf("tier").forGetter(RareDef::tier),
            Codec.INT.fieldOf("weight").forGetter(RareDef::weight),
            Codec.STRING.optionalFieldOf("version", "0.1").forGetter(RareDef::version),
            Palette.CODEC.fieldOf("palette").forGetter(RareDef::palette),
            Stage.CODEC.listOf().fieldOf("stages").forGetter(RareDef::stages)
    ).apply(i, RareDef::new));

    public String langKey() {
        return "rare.shinobipath." + id;
    }
}
