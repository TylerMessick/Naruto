package com.tylermessick.shinobipath.item;

import com.tylermessick.shinobipath.move.Fx;
import com.tylermessick.shinobipath.move.NpcCast;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** The Sand Warden's gourd: aim at a foe and use it, and the sand inside grabs them (Sand Coffin). Twenty seconds to refill. */
public class SandGourdItem extends Item {
    public SandGourdItem(Properties p) { super(p); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player pl, InteractionHand hand) {
        ItemStack s = pl.getItemInHand(hand);
        if (!(pl instanceof ServerPlayer p)) return InteractionResultHolder.success(s);
        LivingEntity t = Fx.lookTarget(p, p.getLookAngle(), 20);
        if (t == null) {
            p.displayClientMessage(Component.translatable("item.shinobipath.sand_gourd.aim").withStyle(ChatFormatting.GRAY), true);
            return InteractionResultHolder.fail(s);
        }
        NpcCast.cast(p, "sand_coffin", t);
        p.getCooldowns().addCooldown(this, 400);
        return InteractionResultHolder.consume(s);
    }
}
