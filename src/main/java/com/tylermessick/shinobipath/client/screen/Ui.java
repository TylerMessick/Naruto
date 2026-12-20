package com.tylermessick.shinobipath.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.data.JutsuDef;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

import java.util.List;

/**
 * Menu toolkit (1.2.0). Two rules every screen follows through these helpers:
 * <ul>
 * <li>Text always fits. {@link #fit} shrinks one line into its width; {@link #fitBox} wraps and shrinks a text into
 * a box. Nothing is drawn past the edge it was given, at any GUI scale or window size.</li>
 * <li>Jutsu are shown, not just named. {@link #art} draws a jutsu's 32x32 painting in a frame of its element colour.</li>
 * </ul>
 */
public final class Ui {
    private Ui() {}

    /** Smallest text scale used before a text is cut with an ellipsis. */
    public static final float MIN = 0.5f;
    private static final float[] STEPS = {1f, 0.9f, 0.8f, 0.7f, 0.6f, MIN};

    public static ResourceLocation artTex(String id) {
        return ShinobiPath.id("textures/gui/jutsu_art/" + id + ".png");
    }

    // ---------------------------------------------------------------- text that fits

    /** One line, left-aligned, shrunk to fit {@code maxW}; at the smallest size it is cut with an ellipsis. */
    public static void fit(GuiGraphics g, Font f, Component t, int x, int y, int maxW, int color) {
        line(g, f, t, x, y, maxW, color, 0);
    }

    /** One line centred on {@code cx}, shrunk to fit {@code maxW}. */
    public static void fitCentered(GuiGraphics g, Font f, Component t, int cx, int y, int maxW, int color) {
        line(g, f, t, cx, y, maxW, color, 1);
    }

    /** One line ending at {@code xRight}, shrunk to fit {@code maxW}. */
    public static void fitRight(GuiGraphics g, Font f, Component t, int xRight, int y, int maxW, int color) {
        line(g, f, t, xRight, y, maxW, color, 2);
    }

    /** The width {@link #fit} will really use for a text in {@code maxW}. */
    public static int fitWidth(Font f, Component t, int maxW) {
        return Math.min(f.width(t), Math.max(0, maxW));
    }

    private static void line(GuiGraphics g, Font f, Component t, int x, int y, int maxW, int color, int align) {
        if (maxW <= 0) return;
        int w = f.width(t);
        float s = 1f;
        FormattedCharSequence seq = t.getVisualOrderText();
        if (w > maxW) {
            s = Math.max(MIN, maxW / (float) w);
            if (w * s > maxW + 0.5f) {
                // still too long at the smallest size: cut it there, with an ellipsis
                int room = (int) (maxW / s) - f.width("...");
                FormattedText cut = FormattedText.composite(f.substrByWidth(t, Math.max(0, room)), FormattedText.of("..."));
                seq = net.minecraft.locale.Language.getInstance().getVisualOrder(cut);
            }
            w = f.width(seq);
        }
        float dw = w * s;
        float dx = align == 1 ? x - dw / 2f : align == 2 ? x - dw : x;
        if (s == 1f) {
            g.drawString(f, seq, Math.round(dx), y, color, false);
            return;
        }
        g.pose().pushPose();
        g.pose().translate(dx, y + (f.lineHeight - 1) * (1 - s) / 2f, 0);
        g.pose().scale(s, s, 1);
        g.drawString(f, seq, 0, 0, color, false);
        g.pose().popPose();
    }

    /**
     * A text wrapped into a box: tries full size first, then smaller steps, until every line fits inside
     * {@code maxW} x {@code maxH}. Returns the height used. Only at the smallest size are extra lines dropped
     * (the last kept line then ends with an ellipsis).
     */
    public static int fitBox(GuiGraphics g, Font f, FormattedText t, int x, int y, int maxW, int maxH, int color) {
        if (maxW <= 0 || maxH <= 0) return 0;
        int lh = f.lineHeight + 1;
        for (float s : STEPS) {
            List<FormattedCharSequence> lines = f.split(t, Math.max(8, (int) (maxW / s)));
            boolean last = s == MIN;
            int room = Math.max(1, (int) ((maxH + 1) / (lh * s)));
            if (lines.size() > room && !last) continue;
            int n = Math.min(lines.size(), room);
            g.pose().pushPose();
            g.pose().translate(x, y, 0);
            g.pose().scale(s, s, 1);
            for (int i = 0; i < n; i++) {
                FormattedCharSequence l = lines.get(i);
                if (i == n - 1 && lines.size() > n) {
                    g.drawString(f, l, 0, i * lh, color, false);
                    g.drawString(f, "...", Math.min(f.width(l), (int) (maxW / s) - f.width("...")), i * lh, color, false);
                } else g.drawString(f, l, 0, i * lh, color, false);
            }
            g.pose().popPose();
            return (int) Math.ceil(n * lh * s);
        }
        return 0;
    }

    // ---------------------------------------------------------------- jutsu visuals

    /** The colour a jutsu is framed in: its element, or its family's colour for everything that has no element. */
    public static int tint(JutsuDef j) {
        if (j == null) return 0x6A5A40;
        return switch (j.category()) {
            case "rare" -> 0xB04AFF;
            case "taijutsu" -> 0x4CAF3C;
            case "medical" -> 0x3FD47A;
            case "genjutsu" -> 0xC04A9A;
            case "bijuu" -> 0xE8661A;
            case "mangekyo" -> 0xC8141E;
            case "sage" -> 0xE8A030;
            default -> j.element().mid;
        };
    }

    /**
     * A jutsu's painting in a framed tile {@code size} px across: a dark well, a soft glow of {@code rgb} that
     * breathes with {@code t} (GUI ticks) when {@code lit}, the art, and a rim.
     */
    public static void art(GuiGraphics g, String id, int x, int y, int size, int rgb, boolean lit, float t) {
        g.fill(x, y, x + size, y + size, 0xFF000000 | mul(rgb, 0.55f));
        g.fill(x + 1, y + 1, x + size - 1, y + size - 1, 0xFF14110D);
        // glow: a few nested squares, strongest in the middle
        float pulse = lit ? 0.75f + 0.25f * Mth.sin(t * 0.18f) : 0.55f;
        int steps = Math.max(2, size / 8);
        for (int i = 0; i < steps; i++) {
            int in = 1 + i * (size / 2 - 2) / steps;
            int a = (int) (pulse * 34);
            g.fill(x + in, y + in, x + size - in, y + size - in, (a << 24) | (rgb & 0xFFFFFF));
        }
        int pad = Math.max(1, size / 12), s = size - pad * 2;
        RenderSystem.enableBlend();
        g.blit(artTex(id), x + pad, y + pad, s, s, 0f, 0f, 32, 32, 32, 32);
        if (lit) rim(g, x, y, size, size, 0xFF000000 | lighten(rgb, 0.45f));
    }

    public static void rim(GuiGraphics g, int x, int y, int w, int h, int argb) {
        g.fill(x, y, x + w, y + 1, argb);
        g.fill(x, y + h - 1, x + w, y + h, argb);
        g.fill(x, y + 1, x + 1, y + h - 1, argb);
        g.fill(x + w - 1, y + 1, x + w, y + h - 1, argb);
    }

    /** An inset section box on the parchment. */
    public static void well(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, 0x26503818);
        rim(g, x, y, w, h, 0x70785832);
    }

    /** A value bar: dark track, coloured fill for {@code frac} 0..1. */
    public static void bar(GuiGraphics g, int x, int y, int w, int h, float frac, int rgb) {
        g.fill(x, y, x + w, y + h, 0xFF3B2E1C);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFF1A1510);
        int fw = Math.round((w - 2) * Mth.clamp(frac, 0f, 1f));
        if (fw > 0) {
            g.fill(x + 1, y + 1, x + 1 + fw, y + h - 1, 0xFF000000 | rgb);
            g.fill(x + 1, y + 1, x + 1 + fw, y + 2, 0xFF000000 | lighten(rgb, 0.35f));
        }
    }

    public static int mul(int rgb, float k) {
        int r = (int) (((rgb >> 16) & 255) * k), gg = (int) (((rgb >> 8) & 255) * k), b = (int) ((rgb & 255) * k);
        return (r << 16) | (gg << 8) | b;
    }

    public static int lighten(int rgb, float k) {
        int r = (rgb >> 16) & 255, gg = (rgb >> 8) & 255, b = rgb & 255;
        r += (int) ((255 - r) * k); gg += (int) ((255 - gg) * k); b += (int) ((255 - b) * k);
        return (r << 16) | (gg << 8) | b;
    }

    /** A button that sizes its text to fit: returns whether the mouse is on it. */
    public static boolean button(GuiGraphics g, Font f, Component t, int x, int y, int w, int h, double mx, double my, boolean enabled, boolean on) {
        boolean hover = enabled && Parchment.in(mx, my, x, y, w, h);
        int body = !enabled ? 0xFFB0A080 : on ? 0xFF9E2A1E : hover ? 0xFF8A6A3A : 0xFF6A4A2A;
        g.fill(x, y, x + w, y + h, body);
        g.fill(x, y, x + w, y + 1, enabled ? 0x40FFFFFF : 0x20FFFFFF);
        g.fill(x, y + h - 1, x + w, y + h, 0x50000000);
        fitCentered(g, f, t, x + w / 2, y + (h - f.lineHeight + 1) / 2, w - 4, enabled ? 0xFFF6EAD0 : 0xFF706048);
        return hover;
    }
}
