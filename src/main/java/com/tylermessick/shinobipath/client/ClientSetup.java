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
        e.registerEntityRenderer(com.tylermessick.shinobipath.gear.GearReg.THROWN_KUNAI.get(), com.tylermessick.shinobipath.client.gear.ThrownToolRenderer::new);
        e.registerEntityRenderer(com.tylermessick.shinobipath.gear.GearReg.THROWN_SHURIKEN.get(), com.tylermessick.shinobipath.client.gear.ThrownToolRenderer::new);
        e.registerEntityRenderer(com.tylermessick.shinobipath.gear.GearReg.TAG_ENTITY.get(), com.tylermessick.shinobipath.client.gear.ExplosiveTagRenderer::new);
        e.registerEntityRenderer(com.tylermessick.shinobipath.village.VillageReg.TOWN_NPC.get(), com.tylermessick.shinobipath.client.gear.NinjaNpcRenderer::new);
        e.registerEntityRenderer(com.tylermessick.shinobipath.village.VillageReg.BANDIT.get(), com.tylermessick.shinobipath.client.gear.NinjaNpcRenderer::new);
        e.registerEntityRenderer(com.tylermessick.shinobipath.village.VillageReg.ROGUE_NINJA.get(), com.tylermessick.shinobipath.client.gear.NinjaNpcRenderer::new);
        e.registerEntityRenderer(com.tylermessick.shinobipath.village.VillageReg.SHINOBI.get(), com.tylermessick.shinobipath.client.gear.NinjaNpcRenderer::new);
        e.registerEntityRenderer(com.tylermessick.shinobipath.gear.GearReg.SMOKE_BOMB_ENTITY.get(), net.minecraft.client.renderer.entity.ThrownItemRenderer::new);
        e.registerEntityRenderer(com.tylermessick.shinobipath.gear.GearReg.FLASH_BOMB_ENTITY.get(), net.minecraft.client.renderer.entity.ThrownItemRenderer::new);
        e.registerEntityRenderer(com.tylermessick.shinobipath.gear.GearReg.THROWN_SENBON.get(), com.tylermessick.shinobipath.client.gear.ThrownToolRenderer::new);
        e.registerEntityRenderer(com.tylermessick.shinobipath.gear.GearReg.FUMA_ENTITY.get(), com.tylermessick.shinobipath.client.gear.FumaRenderer::new);
        e.registerEntityRenderer(com.tylermessick.shinobipath.gear.GearReg.WIRE_HOOK.get(), com.tylermessick.shinobipath.client.gear.WireRenderer::new);
        e.registerEntityRenderer(com.tylermessick.shinobipath.gear.GearReg.WIRE_TRAP.get(), com.tylermessick.shinobipath.client.gear.WireRenderer::new);
        e.registerEntityRenderer(com.tylermessick.shinobipath.village.VillageReg.CENTIPEDE.get(), com.tylermessick.shinobipath.client.gear.BeastRenderer::centipede);
        e.registerEntityRenderer(com.tylermessick.shinobipath.village.VillageReg.LEECH.get(), com.tylermessick.shinobipath.client.gear.BeastRenderer::leech);
        e.registerEntityRenderer(com.tylermessick.shinobipath.village.VillageReg.TIGER.get(), com.tylermessick.shinobipath.client.gear.BeastRenderer::tiger);
        e.registerEntityRenderer(com.tylermessick.shinobipath.village.VillageReg.NINKEN.get(), net.minecraft.client.renderer.entity.WolfRenderer::new);
        com.tylermessick.shinobipath.client.voxel.VoxelRenderers.register(e);
        e.registerEntityRenderer(com.tylermessick.shinobipath.registry.ModRegistries.TRAINING_DUMMY.get(),
                ctx -> new software.bernie.geckolib.renderer.GeoEntityRenderer<>(ctx,
                        new software.bernie.geckolib.model.DefaultedEntityGeoModel<>(ShinobiPath.id("training_dummy"))));
        e.registerEntityRenderer(com.tylermessick.shinobipath.registry.ModRegistries.SPELL_FX.get(),
                com.tylermessick.shinobipath.client.spell.SpellFxRenderer::new);
    }

    @SubscribeEvent
    static void onClientSetup(net.neoforged.fml.event.lifecycle.FMLClientSetupEvent e) {
        e.enqueueWork(() -> {
            com.tylermessick.shinobipath.client.compat.CuriosRender.register();
            com.tylermessick.shinobipath.client.spell.kinds.CommonFx.register();
            com.tylermessick.shinobipath.client.spell.kinds.PuppetFx.register();
            com.tylermessick.shinobipath.client.spell.kinds.FireFx.register();
            com.tylermessick.shinobipath.client.spell.kinds.WindFx.register();
            com.tylermessick.shinobipath.client.spell.kinds.ChakraFx.register();
            com.tylermessick.shinobipath.client.spell.kinds.LightningFx.register();
            com.tylermessick.shinobipath.client.spell.kinds.WaterFx.register();
            com.tylermessick.shinobipath.client.spell.kinds.EarthFx.register();
            com.tylermessick.shinobipath.client.spell.kinds.RareFx.register();
            com.tylermessick.shinobipath.client.spell.kinds.ChuninFx.register();
            com.tylermessick.shinobipath.client.spell.kinds.SummonFx.register();
            com.tylermessick.shinobipath.client.spell.kinds.RareFx03.register();
            com.tylermessick.shinobipath.client.spell.kinds.ArcFx03.register();
            com.tylermessick.shinobipath.client.spell.kinds.ShippudenFx.register();
            com.tylermessick.shinobipath.client.spell.kinds.BeastFx.register();
            com.tylermessick.shinobipath.client.spell.kinds.BeastFx06.register();
            com.tylermessick.shinobipath.client.spell.kinds.KageFx.register();
            com.tylermessick.shinobipath.client.spell.kinds.WarFx.register();
            com.tylermessick.shinobipath.client.spell.kinds.WarFx08.register();
            com.tylermessick.shinobipath.client.spell.kinds.WarFx09.register();
            com.tylermessick.shinobipath.client.spell.kinds.WarFx10.register();
            com.tylermessick.shinobipath.client.spell.kinds.WarFx11.register();
            com.tylermessick.shinobipath.client.spell.kinds.WarFx12.register();
            com.tylermessick.shinobipath.client.spell.kinds.MangekyoFx.register();
        });
    }

    @SubscribeEvent
    static void onMenuScreens(net.neoforged.neoforge.client.event.RegisterMenuScreensEvent e) {
        e.register(com.tylermessick.shinobipath.gear.GearReg.NINJA_MENU.get(), net.minecraft.client.gui.screens.inventory.CraftingScreen::new);
    }

    @SubscribeEvent
    static void onGuiLayers(RegisterGuiLayersEvent e) {
        e.registerAbove(VanillaGuiLayers.FOOD_LEVEL, ShinobiPath.id("chakra_bar"), new ChakraBar());
        e.registerAbove(VanillaGuiLayers.HOTBAR, ShinobiPath.id("jutsu_bar"), new JutsuBar());
        e.registerAbove(VanillaGuiLayers.HOTBAR, ShinobiPath.id("rank_badge"), new RankBadge());
        e.registerAbove(VanillaGuiLayers.HOTBAR, ShinobiPath.id("goal"), new com.tylermessick.shinobipath.client.guide.NextGoal());
        e.registerAbove(VanillaGuiLayers.HOTBAR, ShinobiPath.id("squad"), new com.tylermessick.shinobipath.client.hud.SquadHud());
        e.registerAboveAll(ShinobiPath.id("hint"), new com.tylermessick.shinobipath.client.guide.HintToast());
        e.registerAboveAll(ShinobiPath.id("banner"), new Banner());
        e.registerAbove(VanillaGuiLayers.FOOD_LEVEL, ShinobiPath.id("eyes_nature"), new com.tylermessick.shinobipath.client.hud.EyesAndNature());
        e.registerAboveAll(ShinobiPath.id("cinematic"), new com.tylermessick.shinobipath.client.cinematic.CinematicOverlay());
    }
}
