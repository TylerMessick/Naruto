package com.tylermessick.shinobipath.village;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.Progression;
import com.tylermessick.shinobipath.core.Rank;
import com.tylermessick.shinobipath.core.ShinobiData;
import com.tylermessick.shinobipath.gear.ExamScrollItem;
import com.tylermessick.shinobipath.gear.GearReg;
import com.tylermessick.shinobipath.net.S2CNpcScreen.Row;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * The Chunin Exam arc (GDD: Ninja ranks, Chunin Exams; 0.2). Genin who meet the rank's requirements take it at the
 * proctor in three parts:
 * 1. Written test: ten questions, seven right to pass. Failing means waiting a day to sit it again.
 * 2. Forest of Death: you start at a gate holding one scroll, Heaven or Earth. Take the other from a rival examinee
 *    team and reach the tower with both, unopened, within twelve minutes. Partway through, a stranger hunting
 *    examinees steps out of the trees; hold out until they withdraw. Falling, leaving or opening a scroll fails it.
 * 3. Finals: register for the tournament (see {@link Tournament}). Winning a match there makes you Chunin.
 */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID)
public final class ChuninExam {
    private ChuninExam() {}

    static final String KEY = "shinobipath_chunin";
    static final int QUESTIONS = 10, PASS = 7, FOREST_T = 20 * 60 * 12, AMBUSH_AT = 20 * 150;
    /** Question bank size; answer 0 of each is the right one (shuffled on screen). */
    static final int BANK = 14, ANSWERS = 4;

    static CompoundTag state(Player p) {
        CompoundTag t = p.getPersistentData().getCompound(KEY);
        if (!p.getPersistentData().contains(KEY)) p.getPersistentData().put(KEY, t);
        return t;
    }

    static String stage(Player p) { return state(p).getString("stage"); }

    static void setStage(Player p, String s) { state(p).putString("stage", s); }

    /** True while the proctor's panel should close after a press (the forest has begun). */
    static boolean busy(Player p) { return stage(p).equals("forest"); }

    static long day(Player p) { return p.level().getDayTime() / 24000L; }

    // ------------------------------------------------------------- proctor panel

    static Component header(ServerPlayer p) {
        CompoundTag t = state(p);
        return switch (t.getString("stage")) {
            case "quiz" -> Component.translatable("exam.shinobipath.chunin.question", t.getInt("q") + 1, QUESTIONS,
                    Component.translatable("exam.shinobipath.chunin.q" + order(t)[t.getInt("q")]));
            case "forest_ready" -> Component.translatable("exam.shinobipath.chunin.forest_ready");
            case "forest" -> Component.translatable("exam.shinobipath.chunin.forest_running");
            case "finals" -> Component.translatable("exam.shinobipath.chunin.finals_ready");
            default -> Exams.headerDefault(p);
        };
    }

    static List<Services.Offer> offers(ServerPlayer p) {
        List<Services.Offer> out = new ArrayList<>();
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        CompoundTag t = state(p);
        switch (t.getString("stage")) {
            case "quiz" -> {
                int q = order(t)[t.getInt("q")];
                int[] shown = shuffled(t.getLong("seed") + t.getInt("q"));
                for (int k : shown) {
                    out.add(new Services.Offer(new Row(new ItemStack(Items.PAPER), Component.translatable("exam.shinobipath.chunin.q" + q + ".a" + k),
                            Component.empty(), 0, Component.translatable("exam.shinobipath.chunin.answer"), true), sp -> answer(sp, k == 0)));
                }
            }
            case "forest_ready" -> out.add(new Services.Offer(new Row(new ItemStack(Items.DARK_OAK_SAPLING), Component.translatable("exam.shinobipath.chunin.forest"),
                    Component.translatable("exam.shinobipath.chunin.forest_desc"), 0, Component.translatable("exam.shinobipath.begin"), true), ChuninExam::enterForest));
            case "forest" -> {}
            case "finals" -> out.add(Tournament.row(p));
            default -> {
                Exams.Step s = new Exams.Step(Rank.CHUNIN, 5, null, false, 2);
                List<Component> un = Exams.unmet(p, d, s);
                long retry = t.getLong("retry");
                if (day(p) < retry) un.add(Component.translatable("exam.shinobipath.chunin.retry"));
                var detail = Component.empty();
                if (un.isEmpty()) detail.append(Component.translatable("exam.shinobipath.chunin.written_desc"));
                else for (int i = 0; i < un.size(); i++) { if (i > 0) detail.append("  "); detail.append(un.get(i)); }
                out.add(new Services.Offer(new Row(new ItemStack(Items.WRITABLE_BOOK), Component.translatable("exam.shinobipath.chunin.written"),
                        detail, 0, Component.translatable("exam.shinobipath.begin"), un.isEmpty()), ChuninExam::startQuiz));
            }
        }
        return out;
    }

    // ------------------------------------------------------------- part 1: written test

    static int[] order(CompoundTag t) {
        int[] o = t.getIntArray("order");
        return o.length == QUESTIONS ? o : new int[QUESTIONS];
    }

    static int[] shuffled(long seed) {
        int[] a = {0, 1, 2, 3};
        RandomSource r = RandomSource.create(seed);
        for (int i = a.length - 1; i > 0; i--) { int j = r.nextInt(i + 1); int x = a[i]; a[i] = a[j]; a[j] = x; }
        return a;
    }

    static void startQuiz(ServerPlayer p) {
        CompoundTag t = state(p);
        if (!t.getString("stage").isEmpty()) return;
        RandomSource r = p.getRandom();
        List<Integer> bank = new ArrayList<>();
        for (int i = 0; i < BANK; i++) bank.add(i);
        java.util.Collections.shuffle(bank, new java.util.Random(r.nextLong()));
        int[] o = new int[QUESTIONS];
        for (int i = 0; i < QUESTIONS; i++) o[i] = bank.get(i);
        t.putIntArray("order", o);
        t.putLong("seed", r.nextLong());
        t.putInt("q", 0);
        t.putInt("right", 0);
        t.putString("stage", "quiz");
        p.displayClientMessage(Component.translatable("exam.shinobipath.chunin.quiz_start").withStyle(ChatFormatting.GOLD), false);
        p.level().playSound(null, p.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1f, 0.8f);
    }

    static void answer(ServerPlayer p, boolean right) {
        CompoundTag t = state(p);
        if (!t.getString("stage").equals("quiz")) return;
        if (right) t.putInt("right", t.getInt("right") + 1);
        int q = t.getInt("q") + 1;
        t.putInt("q", q);
        p.level().playSound(null, p.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.7f, 1.2f);
        if (q < QUESTIONS) return;
        int score = t.getInt("right");
        if (score >= PASS) {
            t.putString("stage", "forest_ready");
            p.displayClientMessage(Component.translatable("exam.shinobipath.chunin.quiz_pass", score, QUESTIONS).withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD), false);
            Progression.addXp(p, 200);
        } else {
            t.putString("stage", "");
            t.putLong("retry", day(p) + 1);
            p.displayClientMessage(Component.translatable("exam.shinobipath.chunin.quiz_fail", score, QUESTIONS, PASS).withStyle(ChatFormatting.RED), false);
        }
    }

    // ------------------------------------------------------------- part 2: Forest of Death

    static void enterForest(ServerPlayer p) {
        CompoundTag t = state(p);
        if (!t.getString("stage").equals("forest_ready")) return;
        ServerLevel sl = p.server.overworld();
        LeafSite leaf = LeafSite.get(p.server);
        BlockPos from = leaf.placed() ? leaf.marker("gate") : p.blockPosition();
        p.displayClientMessage(Component.translatable("exam.shinobipath.chunin.forest_building").withStyle(ChatFormatting.GRAY), true);
        BlockPos c = ForestSite.ensure(sl, from);
        ForestSite site = ForestSite.get(sl);
        RandomSource r = p.getRandom();
        BlockPos gate = site.gate(sl, r.nextInt(4));
        if (p.level() != sl) p.teleportTo(sl, gate.getX() + 0.5, gate.getY(), gate.getZ() + 0.5, p.getYRot(), 0);
        else p.teleportTo(gate.getX() + 0.5, gate.getY(), gate.getZ() + 0.5);
        p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(c));
        boolean heaven = r.nextBoolean();
        ItemStack scroll = new ItemStack(heaven ? GearReg.HEAVEN_SCROLL.get() : GearReg.EARTH_SCROLL.get());
        if (!p.getInventory().add(scroll)) p.drop(scroll, false);
        t.putString("scroll", heaven ? "heaven" : "earth");
        t.putString("stage", "forest");
        t.putLong("start", sl.getGameTime());
        t.putLong("ends", sl.getGameTime() + FOREST_T);
        t.putBoolean("ambushed", false);
        // four rival teams of two: two carry the scroll you need, two the one you already have
        for (int team = 0; team < 4; team++) {
            double a = Math.PI * 2 * (team + r.nextDouble() * 0.6) / 4, rad = 22 + r.nextInt(28);
            int x = c.getX() + (int) (Math.cos(a) * rad), z = c.getZ() + (int) (Math.sin(a) * rad);
            int y = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            int skin = r.nextInt(3);
            for (int m = 0; m < 2; m++) {
                NinjaFoe f = VillageReg.SHINOBI.get().create(sl);
                if (f == null) continue;
                f.setup(Role.EXAMINEE, skin, 1 + (team % 2));
                f.examFor = p.getUUID();
                if (m == 0) f.carries = (team < 2) == heaven ? "earth" : "heaven";
                f.moveTo(x + 0.5 + m * 1.5, y, z + 0.5, r.nextFloat() * 360, 0);
                sl.addFreshEntity(f);
            }
        }
        p.displayClientMessage(Component.translatable("exam.shinobipath.chunin.forest_start",
                Component.translatable(heaven ? "item.shinobipath.heaven_scroll" : "item.shinobipath.earth_scroll"),
                Component.translatable(heaven ? "item.shinobipath.earth_scroll" : "item.shinobipath.heaven_scroll")).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
        sl.playSound(null, p.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.PLAYERS, 0.6f, 1.2f);
    }

    static boolean has(Player p, Item it) {
        for (ItemStack s : p.getInventory().items) if (s.is(it)) return true;
        return p.getOffhandItem().is(it);
    }

    static void take(Player p, Item it) {
        for (ItemStack s : p.getInventory().items) if (s.is(it)) { s.shrink(1); return; }
        if (p.getOffhandItem().is(it)) p.getOffhandItem().shrink(1);
    }

    static void clearRivals(ServerPlayer p) {
        ServerLevel sl = p.server.overworld();
        ForestSite site = ForestSite.get(sl);
        if (!site.placed()) return;
        BlockPos c = site.center();
        for (NinjaFoe f : sl.getEntitiesOfClass(NinjaFoe.class, new AABB(c).inflate(ForestSite.R + 40, 80, ForestSite.R + 40),
                f -> p.getUUID().equals(f.examFor))) {
            f.discard();
        }
    }

    static void passForest(ServerPlayer p) {
        take(p, GearReg.HEAVEN_SCROLL.get());
        take(p, GearReg.EARTH_SCROLL.get());
        clearRivals(p);
        setStage(p, "finals");
        Progression.addXp(p, 500);
        p.displayClientMessage(Component.translatable("exam.shinobipath.chunin.forest_pass").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD), false);
        p.level().playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.8f, 1f);
    }

    static void failForest(ServerPlayer p, String why) {
        if (!stage(p).equals("forest")) return;
        setStage(p, "forest_ready");
        clearRivals(p);
        while (has(p, GearReg.HEAVEN_SCROLL.get())) take(p, GearReg.HEAVEN_SCROLL.get());
        while (has(p, GearReg.EARTH_SCROLL.get())) take(p, GearReg.EARTH_SCROLL.get());
        p.displayClientMessage(Component.translatable("exam.shinobipath.chunin.forest_fail_" + why).withStyle(ChatFormatting.RED), false);
        if (why.equals("down")) {
            ServerLevel sl = p.server.overworld();
            BlockPos g = ForestSite.get(sl).gate(sl, 2);
            p.teleportTo(g.getX() + 0.5, g.getY(), g.getZ() + 0.5);
        }
    }

    /** A scroll's seal was broken. In the forest, that ends the exam. */
    public static void opened(Player p) {
        if (p instanceof ServerPlayer sp && stage(p).equals("forest")) failForest(sp, "opened");
        else p.displayClientMessage(Component.translatable("exam.shinobipath.chunin.sealed"), true);
    }

    static void dropScroll(NinjaFoe f) {
        Item it = f.carries.equals("heaven") ? GearReg.HEAVEN_SCROLL.get() : GearReg.EARTH_SCROLL.get();
        ItemEntity e = new ItemEntity(f.level(), f.getX(), f.getY() + 0.5, f.getZ(), new ItemStack(it));
        e.setGlowingTag(true);
        f.level().addFreshEntity(e);
        f.carries = "";
    }

    static void spawnAmbusher(ServerPlayer p) {
        ServerLevel sl = p.serverLevel();
        Vec3 back = p.getLookAngle().multiply(-1, 0, -1).normalize().scale(8);
        int x = (int) (p.getX() + back.x), z = (int) (p.getZ() + back.z);
        int y = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        NinjaFoe f = VillageReg.SHINOBI.get().create(sl);
        if (f == null) return;
        f.setup(Role.AMBUSHER, 0, 3);
        f.examFor = p.getUUID();
        f.moveTo(x + 0.5, y, z + 0.5, 0, 0);
        f.setTarget(p);
        sl.addFreshEntity(f);
        Bosses.fx(sl, "smoke_puff", f.position().add(0, 0.9, 0), 1.6f, 18, null);
        p.displayClientMessage(Component.translatable("exam.shinobipath.chunin.ambush").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD), false);
        sl.playSound(null, f.blockPosition(), SoundEvents.WARDEN_NEARBY_CLOSER, SoundSource.HOSTILE, 1f, 0.6f);
    }

    static void ambusherYields(NinjaFoe f) {
        if (f.isRemoved()) return;
        ServerLevel sl = (ServerLevel) f.level();
        Bosses.fx(sl, "smoke_puff", f.position().add(0, 0.9, 0), 1.8f, 20, null);
        f.discard();
        ServerPlayer p = f.examFor == null ? null : sl.getServer().getPlayerList().getPlayer(f.examFor);
        if (p == null) return;
        p.displayClientMessage(Component.translatable("exam.shinobipath.chunin.ambush_end").withStyle(ChatFormatting.DARK_PURPLE), false);
        Progression.addXp(p, 400);
        state(p).putBoolean("ambush_won", true);
    }

    @SubscribeEvent
    static void onTick(ServerTickEvent.Post e) {
        MinecraftServer server = e.getServer();
        if (server.getTickCount() % 10 != 3) return;
        ServerLevel sl = server.overworld();
        ForestSite site = ForestSite.get(sl);
        long now = sl.getGameTime();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (!p.getPersistentData().contains(KEY)) continue;
            CompoundTag t = state(p);
            if (!t.getString("stage").equals("forest")) continue;
            if (now > t.getLong("ends")) { failForest(p, "time"); continue; }
            if (p.level() != sl || p.position().distanceTo(Vec3.atCenterOf(site.center())) > ForestSite.R + 30) { failForest(p, "left"); continue; }
            if (site.inTower(p.position()) && has(p, GearReg.HEAVEN_SCROLL.get()) && has(p, GearReg.EARTH_SCROLL.get())) { passForest(p); continue; }
            if (!t.getBoolean("ambushed") && now - t.getLong("start") > AMBUSH_AT && site.inside(p.position()) && !site.inTower(p.position())) {
                t.putBoolean("ambushed", true);
                spawnAmbusher(p);
            }
            if (now % 400 < 10) {
                long left = (t.getLong("ends") - now) / 20;
                p.displayClientMessage(Component.translatable("exam.shinobipath.chunin.forest_left", left / 60, String.format("%02d", left % 60)), true);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    static void onDeath(LivingDeathEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && p.getPersistentData().contains(KEY) && stage(p).equals("forest")) {
            e.setCanceled(true);
            p.setHealth(4);
            p.removeAllEffects();
            failForest(p, "down");
        }
    }

    public static void init() {
        ExamScrollItem.onOpen = ChuninExam::opened;
    }
}
