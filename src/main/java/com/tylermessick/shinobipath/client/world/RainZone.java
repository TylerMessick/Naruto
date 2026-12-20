package com.tylermessick.shinobipath.client.world;

import com.mojang.blaze3d.shaders.FogShape;
import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.core.ModAttachments;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/** The Hidden Rain never dries: inside the city it pours around you and a grey fog closes in. */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID, value = Dist.CLIENT)
public final class RainZone {
    private RainZone() {}
    private static float k;

    static boolean in() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && "rain".equals(mc.player.getData(ModAttachments.SHINOBI).zone);
    }

    @SubscribeEvent
    static void tick(ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.isPaused()) return;
        k += ((in() ? 1f : 0f) - k) * 0.03f;
        if (k < 0.05f) return;
        RandomSource r = mc.level.random;
        int n = (int) (30 * k);
        for (int i = 0; i < n; i++) {
            double x = mc.player.getX() + (r.nextDouble() - 0.5) * 24, z = mc.player.getZ() + (r.nextDouble() - 0.5) * 24;
            double y = mc.player.getY() + 6 + r.nextDouble() * 6;
            mc.level.addParticle(ParticleTypes.FALLING_WATER, x, y, z, 0, -1.2, 0);
            if (i % 5 == 0) {
                int gy = mc.level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(x), (int) Math.floor(z));
                mc.level.addParticle(ParticleTypes.RAIN, x, gy + 0.1, z, 0, 0, 0);
            }
        }
    }

    @SubscribeEvent
    static void fog(ViewportEvent.RenderFog e) {
        if (k < 0.01f) return;
        e.setNearPlaneDistance(e.getNearPlaneDistance() * (1 - k * 0.8f));
        e.setFarPlaneDistance(e.getFarPlaneDistance() * (1 - k) + 48f * k);
        e.setFogShape(FogShape.SPHERE);
        e.setCanceled(true);
    }

    @SubscribeEvent
    static void color(ViewportEvent.ComputeFogColor e) {
        if (k < 0.01f) return;
        e.setRed(e.getRed() * (1 - k) + 0.36f * k);
        e.setGreen(e.getGreen() * (1 - k) + 0.40f * k);
        e.setBlue(e.getBlue() * (1 - k) + 0.46f * k);
    }
}
