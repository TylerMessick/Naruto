package com.tylermessick.shinobipath.village;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.core.Chakra;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.Rank;
import com.tylermessick.shinobipath.core.ShinobiData;
import com.tylermessick.shinobipath.invasion.InvasionReg;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Village Wars (GDD 0.5): a Jonin of a village declares war on another at the mission desk (2000 Ryo). For twenty
 * minutes each village's War Scroll lies in its square. Carry the enemy's scroll home to your own square to score; if
 * your own scroll is picked up by one of yours it goes straight back. First to three captures wins, or the higher score
 * when time runs out. Shinobi of the winning village who are online get 3000 Ryo.
 */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID)
public final class VillageWars extends SavedData {
    public static final int COST = 2000, LENGTH = 20 * 60 * 20, WIN = 3, PRIZE = 3000;
    public static final List<String> VILLAGES = List.of("leaf", "sand", "mist", "cloud", "stone");

    private String a = "", b = "";
    private int scoreA, scoreB;
    private long endsAt;
    private final CompoundTag wins = new CompoundTag();

    String a() { return a; }
    String b() { return b; }
    int scoreA() { return scoreA; }
    int scoreB() { return scoreB; }
    long endsAt() { return endsAt; }
    /** Wars this village has won on this server. */
    int wins(String v) { return wins.getInt(v); }
    private static final Factory<VillageWars> FACTORY = new Factory<>(VillageWars::new, VillageWars::load, null);

    static VillageWars get(MinecraftServer s) { return s.overworld().getDataStorage().computeIfAbsent(FACTORY, "shinobipath_wars"); }

    private static VillageWars load(CompoundTag t, HolderLookup.Provider p) {
        VillageWars w = new VillageWars();
        w.a = t.getString("a"); w.b = t.getString("b"); w.scoreA = t.getInt("sa"); w.scoreB = t.getInt("sb"); w.endsAt = t.getLong("ends");
        w.wins.merge(t.getCompound("wins"));
        return w;
    }

    @Override
    public CompoundTag save(CompoundTag t, HolderLookup.Provider p) {
        t.putString("a", a); t.putString("b", b); t.putInt("sa", scoreA); t.putInt("sb", scoreB); t.putLong("ends", endsAt); t.put("wins", wins.copy());
        return t;
    }

    public boolean active() { return !a.isEmpty(); }

    /** Where a village's square is, if the village has been built. */
    @Nullable
    public static BlockPos square(MinecraftServer s, String v) {
        ServerLevel l = s.overworld();
        BlockPos c = switch (v) {
            case "leaf" -> LeafSite.get(s).placed() ? LeafSite.get(s).marker("square") : null;
            case "sand" -> SandSite.get(l).placed() ? SandSite.get(l).center().offset(0, 0, 14) : null;
            default -> GreatVillages.get(l).center(v) == null ? null : GreatVillages.get(l).center(v).offset(0, 0, 12);
        };
        if (!com.tylermessick.shinobipath.config.ShinobiConfig.customVillages()) c = null;
        if (c == null) {
            BlockPos v2 = VanillaVillages.get(s).center(v);
            if (v2 != null) c = v2.offset(0, 0, 8);
        }
        if (c == null) return null;
        return new BlockPos(c.getX(), l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, c.getX(), c.getZ()), c.getZ());
    }

    public static ItemStack scroll(String village) {
        ItemStack s = new ItemStack(InvasionReg.WAR_SCROLL.get());
        CompoundTag t = new CompoundTag();
        t.putString("village", village);
        s.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
        s.set(DataComponents.CUSTOM_NAME, Component.translatable("item.shinobipath.war_scroll.of", Component.translatable("village.shinobipath." + village)));
        return s;
    }

    static String villageOf(ItemStack s) {
        CustomData c = s.get(DataComponents.CUSTOM_DATA);
        return c == null ? "" : c.copyTag().getString("village");
    }

    static void place(MinecraftServer s, String v) {
        BlockPos sq = square(s, v);
        if (sq == null) return;
        ServerLevel l = s.overworld();
        ItemEntity e = new ItemEntity(l, sq.getX() + 0.5, sq.getY() + 0.5, sq.getZ() + 0.5, scroll(v), 0, 0, 0);
        e.setUnlimitedLifetime();
        e.setGlowingTag(true);
        l.addFreshEntity(e);
    }

    static void tell(MinecraftServer s, Component c) {
        for (ServerPlayer p : s.getPlayerList().getPlayers()) p.displayClientMessage(c, false);
    }

    /** The desk row: declare war on another built village (Jonin of a registered village). */
    static List<Services.Offer> offers(ServerPlayer p, ShinobiData d) {
        List<Services.Offer> out = new ArrayList<>();
        VillageWars w = get(p.server);
        if (d.village.isEmpty() || d.rank.tier() < Rank.JONIN.tier() || com.tylermessick.shinobipath.invasion.Factions.rogue(d)) return out;
        if (!com.tylermessick.shinobipath.core.Versions.live("0.5") || square(p.server, d.village) == null) return out;
        for (String v : VILLAGES) {
            if (v.equals(d.village) || square(p.server, v) == null) continue;
            boolean can = !w.active() && d.ryo >= COST;
            out.add(new Services.Offer(new S2CRow().make(scroll(v), Component.translatable("war.shinobipath.declare", Component.translatable("village.shinobipath." + v)),
                    w.active() ? Component.translatable("war.shinobipath.busy") : Component.translatable("war.shinobipath.rules", WIN), COST, can),
                    sp -> declare(sp, v)));
        }
        return out;
    }

    /** Tiny helper so rows read the same as the rest of the desk. */
    static final class S2CRow {
        com.tylermessick.shinobipath.net.S2CNpcScreen.Row make(ItemStack icon, Component name, Component detail, int price, boolean enabled) {
            return new com.tylermessick.shinobipath.net.S2CNpcScreen.Row(icon, name, detail, price, Component.translatable("war.shinobipath.button"), enabled);
        }
    }

    static void declare(ServerPlayer p, String target) {
        VillageWars w = get(p.server);
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        if (w.active() || d.ryo < COST) return;
        d.ryo -= COST;
        Chakra.sync(p, true);
        w.a = d.village; w.b = target; w.scoreA = 0; w.scoreB = 0;
        w.endsAt = p.server.overworld().getGameTime() + LENGTH;
        w.setDirty();
        place(p.server, w.a);
        place(p.server, w.b);
        tell(p.server, Component.translatable("war.shinobipath.started", Component.translatable("village.shinobipath." + w.a),
                Component.translatable("village.shinobipath." + w.b), WIN).withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
        for (ServerPlayer o : p.server.getPlayerList().getPlayers()) o.level().playSound(null, o.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.MASTER, 1f, 1f);
    }

    @SubscribeEvent
    static void tick(ServerTickEvent.Post e) {
        MinecraftServer s = e.getServer();
        if (s.getTickCount() % 20 != 3) return;
        VillageWars w = get(s);
        if (!w.active()) return;
        long now = s.overworld().getGameTime();
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            ShinobiData d = p.getData(ModAttachments.SHINOBI);
            for (ItemStack st : p.getInventory().items) {
                if (!st.is(InvasionReg.WAR_SCROLL.get())) continue;
                String sv = villageOf(st);
                if (!sv.equals(w.a) && !sv.equals(w.b)) { st.setCount(0); continue; }
                if (sv.equals(d.village)) {
                    // your own scroll goes straight home
                    st.setCount(0);
                    place(s, sv);
                    continue;
                }
                BlockPos home = square(s, d.village);
                if ((d.village.equals(w.a) || d.village.equals(w.b)) && home != null && p.blockPosition().closerThan(home, 8)) {
                    st.setCount(0);
                    if (d.village.equals(w.a)) w.scoreA++; else w.scoreB++;
                    w.setDirty();
                    tell(s, Component.translatable("war.shinobipath.capture", p.getDisplayName(), Component.translatable("village.shinobipath." + sv),
                            w.scoreA, w.scoreB).withStyle(ChatFormatting.GOLD));
                    place(s, sv);
                }
            }
        }
        if (w.scoreA >= WIN || w.scoreB >= WIN || now >= w.endsAt) end(s, w);
    }

    static void end(MinecraftServer s, VillageWars w) {
        String winner = w.scoreA == w.scoreB ? "" : w.scoreA > w.scoreB ? w.a : w.b;
        tell(s, winner.isEmpty() ? Component.translatable("war.shinobipath.draw").withStyle(ChatFormatting.YELLOW)
                : Component.translatable("war.shinobipath.won", Component.translatable("village.shinobipath." + winner), w.scoreA, w.scoreB).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            ShinobiData d = p.getData(ModAttachments.SHINOBI);
            p.getInventory().items.forEach(st -> { if (st.is(InvasionReg.WAR_SCROLL.get())) st.setCount(0); });
            if (!winner.isEmpty() && winner.equals(d.village)) { d.ryo += PRIZE; Chakra.sync(p, true); }
        }
        ServerLevel l = s.overworld();
        for (String v : List.of(w.a, w.b)) {
            BlockPos sq = square(s, v);
            if (sq != null) for (ItemEntity it : l.getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(sq).inflate(64), i -> i.getItem().is(InvasionReg.WAR_SCROLL.get()))) it.discard();
        }
        if (!winner.isEmpty()) w.wins.putInt(winner, w.wins.getInt(winner) + 1);
        w.a = ""; w.b = ""; w.scoreA = 0; w.scoreB = 0;
        w.setDirty();
    }
}
