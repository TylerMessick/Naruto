package com.tylermessick.shinobipath.gear;

import com.tylermessick.shinobipath.core.Actions;
import com.tylermessick.shinobipath.data.SpRegistries;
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

import java.util.List;

/** A scroll holding one jutsu. Read it to learn the jutsu if you meet its rank, element and stat needs (GDD: Learning jutsu). */
public class JutsuScrollItem extends Item {
    public JutsuScrollItem(Properties p) { super(p); }

    public static ItemStack of(String jutsu) {
        ItemStack s = new ItemStack(GearReg.JUTSU_SCROLL.get());
        s.set(GearReg.SCROLL_JUTSU.get(), jutsu);
        return s;
    }

    @Override
    public Component getName(ItemStack stack) {
        String j = stack.get(GearReg.SCROLL_JUTSU.get());
        if (j == null) return super.getName(stack);
        return Component.translatable("item.shinobipath.jutsu_scroll.of", Component.translatable("jutsu.shinobipath." + j));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack stack = p.getItemInHand(hand);
        String j = stack.get(GearReg.SCROLL_JUTSU.get());
        if (j == null) return InteractionResultHolder.pass(stack);
        if (p instanceof ServerPlayer sp) {
            if (sp.getData(com.tylermessick.shinobipath.core.ModAttachments.SHINOBI).learned.contains(j)) {
                p.displayClientMessage(Component.translatable("shinobipath.scroll.known"), true);
                return InteractionResultHolder.fail(stack);
            }
            String block = Actions.learn(sp, j, false);
            if (block != null) {
                p.displayClientMessage(Component.translatable("shinobipath.learn." + block, com.tylermessick.shinobipath.data.SpRegistries.jutsu(sp.registryAccess(), j).map(x -> x.rankReq().unlockLevel()).orElse(1)).withStyle(ChatFormatting.RED), true);
                return InteractionResultHolder.fail(stack);
            }
            level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1f, 0.8f);
            level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.5f, 1.4f);
            stack.consume(1, p);
        }
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> out, TooltipFlag flag) {
        out.add(Component.translatable("item.shinobipath.jutsu_scroll.desc").withStyle(ChatFormatting.GRAY));
    }
}
