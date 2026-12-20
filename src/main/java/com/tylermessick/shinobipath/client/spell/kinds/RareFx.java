package com.tylermessick.shinobipath.client.spell.kinds;

import com.tylermessick.shinobipath.client.spell.FxCanvas;
import com.tylermessick.shinobipath.client.spell.FxTex;
import com.tylermessick.shinobipath.client.spell.SpellKinds;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

import static com.tylermessick.shinobipath.client.spell.FxCanvas.ORIGIN;
import static com.tylermessick.shinobipath.client.spell.FxCanvas.argb;
import static com.tylermessick.shinobipath.client.spell.kinds.FxUtil.*;

/**
 * Taijutsu, sealing tags and the two 0.1 rare abilities. Shadows are true black lying flat on the ground (INK),
 * with soft, wavering edges; minds are pale violet wisps.
 */
public final class RareFx {
    private RareFx() {}

    static final int SHADOW = 0x050508, VIOLET = 0xC49AF0, PALEV = 0xF2E2FF, PAPER = 0xEFE3C2, INKC = 0x14110C, SEAL = 0xC0303A;

    public static void register() {
        SpellKinds.register("shadow_line", (fx, c) -> {
            Vec3 t = fx.target();
            if (t == null) return;
            Vec3 end = t.subtract(c.world).multiply(1, 0, 1);
            float a = fx.life() > 0 ? 1 - smooth((c.life01() - 0.7f) / 0.3f) : 1f;
            int n = Math.max(2, (int) (end.length() * 2.5));
            Vec3 d = end.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : end.normalize(), side = new Vec3(-d.z, 0, d.x);
            Vec3 prevL = null, prevR = null;
            for (int i = 0; i <= n; i++) {
                float f = i / (float) n;
                float w = c.size() * (0.55f + 0.25f * (float) Math.sin(f * 9 + c.age * 0.25)) * (1 - f * 0.35f) + 0.12f;
                Vec3 mid = end.scale(f);
                Vec3 l = c.onGround(mid.add(side.scale(w)), 0.02f), r = c.onGround(mid.subtract(side.scale(w)), 0.02f);
                if (prevL != null) c.quad(FxCanvas.Layer.INK, prevL, prevR, r, l, argb(0.92f * a, SHADOW));
                prevL = l; prevR = r;
            }
            c.decal(FxTex.SOFT, false, end, c.size() * 2.2f, 0, argb(0.85f * a, SHADOW));
        });
        SpellKinds.register("shadow_hands", (fx, c) -> {
            Entity e = fx.follow();
            if (e == null) return;
            float h = e.getBbHeight(), climb = ease(c.age / 20f);
            for (int k = 0; k < 4; k++) {
                double a0 = k * Math.PI / 2 + 0.4;
                List<Vec3> pts = new ArrayList<>();
                for (int s = 0; s <= 8; s++) {
                    float f = s / 8f * climb;
                    double a = a0 + f * 1.6;
                    pts.add(new Vec3(Math.cos(a) * e.getBbWidth() * 0.62, f * h * 0.85, Math.sin(a) * e.getBbWidth() * 0.62));
                }
                float[] w = new float[pts.size()];
                int[] col = new int[pts.size()];
                for (int s = 0; s < pts.size(); s++) { w[s] = 0.2f - s * 0.012f; col[s] = argb(0.95f, SHADOW); }
                c.trail(FxTex.SOFT, false, pts, w, col, 0.5f, 0f);
                Vec3 hand = pts.get(pts.size() - 1);
                c.sprite(FxTex.SMOKE, k, false, hand, 0.22f, c.age * 3, argb(0.95f, SHADOW));
            }
        });
        SpellKinds.register("shadow_needles", (fx, c) -> {
            float p = c.life01(), up = ease(c.age / 4f), out = 1 - smooth((p - 0.7f) / 0.3f);
            for (int i = 0; i < 9; i++) {
                double a = i * 2.39996;
                Vec3 base = c.onGround(new Vec3(Math.cos(a) * 1.2 * c.h(i), 0, Math.sin(a) * 1.2 * c.h(i)), 0f);
                Vec3 tip = new Vec3(Math.cos(a) * 0.15, c.size() * (0.5 + 0.6 * c.h(i + 9)) * up, Math.sin(a) * 0.15);
                c.ribbon(FxCanvas.Layer.INK, base, tip, 0.22f, 0.01f, argb(0.95f * out, SHADOW), argb(0.9f * out, SHADOW));
            }
            c.decal(FxTex.SOFT, false, ORIGIN, 1.8f, 0, argb(0.85f * out, SHADOW));
        });
        SpellKinds.register("mind_wave", (fx, c) -> {
            Vec3 t = fx.target();
            if (t == null) return;
            Vec3 end = t.subtract(c.world);
            float p = c.life01();
            for (int k = 0; k < 3; k++) {
                List<Vec3> pts = new ArrayList<>();
                Vec3 side = perp(end.normalize());
                for (int s = 0; s <= 16; s++) {
                    float f = s / 16f;
                    pts.add(end.scale(f).add(side.scale(Math.sin(f * 9 + k * 2 + c.age * 0.5) * 0.35 * Math.sin(Math.PI * f))).add(0, Math.cos(f * 7 + k) * 0.2 * Math.sin(Math.PI * f), 0));
                }
                float[] w = new float[pts.size()];
                int[] col = new int[pts.size()];
                for (int s = 0; s < pts.size(); s++) {
                    float f = s / 16f;
                    float vis = clamp(1 - Math.abs(f - ease(p * 1.3f)) * 3);
                    w[s] = 0.16f; col[s] = argb(0.8f * vis * (1 - p * 0.5f), k == 0 ? PALEV : VIOLET);
                }
                c.trail(FxTex.STREAK, true, pts, w, col, 0.5f, 0f);
            }
        });
        SpellKinds.register("mind_mark", (fx, c) -> {
            Entity e = fx.follow();
            if (e == null) return;
            Vec3 head = new Vec3(0, e.getBbHeight() + 0.25, 0);
            for (int i = 0; i < 5; i++) {
                double a = c.age * 0.15 + i * 1.2566;
                c.sprite(FxTex.SOFT, 0, true, head.add(Math.cos(a) * 0.35, Math.sin(c.age * 0.2 + i) * 0.08, Math.sin(a) * 0.35), 0.12f, 0, argb(0.9f, PALEV));
            }
            c.sprite(FxTex.SOFT, 0, true, head, 0.5f, 0, argb(0.25f, VIOLET));
        });
        SpellKinds.register("paper_tag", (fx, c) -> {
            Vec3 g = c.onGround(ORIGIN, 0.04f);
            float rot = c.h(c.style()) * 360;
            double cr = Math.cos(Math.toRadians(rot)), sr = Math.sin(Math.toRadians(rot));
            Vec3 a = new Vec3(cr * 0.14, 0, sr * 0.14), b = new Vec3(-sr * 0.38, 0, cr * 0.38);
            c.quad(FxCanvas.Layer.INK, g.subtract(a).subtract(b), g.add(a).subtract(b), g.add(a).add(b), g.subtract(a).add(b), argb(1f, PAPER));
            c.ribbon(FxCanvas.Layer.INK, g.subtract(b.scale(0.8)).add(0, 0.005, 0), g.add(b.scale(0.8)).add(0, 0.005, 0), 0.04f, argb(1f, SEAL));
            float blink = (c.age % 20) < 3 && c.age > 20 ? 0.6f : 0f;
            if (blink > 0) c.sprite(FxTex.SOFT, 0, true, g.add(0, 0.1, 0), 0.35f, 0, argb(blink, 0xFF5A30));
        });
        SpellKinds.register("tag_ghost", (fx, c) -> {
            int n = Math.max(1, c.style());
            for (int i = 0; i < n; i++) {
                double a = i * Math.PI * 2 / n;
                double rr = i == 0 ? 0 : 2.6;
                Vec3 g = c.onGround(new Vec3(Math.cos(a) * rr, 0, Math.sin(a) * rr), 0.05f);
                c.sprite(FxTex.SOFT, 0, true, g.add(0, 0.15, 0), 0.35f, 0, argb(0.6f + 0.2f * (float) Math.sin(c.age * 0.3), PAPER));
            }
        });
        SpellKinds.register("kick_sweep", (fx, c) -> {
            Entity e = fx.follow();
            float p = c.life01(), r = c.size();
            List<Vec3> pts = new ArrayList<>();
            float yaw = e == null ? 0 : Body.yaw(e, c.partial);
            for (int s = 0; s <= 20; s++) {
                double a = Math.toRadians(yaw + 90) + (s / 20.0) * Math.PI * 2 * ease(p * 1.5f);
                pts.add(new Vec3(Math.cos(a) * r * 0.8, 0.55, Math.sin(a) * r * 0.8));
            }
            float[] w = new float[pts.size()];
            int[] col = new int[pts.size()];
            for (int s = 0; s < pts.size(); s++) { w[s] = 0.35f * s / 20f; col[s] = argb(0.55f * (1 - p) * s / 20f, 0xF4FFF0); }
            c.trail(FxTex.STREAK, true, pts, w, col, 0.5f, 0f);
            for (int i = 0; i < 6; i++) c.sprite(FxTex.SMOKE, i, false, c.onGround(sphere(i, 6).multiply(1, 0, 1).scale(r * (0.6 + p)), 0.2f), 0.6f + p, c.h(i) * 360, argb(0.4f * (1 - p), 0xB9AE96));
        });
        SpellKinds.register("kick_arc", (fx, c) -> {
            float p = c.life01(), r = c.size();
            List<Vec3> pts = new ArrayList<>();
            for (int s = 0; s <= 14; s++) {
                double a = -Math.PI / 2 + (s / 14.0) * Math.PI * 0.9;
                pts.add(new Vec3(0, r * 0.6 + Math.sin(a) * r, Math.cos(a) * r * 0.4));
            }
            float[] w = new float[pts.size()];
            int[] col = new int[pts.size()];
            for (int s = 0; s < pts.size(); s++) { w[s] = 0.3f * (float) Math.sin(Math.PI * s / 14f); col[s] = argb(0.7f * (1 - p), 0xFFFFFF); }
            c.trail(FxTex.STREAK, true, pts, w, col, 0.5f, 0f);
            if (c.age < 3) c.sprite(FxTex.SPARK, 0, true, new Vec3(0, r * 0.6, 0), 0.9f, 0, argb(0.9f, 0xFFFFFF));
        });
        SpellKinds.register("lotus_wrap", (fx, c) -> {
            Entity e = fx.follow();
            if (e == null) return;
            float h = e.getBbHeight();
            List<Vec3> pts = new ArrayList<>();
            int seg = 40;
            for (int s = 0; s <= seg; s++) {
                double f = s / (double) seg;
                double a = f * Math.PI * 8 + c.age * 0.4;
                pts.add(new Vec3(Math.cos(a) * e.getBbWidth() * 0.62, f * h, Math.sin(a) * e.getBbWidth() * 0.62));
            }
            float[] w = new float[pts.size()];
            int[] col = new int[pts.size()];
            for (int s = 0; s < pts.size(); s++) { w[s] = 0.12f; col[s] = argb(0.95f, PAPER); }
            c.trail(FxTex.STREAK, false, pts, w, col, 0.5f, 0f);
            List<Vec3> past = c.pastOffsets(10);
            for (int i = 1; i < past.size(); i++) c.sprite(FxTex.STREAK, 0, true, past.get(i).add(0, h * 0.5, 0), 0.5f, 90, argb(0.4f * (1 - i / 10f), 0xFFFFFF));
        });
    }
}
