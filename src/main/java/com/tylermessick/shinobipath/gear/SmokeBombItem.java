package com.tylermessick.shinobipath.gear;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class SmokeBombItem extends Item {
    public SmokeBombItem(Properties p) { super(p); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack stack = p.getItemInHand(hand);
        level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 0.5f, 0.6f);
        if (!level.isClientSide) {
            SmokeBombEntity b = new SmokeBombEntity(level, p);
            b.setItem(stack.copyWithCount(1));
            b.shootFromRotation(p, p.getXRot(), p.getYRot(), 0f, 1.2f, 0.5f);
            level.addFreshEntity(b);
        }
        p.getCooldowns().addCooldown(this, 20);
        stack.consume(1, p);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
