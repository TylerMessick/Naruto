package com.tylermessick.shinobipath.invasion;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.core.Chakra;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.ShinobiData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.List;
import java.util.UUID;

/**
 * Who holds each tailed beast, and where the free ones lair (GDD: Bijuu system, one per server). A free beast waits
 * at its den and rises when someone comes within 100 blocks. Beaten down, it is sealed into the shinobi who hurt it
 * most. When a jinchuriki dies, the beast tears free and re-forms at its den a day later.
 */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID)
public final class BijuuSite extends SavedData {
    public static final List<String> ALL = java.util.Arrays.stream(BeastKind.values()).map(k -> k.id).toList();
    /** Jutsu a jinchuriki of each beast knows, by the bond they unlock at (0 sealed, 1 cloak, 2 full beast). */
    public static final List<String> SHUKAKU_JUTSU = List.of("sand_coffin", "sand_burial", "sand_shield", "meditate", "shukaku_cloak",
            "drilling_air_bullet", "tailed_beast");

    private final CompoundTag beasts = new CompoundTag();
    private static final Factory<BijuuSite> FACTORY = new Factory<>(BijuuSite::new, BijuuSite::load, null);

    static BijuuSite get(MinecraftServer s) {
        return s.overworld().getDataStorage().computeIfAbsent(FACTORY, "shinobipath_bijuu");
    }

    private static BijuuSite load(CompoundTag t, HolderLookup.Provider p) {
        BijuuSite s = new BijuuSite();
        s.beasts.merge(t.getCompound("beasts"));
        return s;
    }

    @Override
    public CompoundTag save(CompoundTag t, HolderLookup.Provider p) {
        t.put("beasts", beasts.copy());
        return t;
    }

    CompoundTag beast(String id) {
        if (!beasts.contains(id)) beasts.put(id, new CompoundTag());
        return beasts.getCompound(id);
    }

    public static void setDen(MinecraftServer server, String id, BlockPos den) {
        BijuuSite s = get(server);
        s.beast(id).putLong("den", den.asLong());
        s.beast(id).putBoolean("hasDen", true);
        s.setDirty();
        // map marker for anyone close enough to have found it
        for (net.minecraft.server.level.ServerPlayer p : server.getPlayerList().getPlayers())
            if (p.blockPosition().closerThan(den, 256))
                com.tylermessick.shinobipath.net.S2CWaypoint.send(p, net.minecraft.network.chat.Component.translatable("entity.shinobipath." + id),
                        "B", den, com.tylermessick.shinobipath.net.S2CWaypoint.BOSS);
    }

    public static boolean held(MinecraftServer server, String id) { return get(server).beast(id).hasUUID("holder"); }

    static void seal(ServerPlayer p, Bijuu b) {
        BijuuSite s = get(p.server);
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        String id = b.kind().id;
        if (!d.bijuu.isEmpty() || held(p.server, id)) {
            release(p.serverLevel(), id);
            p.displayClientMessage(Component.translatable("bijuu.shinobipath.escaped").withStyle(ChatFormatting.YELLOW), false);
            return;
        }
        d.bijuu = id;
        d.bijuuBond = 0;
        BijuuHunt.sealed(p, id);
        s.beast(id).putUUID("holder", p.getUUID());
        s.beast(id).remove("alive");
        s.setDirty();
        p.displayClientMessage(Component.translatable("bijuu.shinobipath.sealed", Component.translatable("entity.shinobipath." + id))
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
        p.level().playSound(null, p.blockPosition(), SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 0.6f, 1.4f);
        com.tylermessick.shinobipath.guide.Guide.hint(p, "jinchuriki");
        Chakra.sync(p, true);
    }

    /** The beast is free again: it re-forms at its den after {@code delay} ticks. */
    static void release(ServerLevel level, String id, long delay) {
        BijuuSite s = get(level.getServer());
        CompoundTag b = s.beast(id);
        b.remove("holder");
        b.remove("alive");
        b.putLong("respawnAt", level.getServer().overworld().getGameTime() + delay);
        s.setDirty();
    }

    static void release(ServerLevel level, String id) { release(level, id, 20 * 60 * 5); }

    @SubscribeEvent
    static void onDeath(LivingDeathEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || e.isCanceled()) return;
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        if (d.bijuu.isEmpty()) return;
        String id = d.bijuu;
        d.bijuu = "";
        d.bijuuBond = 0;
        release(p.serverLevel(), id, 24000);
        for (ServerPlayer o : p.server.getPlayerList().getPlayers())
            o.displayClientMessage(Component.translatable("bijuu.shinobipath.freed", Component.translatable("entity.shinobipath." + id), p.getDisplayName())
                    .withStyle(ChatFormatting.DARK_RED), false);
    }

    @SubscribeEvent
    static void onTick(ServerTickEvent.Post e) {
        MinecraftServer server = e.getServer();
        if (server.getTickCount() % 40 != 11) return;
        BijuuSite s = get(server);
        ServerLevel l = server.overworld();
        for (String id : ALL) {
            CompoundTag b = s.beast(id);
            if (!b.getBoolean("hasDen") || b.hasUUID("holder") || l.getGameTime() < b.getLong("respawnAt")) continue;
            if (b.hasUUID("alive") && l.getEntity(b.getUUID("alive")) != null) continue;
            BlockPos den = BlockPos.of(b.getLong("den"));
            boolean near = l.players().stream().anyMatch(p -> p.blockPosition().distSqr(den) < 100 * 100);
            if (!near) continue;
            if (id.equals("matatabi") && l.isDay()) continue;
            if (!id.equals("shukaku") && !id.equals("gyuki") && l.players().stream().noneMatch(p -> p.blockPosition().distSqr(den) < 100 * 100
                    && p.getData(ModAttachments.SHINOBI).rank.tier() >= com.tylermessick.shinobipath.core.Rank.JONIN.tier())) continue;
            Bijuu beast = BeastKind.of(id).type().create(l);
            if (beast == null) continue;
            int y = l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, den.getX(), den.getZ());
            beast.moveTo(den.getX() + 0.5, y, den.getZ() + 0.5, l.random.nextFloat() * 360, 0);
            beast.setMode(Bijuu.Mode.WILD);
            l.addFreshEntity(beast);
            b.putUUID("alive", beast.getUUID());
            s.setDirty();
            for (ServerPlayer p : l.players())
                if (p.blockPosition().distSqr(den) < 160 * 160)
                    p.displayClientMessage(Component.translatable("bijuu.shinobipath.rises").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
            BijuuHunt.risen(server, id, den);
            l.playSound(null, den, SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 1f, 0.5f);
        }
    }

    public static UUID holder(MinecraftServer server, String id) {
        CompoundTag b = get(server).beast(id);
        return b.hasUUID("holder") ? b.getUUID("holder") : null;
    }
}
