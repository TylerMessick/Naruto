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
        testMode(p, d);
        Chakra.serverTick(p);
    }

    /** Creative turns test mode on by itself; /shinobi test on keeps it on in survival. In it chakra and sage energy stay full. */
    static void testMode(ServerPlayer p, ShinobiData d) {
        boolean want = p.isCreative() || d.testPinned;
        if (want != d.testMode) {
            if (want) d.beginTest(); else d.endTest();
            d.testMode = want;
            if (want) {
                d.styles.add("strong_fist");
                p.displayClientMessage(net.minecraft.network.chat.Component.translatable("shinobipath.test.on").withStyle(net.minecraft.ChatFormatting.GOLD), false);
            } else p.displayClientMessage(net.minecraft.network.chat.Component.translatable("shinobipath.test.off").withStyle(net.minecraft.ChatFormatting.GRAY), false);
            d.cooldowns.clear();
            Chakra.sync(p, true);
        }
        if (d.testMode) {
            d.chakra = Chakra.max(d);
            d.nature = Math.max(d.nature, 100f);
            d.exhaustedUntil = 0;
        }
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
