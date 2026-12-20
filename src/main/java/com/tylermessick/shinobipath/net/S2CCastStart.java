package com.tylermessick.shinobipath.net;

import com.tylermessick.shinobipath.ShinobiPath;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.List;

/**
 * S2C_CastStart{caster, jutsuId, seed, signTicks, toggle, signs}, to the caster and everyone tracking it: plays the hand
 * signs (spread over signTicks) and lets client VFX share the server's seed.
 */
public record S2CCastStart(int caster, String jutsuId, int seed, int signTicks, boolean toggle, List<String> signs) implements CustomPacketPayload {
    public static final Type<S2CCastStart> TYPE = new Type<>(ShinobiPath.id("cast_start"));
    public static final StreamCodec<ByteBuf, S2CCastStart> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, S2CCastStart::caster,
            ByteBufCodecs.STRING_UTF8, S2CCastStart::jutsuId,
            ByteBufCodecs.INT, S2CCastStart::seed,
            ByteBufCodecs.VAR_INT, S2CCastStart::signTicks,
            ByteBufCodecs.BOOL, S2CCastStart::toggle,
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list(16)), S2CCastStart::signs,
            S2CCastStart::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
