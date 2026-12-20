package com.tylermessick.shinobipath.invasion;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.core.Chakra;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.ShinobiData;
import com.tylermessick.shinobipath.entity.SpellFx;
import com.tylermessick.shinobipath.move.Fx;
import com.tylermessick.shinobipath.move.Scheduler;
import com.tylermessick.shinobipath.move.war.Dims;
import com.tylermessick.shinobipath.move.war.WarExecs08;
import com.tylermessick.shinobipath.village.Bosses;
import com.tylermessick.shinobipath.village.Missions;
import com.tylermessick.shinobipath.village.NinjaFoe;
import com.tylermessick.shinobipath.village.Role;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.List;
import java.util.Set;

/**
 * 0.8 war systems (GDD: Allied Shinobi Forces, Pure Land, Reanimated shinobi, Chakra Receivers, God tree seed):
 * <ul>
 *   <li>Pure Land: a shinobi who falls during a war mission wakes in a white land of light, hears a spirit mentor, and
 *   comes back to the battle with a power-up. Once per mission.</li>
 *   <li>Reanimated shinobi reform from ash when killed, unless they were sealed: cast any Fuinjutsu near them, or stick a
 *   Sealing Tag on them, and the next killing blow is final.</li>
 *   <li>Chakra Receiver: throw a black rod that pins a target and cuts a shinobi off from their chakra. Held in the off hand
 *   it soaks up part of every jutsu that hits you.</li>
 *   <li>God Tree Seed (Ten-Tails raid): rerolls your rare ability.</li>
 *   <li>Ancient War Fan (Old Ghost): a Gunbai that also sends a burning gale.</li>
 * </ul>
 */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID)
public final class War08 {
    private War08() {}

    /** Missions that count as the war: falling in one sends you to the Pure Land. */
    public static final Set<String> WAR = Set.of("war_front", "ten_tails", "old_ghost");

    static void say(Player p, String key, ChatFormatting c, Object... a) { p.displayClientMessage(Component.translatable(key, a).withStyle(c), false); }

    // ------------------------------------------------------------- Pure Land

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    static void onDeath(LivingDeathEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || Dims.inPocket(p) || !com.tylermessick.shinobipath.core.Versions.live("0.8")) return;
        CompoundTag m = Missions.active(p);
        if (m == null || !WAR.contains(m.getString("kind")) || m.getBoolean("pure")) return;
        e.setCanceled(true);
        m.putBoolean("pure", true);
        p.setHealth(p.getMaxHealth());
        p.removeAllEffects();
        p.clearFire();
        if (!Dims.send(p, Dims.PURE_LAND, new Vec3(0.5, 64, 6.5), 260)) return;
        say(p, "pure.shinobipath.arrive", ChatFormatting.WHITE);
        String[] lines = {"pure.shinobipath.mentor1", "pure.shinobipath.mentor2", "pure.shinobipath.mentor3"};
        for (int i = 0; i < lines.length; i++) {
            String key = lines[i];
            Scheduler.schedule(40 + i * 70, () -> { if (p.isAlive() && Dims.inPocket(p)) say(p, key, ChatFormatting.AQUA); });
        }
        Scheduler.schedule(264, () -> {
            if (!p.isAlive()) return;
            p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 3600, 1));
            p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 3600, 0));
            p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 400, 1));
            ShinobiData d = p.getData(ModAttachments.SHINOBI);
            d.chakra = Chakra.max(d);
            Chakra.sync(p, true);
            if (p.level() instanceof ServerLevel sl) Bosses.fxPublic(sl, "pure_return", p, 60);
            say(p, "pure.shinobipath.back", ChatFormatting.GOLD);
        });
    }

    // ------------------------------------------------------------- Reanimated shinobi

    static final String SEAL = "shinobipath_seal_until";

    public static boolean sealable(NinjaFoe f) { return f.getPersistentData().getLong(SEAL) >= f.level().getGameTime(); }

    static void mark(NinjaFoe f, int ticks) {
        f.getPersistentData().putLong(SEAL, f.level().getGameTime() + ticks);
        if (f.level() instanceof ServerLevel sl) Bosses.fxPublic(sl, "seal_mark", f, ticks);
    }

    /** Any Fuinjutsu cast near reanimated foes opens them to sealing for five seconds. */
    public static void sealWindow(ServerPlayer p) {
        for (NinjaFoe f : p.level().getEntitiesOfClass(NinjaFoe.class, p.getBoundingBox().inflate(10), f -> f.role() == Role.REANIMATED))
            mark(f, 100);
    }

    /** A reanimated foe took a killing blow without a seal on it: ash swirls and it stands up whole. */
    public static boolean reform(NinjaFoe f) {
        if (f.role() != Role.REANIMATED || sealable(f) || !(f.level() instanceof ServerLevel sl)) return false;
        f.setHealth(f.getMaxHealth());
        Bosses.fxAt(sl, "ash_reform", f.position().add(0, 1, 0), 1.2f, 30);
        sl.playSound(null, f.blockPosition(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.HOSTILE, 1.2f, 0.6f);
        if (f.getPersistentData().getInt("shinobipath_reforms") % 3 == 0)
            for (ServerPlayer p : sl.getEntitiesOfClass(ServerPlayer.class, f.getBoundingBox().inflate(24)))
                p.displayClientMessage(Component.translatable("war.shinobipath.reanimated.reform").withStyle(ChatFormatting.GRAY), true);
        f.getPersistentData().putInt("shinobipath_reforms", f.getPersistentData().getInt("shinobipath_reforms") + 1);
        return true;
    }

    /** Sealing Tag: stick it on a reanimated foe. Under a third of its health it's sealed on the spot; otherwise the next kill is final. */
    public static final class SealingTag extends Item {
        public SealingTag(Properties p) { super(p); }

        @Override
        public InteractionResult interactLivingEntity(ItemStack s, Player p, LivingEntity target, InteractionHand hand) {
            if (!(target instanceof NinjaFoe f) || f.role() != Role.REANIMATED) return InteractionResult.PASS;
            if (p.level() instanceof ServerLevel sl) {
                if (f.getHealth() < f.getMaxHealth() * 0.34f) {
                    Bosses.fxAt(sl, "seal_bind", f.position().add(0, 1, 0), 1.4f, 30);
                    f.getPersistentData().putLong(SEAL, sl.getGameTime() + 20);
                    f.hurt(p.damageSources().playerAttack(p), f.getMaxHealth() * 4);
                    say(p, "war.shinobipath.reanimated.sealed", ChatFormatting.GOLD);
                } else {
                    mark(f, 200);
                    say(p, "war.shinobipath.reanimated.tagged", ChatFormatting.YELLOW);
                }
                sl.playSound(null, f.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1f, 0.6f);
                if (!p.getAbilities().instabuild) s.shrink(1);
            }
            return InteractionResult.sidedSuccess(p.level().isClientSide);
        }

        @Override
        public void appendHoverText(ItemStack s, TooltipContext c, List<Component> out, TooltipFlag f) {
            out.add(Component.translatable("item.shinobipath.sealing_tag.desc").withStyle(ChatFormatting.GRAY));
        }
    }

    // ------------------------------------------------------------- Chakra Receiver

    public static final class ChakraReceiver extends Item {
        public ChakraReceiver(Properties p) { super(p); }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
            ItemStack s = p.getItemInHand(hand);
            if (level instanceof ServerLevel sl) {
                LivingEntity t = Fx.lookTarget(p, p.getLookAngle(), 24);
                Vec3 eye = p.getEyePosition(), end = t != null ? t.position().add(0, t.getBbHeight() * 0.6, 0) : Fx.rayEnd(p, 24);
                SpellFx fx = SpellFx.create(sl, "chakra_rod", "chakra_receiver", eye.add(p.getLookAngle().scale(0.6)));
                fx.setDir(end.subtract(eye).normalize());
                fx.setLen((float) eye.distanceTo(end));
                fx.setSize(1f).setLife(16);
                sl.addFreshEntity(fx);
                if (t != null) {
                    t.hurt(p.damageSources().playerAttack(p), 5f);
                    Fx.root(t, 60);
                    t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 3));
                    if (t instanceof ServerPlayer tp) {
                        WarExecs08.SEALED.merge(tp.getUUID(), sl.getGameTime() + 100, Math::max);
                        tp.displayClientMessage(Component.translatable("item.shinobipath.chakra_receiver.pinned").withStyle(ChatFormatting.DARK_GRAY), true);
                    }
                    Bosses.fxPublic(sl, "rod_pinned", t, 60);
                }
                sl.playSound(null, p.blockPosition(), SoundEvents.TRIDENT_THROW.value(), SoundSource.PLAYERS, 0.8f, 0.7f);
                s.hurtAndBreak(1, p, hand == InteractionHand.MAIN_HAND ? net.minecraft.world.entity.EquipmentSlot.MAINHAND : net.minecraft.world.entity.EquipmentSlot.OFFHAND);
            }
            p.getCooldowns().addCooldown(this, 80);
            p.swing(hand, true);
            return InteractionResultHolder.sidedSuccess(s, level.isClientSide);
        }

        @Override
        public void appendHoverText(ItemStack s, TooltipContext c, List<Component> out, TooltipFlag f) {
            out.add(Component.translatable("item.shinobipath.chakra_receiver.desc").withStyle(ChatFormatting.GRAY));
        }
    }

    /** A Chakra Receiver in the off hand soaks up 30% of every jutsu that lands on you. */
    @SubscribeEvent
    static void onHurt(LivingIncomingDamageEvent e) {
        LivingEntity v = e.getEntity();
        if (!v.getOffhandItem().is(InvasionReg.CHAKRA_RECEIVER.get())) return;
        if (e.getSource().is(com.tylermessick.shinobipath.move.Hit.JUTSU) || e.getSource().is(com.tylermessick.shinobipath.move.Hit.JUTSU_PIERCE))
            e.setAmount(e.getAmount() * 0.7f);
    }

    // ------------------------------------------------------------- God Tree Seed

    public static final class GodTreeSeed extends Item {
        public GodTreeSeed(Properties p) { super(p); }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
            ItemStack s = p.getItemInHand(hand);
            if (p instanceof ServerPlayer sp && p.isShiftKeyDown()) {
                ShinobiData d = sp.getData(ModAttachments.SHINOBI);
                if (!d.rareRolled) {
                    say(sp, "item.shinobipath.god_tree_seed.none", ChatFormatting.GRAY);
                    return InteractionResultHolder.fail(s);
                }
                if (d.rare != null) com.tylermessick.shinobipath.rare.Unique.release(sp.server, d.rare.getPath(), sp.getUUID());
                com.tylermessick.shinobipath.rare.RareRolls.roll(sp, d, sp.getRandom());
                Bosses.fxPublic((ServerLevel) level, "seed_bloom", sp, 50);
                level.playSound(null, sp.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.2f, 0.6f);
                if (!sp.getAbilities().instabuild) s.shrink(1);
                return InteractionResultHolder.consume(s);
            }
            if (!level.isClientSide) say(p, "item.shinobipath.god_tree_seed.hint", ChatFormatting.GRAY);
            return InteractionResultHolder.pass(s);
        }

        @Override
        public boolean isFoil(ItemStack s) { return true; }

        @Override
        public void appendHoverText(ItemStack s, TooltipContext c, List<Component> out, TooltipFlag f) {
            out.add(Component.translatable("item.shinobipath.god_tree_seed.desc").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }

    // ------------------------------------------------------------- Ancient War Fan

    public static final class AncientFan extends WarItems.Gunbai {
        public AncientFan(Properties p) { super(p); }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
            InteractionResultHolder<ItemStack> r = super.use(level, p, hand);
            if (level instanceof ServerLevel sl) {
                Vec3 dir = Fx.flat(p.getLookAngle()), from = p.position().add(0, 1, 0);
                Bosses.fx(sl, "fan_gale", from.add(dir), 14f, 20, dir);
                for (LivingEntity e : Fx.line(sl, from, from.add(dir.scale(14)), 2.2, p)) {
                    e.hurt(p.damageSources().playerAttack(p), 10f);
                    e.igniteForSeconds(5);
                    Fx.knock(e, dir.add(0, 0.3, 0), 1.4);
                }
                sl.playSound(null, p.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1f, 0.6f);
            }
            return r;
        }

        @Override
        public void appendHoverText(ItemStack s, TooltipContext c, List<Component> out, TooltipFlag f) {
            out.add(Component.translatable("item.shinobipath.ancient_fan.desc").withStyle(ChatFormatting.GRAY));
        }
    }

    // ------------------------------------------------------------- Allied Shinobi Forces headband

    public static final class AlliedHeadband extends ArmorItem {
        public AlliedHeadband(Properties p) { super(com.tylermessick.shinobipath.gear.GearReg.ALLIED, Type.HELMET, p.durability(Type.HELMET.getDurability(30))); }

        @Override
        public void appendHoverText(ItemStack s, TooltipContext c, List<Component> out, TooltipFlag f) {
            out.add(Component.translatable("item.shinobipath.allied_headband.desc").withStyle(ChatFormatting.GRAY));
        }
    }

    /** Rinnegan awakening from a fragment (sneak-use): one chance in three, if nobody else holds the Rinnegan. */
    public static void awaken(ServerPlayer p, ItemStack s) {
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        var id = ShinobiPath.id("rinnegan");
        if (id.equals(d.rare)) { say(p, "item.shinobipath.rinnegan_fragment.have", ChatFormatting.GRAY); return; }
        if (com.tylermessick.shinobipath.rare.Unique.held(p.server, "rinnegan", p.getUUID())) { say(p, "item.shinobipath.rinnegan_fragment.dark", ChatFormatting.DARK_GRAY); return; }
        if (!p.getAbilities().instabuild) s.shrink(1);
        if (p.getRandom().nextInt(3) != 0) {
            say(p, "item.shinobipath.rinnegan_fragment.crumble", ChatFormatting.GRAY);
            p.level().playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.PLAYERS, 1f, 0.5f);
            return;
        }
        if (d.rare != null) com.tylermessick.shinobipath.rare.Unique.release(p.server, d.rare.getPath(), p.getUUID());
        com.tylermessick.shinobipath.rare.RareRolls.set(p, d, id);
        if (p.level() instanceof ServerLevel sl) Bosses.fxPublic(sl, "rinnegan_wake", p, 60);
    }

    /** Old Ghost reward: a Rinnegan holder opens every path at once; anyone else gets a fragment. */
    public static ItemStack rinneganBoost(ServerPlayer p) {
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        if (ShinobiPath.id("rinnegan").equals(d.rare)) {
            d.rareStage = Math.max(d.rareStage, 2);
            say(p, "war.shinobipath.ghost.boost", ChatFormatting.LIGHT_PURPLE);
            Chakra.sync(p, true);
            return ItemStack.EMPTY;
        }
        return new ItemStack(InvasionReg.RINNEGAN_FRAGMENT.get());
    }

    static boolean unused(Entity e) { return e == null; }
}
