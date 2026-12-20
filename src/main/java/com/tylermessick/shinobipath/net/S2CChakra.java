package com.tylermessick.shinobipath.net;

import com.tylermessick.shinobipath.ShinobiPath;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** S2C: just the owner's chakra and max chakra, sent instead of the full data when nothing else changed. */
public record S2CChakra(float chakra, float max) implements CustomPacketPayload {
    public static final Type<S2CChakra> TYPE = new Type<>(ShinobiPath.id("chakra"));
    public static final StreamCodec<ByteBuf, S2CChakra> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, S2CChakra::chakra, ByteBufCodecs.FLOAT, S2CChakra::max, S2CChakra::new);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
