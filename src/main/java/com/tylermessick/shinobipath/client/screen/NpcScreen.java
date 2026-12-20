package com.tylermessick.shinobipath.client.screen;

import com.tylermessick.shinobipath.client.input.Keys;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.net.C2SAction;
import com.tylermessick.shinobipath.net.S2CNpcScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * A villager's panel on parchment: a header line, then one row per offer with its icon, name, detail, price and
 * button. Scrolls. Names and details wrap and shrink inside their row, so nothing is cut off.
 */
public final class NpcScreen extends PanelScreen {
    private static final int ROW = 30, TOP = 50;
    private final S2CNpcScreen data;
    private int scroll;

    private NpcScreen(S2CNpcScreen d) {
        super(d.title(), 340, 250);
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

    private int visible() { return (ph - TOP - 18) / ROW; }

    @Override
    protected void draw(GuiGraphics g, int mx, int my, float pt) {
        Component ryo = Component.translatable("screen.shinobipath.ryo", minecraft.player.getData(ModAttachments.SHINOBI).ryo);
        int rw = Math.min(90, font.width(ryo));
        Ui.fitRight(g, font, ryo, pw - 10, 9, 90, Parchment.GOLD);
        Parchment.header(g, font, data.title(), 8, 8, pw - 30 - rw);
        Ui.fitBox(g, font, data.header(), 10, 24, pw - 20, 21, Parchment.INK_SOFT);
        scroll = Math.max(0, Math.min(scroll, Math.max(0, data.rows().size() - visible())));
        int ry = TOP;
        int n = Math.min(data.rows().size(), scroll + visible());
        for (int i = scroll; i < n; i++) {
            S2CNpcScreen.Row r = data.rows().get(i);
            g.fill(8, ry - 1, pw - 8, ry + ROW - 3, (i % 2 == 0) ? 0x22A07A40 : 0x11A07A40);
            if (!r.icon().isEmpty()) g.renderItem(r.icon(), 12, ry + 5);
            boolean hasButton = !r.button().getString().isEmpty();
            int bw = hasButton ? Math.max(44, Math.min(80, font.width(r.button()) + 10)) : 0;
            int bx = pw - 12 - bw;
            int right = hasButton ? bx - 6 : pw - 12;
            if (r.price() > 0) {
                Component p = Component.translatable("screen.shinobipath.ryo", r.price());
                int w = Math.min(60, font.width(p));
                Ui.fitRight(g, font, p, right, ry + 9, 60, Parchment.GOLD);
                right -= w + 6;
            }
            int tw = right - 34;
            Ui.fit(g, font, r.name(), 34, ry, tw, r.enabled() ? Parchment.INK : Parchment.INK_SOFT);
            Ui.fitBox(g, font, r.detail(), 34, ry + 10, tw, ROW - 14, Parchment.INK_SOFT);
            if (hasButton) {
                Ui.button(g, font, r.button(), bx, ry + 6, bw, 14, mx, my, r.enabled(), false);
                int row = i;
                if (r.enabled()) click(bx, ry + 6, bw, 14, () -> { Keys.send(new C2SAction("npc", "", data.npc(), row, 0, 0)); clickSound(); });
            }
            ry += ROW;
        }
        if (data.rows().size() > visible()) {
            int th = visible() * ROW - 4, max = data.rows().size() - visible();
            int bh = Math.max(10, th * visible() / data.rows().size());
            g.fill(pw - 7, TOP - 1, pw - 5, TOP - 1 + th, 0x40000000);
            g.fill(pw - 7, TOP - 1 + (th - bh) * scroll / max, pw - 5, TOP - 1 + (th - bh) * scroll / max + bh, 0xFF6A4A2A);
            Ui.fitCentered(g, font, Component.literal((scroll + 1) + "-" + n + " / " + data.rows().size()), pw / 2, ph - 15, pw - 20, Parchment.INK_SOFT);
        }
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        int max = Math.max(0, data.rows().size() - visible());
        scroll = Math.max(0, Math.min(max, scroll - 2 * (int) Math.signum(dy)));
        return true;
    }
}
