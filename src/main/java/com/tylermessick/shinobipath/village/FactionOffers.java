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
}
