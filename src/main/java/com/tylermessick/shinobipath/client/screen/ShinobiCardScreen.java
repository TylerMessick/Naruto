package com.tylermessick.shinobipath.client.screen;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.client.ClientNet;
import com.tylermessick.shinobipath.client.input.Keys;
import com.tylermessick.shinobipath.core.Element;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.Rank;
import com.tylermessick.shinobipath.core.ShinobiData;
import com.tylermessick.shinobipath.core.Stat;
import com.tylermessick.shinobipath.data.JutsuDef;
import com.tylermessick.shinobipath.data.SpRegistries;
import com.tylermessick.shinobipath.move.Jutsus;
import com.tylermessick.shinobipath.net.C2SAction;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Shinobi Card (K, GDD: Screens). Left: your character, rank, XP and chakra bars, Ryo and village. Middle: stats and
 * stat point spending, taijutsu style. Right: elements (with the element pick when a slot is open) and rare ability.
 * Bottom: every jutsu you have equipped, shown as its painting (loadout, then the Rare bar).
 */
public final class ShinobiCardScreen extends PanelScreen {
    private static boolean modelFailed;

    public ShinobiCardScreen() {
        super(Component.translatable("screen.shinobipath.card"), 404, 262);
    }

    ShinobiData data() {
        return minecraft.player.getData(ModAttachments.SHINOBI);
    }

    @Override
    protected void draw(GuiGraphics g, int mx, int my, float partial) {
        ShinobiData d = data();
        var access = minecraft.level.registryAccess();
        int hw = Parchment.header(g, font, title, 8, 8, 150);
        Ui.fitRight(g, font, Component.literal(minecraft.player.getGameProfile().getName()), pw - 10, 9, pw - 30 - hw, Parchment.INK);

        // ---- left: the character
        int lx = 10, lw = 110;
        Ui.well(g, lx, 24, lw, 112);
        model(g, lx + lw / 2, 130, mx, my);
        g.pose().translate(0, 6, 0);
        Ui.fit(g, font, Component.translatable("screen.shinobipath.rank_line", Component.translatable(d.rank.langKey()), d.level), lx, 140, lw, Parchment.INK);
        long need = d.rank.xpToNext(Math.min(d.level, Rank.MAX_LEVEL - 1));
        boolean capped = d.level >= Rank.MAX_LEVEL;
        Ui.bar(g, lx, 151, lw, 7, capped ? 1f : need <= 0 ? 0f : d.xp / (float) need, 0xB0802A);
        Ui.fit(g, font, capped ? Component.translatable("screen.shinobipath.xp_ready", d.xp) : Component.translatable("screen.shinobipath.xp_line", d.xp, need), lx, 160, lw, Parchment.INK_SOFT);
        Ui.bar(g, lx, 171, lw, 7, ClientNet.maxChakra <= 0 ? 0f : d.chakra / ClientNet.maxChakra, 0x3A8AE8);
        Ui.fit(g, font, Component.translatable("screen.shinobipath.chakra_line", Math.round(d.chakra), Math.round(ClientNet.maxChakra)), lx, 180, lw, Parchment.INK_SOFT);
        Ui.fit(g, font, Component.translatable("screen.shinobipath.ryo", d.ryo), lx, 192, lw, 0xFF8A5A10);
        Component village = d.village.isEmpty() ? Component.translatable("screen.shinobipath.no_village") : Component.translatable("village.shinobipath." + d.village);
        Ui.fit(g, font, village, lx, 202, lw, Parchment.INK_SOFT);

        g.pose().translate(0, -6, 0);

        // ---- middle: stats and style
        int sx = 130, sw = 132;
        Parchment.header(g, font, Component.translatable("screen.shinobipath.stats", d.statPoints), sx - 2, 24, sw + 2);
        for (int i = 0; i < Stat.values().length; i++) {
            Stat s = Stat.values()[i];
            int ry = 40 + i * 15;
            if ((i & 1) == 0) g.fill(sx - 2, ry - 2, sx + sw, ry + 11, 0x12000000);
            Ui.fit(g, font, Component.translatable(s.langKey()), sx, ry, 84, Parchment.INK);
            Ui.fitRight(g, font, Component.literal(Integer.toString(d.stat(s))), sx + 112, ry, 26, Parchment.INK);
            Ui.button(g, font, Component.literal("+"), sx + 117, ry - 2, 13, 12, mx, my, d.statPoints > 0, false);
            if (d.statPoints > 0) click(sx + 117, ry - 2, 13, 12, () -> { Keys.send(C2SAction.of("spend_stat", s.key(), hasShiftDown() ? 5 : 1)); clickSound(); });
        }
        Parchment.header(g, font, Component.translatable("screen.shinobipath.style"), sx - 2, 166, sw + 2);
        int bx = sx, by = 181;
        for (String s : d.styles) {
            Component c = Component.translatable("style.shinobipath." + s);
            int w = Math.min(sw, font.width(c) + 8);
            if (bx + w > sx + sw) { bx = sx; by += 14; }
            if (by > 200) break;
            Ui.button(g, font, c, bx, by, w, 12, mx, my, true, s.equals(d.style));
            click(bx, by, w, 12, () -> { Keys.send(C2SAction.of("style", s, 0)); clickSound(); });
            bx += w + 3;
        }

        // ---- right: elements and rare ability
        int rx = 272, rw = 122, ry = 24;
        Parchment.header(g, font, Component.translatable("screen.shinobipath.elements", d.elements.size(), d.elementSlots()), rx - 2, ry, rw + 2);
        ry += 16;
        for (Element e : d.elements) {
            g.fill(rx, ry, rx + 8, ry + 8, 0xFF2A1E12);
            g.fill(rx + 1, ry + 1, rx + 7, ry + 7, 0xFF000000 | e.mid);
            Ui.fit(g, font, Component.translatable(e.langKey()), rx + 12, ry, rw - 12, Parchment.INK);
            ry += 11;
        }
        if (d.elements.size() < d.elementSlots()) {
            Ui.fit(g, font, Component.translatable("screen.shinobipath.pick_element"), rx, ry, rw, Parchment.INK_SOFT);
            ry += 11;
            int n = 0;
            for (Element e : Element.BASE) {
                if (d.elements.contains(e)) continue;
                int ex = rx + (n % 3) * 41, ey = ry + (n / 3) * 14;
                boolean hover = Parchment.in(mx, my, ex, ey, 39, 12);
                g.fill(ex, ey, ex + 39, ey + 12, 0xFF2A1E12);
                g.fill(ex + 1, ey + 1, ex + 38, ey + 11, 0xFF000000 | (hover ? e.light : e.mid));
                Ui.fitCentered(g, font, Component.translatable(e.langKey()), ex + 20, ey + 2, 35, 0xFF101010);
                click(ex, ey, 39, 12, () -> { Keys.send(C2SAction.of("choose_element", e.key(), 0)); clickSound(); });
                n++;
            }
            ry += ((n + 2) / 3) * 14 + 2;
        } else if (d.elementSlots() == 0) {
            ry += Ui.fitBox(g, font, Component.translatable("screen.shinobipath.elements_at_genin"), rx, ry, rw, 30, Parchment.INK_SOFT) + 2;
        }
        ry += 4;
        Parchment.header(g, font, Component.translatable("screen.shinobipath.rare"), rx - 2, ry, rw + 2);
        ry += 15;
        if (d.rare != null) {
            var rd = SpRegistries.rare(access, d.rare);
            Component rn = rd.map(r -> (Component) Component.translatable(r.langKey())).orElse(Component.literal(d.rare.getPath()));
            Ui.fit(g, font, rn, rx, ry, rw, 0xFF6A2A9E);
            String tier = rd.map(r -> r.tier()).orElse("common");
            Ui.fit(g, font, Component.translatable("screen.shinobipath.rare_stage", Component.translatable("tier.shinobipath." + tier), d.rareStage + 1), rx, ry + 11, rw, Parchment.INK_SOFT);
        } else {
            Ui.fitBox(g, font, Component.translatable("screen.shinobipath.rare_at_genin"), rx, ry, rw, 30, Parchment.INK_SOFT);
        }

        // ---- bottom: what you have equipped, as pictures
        List<JutsuDef> eq = new ArrayList<>();
        String[] lo = d.loadout();
        for (int i = 0; i < d.slots() && i < lo.length; i++) if (!lo[i].isEmpty()) SpRegistries.jutsu(access, lo[i]).ifPresent(eq::add);
        int rareFrom = eq.size();
        for (String id : Jutsus.rareJutsu(access, d)) SpRegistries.jutsu(access, id).ifPresent(eq::add);
        JutsuDef hover = null;
        int ex = 10, ey = 222;
        for (int i = 0; i < eq.size() && i < 13; i++) {
            JutsuDef j = eq.get(i);
            if (i == rareFrom && i > 0) ex += 4;
            boolean hv = Parchment.in(mx, my, ex, ey, 20, 20);
            if (hv) hover = j;
            Ui.art(g, j.id(), ex, ey, 20, Ui.tint(j), hv, time + i * 5);
            ex += 22;
        }
        if (eq.isEmpty()) Ui.fit(g, font, Component.translatable("screen.shinobipath.none_equipped"), 10, 228, 280, Parchment.INK_SOFT);
        // panels the card opens (GDD: Village Panel, Summon Contract)
        int tx = pw - 10;
        for (String tab : new String[]{"village", "summons"}) {
            tx -= 46;
            Ui.button(g, font, Component.translatable("screen.shinobipath.tab_" + tab), tx, 225, 44, 14, mx, my, true, false);
            click(tx, 225, 44, 14, () -> { Keys.send(C2SAction.of("panel", tab, 0)); clickSound(); });
            tx -= 3;
        }
        Component foot = hover != null ? Component.translatable(hover.langKey()) : Component.translatable("screen.shinobipath.card_hint");
        Ui.fit(g, font, foot, 10, 247, pw - 20, hover != null ? Parchment.INK : Parchment.INK_SOFT);
    }

    /** Your own character, turning to look at the mouse (drawn the way the inventory draws it). */
    private void model(GuiGraphics g, int cx, int feetY, int mx, int my) {
        if (modelFailed) return;
        LocalPlayer p = minecraft.player;
        float bodyO = p.yBodyRot, yawO = p.getYRot(), pitchO = p.getXRot(), headOO = p.yHeadRotO, headO = p.yHeadRot;
        try {
            float ax = (float) Math.atan((cx - mx) / 40f), ay = (float) Math.atan((feetY - 62 - my) / 40f);
            Quaternionf pose = new Quaternionf().rotateZ((float) Math.PI);
            Quaternionf cam = new Quaternionf().rotateX(ay * 20f * (float) (Math.PI / 180));
            pose.mul(cam);
            p.yBodyRot = 180f + ax * 20f;
            p.setYRot(180f + ax * 40f);
            p.setXRot(-ay * 20f);
            p.yHeadRot = p.getYRot();
            p.yHeadRotO = p.getYRot();
            float s = p.getScale();
            InventoryScreen.renderEntityInInventory(g, cx, feetY - 52, 50f / s, new Vector3f(0, p.getBbHeight() / 2f + 0.0625f * s, 0), pose, cam, p);
        } catch (Throwable t) {
            // another mod's player renderer may not draw in a menu: the card simply goes without the figure
            modelFailed = true;
            ShinobiPath.LOG.warn("Shinobi Card: the character preview is off ({})", t.toString());
        } finally {
            p.yBodyRot = bodyO;
            p.setYRot(yawO);
            p.setXRot(pitchO);
            p.yHeadRotO = headOO;
            p.yHeadRot = headO;
        }
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (Keys.SHINOBI_CARD.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }
}
