package com.tylermessick.shinobipath.client.hud;

import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.ShinobiData;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.network.chat.Component;

/**
 * Mangekyo eyesight and Sage natural energy on screen. Low eyesight darkens the edges of the view in blocky steps; a
 * trained sage gets a small green-gold natural energy bar above the chakra bar that turns red past 100.
 */
public final class EyesAndNature implements LayeredDraw.Layer {
    @Override
    public void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.player.isSpectator()) return;
        ShinobiData d = mc.player.getData(ModAttachments.SHINOBI);
        int w = g.guiWidth(), h = g.guiHeight();
        // worn Mangekyo eyes show as a small red bar instead of darkening the view (eye powers never touch the POV)
        if (!d.mangekyo.isEmpty() && d.eyesight < 100) {
            int x0 = w / 2 - 91, y = h - 59 - 12, bw = 81;
            g.fill(x0 - 1, y - 1, x0 + bw + 1, y + 4, 0xC0101010);
            g.fill(x0, y, x0 + (int) (bw * d.eyesight / 100f), y + 3, d.eyesight < 25 ? 0xFFE03020 : 0xFFB01818);
        }
        if (false) {
            float k = (50 - d.eyesight) / 50f;
            int steps = 6;
            for (int i = 0; i < steps; i++) {
                int inset = (int) (i * 10 * (0.5f + k));
                int a = (int) (k * 140 * (1 - i / (float) steps));
                int col = (a << 24) | 0x080404;
                g.fill(0, 0, w, inset + 6, col);
                g.fill(0, h - inset - 6, w, h, col);
                g.fill(0, 0, inset + 6, h, col);
                g.fill(w - inset - 6, 0, w, h, col);
            }
        }
        if (!d.sage.isEmpty()) {
            int x0 = w / 2 + 10, y = h - 59 - 12, bw = 81;
            float f = Math.min(1.15f, d.nature / 100f);
            g.fill(x0 - 1, y - 1, x0 + bw + 1, y + 4, 0xC0101810);
            int fillW = (int) (bw * Math.min(1f, f));
            for (int x = 0; x < fillW; x++) g.fill(x0 + x, y, x0 + x + 1, y + 3, (x / 3) % 2 == 0 ? 0xFF9AE07A : 0xFFF0D060);
            if (f > 1f) g.fill(x0, y, x0 + bw, y + 3, 0x90E04030);
            g.drawString(mc.font, Component.literal(Math.round(d.nature) + ""), x0 + bw + 3, y - 3, f > 1f ? 0xFFE04030 : 0xFFB8E0A0, true);
        }
    }
}
