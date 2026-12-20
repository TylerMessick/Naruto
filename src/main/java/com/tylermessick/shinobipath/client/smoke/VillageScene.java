package com.tylermessick.shinobipath.client.smoke;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;

/** Smoke shots of the Hidden Leaf (placed by command on the flat test world), its people, and the foes. */
final class VillageScene {
    private VillageScene() {}

    // village origin when placed from 300 -60 300; markers from data/shinobipath/shinobipath/leaf_site.json
    static final int OX = 300, OY = -60, OZ = 300;

    private static String town(String role, int skin, double x, double z) {
        return "summon shinobipath:leaf_villager " + x + " -60 " + z + " {Role:\"" + role + "\",Skin:" + skin + ",NoAI:1b,Rotation:[0f,0f]}";
    }

    private static String foe(String role, int skin, double x, double z) {
        return "summon shinobipath:shinobi " + x + " -60 " + z + " {Role:\"" + role + "\",Skin:" + skin + ",Tier:1,NoAI:1b,PersistenceRequired:1b,Rotation:[0f,0f]}";
    }

    static void all(Minecraft mc) {
        // a line-up of everyone, away from the village
        SmokeDriver.add(5, () -> {
            SmokeDriver.cmd("kill @e[type=!player]");
            // the aerial shots drop the camera from high up: creative, so the fall doesn't end the scene
            SmokeDriver.cmd("gamemode creative");
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            SmokeDriver.cmd("tp @s 200 -60 196 0 5");
            String[][] t = {{"sensei", "0"}, {"shop", "0"}, {"ramen", "0"}, {"clerk", "0"}, {"proctor", "0"}, {"villager", "0"}, {"villager", "1"}, {"villager", "2"}};
            for (int i = 0; i < t.length; i++) SmokeDriver.cmd(town(t[i][0], Integer.parseInt(t[i][1]), 193.5 + i * 2, 202.5));
        });
        SmokeDriver.add(40, () -> SmokeDriver.shot("98_people"));
        SmokeDriver.add(4, () -> {
            SmokeDriver.cmd("kill @e[type=shinobipath:leaf_villager]");
            String[][] f = {{"bandit", "0"}, {"bandit", "1"}, {"rogue", "0"}, {"rogue", "1"}, {"spar", "0"}, {"swordsman", "0"}, {"mirror", "0"}};
            for (int i = 0; i < f.length; i++) SmokeDriver.cmd(foe(f[i][0], Integer.parseInt(f[i][1]), 194.5 + i * 2, 202.5));
        });
        SmokeDriver.add(40, () -> SmokeDriver.shot("98_foes"));
        // the village itself
        SmokeDriver.add(4, () -> {
            SmokeDriver.cmd("kill @e[type=!player]");
            SmokeDriver.cmd("tp @s " + OX + " " + OY + " " + OZ);
        });
        SmokeDriver.add(20, () -> SmokeDriver.cmd("shinobi village place"));
        SmokeDriver.add(60, () -> SmokeDriver.cmd("tp @s " + (OX + 56) + " " + (OY + 7) + " " + (OZ + 128) + " 180 12"));
        SmokeDriver.add(140, () -> SmokeDriver.shot("99_leaf_gate"));
        SmokeDriver.add(4, () -> SmokeDriver.cmd("tp @s " + (OX + 56) + " " + (OY + 40) + " " + (OZ + 150) + " 180 30"));
        SmokeDriver.add(120, () -> SmokeDriver.shot("99_leaf_aerial"));
        SmokeDriver.add(4, () -> SmokeDriver.cmd("tp @s " + (OX + 56) + " " + (OY + 1) + " " + (OZ + 48) + " 180 -12"));
        SmokeDriver.add(80, () -> SmokeDriver.shot("99_leaf_tower"));
        SmokeDriver.add(4, () -> SmokeDriver.cmd("tp @s " + (OX + 56) + " " + OY + " " + (OZ + 67) + " 90 8"));
        SmokeDriver.add(60, () -> SmokeDriver.shot("99_leaf_ramen"));
        SmokeDriver.add(4, () -> SmokeDriver.cmd("tp @s " + (OX + 21) + " " + OY + " " + (OZ + 52) + " 180 5"));
        SmokeDriver.add(60, () -> SmokeDriver.shot("99_leaf_academy"));
        SmokeDriver.add(4, () -> SmokeDriver.cmd("tp @s " + (OX + 54) + " " + (OY + 1) + " " + (OZ + 56) + " 270 10"));
        SmokeDriver.add(60, () -> SmokeDriver.shot("99_leaf_shop"));
    }
}
