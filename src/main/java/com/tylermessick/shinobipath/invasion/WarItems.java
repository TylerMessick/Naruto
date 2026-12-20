package com.tylermessick.shinobipath.invasion;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.core.Chakra;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.ShinobiData;
import com.tylermessick.shinobipath.gear.GearReg;
import com.tylermessick.shinobipath.move.Fx;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** 0.7 war items: a Mangekyo user's eyes (Eternal Mangekyo), the Kamui scroll, the Gunbai and the Soul Coffin. */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID)
public final class WarItems {
    private WarItems() {}

    static void say(Player p, String key, ChatFormatting c, Object... args) { p.displayClientMessage(Component.translatable(key, args).withStyle(c), false); }

    /**
     * Another Mangekyo user's eyes. A Mangekyo holder who takes them gains the Eternal Mangekyo: eyesight is never spent
     * again, it's restored in full, and a third power awakens.
     */
    public static final class EyesItem extends Item {
        public EyesItem(Properties p) { super(p); }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player pl, InteractionHand hand) {
            ItemStack s = pl.getItemInHand(hand);
            if (!(pl instanceof ServerPlayer p)) return InteractionResultHolder.success(s);
            ShinobiData d = p.getData(ModAttachments.SHINOBI);
            if (d.mangekyo.isEmpty() || d.eternal()) {
                p.displayClientMessage(Component.translatable(d.eternal() ? "item.shinobipath.mangekyo_eyes.already" : "item.shinobipath.mangekyo_eyes.need").withStyle(ChatFormatting.GRAY), true);
                return InteractionResultHolder.fail(s);
            }
            List<String> pool = new ArrayList<>(MangekyoItem.POWERS);
            for (String have : d.mangekyo.split(",")) pool.remove(have);
            String extra = pool.isEmpty() ? null : pool.get(p.getRandom().nextInt(pool.size()));
            d.mangekyo = d.mangekyo + (extra == null ? "" : "," + extra) + ",eternal";
            d.eyesight = 100;
            say(p, "item.shinobipath.mangekyo_eyes.eternal", ChatFormatting.DARK_RED, extra == null ? Component.literal("-") : Component.translatable("jutsu.shinobipath." + extra));
            level.playSound(null, p.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 0.6f, 0.9f);
            if (!p.getAbilities().instabuild) s.shrink(1);
            Chakra.sync(p, true);
            return InteractionResultHolder.consume(s);
        }

        @Override
        public boolean isFoil(ItemStack s) { return true; }

        @Override
        public void appendHoverText(ItemStack s, TooltipContext c, List<Component> out, TooltipFlag f) {
            out.add(Component.translatable("item.shinobipath.mangekyo_eyes.desc").withStyle(ChatFormatting.DARK_RED));
        }
    }

    /** The Masked Man's scroll: a Mangekyo user who reads it adds Kamui to their eyes. */
    public static final class KamuiScroll extends Item {
        public KamuiScroll(Properties p) { super(p); }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player pl, InteractionHand hand) {
            ItemStack s = pl.getItemInHand(hand);
            if (!(pl instanceof ServerPlayer p)) return InteractionResultHolder.success(s);
            ShinobiData d = p.getData(ModAttachments.SHINOBI);
            if (d.mangekyo.isEmpty() || d.hasMangekyo("kamui")) {
                p.displayClientMessage(Component.translatable(d.mangekyo.isEmpty() ? "item.shinobipath.kamui_scroll.need" : "item.shinobipath.kamui_scroll.already").withStyle(ChatFormatting.GRAY), true);
                return InteractionResultHolder.fail(s);
            }
            d.mangekyo = d.mangekyo + ",kamui";
            say(p, "item.shinobipath.kamui_scroll.learned", ChatFormatting.DARK_PURPLE);
            level.playSound(null, p.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.8f, 0.6f);
            if (!p.getAbilities().instabuild) s.shrink(1);
            Chakra.sync(p, true);
            return InteractionResultHolder.consume(s);
        }

        @Override
        public void appendHoverText(ItemStack s, TooltipContext c, List<Component> out, TooltipFlag f) {
            out.add(Component.translatable("item.shinobipath.kamui_scroll.desc").withStyle(ChatFormatting.DARK_PURPLE));
        }
    }

    /** Players holding up the Gunbai, until game time. */
    static final Map<UUID, Long> RAISED = new ConcurrentHashMap<>();

    /** The Gunbai: a war fan. Use to raise it for a moment: jutsu and blows that land are thrown back at whoever sent them. */
    public static final class Gunbai extends SwordItem {
        public Gunbai(Properties p) { super(GearReg.CHAKRA_METAL, p); }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
            ItemStack s = p.getItemInHand(hand);
            if (level instanceof ServerLevel sl) {
                RAISED.put(p.getUUID(), sl.getGameTime() + 30);
                com.tylermessick.shinobipath.entity.SpellFx f = com.tylermessick.shinobipath.entity.SpellFx.create(sl, "gunbai_guard", "gunbai", p.position());
                f.setFollow(p);
                f.setSize(1f).setLife(30);
                sl.addFreshEntity(f);
                sl.playSound(null, p.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 0.8f, 0.7f);
            }
            p.getCooldowns().addCooldown(this, 200);
            p.swing(hand, true);
            return InteractionResultHolder.sidedSuccess(s, level.isClientSide);
        }

        @Override
        public void appendHoverText(ItemStack s, TooltipContext c, List<Component> out, TooltipFlag f) {
            out.add(Component.translatable("item.shinobipath.gunbai.desc").withStyle(ChatFormatting.GRAY));
        }
    }

    /** Soul Coffin: the sacrifice Impure World Reincarnation burns to raise an echo. */
    public static final class Coffin extends Item {
        public Coffin(Properties p) { super(p); }

        @Override
        public void appendHoverText(ItemStack s, TooltipContext c, List<Component> out, TooltipFlag f) {
            out.add(Component.translatable("item.shinobipath.soul_coffin.desc").withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    /** Uchiha Return: a raised Gunbai throws what hit it back at its sender. */
    @SubscribeEvent
    static void onHurt(LivingIncomingDamageEvent e) {
        LivingEntity v = e.getEntity();
        Long until = RAISED.get(v.getUUID());
        if (until == null || v.level().getGameTime() > until || !(e.getSource().getEntity() instanceof LivingEntity src) || src == v) return;
        float amount = e.getAmount();
        e.setCanceled(true);
        src.invulnerableTime = 0;
        src.hurt(v.damageSources().thorns(v), amount);
        Fx.knock(src, src.position().subtract(v.position()).normalize().add(0, 0.4, 0), 1.6);
        if (v.level() instanceof ServerLevel sl) sl.playSound(null, v.blockPosition(), SoundEvents.ANVIL_PLACE, SoundSource.PLAYERS, 0.6f, 1.6f);
    }

    /** When one Mangekyo user kills another, the fallen one's eyes can be taken. */
    @SubscribeEvent
    static void onDeath(LivingDeathEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer dead) || e.isCanceled() || !(e.getSource().getEntity() instanceof ServerPlayer killer)) return;
        if (dead.getData(ModAttachments.SHINOBI).mangekyo.isEmpty() || killer.getData(ModAttachments.SHINOBI).mangekyo.isEmpty()) return;
        dead.spawnAtLocation(new ItemStack(InvasionReg.MANGEKYO_EYES.get()));
    }
}
