package com.tylermessick.shinobipath.net;

import com.tylermessick.shinobipath.ShinobiPath;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** Payload registration, protocol version 1. Client handlers live in ClientNet and CastClient. */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class Net {
    private Net() {}

    @SubscribeEvent
    static void register(RegisterPayloadHandlersEvent e) {
        PayloadRegistrar r = e.registrar("1");
        r.playToClient(ShinobiSync.TYPE, ShinobiSync.STREAM_CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> com.tylermessick.shinobipath.client.ClientNet.onSync(p)));
        r.playToClient(S2CWaypoint.TYPE, S2CWaypoint.STREAM_CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> com.tylermessick.shinobipath.client.compat.MapMarkers.add(p)));
        r.playToClient(com.tylermessick.shinobipath.squad.SquadSync.TYPE, com.tylermessick.shinobipath.squad.SquadSync.STREAM_CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> com.tylermessick.shinobipath.client.hud.SquadHud.set(p)));
        r.playToClient(com.tylermessick.shinobipath.guide.Guide.Hint.TYPE, com.tylermessick.shinobipath.guide.Guide.Hint.STREAM_CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> com.tylermessick.shinobipath.client.guide.HintToast.push(p.id())));
        r.playToClient(S2CChakra.TYPE, S2CChakra.STREAM_CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> com.tylermessick.shinobipath.client.ClientNet.onChakra(p)));
        r.playToClient(S2CFxSpawn.TYPE, S2CFxSpawn.STREAM_CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> com.tylermessick.shinobipath.client.ClientNet.onFx(p)));
        r.playToClient(S2CCinematicStart.TYPE, S2CCinematicStart.STREAM_CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> com.tylermessick.shinobipath.client.ClientNet.onCinematicStart(p)));
        r.playToClient(S2CCinematicEnd.TYPE, S2CCinematicEnd.STREAM_CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> com.tylermessick.shinobipath.client.ClientNet.onCinematicEnd(p)));
        r.playToClient(S2CCastStart.TYPE, S2CCastStart.STREAM_CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> com.tylermessick.shinobipath.client.cast.CastClient.onStart(p)));
        r.playToClient(S2CCastEnd.TYPE, S2CCastEnd.STREAM_CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> com.tylermessick.shinobipath.client.cast.CastClient.onEnd(p)));
        r.playToClient(S2CCastRejected.TYPE, S2CCastRejected.STREAM_CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> com.tylermessick.shinobipath.client.cast.CastClient.onRejected(p)));
        r.playToClient(S2CDamageNumber.TYPE, S2CDamageNumber.STREAM_CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> com.tylermessick.shinobipath.client.hud.DamageNumbers.add(p)));
        r.playToClient(S2CBanner.TYPE, S2CBanner.STREAM_CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> com.tylermessick.shinobipath.client.hud.Banner.show(p)));
        r.playToClient(S2CNpcScreen.TYPE, S2CNpcScreen.STREAM_CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> com.tylermessick.shinobipath.client.screen.NpcScreen.open(p)));
        r.playToServer(C2SCastRequest.TYPE, C2SCastRequest.STREAM_CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer sp) com.tylermessick.shinobipath.move.CastPipeline.handle(sp, p);
        }));
        r.playToServer(C2SAction.TYPE, C2SAction.STREAM_CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer sp) com.tylermessick.shinobipath.core.Actions.handle(sp, p);
        }));
    }
}
