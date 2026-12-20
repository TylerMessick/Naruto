package com.tylermessick.shinobipath.rare;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.ShinobiData;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.UUID;

/**
 * One holder per Mythic rare ability (GDD: Unique holders; Dust Release in 0.6). Rolls skip a Mythic that someone holds;
 * a holder away for 14 days frees it, and loses it (and rerolls) when they come back.
 */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID)
public final class Unique extends SavedData {
    static final long AWAY_MS = 14L * 24 * 3600 * 1000;
    private final CompoundTag held = new CompoundTag();
    private static final Factory<Unique> FACTORY = new Factory<>(Unique::new, Unique::load, null);

    static Unique get(MinecraftServer s) { return s.overworld().getDataStorage().computeIfAbsent(FACTORY, "shinobipath_unique_rares"); }

    private static Unique load(CompoundTag t, HolderLookup.Provider p) {
        Unique u = new Unique();
        u.held.merge(t.getCompound("held"));
        return u;
    }

    @Override
    public CompoundTag save(CompoundTag t, HolderLookup.Provider p) {
        t.put("held", held.copy());
        return t;
    }

    static boolean taken(MinecraftServer s, String id, UUID asker) {
        CompoundTag h = get(s).held.getCompound(id);
        return h.hasUUID("holder") && !h.getUUID("holder").equals(asker);
    }

    /** True when someone other than {@code asker} holds this Mythic. */
    public static boolean held(MinecraftServer s, String id, UUID asker) { return taken(s, id, asker); }

    /** Frees a Mythic its holder is giving up (a reroll). */
    public static void release(MinecraftServer s, String id, UUID who) {
        Unique u = get(s);
        CompoundTag h = u.held.getCompound(id);
        if (h.hasUUID("holder") && h.getUUID("holder").equals(who)) { u.held.remove(id); u.setDirty(); }
    }

    /** Claims a one-holder title from outside rares (Six Paths Sage Mode). */
    public static void claimPublic(MinecraftServer s, String id, UUID who) { claim(s, id, who); }

    static void claim(MinecraftServer s, String id, UUID who) {
        Unique u = get(s);
        CompoundTag h = new CompoundTag();
        h.putUUID("holder", who);
        h.putLong("seen", System.currentTimeMillis());
        u.held.put(id, h);
        u.setDirty();
    }

    @SubscribeEvent
    static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        // transplanted Mythic eyes: still yours if nobody else took that power while you were away
        for (String eye : java.util.List.copyOf(d.implants)) {
            boolean mythicEye = com.tylermessick.shinobipath.data.SpRegistries.rare(p.registryAccess(), com.tylermessick.shinobipath.ShinobiPath.id(eye)).map(r -> "mythic".equals(r.tier())).orElse(false);
            if (!mythicEye) continue;
            if (taken(p.server, eye, p.getUUID())) {
                d.implants.remove(eye);
                p.displayClientMessage(Component.translatable("eye.shinobipath.lost", Component.translatable("item.shinobipath.preserved_" + eye)), false);
            } else claim(p.server, eye, p.getUUID());
        }
        if (d.rare == null) return;
        String id = d.rare.getPath();
        Unique u = get(p.server);
        if (!u.held.contains(id)) {
            // holds a Mythic that was freed while they were away: it has passed on, roll again
            boolean mythic = com.tylermessick.shinobipath.data.SpRegistries.rare(p.registryAccess(), d.rare).map(r -> "mythic".equals(r.tier())).orElse(false);
            if (mythic && d.rareRolled) {
                p.displayClientMessage(Component.translatable("rare.shinobipath.unique.lost"), false);
                RareRolls.roll(p, d, p.getRandom());
            }
        }
    }

    @SubscribeEvent
    static void onTick(ServerTickEvent.Post e) {
        MinecraftServer s = e.getServer();
        if (s.getTickCount() % 1200 != 300) return;
        Unique u = get(s);
        long now = System.currentTimeMillis();
        for (String id : java.util.List.copyOf(u.held.getAllKeys())) {
            CompoundTag h = u.held.getCompound(id);
            if (!h.hasUUID("holder")) continue;
            if (s.getPlayerList().getPlayer(h.getUUID("holder")) != null) { h.putLong("seen", now); u.setDirty(); }
            else if (now - h.getLong("seen") > AWAY_MS) { u.held.remove(id); u.setDirty(); }
        }
    }
}
