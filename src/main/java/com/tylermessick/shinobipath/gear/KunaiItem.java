package com.tylermessick.shinobipath.gear;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.Level;

/** A fast dagger that throws on use. With an Explosive Tag in the other hand, the thrown kunai carries it (GDD: Thrown tools). */
public class KunaiItem extends Item {
    public KunaiItem(Properties p) { super(p); }

    static ItemAttributeModifiers attributes() {
        return ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_ID, 3.5, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_ID, -1.6, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .build();
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack stack = p.getItemInHand(hand);
        ItemStack other = p.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        boolean tagged = other.is(GearReg.EXPLOSIVE_TAG.get());
        level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.TRIDENT_THROW.value(), SoundSource.PLAYERS, 0.6f, 1.6f + level.random.nextFloat() * 0.2f);
        if (!level.isClientSide) {
            ThrownTool t = new ThrownTool(GearReg.THROWN_KUNAI.get(), p, level, stack.copyWithCount(1));
            t.shootFromRotation(p, p.getXRot(), p.getYRot(), 0f, 2.4f, 0.6f);
            t.setBaseDamage(2.2);
            if (tagged) {
                t.setTagged(true);
                if (!p.getAbilities().instabuild) other.shrink(1);
            }
            if (p.getAbilities().instabuild) t.pickup = net.minecraft.world.entity.projectile.AbstractArrow.Pickup.CREATIVE_ONLY;
            level.addFreshEntity(t);
        }
        p.getCooldowns().addCooldown(this, 8);
        p.swing(hand, true);
        stack.consume(1, p);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
