package com.tylermessick.shinobipath.client.hud;

import com.tylermessick.shinobipath.squad.SquadSync;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.List;

/**
 * Squadmates, top left: a blocky name plate per member with a red health bar, a thin blue chakra bar and how far away
 * they are. Hidden when you're not in a squad.
 */
public final class SquadHud implements LayeredDraw.Layer {
    public static volatile List<SquadSync.Mate> MATES = List.of();

    public static void set(SquadSync s) { MATES = s.mates(); }

    @Override
    public void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        List<SquadSync.Mate> mates = MATES;
        if (mates.isEmpty() || mc.player == null || mc.options.hideGui || mc.getDebugOverlay().showDebugScreen()) return;
        int x = 4, y = 4 + com.tylermessick.shinobipath.client.guide.NextGoal.height;
        g.drawString(mc.font, Component.translatable("squad.shinobipath.hud"), x, y, 0xFFD28C2C, true);
        y += 11;
        for (SquadSync.Mate m : mates) {
            boolean away = m.dist() == -2;
            int w = 92;
            g.fill(x, y, x + w, y + 22, 0xAA1A120C);
            g.fill(x, y, x + w, y + 1, 0xFF5A3A1E);
            g.fill(x, y + 21, x + w, y + 22, 0xFF5A3A1E);
            g.fill(x, y, x + 1, y + 22, 0xFF5A3A1E);
            g.fill(x + w - 1, y, x + w, y + 22, 0xFF5A3A1E);
            String dist = away ? "away" : m.dist() == -1 ? "far" : m.dist() + "m";
            g.drawString(mc.font, m.name(), x + 3, y + 3, away ? 0xFF8A8A8A : 0xFFF2ECE0, false);
            g.drawString(mc.font, dist, x + w - 3 - mc.font.width(dist), y + 3, 0xFFB0A890, false);
            if (!away) {
                float hp = Mth.clamp(m.hp() / Math.max(1f, m.maxHp()), 0f, 1f);
                g.fill(x + 3, y + 13, x + w - 3, y + 17, 0xFF3A0A0A);
                g.fill(x + 3, y + 13, x + 3 + Math.round((w - 6) * hp), y + 17, hp < 0.3f ? 0xFFFF3A2A : 0xFFD0242A);
                g.fill(x + 3, y + 18, x + w - 3, y + 20, 0xFF0E2A4E);
                g.fill(x + 3, y + 18, x + 3 + Math.round((w - 6) * Mth.clamp(m.chakra(), 0f, 1f)), y + 20, 0xFF2F8CFF);
            }
            y += 25;
        }
    }
}
