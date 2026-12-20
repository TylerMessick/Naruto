package com.tylermessick.shinobipath.gear;

import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Ninja Wire (GDD): use to fire a grappling line that pulls you to where it bites (use again or sneak to let go).
 * Sneak-use on the top of a block to string a tripwire there; it uses up one wire.
 */
public class NinjaWireItem extends Item {
    public NinjaWireItem(Properties p) { super(p); }

    @Override
    public InteractionResult useOn(UseOnContext c) {
        Player p = c.getPlayer();
        if (p == null || !p.isShiftKeyDown() || c.getClickedFace() != Direction.UP) return InteractionResult.PASS;
        Level level = c.getLevel();
        Vec3 at = Vec3.atBottomCenterOf(c.getClickedPos().above());
        if (!level.getBlockState(c.getClickedPos().above()).canBeReplaced()) return InteractionResult.FAIL;
        if (!level.getEntitiesOfClass(WireTrap.class, new AABB(at, at).inflate(0.4)).isEmpty()) return InteractionResult.FAIL;
        if (!level.isClientSide) {
            level.addFreshEntity(WireTrap.place(level, at, p.getDirection(), p));
            level.playSound(null, at.x, at.y, at.z, SoundEvents.TRIPWIRE_ATTACH, SoundSource.BLOCKS, 1f, 1f);
            c.getItemInHand().consume(1, p);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack stack = p.getItemInHand(hand);
        if (!level.isClientSide) {
            var mine = level.getEntitiesOfClass(WireHook.class, p.getBoundingBox().inflate(WireHook.REACH + 6), h -> h.getOwner() == p);
            if (!mine.isEmpty()) mine.forEach(h -> h.discard());
            else {
                level.addFreshEntity(new WireHook(level, p));
                level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.FISHING_BOBBER_THROW, SoundSource.PLAYERS, 0.8f, 1.4f);
            }
        }
        p.getCooldowns().addCooldown(this, 6);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
