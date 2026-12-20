package com.tylermessick.shinobipath.village;

import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.Rank;
import com.tylermessick.shinobipath.core.ShinobiData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * CI play-through of a regular Minecraft village turned shinobi village (run by the client smoke scene on the integrated
 * server): its people are there once each and stay that way, the Leaf stand-in points at it, a player can register,
 * take and drop a mission, sit a rank exam and fight a boss beside it. Returns what went wrong, empty when all is well.
 */
public final class SmokeChecks {
    private SmokeChecks() {}

    static Map<Role, Integer> people(ServerLevel l, BlockPos at) {
        Map<Role, Integer> n = new HashMap<>();
        for (TownNpc t : l.getEntitiesOfClass(TownNpc.class, new AABB(at).inflate(96, 48, 96))) n.merge(t.role(), 1, Integer::sum);
        return n;
    }

    /** Is the village near {@code at} settled? */
    public static boolean settled(ServerPlayer p, BlockPos at) {
        return VanillaVillages.get(p.server).near(at, 96);
    }

    /** Why a village near {@code at} hasn't settled: bells, workstations, beds and load state the mod sees. */
    public static String why(ServerPlayer p, BlockPos at) {
        ServerLevel l = p.serverLevel();
        var poi = l.getPoiManager();
        java.util.Optional<BlockPos> bell = poi.findClosest(h -> h.is(net.minecraft.world.entity.ai.village.poi.PoiTypes.MEETING), at, 96,
                net.minecraft.world.entity.ai.village.poi.PoiManager.Occupancy.ANY);
        long jobs = poi.getCountInRange(h -> h.is(net.minecraft.tags.PoiTypeTags.ACQUIRABLE_JOB_SITE), at, 96, net.minecraft.world.entity.ai.village.poi.PoiManager.Occupancy.ANY);
        long homes = poi.getCountInRange(h -> h.is(net.minecraft.world.entity.ai.village.poi.PoiTypes.HOME), at, 96, net.minecraft.world.entity.ai.village.poi.PoiManager.Occupancy.ANY);
        int bellBlocks = 0;
        for (BlockPos q : BlockPos.betweenClosed(at.offset(-48, -2, -48), at.offset(48, 12, 48)))
            if (l.isLoaded(q) && l.getBlockState(q).is(net.minecraft.world.level.block.Blocks.BELL)) bellBlocks++;
        return "bell poi=" + bell.map(BlockPos::toShortString).orElse("none") + " bellBlocks=" + bellBlocks + " jobs=" + jobs + " homes=" + homes
                + " ready=" + bell.map(b -> VanillaVillages.ready(l, b)).orElse(false) + " player=" + p.blockPosition().toShortString()
                + " custom=" + com.tylermessick.shinobipath.config.ShinobiConfig.customVillages() + " known=" + VanillaVillages.get(p.server).keys().size();
    }

    public static List<String> village(ServerPlayer p, BlockPos at) {
        List<String> bad = new ArrayList<>();
        ServerLevel l = p.serverLevel();
        VanillaVillages v = VanillaVillages.get(p.server);
        BlockPos bell = null;
        for (String k : v.keys()) if (BlockPos.of(Long.parseLong(k)).closerThan(at, 96)) bell = BlockPos.of(Long.parseLong(k));
        if (bell == null) { bad.add("village never became a shinobi village"); return bad; }
        String id = v.kindOf(bell);
        List<Role> cast = VanillaVillages.cast(id);
        Map<Role, Integer> before = people(l, bell);
        for (Role r : cast) {
            int c = before.getOrDefault(r, 0);
            if (c != 1) bad.add(r.id() + " x" + c + " (want 1)");
        }
        // restocking again (as a reload or rejoin would) must not add anyone
        v.restock(l, bell);
        v.restock(l, bell);
        Map<Role, Integer> after = people(l, bell);
        if (!after.equals(before)) bad.add("restock changed the people: " + before + " -> " + after);
        // the Leaf stand-in
        LeafSite leaf = LeafSite.get(p.server);
        if (id.equals("leaf")) {
            if (!leaf.ready()) bad.add("Leaf stand-in not set");
            else if (!leaf.marker("square").closerThan(bell, 2)) bad.add("Leaf square " + leaf.marker("square") + " is not the bell " + bell);
        }
        // Waystones loaded: the village has a waystone by its bell
        if (com.tylermessick.shinobipath.compat.WaystonesCompat.loaded()) {
            boolean found = false;
            for (BlockPos q : BlockPos.betweenClosed(bell.offset(-64, -8, -64), bell.offset(64, 12, 64)))
                if (l.isLoaded(q) && net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(l.getBlockState(q).getBlock()).getNamespace().equals("waystones")) { found = true; break; }
            if (!found) bad.add("no waystone in the village");
        }
        // registering at the desk
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        d.village = "";
        for (Services.Offer o : FactionOffers.register(d, id, net.minecraft.world.item.ItemStack.EMPTY)) o.act().accept(p);
        if (!id.equals(d.village)) bad.add("could not register with " + id + " (village is '" + d.village + "')");
        // a mission from the desk: offered, taken, dropped
        Rank was = d.rank;
        d.rank = Rank.GENIN;
        Missions.setActive(p, null);
        List<Missions.Plan> plans = Missions.generate(p);
        Missions.Plan hunt = plans.stream().filter(m -> m.kind().equals("hunt")).findFirst().orElse(null);
        if (hunt == null) bad.add("no hunt mission offered (" + plans.size() + " plans)");
        else {
            Missions.accept(p, hunt);
            if (Missions.active(p) == null) bad.add("mission not taken");
            Squad.dismiss(p);
            Missions.setActive(p, null);
        }
        for (Missions.Plan m : plans) if (m.kind().equals("deliver") && m.at().closerThan(bell, 150)) bad.add("delivery target " + m.at() + " too close to the village");
        // a rank exam beside the village
        d.rank = Rank.ACADEMY;
        List<Exams.Step> steps = Exams.next(d);
        if (!steps.isEmpty() && Exams.unmet(p, d, steps.get(0)).isEmpty()) {
            Exams.begin(p, steps.get(0));
            if (!Exams.running(p)) bad.add("exam did not start");
            Exams.fail(p.server, p.getUUID(), "left");
        } else bad.add("academy exam not available");
        d.rank = was;
        com.tylermessick.shinobipath.core.Chakra.sync(p, true);
        return bad;
    }

    /** A boss and an iron golem to fight it beside the village, tagged for clean-up. */
    public static void boss(ServerPlayer p, BlockPos at) {
        ServerLevel l = p.serverLevel();
        Mob g = EntityType.IRON_GOLEM.create(l);
        if (g == null) return;
        g.moveTo(at.getX() + 0.5, l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ()), at.getZ() + 0.5);
        g.setNoAi(true);
        g.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20 * 60, 10, false, false));
        g.addTag("sp_smoke");
        l.addFreshEntity(g);
        for (Role r : new Role[]{Role.SWORDSMAN, Role.CROW}) {
            NinjaFoe f = VillageReg.SHINOBI.get().create(l);
            if (f == null) continue;
            f.setup(r, 0, 5);
            f.moveTo(g.getX() + 4, g.getY(), g.getZ(), 90, 0);
            f.setTarget(g);
            f.addTag("sp_smoke");
            l.addFreshEntity(f);
        }
    }

    /**
     * Every NPC's screen, built for {@code p} as it is and again in test mode, must fit its network packet: a screen that
     * can't be encoded disconnects the player the moment they talk to that NPC.
     */
    public static List<String> screens(ServerPlayer p) {
        List<String> bad = new ArrayList<>();
        ServerLevel l = p.serverLevel();
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        boolean was = d.testMode;
        for (boolean test : new boolean[]{false, true}) {
            d.testMode = test;
            for (Role r : Role.values()) {
                if (r.foe || r == Role.VILLAGER) continue;
                TownNpc npc = VillageReg.TOWN_NPC.get().create(l);
                if (npc == null) continue;
                npc.setup(r, 0, p.blockPosition(), 0);
                try {
                    List<com.tylermessick.shinobipath.net.S2CNpcScreen.Row> rows = new ArrayList<>();
                    for (Services.Offer o : Services.offers(p, npc, r)) rows.add(o.row());
                    var pkt = new com.tylermessick.shinobipath.net.S2CNpcScreen(npc.getId(), r.id(), net.minecraft.network.chat.Component.translatable(r.langKey()),
                            Services.header(p, r), rows);
                    var buf = new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(), l.registryAccess());
                    com.tylermessick.shinobipath.net.S2CNpcScreen.STREAM_CODEC.encode(buf, pkt);
                    var back = com.tylermessick.shinobipath.net.S2CNpcScreen.STREAM_CODEC.decode(buf);
                    if (back.rows().size() != rows.size()) bad.add(r.id() + (test ? " (test mode)" : "") + ": rows lost");
                    if (buf.writerIndex() > 1_000_000) bad.add(r.id() + ": packet " + buf.writerIndex() + " bytes");
                    buf.release();
                } catch (Throwable t) {
                    bad.add(r.id() + (test ? " (test mode)" : "") + ": " + t);
                } finally {
                    npc.discard();
                }
            }
        }
        d.testMode = was;
        return bad;
    }

    /**
     * Eye transplants on a real player: implant Byakugan and Sharingan, check their jutsu reach the Rare bar, that borrowed
     * eyes cost more chakra outside test mode, that a third eye replaces the oldest, and that clearing restores the player.
     */
    public static List<String> eyes(ServerPlayer p) {
        List<String> bad = new ArrayList<>();
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        boolean wasTest = d.testMode;
        var wasRank = d.rank;
        List<String> wasImplants = new ArrayList<>(d.implants);
        String wasMs = d.mangekyo;
        var access = p.registryAccess();
        try {
            d.implants.clear();
            d.testMode = false;
            d.rank = com.tylermessick.shinobipath.core.Rank.JONIN;
            for (String id : List.of("byakugan", "sharingan", "jogan")) {
                var st = com.tylermessick.shinobipath.rare.EyeTransplant.all().stream().filter(e -> e.get().eye.equals(id)).findFirst().orElseThrow().get().getDefaultInstance();
                st.finishUsingItem(p.level(), p);
            }
            if (d.implants.size() != 2) bad.add("eyes: expected 2 implants, got " + d.implants);
            if (d.implants.contains("byakugan")) bad.add("eyes: oldest eye was not replaced " + d.implants);
            var bar = com.tylermessick.shinobipath.move.Jutsus.rareJutsu(access, d);
            if (bar.isEmpty()) bad.add("eyes: rare bar empty with implants " + d.implants);
            var sh = com.tylermessick.shinobipath.move.Jutsus.get(access, "sharingan");
            if (sh.isEmpty()) bad.add("eyes: no sharingan jutsu");
            else {
                var j = sh.get();
                if (!com.tylermessick.shinobipath.move.Jutsus.knows(access, d, j)) bad.add("eyes: implanted sharingan not known");
                float borrowed = com.tylermessick.shinobipath.rare.EyeTransplant.costMult(d, j, false);
                if (d.rare == null || !d.rare.getPath().equals("sharingan")) { if (borrowed < 1.9f) bad.add("eyes: borrowed sharingan cost x" + borrowed); }
                d.testMode = true;
                if (com.tylermessick.shinobipath.rare.EyeTransplant.costMult(d, j, true) != 1f) bad.add("eyes: test mode not free");
            }
        } catch (Throwable t) {
            bad.add("eyes: " + t);
        } finally {
            for (String id : d.implants) if (!wasImplants.contains(id)) com.tylermessick.shinobipath.rare.Unique.release(p.server, id, p.getUUID());
            d.implants.clear();
            d.implants.addAll(wasImplants);
            d.mangekyo = wasMs;
            d.testMode = wasTest;
            d.rank = wasRank;
        }
        return bad;
    }

    /**
     * Companion checks with the real mods loaded: ninja gear packed in a Sophisticated Backpack still counts for mission
     * hand-ins and can be taken out; an ANBU mask in a Curios head slot counts as worn.
     */
    public static void compatPrepare(ServerPlayer p) {
        if (!net.neoforged.fml.ModList.get().isLoaded("sophisticatedbackpacks")) return;
        var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse("sophisticatedbackpacks:backpack"));
        p.getInventory().add(new net.minecraft.world.item.ItemStack(item));
        // a backpack gets its storage the first time it is opened; do what opening does so this one is a used backpack
        for (var st : p.getInventory().items) if (st.is(item)) {
            try {
                Object w = Class.forName("net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper").getMethod("fromStack", net.minecraft.world.item.ItemStack.class).invoke(null, st);
                Class<?> sw = Class.forName("net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper");
                for (String m : List.of("getOrCreateContentsUuid", "getInventoryHandler")) {
                    try { sw.getMethod(m).invoke(w); } catch (NoSuchMethodException ignored) {
                        try { w.getClass().getMethod(m).invoke(w); } catch (NoSuchMethodException ignored2) {}
                    }
                }
            } catch (Throwable t) {
                com.mojang.logging.LogUtils.getLogger().info("SMOKE compat: backpack init by reflection failed: {}", t.toString());
            }
        }
    }

    public static List<String> compat(ServerPlayer p, List<String> notes) {
        List<String> bad = new ArrayList<>();
        var ml = net.neoforged.fml.ModList.get();
        if (ml.isLoaded("sophisticatedbackpacks")) {
            try {
                var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse("sophisticatedbackpacks:backpack"));
                // the backpack was handed over by compatPrepare a couple of seconds earlier, so it has ticked in the inventory
                net.minecraft.world.item.ItemStack pack = null;
                for (var st : p.getInventory().items) if (st.is(item)) pack = st;
                var h = pack == null ? null : pack.getCapability(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.ITEM);
                if (h == null) bad.add("backpack: no item handler");
                else {
                    var kunai = com.tylermessick.shinobipath.gear.GearReg.KUNAI.get();
                    var pill = com.tylermessick.shinobipath.gear.GearReg.SOLDIER_PILL.get();
                    int before = com.tylermessick.shinobipath.core.Carried.count(p, st -> st.is(kunai));
                    var rest = net.neoforged.neoforge.items.ItemHandlerHelper.insertItemStacked(h, new net.minecraft.world.item.ItemStack(kunai, 16), false);
                    net.neoforged.neoforge.items.ItemHandlerHelper.insertItemStacked(h, new net.minecraft.world.item.ItemStack(pill, 8), false);
                    if (!rest.isEmpty()) bad.add("backpack: refused kunai (slots " + h.getSlots() + ", valid " + h.isItemValid(0, new net.minecraft.world.item.ItemStack(kunai))
                            + ", limit " + h.getSlotLimit(0) + ", data " + pack.getComponentsPatch() + ")");
                    int after = com.tylermessick.shinobipath.core.Carried.count(p, st -> st.is(kunai));
                    if (after - before != 16) bad.add("backpack: kunai inside not counted (" + (after - before) + ")");
                    if (com.tylermessick.shinobipath.core.Carried.count(p, st -> st.is(pill)) < 8) bad.add("backpack: pills inside not counted");
                    int took = com.tylermessick.shinobipath.core.Carried.take(p, st -> st.is(kunai), after);
                    if (took != after) bad.add("backpack: took " + took + " of " + after);
                    if (com.tylermessick.shinobipath.core.Carried.count(p, st -> st.is(kunai)) != 0) bad.add("backpack: kunai left after take");
                    if (bad.isEmpty()) notes.add("backpack ok: kunai and pills stored, counted and taken");
                }
                if (pack != null) pack.setCount(0);
            } catch (Throwable t) {
                bad.add("backpack: " + t);
            }
        } else notes.add("sophisticatedbackpacks not loaded");
        if (ml.isLoaded("curios")) {
            try {
                var api = Class.forName("top.theillusivec4.curios.api.CuriosApi");
                var inv = (java.util.Optional<?>) api.getMethod("getCuriosInventory", net.minecraft.world.entity.LivingEntity.class).invoke(null, p);
                if (inv.isEmpty()) bad.add("curios: no inventory on player");
                else {
                    var ih = Class.forName("top.theillusivec4.curios.api.type.capability.ICuriosItemHandler");
                    var curios = (java.util.Map<?, ?>) ih.getMethod("getCurios").invoke(inv.get());
                    for (String slot : List.of("head", "ring")) if (!curios.containsKey(slot)) bad.add("curios: no " + slot + " slot (have " + curios.keySet() + ")");
                    var mask = new net.minecraft.world.item.ItemStack(com.tylermessick.shinobipath.invasion.InvasionReg.ANBU_MASK.get());
                    var setter = ih.getMethod("setEquippedCurio", String.class, int.class, net.minecraft.world.item.ItemStack.class);
                    var helm = p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD);
                    p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.item.ItemStack.EMPTY);
                    setter.invoke(inv.get(), "head", 0, mask);
                    if (!com.tylermessick.shinobipath.invasion.Factions.anbuMasked(p)) bad.add("curios: ANBU mask in head slot not seen as worn");
                    setter.invoke(inv.get(), "head", 0, net.minecraft.world.item.ItemStack.EMPTY);
                    if (com.tylermessick.shinobipath.invasion.Factions.anbuMasked(p)) bad.add("curios: mask still seen after removal");
                    p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, helm);
                    var ring = new net.minecraft.world.item.ItemStack(com.tylermessick.shinobipath.invasion.InvasionReg.AKATSUKI_RING.get());
                    var validate = Class.forName("top.theillusivec4.curios.api.CuriosApi").getMethod("getItemStackSlots", net.minecraft.world.item.ItemStack.class, net.minecraft.world.level.Level.class);
                    var slots = (java.util.Map<?, ?>) validate.invoke(null, ring, p.level());
                    if (!slots.containsKey("ring")) bad.add("curios: Akatsuki ring not allowed in ring slot " + slots.keySet());
                    notes.add("curios ok: slots " + curios.keySet());
                }
            } catch (NoSuchMethodException e) {
                notes.add("curios API shape differs: " + e.getMessage());
            } catch (Throwable t) {
                bad.add("curios: " + t);
            }
        } else notes.add("curios not loaded");
        return bad;
    }
}
