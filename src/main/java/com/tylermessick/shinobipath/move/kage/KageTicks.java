package com.tylermessick.shinobipath.move.kage;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.core.Chakra;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.ShinobiData;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Once a second: the Hundred Seal fills from your chakra while you store. */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID)
public final class KageTicks {
    private KageTicks() {}

    @SubscribeEvent
    static void onTick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || p.tickCount % 20 != 0) return;
        if (!KageExecs.HundredSeal.STORING.contains(p.getUUID())) return;
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        if (d.sealStore >= 100) {
            KageExecs.HundredSeal.STORING.remove(p.getUUID());
            p.displayClientMessage(net.minecraft.network.chat.Component.translatable("seal.shinobipath.full").withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE), true);
            Chakra.sync(p, true);
            return;
        }
        if (d.chakra > 10 && Chakra.spend(p, d, 1f)) d.sealStore = Math.min(100, d.sealStore + 1);
    }
}
