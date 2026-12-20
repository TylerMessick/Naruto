package com.tylermessick.shinobipath.client.hud;

import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.Rank;
import com.tylermessick.shinobipath.core.ShinobiData;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.network.chat.Component;

/**
 * Top-left HUD (GDD: Mode indicators and Rank badge): rank, level and XP bar; under it, active states (Charging,
 * Chakra Exhaustion with its timer, unspent stat points). Shown in Ninja Mode and whenever a state is active.
 */
public final class RankBadge implements LayeredDraw.Layer {
    @Override
    public void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.level == null || mc.getDebugOverlay().showDebugScreen()) return;
        ShinobiData d = mc.player.getData(ModAttachments.SHINOBI);
        long now = mc.level.getGameTime();
        var modes = com.tylermessick.shinobipath.client.cast.CastClient.activeToggles();
        boolean states = d.charging || d.exhausted(now) || d.statPoints > 0 || !modes.isEmpty();
        if (!d.ninjaMode && !states) return;
        int x = 4, y = 4;
        Component rank = Component.translatable(d.rank.langKey());
        int w = Math.max(82, mc.font.width(rank) + 34);
        g.fill(x, y, x + w, y + 22, 0xB01A140C);
        g.fill(x, y, x + 2, y + 22, 0xFF000000 | d.rank.color);
        g.drawString(mc.font, rank, x + 6, y + 3, 0xFFF2E6C8, true);
        String lv = "LV " + d.level;
        g.drawString(mc.font, lv, x + w - 4 - mc.font.width(lv), y + 3, 0xFFFFD34A, true);
        long need = d.rank.xpToNext(Math.min(d.level, Rank.MAX_LEVEL - 1));
        float frac = d.level >= Rank.MAX_LEVEL ? 1f : Math.min(1f, d.xp / (float) need);
        g.fill(x + 6, y + 15, x + w - 4, y + 18, 0xFF2A2014);
        g.fill(x + 6, y + 15, x + 6 + Math.round((w - 10) * frac), y + 18, d.level >= Rank.MAX_LEVEL ? 0xFFFF8A3A : 0xFF6FD06A);
        y += 26;
        if (d.charging) {
            g.drawString(mc.font, Component.translatable("shinobipath.hud.charging"), x + 2, y, 0xFF8FD0FF, true);
            y += 10;
        }
        if (d.exhausted(now)) {
            int s = (int) Math.ceil((d.exhaustedUntil - now) / 20f);
            g.drawString(mc.font, Component.translatable("shinobipath.hud.exhausted", s), x + 2, y, 0xFFFF6A5A, true);
            y += 10;
        }
        if (d.statPoints > 0) {
            g.drawString(mc.font, Component.translatable("shinobipath.hud.stat_points", d.statPoints), x + 2, y, 0xFFFFD34A, true);
            y += 10;
        }
        // active modes (Sage Mode, cloaks, gates, eyes...), each with how long it has been on
        for (var m : modes.entrySet()) {
            int sec = (int) Math.max(0, (now - m.getValue()) / 20);
            Component name = Component.translatable("jutsu.shinobipath." + m.getKey());
            g.fill(x, y - 1, x + 2, y + 8, 0xFFFFB040);
            g.drawString(mc.font, name, x + 5, y, 0xFFFFE0A0, true);
            String t = String.format("%d:%02d", sec / 60, sec % 60);
            g.drawString(mc.font, t, x + 9 + mc.font.width(name), y, 0xFFB0A890, true);
            y += 10;
        }
        // tailed beast bond: three square pips
        if (!d.bijuu.isEmpty() && d.ninjaMode) {
            Component bn = Component.translatable("shinobipath.hud.bond", Component.translatable("entity.shinobipath." + d.bijuu));
            g.drawString(mc.font, bn, x + 2, y, 0xFFFF9A5A, true);
            int px = x + 6 + mc.font.width(bn);
            for (int i = 0; i < 3; i++) {
                g.fill(px + i * 9, y, px + i * 9 + 7, y + 7, 0xFF2A2014);
                if (i < d.bijuuBond) g.fill(px + i * 9 + 1, y + 1, px + i * 9 + 6, y + 6, 0xFFFF7A2A);
            }
        }
    }
}
