package com.tylermessick.shinobipath.client.hud;

import com.tylermessick.shinobipath.net.S2CBanner;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;

/**
 * Centre-screen banner: the rare ability roll ("the rarity banner drops"), promotions, mastery tiers, exam results.
 * A brush-stroke band slides in, holds, then fades. The roll banner also flashes the screen edge in the ability colour.
 */
public final class Banner implements LayeredDraw.Layer {
    private static S2CBanner current;
    private static long start;
    public static final int LIFE = 90;

    public static void show(S2CBanner b) {
        Minecraft mc = Minecraft.getInstance();
        current = b;
        start = mc.level == null ? 0 : mc.level.getGameTime();
        if ("boss".equals(b.kind())) return; // the boss's horn plays in the world
        var snd = "rare".equals(b.kind()) ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.PLAYER_LEVELUP;
        mc.getSoundManager().play(SimpleSoundInstance.forUI(snd, 1f, 0.7f));
    }

    public static S2CBanner current() {
        return current;
    }

    @Override
    public void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (current == null || mc.level == null) return;
        float el = mc.level.getGameTime() - start + delta.getGameTimeDeltaPartialTick(true);
        if (el > LIFE) {
            current = null;
            return;
        }
        float in = Mth.clamp(el / 8f, 0, 1), out = Mth.clamp((LIFE - el) / 15f, 0, 1);
        float a = Math.min(in, out);
        int w = g.guiWidth(), h = g.guiHeight();
        int cy = h / 3;
        int band = Math.round(w * 0.8f * easeOut(in));
        int col = current.color() & 0xFFFFFF;
        g.fill(w / 2 - band / 2, cy - 18, w / 2 + band / 2, cy + 22, argb(a * 0.78f, 0x0E0A06));
        // brush edges: ragged top and bottom strokes in the accent colour
        for (int x = w / 2 - band / 2; x < w / 2 + band / 2; x++) {
            int j = (int) (Math.abs(Mth.sin(x * 0.37f) + Mth.sin(x * 0.11f + 2f)) * 2);
            g.fill(x, cy - 19 - j, x + 1, cy - 17, argb(a, col));
            g.fill(x, cy + 21, x + 1, cy + 23 + j, argb(a, col));
        }
        if ("rare".equals(current.kind())) {
            float flash = Mth.clamp(1 - el / 30f, 0, 1);
            g.fill(0, 0, w, 6, argb(flash * 0.7f, col));
            g.fill(0, h - 6, w, h, argb(flash * 0.7f, col));
            g.fill(0, 0, 6, h, argb(flash * 0.7f, col));
            g.fill(w - 6, 0, w, h, argb(flash * 0.7f, col));
        }
        Component title = Component.translatable(current.title());
        String[] sp = current.sub().split("\\|", 2);
        Component sub = sp.length == 2 ? Component.translatable(sp[0], sp[1]) : Component.translatable(current.sub());
        // both lines always fit inside the band: a long title is drawn smaller instead of running off the screen
        float room = w * 0.8f - 16;
        float ts = Math.min(2f, room / Math.max(1, mc.font.width(title)));
        g.pose().pushPose();
        g.pose().translate(w / 2f, cy - 12 + (2f - ts) * 4f, 0);
        g.pose().scale(ts, ts, 1f);
        g.drawCenteredString(mc.font, title, 0, 0, argb(a, 0xFFF4E2));
        g.pose().popPose();
        float ss = Math.min(1f, room / Math.max(1, mc.font.width(sub)));
        g.pose().pushPose();
        g.pose().translate(w / 2f, cy + 10, 0);
        g.pose().scale(ss, ss, 1f);
        g.drawCenteredString(mc.font, sub, 0, 0, argb(a, col));
        g.pose().popPose();
    }

    static float easeOut(float t) {
        return 1 - (1 - t) * (1 - t) * (1 - t);
    }

    static int argb(float a, int rgb) {
        return ((int) (Mth.clamp(a, 0f, 1f) * 255) << 24) | (rgb & 0xFFFFFF);
    }
}
