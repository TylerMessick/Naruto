package com.tylermessick.shinobipath.village;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.ShinobiData;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Duels (GDD: PvP): /duel &lt;player&gt;, they /duel accept. A three-second count, then a fight that ends when either
 * falls (no one dies) or someone walks 64 blocks away. Winners gain Elo, losers lose it (K = 32). /duel &lt;player&gt; &lt;ryo&gt;
 * adds a wager: both stakes are held when the duel starts and the winner takes both.
 */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID)
public final class Duels {
    private Duels() {}

    static final Map<UUID, UUID> PENDING = new HashMap<>();   // challenged -> challenger
    static final Map<UUID, UUID> ACTIVE = new HashMap<>();    // both directions
    static final Map<UUID, Long> STARTS = new HashMap<>();
    static final Map<UUID, Integer> WAGERS = new HashMap<>();  // challenged -> stake, then both players -> stake while live

    static int challenge(ServerPlayer from, ServerPlayer to) {
        WAGERS.remove(to.getUUID());
        return challenge0(from, to);
    }

    static int challenge(ServerPlayer from, ServerPlayer to, int wager) {
        if (from.getData(ModAttachments.SHINOBI).ryo < wager) {
            from.displayClientMessage(Component.translatable("duel.shinobipath.wager_short", wager), true);
            return 0;
        }
        int r = challenge0(from, to);
        if (r == 1) {
            WAGERS.put(to.getUUID(), wager);
            to.displayClientMessage(Component.translatable("duel.shinobipath.wager", wager).withStyle(ChatFormatting.GOLD), false);
        }
        return r;
    }

    static int challenge0(ServerPlayer from, ServerPlayer to) {
        if (from == to || ACTIVE.containsKey(from.getUUID()) || ACTIVE.containsKey(to.getUUID())) return 0;
        PENDING.put(to.getUUID(), from.getUUID());
        from.displayClientMessage(Component.translatable("duel.shinobipath.sent", to.getDisplayName()), false);
        to.displayClientMessage(Component.translatable("duel.shinobipath.challenge", from.getDisplayName(),
                from.getData(ModAttachments.SHINOBI).duelElo).withStyle(ChatFormatting.GOLD), false);
        return 1;
    }

    static int accept(ServerPlayer p) {
        UUID other = PENDING.remove(p.getUUID());
        ServerPlayer o = other == null ? null : p.server.getPlayerList().getPlayer(other);
        if (o == null || ACTIVE.containsKey(o.getUUID())) {
            p.displayClientMessage(Component.translatable("duel.shinobipath.none"), true);
            return 0;
        }
        Integer stake = WAGERS.remove(p.getUUID());
        if (stake != null) {
            ShinobiData dp = p.getData(ModAttachments.SHINOBI), dor = o.getData(ModAttachments.SHINOBI);
            if (dp.ryo < stake || dor.ryo < stake) {
                p.displayClientMessage(Component.translatable("duel.shinobipath.wager_short", stake), true);
                o.displayClientMessage(Component.translatable("duel.shinobipath.wager_short", stake), true);
                return 0;
            }
            dp.ryo -= stake;
            dor.ryo -= stake;
            WAGERS.put(p.getUUID(), stake);
            WAGERS.put(o.getUUID(), stake);
            com.tylermessick.shinobipath.core.Chakra.sync(p, true);
            com.tylermessick.shinobipath.core.Chakra.sync(o, true);
        }
        ACTIVE.put(p.getUUID(), o.getUUID());
        ACTIVE.put(o.getUUID(), p.getUUID());
        long go = p.server.getTickCount() + 60;
        STARTS.put(p.getUUID(), go);
        STARTS.put(o.getUUID(), go);
        for (ServerPlayer s : new ServerPlayer[]{p, o}) {
            s.setHealth(s.getMaxHealth());
            s.displayClientMessage(Component.translatable("duel.shinobipath.count").withStyle(ChatFormatting.RED, ChatFormatting.BOLD), false);
        }
        return 1;
    }

    public static boolean live(UUID a) {
        Long s = STARTS.get(a);
        return s != null && ACTIVE.containsKey(a);
    }

    static void end(MinecraftServer server, UUID winner, UUID loser, boolean fallen) {
        ACTIVE.remove(winner);
        ACTIVE.remove(loser);
        STARTS.remove(winner);
        STARTS.remove(loser);
        KageSeats.duelEnded(server, winner, loser);
        ServerPlayer w = server.getPlayerList().getPlayer(winner), l = server.getPlayerList().getPlayer(loser);
        Integer stake = WAGERS.remove(winner);
        WAGERS.remove(loser);
        if (stake != null) {
            // the pot goes to the winner; if the winner left, each stake goes back
            if (w != null) { w.getData(ModAttachments.SHINOBI).ryo += stake * 2L; w.displayClientMessage(Component.translatable("duel.shinobipath.pot", stake * 2), false); }
            else if (l != null) l.getData(ModAttachments.SHINOBI).ryo += stake;
        }
        if (w == null || l == null) return;
        ShinobiData dw = w.getData(ModAttachments.SHINOBI), dl = l.getData(ModAttachments.SHINOBI);
        double ew = 1 / (1 + Math.pow(10, (dl.duelElo - dw.duelElo) / 400.0));
        int delta = (int) Math.round(32 * (1 - ew));
        dw.duelElo += delta;
        dl.duelElo -= delta;
        w.displayClientMessage(Component.translatable("duel.shinobipath.won", l.getDisplayName(), dw.duelElo, delta).withStyle(ChatFormatting.GREEN), false);
        l.displayClientMessage(Component.translatable("duel.shinobipath.lost", w.getDisplayName(), dl.duelElo, delta).withStyle(ChatFormatting.RED), false);
        w.level().playSound(null, w.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.7f, 1f);
        if (fallen) l.setHealth(Math.max(2, l.getHealth()));
    }

    @SubscribeEvent
    static void onDeath(LivingDeathEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !ACTIVE.containsKey(p.getUUID())) return;
        e.setCanceled(true);
        p.setHealth(2);
        end(p.server, ACTIVE.get(p.getUUID()), p.getUUID(), true);
    }

    @SubscribeEvent
    static void onTick(ServerTickEvent.Post e) {
        MinecraftServer server = e.getServer();
        if (ACTIVE.isEmpty()) return;
        long now = server.getTickCount();
        for (var en : new HashMap<>(ACTIVE).entrySet()) {
            ServerPlayer a = server.getPlayerList().getPlayer(en.getKey()), b = server.getPlayerList().getPlayer(en.getValue());
            if (a == null || b == null) { end(server, a == null ? en.getValue() : en.getKey(), a == null ? en.getKey() : en.getValue(), false); continue; }
            Long go = STARTS.get(a.getUUID());
            if (go != null && now == go) a.displayClientMessage(Component.translatable("duel.shinobipath.go").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);
            if (a.distanceTo(b) > 64 || a.level() != b.level()) end(server, b.getUUID(), a.getUUID(), false);
        }
    }
}
