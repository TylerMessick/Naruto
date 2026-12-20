package com.tylermessick.shinobipath.gear;

import com.tylermessick.shinobipath.core.Chakra;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.ShinobiData;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** Ninja pills (GDD: Food): soldier pills restore chakra on a 60 s cooldown, food pills stamina, blood pills health. */
public class PillItem extends Item {
    public enum Kind { SOLDIER, FOOD, BLOOD }

    public final Kind kind;

    public PillItem(Kind kind, Properties p) {
        super(p);
        this.kind = kind;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack stack = p.getItemInHand(hand);
        level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, 0.6f, 1.6f);
        if (p instanceof ServerPlayer sp) {
            ShinobiData d = sp.getData(ModAttachments.SHINOBI);
            switch (kind) {
                case SOLDIER -> {
                    d.chakra = Math.min(Chakra.max(d), d.chakra + Chakra.max(d) * 0.4f);
                    d.exhaustedUntil = 0;
                    Chakra.sync(sp, true);
                }
                case FOOD -> {
                    p.getFoodData().eat(6, 0.8f);
                    p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 0));
                }
                case BLOOD -> p.heal(8);
            }
        }
        p.getCooldowns().addCooldown(this, kind == Kind.SOLDIER ? 1200 : 200);
        stack.consume(1, p);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> out, TooltipFlag flag) {
        out.add(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
    }
}
