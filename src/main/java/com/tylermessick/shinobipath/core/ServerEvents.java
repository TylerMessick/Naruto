package com.tylermessick.shinobipath.core;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.move.Mobility;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Per-player server ticking: chakra regen and sync, mobility drains, Charge Chakra root. */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID)
public final class ServerEvents {
    private ServerEvents() {}

    @SubscribeEvent
    static void onPlayerTick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        if (d.charging && (!p.onGround() || p.getDeltaMovement().horizontalDistanceSqr() > 0.02)) d.charging = false;
        Mobility.serverTick(p, d);
        Chakra.serverTick(p);
    }

    @SubscribeEvent
    static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) Chakra.sync(p, true);
    }

    @SubscribeEvent
    static void onRespawn(PlayerEvent.PlayerRespawnEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            ShinobiData d = p.getData(ModAttachments.SHINOBI);
            d.chakra = Chakra.max(d) * 0.5f;
            d.exhaustedUntil = 0;
            d.charging = false;
            Chakra.sync(p, true);
        }
    }

    @SubscribeEvent
    static void onDimension(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) Chakra.sync(p, true);
    }
}
