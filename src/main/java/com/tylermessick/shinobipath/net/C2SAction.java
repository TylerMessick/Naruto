package com.tylermessick.shinobipath.net;

import com.tylermessick.shinobipath.ShinobiPath;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * C2S: one player action that is not a jutsu cast. {@code action} names it, {@code arg} and {@code num} carry its
 * argument: ninja_mode (num 0/1), charge (num 0/1), dash (look in x/y/z), leap, substitute, tree_walk (num 0/1),
 * spend_stat (arg stat, num count), set_slot (arg jutsu id, num slot), clear_slot (num slot), preset (num), learn
 * (arg jutsu id), choose_element (arg element), style (arg style), respec.
 */
public record C2SAction(String action, String arg, int num, float x, float y, float z) implements CustomPacketPayload {
    public static final Type<C2SAction> TYPE = new Type<>(ShinobiPath.id("action"));
    public static final StreamCodec<ByteBuf, C2SAction> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public C2SAction decode(ByteBuf b) {
            return new C2SAction(ByteBufCodecs.stringUtf8(32).decode(b), ByteBufCodecs.stringUtf8(64).decode(b),
                    ByteBufCodecs.VAR_INT.decode(b), b.readFloat(), b.readFloat(), b.readFloat());
        }

        @Override
        public void encode(ByteBuf b, C2SAction p) {
            ByteBufCodecs.stringUtf8(32).encode(b, p.action());
            ByteBufCodecs.stringUtf8(64).encode(b, p.arg());
            ByteBufCodecs.VAR_INT.encode(b, p.num());
            b.writeFloat(p.x()).writeFloat(p.y()).writeFloat(p.z());
        }
    };

    public static C2SAction of(String action) {
        return new C2SAction(action, "", 0, 0, 0, 0);
    }

    public static C2SAction of(String action, String arg, int num) {
        return new C2SAction(action, arg, num, 0, 0, 0);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
