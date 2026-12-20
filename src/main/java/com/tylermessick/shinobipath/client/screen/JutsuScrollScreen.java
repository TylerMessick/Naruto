package com.tylermessick.shinobipath.client.screen;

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
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Jutsu Scroll (J, GDD: Screens): learned jutsu by element with mastery bars; the loadout (2 to 10 slots by rank) with
 * five presets. Click a jutsu, then a slot, to put it there (right-click a slot to clear it). Hovering a jutsu shows
 * its rank, cost, cooldown, hand signs and mastery tier.
 */
public final class JutsuScrollScreen extends Screen {
    private static final int W = 320, H = 220;
    private String picked;
    private int scroll;

    private record Region(int x, int y, int w, int h, Runnable left, Runnable right) {}

    private final List<Region> regions = new ArrayList<>();

    private net.minecraft.client.gui.components.EditBox search;

    public JutsuScrollScreen() {
        super(Component.translatable("screen.shinobipath.scroll"));
    }

    @Override
    protected void init() {
        // test mode lists every jutsu in the game, so it gets a search box
        if (minecraft.player.getData(ModAttachments.SHINOBI).testMode) {
            int x0 = (width - W) / 2, y0 = (height - H) / 2;
            search = new net.minecraft.client.gui.components.EditBox(font, x0 + 92, y0 + 4, 70, 12, Component.translatable("screen.shinobipath.search"));
            search.setHint(Component.translatable("screen.shinobipath.search"));
            search.setResponder(t -> scroll = 0);
            addRenderableWidget(search);
        } else search = null;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        super.render(g, mx, my, partial);
        regions.clear();
        ShinobiData d = minecraft.player.getData(ModAttachments.SHINOBI);
        var access = minecraft.level.registryAccess();
        int x0 = (width - W) / 2, y0 = (height - H) / 2;
        Parchment.panel(g, x0, y0, x0 + W, y0 + H);
        Parchment.header(g, font, Component.translatable("screen.shinobipath.scroll"), x0 + 8, y0 + 6);

        // learned list, grouped by category
        List<JutsuDef> known = new ArrayList<>();
        if (d.testMode) {
            // test mode: every jutsu in the game, filtered by the search box
            String q = search == null ? "" : search.getValue().trim().toLowerCase(java.util.Locale.ROOT);
            for (JutsuDef j : access.registryOrThrow(SpRegistries.JUTSU))
                if (q.isEmpty() || Component.translatable(j.langKey()).getString().toLowerCase(java.util.Locale.ROOT).contains(q) || j.category().contains(q)) known.add(j);
        } else {
            for (String id : d.learned) SpRegistries.jutsu(access, id).ifPresent(known::add);
            // rare jutsu past the three on the Rare bar can be put in loadout slots too
            List<String> bar = com.tylermessick.shinobipath.move.Jutsus.rareJutsu(access, d);
            for (String id : com.tylermessick.shinobipath.move.Jutsus.rareUnlocked(access, d))
                if (!bar.contains(id)) SpRegistries.jutsu(access, id).ifPresent(known::add);
        }
        known.sort(Comparator.comparing((JutsuDef j) -> order(j.category())).thenComparing(j -> j.rankReq().tier()).thenComparing(JutsuDef::id));
        int lx = x0 + 10, ly = y0 + 24, rows = 12;
        JutsuDef hover = null;
        for (int i = scroll; i < known.size() && i < scroll + rows; i++) {
            JutsuDef j = known.get(i);
            int ry = ly + (i - scroll) * 15;
            boolean sel = j.id().equals(picked);
            boolean hv = Parchment.in(mx, my, lx, ry, 150, 14);
            if (hv) hover = j;
            g.fill(lx, ry, lx + 150, ry + 14, sel ? 0x609E2A1E : hv ? 0x40000000 : 0x18000000);
            g.blit(JutsuBar.icon(j.id()), lx + 1, ry - 1, 0, 0, 16, 16, 16, 16);
            g.drawString(font, Component.translatable(j.langKey()), lx + 20, ry + 3, Parchment.INK, false);
            int xp = d.masteryXp(j.id());
            int tier = Mastery.tier(xp);
            g.fill(lx + 112, ry + 10, lx + 148, ry + 12, 0xFF8A7A5A);
            g.fill(lx + 112, ry + 10, lx + 112 + Math.round(36 * Mastery.progress(xp)), ry + 12, tier >= Mastery.MASTER ? 0xFFB0802A : 0xFF3A7A3A);
            for (int p = 0; p <= tier; p++) g.fill(lx + 112 + p * 4, ry + 3, lx + 115 + p * 4, ry + 6, 0xFFB0802A);
            String id = j.id();
            regions.add(new Region(lx, ry, 150, 14, () -> picked = id, () -> {}));
        }
        if (known.size() > rows) Parchment.soft(g, font, Component.literal((scroll + 1) + "-" + Math.min(known.size(), scroll + rows) + " / " + known.size()), lx, ly + rows * 15 + 2);

        // loadout
        int sx = x0 + 172, sy = y0 + 24;
        Parchment.header(g, font, Component.translatable("screen.shinobipath.loadout", d.preset + 1), sx - 2, sy - 2);
        String[] lo = d.loadout();
        for (int i = 0; i < ShinobiData.MAX_SLOTS; i++) {
            int col = i % 5, row = i / 5;
            int bx = sx + col * 26, by = sy + 16 + row * 26;
            boolean open = i < d.slots();
            g.fill(bx, by, bx + 22, by + 22, open ? 0xFF3B2E1C : 0xFF9A8A6A);
            g.fill(bx + 1, by + 1, bx + 21, by + 21, open ? 0xFF141210 : 0xFFB8A888);
            if (open && !lo[i].isEmpty()) {
                g.blit(JutsuBar.icon(lo[i]), bx + 3, by + 3, 0, 0, 16, 16, 16, 16);
                if (Parchment.in(mx, my, bx, by, 22, 22)) hover = SpRegistries.jutsu(access, lo[i]).orElse(hover);
            }
            g.drawString(font, Jutsus.SLOTS.get(i), bx + 1, by + 23, Parchment.INK_SOFT, false);
            if (open) {
                int slot = i;
                regions.add(new Region(bx, by, 22, 22, () -> {
                    if (picked != null) Keys.send(C2SAction.of("set_slot", picked, slot));
                }, () -> Keys.send(C2SAction.of("clear_slot", "", slot))));
            }
        }
        // presets
        int py = sy + 16 + 2 * 26 + 14;
        for (int p = 0; p < ShinobiData.PRESETS; p++) {
            int bx = sx + p * 26;
            boolean on = p == d.preset;
            g.fill(bx, py, bx + 22, py + 12, on ? 0xFF9E2A1E : (Parchment.in(mx, my, bx, py, 22, 12) ? 0xFF8A6A3A : 0xFF6A4A2A));
            g.drawCenteredString(font, Integer.toString(p + 1), bx + 11, py + 2, 0xFFF6EAD0);
            int pp = p;
            regions.add(new Region(bx, py, 22, 12, () -> Keys.send(C2SAction.of("preset", "", pp)), () -> {}));
        }
        Parchment.soft(g, font, Component.translatable("screen.shinobipath.scroll_hint"), sx, py + 18);
        // drawn last so the parchment doesn't cover it
        if (search != null) search.render(g, mx, my, partial);

        if (hover != null) tooltip(g, d, hover, sx, py + 34);
    }

    void tooltip(GuiGraphics g, ShinobiData d, JutsuDef j, int x, int y) {
        Parchment.text(g, font, Component.translatable(j.langKey()), x, y);
        Parchment.soft(g, font, Component.translatable("screen.shinobipath.jutsu_line", Component.translatable(j.rankReq().langKey()),
                Component.translatable("category.shinobipath." + j.category())), x, y + 10);
        String cost = j.isChannel() || j.isToggle() ? Math.round(j.cost().chakraPerS() * Mastery.costMult(Jutsus.tier(d, j))) + "/s"
                : Integer.toString(Math.round(Jutsus.cost(d, j)));
        Parchment.soft(g, font, Component.translatable("screen.shinobipath.cost_line", cost, String.format("%.1f", Jutsus.cooldown(d, j) / 20f)), x, y + 20);
        Parchment.soft(g, font, Component.translatable("screen.shinobipath.mastery_line", Component.translatable(Mastery.langKey(Jutsus.tier(d, j)))), x, y + 30);
        if (!j.signs().isEmpty()) {
            StringBuilder sb = new StringBuilder();
            for (String s : j.signs()) sb.append(sb.length() == 0 ? "" : ", ").append(Component.translatable("sign.shinobipath." + s).getString());
            int ticks = Jutsus.signTicks(d, j);
            List<net.minecraft.util.FormattedCharSequence> lines = font.split(Component.literal(ticks == 0 ? Component.translatable("screen.shinobipath.signless").getString() : sb.toString()), 140);
            for (int i = 0; i < lines.size() && i < 3; i++) g.drawString(font, lines.get(i), x, y + 40 + i * 9, Parchment.INK_SOFT, false);
        }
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
        if (search != null && search.mouseClicked(mx, my, button)) { setFocused(search); return true; }
        if (search != null) search.setFocused(false);
        for (Region r : regions) {
            if (Parchment.in(mx, my, r.x(), r.y(), r.w(), r.h())) {
                (button == 1 ? r.right() : r.left()).run();
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        scroll = Math.max(0, scroll - (int) Math.signum(dy) * (minecraft.player.getData(ModAttachments.SHINOBI).testMode ? 3 : 1));
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (search != null && search.isFocused() && key != 256) return search.keyPressed(key, scan, mods) || true;
        if (Keys.JUTSU_SCROLL.matches(key, scan)) {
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
