package com.tylermessick.shinobipath.client.cinematic;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.systems.RenderSystem;
import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.cinematic.CinematicData;
import com.tylermessick.shinobipath.config.ShinobiConfig;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Letterbox bars and the title card (our own brush-kanji bitmap from textures/title/<id>.png plus the English line). */
public final class CinematicOverlay implements LayeredDraw.Layer {
    @Override
    public void render(GuiGraphics g, DeltaTracker delta) {
        if (!CinematicDirector.active()) return;
        float partial = delta.getGameTimeDeltaPartialTick(true);
        int w = g.guiWidth(), h = g.guiHeight();
        float lb = PostFx.letterbox();
        if (lb > 0) {
            int bar = Math.round(h * lb);
            g.fill(0, 0, w, bar, 0xFF000000);
            g.fill(0, h - bar, w, h, 0xFF000000);
        }
        CinematicData d = CinematicDirector.data();
        if (d == null || d.title().isEmpty()) return;
        JsonObject title = d.title().get();
        float t = CinematicDirector.time(partial);
        float t0 = title.get("t").getAsFloat(), hold = title.get("hold").getAsFloat();
        if (t < t0 || t > t0 + hold) return;
        float a = Math.min(Mth.clamp((t - t0) / 0.12f, 0, 1), Mth.clamp((t0 + hold - t) / 0.18f, 0, 1));
        boolean small = title.has("size") && "small".equals(title.get("size").getAsString());
        boolean kanji = !ShinobiConfig.CLIENT_SPEC.isLoaded() || ShinobiConfig.KANJI_TITLES.get();
        int cx = w / 2, cy = small ? (int) (h * 0.72f) : h / 2;
        if (kanji) {
            ResourceLocation tex = ShinobiPath.id("textures/title/" + d.id() + ".png");
            int tw = small ? 96 : 192, th = tw / 2;
            float drift = (t - t0) * 6f;
            RenderSystem.enableBlend();
            g.setColor(1, 1, 1, a);
            g.blit(tex, cx - tw / 2 + (int) drift, cy - th / 2, 0, 0, tw, th, tw, th);
            g.setColor(1, 1, 1, 1);
            RenderSystem.disableBlend();
            cy += th / 2 + 2;
        }
        String en = title.get("en").getAsString();
        int alpha = Mth.clamp((int) (a * 255), 4, 255);
        // the title card's line never runs past the screen edge
        var font = Minecraft.getInstance().font;
        float fs = Math.min(1f, (g.guiWidth() - 16f) / Math.max(1, font.width(en)));
        g.pose().pushPose();
        g.pose().translate(cx, cy, 0);
        g.pose().scale(fs, fs, 1f);
        g.drawCenteredString(font, en, 0, 0, (alpha << 24) | 0xF2F2F2);
        g.pose().popPose();
    }
}
