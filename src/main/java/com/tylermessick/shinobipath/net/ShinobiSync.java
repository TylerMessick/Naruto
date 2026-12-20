package com.tylermessick.shinobipath.net;

import com.tylermessick.shinobipath.ShinobiPath;
import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** S2C: the owner's full ShinobiData plus derived max chakra and the server's game time. */
public record ShinobiSync(CompoundTag data, float maxChakra, long serverTime) implements CustomPacketPayload {
    public static final Type<ShinobiSync> TYPE = new Type<>(ShinobiPath.id("shinobi_sync"));
    public static final StreamCodec<ByteBuf, ShinobiSync> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.COMPOUND_TAG, ShinobiSync::data,
            ByteBufCodecs.FLOAT, ShinobiSync::maxChakra,
            ByteBufCodecs.VAR_LONG, ShinobiSync::serverTime,
            ShinobiSync::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
