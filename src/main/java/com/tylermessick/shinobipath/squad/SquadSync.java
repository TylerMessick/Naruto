package com.tylermessick.shinobipath.squad;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.core.ModAttachments;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** S2C: the receiver's squadmates for the HUD (name, health, chakra share, distance; -1 distance = another dimension, -2 = away). */
public record SquadSync(List<Mate> mates) implements CustomPacketPayload {
    public record Mate(String name, float hp, float maxHp, float chakra, int dist) {
        static final StreamCodec<ByteBuf, Mate> CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, Mate::name, ByteBufCodecs.FLOAT, Mate::hp, ByteBufCodecs.FLOAT, Mate::maxHp,
                ByteBufCodecs.FLOAT, Mate::chakra, ByteBufCodecs.VAR_INT, m -> m.dist() + 2, (n, h, mh, c, d) -> new Mate(n, h, mh, c, d - 2));
    }

    public static final Type<SquadSync> TYPE = new Type<>(ShinobiPath.id("squad"));
    public static final StreamCodec<ByteBuf, SquadSync> STREAM_CODEC = Mate.CODEC.apply(ByteBufCodecs.list(Squads.MAX)).map(SquadSync::new, SquadSync::mates);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }

    /** Sends every online player their squad (an empty list clears the HUD). */
    static void push(MinecraftServer s) {
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            List<Mate> out = new ArrayList<>();
            for (UUID u : Squads.members(s, p.getUUID())) {
                if (u.equals(p.getUUID())) continue;
                ServerPlayer o = s.getPlayerList().getPlayer(u);
                if (o == null) {
                    String n = s.getProfileCache() == null ? "?" : s.getProfileCache().get(u).map(com.mojang.authlib.GameProfile::getName).orElse("?");
                    out.add(new Mate(n, 0, 1, 0, -2));
                    continue;
                }
                var d = o.getData(ModAttachments.SHINOBI);
                float max = Math.max(1f, com.tylermessick.shinobipath.core.Chakra.max(d));
                out.add(new Mate(o.getGameProfile().getName(), o.getHealth(), o.getMaxHealth(), d.chakra / max,
                        o.level() == p.level() ? (int) Math.min(9999, o.distanceTo(p)) : -1));
            }
            if (out.isEmpty() && !p.getPersistentData().getBoolean("sp_squad_hud")) continue;
            p.getPersistentData().putBoolean("sp_squad_hud", !out.isEmpty());
            PacketDistributor.sendToPlayer(p, new SquadSync(out));
        }
    }
}
