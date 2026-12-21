package com.tylermessick.shinobipath.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * A parchment panel of a fixed design size that always fits the window (1.2.0): when the window is smaller than the
 * panel (high GUI scale, small window) the whole panel is scaled down, never cut off. Subclasses draw in panel
 * coordinates, (0, 0) at the panel's top-left, and get the mouse in the same coordinates.
 */
public abstract class PanelScreen extends Screen {
    protected final int pw, ph;
    /** This frame's scale and the panel's top-left on screen. */
    protected float scale = 1f;
    protected float left, top;
    /** GUI time in ticks with partial tick, for small animations. */
    protected float time;
    private int ticks;

    protected record Region(int x, int y, int w, int h, Runnable left, Runnable right) {}

    protected final List<Region> regions = new ArrayList<>();

    protected PanelScreen(Component title, int w, int h) {
        super(title);
        this.pw = w;
        this.ph = h;
    }

    /** False for screens that draw their own frame. */
    protected boolean parchment() { return true; }

    /** Draws the panel's contents in panel coordinates. */
    protected abstract void draw(GuiGraphics g, int mx, int my, float partial);

    protected void click(int x, int y, int w, int h, Runnable left) {
        regions.add(new Region(x, y, w, h, left, null));
    }

    protected void click(int x, int y, int w, int h, Runnable left, Runnable right) {
        regions.add(new Region(x, y, w, h, left, right));
    }

    private void layout() {
        // room for the scroll rods above and below and their end caps at the sides
        float sx = (width - 8) / (float) (pw + 16), sy = (height - 8) / (float) (ph + 18);
        scale = Math.min(1f, Math.min(sx, sy));
        left = (width - pw * scale) / 2f;
        top = (height - ph * scale) / 2f;
    }

    protected int px(double mx) { return (int) Math.floor((mx - left) / scale); }
    protected int py(double my) { return (int) Math.floor((my - top) / scale); }

    @Override
    public void tick() {
        super.tick();
        ticks++;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        super.render(g, mx, my, partial);
        layout();
        time = ticks + partial;
        regions.clear();
        g.pose().pushPose();
        g.pose().translate(left, top, 0);
        g.pose().scale(scale, scale, 1);
        if (parchment()) Parchment.panel(g, 0, 0, pw, ph);
        draw(g, px(mx), py(my), partial);
        g.pose().popPose();
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        layout();
        int x = px(mx), y = py(my);
        for (int i = regions.size() - 1; i >= 0; i--) {
            Region r = regions.get(i);
            if (!Parchment.in(x, y, r.x(), r.y(), r.w(), r.h())) continue;
            Runnable act = button == 1 ? r.right() : r.left();
            if (act == null) continue;
            act.run();
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    protected void clickSound() {
        minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1f));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
