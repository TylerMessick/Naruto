package com.tylermessick.shinobipath.invasion;

import com.tylermessick.shinobipath.village.ArcMissions;
import com.tylermessick.shinobipath.village.NinjaFoe;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;

/** Hooks from the 0.3 foes into the arc missions (kept in the village package with the rest of the mission desk). */
public final class InvasionArc {
    private InvasionArc() {}

    static void bossDown(ServerLevel sl, NinjaFoe f) { ArcMissions.bossDown(sl, f); }

    static void foeDown(ServerLevel sl, NinjaFoe f, DamageSource src) { ArcMissions.foeDown(sl, f, src); }
}
