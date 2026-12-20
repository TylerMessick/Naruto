package com.tylermessick.shinobipath.net;

import com.tylermessick.shinobipath.ShinobiPath;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** S2C: open a villager's panel (shop, ramen stand, sensei, mission desk, exam proctor) with its rows. */
public record S2CNpcScreen(int npc, String role, Component title, Component header, List<Row> rows) implements CustomPacketPayload {
    public static final Type<S2CNpcScreen> TYPE = new Type<>(ShinobiPath.id("npc_screen"));

    /** One row: icon, name, a grey detail line, a price in Ryo (0 = none), the button's label, and whether it can be pressed. */
    public record Row(ItemStack icon, Component name, Component detail, int price, Component button, boolean enabled) {
        static final StreamCodec<RegistryFriendlyByteBuf, Row> CODEC = StreamCodec.composite(
                ItemStack.OPTIONAL_STREAM_CODEC, Row::icon, ComponentSerialization.STREAM_CODEC, Row::name,
                ComponentSerialization.STREAM_CODEC, Row::detail, ByteBufCodecs.VAR_INT, Row::price,
                ComponentSerialization.STREAM_CODEC, Row::button, ByteBufCodecs.BOOL, Row::enabled, Row::new);
    }

    /** Most rows one screen carries (the sensei lists every jutsu still to learn, over a hundred). */
    public static final int MAX_ROWS = 512;

    public static final StreamCodec<RegistryFriendlyByteBuf, S2CNpcScreen> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, S2CNpcScreen::npc, ByteBufCodecs.STRING_UTF8, S2CNpcScreen::role,
            ComponentSerialization.STREAM_CODEC, S2CNpcScreen::title, ComponentSerialization.STREAM_CODEC, S2CNpcScreen::header,
            Row.CODEC.apply(ByteBufCodecs.list(MAX_ROWS)), S2CNpcScreen::rows, S2CNpcScreen::new);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
