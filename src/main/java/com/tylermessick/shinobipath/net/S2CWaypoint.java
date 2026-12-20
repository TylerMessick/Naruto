package com.tylermessick.shinobipath.net;

import com.tylermessick.shinobipath.ShinobiPath;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** S2C: a place worth a map marker (a shinobi village, a mission target, a boss lair). Map mods on the client pick it up. */
public record S2CWaypoint(String name, String initials, int x, int y, int z, int color) implements CustomPacketPayload {
    public static final Type<S2CWaypoint> TYPE = new Type<>(ShinobiPath.id("waypoint"));
    public static final StreamCodec<ByteBuf, S2CWaypoint> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, S2CWaypoint::name, ByteBufCodecs.STRING_UTF8, S2CWaypoint::initials,
            ByteBufCodecs.VAR_INT, S2CWaypoint::x, ByteBufCodecs.VAR_INT, S2CWaypoint::y, ByteBufCodecs.VAR_INT, S2CWaypoint::z,
            ByteBufCodecs.VAR_INT, S2CWaypoint::color, S2CWaypoint::new);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }

    /** Xaero colour indices used for each kind of marker. */
    public static final int VILLAGE = 10, MISSION = 11, BOSS = 12;

    public static void send(net.minecraft.server.level.ServerPlayer p, net.minecraft.network.chat.Component name, String initials, net.minecraft.core.BlockPos at, int color) {
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(p, new S2CWaypoint(name.getString(), initials, at.getX(), at.getY(), at.getZ(), color));
    }
}
