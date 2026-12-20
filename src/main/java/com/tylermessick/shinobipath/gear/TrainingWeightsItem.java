package com.tylermessick.shinobipath.gear;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.core.Progression;
import com.tylermessick.shinobipath.data.JutsuDef;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Weighted training gear (GDD: Armor and gear). Use to strap the weights on: 25% slower, but taijutsu mastery comes 50%
 * faster and moving around under the weight earns XP. Use again to take them off; after a minute or more of wearing
 * them you get a 15 s burst of speed, jump and strength. The weights stay strapped on until you take them off.
 */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID)
public class TrainingWeightsItem extends Item {
    static final String KEY = "shinobipath_weights";
    static final ResourceLocation SLOW = ShinobiPath.id("training_weights");

    public TrainingWeightsItem(Properties p) { super(p); }

    public static boolean worn(Player p) { return p.getPersistentData().contains(KEY); }

    /** Mastery multiplier for a cast or hit of this jutsu. */
    public static int mastery(Player p, JutsuDef j, int base) {
        return worn(p) && "taijutsu".equals(j.category()) ? base * 3 / 2 : base;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack stack = p.getItemInHand(hand);
        if (level.isClientSide) return InteractionResultHolder.success(stack);
        if (worn(p)) {
            long since = p.getPersistentData().getLong(KEY);
            p.getPersistentData().remove(KEY);
            apply(p, false);
            if (level.getGameTime() - since >= 20 * 60) {
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 300, 1));
                p.addEffect(new MobEffectInstance(MobEffects.JUMP, 300, 1));
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 300, 0));
                p.displayClientMessage(Component.translatable("item.shinobipath.training_weights.burst").withStyle(ChatFormatting.GOLD), true);
                level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.4f, 1.6f);
            } else {
                p.displayClientMessage(Component.translatable("item.shinobipath.training_weights.off"), true);
            }
        } else {
            p.getPersistentData().putLong(KEY, level.getGameTime());
            apply(p, true);
            p.displayClientMessage(Component.translatable("item.shinobipath.training_weights.on"), true);
            level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.PLAYERS, 0.8f, 0.7f);
        }
        return InteractionResultHolder.success(stack);
    }

    static void apply(Player p, boolean on) {
        AttributeInstance a = p.getAttribute(Attributes.MOVEMENT_SPEED);
        if (a == null) return;
        if (on && !a.hasModifier(SLOW)) a.addPermanentModifier(new AttributeModifier(SLOW, -0.25, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        if (!on) a.removeModifier(SLOW);
    }

    @SubscribeEvent
    static void onTick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || p.tickCount % 20 != 0) return;
        boolean w = worn(p);
        apply(p, w);
        // a little XP for every few seconds of real movement under the weight
        if (w && p.tickCount % 100 == 0 && (p.isSprinting() || p.walkDist - p.walkDistO > 0.01f || p.getDeltaMovement().horizontalDistanceSqr() > 0.004)) {
            Progression.addXp(p, 6);
        }
    }
}
