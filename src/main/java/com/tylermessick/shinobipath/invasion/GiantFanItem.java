package com.tylermessick.shinobipath.invasion;

import com.tylermessick.shinobipath.entity.SpellFx;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Giant Iron Fan: held in either hand it carries Wind jutsu half again as far (range, length and radius), and a swing
 * of it throws a gale that shoves everything in front of you back.
 */
public class GiantFanItem extends Item {
    public GiantFanItem(Properties p) { super(p); }

    /** True when this caster holds the fan in either hand. */
    public static boolean held(LivingEntity e) {
        return e != null && (e.getMainHandItem().getItem() instanceof GiantFanItem || e.getOffhandItem().getItem() instanceof GiantFanItem);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack s = p.getItemInHand(hand);
        if (level instanceof ServerLevel sl) {
            Vec3 look = p.getLookAngle();
            Vec3 c = p.getEyePosition().add(look.scale(3));
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().expandTowards(look.scale(9)).inflate(2),
                    e -> e != p && e.isAlive() && e.position().subtract(p.position()).normalize().dot(look) > 0.55)) {
                e.push(look.x * 1.8, 0.45, look.z * 1.8);
                e.hurtMarked = true;
                e.hurt(sl.damageSources().playerAttack(p), 3f);
            }
            SpellFx fx = SpellFx.create(sl, "blade_flow_wind", "wind", c);
            fx.setSize(3.2f).setLife(10);
            fx.setDir(look);
            sl.addFreshEntity(fx);
            sl.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.BREEZE_WIND_CHARGE_BURST, SoundSource.PLAYERS, 0.9f, 0.8f);
            p.getCooldowns().addCooldown(this, 30);
            s.hurtAndBreak(1, p, LivingEntity.getSlotForHand(hand));
        }
        p.swing(hand, true);
        return InteractionResultHolder.sidedSuccess(s, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext c, List<Component> out, TooltipFlag f) {
        out.add(Component.translatable("item.shinobipath.giant_fan.desc").withStyle(ChatFormatting.GRAY));
    }
}
