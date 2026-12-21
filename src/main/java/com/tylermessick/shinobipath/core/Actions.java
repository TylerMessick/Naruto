package com.tylermessick.shinobipath.core;

import com.tylermessick.shinobipath.data.JutsuDef;
import com.tylermessick.shinobipath.data.SpRegistries;
import com.tylermessick.shinobipath.move.Fx;
import com.tylermessick.shinobipath.move.Jutsus;
import com.tylermessick.shinobipath.move.Mobility;
import com.tylermessick.shinobipath.net.C2SAction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

/** Server side of C2S_Action: everything a player does that is not a jutsu cast. */
public final class Actions {
    private Actions() {}

    public static void handle(ServerPlayer p, C2SAction a) {
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        long now = p.level().getGameTime();
        switch (a.action()) {
            case "ninja_mode" -> { d.ninjaMode = a.num() != 0; if (d.ninjaMode) com.tylermessick.shinobipath.guide.Guide.hint(p, "casting"); }
            case "charge" -> {
                boolean want = a.num() != 0 && p.onGround();
                d.charging = want && !com.tylermessick.shinobipath.move.CastPipeline.busy(p);
            }
            case "dash" -> Mobility.dash(p, d, new Vec3(a.x(), a.y(), a.z()));
            case "leap" -> Mobility.leap(p, d);
            case "substitute" -> Mobility.primeSubstitution(p, d);
            case "tree_walk" -> Mobility.setWallWalking(p, a.num() != 0);
            case "water_walk" -> Mobility.setWaterWalking(p, a.num() != 0);
            case "perk" -> Perks.pick(p, a.arg());
            case "perk_reset" -> Perks.reset(p);
            case "spend_stat" -> {
                Stat s = Stat.byName(a.arg());
                if (s != null) Progression.spend(p, s, Math.max(1, a.num()));
            }
            case "set_slot" -> setSlot(p, d, a.arg(), a.num());
            case "clear_slot" -> {
                if (a.num() >= 0 && a.num() < ShinobiData.MAX_SLOTS) d.loadout()[a.num()] = "";
            }
            case "preset" -> {
                int to = Math.floorMod(a.num(), ShinobiData.PRESETS);
                if (to == d.preset) break;
                if (d.inCombat(now) && d.presetSwapReady > now) {
                    p.displayClientMessage(Component.translatable("shinobipath.preset.cooldown"), true);
                    break;
                }
                d.preset = to;
                if (d.inCombat(now)) d.presetSwapReady = now + 200;
            }
            case "choose_element" -> chooseElement(p, d, Element.byName(a.arg()));
            case "style" -> {
                if (d.styles.contains(a.arg())) d.style = a.arg();
            }
            case "respec" -> respec(p, d);
            case "npc" -> com.tylermessick.shinobipath.village.Services.act(p, a.num(), (int) a.x());
            case "panel" -> com.tylermessick.shinobipath.village.Panels.open(p, a.arg());
            case "mind_move" -> com.tylermessick.shinobipath.move.jutsu.MindExec.input(p, a.x(), a.y(), a.z(), a.num());
            default -> {}
        }
        Chakra.sync(p, true);
    }

    static void setSlot(ServerPlayer p, ShinobiData d, String id, int slot) {
        if (slot < 0 || slot >= d.slots()) return;
        Optional<JutsuDef> j = SpRegistries.jutsu(p.registryAccess(), id);
        if (j.isEmpty() || !Jutsus.knows(p.registryAccess(), d, j.get())) return;
        String[] lo = d.loadout();
        for (int i = 0; i < lo.length; i++) if (id.equals(lo[i])) lo[i] = "";
        lo[slot] = id;
    }

    /** Picks the next element, up to the rank's element slots (Genin 1, Chunin 2, Jonin 3, Sannin 4, Kage 5). */
    public static boolean chooseElement(ServerPlayer p, ShinobiData d, Element e) {
        if (!e.isBase() || d.elements.contains(e) || d.elements.size() >= d.elementSlots()) return false;
        d.elements.add(e);
        if (d.affinity == Element.NONE) d.affinity = e;
        p.displayClientMessage(Component.translatable("shinobipath.element.chosen", Component.translatable(e.langKey())), false);
        Chakra.sync(p, true);
        return true;
    }

    /** Memory Scroll respec: once per rank, refunds every stat point. */
    public static boolean respec(ServerPlayer p, ShinobiData d) {
        if (d.respecUsed) return false;
        int total = 0;
        for (Stat s : Stat.values()) {
            total += d.stat(s);
            d.stats.put(s, 0);
        }
        d.statPoints += total;
        d.respecUsed = true;
        return true;
    }

    /** Teaches a jutsu (scroll, sensei, command). Returns the block reason, or null when learned. */
    public static String learn(ServerPlayer p, String id, boolean force) {
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        Optional<JutsuDef> j = SpRegistries.jutsu(p.registryAccess(), id);
        if (j.isEmpty()) return "unknown";
        if (!force) {
            String b = Jutsus.learnBlock(p.registryAccess(), d, j.get());
            if (b != null) return b;
        }
        if (d.learned.add(id)) {
            String[] lo = d.loadout();
            for (int i = 0; i < d.slots(); i++) {
                if (lo[i].isEmpty()) {
                    lo[i] = id;
                    break;
                }
            }
            p.displayClientMessage(Component.translatable("shinobipath.learned", Component.translatable(j.get().langKey())), false);
            com.tylermessick.shinobipath.guide.Guide.hint(p, "loadout");
        }
        Chakra.sync(p, true);
        return null;
    }

    static Vec3 unit(Vec3 v) {
        return v.lengthSqr() < 1e-6 ? Vec3.ZERO : v.normalize();
    }

    static void unused() {
        Fx.flat(Vec3.ZERO);
    }
}
