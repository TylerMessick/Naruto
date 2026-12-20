package com.tylermessick.shinobipath.village;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.core.ModAttachments;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;

/** Home-village perks (GDD: Villages): Mist shinobi vanish in fog and rain, Stone shinobi land light. */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID)
public final class VillagePerks {
    private VillagePerks() {}

    static String village(Player p) { return p.getData(ModAttachments.SHINOBI).village; }

    @SubscribeEvent
    static void fog(LivingEvent.LivingVisibilityEvent e) {
        if (!(e.getEntity() instanceof Player p) || !"mist".equals(village(p))) return;
        Level l = p.level();
        var b = l.getBiome(p.blockPosition());
        if (l.isRaining() || b.is(Tags.Biomes.IS_SWAMP) || b.is(Tags.Biomes.IS_BEACH) || b.is(Tags.Biomes.IS_OCEAN)) e.modifyVisibility(0.6);
    }

    @SubscribeEvent
    static void fall(LivingFallEvent e) {
        if (e.getEntity() instanceof Player p && "stone".equals(village(p))) e.setDamageMultiplier(e.getDamageMultiplier() * 0.5f);
    }
}
