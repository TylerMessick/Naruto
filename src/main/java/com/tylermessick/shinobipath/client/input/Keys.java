package com.tylermessick.shinobipath.client.input;

import com.mojang.blaze3d.platform.InputConstants;
import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.client.cinematic.CinematicDirector;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.ShinobiData;
import com.tylermessick.shinobipath.net.C2SAction;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/**
 * Default keys (GDD: Casting, HUD, Screens), all rebindable under "Shinobi Path": R Ninja Mode, J Jutsu Scroll,
 * K Shinobi Card, G hold to Charge Chakra, Left Alt Chakra Dash, V Chakra Leap, B Substitution, Z X C Rare bar.
 */
public final class Keys {
    private Keys() {}

    public static final String CATEGORY = "key.categories.shinobipath";

    static KeyMapping key(String name, int code) {
        return new KeyMapping("key.shinobipath." + name, KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, code, CATEGORY);
    }

    public static final KeyMapping NINJA_MODE = key("ninja_mode", GLFW.GLFW_KEY_R);
    public static final KeyMapping JUTSU_SCROLL = key("jutsu_scroll", GLFW.GLFW_KEY_J);
    public static final KeyMapping SHINOBI_CARD = key("shinobi_card", GLFW.GLFW_KEY_K);
    public static final KeyMapping HANDBOOK = key("handbook", GLFW.GLFW_KEY_H);
    public static final KeyMapping SKILL_TREE = key("skill_tree", GLFW.GLFW_KEY_Y);
    public static final KeyMapping CHARGE = key("charge", GLFW.GLFW_KEY_G);
    public static final KeyMapping DASH = key("dash", GLFW.GLFW_KEY_LEFT_ALT);
    public static final KeyMapping LEAP = key("leap", GLFW.GLFW_KEY_V);
    public static final KeyMapping SUBSTITUTE = key("substitute", GLFW.GLFW_KEY_B);
    /** Jutsu slot 10 (vanilla has nine hotbar keys). */
    public static final KeyMapping SLOT_10 = key("slot_10", GLFW.GLFW_KEY_0);
    public static final List<KeyMapping> RARE = List.of(key("rare_1", GLFW.GLFW_KEY_Z), key("rare_2", GLFW.GLFW_KEY_X), key("rare_3", GLFW.GLFW_KEY_C));

    private static boolean sentCharge;
    /** Smoke hooks. */
    public static boolean forceCharge;

    @EventBusSubscriber(modid = ShinobiPath.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    static final class ModBus {
        @SubscribeEvent
        static void onKeys(RegisterKeyMappingsEvent e) {
            e.register(NINJA_MODE);
            e.register(JUTSU_SCROLL);
            e.register(SHINOBI_CARD);
            e.register(HANDBOOK);
            e.register(SKILL_TREE);
            e.register(CHARGE);
            e.register(DASH);
            e.register(LEAP);
            e.register(SUBSTITUTE);
            e.register(SLOT_10);
            RARE.forEach(e::register);
        }
    }

    @EventBusSubscriber(modid = ShinobiPath.MOD_ID, value = Dist.CLIENT)
    static final class GameBus {
        @SubscribeEvent
        static void onTick(ClientTickEvent.Post e) {
            Minecraft mc = Minecraft.getInstance();
            LocalPlayer pl = mc.player;
            if (pl == null || mc.getConnection() == null) {
                sentCharge = false;
                return;
            }
            ShinobiData d = pl.getData(ModAttachments.SHINOBI);
            boolean free = mc.screen == null && !CinematicDirector.locked();
            while (NINJA_MODE.consumeClick()) setNinjaMode(!d.ninjaMode);
            while (JUTSU_SCROLL.consumeClick()) if (free) mc.setScreen(new com.tylermessick.shinobipath.client.screen.JutsuScrollScreen());
            while (SHINOBI_CARD.consumeClick()) if (free) mc.setScreen(new com.tylermessick.shinobipath.client.screen.ShinobiCardScreen());
            while (HANDBOOK.consumeClick()) if (free) mc.setScreen(new com.tylermessick.shinobipath.client.guide.HandbookScreen(null));
            while (SKILL_TREE.consumeClick()) if (free) mc.setScreen(new com.tylermessick.shinobipath.client.guide.SkillTreeScreen());
            while (DASH.consumeClick()) if (free) dash(pl);
            while (LEAP.consumeClick()) if (free) send(C2SAction.of("leap"));
            while (SUBSTITUTE.consumeClick()) if (free) send(C2SAction.of("substitute"));
            boolean charge = free && (CHARGE.isDown() || forceCharge) && pl.onGround();
            if (charge != sentCharge) {
                sentCharge = charge;
                send(C2SAction.of("charge", "", charge ? 1 : 0));
            }
        }
    }

    public static void setNinjaMode(boolean on) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        mc.player.getData(ModAttachments.SHINOBI).ninjaMode = on;
        send(C2SAction.of("ninja_mode", "", on ? 1 : 0));
    }

    static void dash(LocalPlayer pl) {
        var in = pl.input;
        Vec3 fwd = Vec3.directionFromRotation(0, pl.getYRot());
        Vec3 right = new Vec3(-fwd.z, 0, fwd.x);
        Vec3 dir = fwd.scale(in.forwardImpulse).add(right.scale(-in.leftImpulse));
        if (dir.lengthSqr() < 1e-3) dir = fwd;
        dir = dir.normalize();
        if (!pl.onGround()) dir = dir.add(0, pl.getLookAngle().y * 0.6, 0).normalize();
        PacketDistributor.sendToServer(new C2SAction("dash", "", 0, (float) dir.x, (float) dir.y, (float) dir.z));
    }

    public static void send(C2SAction a) {
        PacketDistributor.sendToServer(a);
    }
}
