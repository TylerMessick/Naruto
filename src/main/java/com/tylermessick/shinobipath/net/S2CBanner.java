package com.tylermessick.shinobipath.net;

import com.tylermessick.shinobipath.ShinobiPath;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * S2C: a big centre-screen banner (rare ability roll, promotion, mastery tier, exam result). {@code kind} picks the
 * style ("rare", "rank", "mastery", "exam"), {@code title} and {@code sub} are translation keys or literal text,
 * {@code color} is the accent.
 */
public record S2CBanner(String kind, String title, String sub, int color) implements CustomPacketPayload {
    public static final Type<S2CBanner> TYPE = new Type<>(ShinobiPath.id("banner"));
    public static final StreamCodec<ByteBuf, S2CBanner> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, S2CBanner::kind,
            ByteBufCodecs.STRING_UTF8, S2CBanner::title,
            ByteBufCodecs.STRING_UTF8, S2CBanner::sub,
            ByteBufCodecs.INT, S2CBanner::color,
            S2CBanner::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
