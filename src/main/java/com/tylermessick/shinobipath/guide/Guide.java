package com.tylermessick.shinobipath.guide;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.core.Chakra;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.ShinobiData;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The guide: the first time something opens up for a player (Ninja Mode, an element, a tailed beast sealed inside them,
 * a summoning contract...) they get a short pop-up saying exactly what to press or where to go, and the matching
 * Handbook page (H) unlocks. Each hint shows once per player; the Handbook keeps the full text.
 */
public final class Guide {
    private Guide() {}

    /** Shows hint {@code id} to {@code p} once. */
    public static void hint(ServerPlayer p, String id) {
        if (p == null) return;
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        if (!d.hints.add(id)) return;
        PacketDistributor.sendToPlayer(p, new Hint(id));
        Chakra.sync(p, true);
    }

    /** Records a milestone the client's goal line needs (no pop-up). */
    public static void mark(ServerPlayer p, String id) {
        if (p != null && p.getData(ModAttachments.SHINOBI).hints.add(id)) Chakra.sync(p, true);
    }

    /** Shows hint {@code id} again even if seen (a direct "how do I" moment, like a refused action). */
    public static void remind(ServerPlayer p, String id) {
        if (p == null) return;
        p.getData(ModAttachments.SHINOBI).hints.add(id);
        PacketDistributor.sendToPlayer(p, new Hint(id));
    }

    /** S2C: show the guide pop-up {@code id}. */
    public record Hint(String id) implements CustomPacketPayload {
        public static final Type<Hint> TYPE = new Type<>(ShinobiPath.id("hint"));
        public static final StreamCodec<ByteBuf, Hint> STREAM_CODEC = ByteBufCodecs.STRING_UTF8.map(Hint::new, Hint::id);

        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
}
