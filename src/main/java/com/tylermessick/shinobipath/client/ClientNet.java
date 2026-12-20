package com.tylermessick.shinobipath.client;

import com.tylermessick.shinobipath.client.cinematic.CinematicDirector;
import com.tylermessick.shinobipath.client.fx.ClientFx;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.ShinobiData;
import com.tylermessick.shinobipath.net.S2CCinematicEnd;
import com.tylermessick.shinobipath.net.S2CCinematicStart;
import com.tylermessick.shinobipath.net.S2CFxSpawn;
import com.tylermessick.shinobipath.net.ShinobiSync;
import net.minecraft.client.Minecraft;

/** Client side of the payloads. Only ever loaded on the client. */
public final class ClientNet {
    private ClientNet() {}

    public static float maxChakra;
    public static long serverTimeAtSync;

    public static void onSync(ShinobiSync p) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        ShinobiData d = mc.player.getData(ModAttachments.SHINOBI);
        boolean mode = d.ninjaMode;
        d.deserializeNBT(mc.player.registryAccess(), p.data());
        d.ninjaMode = mode; // the client owns Ninja Mode; the server copy only follows it
        maxChakra = p.maxChakra();
        serverTimeAtSync = p.serverTime();
    }

    public static void onChakra(com.tylermessick.shinobipath.net.S2CChakra p) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        mc.player.getData(ModAttachments.SHINOBI).chakra = p.chakra();
        maxChakra = p.max();
    }

    public static void onFx(S2CFxSpawn p) {
        ClientFx.spawn(p);
    }

    public static void onCinematicStart(S2CCinematicStart p) {
        CinematicDirector.start(p);
    }

    public static void onCinematicEnd(S2CCinematicEnd p) {
        CinematicDirector.end(p);
    }

    public static void clear() {
        maxChakra = 0;
    }
}
