package com.tylermessick.shinobipath.village;

import com.mojang.authlib.GameProfile;
import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.invasion.InvasionReg;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

import java.util.Optional;

/**
 * Messenger hawks (GDD: Hawks, cross-map mail): {@code /hawk <player> <message>} sends a note, and whatever is in your off
 * hand, to another shinobi anywhere on the server. It costs one Messenger Hawk, free for hawk-contract holders. The hawk
 * takes a few seconds per thousand blocks; if they are offline it waits and lands just after they log in. Mail is saved
 * the moment it is sent, so a server restart never loses it.
 */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID)
public final class Hawks extends SavedData {
    private final CompoundTag box = new CompoundTag();
    private static final Factory<Hawks> FACTORY = new Factory<>(Hawks::new, Hawks::load, null);

    static Hawks get(MinecraftServer s) { return s.overworld().getDataStorage().computeIfAbsent(FACTORY, "shinobipath_hawks"); }

    private static Hawks load(CompoundTag t, HolderLookup.Provider p) {
        Hawks h = new Hawks();
        h.box.merge(t.getCompound("box"));
        return h;
    }

    @Override
    public CompoundTag save(CompoundTag t, HolderLookup.Provider p) {
        t.put("box", box.copy());
        return t;
    }

    public static int send(ServerPlayer p, String to, String msg) {
        MinecraftServer s = p.server;
        Optional<GameProfile> prof = s.getProfileCache() == null ? Optional.empty() : s.getProfileCache().get(to);
        ServerPlayer online = s.getPlayerList().getPlayerByName(to);
        GameProfile target = online != null ? online.getGameProfile() : prof.orElse(null);
        if (target == null) {
            p.displayClientMessage(Component.translatable("hawk.shinobipath.unknown", to).withStyle(ChatFormatting.RED), false);
            return 0;
        }
        if (target.getId().equals(p.getUUID())) {
            p.displayClientMessage(Component.translatable("hawk.shinobipath.self").withStyle(ChatFormatting.RED), false);
            return 0;
        }
        if (get(s).box.getList(target.getId().toString(), Tag.TAG_COMPOUND).size() >= 32) {
            p.displayClientMessage(Component.translatable("hawk.shinobipath.full", target.getName()).withStyle(ChatFormatting.RED), false);
            return 0;
        }
        boolean free = p.getData(ModAttachments.SHINOBI).contract.equals("hawk");
        if (!free) {
            int slot = -1;
            for (int i = 0; i < p.getInventory().getContainerSize(); i++)
                if (p.getInventory().getItem(i).is(InvasionReg.MESSENGER_HAWK.get())) { slot = i; break; }
            if (slot < 0 && !p.isCreative()) {
                p.displayClientMessage(Component.translatable("hawk.shinobipath.none").withStyle(ChatFormatting.RED), false);
                return 0;
            }
            if (slot >= 0 && !p.isCreative()) p.getInventory().getItem(slot).shrink(1);
        }
        ItemStack parcel = p.getItemInHand(InteractionHand.OFF_HAND).copy();
        if (!parcel.isEmpty() && parcel.is(InvasionReg.MESSENGER_HAWK.get())) parcel = ItemStack.EMPTY;
        if (!parcel.isEmpty()) p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        CompoundTag mail = new CompoundTag();
        mail.putString("from", p.getGameProfile().getName());
        mail.putString("msg", msg.length() > 240 ? msg.substring(0, 240) : msg);
        if (!parcel.isEmpty()) mail.put("item", parcel.save(p.registryAccess()));
        Bosses.fxAt(p.serverLevel(), "hawk_wings", p.position().add(0, 2.2, 0), 1f, 20);
        p.level().playSound(null, p.blockPosition(), SoundEvents.PARROT_FLY, SoundSource.PLAYERS, 1f, 0.8f);
        p.displayClientMessage(Component.translatable(online != null ? "hawk.shinobipath.sent" : "hawk.shinobipath.sent_offline", target.getName())
                .withStyle(ChatFormatting.GOLD), false);
        // the mail is saved in the same tick the item is taken, so a server stop never loses it; it lands once its flight time is up
        long due = online != null ? s.overworld().getGameTime() + 60 + (int) Math.min(400, (online.level() == p.level() ? online.distanceTo(p) : 4000) / 1000 * 60) : 0;
        mail.putLong("due", due);
        stash(s, target.getId(), mail);
        return 1;
    }

    static void stash(MinecraftServer s, java.util.UUID to, CompoundTag mail) {
        Hawks h = get(s);
        ListTag l = h.box.getList(to.toString(), Tag.TAG_COMPOUND);
        l.add(mail);
        h.box.put(to.toString(), l);
        h.setDirty();
    }

    static void land(ServerPlayer r, CompoundTag mail) {
        Vec3 at = r.position().add(0, 2.4, 0);
        Bosses.fxAt(r.serverLevel(), "hawk_wings", at, 1f, 24);
        r.level().playSound(null, r.blockPosition(), SoundEvents.PARROT_FLY, SoundSource.PLAYERS, 1f, 1.1f);
        r.displayClientMessage(Component.translatable("hawk.shinobipath.landed", mail.getString("from")).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
        r.displayClientMessage(Component.literal("\"" + mail.getString("msg") + "\"").withStyle(ChatFormatting.YELLOW), false);
        if (mail.contains("item")) {
            ItemStack st = ItemStack.parseOptional(r.registryAccess(), mail.getCompound("item"));
            if (!st.isEmpty()) {
                r.displayClientMessage(Component.translatable("hawk.shinobipath.parcel", st.getHoverName(), st.getCount()).withStyle(ChatFormatting.GOLD), false);
                if (!r.getInventory().add(st)) r.drop(st, false);
            }
        }
    }

    /** Once a second: lands every hawk whose flight is over for each online shinobi (and waits 3 s after a login). */
    @SubscribeEvent
    static void onTick(net.neoforged.neoforge.event.tick.ServerTickEvent.Post e) {
        MinecraftServer s = e.getServer();
        long now = s.overworld().getGameTime();
        if (now % 20 != 0) return;
        Hawks h = get(s);
        if (h.box.isEmpty()) return;
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            String key = p.getUUID().toString();
            if (!h.box.contains(key) || p.tickCount < 60) continue;
            ListTag l = h.box.getList(key, Tag.TAG_COMPOUND);
            ListTag keep = new ListTag();
            int landed = 0;
            for (int i = 0; i < l.size(); i++) {
                CompoundTag m = l.getCompound(i);
                if (m.getLong("due") <= now && landed < 2) { land(p, m); landed++; }
                else keep.add(m);
            }
            if (landed == 0) continue;
            if (keep.isEmpty()) h.box.remove(key);
            else h.box.put(key, keep);
            h.setDirty();
        }
    }
}
