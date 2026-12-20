package com.tylermessick.shinobipath.client.screen;

import com.tylermessick.shinobipath.client.input.Keys;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.net.C2SAction;
import com.tylermessick.shinobipath.net.S2CNpcScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** A villager's panel on parchment: a header line, then one row per offer with its icon, price and button. Scrolls. */
public final class NpcScreen extends Screen {
    private static final int W = 300, H = 220, ROW = 26;
    private final S2CNpcScreen data;
    private int scroll;

    private NpcScreen(S2CNpcScreen d) {
        super(d.title());
        this.data = d;
    }

    public static void open(S2CNpcScreen d) {
        Minecraft mc = Minecraft.getInstance();
        if (d.npc() < 0) {
            if (mc.screen instanceof NpcScreen) mc.setScreen(null);
            return;
        }
        int keep = mc.screen instanceof NpcScreen s && s.data.npc() == d.npc() ? s.scroll : 0;
        NpcScreen s = new NpcScreen(d);
        s.scroll = keep;
        mc.setScreen(s);
    }

    private int visible() { return (H - 52) / ROW; }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        int x0 = (width - W) / 2, y0 = (height - H) / 2;
        Parchment.panel(g, x0, y0, x0 + W, y0 + H);
        Parchment.header(g, font, data.title(), x0 + 8, y0 + 6);
        String ryo = "Ryo " + minecraft.player.getData(ModAttachments.SHINOBI).ryo;
        Parchment.text(g, font, Component.literal(ryo), x0 + W - 10 - font.width(ryo), y0 + 7);
        int hy = y0 + 22;
        for (var line : font.split(data.header(), W - 20)) {
            g.drawString(font, line, x0 + 10, hy, Parchment.INK_SOFT, false);
            hy += 10;
            if (hy > y0 + 42) break;
        }
        int ry = y0 + 46;
        int n = Math.min(data.rows().size(), scroll + visible());
        for (int i = scroll; i < n; i++) {
            S2CNpcScreen.Row r = data.rows().get(i);
            g.fill(x0 + 8, ry - 2, x0 + W - 8, ry + ROW - 4, (i % 2 == 0) ? 0x22A07A40 : 0x11A07A40);
            if (!r.icon().isEmpty()) g.renderItem(r.icon(), x0 + 12, ry + 1);
            g.drawString(font, r.name(), x0 + 32, ry, r.enabled() ? Parchment.INK : Parchment.INK_SOFT, false);
            g.drawString(font, font.substrByWidth(r.detail(), r.button().getString().isEmpty() ? W - 44 : W - 120).getString(), x0 + 32, ry + 11, Parchment.INK_SOFT, false);
            int bw = Math.max(44, font.width(r.button()) + 10), bx = x0 + W - 12 - bw;
            if (r.price() > 0) {
                String p = r.price() + " Ryo";
                g.drawString(font, p, bx - 6 - font.width(p), ry + 4, Parchment.GOLD, false);
            }
            if (!r.button().getString().isEmpty()) Parchment.button(g, font, r.button(), bx, ry + 2, bw, mx, my, r.enabled());
            ry += ROW;
        }
        if (data.rows().size() > visible()) {
            String s = (scroll + 1) + "-" + n + " / " + data.rows().size();
            Parchment.soft(g, font, Component.literal(s), x0 + W / 2 - font.width(s) / 2, y0 + H - 14);
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int x0 = (width - W) / 2, y0 = (height - H) / 2;
        int ry = y0 + 46;
        int n = Math.min(data.rows().size(), scroll + visible());
        for (int i = scroll; i < n; i++) {
            S2CNpcScreen.Row r = data.rows().get(i);
            int bw = Math.max(44, font.width(r.button()) + 10), bx = x0 + W - 12 - bw;
            if (r.enabled() && Parchment.in(mx, my, bx, ry + 2, bw, 12)) {
                Keys.send(new C2SAction("npc", "", data.npc(), i, 0, 0));
                minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1f));
                return true;
            }
            ry += ROW;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        int max = Math.max(0, data.rows().size() - visible());
        scroll = Math.max(0, Math.min(max, scroll - 3 * (int) Math.signum(dy)));
        return true;
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
