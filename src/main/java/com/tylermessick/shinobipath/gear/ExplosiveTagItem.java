package com.tylermessick.shinobipath.gear;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/** Stick to a block (waits for your sign) or a body (3 s fuse). Sneak-use in the air is the hand sign that sets them all off. */
public class ExplosiveTagItem extends Item {
    public ExplosiveTagItem(Properties p) { super(p); }

    @Override
    public InteractionResult useOn(UseOnContext c) {
        Player p = c.getPlayer();
        if (p != null && p.isShiftKeyDown()) return InteractionResult.PASS;
        if (!c.getLevel().isClientSide) {
            ExplosiveTagEntity.placeAt(c.getLevel(), c.getClickLocation(), c.getClickedFace(), p, -1);
            c.getItemInHand().consume(1, p);
        }
        return InteractionResult.sidedSuccess(c.getLevel().isClientSide);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player p, LivingEntity target, InteractionHand hand) {
        if (!p.level().isClientSide) {
            ExplosiveTagEntity.attachTo(p.level(), target, p, 60);
            stack.consume(1, p);
        }
        return InteractionResult.sidedSuccess(p.level().isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack stack = p.getItemInHand(hand);
        if (!p.isShiftKeyDown()) return InteractionResultHolder.pass(stack);
        if (level instanceof ServerLevel sl) {
            int n = ExplosiveTagEntity.detonateOwned(sl, p);
            p.displayClientMessage(Component.translatable(n > 0 ? "shinobipath.tag.release" : "shinobipath.tag.none", n), true);
        }
        p.swing(hand, true);
        p.getCooldowns().addCooldown(this, 10);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
