package com.tylermessick.shinobipath.village;

import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.Rank;
import com.tylermessick.shinobipath.core.ShinobiData;
import com.tylermessick.shinobipath.invasion.InvasionReg;
import com.tylermessick.shinobipath.invasion.Structures03;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * The 0.3 story arc as A-rank missions at the desk (GDD: Invasion of the Leaf and Sasuke Retrieval), Chunin and up.
 * All characters are original stand-ins.
 *
 * - The Invasion: Sound and Sand shinobi storm the Leaf in three waves. Then the Serpent Sage rises in the square,
 *   and once he falls, the Sand Warden takes the arena; beaten down, he lets Shukaku loose if it is free.
 * - The Serpent Lab: infiltrate the Sage's hidden lab and defeat him there. He carries the snake contract.
 * - Retrieval: Kuro, a Leaf shinobi, has defected. Follow his trail past two Sound elites and the Bone Wraith to the
 *   Valley of the End and bring him down there.
 */
public final class ArcMissions {
    private ArcMissions() {}

    public static final String TAG = "shinobipath_arc";

    static void plans(ServerPlayer p, RandomSource r, BlockPos home, List<Missions.Plan> out) {
        if (p.getData(ModAttachments.SHINOBI).rank.tier() < Rank.CHUNIN.tier()) return;
        // ANBU contracts (GDD: stealth and assassination): one marked target and its guards, for ANBU members only
        if (com.tylermessick.shinobipath.invasion.Factions.anbu(p.getData(ModAttachments.SHINOBI)))
            out.add(new Missions.Plan("anbu_contract", "A", "anbu_contract", "", 1, 2600, 3600, Missions.away(home, r, 600, 1000)));
        LeafSite leaf = LeafSite.get(p.server);
        out.add(new Missions.Plan("invasion", "A", "invasion", "", 5, 1500, 2500, leaf.ready() ? leaf.marker("square") : home));
        out.add(new Missions.Plan("serpent_lab", "A", "serpent_lab", "", 1, 1800, 2800, Missions.away(home, r, 700, 1100)));
        out.add(new Missions.Plan("retrieval", "A", "retrieval", "", 4, 2200, 3400, Missions.away(home, r, 900, 1300)));
        if (p.getData(ModAttachments.SHINOBI).rank.tier() >= Rank.JONIN.tier() && com.tylermessick.shinobipath.core.Versions.live("0.4"))
            out.add(new Missions.Plan("valley", "S", "valley", "", 1, 5000, 6000, Missions.away(home, r, 1000, 1400)));
        if (p.getData(ModAttachments.SHINOBI).rank.tier() >= Rank.JONIN.tier() && com.tylermessick.shinobipath.core.Versions.live("0.5")) {
            out.add(new Missions.Plan("clay_artist", "S", "clay_artist", "", 1, 6000, 7000, Missions.away(home, r, 900, 1300)));
            out.add(new Missions.Plan("immortals", "S", "immortals", "", 2, 7000, 8000, Missions.away(home, r, 900, 1300)));
            out.add(new Missions.Plan("crow", "S", "crow", "", 1, 8000, 9000, Missions.away(home, r, 1000, 1400)));
            out.add(new Missions.Plan("shark", "S", "shark", "", 1, 7000, 8000, Missions.away(home, r, 1000, 1400)));
            out.add(new Missions.Plan("akatsuki_hideout", "S", "akatsuki_hideout", "", 2, 9000, 11000, Missions.away(home, r, 1100, 1500)));
            var sd = p.getData(ModAttachments.SHINOBI);
            if (sd.rare != null && sd.rare.getPath().equals("sharingan"))
                out.add(new Missions.Plan("clan_hideout", "S", "clan_hideout", "", 1, 4000, 6000, Missions.away(home, r, 900, 1300)));
            if (p.getData(ModAttachments.SHINOBI).contract.equals("toad") && p.getData(ModAttachments.SHINOBI).sage.isEmpty())
                out.add(new Missions.Plan("myoboku", "S", "myoboku", "", 1, 500, 4000, Missions.away(home, r, 1200, 1600)));
        }
        if (p.getData(ModAttachments.SHINOBI).rank.tier() >= Rank.JONIN.tier() && com.tylermessick.shinobipath.core.Versions.live("0.6") && leaf.ready())
            out.add(new Missions.Plan("assault", "S", "assault", "", 1, 9000, 10000, leaf.marker("square")));
        if (p.getData(ModAttachments.SHINOBI).rank.tier() >= Rank.JONIN.tier() && com.tylermessick.shinobipath.core.Versions.live("0.7"))
            out.add(new Missions.Plan("war_front", "S", "war_front", "", 1, 11000, 12000, Missions.away(home, r, 1300, 1700)));
        // 0.8: the war's last battles, for members of the Allied Shinobi Forces
        if (p.getData(ModAttachments.SHINOBI).rank.tier() >= Rank.JONIN.tier() && com.tylermessick.shinobipath.core.Versions.live("0.8") && p.getData(ModAttachments.SHINOBI).allied) {
            out.add(new Missions.Plan("old_ghost", "S", "old_ghost", "", 1, 14000, 15000, Missions.away(home, r, 1400, 1800)));
            out.add(new Missions.Plan("ten_tails", "S", "ten_tails", "", 1, 16000, 18000, Missions.away(home, r, 1500, 1900)));
        }
        // 0.9: the ancient ruins
        if (p.getData(ModAttachments.SHINOBI).rank.tier() >= Rank.JONIN.tier() && com.tylermessick.shinobipath.core.Versions.live("0.9"))
            out.add(new Missions.Plan("ruins", "S", "ruins", "", 1, 12000, 14000, Missions.away(home, r, 1800, 2400)));
        // 1.0: the last arc, once the ruins are cleared
        var ruins = com.tylermessick.shinobipath.invasion.Ruins09.State.get(p.server);
        if (p.getData(ModAttachments.SHINOBI).rank.tier() >= Rank.JONIN.tier() && com.tylermessick.shinobipath.core.Versions.live("1.0") && ruins.cleared && ruins.gate != 0)
            out.add(new Missions.Plan("final", "S", "final", "", 1, 25000, 30000, BlockPos.of(ruins.gate)));
        // 1.1: the wanderers come back to the ruins once the Empress is sealed
        if (p.getData(ModAttachments.SHINOBI).rank.tier() >= Rank.JONIN.tier() && com.tylermessick.shinobipath.core.Versions.live("1.1") && ruins.empressDown && ruins.gate != 0)
            out.add(new Missions.Plan("wanderers", "S", "wanderers", "", 1, 20000, 24000, BlockPos.of(ruins.gate).offset(0, 0, -14)));
    }

    static Component goal(Missions.Plan m) {
        return Component.translatable("mission.shinobipath.goal." + m.kind(), m.at().getX(), m.at().getZ());
    }

    static NinjaFoe spawn(ServerLevel sl, ServerPlayer p, Role role, int skin, int tier, Vec3 at) {
        NinjaFoe f = (role == Role.SOUND || role == Role.PUPPETEER || role == Role.SAND_SHINOBI ? VillageReg.ROGUE_NINJA : VillageReg.SHINOBI).get().create(sl);
        if (f == null) return null;
        f.setup(role, skin, tier);
        f.setPersistenceRequired();
        f.getPersistentData().putString(TAG, p.getUUID().toString());
        int y = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) at.x, (int) at.z);
        f.moveTo(at.x, y, at.z, sl.random.nextFloat() * 360, 0);
        f.setTarget(p);
        hardIfCleared(p, f);
        if (f instanceof NinjaFoe mf) mf.asMissionFoe();
        sl.addFreshEntity(f);
        Bosses.fx(sl, "smoke_puff", f.position().add(0, 0.9, 0), 1.3f, 16, null);
        return f;
    }

    /** A boss this player has already beaten comes back in Hard Mode, and the mission pays a second reward. */
    static void hardIfCleared(ServerPlayer p, NinjaFoe f) {
        if (!f.role().boss() || !p.getData(ModAttachments.SHINOBI).echoes.contains(f.role().id())) return;
        f.makeHard();
        CompoundTag t = Missions.active(p);
        if (t != null && !t.getBoolean("hard")) {
            t.putBoolean("hard", true);
            p.displayClientMessage(Component.translatable("arc.shinobipath.hard").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
            com.tylermessick.shinobipath.guide.Guide.hint(p, "hard_mode");
        }
    }

    /** Spawns a foe on the hall floor itself, not on the surface above it. */
    static void hall(ServerLevel sl, ServerPlayer p, Role role, Vec3 at) {
        NinjaFoe f = (role == Role.SOUND || role == Role.PUPPETEER || role == Role.SAND_SHINOBI ? VillageReg.ROGUE_NINJA : VillageReg.SHINOBI).get().create(sl);
        if (f == null) return;
        f.setup(role, 0, 5);
        f.setPersistenceRequired();
        f.getPersistentData().putString(TAG, p.getUUID().toString());
        f.moveTo(at.x, at.y, at.z, sl.random.nextFloat() * 360, 0);
        f.setTarget(p);
        if (f instanceof NinjaFoe mf) mf.asMissionFoe();
        sl.addFreshEntity(f);
        if (role.akatsuki()) named(f, role.id());
        hardIfCleared(p, f);
    }

    static void say(ServerPlayer p, String key, Object... args) {
        p.displayClientMessage(Component.translatable("arc.shinobipath." + key, args).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
    }

    static int alive(ServerLevel sl, ServerPlayer p, BlockPos around) {
        String me = p.getUUID().toString();
        return sl.getEntitiesOfClass(NinjaFoe.class, new net.minecraft.world.phys.AABB(around).inflate(140, 60, 140),
                f -> me.equals(f.getPersistentData().getString(TAG))).size();
    }

    /** Every second while an arc mission is active. */
    static void tick(ServerPlayer p, CompoundTag t) {
        ServerLevel sl = p.serverLevel();
        BlockPos at = BlockPos.of(t.getLong("at"));
        String kind = t.getString("kind");
        int stage = t.getInt("stage");
        double dx = p.getX() - at.getX(), dz = p.getZ() - at.getZ(), d2 = dx * dx + dz * dz;
        RandomSource r = sl.random;
        switch (kind) {
            case "invasion" -> {
                if (stage == 0 && d2 < 70 * 70) {
                    t.putInt("stage", 1);
                    say(p, "invasion.start");
                    wave(sl, p, at, 1);
                    sl.playSound(null, at, SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 2f, 0.7f);
                } else if (stage >= 1 && stage <= 3 && alive(sl, p, at) == 0) {
                    t.putInt("have", stage);
                    if (stage < 3) { t.putInt("stage", stage + 1); say(p, "invasion.wave", stage + 1); wave(sl, p, at, stage + 1); }
                    else {
                        t.putInt("stage", 4);
                        say(p, "invasion.serpent");
                        spawn(sl, p, Role.SERPENT, 0, 4, Vec3.atCenterOf(at));
                    }
                }
            }
            case "serpent_lab" -> {
                if (stage == 0 && d2 < 64 * 64) {
                    t.putInt("stage", 1);
                    BlockPos room = Structures03.serpentLab(sl, new BlockPos(at.getX(), sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ()), at.getZ()));
                    t.putLong("at", room.asLong());
                    say(p, "lab.found");
                    spawn(sl, p, Role.SERPENT, 0, 4, Vec3.atCenterOf(room).add(0, 0, -6));
                    for (int i = 0; i < 3; i++) spawn(sl, p, Role.SOUND, i % 2, 2, Vec3.atCenterOf(room).add(i * 2 - 2, 0, 4));
                }
            }
            case "retrieval" -> {
                // the trail runs from the Leaf gate to the valley; checkpoints at 35%, 60% and 85% of the way
                LeafSite leaf = LeafSite.get(p.server);
                BlockPos gate = leaf.ready() ? leaf.marker("gate") : BlockPos.of(t.getLong("from"));
                if (!t.contains("from")) t.putLong("from", p.blockPosition().asLong());
                float[] marks = {0.35f, 0.6f, 0.85f, 1f};
                if (stage >= marks.length) return;
                Vec3 g = Vec3.atCenterOf(gate), v = Vec3.atCenterOf(at);
                Vec3 cp = g.add(v.subtract(g).scale(marks[stage]));
                if (!t.getBoolean("spawned") && p.position().distanceTo(new Vec3(cp.x, p.getY(), cp.z)) < 48) {
                    t.putBoolean("spawned", true);
                    if (stage < 2) { say(p, "retrieval.elite", stage + 1); spawn(sl, p, Role.SOUND_ELITE, stage, 3, cp); }
                    else if (stage == 2) { say(p, "retrieval.wraith"); spawn(sl, p, Role.BONE_WRAITH, 0, 4, cp); }
                    else {
                        BlockPos valley = Structures03.valley(sl, new BlockPos(at.getX(), sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ()), at.getZ()));
                        say(p, "retrieval.valley");
                        NinjaFoe k = spawn(sl, p, Role.DEFECTOR, 0, 4, Vec3.atCenterOf(valley));
                        if (k != null) k.setCustomName(Component.translatable("npc.shinobipath.defector"));
                    }
                }
                if (stage == 0 && !t.getBoolean("told")) {
                    t.putBoolean("told", true);
                    p.displayClientMessage(Component.translatable("arc.shinobipath.retrieval.trail", (int) cp.x, (int) cp.z).withStyle(ChatFormatting.AQUA), false);
                }
            }
            case "clay_artist", "immortals", "crow", "shark" -> {
                if (stage == 0 && d2 < 64 * 64) {
                    t.putInt("stage", 1);
                    Vec3 c = Vec3.atCenterOf(new BlockPos(at.getX(), sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ()), at.getZ()));
                    say(p, "akatsuki." + kind);
                    switch (kind) {
                        case "clay_artist" -> named(spawn(sl, p, Role.CLAY_ARTIST, 0, 5, c), "clay_artist");
                        case "immortals" -> {
                            named(spawn(sl, p, Role.STITCHED, 0, 5, c.add(-3, 0, 0)), "stitched");
                            named(spawn(sl, p, Role.ZEALOT, 0, 5, c.add(3, 0, 0)), "zealot");
                        }
                        case "crow" -> named(spawn(sl, p, Role.CROW, 0, 5, c), "crow");
                        default -> named(spawn(sl, p, Role.SHARK, 0, 5, c), "shark");
                    }
                }
            }
            case "clan_hideout" -> {
                if (stage == 0 && d2 < 64 * 64) {
                    t.putInt("stage", 1);
                    BlockPos[] k = com.tylermessick.shinobipath.invasion.Hideouts.clan(sl, at);
                    t.putLong("d1", k[0].asLong());
                    t.putLong("d2", k[1].asLong());
                    t.putLong("tab", k[2].asLong());
                    say(p, "clan.found");
                }
                if (stage == 1 || stage == 2) {
                    BlockPos door = BlockPos.of(t.getLong(stage == 1 ? "d1" : "d2"));
                    if (p.distanceToSqr(Vec3.atCenterOf(door)) < 4.5 * 4.5) {
                        if (com.tylermessick.shinobipath.move.CastPipeline.toggleOn(p, "sharingan")) {
                            com.tylermessick.shinobipath.invasion.Hideouts.open(sl, door);
                            t.putInt("stage", stage + 1);
                            say(p, "clan.door");
                            if (stage == 1) for (int i = 0; i < 2; i++) hall(sl, p, Role.ROGUE, Vec3.atBottomCenterOf(door).add(-2 + i * 4, 0, -5));
                        } else if (!t.getBoolean("hint" + stage)) {
                            t.putBoolean("hint" + stage, true);
                            say(p, "clan.locked");
                        }
                    }
                }
                if (stage == 3 && t.getInt("have") < 1 && p.distanceToSqr(Vec3.atCenterOf(BlockPos.of(t.getLong("tab")))) < 3 * 3) {
                    t.putInt("have", 1);
                    say(p, "clan.tablet");
                    p.displayClientMessage(Component.translatable("mission.shinobipath.return").withStyle(ChatFormatting.GOLD), false);
                }
            }
            case "anbu_contract" -> {
                if (stage == 0 && d2 < 48 * 48) {
                    t.putInt("stage", 1);
                    Vec3 c = Vec3.atCenterOf(new BlockPos(at.getX(), sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ()), at.getZ()));
                    NinjaFoe mark = spawn(sl, p, Role.ROGUE, r.nextInt(2), 5, c);
                    if (mark != null) {
                        mark.getPersistentData().putBoolean("sp_contract", true);
                        mark.setCustomName(Component.translatable("npc.shinobipath.contract_target").withStyle(ChatFormatting.DARK_RED));
                        mark.setCustomNameVisible(true);
                        var hp = mark.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
                        if (hp != null) { hp.setBaseValue(hp.getBaseValue() * 2.5); mark.setHealth(mark.getMaxHealth()); }
                    }
                    for (int i = 0; i < 2; i++) spawn(sl, p, Role.ROGUE, i, 3, c.add(-3 + i * 6, 0, 3));
                    say(p, "anbu.contract");
                }
            }
            case "akatsuki_hideout" -> {
                if (stage == 0 && d2 < 64 * 64) {
                    t.putInt("stage", 1);
                    BlockPos hall = com.tylermessick.shinobipath.invasion.Hideouts.akatsuki(sl, at);
                    say(p, "akatsuki.hideout");
                    Role[] pool = {Role.CLAY_ARTIST, Role.STITCHED, Role.ZEALOT, Role.CROW, Role.SHARK};
                    int a = sl.random.nextInt(pool.length), b = (a + 1 + sl.random.nextInt(pool.length - 1)) % pool.length;
                    Vec3 c = Vec3.atBottomCenterOf(hall);
                    hall(sl, p, pool[a], c.add(-3, 0, -2));
                    hall(sl, p, pool[b], c.add(3, 0, -2));
                    for (int i = 0; i < 3; i++) hall(sl, p, Role.ROGUE, c.add(-4 + i * 4, 0, 6));
                }
            }
            case "war_front" -> {
                if (stage == 0 && d2 < 80 * 80) {
                    t.putInt("stage", 1);
                    BlockPos field = com.tylermessick.shinobipath.invasion.MaskedMan.battlefield(sl, at);
                    say(p, "war.front");
                    for (int i = 0; i < 8; i++) {
                        double a = Math.PI * 2 * i / 8;
                        spawn(sl, p, Role.SPORE, i % 2, 3, Vec3.atCenterOf(field).add(Math.cos(a) * 14, 0, Math.sin(a) * 14));
                    }
                    NinjaFoe m = spawn(sl, p, Role.MASKED_MAN, 0, 5, Vec3.atCenterOf(field).add(0, 0, 18));
                    if (m != null) m.setCustomName(Component.translatable("npc.shinobipath.masked_man.name"));
                }
            }
            case "old_ghost" -> {
                if (stage == 0 && d2 < 80 * 80) {
                    t.putInt("stage", 1);
                    BlockPos field = com.tylermessick.shinobipath.invasion.MaskedMan.battlefield(sl, at);
                    say(p, "war.ghost");
                    for (int i = 0; i < 4; i++) {
                        double a = Math.PI * 2 * i / 4 + 0.4;
                        named(spawn(sl, p, Role.REANIMATED, i % 3, 4, Vec3.atCenterOf(field).add(Math.cos(a) * 10, 0, Math.sin(a) * 10)), "reanimated");
                    }
                    named(spawn(sl, p, Role.OLD_GHOST, 0, 5, Vec3.atCenterOf(field).add(0, 0, 20)), "old_ghost");
                }
            }
            case "wanderers" -> {
                if (stage == 0 && d2 < 48 * 48) {
                    t.putInt("stage", 1);
                    say(p, "wander.arrive");
                    Vec3 c = Vec3.atBottomCenterOf(at);
                    named(spawn(sl, p, Role.HOLLOW_ELDER, 0, 5, c.add(-4, 0, 0)), "hollow_elder");
                    named(spawn(sl, p, Role.HOLLOW_HEIR, 0, 5, c.add(4, 0, 0)), "hollow_heir");
                }
            }
            case "final" -> {
                if (stage == 0 && d2 < 24 * 24) {
                    t.putInt("stage", 1);
                    say(p, "final.gate");
                    com.tylermessick.shinobipath.invasion.Empress.begin(sl, Vec3.atCenterOf(at));
                }
            }
            case "ruins" -> {
                if (stage == 0 && d2 < 80 * 80) {
                    t.putInt("stage", 1);
                    BlockPos stand = com.tylermessick.shinobipath.invasion.Ruins09.build(sl, at);
                    say(p, "ruins.found");
                    named(spawn(sl, p, Role.SENTINEL, 0, 5, Vec3.atBottomCenterOf(stand)), "sentinel");
                }
            }
            case "ten_tails" -> {
                if (stage == 0 && d2 < 96 * 96) {
                    t.putInt("stage", 1);
                    BlockPos field = com.tylermessick.shinobipath.invasion.MaskedMan.battlefield(sl, at);
                    say(p, "war.ten");
                    if (!com.tylermessick.shinobipath.invasion.TenTails.aliveNear(sl, Vec3.atCenterOf(field), 160))
                        com.tylermessick.shinobipath.invasion.TenTails.spawn(sl, field.offset(0, 0, 24));
                }
            }
            case "assault" -> {
                if (stage == 0 && d2 < 60 * 60) {
                    t.putInt("stage", 1);
                    RainVillage.assault(sl, p, Vec3.atCenterOf(at));
                }
            }
            case "myoboku" -> {
                if (stage == 0 && d2 < 64 * 64) {
                    t.putInt("stage", 1);
                    BlockPos grove = com.tylermessick.shinobipath.invasion.Myoboku.build(sl, new BlockPos(at.getX(), sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ()), at.getZ()));
                    t.putLong("at", grove.asLong());
                    say(p, "myoboku.found");
                }
                if (stage == 1) {
                    com.tylermessick.shinobipath.invasion.Myoboku.staff(sl, BlockPos.of(t.getLong("at")));
                    if (!p.getData(ModAttachments.SHINOBI).sage.isEmpty() && p.getData(ModAttachments.SHINOBI).sage.equals("toad")) {
                        t.putInt("have", 1);
                        t.putInt("stage", 2);
                        p.displayClientMessage(Component.translatable("mission.shinobipath.return").withStyle(ChatFormatting.GOLD), false);
                    }
                }
            }
            case "valley" -> {
                if (stage == 0 && d2 < 80 * 80) {
                    t.putInt("stage", 1);
                    BlockPos valley = Structures03.valley(sl, new BlockPos(at.getX(), sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ()), at.getZ()));
                    t.putLong("at", valley.asLong());
                    say(p, "valley.start");
                    NinjaFoe k = spawn(sl, p, Role.AWAKENED, 0, 5, Vec3.atCenterOf(valley).add(0, 0, -4));
                    if (k != null) k.setCustomName(Component.translatable("npc.shinobipath.awakened"));
                }
            }
            default -> {}
        }
    }

    static void wave(ServerLevel sl, ServerPlayer p, BlockPos square, int n) {
        LeafSite leaf = LeafSite.get(p.server);
        Vec3 from = Vec3.atCenterOf(leaf.ready() ? leaf.marker("gate") : square.offset(30, 0, 0));
        Vec3 sq = Vec3.atCenterOf(square);
        Vec3 mid = from.add(sq.subtract(from).scale(0.4));
        for (int i = 0; i < 2 + n; i++) spawn(sl, p, Role.SOUND, i % 2, 1 + n / 2, mid.add(sl.random.nextGaussian() * 4, 0, sl.random.nextGaussian() * 4));
        for (int i = 0; i < n; i++) spawn(sl, p, Role.SAND_SHINOBI, i % 2, 1 + n / 2, mid.add(sl.random.nextGaussian() * 4, 0, sl.random.nextGaussian() * 4));
        if (n >= 2) spawn(sl, p, Role.PUPPETEER, 0, 2, mid.add(sl.random.nextGaussian() * 3, 0, sl.random.nextGaussian() * 3));
    }

    static CompoundTag missionFor(ServerLevel sl, NinjaFoe f) {
        String who = f.getPersistentData().getString(TAG);
        if (who.isEmpty()) return null;
        for (ServerPlayer p : sl.players()) if (p.getUUID().toString().equals(who)) {
            CompoundTag t = Missions.active(p);
            return t;
        }
        return null;
    }

    static ServerPlayer playerFor(ServerLevel sl, NinjaFoe f) {
        String who = f.getPersistentData().getString(TAG);
        for (ServerPlayer p : sl.players()) if (p.getUUID().toString().equals(who)) return p;
        return null;
    }

    public static void foeDown(ServerLevel sl, NinjaFoe f, DamageSource src) {
        ServerPlayer p = playerFor(sl, f);
        CompoundTag t = p == null ? null : Missions.active(p);
        if (t == null) return;
        String kind = t.getString("kind");
        if (kind.equals("invasion") && f.role() == Role.SERPENT && t.getInt("stage") == 4) {
            t.putInt("have", 4);
            t.putInt("stage", 5);
            say(p, "invasion.warden");
            LeafSite leaf = LeafSite.get(p.server);
            BlockPos arena = leaf.placed() ? leaf.marker("arena") : BlockPos.of(t.getLong("at"));
            spawn(sl, p, Role.SAND_WARDEN, 0, 4, Vec3.atCenterOf(arena));
        }
        if (kind.equals("serpent_lab") && f.role() == Role.SERPENT) {
            t.putInt("have", 1);
            p.displayClientMessage(Component.translatable("mission.shinobipath.return").withStyle(ChatFormatting.GOLD), false);
        }
        if (kind.equals("retrieval") && (f.role() == Role.SOUND_ELITE || f.role() == Role.BONE_WRAITH)) advance(p, t);
        if (kind.equals("anbu_contract") && f.getPersistentData().getBoolean("sp_contract") && t.getInt("have") < 1) {
            t.putInt("have", 1);
            say(p, "anbu.done");
            p.displayClientMessage(Component.translatable("mission.shinobipath.return").withStyle(ChatFormatting.GOLD), false);
        }
        if (kind.equals("assault") && f.role() == Role.VESSEL) RainVillage.down(sl, f, p, t);
        if (kind.equals("war_front") && f.role() == Role.MASKED_MAN) {
            t.putInt("have", 1);
            say(p, "war.down");
            p.displayClientMessage(Component.translatable("mission.shinobipath.return").withStyle(ChatFormatting.GOLD), false);
        }
        if (kind.equals("wanderers") && f.role() == Role.HOLLOW_HEIR) {
            t.putInt("have", 1);
            say(p, "wander.down");
            p.displayClientMessage(Component.translatable("mission.shinobipath.return").withStyle(ChatFormatting.GOLD), false);
        }
        if (kind.equals("ruins") && f.role() == Role.SENTINEL) {
            t.putInt("have", 1);
            say(p, "ruins.down");
            com.tylermessick.shinobipath.invasion.Ruins09.cleared(p);
            p.displayClientMessage(Component.translatable("mission.shinobipath.return").withStyle(ChatFormatting.GOLD), false);
        }
        if (kind.equals("old_ghost") && f.role() == Role.OLD_GHOST) {
            t.putInt("have", 1);
            say(p, "war.ghost.down");
            p.displayClientMessage(Component.translatable("mission.shinobipath.return").withStyle(ChatFormatting.GOLD), false);
        }
        if (kind.equals("assault") && f.role() == Role.RAIN_LORD) {
            t.putInt("have", 1);
            say(p, "assault.lord");
            p.displayClientMessage(Component.translatable("mission.shinobipath.return").withStyle(ChatFormatting.GOLD), false);
        }
        if (f.role().akatsuki() && arc(kind)) {
            t.putInt("have", t.getInt("have") + 1);
            if (t.getInt("have") >= t.getInt("need")) {
                say(p, "akatsuki.down");
                p.displayClientMessage(Component.translatable("mission.shinobipath.return").withStyle(ChatFormatting.GOLD), false);
            }
        }
    }

    /** The Ten-Tails fell and {@code p} fought it: a Ten-Tails mission they hold is done. */
    /** The Empress fell and {@code p} fought her. */
    public static void empressDown(ServerPlayer p) {
        CompoundTag t = Missions.active(p);
        if (t == null || !t.getString("kind").equals("final") || t.getInt("have") >= 1) return;
        t.putInt("have", 1);
        say(p, "final.down");
        p.displayClientMessage(Component.translatable("mission.shinobipath.return").withStyle(ChatFormatting.GOLD), false);
    }

    public static void tenTailsDown(ServerPlayer p) {
        CompoundTag t = Missions.active(p);
        if (t == null || !t.getString("kind").equals("ten_tails") || t.getInt("have") >= 1) return;
        t.putInt("have", 1);
        say(p, "war.ten.down");
        p.displayClientMessage(Component.translatable("mission.shinobipath.return").withStyle(ChatFormatting.GOLD), false);
    }

    public static void bossDown(ServerLevel sl, NinjaFoe f) {
        ServerPlayer p = playerFor(sl, f);
        CompoundTag t = p == null ? null : Missions.active(p);
        if (t == null) return;
        String kind = t.getString("kind");
        if (kind.equals("invasion") && f.role() == Role.SAND_WARDEN) {
            t.putInt("have", 5);
            say(p, "invasion.won");
        }
        if (kind.equals("valley") && f.role() == Role.AWAKENED) {
            t.putInt("have", 1);
            say(p, "valley.won");
            p.displayClientMessage(Component.translatable("mission.shinobipath.return").withStyle(ChatFormatting.GOLD), false);
        }
        if (kind.equals("retrieval") && f.role() == Role.DEFECTOR) {
            advance(p, t);
            say(p, "retrieval.won");
        }
    }

    static void advance(ServerPlayer p, CompoundTag t) {
        t.putInt("have", t.getInt("have") + 1);
        t.putInt("stage", t.getInt("stage") + 1);
        t.putBoolean("spawned", false);
        t.putBoolean("told", false);
        if (t.getInt("have") >= t.getInt("need")) p.displayClientMessage(Component.translatable("mission.shinobipath.return").withStyle(ChatFormatting.GOLD), false);
    }

    static void reward(ServerPlayer p, String kind) {
        ItemStack give = switch (kind) {
            case "invasion" -> new ItemStack(InvasionReg.TOAD_CONTRACT.get());
            case "serpent_lab" -> {
                ItemStack blade = new ItemStack(InvasionReg.KUSANAGI.get());
                if (!p.getInventory().add(blade)) p.drop(blade, false);
                yield new ItemStack(InvasionReg.SNAKE_CONTRACT.get());
            }
            case "retrieval" -> new ItemStack(InvasionReg.KUBIKIRIBOCHO.get());
            case "valley" -> com.tylermessick.shinobipath.gear.JutsuScrollItem.of("chidori_stream");
            case "clay_artist" -> new ItemStack(InvasionReg.CLAY_POUCH.get());
            case "immortals" -> {
                ItemStack ring = com.tylermessick.shinobipath.invasion.Rings.reward(p.server);
                if (!ring.isEmpty() && !p.getInventory().add(ring)) p.drop(ring, false);
                yield new ItemStack(InvasionReg.ZEALOT_SCYTHE.get());
            }
            // a Mangekyo user who beats the Crow again takes his eyes instead (0.7: the Eternal Mangekyo)
            case "crow" -> !p.getData(ModAttachments.SHINOBI).mangekyo.isEmpty() && com.tylermessick.shinobipath.core.Versions.live("0.7")
                    ? new ItemStack(InvasionReg.MANGEKYO_EYES.get()) : new ItemStack(InvasionReg.MANGEKYO_FEATHER.get());
            case "shark" -> new ItemStack(InvasionReg.SAMEHADA.get());
            // every third contract, the darker branch pays in a forbidden scroll the shinobi doesn't know yet
            case "anbu_contract" -> {
                var dd = p.getData(ModAttachments.SHINOBI);
                int n = p.getPersistentData().getInt("sp_contracts") + 1;
                p.getPersistentData().putInt("sp_contracts", n);
                ItemStack out = ItemStack.EMPTY;
                if (n % 3 == 0) {
                    for (String j : new String[]{"tree_binding_death", "sea_of_shadows", "chakra_scalpel", "shadow_shuriken"})
                        if (!dd.learned.contains(j)) { out = com.tylermessick.shinobipath.gear.JutsuScrollItem.of(j); break; }
                    if (!out.isEmpty()) p.displayClientMessage(Component.translatable("arc.shinobipath.anbu.root").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC), false);
                }
                yield out.isEmpty() ? new ItemStack(com.tylermessick.shinobipath.gear.GearReg.SMOKE_BOMB.get(), 4) : out;
            }
            case "clan_hideout" -> p.getData(ModAttachments.SHINOBI).mangekyo.isEmpty() ? new ItemStack(InvasionReg.MANGEKYO_FEATHER.get())
                    : new ItemStack(com.tylermessick.shinobipath.gear.GearReg.BLOOD_PILL.get(), 4);
            case "akatsuki_hideout" -> {
                ItemStack ring = com.tylermessick.shinobipath.invasion.Rings.reward(p.server);
                yield ring.isEmpty() ? new ItemStack(com.tylermessick.shinobipath.gear.GearReg.SOLDIER_PILL.get(), 6) : ring;
            }
            case "assault" -> new ItemStack(InvasionReg.RINNEGAN_FRAGMENT.get());
            case "war_front" -> {
                ItemStack scroll = new ItemStack(InvasionReg.KAMUI_SCROLL.get());
                if (!p.getInventory().add(scroll)) p.drop(scroll, false);
                yield new ItemStack(InvasionReg.GUNBAI.get());
            }
            case "old_ghost" -> {
                ItemStack boost = com.tylermessick.shinobipath.invasion.War08.rinneganBoost(p);
                if (!boost.isEmpty() && !p.getInventory().add(boost)) p.drop(boost, false);
                yield new ItemStack(InvasionReg.ANCIENT_FAN.get());
            }
            case "ten_tails" -> new ItemStack(InvasionReg.CHAKRA_RECEIVER.get());
            case "ruins" -> new ItemStack(InvasionReg.OTSUTSUKI_TABLET.get());
            case "final" -> new ItemStack(InvasionReg.GOD_TREE_SEED.get());
            case "wanderers" -> {
                ItemStack carts = new ItemStack(InvasionReg.CHAKRA_CARTRIDGE.get(), 12);
                if (!p.getInventory().add(carts)) p.drop(carts, false);
                yield new ItemStack(InvasionReg.CHAKRA_GAUNTLET.get());
            }
            default -> ItemStack.EMPTY;
        };
        if (!give.isEmpty() && !p.getInventory().add(give)) p.drop(give, false);
    }

    static boolean arc(String kind) { return kind.equals("invasion") || kind.equals("serpent_lab") || kind.equals("retrieval") || kind.equals("valley")
            || kind.equals("clay_artist") || kind.equals("akatsuki_hideout") || kind.equals("clan_hideout") || kind.equals("anbu_contract") || kind.equals("immortals") || kind.equals("crow") || kind.equals("shark") || kind.equals("myoboku") || kind.equals("assault") || kind.equals("war_front") || kind.equals("old_ghost") || kind.equals("ten_tails") || kind.equals("ruins") || kind.equals("final") || kind.equals("wanderers"); }

    static void named(NinjaFoe f, String key) {
        if (f == null) return;
        Component n = Component.translatable("npc.shinobipath." + key + ".name");
        f.setCustomName(f.hard() ? Component.translatable("npc.shinobipath.hard", n).withStyle(ChatFormatting.GOLD) : n);
    }
}
