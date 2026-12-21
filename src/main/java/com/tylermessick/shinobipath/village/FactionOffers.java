package com.tylermessick.shinobipath.village;

import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.Rank;
import com.tylermessick.shinobipath.core.ShinobiData;
import com.tylermessick.shinobipath.gear.GearReg;
import com.tylermessick.shinobipath.invasion.Factions;
import com.tylermessick.shinobipath.invasion.InvasionReg;
import com.tylermessick.shinobipath.net.S2CNpcScreen.Row;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Faction rows on the town NPCs: ANBU at the proctor, the pardon at the clerk, the broker's stall and the Sand aide's shop. */
final class FactionOffers {
    private FactionOffers() {}

    static List<Services.Offer> proctor(ServerPlayer p, ShinobiData d) {
        List<Services.Offer> out = new ArrayList<>();
        if (!d.faction.isEmpty()) return out;
        boolean can = Factions.canJoinAnbu(d);
        Component detail = can ? Component.translatable("faction.shinobipath.anbu.offer")
                : Component.translatable("faction.shinobipath.anbu.need", Factions.ANBU_MISSIONS, d.missionsDone);
        if (d.rank.tier() >= Rank.GENIN.tier())
            out.add(new Services.Offer(new Row(new ItemStack(InvasionReg.ANBU_MASK.get()), Component.translatable("faction.shinobipath.anbu.join"), detail, 0,
                    Component.translatable("faction.shinobipath.join"), can), Factions::joinAnbu));
        return out;
    }

    static List<Services.Offer> clerk(ServerPlayer p, ShinobiData d) {
        List<Services.Offer> out = new ArrayList<>();
        if (!Factions.rogue(d)) return out;
        out.add(new Services.Offer(new Row(new ItemStack(GearReg.HEADBAND.get()), Component.translatable("faction.shinobipath.pardon"),
                Component.translatable("faction.shinobipath.pardon.desc"), Factions.PARDON, Component.translatable("faction.shinobipath.pardon.button"),
                d.ryo >= Factions.PARDON), Factions::pardon));
        return out;
    }

    /** The broker trades with anyone for a headband to slash, and with rogues for the rest at village prices. */
    static List<Services.Offer> broker(ServerPlayer p, ShinobiData d) {
        List<Services.Offer> out = new ArrayList<>();
        out.add(Services.buy(InvasionReg.SLASHED_HEADBAND.get(), 1, 200, plain(d)));
        out.add(Services.buy(InvasionReg.BINGO_BOOK.get(), 1, 120, plain(d)));
        if (d.rank.tier() >= Rank.JONIN.tier() && com.tylermessick.shinobipath.core.Versions.live("0.7")) {
            out.add(Services.buy(InvasionReg.SOUL_COFFIN.get(), 3, 1500, plain(d)));
            if (!d.learned.contains("impure_world")) {
                int price = Factions.price(d, 9000);
                ItemStack scroll = com.tylermessick.shinobipath.gear.JutsuScrollItem.of("impure_world");
                out.add(new Services.Offer(new Row(scroll, Component.translatable("broker.shinobipath.forbidden"), Component.translatable("broker.shinobipath.forbidden.detail"),
                        price, Component.translatable("npc.shinobipath.buy"), d.ryo >= price), sp -> {
                    if (!Services.pay(sp, price)) return;
                    ItemStack give = com.tylermessick.shinobipath.gear.JutsuScrollItem.of("impure_world");
                    if (!sp.getInventory().add(give)) sp.drop(give, false);
                }));
            }
        }
        if (!Factions.rogue(d)) return out;
        ShinobiData v = plain(d);
        out.add(Services.buy(GearReg.EXPLOSIVE_TAG.get(), 6, 90, v));
        out.add(Services.buy(GearReg.SOLDIER_PILL.get(), 3, 110, v));
        out.add(Services.buy(GearReg.BLOOD_PILL.get(), 3, 90, v));
        out.add(Services.buy(GearReg.FLASH_BOMB.get(), 3, 90, v));
        out.add(Services.buy(GearReg.SENBON.get(), 16, 45, v));
        out.add(Services.buy(InvasionReg.SNAKE_CONTRACT.get(), 1, 2400, v));
        return out;
    }

    /** The Kazekage's aide runs the Hidden Sand's stall and its mission board. */
    static List<Services.Offer> sand(ServerPlayer p, ShinobiData d) {
        List<Services.Offer> out = new ArrayList<>();
        out.addAll(register(d, "sand", new ItemStack(net.minecraft.world.item.Items.SAND)));
        if ("sand".equals(d.village)) out.addAll(VillageWars.offers(p, d));
        if ("sand".equals(d.village)) out.add(Services.buy(GearReg.SAND_HEADBAND.get(), 1, 80, d));
        if (d.rank.tier() >= Rank.CHUNIN.tier()) out.add(Services.buy(InvasionReg.GIANT_FAN.get(), 1, 1200, d));
        out.add(Services.buy(GearReg.KUNAI.get(), 4, 40, d));
        out.add(Services.buy(GearReg.FOOD_PILL.get(), 3, 45, d));
        out.add(Services.buy(GearReg.SOLDIER_PILL.get(), 2, 90, d));
        out.add(Services.buy(GearReg.SMOKE_BOMB.get(), 2, 45, d));
        out.addAll(Missions.offers(p));
        return out;
    }

    /** The Mist, Cloud and Stone aides: register, the village's own stock, and the mission board. */
    static List<Services.Offer> village(ServerPlayer p, ShinobiData d, String id) {
        List<Services.Offer> out = new ArrayList<>();
        ItemStack icon = new ItemStack(switch (id) {
            case "mist" -> net.minecraft.world.item.Items.PRISMARINE_SHARD;
            case "cloud" -> net.minecraft.world.item.Items.LIGHTNING_ROD;
            default -> net.minecraft.world.item.Items.TERRACOTTA;
        });
        out.addAll(register(d, id, icon));
        if (id.equals(d.village)) out.addAll(VillageWars.offers(p, d));
        if (id.equals(d.village)) out.add(Services.buy(GearReg.headband(id).get(), 1, 80, d));
        switch (id) {
            case "mist" -> {
                out.add(Services.buy(GearReg.SENBON.get(), 16, 50, d));
                out.add(Services.buy(GearReg.SMOKE_BOMB.get(), 4, 80, d));
                if (d.rank.tier() >= Rank.JONIN.tier()) out.add(Services.buy(InvasionReg.KUBIKIRIBOCHO.get(), 1, 6000, d));
            }
            case "cloud" -> {
                out.add(Services.buy(GearReg.CHAKRA_BLADE.get(), 1, 480, d));
                out.add(Services.buy(GearReg.TRAINING_WEIGHTS.get(), 1, 200, d));
                out.add(Services.buy(GearReg.SOLDIER_PILL.get(), 3, 120, d));
            }
            default -> {
                out.add(Services.buy(GearReg.EXPLOSIVE_TAG.get(), 4, 70, d));
                out.add(Services.buy(GearReg.CHAKRA_METAL_INGOT.get(), 2, 140, d));
                out.add(Services.buy(GearReg.FOOD_PILL.get(), 3, 45, d));
            }
        }
        out.addAll(Missions.offers(p));
        return out;
    }

    /** The toad elder on Mount Myoboku starts Sage training for a toad-contract Jonin. */
    static List<Services.Offer> toadElder(ServerPlayer p, ShinobiData d) {
        boolean can = d.contract.equals("toad") && d.rank.tier() >= Rank.JONIN.tier() && d.sage.isEmpty();
        Component detail = d.sage.equals("toad") ? Component.translatable("sage.shinobipath.elder.done")
                : d.sage.equals("toad_trial") ? Component.translatable("sage.shinobipath.elder.trial") : can ? Component.translatable("sage.shinobipath.elder.offer")
                : Component.translatable("sage.shinobipath.elder.need");
        return List.of(new Services.Offer(new Row(new ItemStack(net.minecraft.world.item.Items.MOSS_BLOCK), Component.translatable("sage.shinobipath.elder.train"),
                detail, 0, Component.translatable("sage.shinobipath.elder.button"), can), sp -> {
            ShinobiData dd = sp.getData(ModAttachments.SHINOBI);
            dd.sage = "toad_trial";
            com.tylermessick.shinobipath.guide.Guide.hint(sp, "sage");
            dd.nature = 0;
            sp.displayClientMessage(Component.translatable("sage.shinobipath.elder.begin").withStyle(net.minecraft.ChatFormatting.GREEN), false);
            com.tylermessick.shinobipath.core.Chakra.sync(sp, true);
        }));
    }

    /** The Mist's remaining legendary blades (0.6), for Jonin. */
    static List<Services.Offer> mistSwords(ServerPlayer p, ShinobiData d) {
        List<Services.Offer> out = new ArrayList<>();
        if (d.rank.tier() < Rank.JONIN.tier() || !com.tylermessick.shinobipath.core.Versions.live("0.6")) return out;
        out.add(Services.buy(InvasionReg.HIRAMEKAREI.get(), 1, 6500, d));
        out.add(Services.buy(InvasionReg.KIBA.get(), 1, 7000, d));
        out.add(Services.buy(InvasionReg.SHIBUKI.get(), 1, 6000, d));
        out.add(Services.buy(InvasionReg.NUIBARI.get(), 1, 5500, d));
        out.add(Services.buy(InvasionReg.KABUTOWARI.get(), 1, 6000, d));
        return out;
    }

    /** The Snake and Slug Sages (0.6) set the same trial as the toad elder, each for their own art. */
    static List<Services.Offer> sageElder(ServerPlayer p, ShinobiData d, String kind) {
        boolean contractOk = !kind.equals("snake") || d.contract.equals("snake");
        boolean can = contractOk && d.rank.tier() >= Rank.JONIN.tier() && d.sage.isEmpty();
        Component detail = d.sage.equals(kind) ? Component.translatable("sage.shinobipath.elder.done")
                : d.sage.equals(kind + "_trial") ? Component.translatable("sage.shinobipath.elder.trial")
                : can ? Component.translatable("sage.shinobipath." + kind + ".offer") : Component.translatable("sage.shinobipath." + kind + ".need");
        ItemStack icon = new ItemStack(kind.equals("snake") ? net.minecraft.world.item.Items.BONE_BLOCK : net.minecraft.world.item.Items.SLIME_BLOCK);
        return List.of(new Services.Offer(new Row(icon, Component.translatable("sage.shinobipath." + kind + ".train"),
                detail, 0, Component.translatable("sage.shinobipath.elder.button"), can), sp -> {
            ShinobiData dd = sp.getData(ModAttachments.SHINOBI);
            dd.sage = kind + "_trial";
            com.tylermessick.shinobipath.guide.Guide.hint(sp, "sage");
            dd.nature = 0;
            sp.displayClientMessage(Component.translatable("sage.shinobipath.elder.begin").withStyle(net.minecraft.ChatFormatting.GREEN), false);
            com.tylermessick.shinobipath.core.Chakra.sync(sp, true);
        }));
    }

    /** Move your registration to this village (free; rogues can't): its home nature gets +10% and its perks apply. */
    static List<Services.Offer> register(ShinobiData d, String village, ItemStack icon) {
        if (village.equals(d.village) || Factions.rogue(d)) return List.of();
        return List.of(new Services.Offer(new Row(icon, Component.translatable("village.shinobipath.register", Component.translatable("village.shinobipath." + village)),
                Component.translatable("village.shinobipath.register." + village), 0, Component.translatable("village.shinobipath.register.button"), true), sp -> {
            sp.getData(ModAttachments.SHINOBI).village = village;
            sp.displayClientMessage(Component.translatable("village.shinobipath.registered", Component.translatable("village.shinobipath." + village))
                    .withStyle(net.minecraft.ChatFormatting.GOLD), false);
            com.tylermessick.shinobipath.core.Chakra.sync(sp, true);
        }));
    }

    /** A copy of the data that pays the plain price (the broker doesn't mark up for rogues). */
    private static ShinobiData plain(ShinobiData d) {
        if (!Factions.rogue(d)) return d;
        ShinobiData c = new ShinobiData();
        c.ryo = d.ryo;
        return c;
    }

    /** 0.8: join the Allied Shinobi Forces at any village desk (Chunin and up, not a rogue). Members take the war missions. */
    static List<Services.Offer> allied(ServerPlayer p, ShinobiData d) {
        List<Services.Offer> out = new java.util.ArrayList<>();
        if (!com.tylermessick.shinobipath.core.Versions.live("0.8") || com.tylermessick.shinobipath.invasion.Factions.rogue(d)) return out;
        ItemStack icon = new ItemStack(com.tylermessick.shinobipath.invasion.InvasionReg.ALLIED_HEADBAND.get());
        if (d.allied) {
            out.add(new Services.Offer(new com.tylermessick.shinobipath.net.S2CNpcScreen.Row(icon, Component.translatable("allied.shinobipath.headband"),
                    Component.translatable("allied.shinobipath.headband.desc"), 100, Component.translatable("npc.shinobipath.buy"), d.ryo >= 100), sp -> {
                if (!Services.pay(sp, 100)) return;
                ItemStack h = new ItemStack(com.tylermessick.shinobipath.invasion.InvasionReg.ALLIED_HEADBAND.get());
                if (!sp.getInventory().add(h)) sp.drop(h, false);
            }));
            return out;
        }
        boolean ok = d.rank.tier() >= com.tylermessick.shinobipath.core.Rank.CHUNIN.tier();
        out.add(new Services.Offer(new com.tylermessick.shinobipath.net.S2CNpcScreen.Row(icon, Component.translatable("allied.shinobipath.join"),
                Component.translatable(ok ? "allied.shinobipath.join.desc" : "allied.shinobipath.join.rank"), 0, Component.translatable("allied.shinobipath.join.button"), ok), sp -> {
            ShinobiData sd = sp.getData(com.tylermessick.shinobipath.core.ModAttachments.SHINOBI);
            if (sd.allied || sd.rank.tier() < com.tylermessick.shinobipath.core.Rank.CHUNIN.tier()) return;
            sd.allied = true;
            ItemStack h = new ItemStack(com.tylermessick.shinobipath.invasion.InvasionReg.ALLIED_HEADBAND.get());
            if (!sp.getInventory().add(h)) sp.drop(h, false);
            sp.displayClientMessage(Component.translatable("allied.shinobipath.joined").withStyle(net.minecraft.ChatFormatting.GOLD, net.minecraft.ChatFormatting.BOLD), false);
            sp.level().playSound(null, sp.blockPosition(), net.minecraft.sounds.SoundEvents.PLAYER_LEVELUP, net.minecraft.sounds.SoundSource.PLAYERS, 0.6f, 0.9f);
            com.tylermessick.shinobipath.core.Chakra.sync(sp, true);
        }));
        return out;
    }

    /** 1.1: the other summoning contracts, each sold where its animal lives (Chunin and up, one contract at a time). */
    static List<Services.Offer> contract(ServerPlayer p, ShinobiData d, String animal) {
        List<Services.Offer> out = new java.util.ArrayList<>();
        if (!com.tylermessick.shinobipath.core.Versions.live("1.1") || d.rank.tier() < com.tylermessick.shinobipath.core.Rank.CHUNIN.tier() || animal.equals(d.contract)) return out;
        var item = switch (animal) {
            case "monkey" -> InvasionReg.MONKEY_CONTRACT.get();
            case "salamander" -> InvasionReg.SALAMANDER_CONTRACT.get();
            case "clam" -> InvasionReg.CLAM_CONTRACT.get();
            case "slug" -> InvasionReg.SLUG_CONTRACT.get();
            default -> InvasionReg.HAWK_CONTRACT.get();
        };
        int price = switch (animal) { case "salamander" -> 3500; case "hawk" -> 2500; default -> 3000; };
        out.add(Services.buy(item, 1, price, d));
        return out;
    }
}
