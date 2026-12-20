package com.tylermessick.shinobipath.invasion;

import com.tylermessick.shinobipath.gear.GearReg;
import com.tylermessick.shinobipath.move.Fx;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * The remaining Swords of the Mist (GDD: Weapons, 0.6), sold by the Mist at Jonin: Hiramekarei, Kiba, Shibuki, Nuibari
 * and Kabutowari. All blocky items of our own design.
 */
public final class MistSwords {
    private MistSwords() {}

    static void tip(List<Component> out, String id) { out.add(Component.translatable("item.shinobipath." + id + ".desc").withStyle(ChatFormatting.GRAY)); }

    static void fx(ServerLevel l, String kind, Vec3 at, float size, int life) {
        com.tylermessick.shinobipath.entity.SpellFx f = com.tylermessick.shinobipath.entity.SpellFx.create(l, kind, "mist_sword", at);
        f.setSize(size).setLife(life);
        l.addFreshEntity(f);
    }

    /** Hiramekarei: use to switch between blade and hammer. The hammer hits much harder and crushes guards, but slower. */
    public static final class Hiramekarei extends SwordItem {
        public Hiramekarei(Properties p) { super(GearReg.CHAKRA_METAL, p); }

        static boolean hammer(ItemStack s) { return s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getBoolean("hammer"); }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
            ItemStack s = p.getItemInHand(hand);
            if (!level.isClientSide) {
                CompoundTag t = s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
                t.putBoolean("hammer", !t.getBoolean("hammer"));
                s.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
                p.displayClientMessage(Component.translatable(t.getBoolean("hammer") ? "item.shinobipath.hiramekarei.hammer" : "item.shinobipath.hiramekarei.blade")
                        .withStyle(ChatFormatting.AQUA), true);
                level.playSound(null, p.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.6f, 1.6f);
            }
            p.getCooldowns().addCooldown(this, 20);
            return InteractionResultHolder.sidedSuccess(s, level.isClientSide);
        }

        @Override
        public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
            boolean r = super.hurtEnemy(stack, target, attacker);
            if (hammer(stack) && target.level() instanceof ServerLevel sl) {
                target.invulnerableTime = 0;
                target.hurt(attacker.damageSources().mobAttack(attacker), 6f);
                if (target instanceof Player tp) tp.disableShield();
                Fx.knock(target, target.position().subtract(attacker.position()).normalize().add(0, 0.4, 0), 1.2);
                fx(sl, "chakra_hammer", target.position().add(0, 1, 0), 1.4f, 10);
            }
            return r;
        }

        @Override
        public void appendHoverText(ItemStack s, TooltipContext c, List<Component> out, TooltipFlag f) { tip(out, "hiramekarei"); }
    }

    /** Kiba: lightning blades. Each hit has a chance to call a bolt down on the target (it doesn't set fires). */
    public static final class Kiba extends SwordItem {
        public Kiba(Properties p) { super(GearReg.CHAKRA_METAL, p); }

        @Override
        public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
            boolean r = super.hurtEnemy(stack, target, attacker);
            if (target.level() instanceof ServerLevel sl && sl.random.nextInt(3) == 0) {
                LightningBolt b = net.minecraft.world.entity.EntityType.LIGHTNING_BOLT.create(sl);
                if (b != null) {
                    b.moveTo(target.position());
                    b.setVisualOnly(true);
                    sl.addFreshEntity(b);
                }
                target.invulnerableTime = 0;
                target.hurt(attacker.damageSources().lightningBolt(), 5f);
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 3));
            }
            return r;
        }

        @Override
        public void appendHoverText(ItemStack s, TooltipContext c, List<Component> out, TooltipFlag f) { tip(out, "kiba"); }
    }

    /** Shibuki: a blade wound with explosive tags. Every strong hit sets one off on the target (no block damage). */
    public static final class Shibuki extends SwordItem {
        public Shibuki(Properties p) { super(GearReg.CHAKRA_METAL, p); }

        @Override
        public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
            boolean r = super.hurtEnemy(stack, target, attacker);
            if (target.level() instanceof ServerLevel sl && attacker instanceof Player p && p.getAttackStrengthScale(0.5f) > 0.9f && !p.getCooldowns().isOnCooldown(this)) {
                Vec3 at = target.position().add(0, 1, 0);
                for (LivingEntity e : Fx.around(sl, at, 2.5, attacker)) {
                    e.invulnerableTime = 0;
                    e.hurt(attacker.damageSources().explosion(attacker, attacker), 7f);
                    Fx.knock(e, e.position().subtract(at).normalize().add(0, 0.5, 0), 1.1);
                }
                fx(sl, "clay_blast", at, 2.2f, 14);
                sl.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.8f, 1.3f);
                p.getCooldowns().addCooldown(this, 30);
            }
            return r;
        }

        @Override
        public void appendHoverText(ItemStack s, TooltipContext c, List<Component> out, TooltipFlag f) { tip(out, "shibuki"); }
    }

    /** Nuibari: use to thrust the needle through everything in a line and stitch them in place. */
    public static final class Nuibari extends SwordItem {
        public Nuibari(Properties p) { super(GearReg.CHAKRA_METAL, p); }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
            ItemStack s = p.getItemInHand(hand);
            if (level instanceof ServerLevel sl) {
                Vec3 from = p.getEyePosition(), to = from.add(p.getLookAngle().scale(12));
                for (LivingEntity e : Fx.line(sl, from, to, 1.0, p)) {
                    e.hurt(p.damageSources().playerAttack(p), 9f);
                    Fx.root(e, 50);
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 3));
                }
                com.tylermessick.shinobipath.entity.SpellFx f = com.tylermessick.shinobipath.entity.SpellFx.create(sl, "needle_thread", "mist_sword", from.add(0, -0.3, 0));
                f.setDir(p.getLookAngle());
                f.setLen(12);
                f.setSize(1f).setLife(30);
                sl.addFreshEntity(f);
                sl.playSound(null, p.blockPosition(), SoundEvents.TRIDENT_RIPTIDE_1.value(), SoundSource.PLAYERS, 0.8f, 1.5f);
            }
            p.getCooldowns().addCooldown(this, 80);
            p.swing(hand, true);
            return InteractionResultHolder.sidedSuccess(s, level.isClientSide);
        }

        @Override
        public void appendHoverText(ItemStack s, TooltipContext c, List<Component> out, TooltipFlag f) { tip(out, "nuibari"); }
    }

    /** Kabutowari: axe and hammer. Hits break shields and armor; use to slam the ground and shatter guards around you. */
    public static final class Kabutowari extends SwordItem {
        public Kabutowari(Properties p) { super(GearReg.CHAKRA_METAL, p); }

        @Override
        public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
            boolean r = super.hurtEnemy(stack, target, attacker);
            if (target instanceof Player tp) tp.disableShield();
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 0));
            return r;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
            ItemStack s = p.getItemInHand(hand);
            if (level instanceof ServerLevel sl) {
                for (LivingEntity e : Fx.around(sl, p.position(), 5, p)) {
                    e.hurt(p.damageSources().playerAttack(p), 10f);
                    if (e instanceof Player tp) tp.disableShield();
                    Fx.knock(e, e.position().subtract(p.position()).normalize().add(0, 0.6, 0), 1.3);
                }
                fx(sl, "summon_quake", p.position(), 5f, 16);
                sl.playSound(null, p.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.9f, 0.6f);
            }
            p.getCooldowns().addCooldown(this, 100);
            p.swing(hand, true);
            return InteractionResultHolder.sidedSuccess(s, level.isClientSide);
        }

        @Override
        public void appendHoverText(ItemStack s, TooltipContext c, List<Component> out, TooltipFlag f) { tip(out, "kabutowari"); }
    }
}
