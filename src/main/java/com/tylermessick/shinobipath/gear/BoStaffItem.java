package com.tylermessick.shinobipath.gear;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.phys.Vec3;

/**
 * Bo staff (GDD: Melee weapons): long reach (+1.5 blocks), heavy knockback, and every full-strength swing sweeps the
 * whole arc in front of you, hitting everyone there.
 */
public class BoStaffItem extends SwordItem {
    static final ResourceLocation REACH = com.tylermessick.shinobipath.ShinobiPath.id("bo_staff_reach");

    public BoStaffItem(Properties p) { super(Tiers.IRON, p.attributes(attributes())); }

    static ItemAttributeModifiers attributes() {
        return ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_ID, 4.0, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_ID, -2.5, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ENTITY_INTERACTION_RANGE, new AttributeModifier(REACH, 1.5, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_KNOCKBACK, new AttributeModifier(REACH, 0.8, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .build();
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        boolean r = super.hurtEnemy(stack, target, attacker);
        if (attacker instanceof Player p && p.level() instanceof ServerLevel sl && p.getAttackStrengthScale(0.5f) > 0.85f) {
            Vec3 look = p.getLookAngle().multiply(1, 0, 1).normalize();
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(4.5, 1, 4.5), e -> e != p && e != target && e.isAlive())) {
                Vec3 to = e.position().subtract(p.position()).multiply(1, 0, 1);
                if (to.length() > 4.5 || to.normalize().dot(look) < 0.3) continue;
                e.hurt(sl.damageSources().playerAttack(p), 4f);
                e.knockback(0.6, -to.x, -to.z);
            }
            com.tylermessick.shinobipath.village.Bosses.fx(sl, "block_sweep", new net.minecraft.world.phys.Vec3(p.getX() + look.x * 2, p.getY(0.6), p.getZ() + look.z * 2), 1.2f, 6, look);
        }
        return r;
    }
}
