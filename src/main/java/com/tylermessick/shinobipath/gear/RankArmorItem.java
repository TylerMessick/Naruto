package com.tylermessick.shinobipath.gear;

import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.Rank;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** Rank-locked shinobi gear: worn below its rank, it slips off into the inventory (GDD: Armor and gear). */
public class RankArmorItem extends ArmorItem {
    public final Rank rank;

    public RankArmorItem(Holder<ArmorMaterial> mat, Type type, Rank rank, Properties p) {
        super(mat, type, p);
        this.rank = rank;
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity e, int slot, boolean selected) {
        if (level.isClientSide || !(e instanceof ServerPlayer p) || e.tickCount % 20 != 0 || p.isCreative()) return;
        if (p.getItemBySlot(getEquipmentSlot()) != stack) return;
        if (p.getData(ModAttachments.SHINOBI).rank.tier() >= rank.tier()) return;
        ItemStack off = stack.copy();
        p.setItemSlot(getEquipmentSlot(), ItemStack.EMPTY);
        if (!p.getInventory().add(off)) p.drop(off, false);
        p.displayClientMessage(Component.translatable("shinobipath.gear.rank", Component.translatable(rank.langKey())), true);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> out, TooltipFlag flag) {
        if (rank != Rank.ACADEMY)
            out.add(Component.translatable("shinobipath.gear.needs", Component.translatable(rank.langKey())).withStyle(ChatFormatting.GRAY));
    }
}
