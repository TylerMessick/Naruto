package com.tylermessick.shinobipath.client.world;

import com.mojang.blaze3d.shaders.FogShape;
import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.invasion.Sandstorm;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ViewportEvent;

/** The sandstorm's look: thick flat orange fog that eases in over a few seconds. */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID, value = Dist.CLIENT)
public final class SandstormFog {
    private SandstormFog() {}
    private static float k;

    private static float amount() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return 0;
        boolean in = Sandstorm.in(mc.level, mc.player.blockPosition());
        k += ((in ? 1f : 0f) - k) * 0.02f;
        return k;
    }

    @SubscribeEvent
    static void fog(ViewportEvent.RenderFog e) {
        float a = amount();
        if (a < 0.01f) return;
        e.setNearPlaneDistance(e.getNearPlaneDistance() * (1 - a));
        e.setFarPlaneDistance(e.getFarPlaneDistance() * (1 - a) + 22f * a);
        e.setFogShape(FogShape.SPHERE);
        e.setCanceled(true);
    }

    @SubscribeEvent
    static void color(ViewportEvent.ComputeFogColor e) {
        float a = k;
        if (a < 0.01f) return;
        e.setRed(e.getRed() * (1 - a) + 0.86f * a);
        e.setGreen(e.getGreen() * (1 - a) + 0.62f * a);
        e.setBlue(e.getBlue() * (1 - a) + 0.34f * a);
    }
}
