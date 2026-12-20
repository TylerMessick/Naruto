package com.tylermessick.shinobipath.client.compat;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.net.S2CWaypoint;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.neoforged.fml.ModList;

import java.util.HashSet;
import java.util.Set;

/**
 * Map markers for Xaero's Minimap (optional): villages, mission targets and boss lairs arrive as Xaero's own shared
 * waypoint line, so its chat shows an Add button that puts the marker on the minimap and the world map. Each place is
 * offered once per session. Without Xaero nothing is shown.
 */
public final class MapMarkers {
    private MapMarkers() {}

    private static final Set<String> OFFERED = new HashSet<>();

    public static boolean xaero() { return ModList.get().isLoaded("xaerominimap") || ModList.get().isLoaded("xaerominimapfair"); }

    public static void add(S2CWaypoint w) {
        Minecraft mc = Minecraft.getInstance();
        if (!xaero() || mc.player == null || mc.getConnection() == null) return;
        String key = w.name() + "@" + w.x() + "," + w.z();
        if (!OFFERED.add(key)) return;
        String dim = mc.level == null ? "overworld" : mc.level.dimension().location().getPath().replace('/', '_');
        String line = "xaero-waypoint:" + clean(w.name()) + ":" + clean(w.initials()) + ":" + w.x() + ":" + w.y() + ":" + w.z() + ":"
                + w.color() + ":false:0:Internal-" + dim + "-waypoints";
        try {
            // through the normal incoming-chat path, where Xaero looks for shared waypoints
            mc.getConnection().handleSystemChat(new ClientboundSystemChatPacket(Component.literal(line), false));
        } catch (Throwable t) {
            ShinobiPath.LOG.warn("Map marker not offered: {}", t.toString());
        }
    }

    public static void clear() { OFFERED.clear(); }

    private static String clean(String s) {
        String c = s.replace(':', ' ').replace('§', ' ').trim();
        return c.isEmpty() ? "?" : c;
    }
}
