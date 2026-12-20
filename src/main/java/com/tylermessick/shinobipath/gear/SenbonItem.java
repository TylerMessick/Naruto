package com.tylermessick.shinobipath.gear;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Silent needles (GDD: Senbon): three at once. They poison; sneak-throw aims for pressure points and paralyses instead. */
public class SenbonItem extends Item {
    public SenbonItem(Properties p) { super(p); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack stack = p.getItemInHand(hand);
        int n = p.getAbilities().instabuild ? 3 : Math.min(3, stack.getCount());
        if (!level.isClientSide) {
            for (int i = 0; i < n; i++) {
                ThrownTool t = new ThrownTool(GearReg.THROWN_SENBON.get(), p, level, stack.copyWithCount(1));
                t.shootFromRotation(p, p.getXRot(), p.getYRot() + (i - (n - 1) / 2f) * 2.5f, 0f, 3.4f, 0.2f);
                t.setBaseDamage(0.55);
                t.setParalyze(p.isShiftKeyDown());
                t.setSilent(true);
                if (p.getAbilities().instabuild) t.pickup = net.minecraft.world.entity.projectile.AbstractArrow.Pickup.CREATIVE_ONLY;
                level.addFreshEntity(t);
            }
        }
        p.getCooldowns().addCooldown(this, 8);
        p.swing(hand, true);
        stack.consume(n, p);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
