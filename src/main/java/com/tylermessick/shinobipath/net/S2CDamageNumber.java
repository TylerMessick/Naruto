package com.tylermessick.shinobipath.net;

import com.tylermessick.shinobipath.ShinobiPath;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** S2C_DamageNumber{x, y, z, amount, color} to the attacker: a floating number where a jutsu hit landed. */
public record S2CDamageNumber(float x, float y, float z, float amount, int color) implements CustomPacketPayload {
    public static final Type<S2CDamageNumber> TYPE = new Type<>(ShinobiPath.id("damage_number"));
    public static final StreamCodec<ByteBuf, S2CDamageNumber> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, S2CDamageNumber::x,
            ByteBufCodecs.FLOAT, S2CDamageNumber::y,
            ByteBufCodecs.FLOAT, S2CDamageNumber::z,
            ByteBufCodecs.FLOAT, S2CDamageNumber::amount,
            ByteBufCodecs.INT, S2CDamageNumber::color,
            S2CDamageNumber::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
