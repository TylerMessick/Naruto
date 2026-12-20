package com.tylermessick.shinobipath.move.jutsu;

import com.tylermessick.shinobipath.net.S2CFxSpawn;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** Camera feedback: a screen shake felt by players within {@code reach} blocks, strongest at the centre. */
public final class Feel {
    private Feel() {}

    public static void shake(ServerLevel level, Vec3 at, float amount, float reach) {
        PacketDistributor.sendToPlayersNear(level, null, at.x, at.y, at.z, reach + 8,
                new S2CFxSpawn("shake", -1, -1, at.x, at.y, at.z, amount, reach, 0));
    }
}
