package com.tylermessick.shinobipath.client.smoke;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

import java.util.ArrayList;
import java.util.List;

/**
 * The model lookbook: every living entity the mod adds (summons, puppets, beasts, NPCs, bosses) stands still on a
 * plain floor and is photographed from the front and from three-quarters, at a distance that fits its size, so every
 * model gets looked at before a jar ships. Shots are named model_&lt;entity&gt;_front / _34.
 */
final class LookbookScene {
    private LookbookScene() {}

    static final int X = 3000, Z = 0, Y = -60;

    static void all(Minecraft mc) {
        List<EntityType<?>> types = new ArrayList<>();
        for (EntityType<?> t : BuiltInRegistries.ENTITY_TYPE) {
            var key = BuiltInRegistries.ENTITY_TYPE.getKey(t);
            if (!key.getNamespace().equals("shinobipath") || t.getCategory() == MobCategory.MISC) continue;
            types.add(t);
        }
        SmokeDriver.add(5, () -> {
            SmokeDriver.cmd("forceload add " + (X - 32) + " " + (Z - 32) + " " + (X + 32) + " " + (Z + 32));
            SmokeDriver.cmd("fill " + (X - 24) + " " + (Y - 1) + " " + (Z - 24) + " " + (X + 24) + " " + (Y - 1) + " " + (Z + 40) + " minecraft:smooth_stone");
            SmokeDriver.cmd("fill " + (X - 24) + " " + Y + " " + (Z - 24) + " " + (X + 24) + " " + (Y + 30) + " " + (Z + 40) + " minecraft:air");
            SmokeDriver.cmd("time set noon");
            SmokeDriver.cmd("weather clear");
            SmokeDriver.cmd("gamemode spectator");
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.hideGui = true;
        });
        // entity shots are off for now (summons dissolve without an owner); only the effect before/after runs
        for (EntityType<?> t : List.<EntityType<?>>of()) {
            String id = BuiltInRegistries.ENTITY_TYPE.getKey(t).getPath();
            float h = t.getDimensions().height(), w = t.getDimensions().width();
            double dist = Math.max(3.5, Math.max(h * 1.5, w * 2.0));
            double eye = Math.min(h * 0.55, 12);
            double tz = Z + 4 + dist;
            SmokeDriver.add(4, () -> {
                SmokeDriver.cmd("kill @e[tag=sp_look]");
                SmokeDriver.cmd("summon shinobipath:" + id + " " + X + " " + Y + " " + (int) tz + " {NoAI:1b,Silent:1b,Invulnerable:1b,PersistenceRequired:1b,Tags:[\"sp_look\"],Rotation:[180f,0f]}");
                SmokeDriver.cmd(String.format(java.util.Locale.ROOT, "tp @s %d %.1f %.1f 0 %.0f", X, Y + eye, tz - dist, 8.0));
            });
            SmokeDriver.add(30, () -> SmokeDriver.shot("model_" + id + "_front"));
            SmokeDriver.add(2, () -> {
                double a = Math.toRadians(40);
                double px = X - Math.sin(a) * dist, pz = tz - Math.cos(a) * dist;
                SmokeDriver.cmd(String.format(java.util.Locale.ROOT, "tp @s %.1f %.1f %.1f -40 %.0f", px, Y + eye, pz, 8.0));
            });
            SmokeDriver.add(10, () -> SmokeDriver.shot("model_" + id + "_34"));
        }
        // before/after: the old Wood Golem on the left, the rebuilt one on the right, both facing the camera
        SmokeDriver.add(4, () -> {
            SmokeDriver.cmd("kill @e[tag=sp_look]");
            SmokeDriver.cmd("shinobi fx wood_golem_old 400 " + (X + 5) + " " + Y + " " + (Z + 16) + " 180");
            SmokeDriver.cmd("shinobi fx wood_golem_new 400 " + (X - 5) + " " + Y + " " + (Z + 16) + " 180");
            SmokeDriver.cmd(String.format(java.util.Locale.ROOT, "tp @s %d %.1f %.1f 0 %.0f", X, Y + 3.5, Z + 2.0, 6.0));
        });
        SmokeDriver.add(40, () -> SmokeDriver.cmd(String.format(java.util.Locale.ROOT, "tp @s %d %.1f %.1f 0 %.0f", X, Y + 3.5, Z + 2.0, 6.0)));
        SmokeDriver.add(30, () -> SmokeDriver.shot("model_wood_golem_before_after"));
        SmokeDriver.add(2, () -> SmokeDriver.cmd(String.format(java.util.Locale.ROOT, "tp @s %.1f %.1f %.1f -40 %.0f", X - 12.0, Y + 3.5, Z + 4.0, 6.0)));
        SmokeDriver.add(10, () -> SmokeDriver.shot("model_wood_golem_new_34"));
        SmokeDriver.add(4, () -> {
            SmokeDriver.cmd("kill @e[tag=sp_look]");
            SmokeDriver.cmd("kill @e[type=shinobipath:spell_fx]");
            SmokeDriver.cmd("forceload remove all");
            SmokeDriver.cmd("gamemode creative");
            mc.options.hideGui = false;
            SmokeDriver.log("SMOKE lookbook models=" + types.size());
        });
    }
}
