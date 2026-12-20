package com.tylermessick.shinobipath.invasion;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.Tags;

/**
 * The Mist archipelago's fog (GDD: Locations): on beaches and swamps, every morning and whenever it rains, a dense grey
 * fog rolls in. Inside it, shinobi more than a few blocks away lose their nameplates.
 */
public final class MistFog {
    private MistFog() {}

    public static boolean active(Level l) {
        long t = l.getDayTime() % 24000L;
        return l.isRaining() || t >= 22500 || t < 3500;
    }

    public static boolean in(Level l, BlockPos p) {
        if (l.dimension() != Level.OVERWORLD || !active(l)) return false;
        var b = l.getBiome(p);
        return b.is(Tags.Biomes.IS_BEACH) || b.is(Tags.Biomes.IS_SWAMP);
    }
}
