package com.tylermessick.shinobipath.net;

import com.tylermessick.shinobipath.ShinobiPath;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** S2C_CinematicEnd{id, caster}: release; clients blend the camera back over 4 frames. */
public record S2CCinematicEnd(String id, int caster) implements CustomPacketPayload {
    public static final Type<S2CCinematicEnd> TYPE = new Type<>(ShinobiPath.id("cinematic_end"));
    public static final StreamCodec<ByteBuf, S2CCinematicEnd> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, S2CCinematicEnd::id, ByteBufCodecs.VAR_INT, S2CCinematicEnd::caster, S2CCinematicEnd::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
