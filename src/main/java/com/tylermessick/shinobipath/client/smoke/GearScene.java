package com.tylermessick.shinobipath.client.smoke;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;

/** Gear shots for the smoke scene: a shinobi outfit on stands, a kunai and shuriken in flight, a tag going off, a smoke bomb. */
final class GearScene {
    private GearScene() {}

    private static String stand(double x, double z, String head, String chest, String legs, String feet, String main, String off) {
        return "summon armor_stand " + x + " -60 " + z + " {ShowArms:1b,NoBasePlate:1b,Rotation:[180f,0f],ArmorItems:["
                + it(feet) + "," + it(legs) + "," + it(chest) + "," + it(head) + "],HandItems:[" + it(main) + "," + it(off) + "]}";
    }

    private static String it(String id) {
        return id == null ? "{}" : "{id:\"shinobipath:" + id + "\",count:1}";
    }

    static void all(Minecraft mc) {
        SmokeDriver.add(5, () -> {
            SmokeDriver.cmd("kill @e[type=!player]");
            SmokeDriver.cmd("weather clear");
            SmokeDriver.cmd("time set noon");
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            SmokeDriver.cmd("tp @s 0 -60 0 0 10");
            SmokeDriver.cmd(stand(-1.2, 3.5, "leaf_headband", "chunin_vest", "shinobi_pants", "shinobi_sandals", "katana", "kunai"));
            SmokeDriver.cmd(stand(1.2, 3.5, "leaf_headband", "jonin_vest", "shinobi_pants", "shinobi_sandals", "kunai", "explosive_tag"));
            SmokeDriver.cmd("setblock 0 -60 5 shinobipath:ninja_workbench");
        });
        SmokeDriver.add(25, () -> SmokeDriver.shot("90_gear_outfits"));
        // thrown kunai and shuriken in flight past the camera
        SmokeDriver.add(4, () -> {
            SmokeDriver.cmd("kill @e[type=armor_stand]");
            SmokeDriver.cmd("setblock 0 -60 5 air");
            SmokeDriver.cmd("fill -3 -61 9 3 -56 9 stone_bricks");
            SmokeDriver.cmd("summon shinobipath:thrown_kunai -0.6 -58.6 1.2 {Motion:[0.0,0.02,1.2d],pickup:0b}");
            SmokeDriver.cmd("summon shinobipath:thrown_shuriken 0.7 -58.4 1.2 {Motion:[0.0,0.02,1.2d],pickup:0b}");
        });
        SmokeDriver.add(3, () -> SmokeDriver.shot("91_gear_thrown"));
        SmokeDriver.add(20, () -> SmokeDriver.shot("92_gear_stuck"));
        // a tag on the wall, then one with a short fuse going off
        SmokeDriver.add(2, () -> SmokeDriver.cmd("summon shinobipath:explosive_tag 0.0 -58.5 8.97 {Face:2,Fuse:-1}"));
        SmokeDriver.add(6, () -> SmokeDriver.shot("93_gear_tag"));
        SmokeDriver.add(2, () -> SmokeDriver.cmd("summon shinobipath:explosive_tag 1.4 -59.4 8.97 {Face:2,Fuse:14}"));
        SmokeDriver.add(16, () -> SmokeDriver.shot("94_gear_tag_blast"));
        // smoke bomb dropped in front of the camera
        SmokeDriver.add(30, () -> {
            SmokeDriver.cmd("kill @e[type=!player]");
            SmokeDriver.cmd("summon shinobipath:smoke_bomb 0 -58.2 4 {Motion:[0.0,-0.4,0.0]}");
        });
        SmokeDriver.add(8, () -> SmokeDriver.shot("95_gear_smoke_pop"));
        SmokeDriver.add(30, () -> SmokeDriver.shot("96_gear_smoke_cloud"));
        SmokeDriver.add(90, () -> SmokeDriver.shot("97_gear_smoke_thin"));
    }
}
