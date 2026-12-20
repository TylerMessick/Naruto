package com.tylermessick.shinobipath.village;

import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.ShinobiData;
import com.tylermessick.shinobipath.gear.GearReg;
import com.tylermessick.shinobipath.invasion.InvasionReg;
import com.tylermessick.shinobipath.move.Mastery;
import com.tylermessick.shinobipath.net.S2CNpcScreen;
import com.tylermessick.shinobipath.net.S2CNpcScreen.Row;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * The read-only panels the Shinobi Card opens (GDD: Screens): the Village Panel (each Kage, the war on now, villages ranked
 * by war wins, who is online in each) and the Summon Contract panel (every contract, where it is found, and for yours the
 * bond and which summon sizes it has unlocked). Both reuse the villager panel; their rows have no button.
 */
public final class Panels {
    private Panels() {}

    public static void open(ServerPlayer p, String which) {
        if (which.equals("summons")) summons(p);
        else village(p);
    }

    static void send(ServerPlayer p, String key, Component header, List<Row> rows) {
        PacketDistributor.sendToPlayer(p, new S2CNpcScreen(p.getId(), "panel", Component.translatable("panel.shinobipath." + key), header, rows));
    }

    static Row info(ItemStack icon, Component name, Component detail) {
        return new Row(icon, name, detail, 0, Component.empty(), false);
    }

    static void village(ServerPlayer p) {
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        VillageWars w = VillageWars.get(p.server);
        Component war = w.active()
                ? Component.translatable("panel.shinobipath.war_on", vname(w.a()), w.scoreA(), w.scoreB(), vname(w.b()), Math.max(0, (w.endsAt() - p.server.overworld().getGameTime()) / 1200))
                : Component.translatable("panel.shinobipath.war_none");
        Component mine = d.village.isEmpty() ? Component.translatable("screen.shinobipath.no_village") : vname(d.village);
        Component header = Component.translatable("panel.shinobipath.village_header", mine).append(Component.literal("  ")).append(war);
        List<String> order = new ArrayList<>(VillageWars.VILLAGES);
        order.sort(Comparator.comparingInt((String v) -> -w.wins(v)).thenComparing(v -> -online(p, v).size()));
        List<Row> rows = new ArrayList<>();
        int place = 1;
        for (String v : order) {
            UUID k = KageSeats.holder(p.server, v);
            Component kage = k == null ? Component.translatable("panel.shinobipath.kage_vacant") : Component.literal(KageSeats.holderName(p.server, v));
            List<String> on = online(p, v);
            MutableComponent detail = Component.translatable("panel.shinobipath.village_detail", w.wins(v), on.size(),
                    on.isEmpty() ? "-" : String.join(", ", on.subList(0, Math.min(4, on.size()))));
            if (VillageWars.square(p.server, v) == null) detail = Component.translatable("panel.shinobipath.not_built");
            rows.add(info(new ItemStack(GearReg.headband(v).get()), Component.literal(place++ + ". ").append(vname(v)).append(Component.literal(" - "))
                    .append(Component.translatable("kage.shinobipath.title." + v)).append(Component.literal(": ")).append(kage), detail));
        }
        send(p, "village", header, rows);
    }

    static List<String> online(ServerPlayer p, String v) {
        List<String> out = new ArrayList<>();
        for (ServerPlayer o : p.server.getPlayerList().getPlayers())
            if (v.equals(o.getData(ModAttachments.SHINOBI).village)) out.add(o.getGameProfile().getName());
        return out;
    }

    static Component vname(String v) { return Component.translatable("village.shinobipath." + v); }

    static final List<String> ANIMALS = List.of("toad", "snake", "slug", "ninken", "monkey", "salamander", "clam", "hawk");

    static ItemLike contractItem(String a) {
        return switch (a) {
            case "snake" -> InvasionReg.SNAKE_CONTRACT.get();
            case "slug" -> InvasionReg.SLUG_CONTRACT.get();
            case "ninken" -> InvasionReg.NINKEN_CONTRACT.get();
            case "monkey" -> InvasionReg.MONKEY_CONTRACT.get();
            case "salamander" -> InvasionReg.SALAMANDER_CONTRACT.get();
            case "clam" -> InvasionReg.CLAM_CONTRACT.get();
            case "hawk" -> InvasionReg.HAWK_CONTRACT.get();
            default -> InvasionReg.TOAD_CONTRACT.get();
        };
    }

    static void summons(ServerPlayer p) {
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        int tier = Mastery.tier(d, "summoning");
        Component tierName = Component.translatable("mastery.shinobipath." + List.of("novice", "practiced", "adept", "expert", "master").get(Math.max(0, Math.min(4, tier))));
        Component header = d.contract.isEmpty() ? Component.translatable("panel.shinobipath.summons_none")
                : Component.translatable("panel.shinobipath.summons_header", Component.translatable("contract.shinobipath." + d.contract), tierName);
        List<Row> rows = new ArrayList<>();
        for (String a : ANIMALS) {
            boolean mine = a.equals(d.contract);
            Component name = Component.translatable("contract_title.shinobipath." + a).copy()
                    .append(mine ? Component.translatable("panel.shinobipath.signed") : Component.empty());
            Component detail;
            if (!mine) detail = Component.translatable("panel.shinobipath.where." + a);
            else if (a.equals("ninken")) detail = Component.translatable(tier >= 4 ? "panel.shinobipath.sizes_ninken_5" : "panel.shinobipath.sizes_ninken_3");
            else detail = Component.translatable(tier >= 2 ? "panel.shinobipath.sizes_all" : "panel.shinobipath.sizes_small");
            rows.add(info(new ItemStack(contractItem(a)), name, detail));
        }
        send(p, "summons", header, rows);
    }
}
