package com.tylermessick.shinobipath.client;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.client.cinematic.CinematicDirector;
import com.tylermessick.shinobipath.client.cinematic.PostFx;
import com.tylermessick.shinobipath.client.fx.ClientFx;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/** Client game-bus wiring: post pass and world FX after the level, cinematic FOV, input lock, HUD hiding. */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID, value = Dist.CLIENT)
public final class ClientEvents {
    private ClientEvents() {}

    @SubscribeEvent
    static void onRenderStage(RenderLevelStageEvent e) {
        if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) com.tylermessick.shinobipath.client.spell.FxCanvas.newFrame();
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) return;
        float partial = e.getPartialTick().getGameTimeDeltaPartialTick(false);
        PostFx.process(partial);
        e.getPoseStack().pushPose();
        e.getPoseStack().mulPose(e.getModelViewMatrix());
        ClientFx.render(e.getPoseStack(), e.getCamera(), partial);
        com.tylermessick.shinobipath.client.handsign.HandSigns.renderWorld(e.getPoseStack(), e.getCamera(), partial);
        e.getPoseStack().popPose();
    }

    @SubscribeEvent
    static void onFov(ViewportEvent.ComputeFov e) {
        if (CinematicCamera.fov > 0 && CinematicDirector.cameraActive()) e.setFOV(CinematicCamera.fov);
    }

    @SubscribeEvent
    static void onInput(MovementInputUpdateEvent e) {
        if (CinematicDirector.locked()) {
            var in = e.getInput();
            in.forwardImpulse = 0;
            in.leftImpulse = 0;
            in.up = in.down = in.left = in.right = in.jumping = in.shiftKeyDown = false;
        }
    }

    @SubscribeEvent
    static void onGuiLayer(RenderGuiLayerEvent.Pre e) {
        if (CinematicDirector.locked() && !e.getName().equals(ShinobiPath.id("cinematic"))) {
            e.setCanceled(true);
            return;
        }
        // Ninja Mode: the jutsu bar replaces the item hotbar
        var mc = net.minecraft.client.Minecraft.getInstance();
        if (mc.player != null && mc.player.getData(com.tylermessick.shinobipath.core.ModAttachments.SHINOBI).ninjaMode
                && (e.getName().equals(net.neoforged.neoforge.client.gui.VanillaGuiLayers.HOTBAR)
                || e.getName().equals(net.neoforged.neoforge.client.gui.VanillaGuiLayers.SELECTED_ITEM_NAME))) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post e) {
        CinematicDirector.tick();
    }

    @SubscribeEvent
    static void onLogout(ClientPlayerNetworkEvent.LoggingOut e) {
        CinematicDirector.reset();
        ClientFx.clear();
        ClientNet.clear();
        com.tylermessick.shinobipath.client.cast.CastClient.clear();
        com.tylermessick.shinobipath.client.spell.Pal.clearCache();
        com.tylermessick.shinobipath.client.spell.Terrain.clear();
    }

    /** Last camera values the Camera mixin applied, shared with the FOV hook. */
    public static final class CinematicCamera {
        public static float fov = -1;
    }
}
