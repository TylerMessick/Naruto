package com.tylermessick.shinobipath.client.screen;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** Scroll-and-ink drawing helpers (GDD: UI follows a scroll-and-ink look): parchment panels and brush headers. */
public final class Parchment {
    private Parchment() {}

    public static final int INK = 0xFF2A1E12, INK_SOFT = 0xFF5A4630, RED = 0xFF9E2A1E, GOLD = 0xFFB0802A;

    /** A parchment panel with rolled ends (darker wooden rods top and bottom), a faint fibre texture and an ink border. */
    public static void panel(GuiGraphics g, int x0, int y0, int x1, int y1) {
        g.fill(x0 + 3, y0 + 3, x1 + 3, y1 + 3, 0x70000000);
        g.fill(x0, y0, x1, y1, 0xFFE9D9B4);
        for (int y = y0; y < y1; y += 2) {
            int n = (int) ((Mth.sin(y * 0.71f) + Mth.sin(y * 0.23f + 1.3f)) * 6);
            g.fill(x0, y, x1, y + 1, (0x10 + Math.abs(n)) << 24 | 0x8A6A3A);
        }
        // aged edges: the paper darkens toward its sides
        for (int i = 0; i < 6; i++) {
            int a = (6 - i) * 7 << 24 | 0x6A4A22;
            g.fill(x0 + i, y0, x0 + i + 1, y1, a);
            g.fill(x1 - i - 1, y0, x1 - i, y1, a);
        }
        // a thin double ink border with corner marks
        int in = 4;
        Ui.rim(g, x0 + in, y0 + in, x1 - x0 - in * 2, y1 - y0 - in * 2, 0x805A3A1E);
        for (int cx : new int[]{x0 + in, x1 - in - 3}) for (int cy : new int[]{y0 + in, y1 - in - 3}) g.fill(cx, cy, cx + 3, cy + 3, 0xC09E2A1E);
        g.fill(x0, y0, x1, y0 + 1, 0xFFB89868);
        g.fill(x0, y1 - 1, x1, y1, 0xFFB89868);
        rod(g, x0 - 4, y0 - 6, x1 + 4);
        rod(g, x0 - 4, y1, x1 + 4);
    }

    static void rod(GuiGraphics g, int x0, int y, int x1) {
        g.fill(x0, y, x1, y + 6, 0xFF5A3A1E);
        g.fill(x0, y + 1, x1, y + 2, 0xFF8A5E34);
        g.fill(x0 - 3, y - 1, x0 + 1, y + 7, 0xFF2A1A0C);
        g.fill(x1 - 1, y - 1, x1 + 3, y + 7, 0xFF2A1A0C);
    }

    /** A brush-stroke header: ink text over a red swash. */
    public static void header(GuiGraphics g, Font f, Component text, int x, int y) {
        header(g, f, text, x, y, 10000);
    }

    /** A brush-stroke header that never runs past {@code maxW}: the text shrinks to fit. Returns the swash width. */
    public static int header(GuiGraphics g, Font f, Component text, int x, int y, int maxW) {
        int tw = Ui.fitWidth(f, text, maxW - 12);
        int w = tw + 12;
        for (int i = 0; i < w; i++) {
            int j = (int) (Math.abs(Mth.sin(i * 0.5f) * 1.5f));
            g.fill(x + i, y - 1 + j, x + i + 1, y + 10 - j, 0xC09E2A1E);
        }
        Ui.fit(g, f, text, x + 6, y + 1, maxW - 12, 0xFFF6EAD0);
        return w;
    }

    public static void text(GuiGraphics g, Font f, Component t, int x, int y) {
        g.drawString(f, t, x, y, INK, false);
    }

    public static void soft(GuiGraphics g, Font f, Component t, int x, int y) {
        g.drawString(f, t, x, y, INK_SOFT, false);
    }

    public static boolean button(GuiGraphics g, Font f, Component t, int x, int y, int w, int mx, int my, boolean enabled) {
        boolean hover = enabled && mx >= x && mx < x + w && my >= y && my < y + 12;
        g.fill(x, y, x + w, y + 12, enabled ? (hover ? 0xFF9E2A1E : 0xFF6A4A2A) : 0xFFB0A080);
        g.drawCenteredString(f, t, x + w / 2, y + 2, enabled ? 0xFFF6EAD0 : 0xFF706048);
        return hover;
    }

    public static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
