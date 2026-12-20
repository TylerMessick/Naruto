package com.tylermessick.shinobipath.client.smoke;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

/**
 * Play-through in a regular Minecraft village: a plains village is placed, the mod must turn it into a shinobi village on
 * its own, and then the people, the Leaf stand-in, registering, a mission, a rank exam, a summon and a boss fight are
 * checked there with test mode on. Anything wrong is logged as SMOKE FAIL.
 */
final class VanillaScene {
    private VanillaScene() {}

    static final int X = 900, Z = 900;
    static final BlockPos AT = new BlockPos(X, -60, Z);
    static final List<String> FAILS = new ArrayList<>();

    private static ServerPlayer me(Minecraft mc) {
        var s = mc.getSingleplayerServer();
        return s == null || mc.player == null ? null : s.getPlayerList().getPlayer(mc.player.getUUID());
    }

    /** Runs on the server thread and waits for it. */
    private static void onServer(Minecraft mc, java.util.function.Consumer<ServerPlayer> act) {
        var s = mc.getSingleplayerServer();
        if (s == null) { FAILS.add("no integrated server"); return; }
        try {
            s.submit(() -> {
                ServerPlayer p = me(mc);
                if (p == null) FAILS.add("no server player");
                else act.accept(p);
            }).get(10, java.util.concurrent.TimeUnit.SECONDS);
        } catch (Exception e) {
            FAILS.add("server step threw " + e);
        }
    }

    static void all(Minecraft mc) {
        SmokeDriver.add(4, () -> {
            SmokeDriver.cmd("kill @e[type=!player]");
            SmokeDriver.cmd("gamemode creative");
            SmokeDriver.cmd("tp @s " + X + " -58 " + Z + " 0 10");
            // /place needs every chunk under the village loaded: keep them loaded for the play-through
            SmokeDriver.cmd("forceload add " + (X - 80) + " " + (Z - 80) + " " + (X + 80) + " " + (Z + 80));
        });
        SmokeDriver.add(120, () -> onServer(mc, p -> {
            String r;
            try {
                r = Integer.toString(p.server.getCommands().getDispatcher().execute("place structure minecraft:village_plains " + X + " -60 " + Z,
                        p.createCommandSourceStack().withPermission(4).withSuppressedOutput()));
            } catch (Exception e) {
                r = e.getMessage();
            }
            SmokeDriver.log("SMOKE vanilla village placed result=" + r);
        }));
        SmokeDriver.add(20, () -> SmokeDriver.cmd("tp @s " + X + " -50 " + (Z - 30) + " 0 20"));
        boolean[] ok = {false};
        SmokeDriver.await(() -> {
            boolean[] r = {false};
            onServer(mc, p -> r[0] = com.tylermessick.shinobipath.village.SmokeChecks.settled(p, AT));
            return r[0];
        }, 1200, () -> ok[0] = true, () -> onServer(mc, p -> SmokeDriver.log("SMOKE FAIL vanilla village never settled: "
                + com.tylermessick.shinobipath.village.SmokeChecks.why(p, AT))));
        SmokeDriver.add(60, () -> SmokeDriver.shot("97_vanilla_village"));
        SmokeDriver.add(4, () -> {
            if (!ok[0]) return;
            onServer(mc, p -> FAILS.addAll(com.tylermessick.shinobipath.village.SmokeChecks.village(p, AT)));
            // every NPC's screen fits its packet, as is and in test mode
            onServer(mc, p -> FAILS.addAll(com.tylermessick.shinobipath.village.SmokeChecks.screens(p)));
            // eye transplants: bar, cost, cap
            onServer(mc, p -> FAILS.addAll(com.tylermessick.shinobipath.village.SmokeChecks.eyes(p)));
            onServer(mc, com.tylermessick.shinobipath.village.SmokeChecks::compatPrepare);
            SmokeDriver.cmd("squad"); // the player command is registered (prints how to start a squad)
        });
        SmokeDriver.add(60, () -> {
            if (!ok[0]) return;
            // Curios slots and Sophisticated Backpacks, when loaded
            onServer(mc, p -> {
                List<String> notes = new java.util.ArrayList<>();
                FAILS.addAll(com.tylermessick.shinobipath.village.SmokeChecks.compat(p, notes));
                for (String n : notes) SmokeDriver.log("SMOKE compat: " + n);
            });
        });
        // a summon and a boss fight beside the village, with test mode on (creative)
        SmokeDriver.add(10, () -> {
            SmokeDriver.cmd("shinobi contract toad");
            SmokeDriver.cmd("shinobi cast summoning");
        });
        SmokeDriver.add(60, () -> SmokeDriver.shot("97_vanilla_summon"));
        SmokeDriver.add(4, () -> onServer(mc, p -> com.tylermessick.shinobipath.village.SmokeChecks.boss(p, AT.offset(0, 0, -30))));
        SmokeDriver.add(160, () -> SmokeDriver.shot("97_vanilla_boss"));
        SmokeDriver.add(4, () -> {
            SmokeDriver.cmd("kill @e[tag=sp_smoke]");
            SmokeDriver.cmd("kill @e[type=shinobipath:toad_summon]");
            SmokeDriver.cmd("kill @e[type=shinobipath:giant_toad]");
            SmokeDriver.cmd("forceload remove all");
            for (String f : FAILS) SmokeDriver.log("SMOKE FAIL vanilla village: " + f);
            SmokeDriver.log("SMOKE vanilla village checks done, problems=" + FAILS.size());
        });
    }
}
