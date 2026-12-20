package com.tylermessick.shinobipath.client.screen;

import com.tylermessick.shinobipath.client.ClientNet;
import com.tylermessick.shinobipath.client.input.Keys;
import com.tylermessick.shinobipath.core.Element;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.Rank;
import com.tylermessick.shinobipath.core.ShinobiData;
import com.tylermessick.shinobipath.core.Stat;
import com.tylermessick.shinobipath.data.SpRegistries;
import com.tylermessick.shinobipath.net.C2SAction;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Shinobi Card (K, GDD: Screens): rank, level, stats and stat point spending, rare ability and awakening stage,
 * element affinities (with the element pick when a slot is open), village, Ryo and taijutsu style.
 */
public final class ShinobiCardScreen extends Screen {
    private static final int W = 300, H = 210;

    public ShinobiCardScreen() {
        super(Component.translatable("screen.shinobipath.card"));
    }

    private record Region(int x, int y, int w, int h, Runnable act) {}

    private final java.util.List<Region> regions = new java.util.ArrayList<>();

    ShinobiData data() {
        return minecraft.player.getData(ModAttachments.SHINOBI);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        super.render(g, mx, my, partial);
        regions.clear();
        ShinobiData d = data();
        int x0 = (width - W) / 2, y0 = (height - H) / 2;
        Parchment.panel(g, x0, y0, x0 + W, y0 + H);
        Parchment.header(g, font, Component.translatable("screen.shinobipath.card"), x0 + 8, y0 + 6);
        String name = minecraft.player.getGameProfile().getName();
        Parchment.text(g, font, Component.literal(name), x0 + W - 10 - font.width(name), y0 + 7);

        int y = y0 + 22;
        Parchment.text(g, font, Component.translatable("screen.shinobipath.rank_line", Component.translatable(d.rank.langKey()), d.level), x0 + 10, y);
        long need = d.rank.xpToNext(Math.min(d.level, Rank.MAX_LEVEL - 1));
        Parchment.soft(g, font, Component.literal(d.level >= Rank.MAX_LEVEL ? "XP " + d.xp + "  (exam ready)" : "XP " + d.xp + " / " + need), x0 + 10, y + 10);
        Parchment.soft(g, font, Component.translatable("screen.shinobipath.chakra_line", Math.round(d.chakra), Math.round(ClientNet.maxChakra)), x0 + 10, y + 20);
        Parchment.soft(g, font, Component.translatable("screen.shinobipath.ryo", d.ryo), x0 + 10, y + 30);
        Component village = d.village.isEmpty() ? Component.translatable("screen.shinobipath.no_village") : Component.translatable("village.shinobipath." + d.village);
        Parchment.soft(g, font, village, x0 + 10, y + 40);

        // stats column
        int sx = x0 + 10, sy = y0 + 82;
        Parchment.header(g, font, Component.translatable("screen.shinobipath.stats", d.statPoints), sx - 2, sy - 12);
        for (int i = 0; i < Stat.values().length; i++) {
            Stat s = Stat.values()[i];
            int ry = sy + 2 + i * 13;
            Parchment.text(g, font, Component.translatable(s.langKey()), sx, ry);
            String v = Integer.toString(d.stat(s));
            Parchment.text(g, font, Component.literal(v), sx + 108 - font.width(v), ry);
            Parchment.button(g, font, Component.literal("+"), sx + 112, ry - 2, 12, mx, my, d.statPoints > 0);
            if (d.statPoints > 0) regions.add(new Region(sx + 112, ry - 2, 12, 12, () -> Keys.send(C2SAction.of("spend_stat", s.key(), hasShiftDown() ? 5 : 1))));
        }

        // right column: elements, rare ability, style
        int rx = x0 + 160, ry = y0 + 22;
        Parchment.header(g, font, Component.translatable("screen.shinobipath.elements", d.elements.size(), d.elementSlots()), rx - 2, ry);
        ry += 14;
        for (Element e : d.elements) {
            g.fill(rx, ry + 1, rx + 6, ry + 7, 0xFF000000 | e.mid);
            Parchment.text(g, font, Component.translatable(e.langKey()), rx + 10, ry);
            ry += 10;
        }
        if (d.elements.size() < d.elementSlots()) {
            Parchment.soft(g, font, Component.translatable("screen.shinobipath.pick_element"), rx, ry);
            ry += 11;
            int bx = rx;
            for (Element e : Element.BASE) {
                if (d.elements.contains(e)) continue;
                boolean hover = Parchment.in(mx, my, bx, ry, 24, 12);
                g.fill(bx, ry, bx + 24, ry + 12, 0xFF000000 | (hover ? e.light : e.mid));
                g.drawCenteredString(font, Component.translatable(e.langKey()).getString().substring(0, 2), bx + 12, ry + 2, 0xFF101010);
                regions.add(new Region(bx, ry, 24, 12, () -> Keys.send(C2SAction.of("choose_element", e.key(), 0))));
                bx += 26;
            }
            ry += 16;
        } else if (d.elementSlots() == 0) {
            Parchment.soft(g, font, Component.translatable("screen.shinobipath.elements_at_genin"), rx, ry);
            ry += 12;
        }
        ry += 4;
        Parchment.header(g, font, Component.translatable("screen.shinobipath.rare"), rx - 2, ry);
        ry += 14;
        if (d.rare != null) {
            var rd = SpRegistries.rare(minecraft.level.registryAccess(), d.rare);
            Component rn = rd.map(r -> (Component) Component.translatable(r.langKey())).orElse(Component.literal(d.rare.getPath()));
            Parchment.text(g, font, rn, rx, ry);
            String tier = rd.map(r -> r.tier()).orElse("?");
            Parchment.soft(g, font, Component.translatable("screen.shinobipath.rare_stage", Component.translatable("tier.shinobipath." + tier), d.rareStage + 1), rx, ry + 10);
        } else {
            Parchment.soft(g, font, Component.translatable("screen.shinobipath.rare_at_genin"), rx, ry);
        }
        ry += 26;
        Parchment.header(g, font, Component.translatable("screen.shinobipath.style"), rx - 2, ry);
        ry += 14;
        int bx = rx;
        for (String s : d.styles) {
            Component c = Component.translatable("style.shinobipath." + s);
            int w = font.width(c) + 8;
            boolean on = s.equals(d.style);
            g.fill(bx, ry, bx + w, ry + 12, on ? 0xFF9E2A1E : (Parchment.in(mx, my, bx, ry, w, 12) ? 0xFF8A6A3A : 0xFF6A4A2A));
            g.drawString(font, c, bx + 4, ry + 2, 0xFFF6EAD0, false);
            regions.add(new Region(bx, ry, w, 12, () -> Keys.send(C2SAction.of("style", s, 0))));
            bx += w + 3;
        }
        Parchment.soft(g, font, Component.translatable("screen.shinobipath.card_hint"), x0 + 10, y0 + H - 12);
        // panels the card opens (GDD: Village Panel, Summon Contract)
        int tx = x0 + W - 8;
        for (String tab : new String[]{"summons", "village"}) {
            Component c = Component.translatable("screen.shinobipath.tab_" + tab);
            int tw = font.width(c) + 10;
            tx -= tw;
            Parchment.button(g, font, c, tx, y0 + H - 15, tw, mx, my, true);
            regions.add(new Region(tx, y0 + H - 15, tw, 12, () -> Keys.send(C2SAction.of("panel", tab, 0))));
            tx -= 4;
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        for (Region r : regions) {
            if (Parchment.in(mx, my, r.x(), r.y(), r.w(), r.h())) {
                r.act().run();
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (Keys.SHINOBI_CARD.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
