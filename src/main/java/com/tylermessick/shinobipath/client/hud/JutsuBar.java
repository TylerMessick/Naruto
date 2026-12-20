package com.tylermessick.shinobipath.client.hud;

import com.mojang.blaze3d.systems.RenderSystem;
import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.client.cast.CastClient;
import com.tylermessick.shinobipath.core.Element;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.ShinobiData;
import com.tylermessick.shinobipath.data.JutsuDef;
import com.tylermessick.shinobipath.move.Jutsus;
import com.tylermessick.shinobipath.move.Mastery;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.List;
import java.util.Optional;

/**
 * Ninja Mode HUD (GDD: HUD): the jutsu bar replaces the hotbar (2 to 10 slots by rank, keys 1 to 0), the Rare bar sits
 * to its left (Z X C), and the hand-sign strip above shows sign icons as they play. Each slot shows the jutsu icon,
 * a radial cooldown sweep, chakra cost (red when unaffordable), mastery pips, a rim while it is being cast, and a red
 * flash when a cast is refused.
 */
public final class JutsuBar implements LayeredDraw.Layer {
    public static final int SLOT = 20, GAP = 1;

    public static ResourceLocation icon(String id) {
        return ShinobiPath.id("textures/gui/jutsu/" + id + ".png");
    }

    public static ResourceLocation signIcon(String sign) {
        return ShinobiPath.id("textures/gui/sign/" + sign + ".png");
    }

    @Override
    public void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.player.isSpectator() || mc.level == null) return;
        ShinobiData d = mc.player.getData(ModAttachments.SHINOBI);
        if (!d.ninjaMode) return;
        int w = g.guiWidth(), h = g.guiHeight();
        int n = ShinobiData.MAX_SLOTS;
        int total = n * SLOT + (n - 1) * GAP;
        int x0 = w / 2 - total / 2, y = h - SLOT - 2;
        long now = mc.level.getGameTime();
        float t = mc.gui.getGuiTicks() + delta.getGameTimeDeltaPartialTick(true);
        RenderSystem.enableBlend();
        // parchment strip behind the bar
        g.fill(x0 - 3, y - 3, x0 + total + 3, y + SLOT + 2, 0xB01A140C);
        g.fill(x0 - 3, y - 3, x0 + total + 3, y - 2, 0xFF8A6A3A);
        String[] lo = d.loadout();
        for (int i = 0; i < n; i++) {
            int x = x0 + i * (SLOT + GAP);
            String slot = Jutsus.SLOTS.get(i);
            boolean open = i < d.slots();
            Optional<JutsuDef> j = open ? Jutsus.get(mc.level.registryAccess(), lo[i]) : Optional.empty();
            drawSlot(g, mc, d, x, y, slot, j.orElse(null), open, now, t);
        }
        // rare bar (Z X C) to the left
        List<String> rare = Jutsus.rareJutsu(mc.level.registryAccess(), d);
        if (d.rare != null) {
            int rx = x0 - 3 - 6 - 3 * (SLOT + GAP);
            g.fill(rx - 3, y - 3, rx + 3 * (SLOT + GAP) + 1, y + SLOT + 2, 0xB0140A18);
            for (int i = 0; i < 3; i++) {
                int x = rx + i * (SLOT + GAP);
                String slot = Jutsus.RARE_SLOTS.get(i);
                Optional<JutsuDef> j = i < rare.size() ? Jutsus.get(mc.level.registryAccess(), rare.get(i)) : Optional.empty();
                drawSlot(g, mc, d, x, y, slot, j.orElse(null), j.isPresent(), now, t);
            }
        }
        drawSignStrip(g, mc, w / 2, y - 22, now, t);
        RenderSystem.disableBlend();
    }

    static void drawSlot(GuiGraphics g, Minecraft mc, ShinobiData d, int x, int y, String slot, JutsuDef j, boolean open, long now, float t) {
        int rim = 0xFF3B2E1C;
        if (!open) {
            g.fill(x, y, x + SLOT, y + SLOT, 0x90101010);
            g.fill(x + 8, y + 9, x + 12, y + 11, 0xFF3A3A3A);
            return;
        }
        int elem = j == null ? 0x444444 : j.isRare() ? 0xB04AFF : j.element().mid;
        g.fill(x, y, x + SLOT, y + SLOT, 0xFF000000 | rim);
        g.fill(x + 1, y + 1, x + SLOT - 1, y + SLOT - 1, 0xFF141210);
        if (j != null) {
            boolean casting = j.id().equals(CastClient.casting()) || CastClient.toggleOn(j.id());
            if (casting) {
                float pulse = 0.55f + 0.45f * Mth.sin(t * 0.5f);
                g.fill(x - 1, y - 1, x + SLOT + 1, y, argb(pulse, elem));
                g.fill(x - 1, y + SLOT, x + SLOT + 1, y + SLOT + 1, argb(pulse, elem));
                g.fill(x - 1, y, x, y + SLOT, argb(pulse, elem));
                g.fill(x + SLOT, y, x + SLOT + 1, y + SLOT, argb(pulse, elem));
            }
            g.blit(icon(j.id()), x + 2, y + 2, 0, 0, 16, 16, 16, 16);
            Long ready = d.cooldowns.get(j.id());
            if (ready != null && ready > now) {
                int total = Math.max(1, Jutsus.cooldown(d, j));
                float frac = Mth.clamp((ready - now) / (float) total, 0f, 1f);
                sweep(g, x + 2, y + 2, 16, frac);
                String secs = Integer.toString((int) Math.ceil((ready - now) / 20f));
                MiniFont.draw(g, secs, x + 10 - MiniFont.width(secs) / 2, y + 8, 0xFFFFFFFF);
            }
            // cost, red when short
            float cost = j.isToggle() || j.isChannel() ? j.cost().chakraPerS() : Jutsus.cost(d, j);
            String cs = Integer.toString(Math.round(cost));
            boolean afford = d.chakra >= (j.isToggle() || j.isChannel() ? 1 : cost);
            MiniFont.draw(g, cs, x + SLOT - 1 - MiniFont.width(cs), y + SLOT - 6, afford ? 0xFF9FD3FF : 0xFFFF4A3A);
            // mastery pips along the top
            int tier = Jutsus.tier(d, j);
            for (int p = 0; p < 5; p++) {
                int px = x + 3 + p * 3;
                g.fill(px, y + 1, px + 2, y + 2, p <= tier ? 0xFFFFD34A : 0x60FFFFFF);
            }
            if (d.exhausted(now)) g.fill(x + 1, y + 1, x + SLOT - 1, y + SLOT - 1, 0x90202020);
        }
        CastClient.Fizzle f = CastClient.fizzle(slot);
        if (f != null) g.fill(x + 1, y + 1, x + SLOT - 1, y + SLOT - 1, 0x80FF2020);
        MiniFont.draw(g, slot.toUpperCase(java.util.Locale.ROOT), x + 2, y + SLOT - 6, 0xFFE8D8B0);
    }

    /** The local player's sign strip: icons pop in as each sign plays, the current one highlighted. */
    static void drawSignStrip(GuiGraphics g, Minecraft mc, int cx, int y, long now, float t) {
        CastClient.SignRun run = CastClient.signRun();
        if (run == null) return;
        int n = run.signs().size();
        if (n == 0) return;
        float el = (now - run.start()) + mc.getTimer().getGameTimeDeltaPartialTick(true);
        float per = Math.max(1f, run.ticks() / (float) n);
        int cur = Math.min(n - 1, (int) (el / per));
        boolean done = el >= run.ticks() + 6;
        if (done) return;
        int size = 14, gap = 3;
        int total = n * size + (n - 1) * gap;
        int x0 = cx - total / 2;
        for (int i = 0; i <= cur; i++) {
            int x = x0 + i * (size + gap);
            float pop = Mth.clamp((el - i * per) / 3f, 0f, 1f);
            int col = i == cur ? 0xFFFFE6A0 : 0xFFB8A880;
            g.fill(x - 1, y - 1, x + size + 1, y + size + 1, argb(0.85f * pop, 0x1A140C));
            g.pose().pushPose();
            float s = 0.6f + 0.4f * pop;
            g.pose().translate(x + size / 2f, y + size / 2f, 0);
            g.pose().scale(s, s, 1);
            RenderSystem.setShaderColor(((col >> 16) & 255) / 255f, ((col >> 8) & 255) / 255f, (col & 255) / 255f, pop);
            g.blit(signIcon(run.signs().get(i)), -size / 2, -size / 2, 0, 0, size, size, size, size);
            RenderSystem.setShaderColor(1, 1, 1, 1);
            g.pose().popPose();
        }
    }

    /** Each pixel's angle from 12 o'clock as a 0..1 turn, for a 16 px slot: worked out once, not every frame. */
    private static final float[] TURN = new float[16 * 16];
    static {
        for (int py = 0; py < 16; py++) for (int px = 0; px < 16; px++) {
            double a = Math.atan2(px + 0.5 - 8, -(py + 0.5 - 8));
            if (a < 0) a += Math.PI * 2;
            TURN[py * 16 + px] = (float) (a / (Math.PI * 2));
        }
    }

    /** A clockwise radial shade over a square, covering {@code frac} of a turn from 12 o'clock (drawn as row runs). */
    static void sweep(GuiGraphics g, int x, int y, int s, float frac) {
        if (frac <= 0) return;
        if (frac >= 1f) { g.fill(x, y, x + s, y + s, 0xA0000000); return; }
        for (int py = 0; py < s; py++) {
            int run = -1;
            for (int px = 0; px <= s; px++) {
                boolean in = px < s && TURN[(py * 16 / s) * 16 + px * 16 / s] < frac;
                if (in && run < 0) run = px;
                else if (!in && run >= 0) { g.fill(x + run, y + py, x + px, y + py + 1, 0xA0000000); run = -1; }
            }
        }
    }

    static int argb(float a, int rgb) {
        return ((int) (Mth.clamp(a, 0f, 1f) * 255) << 24) | (rgb & 0xFFFFFF);
    }

    static int unusedElement() {
        return Element.NONE.mid + Mastery.MASTER;
    }
}
