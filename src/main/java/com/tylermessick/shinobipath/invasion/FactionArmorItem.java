package com.tylermessick.shinobipath.invasion;

import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.ShinobiData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Faction headgear. The ANBU mask hides your nameplate and halves how far mobs notice you; only ANBU may keep it on.
 * The slashed headband marks a rogue: sneak and use it twice to cut your ties to the village (a pardon at the clerk undoes it).
 */
public class FactionArmorItem extends ArmorItem {
    public final String faction;

    public FactionArmorItem(Holder<ArmorMaterial> mat, String faction, Properties p) {
        this(mat, Type.HELMET, faction, p);
    }

    public FactionArmorItem(Holder<ArmorMaterial> mat, Type type, String faction, Properties p) {
        super(mat, type, p);
        this.faction = faction;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        if (faction.equals(Factions.ROGUE) && p.isShiftKeyDown()) {
            if (p instanceof ServerPlayer sp) Factions.declareRogue(sp);
            return InteractionResultHolder.sidedSuccess(p.getItemInHand(hand), level.isClientSide);
        }
        return super.use(level, p, hand);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity e, int slot, boolean selected) {
        if (level.isClientSide || !(e instanceof ServerPlayer p) || e.tickCount % 20 != 0 || p.isCreative()) return;
        if (p.getItemBySlot(getEquipmentSlot()) != stack) return;
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        if (faction.equals(d.faction) || faction.equals(Factions.ROGUE) && Factions.AKATSUKI.equals(d.faction)) return;
        ItemStack off = stack.copy();
        p.setItemSlot(getEquipmentSlot(), ItemStack.EMPTY);
        if (!p.getInventory().add(off)) p.drop(off, false);
        p.displayClientMessage(Component.translatable("faction.shinobipath.not_member." + faction), true);
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext c, List<Component> out, TooltipFlag f) {
        out.add(Component.translatable("item.shinobipath." + (faction.equals(Factions.ANBU) ? "anbu_mask" : faction.equals(Factions.AKATSUKI) ? "akatsuki_cloak" : "slashed_headband") + ".desc").withStyle(ChatFormatting.GRAY));
    }
}
