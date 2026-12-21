package com.tylermessick.shinobipath.client.guide;

import com.tylermessick.shinobipath.client.screen.PanelScreen;
import com.tylermessick.shinobipath.client.screen.Parchment;
import com.tylermessick.shinobipath.client.screen.Ui;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.ShinobiData;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;

/**
 * The Shinobi Handbook (H). Left: chapters and their pages; pages you haven't reached yet show as a padlock with what
 * opens them. Right: the page, with your real key bindings written in. Top: the same "Next" goal as the HUD line.
 */
public final class HandbookScreen extends PanelScreen {
    private static final int LX = 10, LW = 128, RX = 148, RW = 246, TOP = 40, ROW_H = 12;
    private String page;
    private int listScroll, pageScroll;

    public HandbookScreen(String open) {
        super(Component.translatable("screen.shinobipath.handbook"), 404, 262);
        this.page = open != null ? open : HintToast.last != null ? HintToast.last : "welcome";
    }

    private ShinobiData data() { return minecraft.player.getData(ModAttachments.SHINOBI); }

    record Row(GuideBook.Chapter chapter, GuideBook.Entry entry) {}

    private List<Row> rows() {
        List<Row> out = new ArrayList<>();
        for (GuideBook.Chapter c : GuideBook.CHAPTERS) {
            out.add(new Row(c, null));
            for (GuideBook.Entry e : c.entries()) out.add(new Row(c, e));
        }
        return out;
    }

    private GuideBook.Entry find(String id) {
        for (GuideBook.Chapter c : GuideBook.CHAPTERS) for (GuideBook.Entry e : c.entries()) if (e.id().equals(id)) return e;
        return null;
    }

    @Override
    protected void draw(GuiGraphics g, int mx, int my, float partial) {
        ShinobiData d = data();
        Parchment.header(g, font, Component.translatable("screen.shinobipath.handbook"), LX, 10);
        int total = 0;
        for (GuideBook.Chapter c : GuideBook.CHAPTERS) total += c.entries().size();
        Ui.fitRight(g, font, Component.literal(GuideText.of("guide.shinobipath.count", GuideBook.openCount(d), total)), pw - 12, 12, 140, Parchment.INK_SOFT);
        String goal = NextGoal.goal(d);
        if (goal != null) {
            Ui.fit(g, font, Component.literal(GuideText.of("goal.shinobipath.head") + " " + goal), LX, 25, pw - 22, Parchment.RED);
        }
        // left: chapters and pages
        List<Row> rows = rows();
        int visible = (ph - TOP - 12) / ROW_H;
        listScroll = Math.max(0, Math.min(listScroll, rows.size() - visible));
        Ui.well(g, LX - 2, TOP - 2, LW + 4, visible * ROW_H + 4);
        for (int i = 0; i < visible && i + listScroll < rows.size(); i++) {
            Row r = rows.get(i + listScroll);
            int y = TOP + i * ROW_H;
            if (r.entry() == null) {
                Ui.fit(g, font, Component.literal(GuideText.of("guide.shinobipath.chapter." + r.chapter().id())), LX + 2, y + 2, LW - 4, Parchment.RED);
                continue;
            }
            GuideBook.Entry e = r.entry();
            boolean open = e.open(d), sel = e.id().equals(page), hover = Parchment.in(mx, my, LX, y, LW, ROW_H);
            if (sel) g.fill(LX, y, LX + LW, y + ROW_H, 0x409E2A1E);
            else if (hover) g.fill(LX, y, LX + LW, y + ROW_H, 0x20000000);
            String name = open ? GuideText.of("guide.shinobipath." + e.id() + ".title") : GuideText.of("guide.shinobipath.locked");
            Ui.fit(g, font, Component.literal((open ? "" : "\u2022 ") + name), LX + 8, y + 2, LW - 10, open ? Parchment.INK : Parchment.INK_SOFT);
            String id = e.id();
            click(LX, y, LW, ROW_H, () -> { page = id; pageScroll = 0; clickSound(); });
        }
        // right: the page
        GuideBook.Entry e = find(page);
        if (e == null) return;
        boolean open = e.open(d);
        Parchment.header(g, font, Component.literal(open ? GuideText.of("guide.shinobipath." + page + ".title") : GuideText.of("guide.shinobipath.locked")), RX, TOP, RW);
        String body = open ? GuideText.of("guide.shinobipath." + page + ".page") : GuideText.of("guide.shinobipath." + page + ".lock");
        List<FormattedCharSequence> lines = new ArrayList<>();
        for (String para : body.split("\n")) {
            if (para.isBlank()) { lines.add(FormattedCharSequence.EMPTY); continue; }
            lines.addAll(font.split(Component.literal(para), RW - 6));
        }
        int maxLines = (ph - TOP - 30) / 10;
        pageScroll = Math.max(0, Math.min(pageScroll, Math.max(0, lines.size() - maxLines)));
        int y = TOP + 16;
        for (int i = pageScroll; i < lines.size() && i < pageScroll + maxLines; i++) {
            g.drawString(font, lines.get(i), RX + 2, y, Parchment.INK, false);
            y += 10;
        }
        if (lines.size() > maxLines) Ui.fitRight(g, font, Component.literal(GuideText.of("guide.shinobipath.scroll_more")), RX + RW, ph - 14, RW, Parchment.INK_SOFT);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        if (px(mx) < RX - 4) listScroll -= (int) Math.signum(dy) * 2;
        else pageScroll -= (int) Math.signum(dy) * 3;
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (com.tylermessick.shinobipath.client.input.Keys.HANDBOOK.matches(key, scan)) { onClose(); return true; }
        return super.keyPressed(key, scan, mods);
    }
}
