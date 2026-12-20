package com.tylermessick.shinobipath.gear;

import com.tylermessick.shinobipath.core.Chakra;
import com.tylermessick.shinobipath.core.Element;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.ShinobiData;
import com.tylermessick.shinobipath.entity.SpellFx;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.phys.Vec3;

/**
 * Chakra Blade, the trench knife (GDD: Melee weapons): a fast knife, best in both hands. It carries your chakra nature
 * on every hit for 1 chakra: Wind lengthens the edge, so the cut also reaches whatever stands just behind the target;
 * Lightning numbs the target (slowed and weakened for a moment). Without either nature it is a plain knife.
 */
public class ChakraBladeItem extends SwordItem {
    public ChakraBladeItem(Properties p) { super(GearReg.CHAKRA_METAL, p); }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        boolean r = super.hurtEnemy(stack, target, attacker);
        if (!(attacker instanceof Player p) || !(p.level() instanceof ServerLevel sl)) return r;
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        boolean wind = d.hasElement(Element.WIND), bolt = d.hasElement(Element.LIGHTNING);
        if (!wind && !bolt) return r;
        if (!Chakra.spend(p, d, 1f)) return r;
        Vec3 look = p.getLookAngle();
        if (wind) {
            Vec3 c = target.position().add(look.x * 1.6, 0, look.z * 1.6);
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().move(look.x * 1.6, 0, look.z * 1.6).inflate(0.8),
                    e -> e != p && e != target && e.isAlive())) {
                e.hurt(sl.damageSources().playerAttack(p), 4f);
            }
            SpellFx fx = SpellFx.create(sl, "blade_flow_wind", "chakra_blade", target.position().add(0, target.getBbHeight() * 0.55, 0));
            fx.setSize(1.6f).setLife(8);
            fx.setDir(look);
            sl.addFreshEntity(fx);
            sl.playSound(null, c.x, c.y, c.z, SoundEvents.BREEZE_SHOOT, SoundSource.PLAYERS, 0.5f, 1.6f);
        }
        if (bolt) {
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 24, 2));
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 24, 0));
            SpellFx fx = SpellFx.create(sl, "blade_flow_lightning", "chakra_blade", target.position().add(0, target.getBbHeight() * 0.55, 0));
            fx.setSize(1.2f).setLife(6);
            fx.setDir(look);
            sl.addFreshEntity(fx);
            sl.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.COPPER_BULB_TURN_ON, SoundSource.PLAYERS, 0.8f, 1.8f);
        }
        return r;
    }
}
