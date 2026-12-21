package com.tylermessick.shinobipath.village;

import com.tylermessick.shinobipath.core.Actions;
import com.tylermessick.shinobipath.core.Chakra;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.Rank;
import com.tylermessick.shinobipath.core.ShinobiData;
import com.tylermessick.shinobipath.data.JutsuDef;
import com.tylermessick.shinobipath.data.SpRegistries;
import com.tylermessick.shinobipath.gear.GearReg;
import com.tylermessick.shinobipath.gear.JutsuScrollItem;
import com.tylermessick.shinobipath.move.Jutsus;
import com.tylermessick.shinobipath.net.S2CNpcScreen;
import com.tylermessick.shinobipath.net.S2CNpcScreen.Row;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

/**
 * What each villager offers (GDD: Villages, NPCs): the tool shop, Ichiraku, the sensei (jutsu and styles for Ryo), the
 * mission desk and the exam proctor. The server builds the rows and does every purchase; the screen only shows them.
 */
public final class Services {
    private Services() {}

    /** A row plus what pressing it does on the server. */
    record Offer(Row row, Consumer<ServerPlayer> act) {}

    static Offer buy(ItemLike item, int count, int basePrice, ShinobiData d) {
        int price = com.tylermessick.shinobipath.invasion.Factions.price(d, basePrice);
        ItemStack s = new ItemStack(item, count);
        Component name = count > 1 ? Component.literal(count + "x ").append(s.getHoverName()) : s.getHoverName();
        return new Offer(new Row(s, name, Component.translatableWithFallback(s.getItem().getDescriptionId() + ".desc", ""), price,
                Component.translatable("npc.shinobipath.buy"), d.ryo >= price), p -> {
            if (!pay(p, price)) return;
            ItemStack give = new ItemStack(item, count);
            if (!p.getInventory().add(give)) p.drop(give, false);
            p.level().playSound(null, p.blockPosition(), SoundEvents.VILLAGER_YES, SoundSource.NEUTRAL, 0.6f, 1.1f);
        });
    }

    static boolean pay(ServerPlayer p, int price) {
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        if (d.ryo < price) {
            p.displayClientMessage(Component.translatable("npc.shinobipath.no_ryo").withStyle(ChatFormatting.RED), true);
            return false;
        }
        d.ryo -= price;
        Chakra.sync(p, true);
        return true;
    }

    static int jutsuPrice(JutsuDef j) {
        return switch (j.rankReq()) {
            case ACADEMY -> 40;
            case GENIN -> 180;
            case CHUNIN -> 450;
            case JONIN, ANBU -> 1100;
            case SANNIN -> 2000;
            case KAGE -> 3200;
        };
    }

    static List<Offer> offers(ServerPlayer p, Entity npc, Role r) {
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        List<Offer> out = new ArrayList<>();
        switch (r) {
            case SHOP -> {
                out.add(buy(GearReg.KUNAI.get(), 4, 40, d));
                out.add(buy(GearReg.SHURIKEN.get(), 8, 30, d));
                out.add(buy(GearReg.EXPLOSIVE_TAG.get(), 3, 60, d));
                out.add(buy(GearReg.SMOKE_BOMB.get(), 2, 45, d));
                out.add(buy(GearReg.SOLDIER_PILL.get(), 2, 90, d));
                out.add(buy(GearReg.FOOD_PILL.get(), 2, 35, d));
                out.add(buy(GearReg.BLOOD_PILL.get(), 2, 70, d));
                out.add(buy(GearReg.CHAKRA_PAPER.get(), 1, 25, d));
                {
                    ItemStack hb = VillageEvents.handbook();
                    out.add(new Offer(new Row(hb, hb.getHoverName(), Component.translatable("book.shinobipath.handbook.desc"), 0,
                            Component.translatable("npc.shinobipath.buy"), true), sp -> {
                        ItemStack give = VillageEvents.handbook();
                        if (!sp.getInventory().add(give)) sp.drop(give, false);
                    }));
                }
                out.add(buy(GearReg.LEAF_MAP.get(), 1, 10, d));
                out.add(buy(GearReg.KATANA.get(), 1, 320, d));
                out.add(buy(GearReg.SHINOBI_SANDALS.get(), 1, 60, d));
                out.add(buy(GearReg.SHINOBI_PANTS.get(), 1, 90, d));
                out.add(buy(GearReg.HEADBAND.get(), 1, 120, d));
                out.add(buy(GearReg.CHUNIN_VEST.get(), 1, 420, d));
                out.add(buy(GearReg.JONIN_VEST.get(), 1, 900, d));
                out.add(buy(GearReg.NINJA_WORKBENCH.get(), 1, 150, d));
                out.add(buy(GearReg.CHAKRA_METAL_INGOT.get(), 1, 80, d));
                out.add(buy(GearReg.NINJA_INK.get(), 4, 30, d));
                out.add(buy(GearReg.SENBON.get(), 12, 40, d));
                out.add(buy(GearReg.FLASH_BOMB.get(), 2, 70, d));
                out.add(buy(GearReg.NINJA_WIRE.get(), 4, 60, d));
                out.add(buy(GearReg.FUMA_SHURIKEN.get(), 1, 180, d));
                out.add(buy(GearReg.BO_STAFF.get(), 1, 140, d));
                out.add(buy(GearReg.TRAINING_WEIGHTS.get(), 1, 200, d));
                if (d.rank.tier() >= Rank.GENIN.tier()) out.add(buy(GearReg.CHAKRA_BLADE.get(), 1, 480, d));
                out.add(buy(GearReg.NINKEN_PUP.get(), 1, 400, d));
                out.add(buy(com.tylermessick.shinobipath.invasion.InvasionReg.NINKEN_CONTRACT.get(), 1, 800, d));
                out.add(buy(com.tylermessick.shinobipath.invasion.InvasionReg.MESSENGER_HAWK.get(), 2, 60, d));
            }
            case RAMEN -> {
                out.add(buy(GearReg.RAMEN.get(), 1, 30, d));
                out.add(buy(GearReg.RAMEN.get(), 4, 100, d));
            }
            case SENSEI -> {
                if (!d.styles.contains("strong_fist")) {
                    boolean can = d.rank.tier() >= Rank.GENIN.tier();
                    out.add(new Offer(new Row(new ItemStack(net.minecraft.world.item.Items.LEATHER_BOOTS), Component.translatable("style.shinobipath.strong_fist"),
                            can ? Component.translatable("npc.shinobipath.style_desc") : Component.translatable("shinobipath.learn.rank"), 300,
                            Component.translatable("npc.shinobipath.learn"), can && d.ryo >= 300), sp -> {
                        if (!pay(sp, 300)) return;
                        ShinobiData dd = sp.getData(ModAttachments.SHINOBI);
                        dd.styles.add("strong_fist");
                        dd.style = "strong_fist";
                        sp.displayClientMessage(Component.translatable("npc.shinobipath.style_learned", Component.translatable("style.shinobipath.strong_fist")), false);
                        Chakra.sync(sp, true);
                    }));
                }
                if (!d.hints.contains("path:puppet")) {
                    boolean can = d.rank.tier() >= Rank.GENIN.tier();
                    out.add(new Offer(new Row(new ItemStack(com.tylermessick.shinobipath.invasion.InvasionReg.BATTLE_PUPPET_SCROLL.get()), Component.translatable("path.shinobipath.puppet"),
                            can ? Component.translatable("path.shinobipath.puppet.desc") : Component.translatable("shinobipath.learn.rank"), 400,
                            Component.translatable("npc.shinobipath.learn"), can && d.ryo >= 400), sp -> {
                        if (!pay(sp, 400)) return;
                        com.tylermessick.shinobipath.guide.Guide.mark(sp, "path:puppet");
                        ItemStack scroll = new ItemStack(com.tylermessick.shinobipath.invasion.InvasionReg.BATTLE_PUPPET_SCROLL.get());
                        if (!sp.getInventory().add(scroll)) sp.drop(scroll, false);
                        sp.displayClientMessage(Component.translatable("path.shinobipath.puppet.learned").withStyle(ChatFormatting.GOLD), false);
                        com.tylermessick.shinobipath.guide.Guide.hint(sp, "puppets");
                    }));
                }
                if (d.rank.tier() >= Rank.CHUNIN.tier() && d.contract.isEmpty())
                    out.add(buy(com.tylermessick.shinobipath.invasion.InvasionReg.TOAD_CONTRACT.get(), 1, 1500, d));
                out.addAll(FactionOffers.contract(p, d, "monkey"));
                List<JutsuDef> list = new ArrayList<>(SpRegistries.jutsu(p.registryAccess()));
                list.removeIf(j -> j.isRare() || d.learned.contains(j.id()) || !com.tylermessick.shinobipath.core.Versions.live(j.version()));
                list.sort(Comparator.comparingInt((JutsuDef j) -> j.rankReq().unlockLevel()).thenComparing(JutsuDef::id));
                for (JutsuDef j : list) {
                    String block = Jutsus.learnBlock(p.registryAccess(), d, j);
                    int price = jutsuPrice(j);
                    Component detail = block == null ? Component.translatable("npc.shinobipath.jutsu_desc",
                            Component.translatable("shinobipath.level_short", j.rankReq().unlockLevel()), Component.translatable(j.elemental() ? j.element().langKey() : "element.shinobipath.none"))
                            : Component.translatable("shinobipath.learn." + block, j.rankReq().unlockLevel());
                    out.add(new Offer(new Row(JutsuScrollItem.of(j.id()), Component.translatable(j.langKey()), detail, price,
                            Component.translatable("npc.shinobipath.learn"), block == null && d.ryo >= price), sp -> {
                        if (Jutsus.learnBlock(sp.registryAccess(), sp.getData(ModAttachments.SHINOBI), j) != null || !pay(sp, price)) return;
                        Actions.learn(sp, j.id(), false);
                        sp.level().playSound(null, sp.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.5f, 1.4f);
                    }));
                }
            }
            case CLERK -> {
                out.addAll(FactionOffers.clerk(p, d));
                out.addAll(FactionOffers.register(d, "leaf", new ItemStack(GearReg.HEADBAND.get())));
                if ("leaf".equals(d.village)) out.addAll(VillageWars.offers(p, d));
                out.addAll(KageSeats.offers(p, d, "leaf"));
                out.addAll(FactionOffers.allied(p, d));
                out.addAll(Missions.offers(p));
            }
            case PROCTOR -> {
                if (com.tylermessick.shinobipath.invasion.Factions.rogue(d)) break;
                out.addAll(FactionOffers.proctor(p, d));
                out.addAll(Exams.offers(p));
            }
            case BROKER -> { out.addAll(FactionOffers.broker(p, d)); if (d.rank.tier() >= Rank.JONIN.tier()) out.addAll(FactionOffers.contract(p, d, "salamander")); }
            case KAZEKAGE_AIDE -> { out.addAll(KageSeats.offers(p, d, "sand")); out.addAll(FactionOffers.allied(p, d)); out.addAll(FactionOffers.contract(p, d, "hawk")); out.addAll(FactionOffers.sand(p, d)); }
            case MIST_AIDE -> { out.addAll(KageSeats.offers(p, d, "mist")); out.addAll(FactionOffers.allied(p, d)); out.addAll(FactionOffers.contract(p, d, "clam")); out.addAll(FactionOffers.village(p, d, "mist")); out.addAll(FactionOffers.mistSwords(p, d)); }
            case CLOUD_AIDE -> { out.addAll(KageSeats.offers(p, d, "cloud")); out.addAll(FactionOffers.allied(p, d)); out.addAll(FactionOffers.village(p, d, "cloud")); }
            case STONE_AIDE -> { out.addAll(KageSeats.offers(p, d, "stone")); out.addAll(FactionOffers.allied(p, d)); out.addAll(FactionOffers.village(p, d, "stone")); }
            case TOAD_ELDER -> out.addAll(FactionOffers.toadElder(p, d));
            case SNAKE_SAGE -> out.addAll(FactionOffers.sageElder(p, d, "snake"));
            case SLUG_SAGE -> { out.addAll(FactionOffers.sageElder(p, d, "slug")); out.addAll(FactionOffers.contract(p, d, "slug")); }
            case ARENA_MASTER -> out.addAll(com.tylermessick.shinobipath.village.Arena.offers(p, d));
            default -> {}
        }
        return out;
    }

    static Component header(ServerPlayer p, Role r) {
        return switch (r) {
            case CLERK -> Missions.header(p);
            case PROCTOR -> com.tylermessick.shinobipath.invasion.Factions.rogue(p.getData(ModAttachments.SHINOBI))
                    ? Component.translatable("faction.shinobipath.proctor.refuse").withStyle(ChatFormatting.RED) : Exams.header(p);
            default -> Component.translatable("npc.shinobipath." + r.id() + ".greet");
        };
    }

    public static void open(ServerPlayer p, TownNpc npc) {
        Role r = npc.role();
        if (r == Role.VILLAGER) {
            p.displayClientMessage(Component.translatable("npc.shinobipath.villager.line" + (npc.getId() % 4)).withStyle(ChatFormatting.GRAY), true);
            return;
        }
        send(p, npc, r);
    }

    static void send(ServerPlayer p, Entity npc, Role r) {
        List<Row> rows = new ArrayList<>();
        for (Offer o : offers(p, npc, r)) rows.add(o.row());
        PacketDistributor.sendToPlayer(p, new S2CNpcScreen(npc.getId(), r.id(), Component.translatable(r.langKey()), header(p, r), rows));
    }

    /** A button press from the panel: rebuilds the offers, checks the row is still allowed, does it, then refreshes. */
    public static void act(ServerPlayer p, int npcId, int index) {
        Entity e = p.level().getEntity(npcId);
        if (!(e instanceof TownNpc npc) || e.distanceToSqr(p) > 8 * 8) return;
        List<Offer> list = offers(p, npc, npc.role());
        if (index < 0 || index >= list.size() || !list.get(index).row().enabled()) return;
        list.get(index).act().accept(p);
        if (Exams.RUNNING.containsKey(p.getUUID()) || ChuninExam.busy(p)) {
            PacketDistributor.sendToPlayer(p, new S2CNpcScreen(-1, "", Component.empty(), Component.empty(), List.of()));
            return;
        }
        send(p, npc, npc.role());
    }
}
