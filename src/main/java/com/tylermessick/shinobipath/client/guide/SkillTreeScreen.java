package com.tylermessick.shinobipath.client.guide;

import com.tylermessick.shinobipath.client.input.Keys;
import com.tylermessick.shinobipath.client.screen.PanelScreen;
import com.tylermessick.shinobipath.client.screen.Parchment;
import com.tylermessick.shinobipath.client.screen.Ui;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.Perks;
import com.tylermessick.shinobipath.core.ShinobiData;
import com.tylermessick.shinobipath.core.Stat;
import com.tylermessick.shinobipath.net.C2SAction;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * Skill trees (Y). Left: the twelve trees. Middle: the picked tree, four rows from root to capstone, lines between a
 * node and what it needs. Right: the selected node (what it does, what it needs, Learn button), then the eight stats
 * with their + buttons and what each one does. Top: node points, the next level that gives one, and the Next goal.
 */
public final class SkillTreeScreen extends PanelScreen {
    private static final int TX = 10, TW = 90, CX = 108, CW = 156, RX = 272, RW = 122, NODE = 24;
    private static final int[] ROW_Y = {58, 100, 142, 184};
    private String tree = "chakra";
    private String selected;

    public SkillTreeScreen() {
        super(Component.translatable("screen.shinobipath.skill_tree"), 404, 262);
    }

    @Override
    protected void init() {
        super.init();
        ShinobiData d = data();
        // open on the first open tree with something to pick, else the first element tree you have
        for (Perks.Tree t : Perks.TREES) {
            if (Perks.treeLock(d, t.id()) != null) continue;
            for (Perks.Node n : Perks.nodes(t.id())) if (Perks.block(d, n.id()) == null) { tree = t.id(); return; }
        }
        if (!d.elements.isEmpty()) tree = d.elements.get(0).name().toLowerCase(java.util.Locale.ROOT);
    }

    private ShinobiData data() { return minecraft.player.getData(ModAttachments.SHINOBI); }

    private static int nodeX(int col) { return CX + 14 + col * 52; }

    @Override
    protected void draw(GuiGraphics g, int mx, int my, float partial) {
        ShinobiData d = data();
        Parchment.header(g, font, Component.translatable("screen.shinobipath.skill_tree"), TX, 10);
        int pts = Perks.points(d), next = Perks.nextPointLevel(d);
        Component head = next < 0 ? Component.translatable("perk.shinobipath.points_max", pts)
                : Component.translatable("perk.shinobipath.points", pts, next);
        Ui.fitRight(g, font, head, pw - 12, 12, 220, pts > 0 ? Parchment.RED : Parchment.INK_SOFT);
        String goal = NextGoal.goal(d);
        if (goal != null) Ui.fit(g, font, Component.literal(GuideText.of("goal.shinobipath.head") + " " + goal), TX, 25, pw - 22, Parchment.RED);

        // ---- left: trees
        int y = 40;
        for (Perks.Tree t : Perks.TREES) {
            boolean locked = Perks.treeLock(d, t.id()) != null;
            int owned = 0, open = 0;
            for (Perks.Node n : Perks.nodes(t.id())) {
                if (d.perks.contains(n.id())) owned++;
                else if (Perks.block(d, n.id()) == null) open++;
            }
            boolean on = t.id().equals(tree);
            if (on) g.fill(TX - 2, y - 2, TX + TW, y + 11, 0x30000000);
            else if (Parchment.in(mx, my, TX - 2, y - 2, TW + 2, 13)) g.fill(TX - 2, y - 2, TX + TW, y + 11, 0x14000000);
            g.fill(TX, y, TX + 8, y + 8, 0xFF2A1E12);
            g.fill(TX + 1, y + 1, TX + 7, y + 7, locked ? 0xFF6A645A : 0xFF000000 | t.color());
            Ui.fit(g, font, Component.translatable("perk.shinobipath.tree." + t.id()), TX + 12, y, TW - 40, locked ? Parchment.INK_SOFT : Parchment.INK);
            String count = locked ? "\u2716" : owned + "/6" + (open > 0 ? " \u2605" : "");
            Ui.fitRight(g, font, Component.literal(count), TX + TW - 2, y, 30, open > 0 ? Parchment.RED : Parchment.INK_SOFT);
            String id = t.id();
            click(TX - 2, y - 2, TW + 2, 13, () -> { tree = id; selected = null; clickSound(); });
            y += 15;
        }
        boolean canReset = !d.perks.isEmpty();
        Ui.button(g, font, Component.translatable("perk.shinobipath.reset", Perks.RESET_RYO), TX - 2, ph - 22, TW + 2, 12, mx, my, canReset, false);
        if (canReset) click(TX - 2, ph - 22, TW + 2, 12, () -> { Keys.send(C2SAction.of("perk_reset")); clickSound(); });

        // ---- middle: the tree
        Perks.Tree t = Perks.tree(tree);
        Parchment.header(g, font, Component.translatable("perk.shinobipath.tree." + tree), CX, 40, CW);
        String lock = Perks.treeLock(d, tree);
        if (lock != null) Ui.fit(g, font, Component.translatable(lock), CX, 52, CW, Parchment.RED);
        for (int r = 0; r < 4; r++) {
            Ui.fit(g, font, Component.translatable("perk.shinobipath.lv", Perks.ROW_LEVEL[r]), CX - 2, ROW_Y[r] + NODE / 2 - 4, 22,
                    d.level >= Perks.ROW_LEVEL[r] ? Parchment.INK_SOFT : Parchment.RED);
        }
        // lines first, under the nodes
        for (Perks.Node n : Perks.nodes(tree)) {
            for (String pid : n.parents()) {
                Perks.Node p = Perks.NODES.get(pid);
                int x0 = nodeX(p.col()) + NODE / 2, y0 = ROW_Y[p.row()] + NODE, x1 = nodeX(n.col()) + NODE / 2, y1 = ROW_Y[n.row()];
                int mid = (y0 + y1) / 2;
                int col = d.perks.contains(pid) ? 0xFF000000 | t.color() : 0xFF8A7A62;
                g.fill(x0 - 1, y0, x0 + 1, mid + 1, col);
                g.fill(Math.min(x0, x1) - 1, mid - 1, Math.max(x0, x1) + 1, mid + 1, col);
                g.fill(x1 - 1, mid, x1 + 1, y1, col);
            }
        }
        for (Perks.Node n : Perks.nodes(tree)) {
            int nx = nodeX(n.col()), ny = ROW_Y[n.row()];
            boolean owned = d.perks.contains(n.id());
            String why = Perks.block(d, n.id());
            boolean ready = why == null;
            boolean hover = Parchment.in(mx, my, nx, ny, NODE, NODE);
            int rim = n.id().equals(selected) ? 0xFFB02A1A : hover ? 0xFF5A3A1A : 0xFF2A1E12;
            g.fill(nx - 1, ny - 1, nx + NODE + 1, ny + NODE + 1, rim);
            int fill = owned ? 0xFF000000 | t.color() : ready ? Ui.lighten(t.color(), 0.55f) | 0xFF000000 : 0xFFB8AC94;
            g.fill(nx + 1, ny + 1, nx + NODE - 1, ny + NODE - 1, fill);
            if (ready) {
                // pulsing corner pips so a pickable node stands out
                int a = (int) (128 + 127 * Math.sin(time * 0.25f));
                int pip = (a << 24) | 0xFFF2C0;
                g.fill(nx + 1, ny + 1, nx + 4, ny + 4, pip);
                g.fill(nx + NODE - 4, ny + NODE - 4, nx + NODE - 1, ny + NODE - 1, pip);
            }
            Ui.fitCentered(g, font, Component.literal(shortAmount(n)), nx + NODE / 2, ny + NODE / 2 - 4, NODE - 2,
                    owned ? 0xFFFFFFFF : Parchment.INK);
            if (n.row() == 3) Ui.fitCentered(g, font, Component.literal("\u2605"), nx + NODE / 2, ny - 10, 12, owned ? 0xFF000000 | t.color() : Parchment.INK_SOFT);
            String id = n.id();
            click(nx, ny, NODE, NODE, () -> { selected = id; clickSound(); });
        }

        roadmap(g, d, mx, my);

        // ---- right: selected node, then stats
        int ry = 40;
        Perks.Node sel = selected != null ? Perks.NODES.get(selected) : null;
        if (sel != null && sel.tree().equals(tree)) {
            Parchment.header(g, font, Component.translatable("perk.shinobipath." + sel.id()), RX - 2, ry, RW + 2);
            ry += 15;
            ry += Ui.fitBox(g, font, describe(sel), RX, ry, RW, 30, Parchment.INK) + 2;
            boolean owned = d.perks.contains(sel.id());
            String why = Perks.block(d, sel.id());
            Component state = owned ? Component.translatable("perk.shinobipath.owned")
                    : why == null ? Component.translatable("perk.shinobipath.ready")
                    : Component.translatable(why, Perks.ROW_LEVEL[sel.row()]);
            ry += Ui.fitBox(g, font, state, RX, ry, RW, 20, why == null || owned ? Parchment.INK_SOFT : Parchment.RED) + 2;
            boolean can = why == null;
            Ui.button(g, font, Component.translatable("perk.shinobipath.learn"), RX, ry, RW, 12, mx, my, can, false);
            String id = sel.id();
            if (can) click(RX, ry, RW, 12, () -> { Keys.send(C2SAction.of("perk", id, 0)); clickSound(); });
        } else {
            Parchment.header(g, font, Component.translatable("perk.shinobipath.how"), RX - 2, ry, RW + 2);
            ry += 15;
            Ui.fitBox(g, font, Component.translatable("perk.shinobipath.how_text", Perks.EVERY), RX, ry, RW, 60, Parchment.INK_SOFT);
        }
        ry = 124;
        Parchment.header(g, font, Component.translatable("screen.shinobipath.stats", d.statPoints), RX - 2, ry, RW + 2);
        ry += 15;
        String hoverStat = null;
        for (Stat s : Stat.values()) {
            Ui.fit(g, font, Component.translatable(s.langKey()), RX, ry, 74, Parchment.INK);
            Ui.fitRight(g, font, Component.literal(Integer.toString(d.stat(s))), RX + 100, ry, 24, Parchment.INK);
            Ui.button(g, font, Component.literal("+"), RX + 106, ry - 2, 13, 11, mx, my, d.statPoints > 0, false);
            if (d.statPoints > 0) click(RX + 106, ry - 2, 13, 11, () -> { Keys.send(C2SAction.of("spend_stat", s.key(), hasShiftDown() ? 5 : 1)); clickSound(); });
            if (Parchment.in(mx, my, RX - 2, ry - 2, 104, 12)) hoverStat = s.key();
            ry += 12;
        }
        if (hoverStat != null) {
            g.renderTooltip(font, font.split(Component.translatable("stat.shinobipath." + hoverStat + ".desc"), 180), (int) mx, (int) my);
        }
        Ui.fit(g, font, Component.translatable("perk.shinobipath.stat_hint"), RX, ry + 1, RW, Parchment.INK_SOFT);
    }

    /**
     * The level road under the tree: levels 1 to 60, exam levels as red posts, node points as small ticks, you as a
     * marker, and one line saying what the next level milestone gives you.
     */
    private void roadmap(GuiGraphics g, ShinobiData d, int mx, int my) {
        int x0 = CX + 2, w = CW - 4, y = 236;
        int cap = com.tylermessick.shinobipath.core.Rank.LEVEL_CAP;
        g.fill(x0, y, x0 + w, y + 3, 0xFF8A7A62);
        int done = Math.round((Math.min(d.level, cap) - 1) / (float) (cap - 1) * w);
        g.fill(x0, y, x0 + done, y + 3, 0xFFB0802A);
        for (int lv = Perks.EVERY; lv <= cap; lv += Perks.EVERY) {
            int x = x0 + Math.round((lv - 1) / (float) (cap - 1) * w);
            boolean exam = lv % 10 == 0 && lv <= 50;
            g.fill(x, y - (exam ? 4 : 2), x + 1, y + 3 + (exam ? 4 : 2), exam ? 0xFFB02A1A : 0xFF5A4A32);
        }
        int me = x0 + done;
        g.fill(me - 1, y - 5, me + 2, y + 8, 0xFF1A120A);
        // next milestone: the next level that brings a node, a tree row, new jutsu or an exam
        int lvl = d.level;
        Component next = null;
        for (int lv = lvl + 1; lv <= cap && next == null; lv++) {
            java.util.List<String> parts = new java.util.ArrayList<>();
            if (lv % Perks.EVERY == 0) parts.add(net.minecraft.client.resources.language.I18n.get("perk.shinobipath.road.node"));
            for (int r = 0; r < 4; r++) if (Perks.ROW_LEVEL[r] == lv) parts.add(net.minecraft.client.resources.language.I18n.get("perk.shinobipath.road.row", r + 1));
            int jutsu = jutsuAt(d, lv);
            if (jutsu > 0) parts.add(net.minecraft.client.resources.language.I18n.get("perk.shinobipath.road.jutsu", jutsu));
            if (lv == d.rank.examLevel() && d.rank != com.tylermessick.shinobipath.core.Rank.KAGE) parts.add(net.minecraft.client.resources.language.I18n.get("perk.shinobipath.road.exam"));
            if (!parts.isEmpty()) next = Component.translatable("perk.shinobipath.road.next", lv, String.join(", ", parts));
        }
        if (next == null) next = Component.translatable("perk.shinobipath.road.max");
        Ui.fit(g, font, next, x0, y + 10, w, Parchment.INK);
        Ui.fit(g, font, Component.translatable("perk.shinobipath.road.you", d.level, cap), x0, y - 13, w, Parchment.INK_SOFT);
    }

    /** How many jutsu open at exactly this level for you (blocked only by level now). */
    private int jutsuAt(ShinobiData d, int lv) {
        var access = minecraft.level.registryAccess();
        int n = 0;
        for (var j : com.tylermessick.shinobipath.data.SpRegistries.jutsu(access)) {
            if (j.rankReq().unlockLevel() != lv) continue;
            if ("level".equals(com.tylermessick.shinobipath.move.Jutsus.learnBlock(access, d, j))) n++;
        }
        return n;
    }

    /** "+10%", "-30%", "+4" shown inside a node. */
    static String shortAmount(Perks.Node n) {
        if (n.effect().equals("hp")) return "+" + Math.round(n.amount()) + "\u2665";
        int pct = Math.round(n.amount() * 100);
        return switch (n.effect()) {
            case "dmg", "cap", "chakra_max", "regen", "charge", "xp", "ryo", "mastery" -> "+" + pct + "%";
            default -> "-" + pct + "%";
        };
    }

    static Component describe(Perks.Node n) {
        String amt = n.effect().equals("hp") ? Integer.toString(Math.round(n.amount())) : Integer.toString(Math.round(n.amount() * 100));
        Component scope = Component.translatable("perk.shinobipath.scope." + n.tree());
        if (n.effect().equals("cap")) return Component.translatable("perk.shinobipath.cap." + n.tree(), amt);
        return Component.translatable("perk.shinobipath.eff." + n.effect(), amt, scope);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (Keys.SKILL_TREE.matches(key, scan)) { onClose(); return true; }
        return super.keyPressed(key, scan, mods);
    }
}
