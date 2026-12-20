package com.tylermessick.shinobipath.village;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.core.Chakra;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.Progression;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Chunin Exam tournament mode (GDD: PvP and events, 0.2): a scheduled bracket event at the Leaf's arena. The first
 * registration at the proctor starts a 60 second countdown that the whole server hears; anyone may join before it
 * runs out (Genin finalists to rank up, anyone else for the prize). The bracket is eight: every registered player,
 * then examinees from other villages to fill it. Matches run one at a time: player against player, or player against
 * an examinee, until one side drops to its last hearts (nobody dies) or three minutes pass (more health left wins).
 * Matches between two examinees are settled off-stage. A Genin finalist who wins a match is promoted to Chunin; the
 * champion takes 1500 Ryo.
 */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID)
public final class Tournament {
    private Tournament() {}

    static final int SIZE = 8, COUNTDOWN = 20 * 60, MATCH_T = 20 * 180, PRIZE = 1500;
    static final String[] NAMES = {"Haruto", "Sora", "Ren", "Mika", "Daichi", "Yuna", "Kaito", "Rin", "Aoi", "Hiro", "Nao", "Kenji"};

    record Entrant(@Nullable UUID player, String name, int tier) {
        boolean npc() { return player == null; }
    }

    record Match(Entrant a, Entrant b, @Nullable UUID foe, long ends) {}

    static final List<UUID> QUEUE = new ArrayList<>();
    static long startAt;
    @Nullable static List<Entrant> bracket;
    static List<Entrant> winners = new ArrayList<>();
    static final List<UUID> SEATS = new ArrayList<>();
    static int round, matchIdx;
    @Nullable static Match match;
    static long pause;

    static boolean running() { return bracket != null; }

    static Services.Offer row(ServerPlayer p) {
        long now = p.server.overworld().getGameTime();
        if (running()) return new Services.Offer(new Row(new ItemStack(Items.IRON_SWORD), Component.translatable("exam.shinobipath.tourney.title"),
                Component.translatable("exam.shinobipath.tourney.running"), 0, Component.translatable("exam.shinobipath.tourney.join"), false), sp -> {});
        if (QUEUE.contains(p.getUUID())) return new Services.Offer(new Row(new ItemStack(Items.IRON_SWORD), Component.translatable("exam.shinobipath.tourney.title"),
                Component.translatable("exam.shinobipath.tourney.queued", Math.max(0, (startAt - now) / 20), QUEUE.size()), 0,
                Component.translatable("exam.shinobipath.tourney.leave"), true), sp -> QUEUE.remove(sp.getUUID()));
        boolean finalist = ChuninExam.stage(p).equals("finals");
        return new Services.Offer(new Row(new ItemStack(Items.IRON_SWORD), Component.translatable("exam.shinobipath.tourney.title"),
                Component.translatable(finalist ? "exam.shinobipath.tourney.desc_finals" : "exam.shinobipath.tourney.desc_open", PRIZE), 0,
                Component.translatable("exam.shinobipath.tourney.join"), true), Tournament::register);
    }

    static void register(ServerPlayer p) {
        if (running() || QUEUE.contains(p.getUUID())) return;
        QUEUE.add(p.getUUID());
        long now = p.server.overworld().getGameTime();
        if (startAt == 0) {
            startAt = now + COUNTDOWN;
            for (ServerPlayer o : p.server.getPlayerList().getPlayers())
                o.displayClientMessage(Component.translatable("exam.shinobipath.tourney.announce", p.getDisplayName()).withStyle(ChatFormatting.GOLD), false);
        }
        if (QUEUE.size() >= SIZE) startAt = Math.min(startAt, now + 100);
        p.displayClientMessage(Component.translatable("exam.shinobipath.tourney.registered", Math.max(0, (startAt - now) / 20)).withStyle(ChatFormatting.GOLD), false);
    }

    static BlockPos arena(MinecraftServer server) {
        LeafSite s = LeafSite.get(server);
        if (s.placed()) return s.marker("arena");
        ServerPlayer first = SEATS.isEmpty() ? null : server.getPlayerList().getPlayer(SEATS.get(0));
        return first != null ? first.blockPosition() : server.overworld().getSharedSpawnPos();
    }

    static void tell(MinecraftServer server, Component c) {
        for (UUID u : SEATS) {
            ServerPlayer p = server.getPlayerList().getPlayer(u);
            if (p != null) p.displayClientMessage(c, false);
        }
    }

    static void begin(MinecraftServer server) {
        List<Entrant> list = new ArrayList<>();
        SEATS.clear();
        for (UUID u : new ArrayList<>(QUEUE)) {
            ServerPlayer p = server.getPlayerList().getPlayer(u);
            if (p == null || list.size() >= SIZE) continue;
            list.add(new Entrant(u, p.getGameProfile().getName(), 0));
            SEATS.add(u);
            QUEUE.remove(u);
        }
        startAt = QUEUE.isEmpty() ? 0 : server.overworld().getGameTime() + COUNTDOWN;
        if (list.isEmpty()) return;
        var r = server.overworld().random;
        List<String> names = new ArrayList<>(List.of(NAMES));
        Collections.shuffle(names, new java.util.Random(r.nextLong()));
        while (list.size() < SIZE) list.add(new Entrant(null, names.remove(0), 2 + (r.nextInt(4) == 0 ? 1 : 0)));
        Collections.shuffle(list, new java.util.Random(r.nextLong()));
        bracket = list;
        winners = new ArrayList<>();
        round = 0;
        matchIdx = 0;
        match = null;
        pause = server.overworld().getGameTime() + 60;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.size(); i += 2) sb.append(i == 0 ? "" : ",  ").append(list.get(i).name()).append(" v ").append(list.get(i + 1).name());
        tell(server, Component.translatable("exam.shinobipath.tourney.bracket", sb.toString()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
    }

    static void end() {
        bracket = null;
        match = null;
        winners = new ArrayList<>();
        SEATS.clear();
    }

    static void next(MinecraftServer server) {
        ServerLevel sl = server.overworld();
        if (matchIdx * 2 >= bracket.size()) {
            bracket = winners;
            winners = new ArrayList<>();
            matchIdx = 0;
            round++;
            if (bracket.size() <= 1) { champion(server, bracket.isEmpty() ? null : bracket.get(0)); end(); return; }
            tell(server, Component.translatable("exam.shinobipath.tourney.round_" + Math.min(round, 2)).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            pause = sl.getGameTime() + 60;
            return;
        }
        Entrant a = bracket.get(matchIdx * 2), b = bracket.get(matchIdx * 2 + 1);
        if (a.npc() && b.npc()) {
            boolean aw = a.tier() + sl.random.nextFloat() * 2 > b.tier() + sl.random.nextFloat() * 2;
            decide(server, aw ? a : b, aw ? b : a);
            return;
        }
        // a player is always on the south side; an examinee, or the second player, stands north
        if (a.npc()) { Entrant x = a; a = b; b = x; }
        BlockPos at = arena(server);
        ServerPlayer pa = server.getPlayerList().getPlayer(a.player());
        ServerPlayer pb = b.npc() ? null : server.getPlayerList().getPlayer(b.player());
        if (pa == null) { decide(server, b, a); return; }
        if (!b.npc() && pb == null) { decide(server, a, b); return; }
        place(pa, at, -5.5);
        UUID foe = null;
        if (b.npc()) {
            NinjaFoe f = VillageReg.SHINOBI.get().create(sl);
            if (f == null) { decide(server, a, b); return; }
            f.examFor = pa.getUUID();
            f.examRank = b.tier() + round;
            f.setup(Role.SPAR, 0, Math.min(4, b.tier() + round));
            f.entrant = b.name();
            f.setCustomName(Component.literal(b.name()));
            f.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 4.5, 180, 0);
            f.setTarget(pa);
            sl.addFreshEntity(f);
            Bosses.fx(sl, "smoke_puff", f.position().add(0, 0.9, 0), 1.3f, 16, null);
            foe = f.getUUID();
        } else place(pb, at, 4.5);
        match = new Match(a, b, foe, sl.getGameTime() + MATCH_T);
        tell(server, Component.translatable("exam.shinobipath.tourney.match", a.name(), b.name()).withStyle(ChatFormatting.YELLOW));
        sl.playSound(null, at, SoundEvents.RAID_HORN.value(), SoundSource.PLAYERS, 0.5f, 1.5f);
    }

    static void place(ServerPlayer p, BlockPos at, double dz) {
        ServerLevel sl = p.server.overworld();
        if (p.level() != sl) p.teleportTo(sl, at.getX() + 0.5, at.getY(), at.getZ() + dz, dz < 0 ? 0 : 180, 0);
        else { p.teleportTo(at.getX() + 0.5, at.getY(), at.getZ() + dz); p.setYRot(dz < 0 ? 0 : 180); }
        p.setHealth(p.getMaxHealth());
        p.removeAllEffects();
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        d.chakra = Chakra.max(d);
        Chakra.sync(p, true);
    }

    static void decide(MinecraftServer server, Entrant win, Entrant lose) {
        winners.add(win);
        matchIdx++;
        if (match != null && match.foe() != null) {
            for (ServerLevel l : server.getAllLevels()) {
                Entity f = l.getEntity(match.foe());
                if (f != null) { Bosses.fx(l, "smoke_puff", f.position().add(0, 0.9, 0), 1.3f, 16, null); f.discard(); }
            }
        }
        match = null;
        pause = server.overworld().getGameTime() + 40;
        tell(server, Component.translatable("exam.shinobipath.tourney.result", win.name(), lose.name()).withStyle(ChatFormatting.GREEN));
        if (!win.npc()) {
            ServerPlayer p = server.getPlayerList().getPlayer(win.player());
            if (p != null) {
                Progression.addXp(p, 300 + round * 200);
                ShinobiData d = p.getData(ModAttachments.SHINOBI);
                if (d.rank == Rank.GENIN && ChuninExam.stage(p).equals("finals")) {
                    ChuninExam.setStage(p, "");
                    p.displayClientMessage(Component.translatable("exam.shinobipath.chunin.promoted").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD), false);
                    Progression.promote(p, Rank.CHUNIN);
                }
            }
        }
    }

    static void champion(MinecraftServer server, @Nullable Entrant e) {
        if (e == null) return;
        for (ServerPlayer o : server.getPlayerList().getPlayers())
            o.displayClientMessage(Component.translatable("exam.shinobipath.tourney.champion", e.name()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
        if (e.npc()) return;
        ServerPlayer p = server.getPlayerList().getPlayer(e.player());
        if (p == null) return;
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        d.ryo += PRIZE;
        Progression.addXp(p, 1000);
        Chakra.sync(p, true);
        p.level().playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1f, 1f);
    }

    /** Called from the exam opponent's yield: the examinee in the current match has had enough. */
    static boolean npcYields(NinjaFoe f) {
        if (match == null || match.foe() == null || !match.foe().equals(f.getUUID()) || f.getServer() == null) return false;
        decide(f.getServer(), match.a(), match.b());
        return true;
    }

    static boolean inMatch(ServerPlayer p) {
        return match != null && (p.getUUID().equals(match.a().player()) || p.getUUID().equals(match.b().player()));
    }

    static void lose(ServerPlayer p) {
        if (!inMatch(p)) return;
        boolean aLost = p.getUUID().equals(match.a().player());
        decide(p.server, aLost ? match.b() : match.a(), aLost ? match.a() : match.b());
        p.setHealth(Math.max(p.getHealth(), 4));
    }

    @SubscribeEvent
    static void onTick(ServerTickEvent.Post e) {
        MinecraftServer server = e.getServer();
        if (server.getTickCount() % 10 != 5) return;
        long now = server.overworld().getGameTime();
        if (!running()) {
            if (startAt > 0 && now >= startAt) begin(server);
            else if (startAt > 0 && (startAt - now) % 400 < 10 && startAt - now > 0) {
                for (UUID u : QUEUE) {
                    ServerPlayer p = server.getPlayerList().getPlayer(u);
                    if (p != null) p.displayClientMessage(Component.translatable("exam.shinobipath.tourney.soon", (startAt - now) / 20), true);
                }
            }
            return;
        }
        if (now < pause) return;
        if (match == null) { next(server); return; }
        Match m = match;
        ServerPlayer pa = server.getPlayerList().getPlayer(m.a().player());
        ServerPlayer pb = m.b().npc() ? null : server.getPlayerList().getPlayer(m.b().player());
        Vec3 c = Vec3.atCenterOf(arena(server));
        if (pa == null || pa.position().distanceTo(c) > 40) { decide(server, m.b(), m.a()); return; }
        if (!m.b().npc() && (pb == null || pb.position().distanceTo(c) > 40)) { decide(server, m.a(), m.b()); return; }
        if (m.b().npc() && m.foe() != null && server.overworld().getEntity(m.foe()) == null) { decide(server, m.a(), m.b()); return; }
        if (now > m.ends()) {
            float ha = pa.getHealth() / pa.getMaxHealth(), hb;
            if (pb != null) hb = pb.getHealth() / pb.getMaxHealth();
            else { Entity f = server.overworld().getEntity(m.foe()); hb = f instanceof NinjaFoe nf ? nf.getHealth() / nf.getMaxHealth() : 0; }
            tell(server, Component.translatable("exam.shinobipath.tourney.time").withStyle(ChatFormatting.YELLOW));
            decide(server, ha >= hb ? m.a() : m.b(), ha >= hb ? m.b() : m.a());
        }
    }

    /** Nobody dies in the tournament: the blow that would take you under two hearts ends your match instead. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onDamage(LivingDamageEvent.Pre e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !inMatch(p)) return;
        if (p.getHealth() - e.getNewDamage() <= 4) {
            e.setNewDamage(Math.max(0, p.getHealth() - 4));
            lose(p);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    static void onDeath(LivingDeathEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && inMatch(p)) {
            e.setCanceled(true);
            p.setHealth(4);
            lose(p);
        }
    }
}
