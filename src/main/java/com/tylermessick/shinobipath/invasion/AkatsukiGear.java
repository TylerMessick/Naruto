package com.tylermessick.shinobipath.invasion;

import com.tylermessick.shinobipath.core.Chakra;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.ShinobiData;
import com.tylermessick.shinobipath.gear.GearReg;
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
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** Akatsuki boss drops (GDD 0.5): the Clay Pouch, the Zealot's Scythe and Samehada. */
public final class AkatsukiGear {
    private AkatsukiGear() {}

    /** Clay Pouch: use to send three little clay birds at whatever you look at (no chakra), every few seconds. */
    public static final class ClayPouch extends Item {
        public ClayPouch(Properties p) { super(p); }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player pl, InteractionHand hand) {
            ItemStack s = pl.getItemInHand(hand);
            if (pl instanceof ServerPlayer p) {
                LivingEntity t = com.tylermessick.shinobipath.move.Fx.lookTarget(p, p.getLookAngle(), 30);
                NpcCast.cast(p, "exploding_clay_birds", t != null ? t : p);
                p.getCooldowns().addCooldown(this, 80);
                s.hurtAndBreak(1, p, LivingEntity.getSlotForHand(hand));
            }
            return InteractionResultHolder.sidedSuccess(s, level.isClientSide);
        }

        @Override
        public void appendHoverText(ItemStack s, TooltipContext c, List<Component> out, TooltipFlag f) {
            out.add(Component.translatable("item.shinobipath.clay_pouch.desc").withStyle(ChatFormatting.GRAY));
        }
    }

    /** The Zealot's triple-bladed scythe: hits also cut whoever stands just beside the target. */
    public static final class Scythe extends SwordItem {
        public Scythe(Properties p) { super(GearReg.CHAKRA_METAL, p); }

        @Override
        public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
            boolean r = super.hurtEnemy(stack, target, attacker);
            for (LivingEntity e : attacker.level().getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(2.2),
                    e -> e != attacker && e != target && e.isAlive())) e.hurt(attacker.damageSources().mobAttack(attacker), 5f);
            return r;
        }

        @Override
        public void appendHoverText(ItemStack s, TooltipContext c, List<Component> out, TooltipFlag f) {
            out.add(Component.translatable("item.shinobipath.zealot_scythe.desc").withStyle(ChatFormatting.GRAY));
        }
    }

    /** Samehada: the living blade shaves chakra off whatever it hits and gives it to you. */
    public static final class Samehada extends SwordItem {
        public Samehada(Properties p) { super(GearReg.CHAKRA_METAL, p); }

        @Override
        public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
            boolean r = super.hurtEnemy(stack, target, attacker);
            if (attacker instanceof ServerPlayer p) {
                ShinobiData d = p.getData(ModAttachments.SHINOBI);
                float gain = 6f;
                if (target instanceof ServerPlayer tp) {
                    ShinobiData td = tp.getData(ModAttachments.SHINOBI);
                    gain = Math.min(td.chakra, 12f);
                    td.chakra -= gain;
                    Chakra.sync(tp, false);
                }
                d.chakra = Math.min(Chakra.max(d), d.chakra + gain);
                Chakra.sync(p, false);
            }
            return r;
        }

        @Override
        public void appendHoverText(ItemStack s, TooltipContext c, List<Component> out, TooltipFlag f) {
            out.add(Component.translatable("item.shinobipath.samehada.desc").withStyle(ChatFormatting.GRAY));
        }
    }
}
