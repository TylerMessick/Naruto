package com.tylermessick.shinobipath.village;

import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.Progression;
import com.tylermessick.shinobipath.core.Rank;
import com.tylermessick.shinobipath.core.ShinobiData;
import com.tylermessick.shinobipath.net.S2CNpcScreen.Row;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Rank exams (GDD: Ninja ranks), kept simple for 0.1: reach level 10 of your rank, meet the rank's mission count (and
 * know Clone Jutsu for the Academy, clear the Land of Waves for Jonin), then win a one-on-one match against an exam
 * opponent on the training ground. The opponent yields at low health; you have three minutes and must stay close.
 */
@EventBusSubscriber(modid = com.tylermessick.shinobipath.ShinobiPath.MOD_ID)
public final class Exams {
    private Exams() {}

    static final int TIME = 20 * 180;

    record Exam(UUID foe, Rank to, long ends, BlockPos where) {}

    static final Map<UUID, Exam> RUNNING = new HashMap<>();

    record Step(Rank to, int missions, String needJutsu, boolean waves, int foeTier) {}

    static List<Step> next(ShinobiData d) {
        return switch (d.rank) {
            case ACADEMY -> List.of(new Step(Rank.GENIN, 0, "clone_jutsu", false, 1));
            case GENIN -> List.of(new Step(Rank.CHUNIN, 5, null, false, 2));
            case CHUNIN -> List.of(new Step(Rank.JONIN, 15, null, true, 3));
            case JONIN -> List.of(new Step(Rank.SANNIN, 30, null, true, 4), new Step(Rank.ANBU, 20, null, true, 4));
            case ANBU -> List.of(new Step(Rank.SANNIN, 30, null, true, 4));
            case SANNIN -> List.of(new Step(Rank.KAGE, 50, null, true, 5));
            case KAGE -> List.of();
        };
    }

    static List<Component> unmet(ServerPlayer p, ShinobiData d, Step s) {
        List<Component> out = new ArrayList<>();
        if (d.testMode) return out; // test mode: any rank exam can be taken straight away
        if (!Progression.examReady(d)) out.add(Component.translatable("exam.shinobipath.need_level", d.level, d.rank.examLevel()));
        if (d.missionsDone < s.missions()) out.add(Component.translatable("exam.shinobipath.need_missions", d.missionsDone, s.missions()));
        if (s.needJutsu() != null && !d.learned.contains(s.needJutsu()))
            out.add(Component.translatable("exam.shinobipath.need_jutsu", Component.translatable("jutsu.shinobipath." + s.needJutsu())));
        if (s.waves() && !p.getPersistentData().getBoolean("shinobipath_waves_cleared")) out.add(Component.translatable("exam.shinobipath.need_waves"));
        return out;
    }

    static Component header(ServerPlayer p) {
        if (p.getData(ModAttachments.SHINOBI).rank == Rank.GENIN && !RUNNING.containsKey(p.getUUID())) return ChuninExam.header(p);
        return headerDefault(p);
    }

    static Component headerDefault(ServerPlayer p) {
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        if (RUNNING.containsKey(p.getUUID())) return Component.translatable("exam.shinobipath.running");
        if (d.rank == Rank.KAGE) return Component.translatable("exam.shinobipath.kage");
        return Component.translatable("npc.shinobipath.proctor.greet", Component.translatable(d.rank.langKey()));
    }

    static List<Services.Offer> offers(ServerPlayer p) {
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        List<Services.Offer> out = new ArrayList<>();
        if (RUNNING.containsKey(p.getUUID())) return out;
        if (d.rank == Rank.GENIN) return ChuninExam.offers(p);
        if (d.rank.tier() >= Rank.CHUNIN.tier()) out.add(Tournament.row(p));
        for (Step s : next(d)) {
            List<Component> un = unmet(p, d, s);
            MutableComponent detail = Component.empty();
            if (un.isEmpty()) detail.append(Component.translatable("exam.shinobipath.ready"));
            else for (int i = 0; i < un.size(); i++) { if (i > 0) detail.append("  "); detail.append(un.get(i)); }
            out.add(new Services.Offer(new Row(new ItemStack(Items.IRON_SWORD), Component.translatable("exam.shinobipath.title", Component.translatable(s.to().langKey())),
                    detail, 0, Component.translatable("exam.shinobipath.begin"), un.isEmpty()), sp -> begin(sp, s)));
        }
        return out;
    }

    static void begin(ServerPlayer p, Step s) {
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        if (RUNNING.containsKey(p.getUUID()) || !unmet(p, d, s).isEmpty()) return;
        ServerLevel sl = p.serverLevel();
        LeafSite site = LeafSite.get(p.server);
        BlockPos arena = site.placed() ? site.marker("arena") : p.blockPosition();
        if (site.placed()) p.teleportTo(arena.getX() + 0.5, arena.getY(), arena.getZ() - 5.5);
        NinjaFoe foe = VillageReg.SHINOBI.get().create(sl);
        if (foe == null) return;
        foe.examFor = p.getUUID();
        foe.examRank = s.foeTier();
        foe.setup(Role.SPAR, 0, Math.min(4, s.foeTier()));
        foe.moveTo(arena.getX() + 0.5, arena.getY(), arena.getZ() + 4.5, 180, 0);
        foe.setTarget(p);
        sl.addFreshEntity(foe);
        Bosses.fx(sl, "smoke_puff", foe.position().add(0, 0.9, 0), 1.3f, 16, null);
        RUNNING.put(p.getUUID(), new Exam(foe.getUUID(), s.to(), sl.getGameTime() + TIME, arena));
        p.closeContainer();
        p.displayClientMessage(Component.translatable("exam.shinobipath.start", Component.translatable(s.to().langKey())).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
        sl.playSound(null, p.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.PLAYERS, 0.5f, 1.4f);
    }

    /** The opponent drops to low health: the exam is passed. */
    static void opponentYields(NinjaFoe foe) {
        if (foe.isRemoved() || foe.examFor == null) return;
        if (Tournament.npcYields(foe)) return;
        MinecraftServer server = foe.getServer();
        ServerPlayer p = server == null ? null : server.getPlayerList().getPlayer(foe.examFor);
        Exam e = RUNNING.remove(foe.examFor);
        Bosses.fx((ServerLevel) foe.level(), "smoke_puff", foe.position().add(0, 0.9, 0), 1.3f, 16, null);
        foe.discard();
        if (p == null || e == null) return;
        p.displayClientMessage(Component.translatable("exam.shinobipath.passed").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD), false);
        Progression.promote(p, e.to());
        if (e.to() == Rank.GENIN && !p.getInventory().contains(new ItemStack(com.tylermessick.shinobipath.gear.GearReg.HEADBAND.get()))) {
            ItemStack band = new ItemStack(com.tylermessick.shinobipath.gear.GearReg.HEADBAND.get());
            if (!p.getInventory().add(band)) p.drop(band, false);
            p.displayClientMessage(Component.translatable("exam.shinobipath.headband").withStyle(ChatFormatting.AQUA), false);
        }
    }

    static boolean running(ServerPlayer p) { return RUNNING.containsKey(p.getUUID()); }

    static void fail(MinecraftServer server, UUID who, String why) {
        Exam e = RUNNING.remove(who);
        if (e == null) return;
        for (ServerLevel l : server.getAllLevels()) {
            Entity f = l.getEntity(e.foe());
            if (f != null) {
                Bosses.fx(l, "smoke_puff", f.position().add(0, 0.9, 0), 1.3f, 16, null);
                f.discard();
            }
        }
        ServerPlayer p = server.getPlayerList().getPlayer(who);
        if (p != null) p.displayClientMessage(Component.translatable("exam.shinobipath.failed_" + why).withStyle(ChatFormatting.RED), false);
    }

    @SubscribeEvent
    static void onTick(ServerTickEvent.Post e) {
        MinecraftServer server = e.getServer();
        if (server.getTickCount() % 10 != 0 || RUNNING.isEmpty()) return;
        long now = server.overworld().getGameTime();
        for (var en : new ArrayList<>(RUNNING.entrySet())) {
            ServerPlayer p = server.getPlayerList().getPlayer(en.getKey());
            if (p == null) { fail(server, en.getKey(), "left"); continue; }
            if (now > en.getValue().ends()) { fail(server, en.getKey(), "time"); continue; }
            BlockPos w = en.getValue().where();
            if (p.position().distanceToSqr(Vec3.atCenterOf(w)) > 48 * 48) fail(server, en.getKey(), "left");
        }
    }

    @SubscribeEvent
    static void onDeath(LivingDeathEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && RUNNING.containsKey(p.getUUID())) {
            e.setCanceled(true);
            p.setHealth(4);
            fail(p.server, p.getUUID(), "down");
        }
    }
}
