package com.tylermessick.shinobipath;

import com.mojang.logging.LogUtils;
import com.tylermessick.shinobipath.config.ShinobiConfig;
import com.tylermessick.shinobipath.core.ModAttachments;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import org.slf4j.Logger;

/** Shinobi Path entry point. Registries are wired here; game logic lives in the packages named in the Build spec. */
@Mod(ShinobiPath.MOD_ID)
public final class ShinobiPath {
    public static final String MOD_ID = "shinobipath";
    public static final Logger LOG = LogUtils.getLogger();

    public ShinobiPath(IEventBus modBus, ModContainer container) {
        ModAttachments.TYPES.register(modBus);
        com.tylermessick.shinobipath.combat.Sounds.REG.register(modBus);
        com.tylermessick.shinobipath.registry.SpEntities.init();
        com.tylermessick.shinobipath.registry.ModRegistries.ENTITIES.register(modBus);
        com.tylermessick.shinobipath.registry.ModRegistries.ITEMS.register(modBus);
        com.tylermessick.shinobipath.gear.GearReg.init(modBus);
        com.tylermessick.shinobipath.village.VillageReg.init(modBus);
        com.tylermessick.shinobipath.invasion.InvasionReg.init(modBus);
        com.tylermessick.shinobipath.registry.ModRegistries.TABS.register(modBus);
        com.tylermessick.shinobipath.anim.JjkAnimations.init(modBus);
        container.registerConfig(ModConfig.Type.SERVER, ShinobiConfig.SERVER_SPEC);
        container.registerConfig(ModConfig.Type.CLIENT, ShinobiConfig.CLIENT_SPEC);
        LOG.info("Shinobi Path loading");
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
