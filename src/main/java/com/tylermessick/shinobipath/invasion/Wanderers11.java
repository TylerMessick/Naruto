package com.tylermessick.shinobipath.invasion;

import com.tylermessick.shinobipath.core.Chakra;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.ShinobiData;
import com.tylermessick.shinobipath.gear.GearReg;
import com.tylermessick.shinobipath.move.Fx;
import com.tylermessick.shinobipath.move.NpcCast;
import com.tylermessick.shinobipath.move.Scheduler;
import com.tylermessick.shinobipath.village.Bosses;
import com.tylermessick.shinobipath.village.NinjaFoe;
import com.tylermessick.shinobipath.village.Role;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * The next generation (1.1; GDD: Momoshiki and Kinshiki stand-ins, Karma, scientific ninja tools). Two pale horned
 * wanderers come back to the ancient ruins:
 * <ul>
 *   <li>The Hollow Elder: huge and slow. Wide axe sweeps, and lines of chakra rods driven up out of the ground.</li>
 *   <li>The Hollow Heir: his palms drink every jutsu thrown at him and send it back, stronger. Fight him with blows,
 *   weapons and Sage Mode. Below half health he devours the Elder (if the Elder still stands) and grows stronger.</li>
 * </ul>
 * Whoever lands the killing blow on the Heir takes his Karma seal. Also here: the Chakra Gauntlet, a scientific ninja
 * tool that stores a jutsu from a scroll and fires it from chakra cartridges, no chakra of your own.
 */
public final class Wanderers11 {
    private Wanderers11() {}

    static CompoundTag tag(NinjaFoe f) {
        if (!f.getPersistentData().contains("shinobipath_wander")) f.getPersistentData().put("shinobipath_wander", new CompoundTag());
        return f.getPersistentData().getCompound("shinobipath_wander");
    }

    static void say(ServerLevel sl, NinjaFoe f, String key, ChatFormatting c) {
        for (ServerPlayer p : sl.getEntitiesOfClass(ServerPlayer.class, f.getBoundingBox().inflate(64)))
            p.displayClientMessage(Component.translatable("wander.shinobipath." + key).withStyle(c), false);
    }

    public static List<String> jutsu(NinjaFoe f) {
        if (f.role() == Role.HOLLOW_ELDER) return List.of();
        return tag(f).getBoolean("fed") ? List.of("great_fire_annihilation", "rasengan", "tailed_beast_bomb") : List.of("rasengan", "great_fireball");
    }

    public static void tick(NinjaFoe f) {
        if (f.allyOf != null || !(f.level() instanceof ServerLevel sl)) return;
        long now = sl.getGameTime();
        LivingEntity t = f.getTarget();
        if (f.role() == Role.HOLLOW_HEIR) {
            CompoundTag tg = tag(f);
            if (!tg.getBoolean("fed") && f.getHealth() < f.getMaxHealth() * 0.5f) feed(sl, f);
            // what he drank comes back out
            int stored = tg.getInt("stored");
            if (stored > 0 && t != null && now % 30 == 0) {
                tg.putInt("stored", stored - 1);
                float dmg = Math.min(30f, tg.getFloat("power") * 1.5f);
                Vec3 from = f.position().add(0, 1.4, 0), dir = t.position().add(0, 1, 0).subtract(from).normalize();
                Bosses.fx(sl, "heir_return", from, (float) from.distanceTo(t.position()), 12, dir);
                t.hurt(f.damageSources().indirectMagic(f, f), Math.max(8f, dmg));
            }
            return;
        }
        if (t == null || !t.isAlive()) return;
        // the Elder's axe and rods
        if (now % 80 == 0 && f.distanceTo(t) < 7) {
            Vec3 dir = Fx.flat(t.position().subtract(f.position()));
            Bosses.fx(sl, "elder_axe", f.position().add(0, 1.5, 0), 6f, 14, dir);
            for (LivingEntity e : Fx.cone(sl, f.position().add(0, 1, 0), dir, 80, 7, f)) {
                if (e instanceof NinjaFoe nf && nf.role() == Role.HOLLOW_HEIR) continue;
                e.hurt(f.damageSources().mobAttack(f), 20f);
                Fx.knock(e, dir.add(0, 0.4, 0), 1.5);
            }
            sl.playSound(null, f.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.5f, 0.4f);
        }
        if (now % 160 == 40) {
            Vec3 from = f.position(), dir = Fx.flat(t.position().subtract(from));
            List<Vec3> path = Fx.groundPath(sl, from.add(dir), dir, 20, 1.6);
            Bosses.fx(sl, "rod_line", from, 20f, 30, dir);
            Scheduler.schedule(14, () -> {
                if (!f.isAlive()) return;
                for (LivingEntity e : Fx.alongGround(sl, path, 1.1, 3, f)) {
                    if (e instanceof NinjaFoe nf && nf.role() == Role.HOLLOW_HEIR) continue;
                    e.hurt(f.damageSources().mobAttack(f), 12f);
                    Fx.root(e, 30);
                }
            });
        }
    }

    /** Below half: the Heir eats the Elder (if he still stands) and comes back stronger. */
    static void feed(ServerLevel sl, NinjaFoe heir) {
        CompoundTag tg = tag(heir);
        tg.putBoolean("fed", true);
        List<NinjaFoe> elders = sl.getEntitiesOfClass(NinjaFoe.class, heir.getBoundingBox().inflate(64), o -> o.role() == Role.HOLLOW_ELDER && o.isAlive() && o.allyOf == null);
        if (!elders.isEmpty()) {
            NinjaFoe e = elders.get(0);
            Bosses.fxAt(sl, "chakra_fruit", e.position().add(0, 1.5, 0), 1.5f, 40);
            e.discard();
            heir.setHealth(Math.min(heir.getMaxHealth(), heir.getHealth() + heir.getMaxHealth() * 0.3f));
            say(sl, heir, "feed", ChatFormatting.DARK_RED);
        } else say(sl, heir, "awaken", ChatFormatting.DARK_RED);
        heir.getAttribute(Attributes.ARMOR).setBaseValue(16);
        heir.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.44);
        heir.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(18);
        heir.setCustomName(Component.translatable("npc.shinobipath.hollow_heir.fed"));
        Bosses.fxPublic(sl, "heir_horns", heir, 0);
        sl.playSound(null, heir.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 1.4f, 0.6f);
    }

    /** The Heir's palms drink jutsu: no damage, and he stores it to fire back. Blows and weapons land normally. */
    public static float onHurt(NinjaFoe f, DamageSource src, float amount) {
        if (f.role() != Role.HOLLOW_HEIR || f.allyOf != null) return amount;
        boolean jutsu = src.is(com.tylermessick.shinobipath.move.Hit.JUTSU) || src.is(com.tylermessick.shinobipath.move.Hit.JUTSU_PIERCE);
        if (!jutsu) return amount;
        CompoundTag tg = tag(f);
        tg.putInt("stored", Math.min(5, tg.getInt("stored") + 1));
        tg.putFloat("power", Math.max(tg.getFloat("power"), amount));
        if (f.level() instanceof ServerLevel sl) {
            Bosses.fxAt(sl, "heir_drink", f.position().add(0, 1.2, 0), 1f, 10);
            if (src.getEntity() instanceof ServerPlayer p && sl.getGameTime() % 3 == 0)
                p.displayClientMessage(Component.translatable("wander.shinobipath.drink").withStyle(ChatFormatting.LIGHT_PURPLE), true);
        }
        return 0f;
    }

    /** The Heir falls: his killer takes the Karma seal. */
    public static void heirDown(NinjaFoe f, DamageSource src) {
        if (!(src.getEntity() instanceof ServerPlayer p)) return;
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        if (!d.karma) {
            d.karma = true;
            Chakra.sync(p, true);
            p.displayClientMessage(Component.translatable("wander.shinobipath.karma").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD), false);
            if (p.level() instanceof ServerLevel sl) Bosses.fxPublic(sl, "karma_mark", p, 60);
        }
    }

    // ------------------------------------------------------------- scientific ninja tools

    /** Chakra Gauntlet: sneak-use with a jutsu scroll in your off hand to load its jutsu; each chakra cartridge you carry becomes a charge (up to 3). Use to fire it at what you look at. */
    public static final class Gauntlet extends Item {
        public Gauntlet(Properties p) { super(p); }

        static CompoundTag data(ItemStack s) { return s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag(); }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
            ItemStack s = p.getItemInHand(hand);
            if (!(p instanceof ServerPlayer sp)) return InteractionResultHolder.sidedSuccess(s, true);
            CompoundTag d = data(s);
            if (p.isShiftKeyDown()) {
                ItemStack scroll = p.getOffhandItem();
                String j = scroll.get(GearReg.SCROLL_JUTSU.get());
                if (j != null) d.putString("jutsu", j);
                if (!d.contains("jutsu")) { sp.displayClientMessage(Component.translatable("item.shinobipath.chakra_gauntlet.no_scroll"), true); return InteractionResultHolder.fail(s); }
                int charges = d.getInt("charges");
                for (int slot = 0; slot < sp.getInventory().getContainerSize() && charges < 3; slot++) {
                    ItemStack c = sp.getInventory().getItem(slot);
                    while (c.is(InvasionReg.CHAKRA_CARTRIDGE.get()) && charges < 3) { c.shrink(1); charges++; }
                }
                d.putInt("charges", charges);
                s.set(DataComponents.CUSTOM_DATA, CustomData.of(d));
                sp.displayClientMessage(Component.translatable("item.shinobipath.chakra_gauntlet.loaded", Component.translatable("jutsu.shinobipath." + d.getString("jutsu")), charges), true);
                level.playSound(null, p.blockPosition(), SoundEvents.CROSSBOW_LOADING_END.value(), SoundSource.PLAYERS, 0.8f, 1.2f);
                return InteractionResultHolder.consume(s);
            }
            if (d.getInt("charges") <= 0 || !d.contains("jutsu")) {
                sp.displayClientMessage(Component.translatable("item.shinobipath.chakra_gauntlet.empty"), true);
                return InteractionResultHolder.fail(s);
            }
            LivingEntity t = Fx.lookTarget(p, p.getLookAngle(), 32);
            if (t == null) { sp.displayClientMessage(Component.translatable("item.shinobipath.chakra_gauntlet.no_target"), true); return InteractionResultHolder.fail(s); }
            if (NpcCast.cast(p, d.getString("jutsu"), t)) {
                d.putInt("charges", d.getInt("charges") - 1);
                s.set(DataComponents.CUSTOM_DATA, CustomData.of(d));
                level.playSound(null, p.blockPosition(), SoundEvents.PISTON_EXTEND, SoundSource.PLAYERS, 0.8f, 1.6f);
                p.getCooldowns().addCooldown(this, 40);
            }
            return InteractionResultHolder.consume(s);
        }

        @Override
        public void appendHoverText(ItemStack s, TooltipContext c, List<Component> out, TooltipFlag f) {
            CompoundTag d = data(s);
            if (d.contains("jutsu")) out.add(Component.translatable("item.shinobipath.chakra_gauntlet.holds", Component.translatable("jutsu.shinobipath." + d.getString("jutsu")), d.getInt("charges")).withStyle(ChatFormatting.AQUA));
            out.add(Component.translatable("item.shinobipath.chakra_gauntlet.desc").withStyle(ChatFormatting.GRAY));
        }
    }
}
