package com.tylermessick.shinobipath.client;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.client.hud.Banner;
import com.tylermessick.shinobipath.client.hud.ChakraBar;
import com.tylermessick.shinobipath.client.hud.JutsuBar;
import com.tylermessick.shinobipath.client.hud.RankBadge;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

@EventBusSubscriber(modid = ShinobiPath.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {
    private ClientSetup() {}

    @SubscribeEvent
    static void onRenderers(net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(com.tylermessick.shinobipath.registry.SpEntities.CLONE.get(), CloneRenderer::new);
        e.registerEntityRenderer(com.tylermessick.shinobipath.registry.ModRegistries.TRAINING_DUMMY.get(),
                ctx -> new software.bernie.geckolib.renderer.GeoEntityRenderer<>(ctx,
                        new software.bernie.geckolib.model.DefaultedEntityGeoModel<>(ShinobiPath.id("training_dummy"))));
        e.registerEntityRenderer(com.tylermessick.shinobipath.registry.ModRegistries.SPELL_FX.get(),
                com.tylermessick.shinobipath.client.spell.SpellFxRenderer::new);
    }

    @SubscribeEvent
    static void onClientSetup(net.neoforged.fml.event.lifecycle.FMLClientSetupEvent e) {
        e.enqueueWork(() -> {
            com.tylermessick.shinobipath.client.spell.kinds.CommonFx.register();
            com.tylermessick.shinobipath.client.spell.kinds.FireFx.register();
            com.tylermessick.shinobipath.client.spell.kinds.WindFx.register();
            com.tylermessick.shinobipath.client.spell.kinds.ChakraFx.register();
            com.tylermessick.shinobipath.client.spell.kinds.LightningFx.register();
            com.tylermessick.shinobipath.client.spell.kinds.WaterFx.register();
            com.tylermessick.shinobipath.client.spell.kinds.EarthFx.register();
            com.tylermessick.shinobipath.client.spell.kinds.RareFx.register();
        });
    }

    @SubscribeEvent
    static void onGuiLayers(RegisterGuiLayersEvent e) {
        e.registerAbove(VanillaGuiLayers.FOOD_LEVEL, ShinobiPath.id("chakra_bar"), new ChakraBar());
        e.registerAbove(VanillaGuiLayers.HOTBAR, ShinobiPath.id("jutsu_bar"), new JutsuBar());
        e.registerAbove(VanillaGuiLayers.HOTBAR, ShinobiPath.id("rank_badge"), new RankBadge());
        e.registerAboveAll(ShinobiPath.id("banner"), new Banner());
        e.registerAboveAll(ShinobiPath.id("cinematic"), new com.tylermessick.shinobipath.client.cinematic.CinematicOverlay());
    }
}
