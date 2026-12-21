package com.tylermessick.shinobipath.invasion;

import com.tylermessick.shinobipath.core.Chakra;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.Rank;
import com.tylermessick.shinobipath.core.ShinobiData;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/**
 * The crow-feather token the Crow (0.5 Akatsuki stand-in) leaves behind (GDD: Mangekyo awakening item). A Jonin with
 * the Sharingan who uses it awakens the Mangekyo: two random powers of Amaterasu, Tsukuyomi, Susanoo and Kagutsuchi.
 */
public class MangekyoItem extends Item {
    public static final List<String> POWERS = List.of("amaterasu", "tsukuyomi", "susanoo", "kagutsuchi", "kamui");

    public MangekyoItem(Properties p) { super(p); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player pl, InteractionHand hand) {
        ItemStack s = pl.getItemInHand(hand);
        if (!(pl instanceof ServerPlayer p)) return InteractionResultHolder.success(s);
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        String why = d.rare == null || !d.rare.getPath().equals("sharingan") ? "sharingan" : d.rank.tier() < Rank.JONIN.tier() ? "rank" : !d.mangekyo.isEmpty() ? "already" : null;
        if (why != null) {
            p.displayClientMessage(Component.translatable("item.shinobipath.mangekyo_feather." + why).withStyle(ChatFormatting.GRAY), true);
            return InteractionResultHolder.fail(s);
        }
        List<String> pool = new ArrayList<>(POWERS);
        String a = pool.remove(p.getRandom().nextInt(pool.size())), b = pool.remove(p.getRandom().nextInt(pool.size()));
        // the Mythic sub-roll (GDD): one eye in twenty holds Kotoamatsukami instead
        if (com.tylermessick.shinobipath.core.Versions.live("0.7") && p.getRandom().nextInt(20) == 0) b = "kotoamatsukami";
        d.mangekyo = a + "," + b;
        d.eyesight = 100;
        p.displayClientMessage(Component.translatable("item.shinobipath.mangekyo_feather.awaken",
                Component.translatable("jutsu.shinobipath." + a), Component.translatable("jutsu.shinobipath." + b)).withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD), false);
        level.playSound(null, p.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 0.5f, 1.6f);
        com.tylermessick.shinobipath.guide.Guide.hint(p, "mangekyo");
        if (!p.getAbilities().instabuild) s.shrink(1);
        Chakra.sync(p, true);
        return InteractionResultHolder.consume(s);
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext c, List<Component> out, TooltipFlag f) {
        out.add(Component.translatable("item.shinobipath.mangekyo_feather.desc").withStyle(ChatFormatting.DARK_RED));
    }
}
