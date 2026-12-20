package com.tylermessick.shinobipath.invasion;

import com.tylermessick.shinobipath.entity.SpellFx;
import com.tylermessick.shinobipath.gear.GearReg;
import com.tylermessick.shinobipath.move.Fx;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Kusanagi, the Grass-Cutter: a fast straight sword whose blade can shoot out eight blocks in a thrust (use). */
public class KusanagiItem extends SwordItem {
    public KusanagiItem(Properties p) { super(GearReg.CHAKRA_METAL, p); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack s = p.getItemInHand(hand);
        if (level instanceof ServerLevel sl) {
            Vec3 look = p.getLookAngle(), from = p.getEyePosition().subtract(0, 0.3, 0), to = from.add(look.scale(8));
            for (LivingEntity e : Fx.line(sl, from, to, 0.7, p)) {
                e.hurt(sl.damageSources().playerAttack(p), 11f);
                e.knockback(0.4, -look.x, -look.z);
            }
            SpellFx fx = SpellFx.create(sl, "kusanagi_thrust", "none", from);
            fx.setSize(1f).setLife(8);
            fx.setDir(look);
            fx.setLen(8f);
            sl.addFreshEntity(fx);
            sl.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.TRIDENT_THROW.value(), SoundSource.PLAYERS, 0.8f, 1.6f);
            p.getCooldowns().addCooldown(this, 40);
            s.hurtAndBreak(1, p, LivingEntity.getSlotForHand(hand));
        }
        p.swing(hand, true);
        return InteractionResultHolder.sidedSuccess(s, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext c, List<Component> out, TooltipFlag f) {
        out.add(Component.translatable("item.shinobipath.kusanagi.desc").withStyle(ChatFormatting.GRAY));
    }
}
