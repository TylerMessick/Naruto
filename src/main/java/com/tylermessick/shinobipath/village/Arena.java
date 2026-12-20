package com.tylermessick.shinobipath.village;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.core.Chakra;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.Rank;
import com.tylermessick.shinobipath.core.ShinobiData;
import com.tylermessick.shinobipath.net.S2CNpcScreen.Row;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Ranked arena (GDD: Game modes, 0.6): queue for 1v1, 2v2 or 3v3 with the arena master at the Leaf's exam arena. Teams
 * are balanced by rating; nobody dies in the arena (a fall takes you out of the round); the last team standing wins and
 * every member's rating moves by the Elo rule. Seasons run four weeks; a season with five or more wins pays out when
 * the next one starts, and ratings drift halfway back to 1000.
 */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID)
public final class Arena {
    private Arena() {}

    static final long SEASON_MS = 28L * 24 * 3600 * 1000;
    static final Map<Integer, Set<UUID>> QUEUES = new HashMap<>();
    static Match live;

    static final class Match {
        final List<UUID> a = new ArrayList<>(), b = new ArrayList<>();
        final Set<UUID> out = new java.util.HashSet<>();
        final Map<UUID, Vec3> back = new HashMap<>();
        long go;
        BlockPos center;
        boolean team(UUID u, boolean first) { return (first ? a : b).contains(u); }
        boolean in(UUID u) { return a.contains(u) || b.contains(u); }
    }

    public static int season() { return (int) (System.currentTimeMillis() / SEASON_MS); }

    static BlockPos center(MinecraftServer s) {
        LeafSite leaf = LeafSite.get(s);
        return leaf.placed() ? leaf.marker("arena") : s.overworld().getSharedSpawnPos();
    }

    static List<Services.Offer> offers(ServerPlayer p, ShinobiData d) {
        rollSeason(p, d);
        List<Services.Offer> out = new ArrayList<>();
        boolean able = d.rank.tier() >= Rank.GENIN.tier();
        for (int n = 1; n <= 3; n++) {
            final int size = n;
            boolean queued = QUEUES.getOrDefault(n, Set.of()).contains(p.getUUID());
            int waiting = QUEUES.getOrDefault(n, Set.of()).size();
            out.add(new Services.Offer(new Row(new ItemStack(n == 1 ? Items.IRON_SWORD : n == 2 ? Items.GOLDEN_SWORD : Items.DIAMOND_SWORD),
                    Component.translatable("arena.shinobipath.mode", n, n),
                    Component.translatable(queued ? "arena.shinobipath.queued" : "arena.shinobipath.queue.detail", waiting, n * 2, d.arenaElo, d.arenaWins),
                    0, Component.translatable(queued ? "arena.shinobipath.leave" : "arena.shinobipath.join"), able), sp -> {
                Set<UUID> q = QUEUES.computeIfAbsent(size, k -> new LinkedHashSet<>());
                if (!q.remove(sp.getUUID())) {
                    for (Set<UUID> other : QUEUES.values()) other.remove(sp.getUUID());
                    q.add(sp.getUUID());
                    sp.displayClientMessage(Component.translatable("arena.shinobipath.joined", size, size).withStyle(ChatFormatting.AQUA), false);
                }
            }));
        }
        return out;
    }

    /** A new season: pay out last season's wins, pull the rating halfway back to 1000. */
    static void rollSeason(ServerPlayer p, ShinobiData d) {
        int now = season();
        if (d.arenaSeason == now) return;
        if (d.arenaSeason != 0 && d.arenaWins >= 5) {
            long pay = Math.min(6000, 1000 + 200L * d.arenaWins);
            d.ryo += pay;
            p.displayClientMessage(Component.translatable("arena.shinobipath.season_pay", d.arenaWins, pay).withStyle(ChatFormatting.GOLD), false);
        }
        d.arenaElo = (d.arenaElo + 1000) / 2;
        d.arenaWins = 0;
        d.arenaSeason = now;
    }

    @SubscribeEvent
    static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) rollSeason(p, p.getData(ModAttachments.SHINOBI));
    }

    @SubscribeEvent
    static void onTick(ServerTickEvent.Post e) {
        MinecraftServer s = e.getServer();
        if (s.getTickCount() % 100 == 7) staff(s);
        if (live != null) { tickMatch(s); return; }
        if (s.getTickCount() % 100 != 50) return;
        for (int n = 1; n <= 3; n++) {
            Set<UUID> q = QUEUES.get(n);
            if (q == null) continue;
            q.removeIf(u -> s.getPlayerList().getPlayer(u) == null || Duels.ACTIVE.containsKey(u));
            if (q.size() < n * 2) continue;
            List<ServerPlayer> ps = new ArrayList<>();
            for (UUID u : new ArrayList<>(q)) { if (ps.size() == n * 2) break; ps.add(s.getPlayerList().getPlayer(u)); q.remove(u); }
            start(s, ps);
            return;
        }
    }

    static void staff(MinecraftServer s) {
        if (!LeafSite.get(s).placed()) return;
        ServerLevel l = s.overworld();
        BlockPos p = center(s).offset(0, 0, -16);
        if (!l.isLoaded(p) || !l.getEntitiesOfClass(TownNpc.class, new AABB(p).inflate(10), t -> t.role() == Role.ARENA_MASTER).isEmpty()) return;
        TownNpc t = VillageReg.TOWN_NPC.get().create(l);
        if (t == null) return;
        t.setup(Role.ARENA_MASTER, 0, p, 0f);
        t.moveTo(p.getX() + 0.5, l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.getX(), p.getZ()), p.getZ() + 0.5, 0f, 0);
        l.addFreshEntity(t);
    }

    static void start(MinecraftServer s, List<ServerPlayer> ps) {
        ps.sort((x, y) -> Integer.compare(y.getData(ModAttachments.SHINOBI).arenaElo, x.getData(ModAttachments.SHINOBI).arenaElo));
        Match m = new Match();
        m.center = center(s);
        // snake draft keeps the teams even: 1-2-2-1...
        for (int i = 0; i < ps.size(); i++) ((i % 4 == 0 || i % 4 == 3) ? m.a : m.b).add(ps.get(i).getUUID());
        ServerLevel l = s.overworld();
        int y = l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, m.center.getX(), m.center.getZ());
        for (ServerPlayer p : ps) {
            m.back.put(p.getUUID(), p.position());
            boolean ta = m.a.contains(p.getUUID());
            int idx = (ta ? m.a : m.b).indexOf(p.getUUID());
            Vec3 at = new Vec3(m.center.getX() + 0.5 + (ta ? -12 : 12), y, m.center.getZ() + 0.5 + (idx - 1) * 3);
            if (p.level() != l) p.teleportTo(l, at.x, at.y, at.z, ta ? -90 : 90, 0);
            else p.teleportTo(at.x, at.y, at.z);
            p.setHealth(p.getMaxHealth());
            ShinobiData d = p.getData(ModAttachments.SHINOBI);
            d.chakra = Chakra.max(d);
            Chakra.sync(p, true);
            p.displayClientMessage(Component.translatable("arena.shinobipath.start", ta ? Component.translatable("arena.shinobipath.team_a") : Component.translatable("arena.shinobipath.team_b"))
                    .withStyle(ChatFormatting.RED, ChatFormatting.BOLD), false);
        }
        m.go = s.getTickCount() + 60;
        live = m;
    }

    static void tickMatch(MinecraftServer s) {
        Match m = live;
        long now = s.getTickCount();
        if (now == m.go) forEach(s, m, p -> p.displayClientMessage(Component.translatable("duel.shinobipath.go").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true));
        if (now % 10 != 0) return;
        for (UUID u : all(m)) {
            if (m.out.contains(u)) continue;
            ServerPlayer p = s.getPlayerList().getPlayer(u);
            if (p == null || p.position().distanceTo(Vec3.atCenterOf(m.center)) > 48) knockOut(s, m, u);
        }
        boolean aDown = m.out.containsAll(m.a), bDown = m.out.containsAll(m.b);
        if (aDown || bDown || now > m.go + 20 * 60 * 5) finish(s, m, aDown ? m.b : bDown ? m.a : null);
    }

    static List<UUID> all(Match m) { List<UUID> l = new ArrayList<>(m.a); l.addAll(m.b); return l; }

    static void forEach(MinecraftServer s, Match m, java.util.function.Consumer<ServerPlayer> f) {
        for (UUID u : all(m)) { ServerPlayer p = s.getPlayerList().getPlayer(u); if (p != null) f.accept(p); }
    }

    static void knockOut(MinecraftServer s, Match m, UUID u) {
        if (!m.out.add(u)) return;
        ServerPlayer p = s.getPlayerList().getPlayer(u);
        if (p == null) return;
        p.setHealth(Math.max(4, p.getHealth()));
        p.teleportTo(m.center.getX() + 0.5, p.getY() + 6, m.center.getZ() - 20.5);
        p.displayClientMessage(Component.translatable("arena.shinobipath.out").withStyle(ChatFormatting.GRAY), true);
    }

    static void finish(MinecraftServer s, Match m, List<UUID> winners) {
        live = null;
        double ea = avg(s, m.a), eb = avg(s, m.b);
        for (UUID u : all(m)) {
            ServerPlayer p = s.getPlayerList().getPlayer(u);
            if (p == null) continue;
            ShinobiData d = p.getData(ModAttachments.SHINOBI);
            if (winners != null) {
                boolean won = winners.contains(u);
                double mine = m.a.contains(u) ? ea : eb, theirs = m.a.contains(u) ? eb : ea;
                double expect = 1 / (1 + Math.pow(10, (theirs - mine) / 400.0));
                int delta = (int) Math.round(32 * ((won ? 1 : 0) - expect));
                d.arenaElo += delta;
                if (won) d.arenaWins++;
                p.displayClientMessage(Component.translatable(won ? "arena.shinobipath.won" : "arena.shinobipath.lost", d.arenaElo, Math.abs(delta))
                        .withStyle(won ? ChatFormatting.GREEN : ChatFormatting.RED), false);
                if (won) p.level().playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.7f, 1.1f);
            } else p.displayClientMessage(Component.translatable("arena.shinobipath.draw"), false);
            p.setHealth(p.getMaxHealth());
            Vec3 b = m.back.get(u);
            if (b != null) p.teleportTo(b.x, b.y, b.z);
            Chakra.sync(p, true);
        }
    }

    static double avg(MinecraftServer s, List<UUID> team) {
        double t = 0; int n = 0;
        for (UUID u : team) { ServerPlayer p = s.getPlayerList().getPlayer(u); if (p != null) { t += p.getData(ModAttachments.SHINOBI).arenaElo; n++; } }
        return n == 0 ? 1000 : t / n;
    }

    public static boolean inMatch(UUID u) { return live != null && live.in(u) && !live.out.contains(u); }

    @SubscribeEvent
    static void onDeath(LivingDeathEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || live == null || !live.in(p.getUUID())) return;
        e.setCanceled(true);
        p.setHealth(4);
        knockOut(p.server, live, p.getUUID());
    }

    /** Teammates can't hurt each other; nobody is hurt before the start or once they're out. */
    @SubscribeEvent
    static void onHurt(LivingIncomingDamageEvent e) {
        if (live == null || !(e.getEntity() instanceof ServerPlayer p) || !live.in(p.getUUID())) return;
        if (live.out.contains(p.getUUID()) || p.server.getTickCount() < live.go) { e.setCanceled(true); return; }
        if (e.getSource().getEntity() instanceof ServerPlayer att && live.in(att.getUUID())
                && (live.out.contains(att.getUUID()) || live.a.contains(att.getUUID()) == live.a.contains(p.getUUID()))) e.setCanceled(true);
    }
}
