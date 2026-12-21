package com.tylermessick.shinobipath.village;

import com.tylermessick.shinobipath.core.Chakra;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.Progression;
import com.tylermessick.shinobipath.core.Rank;
import com.tylermessick.shinobipath.core.ShinobiData;
import com.tylermessick.shinobipath.gear.GearReg;
import com.tylermessick.shinobipath.gear.JutsuScrollItem;
import com.tylermessick.shinobipath.net.S2CNpcScreen.Row;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/**
 * D and C rank missions from the Hidden Leaf mission desk (GDD: Missions). One mission at a time, kept in the player's
 * persistent data. Kinds: gather (bring items), deliver (reach a place), hunt (defeat bandits or rogue ninja) and the
 * Land of Waves bridge (defeat the mist pair). Offers change each in-game day and after each mission.
 */
public final class Missions {
    private Missions() {}

    static final String KEY = "shinobipath_mission";

    record Plan(String kind, String rank, String title, String target, int need, int ryo, int xp, BlockPos at) {
        CompoundTag save() {
            CompoundTag t = new CompoundTag();
            t.putString("kind", kind); t.putString("rank", rank); t.putString("title", title); t.putString("target", target);
            t.putInt("need", need); t.putInt("ryo", ryo); t.putInt("xp", xp); t.putLong("at", at.asLong()); t.putInt("have", 0);
            return t;
        }

        static Plan load(CompoundTag t) {
            return new Plan(t.getString("kind"), t.getString("rank"), t.getString("title"), t.getString("target"), t.getInt("need"),
                    t.getInt("ryo"), t.getInt("xp"), BlockPos.of(t.getLong("at")));
        }

        Component name() { return Component.translatable("mission.shinobipath." + title); }

        Component goal() {
            return switch (kind) {
                case "gather" -> Component.translatable("mission.shinobipath.goal.gather", need,
                        BuiltInRegistries.ITEM.get(ResourceLocation.parse(target)).getDescription());
                case "deliver" -> Component.translatable("mission.shinobipath.goal.deliver", at.getX(), at.getZ());
                case "hunt" -> Component.translatable("mission.shinobipath.goal.hunt", need, Component.translatable("npc.shinobipath." + target));
                case "hideout" -> Component.translatable("mission.shinobipath.goal.hideout", need, at.getX(), at.getZ());
                case "outpost" -> Component.translatable("mission.shinobipath.goal.outpost", need, at.getX(), at.getZ());
                case "waves" -> Component.translatable("mission.shinobipath.goal.waves");
                default -> ArcMissions.arc(kind) ? ArcMissions.goal(this) : Component.translatable("mission.shinobipath.goal.waves");
            };
        }
    }

    public static CompoundTag active(Player p) {
        CompoundTag t = p.getPersistentData().getCompound(KEY);
        return t.isEmpty() ? null : t;
    }

    static void setActive(Player p, CompoundTag t) {
        if (t == null) p.getPersistentData().remove(KEY);
        else p.getPersistentData().put(KEY, t);
    }

    static List<Plan> generate(ServerPlayer p) {
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        long day = p.level().getDayTime() / 24000L;
        RandomSource r = RandomSource.create(p.getUUID().getLeastSignificantBits() ^ (day * 0x9E3779B97F4A7C15L) ^ (d.missionsDone * 7919L));
        BlockPos home = LeafSite.get(p.server).ready() ? LeafSite.get(p.server).marker("gate") : p.blockPosition();
        List<Plan> out = new ArrayList<>();
        String[][] gather = {{"harvest", "minecraft:wheat", "36"}, {"fence", "minecraft:oak_log", "24"}, {"fish", "minecraft:cod", "12"},
                {"berries", "minecraft:sweet_berries", "24"}, {"herbs", "minecraft:fern", "12"}, {"stone", "minecraft:cobblestone", "64"}};
        for (int i = 0; i < 2; i++) {
            String[] g = gather[r.nextInt(gather.length)];
            if (out.stream().anyMatch(o -> o.title().equals(g[0]))) continue;
            out.add(new Plan("gather", "D", g[0], g[1], Integer.parseInt(g[2]), 50 + r.nextInt(40), 90 + r.nextInt(60), BlockPos.ZERO));
        }
        out.add(new Plan("deliver", "D", "outpost", "", 1, 70 + r.nextInt(30), 120, away(home, r, 280, 480)));
        if (d.rank.tier() >= Rank.GENIN.tier()) {
            out.add(new Plan("hunt", "C", "bandits", "bandit", 6 + r.nextInt(3), 160 + r.nextInt(60), 300, BlockPos.ZERO));
            out.add(new Plan("hunt", "C", "rogues", "rogue", 3 + r.nextInt(2), 220 + r.nextInt(80), 420, BlockPos.ZERO));
            out.add(new Plan("deliver", "C", "border", "", 1, 180, 360, away(home, r, 620, 940)));
            out.add(new Plan("waves", "C", "waves", "", 1, 1000, 1600, BlockPos.ZERO));
        }
        if (d.rank.tier() >= Rank.CHUNIN.tier()) {
            out.add(new Plan("hideout", "B", "hideout", "rogue", 5, 650 + r.nextInt(150), 950, away(home, r, 450, 800)));
            out.add(new Plan("outpost", "B", "outpost", "rogue", 3, 700 + r.nextInt(150), 1000, away(home, r, 500, 850)));
        }
        ArcMissions.plans(p, r, home, out);
        return out;
    }

    static BlockPos away(BlockPos from, RandomSource r, int lo, int hi) {
        double a = r.nextDouble() * Math.PI * 2, dist = lo + r.nextInt(hi - lo);
        return from.offset((int) (Math.cos(a) * dist), 0, (int) (Math.sin(a) * dist));
    }

    static Component header(ServerPlayer p) {
        CompoundTag t = active(p);
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        if (t == null) return Component.translatable("npc.shinobipath.clerk.greet", d.missionsDone);
        Plan m = Plan.load(t);
        return Component.translatable("npc.shinobipath.clerk.active", m.name(), progress(p, t));
    }

    static Component progress(ServerPlayer p, CompoundTag t) {
        Plan m = Plan.load(t);
        int have = m.kind().equals("gather") ? count(p, m.target()) : t.getInt("have");
        return Component.literal(Math.min(have, m.need()) + " / " + m.need());
    }

    static int count(Player p, String item) {
        Item it = BuiltInRegistries.ITEM.get(ResourceLocation.parse(item));
        return com.tylermessick.shinobipath.core.Carried.count(p, s -> s.is(it));
    }

    static boolean complete(ServerPlayer p, CompoundTag t) {
        Plan m = Plan.load(t);
        return m.kind().equals("gather") ? count(p, m.target()) >= m.need() : t.getInt("have") >= m.need();
    }

    static List<Services.Offer> offers(ServerPlayer p) {
        List<Services.Offer> out = new ArrayList<>();
        CompoundTag t = active(p);
        if (t != null) {
            Plan m = Plan.load(t);
            boolean done = complete(p, t);
            out.add(new Services.Offer(new Row(new ItemStack(Items.WRITABLE_BOOK), m.name(), m.goal(), m.ryo(),
                    Component.translatable("npc.shinobipath.turn_in"), done), Missions::turnIn));
            out.add(new Services.Offer(new Row(new ItemStack(Items.BARRIER), Component.translatable("npc.shinobipath.abandon"),
                    Component.translatable("npc.shinobipath.abandon_desc"), 0, Component.translatable("npc.shinobipath.abandon"), true), sp -> {
                setActive(sp, null);
                sp.displayClientMessage(Component.translatable("npc.shinobipath.abandoned"), true);
                Squad.dismiss(sp);
            }));
            return out;
        }
        for (Plan m : generate(p)) {
            ItemStack icon = new ItemStack(switch (m.kind()) {
                case "gather" -> BuiltInRegistries.ITEM.get(ResourceLocation.parse(m.target()));
                case "deliver" -> Items.PAPER;
                case "hunt" -> GearReg.KUNAI.get();
                case "hideout" -> Items.MOSSY_STONE_BRICKS;
                case "outpost" -> Items.SPRUCE_FENCE;
                case "invasion" -> Items.BELL;
                case "serpent_lab" -> Items.SLIME_BALL;
                case "retrieval" -> Items.COMPASS;
                default -> Items.PRISMARINE_SHARD;
            });
            Component name = Component.literal("[" + m.rank() + "] ").withStyle(m.rank().equals("S") ? ChatFormatting.RED : m.rank().equals("A") ? ChatFormatting.LIGHT_PURPLE : m.rank().equals("B") ? ChatFormatting.GOLD : m.rank().equals("C") ? ChatFormatting.DARK_RED : ChatFormatting.DARK_GREEN).append(m.name());
            out.add(new Services.Offer(new Row(icon, name, m.goal(), m.ryo(), Component.translatable("npc.shinobipath.accept"), true), sp -> accept(sp, m)));
        }
        return out;
    }

    static void accept(ServerPlayer p, Plan m) {
        if (active(p) != null) return;
        com.tylermessick.shinobipath.guide.Guide.hint(p, "missions");
        CompoundTag t = m.save();
        if (m.kind().equals("waves")) {
            BlockPos bridge = WavesSite.ensure(p.serverLevel(), LeafSite.get(p.server).marker("gate"));
            t.putLong("at", bridge.asLong());
            p.displayClientMessage(Component.translatable("mission.shinobipath.waves.where", bridge.getX(), bridge.getZ()).withStyle(ChatFormatting.AQUA), false);
        }
        setActive(p, t);
        p.displayClientMessage(Component.translatable("npc.shinobipath.accepted", m.name()).withStyle(ChatFormatting.GOLD), false);
        BlockPos target = t.contains("at") ? BlockPos.of(t.getLong("at")) : m.at();
        if (!target.equals(BlockPos.ZERO)) com.tylermessick.shinobipath.net.S2CWaypoint.send(p, m.name(), "M",
                new BlockPos(target.getX(), p.serverLevel().isLoaded(target) ? p.serverLevel().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, target.getX(), target.getZ()) : p.getBlockY(), target.getZ()),
                m.rank().equals("S") || m.rank().equals("A") ? com.tylermessick.shinobipath.net.S2CWaypoint.BOSS : com.tylermessick.shinobipath.net.S2CWaypoint.MISSION);
        Squad.join(p);
        p.level().playSound(null, p.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1f, 1f);
    }

    static void turnIn(ServerPlayer p) {
        CompoundTag t = active(p);
        if (t == null || !complete(p, t)) return;
        Plan m = Plan.load(t);
        if (m.kind().equals("gather")) {
            Item it = BuiltInRegistries.ITEM.get(ResourceLocation.parse(m.target()));
            com.tylermessick.shinobipath.core.Carried.take(p, s -> s.is(it), m.need());
        }
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        // squads: a little more pay for each squadmate close by when you turn it in
        float bonus = com.tylermessick.shinobipath.squad.Squads.rewardMult(p);
        m = new Plan(m.kind(), m.rank(), m.title(), m.target(), m.need(), Math.round(m.ryo() * bonus), Math.round(m.xp() * bonus), m.at());
        d.ryo += Math.round(com.tylermessick.shinobipath.invasion.Factions.pay(d, m.ryo()) * (1f + com.tylermessick.shinobipath.core.Perks.global(d, "ryo")));
        d.missionsDone++;
        setActive(p, null);
        Squad.dismiss(p);
        Progression.addXp(p, m.xp());
        if (ArcMissions.arc(m.kind())) {
            ArcMissions.reward(p, m.kind());
            // Hard Mode: a second roll of the reward and half again the Ryo
            if (t.getBoolean("hard")) {
                ArcMissions.reward(p, m.kind());
                d.ryo += m.ryo() / 2;
            }
        }
        if (m.kind().equals("hideout")) {
            ItemStack scroll = BRank.scrollFor(p);
            if (!p.getInventory().add(scroll)) p.drop(scroll, false);
        }
        if (m.kind().equals("waves")) {
            p.getPersistentData().putBoolean("shinobipath_waves_cleared", true);
            com.tylermessick.shinobipath.guide.Guide.mark(p, "waves_done");
            ItemStack scroll = JutsuScrollItem.of("water_dragon");
            if (!p.getInventory().add(scroll)) p.drop(scroll, false);
        }
        p.displayClientMessage(Component.translatable("npc.shinobipath.paid", m.ryo(), m.xp()).withStyle(ChatFormatting.GOLD), false);
        if (bonus > 1.001f) p.displayClientMessage(Component.translatable("squad.shinobipath.bonus", Math.round((bonus - 1f) * 100)).withStyle(ChatFormatting.YELLOW), false);
        p.level().playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.6f, 1.2f);
        Chakra.sync(p, true);
    }

    /** Hunt and bridge progress: credit the killer, or a mission holder fighting nearby. */
    static void onFoeDown(NinjaFoe foe, DamageSource src) {
        if (foe.waterClone || !(foe.level() instanceof ServerLevel sl)) return;
        for (ServerPlayer p : sl.players()) {
            CompoundTag t = active(p);
            if (t == null) continue;
            boolean mine = src.getEntity() == p || p.distanceTo(foe) < 40
                    || (src.getEntity() instanceof ServerPlayer k && com.tylermessick.shinobipath.squad.Squads.together(p.server, k.getUUID(), p.getUUID())
                        && p.level() == k.level() && p.distanceTo(foe) < com.tylermessick.shinobipath.squad.Squads.SHARE_RANGE);
            if (!mine) continue;
            String kind = t.getString("kind");
            String target = t.getString("target");
            boolean counts = (kind.equals("hunt") && foe.role().id().equals(target))
                    || (kind.equals("hideout") && t.getBoolean("spawned") && foe.role() == Role.ROGUE
                        && foe.blockPosition().distSqr(BlockPos.of(t.getLong("at"))) < 48 * 48)
                    || (kind.equals("waves") && foe.role() == Role.SWORDSMAN);
            if (counts && t.getInt("have") < t.getInt("need")) {
                t.putInt("have", t.getInt("have") + 1);
                p.displayClientMessage(Component.translatable("mission.shinobipath.progress", progress(p, t)).withStyle(ChatFormatting.YELLOW), true);
                if (complete(p, t)) p.displayClientMessage(Component.translatable("mission.shinobipath.return").withStyle(ChatFormatting.GOLD), false);
            }
        }
    }

    /** Deliveries complete on arrival; the bridge pair appears when a holder of that mission comes near. Every second. */
    static void tick(ServerPlayer p) {
        CompoundTag t = active(p);
        if (t == null) return;
        String kind = t.getString("kind");
        BlockPos at = BlockPos.of(t.getLong("at"));
        if (kind.equals("deliver") && t.getInt("have") == 0) {
            double dx = p.getX() - at.getX(), dz = p.getZ() - at.getZ();
            if (dx * dx + dz * dz < 10 * 10) {
                t.putInt("have", 1);
                p.displayClientMessage(Component.translatable("mission.shinobipath.delivered").withStyle(ChatFormatting.GOLD), false);
                p.level().playSound(null, p.blockPosition(), SoundEvents.VILLAGER_YES, SoundSource.PLAYERS, 0.8f, 1f);
            }
        }
        if (kind.equals("waves") && t.getInt("have") == 0) WavesSite.maybeSpawnPair(p, at);
        if (kind.equals("hideout") && !t.getBoolean("spawned")) {
            double dx = p.getX() - at.getX(), dz = p.getZ() - at.getZ();
            if (dx * dx + dz * dz < 64 * 64) BRank.wakeHideout(p, t);
        }
        if (kind.equals("outpost") && t.getInt("have") < t.getInt("need")) BRank.outpostTick(p, t);
        if (ArcMissions.arc(kind) && t.getInt("have") < t.getInt("need")) ArcMissions.tick(p, t);
    }
}
