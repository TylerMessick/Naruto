package com.tylermessick.shinobipath.gear;

import com.tylermessick.shinobipath.core.Chakra;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.ShinobiData;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** A big bowl: full hunger, a quarter of your chakra back and slow regeneration. */
public class RamenItem extends Item {
    public RamenItem(Properties p) { super(p); }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity e) {
        if (e instanceof ServerPlayer sp) {
            ShinobiData d = sp.getData(ModAttachments.SHINOBI);
            d.chakra = Math.min(Chakra.max(d), d.chakra + Chakra.max(d) * 0.25f);
            Chakra.sync(sp, true);
            sp.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 0));
        }
        return super.finishUsingItem(stack, level, e);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> out, TooltipFlag flag) {
        out.add(Component.translatable("item.shinobipath.ichiraku_ramen.desc").withStyle(ChatFormatting.GRAY));
    }
}
