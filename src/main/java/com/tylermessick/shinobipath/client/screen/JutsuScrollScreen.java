package com.tylermessick.shinobipath.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import com.tylermessick.shinobipath.client.hud.JutsuBar;
import com.tylermessick.shinobipath.client.input.Keys;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.ShinobiData;
import com.tylermessick.shinobipath.data.JutsuDef;
import com.tylermessick.shinobipath.data.SpRegistries;
import com.tylermessick.shinobipath.move.Jutsus;
import com.tylermessick.shinobipath.move.Mastery;
import com.tylermessick.shinobipath.net.C2SAction;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Jutsu Scroll (J, GDD: Screens). Left: the jutsu you know, filtered by family and by a search box, with mastery.
 * Right: the loadout as ten cards that each show the equipped jutsu's painting in its element colour, the five
 * presets, and a detail panel (painting, rank, cost, cooldown, mastery, hand-sign icons, description) for whatever
 * the mouse is on. Click a jutsu, then a card, to equip it; right-click a card to clear it.
 */
public final class JutsuScrollScreen extends PanelScreen {
    private static final int ROWS = 10, ROW_H = 19;
    private static final int LX = 10, LW = 166, RX = 188, RW = 206;

    private String picked;
    private int scroll;
    private String query = "";
    private boolean typing;
    private String cat = "all";

    /** The filtered list, rebuilt only when something it depends on changes (never per frame). */
    private List<JutsuDef> known = List.of();
    private List<String> cats = List.of();
    private String listKey = "";

    public JutsuScrollScreen() {
        super(Component.translatable("screen.shinobipath.scroll"), 404, 262);
    }

    /** Selects a jutsu so its detail panel shows (the CI scene uses this for its menu screenshots). */
    public JutsuScrollScreen preview(String id) {
        picked = id;
        return this;
    }

    private ShinobiData data() {
        return minecraft.player.getData(ModAttachments.SHINOBI);
    }

    private void rebuild(ShinobiData d) {
        var access = minecraft.level.registryAccess();
        List<String> rare = Jutsus.rareUnlocked(access, d);
        String key = d.testMode + "|" + query + "|" + cat + "|" + d.learned.size() + "|" + rare.size() + "|" + d.rareStage;
        if (key.equals(listKey)) return;
        listKey = key;
        List<JutsuDef> all = new ArrayList<>();
        if (d.testMode) {
            // test mode: every jutsu in the game
            for (JutsuDef j : access.registryOrThrow(SpRegistries.JUTSU)) all.add(j);
        } else {
            for (String id : d.learned) SpRegistries.jutsu(access, id).ifPresent(all::add);
            // rare jutsu past the three on the Rare bar can be put in loadout slots too
            List<String> bar = Jutsus.rareJutsu(access, d);
            for (String id : rare) if (!bar.contains(id)) SpRegistries.jutsu(access, id).ifPresent(all::add);
        }
        List<String> cs = new ArrayList<>();
        cs.add("all");
        all.stream().map(JutsuDef::category).distinct().sorted(Comparator.comparingInt(JutsuScrollScreen::order).thenComparing(c -> c)).forEach(cs::add);
        cats = cs;
        if (!cs.contains(cat)) cat = "all";
        String q = query.trim().toLowerCase(Locale.ROOT);
        List<JutsuDef> out = new ArrayList<>();
        for (JutsuDef j : all) {
            if (!cat.equals("all") && !j.category().equals(cat)) continue;
            if (!q.isEmpty() && !Component.translatable(j.langKey()).getString().toLowerCase(Locale.ROOT).contains(q) && !j.category().contains(q)) continue;
            out.add(j);
        }
        out.sort(Comparator.comparing((JutsuDef j) -> order(j.category())).thenComparing(j -> j.rankReq().tier()).thenComparing(JutsuDef::id));
        known = out;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, known.size() - ROWS)));
    }

    static Component catName(String c) {
        return c.equals("all") ? Component.translatable("screen.shinobipath.all") : Component.translatable("category.shinobipath." + c);
    }

    static int catColor(String c) {
        return switch (c) {
            case "all" -> 0xE9D9B4;
            case "none" -> 0x5DA9FF;
            case "rare" -> 0xB04AFF;
            case "taijutsu" -> 0x4CAF3C;
            case "medical" -> 0x3FD47A;
            case "genjutsu" -> 0xC04A9A;
            case "bijuu" -> 0xE8661A;
            case "mangekyo" -> 0xC8141E;
            case "sage" -> 0xE8A030;
            default -> com.tylermessick.shinobipath.core.Element.byName(c).mid;
        };
    }

    @Override
    protected void draw(GuiGraphics g, int mx, int my, float partial) {
        ShinobiData d = data();
        var access = minecraft.level.registryAccess();
        rebuild(d);
        int hw = Parchment.header(g, font, title, 8, 8, 84);

        // search box
        int qx = 12 + hw, qw = LX + LW - qx;
        g.fill(qx, 7, qx + qw, 19, typing ? 0xFF3B2E1C : 0x805A4630);
        g.fill(qx + 1, 8, qx + qw - 1, 18, 0xFFF3E8CC);
        if (query.isEmpty() && !typing) Ui.fit(g, font, Component.translatable("screen.shinobipath.search"), qx + 3, 9, qw - 6, 0xFF9A8A6A);
        else Ui.fit(g, font, Component.literal(query + (typing && ((int) (time / 6) & 1) == 0 ? "_" : "")), qx + 3, 9, qw - 6, Parchment.INK);
        click(qx, 7, qw, 12, () -> typing = true);

        // family chips
        JutsuDef hover = null;
        String hoverCat = null;
        int cw = Math.max(8, Math.min(14, LW / Math.max(1, cats.size())));
        for (int i = 0; i < cats.size(); i++) {
            String c = cats.get(i);
            int cx = LX + i * cw;
            boolean on = c.equals(cat), hv = Parchment.in(mx, my, cx, 24, cw - 1, 12);
            if (hv) hoverCat = c;
            g.fill(cx, 24, cx + cw - 1, 36, 0xFF2A1E12);
            g.fill(cx + 1, 25, cx + cw - 2, 35, 0xFF000000 | (on || hv ? catColor(c) : Ui.mul(catColor(c), 0.6f)));
            if (on) g.fill(cx, 37, cx + cw - 1, 38, 0xFF9E2A1E);
            click(cx, 24, cw - 1, 12, () -> { cat = c; scroll = 0; });
        }

        // the list
        int ly = 40;
        for (int i = scroll; i < known.size() && i < scroll + ROWS; i++) {
            JutsuDef j = known.get(i);
            int ry = ly + (i - scroll) * ROW_H;
            boolean sel = j.id().equals(picked);
            boolean hv = Parchment.in(mx, my, LX, ry, LW - 4, ROW_H - 1);
            if (hv) hover = j;
            g.fill(LX, ry, LX + LW - 4, ry + ROW_H - 1, sel ? 0x609E2A1E : hv ? 0x40000000 : (i & 1) == 0 ? 0x18000000 : 0x0C000000);
            g.fill(LX, ry, LX + 2, ry + ROW_H - 1, 0xFF000000 | Ui.tint(j));
            RenderSystem.enableBlend();
            g.blit(JutsuBar.icon(j.id()), LX + 4, ry + 1, 0, 0, 16, 16, 16, 16);
            // long names wrap onto a second line and shrink, so the whole name is always readable
            Ui.fitBox(g, font, Component.translatable(j.langKey()), LX + 23, ry + (font.width(Component.translatable(j.langKey())) <= LW - 70 ? 5 : 0), LW - 70, ROW_H - 1, Parchment.INK);
            int xp = d.masteryXp(j.id());
            int tier = Mastery.tier(xp);
            int bx = LX + LW - 44;
            for (int p = 0; p < 5; p++) g.fill(bx + p * 7, ry + 4, bx + p * 7 + 5, ry + 9, p <= tier ? 0xFFB0802A : 0x40000000);
            Ui.bar(g, bx, ry + 11, 34, 5, Mastery.progress(xp), tier >= Mastery.MASTER ? 0xB0802A : 0x3A7A3A);
            String id = j.id();
            click(LX, ry, LW - 4, ROW_H - 1, () -> picked = id.equals(picked) ? null : id);
        }
        if (known.isEmpty()) Ui.fitBox(g, font, Component.translatable(data().learned.isEmpty() && !d.testMode ? "screen.shinobipath.none_learned" : "screen.shinobipath.none_match"), LX + 4, ly + 6, LW - 12, 60, Parchment.INK_SOFT);
        if (known.size() > ROWS) {
            int th = ROWS * ROW_H - 1, max = known.size() - ROWS;
            int bh = Math.max(10, th * ROWS / known.size());
            g.fill(LX + LW - 2, ly, LX + LW, ly + th, 0x40000000);
            g.fill(LX + LW - 2, ly + (th - bh) * scroll / max, LX + LW, ly + (th - bh) * scroll / max + bh, 0xFF6A4A2A);
        }
        String count = known.isEmpty() ? "0" : (scroll + 1) + "-" + Math.min(known.size(), scroll + ROWS) + " / " + known.size();
        Ui.fit(g, font, Component.empty().append(catName(hoverCat != null ? hoverCat : cat)).append("  " + count), LX, 233, LW, Parchment.INK_SOFT);

        // loadout: ten cards, each showing its jutsu
        int head = Parchment.header(g, font, Component.translatable("screen.shinobipath.loadout", d.preset + 1), RX - 2, 24, RW - 5 * 18 - 4);
        for (int p = 0; p < ShinobiData.PRESETS; p++) {
            int bx = RX + RW - (ShinobiData.PRESETS - p) * 18 + 2;
            Ui.button(g, font, Component.literal(Integer.toString(p + 1)), bx, 23, 16, 12, mx, my, true, p == d.preset);
            int pp = p;
            click(bx, 23, 16, 12, () -> { Keys.send(C2SAction.of("preset", "", pp)); clickSound(); });
        }
        String[] lo = d.loadout();
        for (int i = 0; i < ShinobiData.MAX_SLOTS; i++) {
            int bx = RX + (i % 5) * 42, by = 40 + (i / 5) * 50;
            boolean open = i < d.slots();
            JutsuDef j = open && !lo[i].isEmpty() ? SpRegistries.jutsu(access, lo[i]).orElse(null) : null;
            boolean hv = Parchment.in(mx, my, bx, by, 38, 46);
            if (hv && j != null) hover = j;
            card(g, d, bx, by, i, j, open, hv);
            if (open) {
                int slot = i;
                click(bx, by, 38, 46, () -> {
                    if (picked != null) { Keys.send(C2SAction.of("set_slot", picked, slot)); clickSound(); }
                }, () -> { Keys.send(C2SAction.of("clear_slot", "", slot)); clickSound(); });
            }
        }

        // detail: the hovered jutsu, else the picked one
        JutsuDef show = hover != null ? hover : picked == null ? null : SpRegistries.jutsu(access, picked).orElse(null);
        Ui.well(g, RX - 2, 142, RW + 4, 101);
        if (show != null) detail(g, d, show);
        else Ui.fitBox(g, font, Component.translatable("screen.shinobipath.scroll_hint"), RX + 4, 148, RW - 8, 90, Parchment.INK_SOFT);
        Ui.fit(g, font, Component.translatable("screen.shinobipath.scroll_keys"), LX, 247, pw - 20, Parchment.INK_SOFT);
    }

    /** One loadout card: the equipped jutsu's painting, its key, mastery pips and chakra cost. */
    private void card(GuiGraphics g, ShinobiData d, int x, int y, int i, JutsuDef j, boolean open, boolean hover) {
        if (!open) {
            g.fill(x, y, x + 38, y + 46, 0x509A8A6A);
            Ui.rim(g, x, y, 38, 46, 0x805A4630);
            // a small padlock: this slot opens at a higher rank
            g.fill(x + 15, y + 20, x + 23, y + 27, 0x905A4630);
            Ui.rim(g, x + 16, y + 15, 6, 6, 0x905A4630);
            return;
        }
        int rgb = Ui.tint(j);
        g.fill(x, y, x + 38, y + 46, 0xFF3B2E1C);
        g.fill(x + 1, y + 1, x + 37, y + 45, hover ? 0xFF2A2218 : 0xFF1C1712);
        if (j != null) {
            Ui.art(g, j.id(), x + 3, y + 2, 32, rgb, hover || j.id().equals(picked), time + i * 7);
            int tier = Jutsus.tier(d, j);
            for (int p = 0; p < 5; p++) g.fill(x + 3 + p * 4, y + 39, x + 6 + p * 4, y + 42, p <= tier ? 0xFFFFD34A : 0x50FFFFFF);
            float cost = j.isToggle() || j.isChannel() ? j.cost().chakraPerS() : Jutsus.cost(d, j);
            Ui.fitRight(g, font, Component.literal(Integer.toString(Math.round(cost))), x + 36, y + 36, 14, 0xFF9FD3FF);
        } else {
            Ui.rim(g, x + 3, y + 2, 32, 32, picked != null ? 0xC09E2A1E : 0x50E9D9B4);
            if (picked != null) Ui.fitCentered(g, font, Component.literal("+"), x + 19, y + 14, 20, 0xFFE9D9B4);
        }
        // the key that casts it
        String key = Jutsus.SLOTS.get(i).toUpperCase(Locale.ROOT);
        g.fill(x + 1, y + 1, x + 4 + font.width(key), y + 11, 0xD0141210);
        g.drawString(font, key, x + 3, y + 2, 0xFFE8D8B0, false);
        if (hover) Ui.rim(g, x, y, 38, 46, 0xFF000000 | Ui.lighten(rgb, 0.3f));
    }

    /** The detail panel: big painting, name, rank and family, cost and cooldown, mastery, hand signs, description. */
    private void detail(GuiGraphics g, ShinobiData d, JutsuDef j) {
        int rgb = Ui.tint(j);
        Ui.art(g, j.id(), RX + 2, 146, 44, rgb, true, time);
        int tx = RX + 52, tw = RW - 52;
        Ui.fitBox(g, font, Component.translatable(j.langKey()), tx, 145, tw, 19, Parchment.INK);
        Ui.fit(g, font, Component.translatable("screen.shinobipath.jutsu_line", Component.translatable(j.rankReq().langKey()),
                catName(j.category())), tx, 166, tw, 0xFF000000 | Ui.mul(rgb, 0.55f));
        String cost = j.isChannel() || j.isToggle() ? Math.round(j.cost().chakraPerS() * Mastery.costMult(Jutsus.tier(d, j))) + "/s"
                : Integer.toString(Math.round(Jutsus.cost(d, j)));
        Ui.fit(g, font, Component.translatable("screen.shinobipath.cost_line", cost, String.format(Locale.ROOT, "%.1f", Jutsus.cooldown(d, j) / 20f)), tx, 176, tw, Parchment.INK_SOFT);
        Ui.fit(g, font, Component.translatable("screen.shinobipath.mastery_line", Component.translatable(Mastery.langKey(Jutsus.tier(d, j)))), tx, 186, tw, Parchment.INK_SOFT);
        // hand signs as their icons, in casting order
        int sy = 197;
        if (j.signs().isEmpty() || Jutsus.signTicks(d, j) == 0) {
            Ui.fit(g, font, Component.translatable("screen.shinobipath.signless"), RX + 2, sy + 2, RW - 4, Parchment.INK_SOFT);
        } else {
            int n = j.signs().size(), step = Math.min(14, (RW - 4) / n);
            for (int i = 0; i < n; i++) {
                int x = RX + 2 + i * step;
                g.fill(x, sy, x + step - 1, sy + 12, 0xFF2A1E12);
                RenderSystem.enableBlend();
                g.blit(JutsuBar.signIcon(j.signs().get(i)), x + (step - 13) / 2, sy, 12, 12, 0f, 0f, 32, 32, 32, 32);
            }
        }
        Ui.fitBox(g, font, Component.translatable(j.langKey() + ".desc"), RX + 2, 212, RW - 4, 29, Parchment.INK);
    }

    public static int order(String category) {
        return switch (category) {
            case "none" -> 0;
            case "fire" -> 1;
            case "wind" -> 2;
            case "lightning" -> 3;
            case "water" -> 4;
            case "earth" -> 5;
            case "taijutsu" -> 6;
            default -> 7;
        };
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        typing = false;
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        int max = Math.max(0, known.size() - ROWS);
        scroll = Math.max(0, Math.min(max, scroll - (int) Math.signum(dy) * (known.size() > 40 ? 3 : 1)));
        return true;
    }

    @Override
    public boolean charTyped(char c, int mods) {
        if (typing && c >= ' ' && c != 127 && query.length() < 24) {
            query += c;
            scroll = 0;
            return true;
        }
        return super.charTyped(c, mods);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (typing && key != 256) {
            if (key == 259 && !query.isEmpty()) query = query.substring(0, query.length() - 1);
            if (key == 257 || key == 335) typing = false;
            return true;
        }
        if (Keys.JUTSU_SCROLL.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }
}
