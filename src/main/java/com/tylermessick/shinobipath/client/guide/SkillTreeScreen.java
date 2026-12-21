package com.tylermessick.shinobipath.client.guide;

import com.mojang.blaze3d.systems.RenderSystem;
import com.tylermessick.shinobipath.client.input.Keys;
import com.tylermessick.shinobipath.client.screen.PanelScreen;
import com.tylermessick.shinobipath.client.screen.Parchment;
import com.tylermessick.shinobipath.client.screen.Ui;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.Perks;
import com.tylermessick.shinobipath.core.Rank;
import com.tylermessick.shinobipath.core.ShinobiData;
import com.tylermessick.shinobipath.core.Stat;
import com.tylermessick.shinobipath.data.JutsuDef;
import com.tylermessick.shinobipath.data.SpRegistries;
import com.tylermessick.shinobipath.net.C2SAction;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * Skill trees (Y), drawn as a dark night scroll. Top left: a tab per tree (and one for stats). Left: the node under the
 * mouse or the one clicked, with its art, what it does, what it needs and the Learn button. Right: the tree as a hex
 * graph round its hub: three stat branches out to the left and the tree's jutsu as a gold chain round the right.
 * Top right: node points (one a level), jutsu points (one every 5 levels) and the XP to the next level.
 */
public final class SkillTreeScreen extends PanelScreen {
    private static final int W = 480, H = 270, LX = 16, LW = 158, GX = 320, GY = 150, R = 13, S = 19;
    private static final float SQ3 = 1.7320508f;
    private static final int BG = 0xF20B0E13, INK_W = 0xFFE8EEF2, INK_S = 0xFF8C9BA8, GOLD = 0xFFE8C040, LOCK_RIM = 0xFF3A444E, LOCK_FILL = 0xFF141A20;
    private static final String STATS = "stats";
    private String tab = "chakra";
    private String selected, hovered;
    private boolean forced;

    public SkillTreeScreen() {
        super(Component.translatable("screen.shinobipath.skill_tree"), W, H);
    }

    @Override
    protected boolean parchment() { return false; }

    @Override
    protected void init() {
        super.init();
        if (forced) return;
        ShinobiData d = data();
        var access = minecraft.level.registryAccess();
        for (Perks.Tree t : Perks.TREES) {
            if (Perks.treeLock(d, t.id()) != null) continue;
            if (Perks.jutsuPoints(d) > 0) for (Perks.JNode j : Perks.jutsuNodes(access, t.id())) {
                var def = SpRegistries.jutsu(access, j.jutsu());
                if (def.isPresent() && Perks.jutsuBlock(access, d, def.get()) == null) { tab = t.id(); return; }
            }
        }
        if (!d.elements.isEmpty()) tab = d.elements.get(0).name().toLowerCase(java.util.Locale.ROOT);
    }

    /** Opens on a given tree (tests). */
    public SkillTreeScreen open(String tree) { this.tab = tree; this.forced = true; return this; }

    private ShinobiData data() { return minecraft.player.getData(ModAttachments.SHINOBI); }

    private static int hx(int q, int r) { return GX + Math.round(S * SQ3 * (q + r / 2f)); }
    private static int hy(int r) { return GY + Math.round(S * 1.5f * r); }

    @Override
    protected void draw(GuiGraphics g, int mx, int my, float partial) {
        ShinobiData d = data();
        Perks.Tree tree = Perks.tree(tab);
        int accent = tree != null ? 0xFF000000 | tree.color() : GOLD;
        frame(g, accent);
        hovered = null;

        // ---- header and tabs
        g.drawString(font, Component.translatable("screen.shinobipath.skill_tree").getString().toUpperCase(java.util.Locale.ROOT), LX, 13, INK_W, false);
        int tx = LX, ty = 26;
        for (Perks.Tree t : Perks.TREES) {
            tabIcon(g, tx, ty, t, mx, my, d);
            tx += 19;
        }
        boolean onS = tab.equals(STATS);
        g.fill(tx, ty, tx + 16, ty + 16, onS ? 0xFF2A3440 : 0xFF151B22);
        Ui.rim(g, tx, ty, 16, 16, onS ? INK_W : LOCK_RIM);
        Ui.fitCentered(g, font, Component.literal("\u2726"), tx + 8, ty + 4, 14, d.statPoints > 0 ? GOLD : INK_S);
        if (d.statPoints > 0) g.fill(tx + 12, ty, tx + 16, ty + 4, GOLD);
        if (Parchment.in(mx, my, tx, ty, 16, 16)) hovered = "tree:" + STATS;
        click(tx, ty, 16, 16, () -> { tab = STATS; selected = null; clickSound(); });

        // ---- top right: points
        String np = Component.translatable("perk.shinobipath.node_points").getString().toUpperCase(java.util.Locale.ROOT);
        String jp = Component.translatable("perk.shinobipath.jutsu_points").getString().toUpperCase(java.util.Locale.ROOT);
        big(g, np + ": ", Integer.toString(Perks.points(d)), W - 16, 12, INK_W, accent);
        big(g, jp + ": ", Integer.toString(Perks.jutsuPoints(d)), W - 16, 28, INK_W, GOLD);
        long need = d.level >= Rank.LEVEL_CAP ? 0 : Rank.xpFor(d.level) - d.xp;
        int nj = Perks.nextJutsuLevel(d);
        Component sub = d.level >= Rank.LEVEL_CAP ? Component.translatable("perk.shinobipath.road.max")
                : Component.translatable("perk.shinobipath.xp_next", Math.max(0, need), nj < 0 ? Rank.LEVEL_CAP : nj);
        Ui.fitRight(g, font, sub, W - 16, 45, 230, INK_S);

        if (onS) drawStats(g, d, mx, my);
        else if (tree != null) drawTree(g, d, tree, mx, my);

        drawDetail(g, d, mx, my);

        // ---- bottom left: level road and reset
        road(g, d);
        boolean canReset = Perks.spent(d) > 0;
        Component rs = Component.translatable("perk.shinobipath.reset", Perks.RESET_RYO);
        int rw = font.width(rs) + 10;
        boolean hov = Parchment.in(mx, my, LX, H - 22, rw, 12);
        g.fill(LX, H - 22, LX + rw, H - 10, hov && canReset ? 0xFF2A3440 : 0xFF151B22);
        Ui.rim(g, LX, H - 22, rw, 12, canReset ? LOCK_RIM : 0xFF22282E);
        g.drawString(font, rs, LX + 5, H - 20, canReset ? INK_S : 0xFF4A545C, false);
        if (canReset) click(LX, H - 22, rw, 12, () -> { Keys.send(C2SAction.of("perk_reset")); clickSound(); });
    }

    // ------------------------------------------------------------------ frame

    private void frame(GuiGraphics g, int accent) {
        g.fill(0, 0, W, H, BG);
        // a faint hex lattice behind everything
        for (int r = -8; r <= 8; r++) for (int q = -14; q <= 14; q++) {
            int x = hx(q, r) - 60, y = hy(r);
            if (x < 6 || x > W - 6 || y < 10 || y > H - 10) continue;
            g.fill(x, y, x + 1, y + 1, 0x1CFFFFFF);
        }
        // scroll rods top and bottom, lit in the tree's colour in the middle
        for (int y : new int[]{2, H - 5}) {
            g.fill(0, y, W, y + 3, 0xFF2A1E12);
            g.fill(0, y + 1, W, y + 2, 0xFF5A4028);
            g.fill(W / 2 - 140, y + 1, W / 2 + 140, y + 2, (accent & 0xFFFFFF) | 0xA0000000);
            g.fill(-4, y - 2, 4, y + 5, 0xFF3A2A18);
            g.fill(W - 4, y - 2, W + 4, y + 5, 0xFF3A2A18);
        }
        g.fill(0, 5, 1, H - 5, 0xFF1E2630);
        g.fill(W - 1, 5, W, H - 5, 0xFF1E2630);
    }

    private void big(GuiGraphics g, String label, String value, int right, int y, int labelCol, int valueCol) {
        int vw = font.width(value) * 2;
        g.pose().pushPose();
        g.pose().translate(right - vw, y - 3, 0);
        g.pose().scale(2f, 2f, 1f);
        g.drawString(font, value, 0, 0, valueCol, false);
        g.pose().popPose();
        g.drawString(font, label, right - vw - 2 - font.width(label), y + 2, labelCol, false);
    }

    private void tabIcon(GuiGraphics g, int x, int y, Perks.Tree t, int mx, int my, ShinobiData d) {
        boolean on = t.id().equals(tab);
        boolean locked = Perks.treeLock(d, t.id()) != null;
        g.fill(x, y, x + 16, y + 16, 0xFF000000 | Ui.mul(t.color(), on ? 0.35f : 0.12f));
        RenderSystem.enableBlend();
        if (locked) RenderSystem.setShaderColor(0.35f, 0.35f, 0.35f, 1f);
        g.blit(Ui.artTex(t.icon()), x + 1, y + 1, 14, 14, 0f, 0f, 32, 32, 32, 32);
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        Ui.rim(g, x, y, 16, 16, on ? 0xFF000000 | Ui.lighten(t.color(), 0.4f) : LOCK_RIM);
        if (on) g.fill(x, y + 17, x + 16, y + 19, 0xFF000000 | t.color());
        if (!locked && ready(d, t.id())) g.fill(x + 12, y, x + 16, y + 4, GOLD);
        if (Parchment.in(mx, my, x, y, 16, 16)) hovered = "tree:" + t.id();
        String id = t.id();
        click(x, y, 16, 16, () -> { tab = id; selected = null; clickSound(); });
    }

    private boolean ready(ShinobiData d, String tree) {
        for (Perks.Node n : Perks.nodes(tree)) if (Perks.block(d, n.id()) == null) return true;
        if (Perks.jutsuPoints(d) <= 0) return false;
        var access = minecraft.level.registryAccess();
        for (Perks.JNode j : Perks.jutsuNodes(access, tree)) {
            var def = SpRegistries.jutsu(access, j.jutsu());
            if (def.isPresent() && Perks.jutsuBlock(access, d, def.get()) == null) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ the tree

    private void drawTree(GuiGraphics g, ShinobiData d, Perks.Tree t, int mx, int my) {
        var access = minecraft.level.registryAccess();
        int col = t.color();
        List<Perks.Node> nodes = Perks.nodes(t.id());
        List<Perks.JNode> jn = Perks.jutsuNodes(access, t.id());
        // links first, under the nodes
        for (Perks.Node n : nodes) {
            Perks.Node p = n.parent() == null ? null : Perks.NODES.get(n.parent());
            int px = p == null ? GX : hx(p.q(), p.r()), py = p == null ? GY : hy(p.r());
            boolean lit = p == null || d.perks.contains(p.id());
            link(g, px, py, hx(n.q(), n.r()), hy(n.r()), lit ? 0xD0000000 | col : 0x70506070);
        }
        for (int i = 0; i < jn.size(); i++) {
            Perks.JNode j = jn.get(i);
            int px = i == 0 ? GX : hx(jn.get(i - 1).q(), jn.get(i - 1).r()), py = i == 0 ? GY : hy(jn.get(i - 1).r());
            boolean lit = i == 0 || d.learned.contains(jn.get(i - 1).jutsu());
            link(g, px, py, hx(j.q(), j.r()), hy(j.r()), lit ? 0xD0E8C040 : 0x70605A48);
        }
        // hub
        float pulse = 0.5f + 0.5f * (float) Math.sin(time * 0.15f);
        hex(g, GX, GY, R + 6, (0x40 << 24) | col);
        hex(g, GX, GY, R + 4, 0xFF000000 | Ui.lighten(col, 0.35f));
        hex(g, GX, GY, R + 2, 0xFF000000 | Ui.mul(col, 0.3f));
        RenderSystem.enableBlend();
        g.blit(Ui.artTex(t.icon()), GX - 11, GY - 11, 22, 22, 0f, 0f, 32, 32, 32, 32);
        String lock = Perks.treeLock(d, t.id());
        if (lock != null) Ui.fitCentered(g, font, Component.translatable(lock), GX, H - 58, 250, 0xFFE06050);
        if (Math.abs(mx - GX) <= R && Math.abs(my - GY) <= R) hovered = "tree:" + t.id();
        // stat nodes
        for (Perks.Node n : nodes) {
            int x = hx(n.q(), n.r()), y = hy(n.r());
            boolean owned = d.perks.contains(n.id());
            boolean ready = Perks.block(d, n.id()) == null;
            node(g, x, y, owned, ready, false, col, ("node:" + n.id()).equals(selected), pulse);
            int tc = owned ? INK_W : ready ? GOLD : 0xFF5A6670;
            Ui.fitCentered(g, font, Component.literal(SkillText.shortAmount(n)), x, y - 4, 2 * R - 6, tc);
            g.drawString(font, Integer.toString(n.cost()), x - R - 2, y + R - 8, ready || owned ? 0xFF000000 | Ui.lighten(col, 0.3f) : 0xFF4A545C, false);
            hit(x, y, "node:" + n.id(), mx, my);
        }
        // jutsu nodes
        for (Perks.JNode j : jn) {
            int x = hx(j.q(), j.r()), y = hy(j.r());
            var def = SpRegistries.jutsu(access, j.jutsu());
            if (def.isEmpty()) continue;
            boolean owned = d.learned.contains(j.jutsu());
            boolean ready = Perks.jutsuBlock(access, d, def.get()) == null;
            node(g, x, y, owned, ready, true, col, ("jutsu:" + j.jutsu()).equals(selected), pulse);
            RenderSystem.enableBlend();
            if (!owned && !ready) RenderSystem.setShaderColor(0.4f, 0.4f, 0.4f, 1f);
            g.blit(Ui.artTex(j.jutsu()), x - 8, y - 8, 16, 16, 0f, 0f, 32, 32, 32, 32);
            RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
            int lv = def.get().rankReq().unlockLevel();
            g.drawString(font, Integer.toString(lv), x + R - 3, y + R - 8, d.level >= lv ? GOLD : 0xFF6A6050, false);
            hit(x, y, "jutsu:" + j.jutsu(), mx, my);
        }
        // bottom right: the tree's name and progress
        int owned = 0;
        for (Perks.Node n : nodes) if (d.perks.contains(n.id())) owned++;
        for (Perks.JNode j : jn) if (d.learned.contains(j.jutsu())) owned++;
        String name = Component.translatable("perk.shinobipath.tree." + t.id()).getString().toUpperCase(java.util.Locale.ROOT);
        g.pose().pushPose();
        g.pose().translate(W - 16 - font.width(name) * 1.5f, H - 40, 0);
        g.pose().scale(1.5f, 1.5f, 1f);
        g.drawString(font, name, 0, 0, INK_W, false);
        g.pose().popPose();
        g.fill(W - 150, H - 26, W - 16, H - 25, 0xFF000000 | col);
        Ui.fitRight(g, font, Component.literal(owned + " / " + (nodes.size() + jn.size())), W - 16, H - 22, 80, 0xFFE89A40);
    }

    private void hit(int x, int y, String key, int mx, int my) {
        if (Math.abs(mx - x) <= R - 2 && Math.abs(my - y) <= R - 2) hovered = key;
        click(x - R + 3, y - R + 3, 2 * R - 6, 2 * R - 6, () -> { selected = key; clickSound(); });
    }

    private void node(GuiGraphics g, int x, int y, boolean owned, boolean ready, boolean jutsu, int col, boolean sel, float pulse) {
        int rim, fill;
        if (owned) {
            hex(g, x, y, R + 3, (0x38 << 24) | (jutsu ? 0xF0D060 : col));
            rim = jutsu ? 0xFFF0D060 : 0xFF000000 | Ui.lighten(col, 0.35f);
            fill = jutsu ? 0xFF4A3A14 : 0xFF000000 | Ui.mul(col, 0.4f);
        } else if (ready) {
            int a = (int) (0x30 + 0x50 * pulse);
            hex(g, x, y, R + 3, (a << 24) | (jutsu ? 0xE8C040 : Ui.lighten(col, 0.2f)));
            rim = jutsu ? GOLD : 0xFF000000 | Ui.lighten(col, 0.2f);
            fill = 0xFF18212A;
        } else {
            rim = LOCK_RIM;
            fill = LOCK_FILL;
        }
        if (sel) hex(g, x, y, R + 2, 0xFFFFFFFF);
        hex(g, x, y, R, rim);
        hex(g, x, y, R - 2, fill);
    }

    /** A pointy-topped hex of radius r, filled row by row. */
    static void hex(GuiGraphics g, int cx, int cy, int r, int argb) {
        for (int dy = -r; dy < r; dy++) {
            float ay = Math.abs(dy + 0.5f);
            float w = ay <= r / 2f ? r * SQ3 / 2f : (r - ay) * SQ3;
            int hw = Math.round(w);
            if (hw <= 0) continue;
            g.fill(cx - hw, cy + dy, cx + hw, cy + dy + 1, argb);
        }
    }

    static void link(GuiGraphics g, int x0, int y0, int x1, int y1, int argb) {
        int steps = Math.max(1, Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0)));
        for (int i = 0; i <= steps; i++) {
            int x = x0 + (x1 - x0) * i / steps, y = y0 + (y1 - y0) * i / steps;
            g.fill(x - 1, y - 1, x + 1, y + 1, argb);
        }
    }

    // ------------------------------------------------------------------ left panel

    private void drawDetail(GuiGraphics g, ShinobiData d, int mx, int my) {
        String key = hovered != null && !hovered.startsWith("tree:") ? hovered : selected;
        if (hovered != null && hovered.startsWith("tree:")) key = null;
        int y = 52;
        var access = minecraft.level.registryAccess();
        if (key == null) {
            String treeId = hovered != null && hovered.startsWith("tree:") ? hovered.substring(5) : tab;
            Perks.Tree t = Perks.tree(treeId);
            String title = t == null ? Component.translatable("screen.shinobipath.stats", d.statPoints).getString()
                    : Component.translatable("perk.shinobipath.tree." + treeId).getString();
            g.drawString(font, title, LX, y, INK_W, false);
            y += 13;
            if (t != null) {
                artBox(g, t.icon(), LX, y, t.color(), Perks.treeLock(d, treeId) == null);
                y += 76;
                String lock = Perks.treeLock(d, treeId);
                if (lock != null) y += Ui.fitBox(g, font, Component.translatable(lock), LX, y, LW, 20, 0xFFE06050) + 3;
                Ui.fitBox(g, font, Component.translatable("perk.shinobipath.desc." + treeId), LX, y, LW, 60, INK_S);
            } else {
                Ui.fitBox(g, font, Component.translatable("perk.shinobipath.how_text", Perks.JUTSU_EVERY), LX, y, LW, 130, INK_S);
            }
            return;
        }
        boolean jutsu = key.startsWith("jutsu:");
        String id = key.substring(key.indexOf(':') + 1);
        if (jutsu) {
            var def = SpRegistries.jutsu(access, id);
            if (def.isEmpty()) return;
            JutsuDef j = def.get();
            boolean owned = d.learned.contains(id);
            String why = Perks.jutsuBlock(access, d, j);
            Ui.fit(g, font, Component.translatable(j.langKey()), LX, y, LW - 50, INK_W);
            Ui.fitRight(g, font, Component.translatable("perk.shinobipath.cost_jutsu"), LX + LW, y, 50, GOLD);
            y += 13;
            artBox(g, id, LX, y, Ui.tint(j), owned || why == null);
            y += 76;
            y += Ui.fitBox(g, font, Component.translatable(j.langKey() + ".desc"), LX, y, LW, 38, INK_S) + 3;
            int lv = j.rankReq().unlockLevel();
            g.drawString(font, Component.translatable("perk.shinobipath.jutsu_level", lv), LX, y, d.level >= lv ? INK_S : 0xFFE06050, false);
            y += 12;
            learnButton(g, y, owned, why, lv, Perks.JUTSU + id, mx, my);
        } else {
            Perks.Node n = Perks.NODES.get(id);
            if (n == null) return;
            Perks.Tree t = Perks.tree(n.tree());
            boolean owned = d.perks.contains(id);
            String why = Perks.block(d, id);
            Ui.fit(g, font, Component.translatable("perk.shinobipath." + id), LX, y, LW - 50, INK_W);
            Ui.fitRight(g, font, Component.translatable("perk.shinobipath.cost", n.cost()), LX + LW, y, 50, 0xFF000000 | Ui.lighten(t.color(), 0.3f));
            y += 13;
            g.fill(LX, y, LX + LW, y + 72, 0xFF0F151B);
            Ui.rim(g, LX, y, LW, 72, 0xFF000000 | Ui.mul(t.color(), 0.6f));
            RenderSystem.enableBlend();
            RenderSystem.setShaderColor(0.22f, 0.22f, 0.22f, 1f);
            g.blit(Ui.artTex(t.icon()), LX + LW / 2 - 34, y + 2, 68, 68, 0f, 0f, 32, 32, 32, 32);
            RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
            hex(g, LX + LW / 2, y + 36, 27, 0xFF000000 | Ui.lighten(t.color(), 0.3f));
            hex(g, LX + LW / 2, y + 36, 24, owned ? 0xFF000000 | Ui.mul(t.color(), 0.45f) : 0xFF18212A);
            String amt = SkillText.shortAmount(n);
            g.pose().pushPose();
            g.pose().translate(LX + LW / 2f - font.width(amt), y + 29, 0);
            g.pose().scale(2f, 2f, 1f);
            g.drawString(font, amt, 0, 0, INK_W, false);
            g.pose().popPose();
            y += 76;
            y += Ui.fitBox(g, font, SkillText.describe(n), LX, y, LW, 38, INK_S) + 3;
            g.drawString(font, Component.translatable("perk.shinobipath.node_level", n.level()), LX, y, d.level >= n.level() ? INK_S : 0xFFE06050, false);
            y += 12;
            learnButton(g, y, owned, why, n.level(), id, mx, my);
        }
    }

    private void artBox(GuiGraphics g, String art, int x, int y, int rgb, boolean lit) {
        g.fill(x, y, x + LW, y + 72, 0xFF0F151B);
        Ui.rim(g, x, y, LW, 72, 0xFF000000 | Ui.mul(rgb, lit ? 0.8f : 0.4f));
        for (int i = 0; i < 4; i++) g.fill(x + 1 + i * 8, y + 1 + i * 4, x + LW - 1 - i * 8, y + 71 - i * 4, ((lit ? 0x12 : 0x06) << 24) | (rgb & 0xFFFFFF));
        RenderSystem.enableBlend();
        if (!lit) RenderSystem.setShaderColor(0.45f, 0.45f, 0.45f, 1f);
        g.blit(Ui.artTex(art), x + LW / 2 - 32, y + 4, 64, 64, 0f, 0f, 32, 32, 32, 32);
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
    }

    private void learnButton(GuiGraphics g, int y, boolean owned, String why, int level, String send, int mx, int my) {
        if (owned) {
            g.drawString(font, Component.translatable("perk.shinobipath.owned"), LX, y + 2, 0xFF7AD08A, false);
            return;
        }
        if (why != null) {
            Ui.fitBox(g, font, Component.translatable(why, level), LX, y, LW, 20, 0xFFE06050);
            return;
        }
        boolean hov = Parchment.in(mx, my, LX, y, LW, 16);
        g.fill(LX, y, LX + LW, y + 16, hov ? 0xFF3A3010 : 0xFF241E0C);
        Ui.rim(g, LX, y, LW, 16, GOLD);
        Ui.fitCentered(g, font, Component.translatable("perk.shinobipath.learn"), LX + LW / 2, y + 4, LW - 6, GOLD);
        click(LX, y, LW, 16, () -> { Keys.send(C2SAction.of("perk", send, 0)); clickSound(); });
    }

    // ------------------------------------------------------------------ stats tab

    private void drawStats(GuiGraphics g, ShinobiData d, int mx, int my) {
        int x = 196, y = 62, w = 268;
        g.drawString(font, Component.translatable("screen.shinobipath.stats", d.statPoints), x, y, d.statPoints > 0 ? GOLD : INK_W, false);
        y += 13;
        for (Stat s : Stat.values()) {
            g.fill(x, y, x + w, y + 20, 0xC0141A21);
            Ui.rim(g, x, y, w, 20, 0xFF26303A);
            g.drawString(font, Component.translatable(s.langKey()), x + 5, y + 2, INK_W, false);
            Ui.fit(g, font, Component.translatable("stat.shinobipath." + s.key() + ".desc"), x + 5, y + 11, w - 60, INK_S);
            Ui.fitRight(g, font, Component.literal(Integer.toString(d.stat(s))), x + w - 26, y + 6, 30, INK_W);
            boolean can = d.statPoints > 0;
            boolean hov = can && Parchment.in(mx, my, x + w - 20, y + 3, 15, 14);
            g.fill(x + w - 20, y + 3, x + w - 5, y + 17, hov ? 0xFF3A3010 : 0xFF1A2028);
            Ui.rim(g, x + w - 20, y + 3, 15, 14, can ? GOLD : LOCK_RIM);
            Ui.fitCentered(g, font, Component.literal("+"), x + w - 12, y + 6, 10, can ? GOLD : 0xFF4A545C);
            if (can) click(x + w - 20, y + 3, 15, 14, () -> { Keys.send(C2SAction.of("spend_stat", s.key(), hasShiftDown() ? 5 : 1)); clickSound(); });
            y += 22;
        }
        g.drawString(font, Component.translatable("perk.shinobipath.stat_hint"), x, y + 2, INK_S, false);
    }

    // ------------------------------------------------------------------ level road

    private void road(GuiGraphics g, ShinobiData d) {
        int x0 = LX, w = LW, y = H - 36;
        int cap = Rank.LEVEL_CAP;
        Ui.fit(g, font, Component.translatable("perk.shinobipath.road.you", d.level, cap), x0, y - 11, w, INK_S);
        g.fill(x0, y, x0 + w, y + 3, 0xFF26303A);
        int done = Math.round((Math.min(d.level, cap) - 1) / (float) (cap - 1) * w);
        g.fill(x0, y, x0 + done, y + 3, GOLD);
        for (int lv = Perks.JUTSU_EVERY; lv <= cap; lv += Perks.JUTSU_EVERY) {
            int x = x0 + Math.round((lv - 1) / (float) (cap - 1) * w);
            boolean exam = lv % 10 == 0 && lv <= 50;
            g.fill(x, y - (exam ? 4 : 2), x + 1, y + 3 + (exam ? 4 : 2), exam ? 0xFFE06050 : 0xFF6A7682);
        }
        g.fill(x0 + done - 1, y - 5, x0 + done + 2, y + 8, INK_W);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (Keys.SKILL_TREE.matches(key, scan)) { onClose(); return true; }
        return super.keyPressed(key, scan, mods);
    }

    /** Text helpers: the amount shown inside a node and a node's description. */
    static final class SkillText {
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
    }
}
