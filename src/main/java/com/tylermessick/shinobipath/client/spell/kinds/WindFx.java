package com.tylermessick.shinobipath.client.spell.kinds;

import com.tylermessick.shinobipath.client.spell.FxCanvas;
import com.tylermessick.shinobipath.client.spell.FxTex;
import com.tylermessick.shinobipath.client.spell.SpellKinds;
import com.tylermessick.shinobipath.entity.SpellFx;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

import static com.tylermessick.shinobipath.client.spell.FxCanvas.ORIGIN;
import static com.tylermessick.shinobipath.client.spell.FxCanvas.argb;
import static com.tylermessick.shinobipath.client.spell.kinds.FxUtil.*;

/**
 * Wind Release looks: wind is shown by what it carries, pale strands that curl as they rush forward (a moving window
 * along each strand's path), dust kicked up from the ground, and dense pale cores for compressed air.
 */
public final class WindFx {
    private WindFx() {}

    static final int PALE = 0xDDFFF4, MINT = 0x8FE8CC, DUST = 0xB9AE96;

    public static void register() {
        SpellKinds.register("gust", WindFx::gust);
        SpellKinds.register("crescent", WindFx::crescent);
        SpellKinds.register("air_bullet", (fx, c) -> {
            float r = c.size();
            Vec3 d = fx.aimDir();
            c.sprite(FxTex.SOFT, 0, true, ORIGIN, r * 2.2f, 0, argb(0.35f, MINT));
            c.sprite(FxTex.SOFT, 0, true, ORIGIN, r * 1.0f, 0, argb(0.8f, PALE));
            for (int i = 0; i < 3; i++) {
                Vec3 o = perp(d).scale(r * 0.4 * Math.cos(i * 2.1 + c.age)).add(perp(d).cross(d).scale(r * 0.4 * Math.sin(i * 2.1 + c.age)));
                c.ribbon(FxCanvas.Layer.GLOW, o, o.subtract(d.scale(r * 6)), r * 0.5f, 0.02f, argb(0.4f, PALE), argb(0f, MINT));
            }
        });
        SpellKinds.register("air_burst", (fx, c) -> {
            float p = c.life01(), r = c.size();
            for (int i = 0; i < 12; i++) {
                Vec3 d = sphere(i, 12);
                Vec3 a = d.scale(r * 0.4 * ease(p * 2)), b = d.scale(r * (0.6 + 0.9 * ease(p * 1.5f)));
                c.ribbon(FxCanvas.Layer.GLOW, a, b, 0.12f * r, 0.02f, argb(0.6f * (1 - p), PALE), argb(0f, MINT));
            }
            for (int i = 0; i < 6; i++) c.sprite(FxTex.SMOKE, i, false, sphere(i, 6).scale(r * (0.3 + p)), r * (0.4f + p * 0.5f), c.h(i) * 360, argb(0.35f * (1 - p), DUST));
        });
        SpellKinds.register("air_cut", (fx, c) -> {
            float p = c.life01(), r = c.size();
            Vec3 d = fx.aimDir(), u = perp(d), v = u.cross(d).normalize();
            for (int k = 0; k < 2; k++) {
                Vec3 ax = u.scale(k == 0 ? 1 : -1).add(v).normalize();
                float len = r * (0.4f + 0.8f * ease(p * 3));
                c.ribbon(FxCanvas.Layer.HOT, ax.scale(-len), ax.scale(len), 0.02f, 0.02f, argb(0.9f * (1 - p), PALE), argb(0.9f * (1 - p), PALE));
                c.ribbon(FxCanvas.Layer.GLOW, ax.scale(-len), ax.scale(len), 0.18f, 0.18f, argb(0.35f * (1 - p), MINT), argb(0.35f * (1 - p), MINT));
            }
        });
        SpellKinds.register("wind_blade", (fx, c) -> {
            Entity e = fx.follow();
            if (e == null) return;
            Vec3 hand = Body.at(e, c, 0.36f, 0.35f, 0.95f);
            Vec3 look = Body.look(e, c.partial);
            Vec3 tip = hand.add(look.scale(c.size()));
            float flick = 0.75f + 0.25f * (float) Math.sin(c.age * 1.7);
            c.ribbon(FxCanvas.Layer.GLOW, hand, tip, 0.22f, 0.02f, argb(0.4f * flick, MINT), argb(0.05f, MINT));
            c.ribbon(FxCanvas.Layer.HOT, hand, tip, 0.05f, 0.01f, argb(0.85f * flick, PALE), argb(0.2f, PALE));
            for (int i = 0; i < 4; i++) {
                float f = ((c.age * 0.12f + i * 0.25f) % 1f);
                Vec3 at = hand.add(look.scale(c.size() * f));
                c.sprite(FxTex.STREAK, 0, true, at, 0.2f, c.rollToward(look) + 90, argb(0.6f * (1 - f), PALE));
            }
        });
        SpellKinds.register("rasenshuriken", WindFx::shuriken);
        SpellKinds.register("rasenshuriken_dome", WindFx::dome);
    }

    /** Strands rushing forward in a widening cone, each a short window sliding along a curling path, and dust. */
    static void gust(SpellFx fx, FxCanvas c) {
        Vec3 d = fx.aimDir(), r = perp(d), u = r.cross(d).normalize();
        float len = c.len(), w = c.size(), p = c.life01();
        int n = 30;
        for (int i = 0; i < n; i++) {
            float sx = c.h(i) * 2 - 1, sy = c.h(i + 40) * 2 - 1;
            float ph = c.h(i + 80) * 6.28f;
            float head = ease(p * 1.4f) * 1.25f - c.h(i + 120) * 0.15f, tail = head - 0.38f;
            List<Vec3> pts = new ArrayList<>();
            int seg = 12;
            for (int s = 0; s <= seg; s++) {
                float t = tail + (head - tail) * s / seg;
                if (t < 0 || t > 1) continue;
                pts.add(d.scale(t * len).add(r.scale(sx * t * w * 0.5 + Math.sin(t * 7 + ph) * 0.35)).add(u.scale(sy * t * w * 0.3 + Math.cos(t * 7 + ph) * 0.35)));
            }
            if (pts.size() < 2) continue;
            float[] wd = new float[pts.size()];
            int[] col = new int[pts.size()];
            for (int s = 0; s < pts.size(); s++) {
                float f = s / (float) (pts.size() - 1);
                wd[s] = 0.18f + 0.25f * (float) Math.sin(Math.PI * f);
                col[s] = argb(0.55f * (float) Math.sin(Math.PI * f) * (1 - p * 0.6f), i % 4 == 0 ? PALE : MINT);
            }
            c.trail(FxTex.STREAK, true, pts, wd, col, 0.5f, 0f);
        }
        for (int i = 0; i < 14; i++) {
            float t = clamp(ease(p * 1.4f) - c.h(i + 200) * 0.3f);
            Vec3 at = c.onGround(d.scale(t * len).add(r.scale((c.h(i + 220) * 2 - 1) * t * w * 0.5)), 0.4f);
            c.sprite(FxTex.SMOKE, i, false, at, 0.6f + t * 1.4f, c.h(i) * 360 + c.age * 4, argb(0.4f * (1 - p) * (t > 0 ? 1 : 0), DUST));
        }
    }

    /** Vacuum Blade: a crescent of compressed air, bright edge and pale body, tilted a little, with speed lines. */
    static void crescent(SpellFx fx, FxCanvas c) {
        Vec3 d = fx.aimDir(), r0 = perp(d), u0 = r0.cross(d).normalize();
        double tilt = Math.toRadians(-18);
        Vec3 r = r0.scale(Math.cos(tilt)).add(u0.scale(Math.sin(tilt)));
        float R = c.size() * Math.min(1f, 0.4f + c.age / 4f);
        List<Vec3> edge = new ArrayList<>(), inner = new ArrayList<>();
        int seg = 18;
        for (int s = 0; s <= seg; s++) {
            double th = Math.toRadians(-78 + 156.0 * s / seg);
            Vec3 dirp = d.scale(Math.cos(th)).add(r.scale(Math.sin(th)));
            edge.add(d.scale(-R * 0.55).add(dirp.scale(R)));
            inner.add(d.scale(-R * 0.75).add(dirp.scale(R * 0.95)));
        }
        float[] w1 = new float[seg + 1], w2 = new float[seg + 1], w3 = new float[seg + 1];
        int[] c1 = new int[seg + 1], c2 = new int[seg + 1], c3 = new int[seg + 1];
        for (int s = 0; s <= seg; s++) {
            float f = (float) Math.sin(Math.PI * s / seg);
            w1[s] = R * 0.55f * f; w2[s] = R * 0.22f * f; w3[s] = R * 0.06f * f + 0.01f;
            c1[s] = argb(0.32f * f, MINT); c2[s] = argb(0.6f * f, PALE); c3[s] = argb(0.95f * f, 0xFFFFFF);
        }
        c.trail(FxTex.FLOW, true, inner, w1, c1, c.age * 0.3f, 0.4f);
        c.trail(FxTex.STREAK, true, edge, w2, c2, 0.5f, 0f);
        c.trail(FxTex.STREAK, true, edge, w3, c3, 0.5f, 0f);
        List<Vec3> past = c.pastOffsets(8);
        if (past.size() > 3) {
            Vec3 back = past.get(past.size() - 1);
            for (int i = -2; i <= 2; i++) {
                Vec3 o = r.scale(i * R * 0.3);
                c.ribbon(FxCanvas.Layer.GLOW, o, back.add(o), 0.08f, 0.01f, argb(0.35f, PALE), argb(0f, MINT));
            }
        }
    }

    /** Rasenshuriken: a Rasengan core with four wide blades of wind spinning in the plane facing its path. */
    static void shuriken(SpellFx fx, FxCanvas c) {
        Entity e = fx.follow();
        Vec3 at = ORIGIN, axis;
        float grow;
        if (e != null) {
            at = Body.at(e, c, 0.3f, 0.1f, 2.55f);
            axis = Body.fwd(e, c.partial);
            grow = 0.3f + 0.7f * ease(c.len());
        } else {
            axis = fx.aimDir();
            grow = 1f;
        }
        float R = 1.6f * grow;
        ChakraFx.orb(fx, c, at, 0.45f * grow, 1f);
        Vec3 u = perp(axis), v = axis.normalize().cross(u);
        double spin = c.age * 0.9;
        for (int k = 0; k < 4; k++) {
            double a0 = spin + k * Math.PI / 2;
            Vec3 b0 = u.scale(Math.cos(a0)).add(v.scale(Math.sin(a0)));
            Vec3 b1 = u.scale(Math.cos(a0 + 0.55)).add(v.scale(Math.sin(a0 + 0.55)));
            Vec3 tip = at.add(b0.scale(R)), base0 = at.add(b0.scale(R * 0.25)), base1 = at.add(b1.scale(R * 0.35)), heel = at.add(b1.scale(R * 0.7));
            c.texQuad(FxTex.FLOW, 0, true, base0, tip, heel, base1, argb(0.5f, PALE));
            c.ribbon(FxCanvas.Layer.HOT, base0, tip, 0.06f * grow, 0.01f, argb(0.8f, 0xFFFFFF), argb(0.2f, PALE));
            c.ribbon(FxCanvas.Layer.GLOW, tip, heel, 0.12f * grow, 0.02f, argb(0.4f, MINT), argb(0.05f, MINT));
        }
        c.sprite(FxTex.SOFT, 0, true, at, R * 1.3f, 0, argb(0.18f, MINT));
    }

    /** The burst: a dome of countless short cutting lines flickering inside, a pale shell, collapsing at the end. */
    static void dome(SpellFx fx, FxCanvas c) {
        float life = fx.life(), p = c.life01();
        float grow = ease(c.age / 6f), end = 1 - smooth((c.age - (life - 14)) / 14f);
        float R = c.size() * grow * (0.4f + 0.6f * end);
        float a = end;
        int n = 140;
        int frame = (int) c.age;
        for (int i = 0; i < n; i++) {
            Vec3 d = rot(sphere((i * 7 + frame * 13) % n, n), new Vec3(0, 1, 0), frame * 0.37);
            float rr = R * (0.2f + 0.8f * c.h(i + frame * 3));
            Vec3 a0 = d.scale(rr), dirLine = perp(d).scale(R * (0.15 + 0.2 * c.h(i + 500)));
            c.ribbon(FxCanvas.Layer.HOT, a0.subtract(dirLine), a0.add(dirLine), 0.04f, 0.04f, argb(0.75f * a, 0xFFFFFF), argb(0.75f * a, 0xFFFFFF));
        }
        for (int i = 0; i < 26; i++) {
            Vec3 d = sphere(i, 26);
            if (d.y < -0.2) continue;
            c.sprite(FxTex.SOFT, 0, true, d.scale(R * 0.9), R * 0.55f, 0, argb(0.16f * a, MINT));
        }
        c.sprite(FxTex.SOFT, 0, true, ORIGIN, R * 1.6f, 0, argb(0.3f * a, PALE));
        if (c.age < 4) c.sprite(FxTex.SOFT, 0, true, ORIGIN, c.size() * 2f, 0, argb(0.8f, 0xFFFFFF));
        for (int i = 0; i < 10; i++) {
            Vec3 g = c.onGround(sphere(i, 10).multiply(1, 0, 1).normalize().scale(R * (0.9 + p * 0.3)), 0.3f);
            c.sprite(FxTex.SMOKE, i, false, g, R * 0.35f + p, c.h(i) * 360, argb(0.35f * a, DUST));
        }
    }
}
