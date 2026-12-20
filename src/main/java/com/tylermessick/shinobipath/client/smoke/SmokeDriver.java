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
        add(10, () -> mc.setScreen(null));
        SmokeScenes.all(mc);
        if (SmokeScenes.PART.equals("all") || SmokeScenes.PART.equals("world")) {
            GearScene.all(mc);
            VanillaScene.all(mc);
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
