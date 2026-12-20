package com.tylermessick.shinobipath.gear;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Fast, low damage. Sneak-throw is Shadow Shuriken: a second star flies hidden directly behind the first (GDD: Thrown tools). */
public class ShurikenItem extends Item {
    public ShurikenItem(Properties p) { super(p); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack stack = p.getItemInHand(hand);
        boolean shadow = p.isShiftKeyDown() && (stack.getCount() >= 2 || p.getAbilities().instabuild);
        level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.5f, 1.8f + level.random.nextFloat() * 0.2f);
        if (!level.isClientSide) {
            for (int i = 0; i < (shadow ? 2 : 1); i++) {
                ThrownTool t = new ThrownTool(GearReg.THROWN_SHURIKEN.get(), p, level, stack.copyWithCount(1));
                t.shootFromRotation(p, p.getXRot(), p.getYRot(), 0f, 3.0f, i == 0 ? 0.4f : 0f);
                t.setBaseDamage(1.15);
                if (i == 1) {
                    // the hidden star trails the first by a few ticks along the same line
                    t.setPos(t.position().subtract(t.getDeltaMovement().scale(0.35)));
                    t.setShadow(true);
                }
                if (p.getAbilities().instabuild) t.pickup = net.minecraft.world.entity.projectile.AbstractArrow.Pickup.CREATIVE_ONLY;
                level.addFreshEntity(t);
            }
        }
        p.getCooldowns().addCooldown(this, 5);
        p.swing(hand, true);
        stack.consume(shadow ? 2 : 1, p);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
