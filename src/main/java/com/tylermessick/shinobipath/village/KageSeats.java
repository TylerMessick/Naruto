package com.tylermessick.shinobipath.village;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.core.Chakra;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.Rank;
import com.tylermessick.shinobipath.core.ShinobiData;
import com.tylermessick.shinobipath.invasion.Factions;
import com.tylermessick.shinobipath.invasion.InvasionReg;
import com.tylermessick.shinobipath.net.S2CNpcScreen.Row;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The Kage title (GDD: Unique holders, 0.6): one per Great Village. An empty seat goes to a registered Jonin with 25
 * missions done; a held seat is taken by beating the Kage in a duel; a Kage away for 14 days leaves the seat open.
 * The Kage holds the Kage rank (ten slots), wears the Kage hat and is named across the server.
 */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID)
public final class KageSeats extends SavedData {
    public static final List<String> VILLAGES = List.of("leaf", "sand", "mist", "cloud", "stone");
    static final int MISSIONS = 25;
    static final long AWAY_MS = 14L * 24 * 3600 * 1000;

    private final CompoundTag seats = new CompoundTag();
    private static final Factory<KageSeats> FACTORY = new Factory<>(KageSeats::new, KageSeats::load, null);
    /** Challenger -> the village whose seat they're dueling for. */
    static final Map<UUID, String> CHALLENGES = new HashMap<>();

    static KageSeats get(MinecraftServer s) { return s.overworld().getDataStorage().computeIfAbsent(FACTORY, "shinobipath_kage_seats"); }

    private static KageSeats load(CompoundTag t, HolderLookup.Provider p) {
        KageSeats k = new KageSeats();
        k.seats.merge(t.getCompound("seats"));
        return k;
    }

    @Override
    public CompoundTag save(CompoundTag t, HolderLookup.Provider p) {
        t.put("seats", seats.copy());
        return t;
    }

    CompoundTag seat(String v) {
        if (!seats.contains(v)) seats.put(v, new CompoundTag());
        return seats.getCompound(v);
    }

    public static UUID holder(MinecraftServer s, String v) {
        CompoundTag t = get(s).seat(v);
        return t.hasUUID("holder") ? t.getUUID("holder") : null;
    }

    /** The Kage's name as it was when the seat was taken, or "". */
    public static String holderName(MinecraftServer s, String v) { return get(s).seat(v).getString("name"); }

    static Component title(String v) { return Component.translatable("kage.shinobipath.title." + v); }

    static List<Services.Offer> offers(ServerPlayer p, ShinobiData d, String v) {
        List<Services.Offer> out = new ArrayList<>();
        if (!com.tylermessick.shinobipath.core.Versions.live("0.6")) return out;
        KageSeats k = get(p.server);
        CompoundTag t = k.seat(v);
        UUID h = t.hasUUID("holder") ? t.getUUID("holder") : null;
        ItemStack icon = new ItemStack(InvasionReg.KAGE_HAT.get());
        boolean member = v.equals(d.village) && !Factions.rogue(d);
        if (h != null && h.equals(p.getUUID())) {
            out.add(new Services.Offer(new Row(icon, Component.translatable("kage.shinobipath.step_down", title(v)),
                    Component.translatable("kage.shinobipath.step_down.detail"), 0, Component.translatable("kage.shinobipath.step_down.button"), true),
                    sp -> vacate(sp.server, v, true)));
            return out;
        }
        if (h == null) {
            boolean can = member && d.rank.tier() >= Rank.JONIN.tier() && d.missionsDone >= MISSIONS && d.kage.isEmpty();
            Component detail = can ? Component.translatable("kage.shinobipath.claim.detail", title(v))
                    : Component.translatable("kage.shinobipath.claim.need", MISSIONS, d.missionsDone);
            out.add(new Services.Offer(new Row(icon, Component.translatable("kage.shinobipath.claim", title(v)), detail, 0,
                    Component.translatable("kage.shinobipath.claim.button"), can), sp -> crown(sp, v)));
            return out;
        }
        String name = t.getString("name");
        ServerPlayer kage = p.server.getPlayerList().getPlayer(h);
        boolean can = member && d.rank.tier() >= Rank.JONIN.tier() && kage != null && d.kage.isEmpty();
        Component detail = kage == null ? Component.translatable("kage.shinobipath.challenge.away", name)
                : !member ? Component.translatable("kage.shinobipath.challenge.member") : Component.translatable("kage.shinobipath.challenge.detail", name);
        out.add(new Services.Offer(new Row(icon, Component.translatable("kage.shinobipath.challenge", title(v), name), detail, 0,
                Component.translatable("kage.shinobipath.challenge.button"), can), sp -> {
            ServerPlayer kk = sp.server.getPlayerList().getPlayer(h);
            if (kk == null) return;
            CHALLENGES.put(sp.getUUID(), v);
            Duels.challenge(sp, kk);
            kk.displayClientMessage(Component.translatable("kage.shinobipath.challenged", sp.getDisplayName(), title(v)).withStyle(ChatFormatting.RED, ChatFormatting.BOLD), false);
        }));
        return out;
    }

    static void crown(ServerPlayer p, String v) {
        KageSeats k = get(p.server);
        CompoundTag t = k.seat(v);
        if (t.hasUUID("holder")) return;
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        t.putUUID("holder", p.getUUID());
        t.putString("name", p.getGameProfile().getName());
        t.putLong("seen", System.currentTimeMillis());
        t.putString("prevRank", d.rank.key());
        k.setDirty();
        d.kage = v;
        d.rank = Rank.KAGE;
        ItemStack hat = new ItemStack(InvasionReg.KAGE_HAT.get());
        if (!p.getInventory().add(hat)) p.drop(hat, false);
        ItemStack robe = new ItemStack(InvasionReg.KAGE_ROBE.get());
        if (!p.getInventory().add(robe)) p.drop(robe, false);
        for (ServerPlayer o : p.server.getPlayerList().getPlayers()) {
            o.displayClientMessage(Component.translatable("kage.shinobipath.crowned", p.getDisplayName(), title(v)).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
            o.level().playSound(null, o.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.6f, 0.8f);
        }
        Chakra.sync(p, true);
    }

    /** Clears a seat. The old Kage (if online) goes back to the rank they held before. */
    static void vacate(MinecraftServer s, String v, boolean announce) {
        KageSeats k = get(s);
        CompoundTag t = k.seat(v);
        if (!t.hasUUID("holder")) return;
        ServerPlayer old = s.getPlayerList().getPlayer(t.getUUID("holder"));
        Rank prev = Rank.byName(t.getString("prevRank"));
        if (old != null) demote(old, prev);
        CompoundTag fresh = new CompoundTag();
        if (old == null) { fresh.putUUID("pending", t.getUUID("holder")); fresh.putString("pendingRank", t.getString("prevRank")); }
        k.seats.put(v, fresh);
        k.setDirty();
        if (announce)
            for (ServerPlayer o : s.getPlayerList().getPlayers())
                o.displayClientMessage(Component.translatable("kage.shinobipath.vacant", title(v)).withStyle(ChatFormatting.YELLOW), false);
    }

    static void demote(ServerPlayer p, Rank prev) {
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        d.kage = "";
        if (d.rank == Rank.KAGE) d.rank = prev == Rank.KAGE || prev.tier() < Rank.JONIN.tier() ? Rank.JONIN : prev;
        Chakra.sync(p, true);
    }

    /** Called when a duel ends: a challenger who beats the Kage takes the seat; a Kage who wins keeps it. */
    static void duelEnded(MinecraftServer s, UUID winner, UUID loser) {
        String v = CHALLENGES.remove(winner);
        CHALLENGES.remove(loser);
        if (v == null) return;
        UUID h = holder(s, v);
        if (h == null || !h.equals(loser)) return;
        vacate(s, v, false);
        ServerPlayer w = s.getPlayerList().getPlayer(winner);
        if (w != null) crown(w, v);
    }

    @SubscribeEvent
    static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        KageSeats k = get(p.server);
        for (String v : VILLAGES) {
            CompoundTag t = k.seat(v);
            if (t.hasUUID("pending") && t.getUUID("pending").equals(p.getUUID())) {
                demote(p, Rank.byName(t.getString("pendingRank")));
                t.remove("pending");
                k.setDirty();
            }
        }
    }

    @SubscribeEvent
    static void onTick(ServerTickEvent.Post e) {
        MinecraftServer s = e.getServer();
        if (s.getTickCount() % 1200 != 600) return;
        KageSeats k = get(s);
        long now = System.currentTimeMillis();
        for (String v : VILLAGES) {
            CompoundTag t = k.seat(v);
            if (!t.hasUUID("holder")) continue;
            if (s.getPlayerList().getPlayer(t.getUUID("holder")) != null) { t.putLong("seen", now); k.setDirty(); }
            else if (now - t.getLong("seen") > AWAY_MS) vacate(s, v, true);
        }
    }

    /** The Kage hat: a broad hat with the village's mark. Only a sitting Kage can wear it. */
    /** The Kage robe: worn only by a sitting Kage, like the hat. */
    public static final class RobeItem extends ArmorItem {
        public RobeItem(Properties p) { super(com.tylermessick.shinobipath.gear.GearReg.KAGE, Type.CHESTPLATE, p.durability(Type.CHESTPLATE.getDurability(40))); }

        @Override
        public void inventoryTick(ItemStack stack, Level level, Entity e, int slot, boolean selected) {
            if (level.isClientSide || !(e instanceof ServerPlayer p) || p.tickCount % 40 != 0) return;
            if (p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST) == stack && p.getData(ModAttachments.SHINOBI).kage.isEmpty()) {
                p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, ItemStack.EMPTY);
                if (!p.getInventory().add(stack)) p.drop(stack, false);
                p.displayClientMessage(Component.translatable("kage.shinobipath.hat.only"), true);
            }
        }
    }

    public static final class HatItem extends ArmorItem {
        public HatItem(Properties p) { super(com.tylermessick.shinobipath.gear.GearReg.KAGE, Type.HELMET, p.durability(Type.HELMET.getDurability(40))); }

        @Override
        public void inventoryTick(ItemStack stack, Level level, Entity e, int slot, boolean selected) {
            if (level.isClientSide || !(e instanceof ServerPlayer p) || p.tickCount % 40 != 0) return;
            if (p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD) == stack && p.getData(ModAttachments.SHINOBI).kage.isEmpty()) {
                p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, ItemStack.EMPTY);
                if (!p.getInventory().add(stack)) p.drop(stack, false);
                p.displayClientMessage(Component.translatable("kage.shinobipath.hat.only"), true);
            }
        }

        @Override
        public void appendHoverText(ItemStack s, TooltipContext c, List<Component> out, TooltipFlag f) {
            out.add(Component.translatable("item.shinobipath.kage_hat.desc").withStyle(ChatFormatting.GRAY));
        }
    }
}
