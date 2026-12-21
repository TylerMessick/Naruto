package com.tylermessick.shinobipath.client.guide;

import com.tylermessick.shinobipath.client.screen.Parchment;
import com.tylermessick.shinobipath.config.ShinobiConfig;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

import java.util.ArrayDeque;
import java.util.List;

/**
 * Guide pop-ups: a small parchment card that slides in at the top right with a title, two or three lines saying exactly
 * what to press or where to go, and "[H] Handbook" underneath. One at a time, about ten seconds each.
 */
public final class HintToast implements LayeredDraw.Layer {
    static final ArrayDeque<String> QUEUE = new ArrayDeque<>();
    static String current;
    static long shownAt;
    static final int LIFE = 20 * 11, W = 190;
    /** The last hint shown, so the Handbook opens on it. */
    public static String last;

    public static void push(String id) {
        if (!ShinobiConfig.showHints() || id.equals(current) || QUEUE.contains(id)) return;
        QUEUE.add(id);
    }

    @Override
    public void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        long now = mc.level == null ? 0 : mc.level.getGameTime();
        if (current == null || now - shownAt > LIFE || now < shownAt) {
            current = QUEUE.poll();
            shownAt = now;
            if (current == null) return;
            last = current;
            mc.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.2f, 0.8f));
        }
        float age = now - shownAt + delta.getGameTimeDeltaPartialTick(true);
        float in = Mth.clamp(age / 6f, 0f, 1f), out = Mth.clamp((LIFE - age) / 8f, 0f, 1f);
        float slide = (1f - in * out);
        Font f = mc.font;
        List<FormattedCharSequence> lines = f.split(Component.literal(GuideText.of("guide.shinobipath." + current + ".short")), W - 14);
        int h = 26 + lines.size() * 10 + 10;
        int x = g.guiWidth() - W - 8 + Math.round(slide * (W + 14)), y = 12;
        Parchment.panel(g, x, y, x + W, y + h);
        Parchment.header(g, f, Component.literal(GuideText.of("guide.shinobipath." + current + ".title")), x + 7, y + 6);
        int ly = y + 20;
        for (FormattedCharSequence l : lines) { g.drawString(f, l, x + 7, ly, Parchment.INK, false); ly += 10; }
        g.drawString(f, Component.literal(GuideText.of("guide.shinobipath.toast_more")), x + 7, ly + 2, Parchment.INK_SOFT, false);
    }
}
