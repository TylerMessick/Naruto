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
 * Raw chakra looks: the Rasengan is a ball of fast streaks wound around a white core (each streak a short arc of a
 * great circle whose axis tumbles), its impact a vortex of spiral arms; debris is chunks of ground on arcs and dust.
 */
public final class ChakraFx {
    private ChakraFx() {}

    static final int CORE = 0xF2FBFF, BLUE = 0x5AA8FF, DEEP = 0x1E5BD8;

    public static void register() {
        SpellKinds.register("rasengan_held", (fx, c) -> {
            Entity e = fx.follow();
            if (e == null) return;
            float grow = 0.35f + 0.65f * ease(c.len());
            Vec3 at = Body.at(e, c, 0.28f, 0.55f, 1.18f);
            orb(fx, c, at, c.size() * grow, 1f);
        });
        SpellKinds.register("rasengan_grind", (fx, c) -> {
            Entity e = fx.follow();
            Vec3 at = e == null ? ORIGIN : new Vec3(0, e.getBbHeight() * 0.5, 0).subtract(fx.aimDir().scale(e.getBbWidth() * 0.5 + 0.2));
            orb(fx, c, at, c.size() * 1.1f, 1 - c.life01() * 0.3f);
            spiral(c, at, fx.aimDir(), c.size() * (1.4f + c.age * 0.12f), 4, 0.8f * (1 - c.life01()), c.age * 0.5f);
        });
        SpellKinds.register("rasengan_burst", (fx, c) -> {
            float p = c.life01();
            if (c.age < 5) c.sprite(FxTex.SOFT, 0, true, ORIGIN, c.size() * (1.5f + c.age * 0.5f), 0, argb(0.8f * (1 - c.age / 5f), CORE));
            spiral(c, ORIGIN, fx.aimDir(), c.size() * (0.5f + 1.5f * ease(p)), 6, 0.9f * (1 - p), c.age * 0.35f);
            for (int i = 0; i < 10; i++) {
                Vec3 at = sphere(i, 10).scale(c.size() * (0.4 + 0.9 * ease(p))).add(0, p * 0.6, 0);
                c.sprite(FxTex.SMOKE, i, false, at, c.size() * (0.4f + 0.5f * p), c.h(i) * 360, argb(0.45f * (1 - p), 0xB8C4D6));
            }
        });
        SpellKinds.register("debris", (fx, c) -> {
            float p = c.life01(), r = c.size();
            for (int i = 0; i < 16; i++) {
                Vec3 d = sphere(i * 2 + 1, 32).multiply(1, 0, 1).normalize().add(0, 1.1 + c.h(i) * 0.8, 0).normalize();
                float t = c.age + c.partial * 0;
                Vec3 at = d.scale(r * (0.6 + c.h(i + 4) * 0.8) * Math.min(1f, t / 8f) * 1.8).add(0, -0.03 * Math.max(0, t - 6) * Math.max(0, t - 6), 0);
                float s = 0.09f + c.h(i + 9) * 0.12f;
                int col = argb(clamp(1.3f - p), lerpRgb(0x6E5A44, 0x8C8C8C, c.h(i + 2)));
                c.cube(FxCanvas.Layer.INK, at.subtract(s, s, s), at.add(s, s, s), col);
            }
            for (int i = 0; i < 8; i++) {
                Vec3 at = sphere(i, 8).multiply(1, 0.3, 1).scale(r * (0.5 + p)).add(0, 0.3 + p * 0.8, 0);
                c.sprite(FxTex.SMOKE, i + 4, false, at, r * (0.35f + p * 0.6f), c.h(i) * 360, argb(0.5f * (1 - p), 0x8A7A66));
            }
        });
    }

    /** A Rasengan of radius r at {@code at}: glow, tumbling streak arcs, a white core. */
    static void orb(SpellFx fx, FxCanvas c, Vec3 at, float r, float a) {
        if (r <= 0.02f) return;
        c.sprite(FxTex.SOFT, 0, true, at, r * 3.0f, 0, argb(0.3f * a, BLUE));
        c.sprite(FxTex.SOFT, 0, true, at, r * 1.6f, 0, argb(0.55f * a, BLUE));
        int k = 12;
        float spin = c.age * 0.9f;
        for (int i = 0; i < k; i++) {
            Vec3 axis = rot(sphere(i, k), new Vec3(0.3, 1, 0.2).normalize(), spin * 0.15 + i);
            Vec3 u = perp(axis), v = axis.cross(u);
            List<Vec3> pts = new ArrayList<>();
            int seg = 10;
            double start = spin * (1 + (i % 3) * 0.4) + i;
            for (int s = 0; s <= seg; s++) {
                double th = start + s * (Math.PI * 1.1 / seg);
                pts.add(at.add(u.scale(Math.cos(th) * r).add(v.scale(Math.sin(th) * r))));
            }
            float[] w = new float[pts.size()];
            int[] col = new int[pts.size()];
            for (int s = 0; s < pts.size(); s++) {
                float f = s / (float) seg;
                w[s] = r * 0.22f * (float) Math.sin(Math.PI * f);
                col[s] = argb(a * 0.85f * (float) Math.sin(Math.PI * f), i % 3 == 0 ? CORE : 0xA8D8FF);
            }
            c.trail(FxTex.STREAK, true, pts, w, col, 0.5f, 0f);
        }
        c.sprite(FxTex.SOFT, 0, true, at, r * 0.85f, 0, argb(0.95f * a, CORE));
        c.sprite(FxTex.SPARK, 0, true, at, r * 0.9f, c.age * 20, argb(0.6f * a, CORE));
    }

    /** A vortex: {@code arms} spiral arms in the plane facing {@code axis}, turning with {@code turn}. */
    static void spiral(FxCanvas c, Vec3 at, Vec3 axis, float r, int arms, float a, float turn) {
        if (a <= 0.01f) return;
        Vec3 u = perp(axis), v = axis.normalize().cross(u);
        for (int k = 0; k < arms; k++) {
            List<Vec3> pts = new ArrayList<>();
            int seg = 14;
            for (int s = 0; s <= seg; s++) {
                float f = s / (float) seg;
                double th = turn + k * Math.PI * 2 / arms + f * 2.4;
                double rr = r * (0.15 + 0.85 * f);
                pts.add(at.add(u.scale(Math.cos(th) * rr)).add(v.scale(Math.sin(th) * rr)));
            }
            float[] w = new float[pts.size()];
            int[] col = new int[pts.size()];
            for (int s = 0; s < pts.size(); s++) {
                float f = s / (float) seg;
                w[s] = r * 0.18f * (1 - f * 0.7f);
                col[s] = argb(a * (1 - f), f < 0.3f ? CORE : 0x9CCBFF);
            }
            c.trail(FxTex.STREAK, true, pts, w, col, 0.5f, 0f);
        }
    }
}
