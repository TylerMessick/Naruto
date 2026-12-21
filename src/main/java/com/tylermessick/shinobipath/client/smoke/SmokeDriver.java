package com.tylermessick.shinobipath.client.smoke;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.data.JutsuDef;
import com.tylermessick.shinobipath.data.SpRegistries;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * CI smoke scene (-Dshinobipath.smoke=true): creates a fresh flat test world, runs a scripted scene of commands with a
 * screenshot per step, checks every registered move was cast, writes smoke.log and quits.
 * WorldTests.noExperimentalPrompt passes when this reaches "SMOKE OK" (no blocking screen on world creation).
 */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID, value = Dist.CLIENT)
public final class SmokeDriver {
    private SmokeDriver() {}

    private static final boolean ENABLED = Boolean.getBoolean("shinobipath.smoke");
    private static final String WORLD = "shinobi_smoke";

    private record Step(int delay, Runnable action) {}

    private static boolean started;
    private static int inWorldTicks = -1;
    private static int waitLeft;
    private static final Deque<Step> STEPS = new ArrayDeque<>();
    private static final Set<String> CAST = new HashSet<>();
    private static int titleTicks;
    private static int heldTicks;

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post e) {
        if (!ENABLED) return;
        Minecraft mc = Minecraft.getInstance();
        if (!started) {
            if (mc.screen instanceof AccessibilityOnboardingScreen) {
                mc.setScreen(new TitleScreen());
                return;
            }
            if (mc.screen instanceof TitleScreen && ++titleTicks > 20) {
                started = true;
                log("SMOKE begin");
                createWorld(mc);
            }
            return;
        }
        // the scene opens its own screens (card, jutsu scroll); any other screen holds it
        boolean ours = mc.screen != null && mc.screen.getClass().getName().startsWith("com.tylermessick.shinobipath.");
        if (mc.level == null || mc.player == null || (mc.screen != null && !ours)) {
            // held: say by what, and give up after five minutes instead of hanging until the CI timeout
            if (++heldTicks % 200 == 0) log("SMOKE held by " + (mc.screen == null ? "no screen" : mc.screen.getClass().getName())
                    + (mc.screen == null ? "" : " '" + mc.screen.getTitle().getString() + "'") + " level=" + (mc.level != null));
            if (heldTicks > 6000) {
                log("SMOKE FAIL held too long by " + (mc.screen == null ? "no screen" : mc.screen.getClass().getName()));
                mc.stop();
            }
            return;
        }
        heldTicks = 0;
        if (inWorldTicks < 0) {
            inWorldTicks = 0;
            log("SMOKE in world");
            mc.options.chatVisibility().set(net.minecraft.world.entity.player.ChatVisiblity.HIDDEN);
            buildScene(mc);
        }
        inWorldTicks++;
        if (waitLeft > 0) {
            waitLeft--;
            return;
        }
        Step s = STEPS.poll();
        if (s == null) return;
        try {
            s.action().run();
        } catch (Throwable t) {
            log("SMOKE FAIL step threw " + t);
            ShinobiPath.LOG.error("smoke step failed", t);
        }
        waitLeft = s.delay();
    }

    private static void createWorld(Minecraft mc) {
        LevelSettings settings = new LevelSettings(WORLD, GameType.SURVIVAL, false, Difficulty.PEACEFUL, true,
                new GameRules(), WorldDataConfiguration.DEFAULT);
        WorldOptions options = new WorldOptions(20261217L, false, false);
        mc.createWorldOpenFlows().createFreshLevel(WORLD, settings, options,
                registries -> registries.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).value().createWorldDimensions(),
                new TitleScreen());
    }

    static String TREE_JUTSU;

    static void cmd(String c) {
        Minecraft mc = Minecraft.getInstance();
        mc.player.connection.sendCommand(c);
    }

    /** CI turns screenshots off (-Dshinobipath.smoke.shots=false): the scene then only proves everything runs. */
    static final boolean SHOTS = !"false".equals(System.getProperty("shinobipath.smoke.shots"));

    static void shot(String name) {
        if (!SHOTS) {
            log("SMOKE step " + name);
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        mc.gui.getChat().clearMessages(false);
        Screenshot.grab(mc.gameDirectory, "smoke_" + name + ".png", mc.getMainRenderTarget(), m -> {});
        log("SMOKE shot " + name);
    }

    static void add(int wait, Runnable r) {
        STEPS.add(new Step(wait, r));
    }

    /** Checks {@code cond} once a tick for up to {@code max} ticks: runs {@code act} the tick it holds and the scene goes
     *  straight on, or {@code onTimeout} after the last check. */
    static void await(java.util.function.BooleanSupplier cond, int max, Runnable act, Runnable onTimeout) {
        int[] left = {max};
        Runnable[] self = new Runnable[1];
        self[0] = () -> {
            if (cond.getAsBoolean()) {
                act.run();
                return;
            }
            if (--left[0] <= 0) {
                onTimeout.run();
                return;
            }
            STEPS.addFirst(new Step(0, self[0]));
        };
        add(0, self[0]);
    }

    private static void buildScene(Minecraft mc) {
        add(40, () -> {
            cmd("gamerule doDaylightCycle false");
            cmd("gamerule doWeatherCycle false");
            cmd("gamerule doMobSpawning false");
            cmd("time set 6000");
            cmd("weather clear");
            cmd("tp @s 0 -60 0 0 0");
        });
        add(20, () -> shot("00_spawn_academy"));
        // HUD and screens
        add(10, () -> {
            com.tylermessick.shinobipath.client.input.Keys.setNinjaMode(true);
            cmd("shinobi rank genin 4");
            cmd("shinobi element fire");
            cmd("shinobi rare roll");
        });
        add(40, () -> shot("01_ninja_mode_hud_rare_roll"));
        add(10, () -> mc.setScreen(new com.tylermessick.shinobipath.client.screen.ShinobiCardScreen()));
        add(10, () -> shot("02_shinobi_card"));
        add(10, () -> mc.setScreen(new com.tylermessick.shinobipath.client.screen.JutsuScrollScreen()));
        add(10, () -> shot("03_jutsu_scroll"));
        // the Handbook: every page has its text, the screen opens on a page, the goal line works
        add(10, () -> {
            for (var c : com.tylermessick.shinobipath.client.guide.GuideBook.CHAPTERS) {
                if (!net.minecraft.client.resources.language.I18n.exists("guide.shinobipath.chapter." + c.id())) log("SMOKE FAIL handbook chapter text missing: " + c.id());
                for (var en : c.entries())
                    for (String part : new String[]{"title", "short", "page", "lock"})
                        if (!net.minecraft.client.resources.language.I18n.exists("guide.shinobipath." + en.id() + "." + part)) log("SMOKE FAIL handbook text missing: " + en.id() + "." + part);
            }
            var d = mc.player.getData(com.tylermessick.shinobipath.core.ModAttachments.SHINOBI);
            log("SMOKE handbook goal=" + com.tylermessick.shinobipath.client.guide.NextGoal.goal(d) + " hints=" + d.hints);
            if (!d.hints.contains("genin")) log("SMOKE FAIL guide: no Genin hint after promotion, hints=" + d.hints);
            mc.setScreen(new com.tylermessick.shinobipath.client.guide.HandbookScreen("casting"));
        });
        add(10, () -> shot("03g_handbook"));
        // skill trees: every node has its text, a stat node and a jutsu node can be taken, the screen draws
        add(10, () -> {
            for (var n : com.tylermessick.shinobipath.core.Perks.NODES.values())
                if (!net.minecraft.client.resources.language.I18n.exists("perk.shinobipath." + n.id())) log("SMOKE FAIL perk name missing: " + n.id());
            var d = mc.player.getData(com.tylermessick.shinobipath.core.ModAttachments.SHINOBI);
            var access = mc.level.registryAccess();
            String jut = null;
            for (var j : com.tylermessick.shinobipath.core.Perks.jutsuNodes(access, "fire")) {
                var def = com.tylermessick.shinobipath.data.SpRegistries.jutsu(access, j.jutsu());
                if (def.isPresent() && com.tylermessick.shinobipath.core.Perks.jutsuBlock(access, d, def.get()) == null) { jut = j.jutsu(); break; }
            }
            TREE_JUTSU = jut;
            log("SMOKE perks level=" + d.level + " points=" + com.tylermessick.shinobipath.core.Perks.points(d) + " jutsuPoints=" + com.tylermessick.shinobipath.core.Perks.jutsuPoints(d) + " jutsu=" + jut);
            com.tylermessick.shinobipath.client.input.Keys.send(com.tylermessick.shinobipath.net.C2SAction.of("perk", "fire_power1", 0));
            com.tylermessick.shinobipath.client.input.Keys.send(com.tylermessick.shinobipath.net.C2SAction.of("perk", "fire_flow1", 0));
            if (jut != null) com.tylermessick.shinobipath.client.input.Keys.send(com.tylermessick.shinobipath.net.C2SAction.of("perk", "j:" + jut, 0));
            mc.setScreen(new com.tylermessick.shinobipath.client.guide.SkillTreeScreen().open("fire"));
        });
        add(20, () -> {
            var d = mc.player.getData(com.tylermessick.shinobipath.core.ModAttachments.SHINOBI);
            if (!d.perks.contains("fire_power1")) log("SMOKE FAIL skill tree: fire_power1 not learned, perks=" + d.perks + " level=" + d.level);
            else if (TREE_JUTSU != null && !d.learned.contains(TREE_JUTSU)) log("SMOKE FAIL skill tree: jutsu node " + TREE_JUTSU + " not learned");
            else log("SMOKE skill tree ok perks=" + d.perks);
            shot("03h_skill_tree");
        });
        add(5, () -> mc.setScreen(new com.tylermessick.shinobipath.client.guide.SkillTreeScreen().open("stats")));
        add(10, () -> shot("03i_skill_stats"));
        add(5, () -> mc.setScreen(new com.tylermessick.shinobipath.client.guide.SkillTreeScreen().open("taijutsu")));
        add(10, () -> shot("03j_skill_taijutsu"));
        add(10, () -> mc.setScreen(null));
        if (SHOTS && (SmokeScenes.PART.equals("all") || SmokeScenes.PART.equals("world"))) {
            // 1.2.0 menus: every panel at its full design size (GUI scale 1) with a filled loadout, then squeezed into a
            // window smaller than the panel (GUI scale 3 here) to show nothing is cut off
            add(10, () -> cmd("gamemode creative"));
            add(10, () -> {
                List<JutsuDef> l = SpRegistries.jutsu(mc.level.registryAccess());
                for (int i = 0; i < 10 && i * 17 < l.size(); i++)
                    com.tylermessick.shinobipath.client.input.Keys.send(com.tylermessick.shinobipath.net.C2SAction.of("set_slot", l.get(i * 17).id(), i));
            });
            add(10, () -> {
                guiScale(mc, 1);
                List<JutsuDef> l = SpRegistries.jutsu(mc.level.registryAccess());
                String longest = l.stream().max(java.util.Comparator.comparingInt(j -> net.minecraft.network.chat.Component.translatable(j.langKey()).getString().length())).map(JutsuDef::id).orElse("");
                mc.setScreen(new com.tylermessick.shinobipath.client.screen.JutsuScrollScreen().preview(longest));
            });
            add(10, () -> shot("03b_jutsu_scroll_full"));
            add(4, () -> mc.setScreen(new com.tylermessick.shinobipath.client.screen.ShinobiCardScreen()));
            add(10, () -> shot("03c_shinobi_card_full"));
            add(4, () -> {
                mc.setScreen(null);
                com.tylermessick.shinobipath.client.input.Keys.send(com.tylermessick.shinobipath.net.C2SAction.of("panel", "summons", 0));
            });
            add(20, () -> shot("03d_summons_panel_full"));
            add(4, () -> {
                guiScale(mc, 3);
                mc.setScreen(new com.tylermessick.shinobipath.client.screen.JutsuScrollScreen().preview("great_fireball"));
            });
            add(10, () -> shot("03e_jutsu_scroll_small_window"));
            add(4, () -> mc.setScreen(new com.tylermessick.shinobipath.client.screen.ShinobiCardScreen()));
            add(10, () -> shot("03f_shinobi_card_small_window"));
            add(4, () -> {
                mc.setScreen(null);
                cmd("gamemode survival");
            });
            add(10, () -> {});
        }
        SmokeScenes.all(mc);
        if (SmokeScenes.PART.equals("all") || SmokeScenes.PART.equals("world")) {
            GearScene.all(mc);
            VanillaScene.all(mc);
            if (SHOTS) LookbookScene.all(mc);
            VillageScene.all(mc);
        }
        add(10, () -> verifyJutsu(mc));
        add(10, () -> {
            log("SMOKE OK");
            mc.stop();
        });
    }

    /** CI rule: every jutsu in the registry must be cast in the scene. */
    private static void verifyJutsu(Minecraft mc) {
        CAST.addAll(com.tylermessick.shinobipath.client.cast.CastClient.STARTED);
        List<JutsuDef> all = SpRegistries.jutsu(mc.level.registryAccess());
        int missing = 0;
        for (JutsuDef j : all) {
            if (!SmokeScenes.inPart(j)) continue;
            if (CAST.contains(j.id())) log("SMOKE cast ok " + j.id());
            if (!CAST.contains(j.id())) {
                missing++;
                log("SMOKE FAIL jutsu not in scene: " + j.id());
            }
        }
        log("SMOKE jutsu registered=" + all.size() + " cast=" + CAST.size() + " missing=" + missing);
    }

    static void guiScale(Minecraft mc, int scale) {
        mc.options.guiScale().set(scale);
        mc.resizeDisplay();
    }

    static void log(String s) {
        ShinobiPath.LOG.info(s);
        try {
            Path p = Minecraft.getInstance().gameDirectory.toPath().resolve("smoke.log");
            Files.writeString(p, s + "\n", StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException ignored) {
        }
    }

    /** Turn the player in place (head and body) so the aura is seen at an angle. */
    static void turn(Minecraft mc, float deg) {
        if (mc.player == null) return;
        float y = mc.player.getYRot() + deg;
        mc.player.setYRot(y);
        mc.player.yRotO = y;
        mc.player.yBodyRot = y;
        mc.player.yBodyRotO = y;
        mc.player.yHeadRot = y;
        mc.player.yHeadRotO = y;
    }
}
