package com.tylermessick.shinobipath.gear;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Throws the Fuma Shuriken. It curves right; sneak to curve it left. It comes back to you. */
public class FumaShurikenItem extends Item {
    public FumaShurikenItem(Properties p) { super(p); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack stack = p.getItemInHand(hand);
        level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.9f, 0.6f);
        if (!level.isClientSide) level.addFreshEntity(new FumaEntity(level, p, stack, p.isShiftKeyDown()));
        p.getCooldowns().addCooldown(this, 20);
        p.swing(hand, true);
        if (!p.getAbilities().instabuild) stack.shrink(1);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
