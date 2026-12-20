package com.tylermessick.shinobipath.invasion;

import com.tylermessick.shinobipath.gear.GearReg;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** Kubikiribocho, the Executioner's Blade: a huge, slow cleaver. Every hit heals the wielder and mends the blade with the blood it takes. */
public class CleaverItem extends SwordItem {
    public CleaverItem(Properties p) { super(GearReg.CHAKRA_METAL, p); }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        boolean r = super.hurtEnemy(stack, target, attacker);
        if (attacker.level() instanceof ServerLevel sl) {
            attacker.heal(2.5f);
            stack.setDamageValue(Math.max(0, stack.getDamageValue() - 4));
            sl.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.35f, 0.6f);
        }
        return r;
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext c, List<Component> out, TooltipFlag f) {
        out.add(Component.translatable("item.shinobipath.kubikiribocho.desc").withStyle(ChatFormatting.DARK_RED));
    }
}
