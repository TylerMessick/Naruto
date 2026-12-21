package com.tylermessick.shinobipath.client.guide;

import com.tylermessick.shinobipath.config.ShinobiConfig;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.Rank;
import com.tylermessick.shinobipath.core.ShinobiData;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;

/**
 * "Next:" — one line at the top left that always says the single most useful thing to do now, worked out from where
 * the player is (rank, level, missions, stat points, element, a beast waiting to bond...). Off in the client config.
 */
public final class NextGoal implements LayeredDraw.Layer {
    /** Height the line takes, so the squad HUD can sit under it. */
    public static int height;

    /** The goal as display text, or null when there's nothing to suggest. */
    public static String goal(ShinobiData d) {
        if (d.testMode) return GuideText.of("goal.shinobipath.test");
        if (!d.hints.contains("casting")) return GuideText.of("goal.shinobipath.ninja_mode");
        if (d.statPoints > 0 && d.rank != Rank.ACADEMY) return GuideText.of("goal.shinobipath.stats", d.statPoints);
        if (d.elements.size() < d.elementSlots()) return GuideText.of("goal.shinobipath.element");
        if (com.tylermessick.shinobipath.core.Perks.jutsuPoints(d) > 0 && jutsuReady(d)) return GuideText.of("goal.shinobipath.perk_jutsu", com.tylermessick.shinobipath.core.Perks.jutsuPoints(d));
        if (com.tylermessick.shinobipath.core.Perks.points(d) >= 3) return GuideText.of("goal.shinobipath.perk", com.tylermessick.shinobipath.core.Perks.points(d));
        if (!d.bijuu.isEmpty() && d.bijuuBond == 0 && !d.learned.contains("meditate")) return GuideText.of("goal.shinobipath.meditate");
        if (!d.contract.isEmpty() && !d.learned.contains("summoning") && d.rank.tier() >= Rank.CHUNIN.tier()) return GuideText.of("goal.shinobipath.summoning");
        if (d.rank == Rank.KAGE) return GuideText.of("goal.shinobipath.kage");
        if (d.level < d.rank.examLevel()) return GuideText.of("goal.shinobipath.level", d.level, d.rank.examLevel());
        if (d.rank == Rank.ACADEMY) return GuideText.of("goal.shinobipath.exam_genin");
        if (d.rank == Rank.GENIN) return GuideText.of("goal.shinobipath.exam_chunin");
        int need = switch (d.rank) { case CHUNIN -> 15; case JONIN -> 20; case ANBU, SANNIN -> 30; default -> 50; };
        if (d.rank == Rank.SANNIN) need = 50;
        if (d.missionsDone < need) return GuideText.of("goal.shinobipath.missions", d.missionsDone, need);
        if (!d.hints.contains("waves_done")) return GuideText.of("goal.shinobipath.waves");
        return GuideText.of("goal.shinobipath.exam_next");
    }

    private static long readyKey = Long.MIN_VALUE;
    private static boolean readyVal;

    /** Whether any gold jutsu node can be taken now (cached until level, perks, jutsu or elements change). */
    private static boolean jutsuReady(ShinobiData d) {
        var mc = Minecraft.getInstance();
        if (mc.level == null) return false;
        long key = d.level * 1_000_003L + d.perks.size() * 1009L + d.learned.size() * 31L + d.elements.size() + (d.sage.isEmpty() ? 0 : 7);
        if (key == readyKey) return readyVal;
        readyKey = key;
        readyVal = false;
        var access = mc.level.registryAccess();
        for (var t : com.tylermessick.shinobipath.core.Perks.TREES) for (var j : com.tylermessick.shinobipath.core.Perks.jutsuNodes(access, t.id())) {
            var def = com.tylermessick.shinobipath.data.SpRegistries.jutsu(access, j.jutsu());
            if (def.isPresent() && com.tylermessick.shinobipath.core.Perks.jutsuBlock(access, d, def.get()) == null) { readyVal = true; return true; }
        }
        return false;
    }

    @Override
    public void render(GuiGraphics g, DeltaTracker delta) {
        height = 0;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || !ShinobiConfig.showGoal() || mc.getDebugOverlay().showDebugScreen()) return;
        String goal = goal(mc.player.getData(ModAttachments.SHINOBI));
        if (goal == null) return;
        String head = GuideText.of("goal.shinobipath.head");
        int w = mc.font.width(head) + 4 + mc.font.width(goal);
        g.fill(2, 2, 8 + Math.min(w, g.guiWidth() / 2), 15, 0x80140C06);
        g.drawString(mc.font, head, 5, 5, 0xFFE8B04A, true);
        com.tylermessick.shinobipath.client.screen.Ui.fit(g, mc.font, net.minecraft.network.chat.Component.literal(goal), 5 + mc.font.width(head) + 4, 5,
                g.guiWidth() / 2 - mc.font.width(head) - 4, 0xFFF2ECE0);
        height = 16;
    }
}
