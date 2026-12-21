package com.tylermessick.shinobipath.client.smoke;

import com.tylermessick.shinobipath.data.JutsuDef;
import com.tylermessick.shinobipath.data.SpRegistries;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;

import java.util.Comparator;
import java.util.List;

/**
 * The jutsu part of the smoke scene: every jutsu cast at Novice and at Master in front of a training dummy, with a
 * screenshot at its impact frame, plus an angled cast onto a slope for jutsu that travel.
 */
final class SmokeScenes {
    private SmokeScenes() {}

    /** CI runs the scene in parallel parts: fire, wind, lightning, water, earth, other (non-elemental), world, or all. */
    static final String PART = System.getProperty("shinobipath.smoke.part", "all");

    static boolean inPart(JutsuDef j) {
        String c = j.category();
        boolean elem = java.util.Set.of("fire", "wind", "lightning", "water", "earth").contains(c);
        return switch (PART) {
            case "all" -> true;
            case "world" -> false;
            case "other" -> !elem && !c.equals("rare") && !c.equals("taijutsu");
            default -> PART.equals(c);
        };
    }

    static void all(Minecraft mc) {
        if ("world".equals(PART)) return;
        SmokeDriver.add(5, () -> {
            SmokeDriver.cmd("shinobi rank kage 10");
            for (String e : new String[]{"fire", "wind", "lightning", "water", "earth"}) SmokeDriver.cmd("shinobi element " + e);
            SmokeDriver.cmd("shinobi stat control 60");
            SmokeDriver.cmd("shinobi stat capacity 80");
            SmokeDriver.cmd("shinobi style strong_fist");
            SmokeDriver.cmd("shinobi contract toad");
            SmokeDriver.cmd("shinobi bijuu shukaku 2");
            SmokeDriver.cmd("shinobi cursemark 2");
            SmokeDriver.cmd("shinobi mangekyo amaterasu+tsukuyomi+susanoo+kagutsuchi+kamui+kotoamatsukami");
            SmokeDriver.cmd("shinobi echo swordsman");
            SmokeDriver.cmd("shinobi sage toad 100");
            SmokeDriver.cmd("shinobi sixpaths");
            SmokeDriver.cmd("shinobi karma");
            SmokeDriver.cmd("fill -20 -60 -20 20 -40 40 air");
            SmokeDriver.cmd("summon shinobipath:training_dummy 0 -60 9");
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        });
        List<JutsuDef> list = SpRegistries.jutsu(mc.level.registryAccess()).stream()
                .sorted(Comparator.comparing((JutsuDef j) -> JutsuScrollOrder.order(j.category())).thenComparing(JutsuDef::id)).toList();
        int n = 0;
        for (JutsuDef j : list) {
            n++;
            if (!inPart(j)) continue;
            String tag = String.format("%02d_%s", 10 + n, j.id());
            if (j.isRare()) j.requires().rare().ifPresent(r -> SmokeDriver.add(2, () -> SmokeDriver.cmd("shinobi rare " + r)));
            if (SmokeDriver.SHOTS && Boolean.getBoolean("shinobipath.smoke.novice")) cast(mc, j, tag + "_novice", 0);
            cast(mc, j, tag + "_master", 4);
        }
        SmokeDriver.add(5, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
    }

    static void cast(Minecraft mc, JutsuDef j, String name, int tier) {
        SmokeDriver.add(4, () -> {
            SmokeDriver.cmd("tp @s 0 -60 0 0 0");
            SmokeDriver.cmd("shinobi chakra");
            SmokeDriver.cmd("shinobi mastery " + j.id() + " " + tier);
            for (var req : j.requires().masteryTier().entrySet()) SmokeDriver.cmd("shinobi mastery " + req.getKey() + " " + req.getValue());
            SmokeDriver.cmd("kill @e[type=shinobipath:spell_fx]");
        });
        if (j.params().containsKey("needs_storm")) SmokeDriver.add(2, () -> SmokeDriver.cmd("weather thunder"));
        if (j.id().equals("reverse_lotus")) SmokeDriver.add(2, () -> SmokeDriver.cmd("shinobi cast eight_gates"));
        if (j.id().equals("morning_peacock")) SmokeDriver.add(2, () -> SmokeDriver.cmd("shinobi cast gates_4_6"));
        j.tags().stream().filter(t -> t.startsWith("bijuu_")).findFirst()
                .ifPresent(t -> SmokeDriver.add(2, () -> SmokeDriver.cmd("shinobi bijuu " + t.substring(6) + (j.tags().contains("bond_3") ? " 3" : " 2"))));
        String sageKind = j.tags().contains("sage_snake") ? "snake" : j.tags().contains("sage_slug") ? "slug" : "toad";
        // gathering starts from an empty bar: a full one would overflow and turn the tester to stone
        if (j.category().equals("sage")) SmokeDriver.add(2, () -> SmokeDriver.cmd("shinobi sage " + sageKind + (j.id().equals("gather_nature") ? " 0" : " 100")));
        // the gate it needs has its own mastery requirement (gates 4-6 for the seventh, the seventh for the eighth)
        if (j.id().equals("daytime_tiger")) { SmokeDriver.add(2, () -> SmokeDriver.cmd("shinobi mastery gates_4_6 2")); SmokeDriver.add(2, () -> SmokeDriver.cmd("shinobi cast gate_7")); }
        if (j.id().equals("night_guy")) SmokeDriver.add(2, () -> SmokeDriver.cmd("shinobi mastery gate_7 2"));
        if (j.id().equals("night_guy")) { SmokeDriver.add(2, () -> SmokeDriver.cmd("shinobi warclear")); SmokeDriver.add(2, () -> SmokeDriver.cmd("shinobi cast gate_8")); }
        if (j.id().equals("gate_8")) SmokeDriver.add(2, () -> SmokeDriver.cmd("shinobi warclear"));
        // the seal costs the caster's life: test it in creative, where the price isn't taken
        if (j.id().equals("reaper_seal")) SmokeDriver.add(2, () -> SmokeDriver.cmd("gamemode creative"));
        if (j.id().equals("flying_thunder_god")) SmokeDriver.add(2, () -> SmokeDriver.cmd("shinobi ftgmark"));
        if (j.id().equals("sage_rasengan")) SmokeDriver.add(2, () -> SmokeDriver.cmd("shinobi cast sage_mode"));
        if (j.tags().contains("six_paths") && !j.id().equals("six_paths_mode")) {
            SmokeDriver.add(2, () -> SmokeDriver.cmd("shinobi warclear"));
            SmokeDriver.add(2, () -> SmokeDriver.cmd("shinobi cast six_paths_mode"));
        }
        if (j.id().equals("six_paths_mode")) SmokeDriver.add(2, () -> SmokeDriver.cmd("shinobi warclear"));
        if (j.tags().contains("puppet")) SmokeDriver.add(2, () -> { SmokeDriver.cmd("shinobi mark path:puppet"); SmokeDriver.cmd("give @s shinobipath:battle_puppet_scroll"); });
        // the puppet jutsu that act through a puppet need one out first
        if (j.id().equals("iron_maiden") || j.id().equals("poison_mist_puppet")) SmokeDriver.add(30, () -> {
            if (!com.tylermessick.shinobipath.client.cast.CastClient.STARTED.contains("puppet_technique")) SmokeDriver.cmd("shinobi cast puppet_technique");
        });
        if (j.id().equals("iron_maiden") || j.id().equals("poison_mist_puppet")) SmokeDriver.add(40, () -> {});
        if (j.id().equals("impure_world")) SmokeDriver.add(2, () -> SmokeDriver.cmd("give @s shinobipath:soul_coffin 2"));
        if (j.id().equals("sharingan_copy")) SmokeDriver.add(2, () -> SmokeDriver.cmd("shinobi copy great_fireball"));
        SmokeDriver.add(2, () -> {
            com.tylermessick.shinobipath.client.spell.FxCanvas.perfReset();
            SmokeDriver.cmd("shinobi cast " + j.id());
        });
        // the previous jutsu may still be running: try again a little later until this one starts
        for (int k = 0; k < 10; k++) SmokeDriver.add(25, () -> {
            if (!com.tylermessick.shinobipath.client.cast.CastClient.STARTED.contains(j.id())) SmokeDriver.cmd("shinobi cast " + j.id());
        });
        // signs (Control 60 cuts sign time by 18%), then the cast clip up to its release frame
        int signs = j.signs().isEmpty() || tier >= j.signlessTier() ? 0 : Math.round((tier == 0 ? j.signNovice() : j.signMaster()) * 0.82f);
        var clip = com.tylermessick.shinobipath.anim.JjkAnimations.clip(j.anim().cast());
        int contact = clip == null ? 6 : clip.contact();
        int hold = j.holds() ? Math.max(20, j.chargeT()) : 0;
        // review shots: a fixed camera 12 blocks to the side, HUD hidden, three moments of the cast
        if (hold > 0) {
            SmokeDriver.add(signs + hold - 2, () -> sideCam(mc, true));
            SmokeDriver.add(2, () -> SmokeDriver.shot(name + "_s1"));
            SmokeDriver.add(1, () -> SmokeDriver.cmd("shinobi release"));
            SmokeDriver.add(contact + 6, () -> SmokeDriver.shot(name + "_s2"));
            SmokeDriver.add(18, () -> SmokeDriver.shot(name + "_s3"));
        } else {
            SmokeDriver.add(Math.max(1, signs + contact - 4), () -> sideCam(mc, true));
            SmokeDriver.add(4, () -> SmokeDriver.shot(name + "_s1"));
            SmokeDriver.add(12, () -> SmokeDriver.shot(name + "_s2"));
            SmokeDriver.add(22, () -> SmokeDriver.shot(name + "_s3"));
        }
        SmokeDriver.add(1, () -> sideCam(mc, false));
        // the effect's cost, measured over the cast: blocks drawn in its heaviest frame and frame times
        SmokeDriver.add(8, () -> SmokeDriver.log("SMOKE perf " + name + " " + com.tylermessick.shinobipath.client.spell.FxCanvas.perfLine()));
        if (j.isToggle()) SmokeDriver.add(4, () -> SmokeDriver.cmd("shinobi cast " + j.id()));
        if (j.id().equals("reverse_lotus")) SmokeDriver.add(4, () -> SmokeDriver.cmd("shinobi cast eight_gates"));
        if (j.id().equals("morning_peacock")) SmokeDriver.add(4, () -> SmokeDriver.cmd("shinobi cast gates_4_6"));
        if (j.id().equals("sage_rasengan")) SmokeDriver.add(4, () -> SmokeDriver.cmd("shinobi cast sage_mode"));
        if (j.id().equals("daytime_tiger")) SmokeDriver.add(4, () -> SmokeDriver.cmd("shinobi cast gate_7"));
        if (j.category().equals("sage") && !sageKind.equals("toad")) SmokeDriver.add(2, () -> SmokeDriver.cmd("shinobi sage toad 100"));
        if (j.id().equals("tailed_beast")) SmokeDriver.add(2, () -> SmokeDriver.cmd("kill @e[type=shinobipath:kurama]"));
        if (j.id().equals("tailed_beast_mode")) SmokeDriver.add(4, () -> SmokeDriver.cmd("kill @e[type=shinobipath:shukaku]"));
        if (j.id().equals("impure_world")) SmokeDriver.add(30, () -> SmokeDriver.cmd("kill @e[type=shinobipath:shinobi]"));
        if (j.id().equals("meditate")) SmokeDriver.add(40, () -> SmokeDriver.cmd("shinobi cast meditate"));
        if (j.id().equals("gate_8") || j.id().equals("night_guy")) SmokeDriver.add(4, () -> SmokeDriver.cmd("shinobi warclear"));
        if (j.id().equals("reaper_seal")) {
            SmokeDriver.add(36, () -> SmokeDriver.cmd("gamemode survival"));
            SmokeDriver.add(2, () -> SmokeDriver.cmd("kill @e[type=shinobipath:training_dummy]"));
            SmokeDriver.add(2, () -> SmokeDriver.cmd("summon shinobipath:training_dummy 0 -60 9"));
        }
        if (j.id().equals("barrier_formation")) {
            SmokeDriver.add(4, () -> SmokeDriver.cmd("fill -9 -61 -9 9 -52 9 air replace purple_stained_glass"));
            SmokeDriver.add(1, () -> SmokeDriver.cmd("fill -9 -61 -9 9 -52 9 air replace magenta_stained_glass"));
        }
        if (j.id().equals("animal_path")) SmokeDriver.add(4, () -> SmokeDriver.cmd("kill @e[type=!player,type=!shinobipath:training_dummy,distance=..30]"));
        if (j.id().equals("tailed_beast")) SmokeDriver.add(4, () -> SmokeDriver.cmd("kill @e[type=shinobipath:shukaku]"));
        if (j.id().equals("summoning")) SmokeDriver.add(4, () -> SmokeDriver.cmd("kill @e[type=shinobipath:toad_summon]"));
        if (j.params().containsKey("needs_storm")) SmokeDriver.add(2, () -> SmokeDriver.cmd("weather clear"));
        SmokeDriver.add(16, () -> {});
    }

    private static net.minecraft.world.entity.decoration.ArmorStand cam;

    /** Puts the view on a still camera 12 blocks to the caster's right (looking across the cast toward the dummy), or back. */
    static void sideCam(Minecraft mc, boolean on) {
        if (!SmokeDriver.SHOTS) return;
        if (on) {
            if (cam == null || cam.level() != mc.level) cam = new net.minecraft.world.entity.decoration.ArmorStand(net.minecraft.world.entity.EntityType.ARMOR_STAND, mc.level);
            cam.setPos(-13, -59.8, 4.5);
            cam.setYRot(-90f); cam.yRotO = -90f; cam.setYHeadRot(-90f); cam.yHeadRotO = -90f;
            cam.setXRot(8f); cam.xRotO = 8f;
            cam.xo = cam.getX(); cam.yo = cam.getY(); cam.zo = cam.getZ();
            cam.xOld = cam.getX(); cam.yOld = cam.getY(); cam.zOld = cam.getZ();
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.hideGui = true;
            mc.setCameraEntity(cam);
        } else {
            mc.setCameraEntity(mc.player);
            mc.options.hideGui = false;
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        }
    }

    /** Same order as the Jutsu Scroll. */
    static final class JutsuScrollOrder {
        static int order(String c) {
            return com.tylermessick.shinobipath.client.screen.JutsuScrollScreen.order(c);
        }
    }
}
