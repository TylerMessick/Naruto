package com.tylermessick.shinobipath.client.world;

import com.mojang.blaze3d.shaders.FogShape;
import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.invasion.Factions;
import com.tylermessick.shinobipath.invasion.FactionArmorItem;
import com.tylermessick.shinobipath.invasion.MistFog;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.util.TriState;

/**
 * The mist's look (flat grey-blue fog that eases in) and the nameplates it hides; also hides the nameplate of anyone
 * wearing an ANBU mask (GDD: ANBU mask and armor).
 */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID, value = Dist.CLIENT)
public final class MistFogClient {
    private MistFogClient() {}
    private static float k;

    private static float amount() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return 0;
        boolean in = MistFog.in(mc.level, mc.player.blockPosition());
        k += ((in ? 1f : 0f) - k) * 0.015f;
        return k;
    }

    @SubscribeEvent
    static void fog(ViewportEvent.RenderFog e) {
        float a = amount();
        if (a < 0.01f || e.getFarPlaneDistance() < 30f) return;
        e.setNearPlaneDistance(e.getNearPlaneDistance() * (1 - a));
        e.setFarPlaneDistance(e.getFarPlaneDistance() * (1 - a) + 30f * a);
        e.setFogShape(FogShape.SPHERE);
        e.setCanceled(true);
    }

    @SubscribeEvent
    static void color(ViewportEvent.ComputeFogColor e) {
        float a = k;
        if (a < 0.01f) return;
        e.setRed(e.getRed() * (1 - a) + 0.70f * a);
        e.setGreen(e.getGreen() * (1 - a) + 0.76f * a);
        e.setBlue(e.getBlue() * (1 - a) + 0.80f * a);
    }

    @SubscribeEvent
    static void nameplate(RenderNameTagEvent e) {
        if (!(e.getEntity() instanceof Player other)) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || other == mc.player) return;
        if (other.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof FactionArmorItem f && f.faction.equals(Factions.ANBU)) {
            e.setCanRender(TriState.FALSE);
            return;
        }
        if (other.distanceTo(mc.player) > 6 && (k > 0.5f || MistFog.in(other.level(), other.blockPosition()))) e.setCanRender(TriState.FALSE);
    }
}
