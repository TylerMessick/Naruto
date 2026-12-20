package com.tylermessick.shinobipath.client;

import com.tylermessick.shinobipath.ShinobiPath;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/** Client entry point: puts the Settings screen (GDD: Screens) behind the Config button in the Mods list. */
@Mod(value = ShinobiPath.MOD_ID, dist = Dist.CLIENT)
public final class ShinobiPathClient {
    public ShinobiPathClient(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }
}
