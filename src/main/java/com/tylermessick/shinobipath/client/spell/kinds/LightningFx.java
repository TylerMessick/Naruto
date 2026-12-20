package com.tylermessick.shinobipath.client.spell.kinds;

import com.tylermessick.shinobipath.client.spell.FxCanvas;
import com.tylermessick.shinobipath.client.spell.FxTex;
import com.tylermessick.shinobipath.client.spell.SpellKinds;
import com.tylermessick.shinobipath.entity.SpellFx;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.List;

import static com.tylermessick.shinobipath.client.spell.FxCanvas.ORIGIN;
import static com.tylermessick.shinobipath.client.spell.FxCanvas.argb;
import static com.tylermessick.shinobipath.client.spell.kinds.FxUtil.*;

/**
 * Lightning Release looks. Every bolt is a jagged path re-cut every two ticks (the seed changes, so it crackles) drawn
 * as a wide pale sheath, a blue glow and a white core. Lightning never sits still: arcs jump between points.
 */
public final class LightningFx {
    private LightningFx() {}

    static final int CORE = 0xF4FAFF, GLOW = 0x5AA8FF, DEEP = 0x2A4FD8;

    public static void register() {
        SpellKinds.register("chidori_hand", (fx, c) -> {
            Entity e = fx.follow();
            if (e == null) return;
            float g = 0.4f + 0.6f * ease(c.len());
            Vec3 hand = Body.at(e, c, 0.45f, 0.3f, 0.78f);
            crackle(fx, c, hand, 0.55f + 0.6f * g, 9, g);
            // a few long arcs clawing at the ground
            for (int k = 0; k < 3; k++) {
                long seed = fx.getId() * 91L + k * 7 + (int) (c.age / 2);
                Vec3 to = c.onGround(hand.add(Body.fwd(e, c.partial).scale(-0.6 - k * 0.5)).add(Body.right(e, c.partial).scale((c.h((int) c.age / 2 + k) - 0.3) * 1.4)), 0f);
                c.bolt(FxCanvas.jag(hand, to, 7, 0.25f, seed), 0.035f * g, GLOW, CORE, 0.8f * g);
            }
        });
        SpellKinds.register("chidori_spear", (fx, c) -> {
            Vec3 t = fx.target();
            if (t == null) return;
            Vec3 end = t.subtract(c.world);
            float a = 1 - c.life01();
            for (int k = 0; k < 3; k++) c.bolt(FxCanvas.jag(ORIGIN, end, 14, 0.25f + k * 0.15f, fx.getId() * 13L + k + (int) (c.age / 2)), 0.06f - k * 0.015f, GLOW, CORE, a);
            c.sprite(FxTex.SOFT, 0, true, end, 0.8f, 0, argb(0.6f * a, GLOW));
        });
        SpellKinds.register("chidori_impact", (fx, c) -> burst(fx, c, c.size(), 10));
        SpellKinds.register("bolt_burst", (fx, c) -> burst(fx, c, c.size(), 8));
        SpellKinds.register("current", (fx, c) -> {
            float r = c.size(), p = c.life01(), reach = r * ease(c.age / 6f), a = 1 - smooth((p - 0.5f) / 0.5f);
            int frame = (int) (c.age / 2);
            for (int i = 0; i < 14; i++) {
                double ang = i * Math.PI * 2 / 14 + c.h(i) * 0.4;
                Vec3 dir = new Vec3(Math.cos(ang), 0, Math.sin(ang));
                java.util.List<Vec3> pts = new java.util.ArrayList<>();
                int seg = 9;
                java.util.Random rnd = new java.util.Random(fx.getId() * 17L + i * 131 + frame);
                for (int s = 0; s <= seg; s++) {
                    float f = s / (float) seg;
                    Vec3 side = new Vec3(-dir.z, 0, dir.x).scale((rnd.nextDouble() * 2 - 1) * 0.35 * Math.sin(Math.PI * f));
                    pts.add(c.onGround(dir.scale(0.6 + reach * f).add(side), 0.12f));
                }
                c.bolt(pts, 0.035f, GLOW, CORE, a * 0.9f);
            }
            crackle(fx, c, new Vec3(0, 1.0, 0), 0.6f, 6, a);
            c.decal(FxTex.SOFT, true, ORIGIN, reach + 0.5f, 0, argb(0.25f * a, c.style() > 0 ? 0x5AD0FF : GLOW));
        });
        SpellKinds.register("hound", LightningFx::hound);
        SpellKinds.register("lightning_armor", (fx, c) -> {
            Entity e = fx.follow();
            if (e == null) return;
            float h = e.getBbHeight(), w = e.getBbWidth() * 0.75f;
            int frame = (int) (c.age / 2);
            for (int i = 0; i < 7; i++) {
                java.util.Random rnd = new java.util.Random(fx.getId() * 7L + i * 977 + frame);
                double a0 = rnd.nextDouble() * Math.PI * 2, a1 = a0 + (rnd.nextDouble() - 0.5) * 2.2;
                Vec3 p0 = new Vec3(Math.cos(a0) * w, rnd.nextDouble() * h, Math.sin(a0) * w);
                Vec3 p1 = new Vec3(Math.cos(a1) * w, Math.max(0, Math.min(h, p0.y + (rnd.nextDouble() - 0.5) * 1.2)), Math.sin(a1) * w);
                c.bolt(FxCanvas.jag(p0, p1, 5, 0.12f, rnd.nextLong()), 0.025f, GLOW, CORE, 0.9f);
            }
            for (int i = 0; i < 4; i++) c.sprite(FxTex.SOFT, 0, true, new Vec3(0, h * (0.2 + i * 0.22), 0), w * 1.6f, 0, argb(0.12f, GLOW));
            if (frame % 3 == 0) {
                java.util.Random rnd = new java.util.Random(fx.getId() + frame * 31L);
                Vec3 g = c.onGround(new Vec3((rnd.nextDouble() - 0.5) * 2.4, 0, (rnd.nextDouble() - 0.5) * 2.4), 0.05f);
                c.bolt(FxCanvas.jag(new Vec3(0, 0.2, 0), g, 4, 0.15f, rnd.nextLong()), 0.02f, GLOW, CORE, 0.7f);
            }
        });
        SpellKinds.register("kirin", LightningFx::kirin);
    }

    /** A ball of crackling arcs of radius r around {@code at}. */
    static void crackle(SpellFx fx, FxCanvas c, Vec3 at, float r, int n, float a) {
        c.sprite(FxTex.SOFT, 0, true, at, r * 2.4f, 0, argb(0.35f * a, GLOW));
        c.sprite(FxTex.SOFT, 0, true, at, r * 0.9f, 0, argb(0.9f * a, CORE));
        int frame = (int) (c.age / 2);
        for (int i = 0; i < n; i++) {
            Vec3 d = rot(sphere((i * 5 + frame * 3) % (n * 2), n * 2), new Vec3(0, 1, 0), frame * 0.9);
            Vec3 to = at.add(d.scale(r * (0.6 + c.h(i + frame * 17) * 0.8)));
            c.bolt(FxCanvas.jag(at, to, 5, r * 0.25f, fx.getId() * 31L + i * 7 + frame), 0.03f, GLOW, CORE, a);
        }
    }

    /** Arcs flying out from an impact, a flash, and a fading glow. */
    static void burst(SpellFx fx, FxCanvas c, float r, int n) {
        float p = c.life01();
        if (c.age < 4) c.sprite(FxTex.SOFT, 0, true, ORIGIN, r * (2 + c.age), 0, argb(0.8f * (1 - c.age / 4f), CORE));
        int frame = (int) (c.age / 2);
        for (int i = 0; i < n; i++) {
            Vec3 d = sphere(i * 3 + frame % 3, n * 3);
            Vec3 to = d.scale(r * (1.2 + 1.6 * ease(p * 2)));
            c.bolt(FxCanvas.jag(ORIGIN, to, 6, r * 0.3f, fx.getId() * 7L + i + frame * 101), 0.04f, GLOW, CORE, 1 - p);
        }
        c.sprite(FxTex.SOFT, 0, true, ORIGIN, r * 2.5f, 0, argb(0.35f * (1 - p), GLOW));
    }

    /** Lightning Hound: a running hound drawn in crackling lines (spine, head, ears, four legs) with an afterimage trail. */
    static void hound(SpellFx fx, FxCanvas c) {
        Vec3 f0 = fx.aimDir().multiply(1, 0, 1);
        final Vec3 f = f0.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : f0.normalize();
        Vec3 r = new Vec3(-f.z, 0, f.x), up = new Vec3(0, 1, 0);
        float run = c.age * 0.9f;
        int frame = (int) (c.age / 2);
        long seed = fx.getId() * 53L + frame;
        Vec3 base = new Vec3(0, -0.45, 0);
        java.util.function.BiFunction<Double, Double, Vec3> P = (fw, h) -> base.add(f.scale(fw)).add(up.scale(h));
        Vec3 tail = P.apply(-1.3, 0.95), hip = P.apply(-0.8, 0.75), sh = P.apply(0.45, 0.85), neck = P.apply(0.75, 1.15), head = P.apply(1.15, 1.2), snout = P.apply(1.6, 1.05);
        c.bolt(FxCanvas.jag(tail, hip, 3, 0.08f, seed), 0.04f, GLOW, CORE, 1f);
        c.bolt(FxCanvas.jag(hip, sh, 5, 0.1f, seed + 1), 0.06f, GLOW, CORE, 1f);
        c.bolt(FxCanvas.jag(sh, neck, 3, 0.06f, seed + 2), 0.05f, GLOW, CORE, 1f);
        c.bolt(FxCanvas.jag(neck, snout, 4, 0.06f, seed + 3), 0.05f, GLOW, CORE, 1f);
        c.bolt(FxCanvas.jag(head, head.add(up.scale(0.35)).subtract(f.scale(0.1)).add(r.scale(0.12)), 2, 0.03f, seed + 4), 0.03f, GLOW, CORE, 1f);
        c.bolt(FxCanvas.jag(head, head.add(up.scale(0.35)).subtract(f.scale(0.1)).subtract(r.scale(0.12)), 2, 0.03f, seed + 5), 0.03f, GLOW, CORE, 1f);
        Vec3[] roots = {sh.add(r.scale(0.18)), sh.subtract(r.scale(0.18)), hip.add(r.scale(0.18)), hip.subtract(r.scale(0.18))};
        for (int k = 0; k < 4; k++) {
            double ph = run + (k < 2 ? 0 : Math.PI) + (k % 2) * 0.5;
            Vec3 foot = roots[k].add(f.scale(Math.sin(ph) * 0.45)).add(0, -roots[k].y + base.y + Math.max(0, Math.cos(ph)) * 0.25, 0);
            c.bolt(FxCanvas.jag(roots[k], foot, 3, 0.06f, seed + 10 + k), 0.035f, GLOW, CORE, 1f);
        }
        c.sprite(FxTex.SPARK, 0, true, head.add(f.scale(0.12)).add(up.scale(0.05)), 0.18f, 0, argb(1f, CORE));
        c.sprite(FxTex.SOFT, 0, true, P.apply(0.0, 0.9), 1.6f, 0, argb(0.3f, GLOW));
        java.util.List<Vec3> past = c.pastOffsets(12);
        for (int i = 2; i < past.size(); i += 2) {
            float a = 1 - i / 12f;
            Vec3 p = past.get(i).add(0, 0.25, 0);
            c.bolt(FxCanvas.jag(p, p.add(f.scale(-0.8)), 3, 0.15f, seed + 40 + i), 0.03f, GLOW, CORE, a * 0.6f);
        }
    }

    /** Kirin: a dark storm eye overhead, the beast pouring down a winding path, then the strike and ground arcs. */
    static void kirin(SpellFx fx, FxCanvas c) {
        int drop = Math.max(6, (int) c.len());
        float R = c.size();
        double top = 42;
        for (int i = 0; i < 18; i++) {
            Vec3 d = new Vec3(Math.cos(i * 0.35 + c.age * 0.02) * (6 + i * 1.6), top + 2 + c.h(i) * 3, Math.sin(i * 0.35 + c.age * 0.02) * (6 + i * 1.6));
            c.sprite(FxTex.SMOKE, i, false, d, 7 + i * 0.4f, c.h(i) * 360 + c.age, argb(0.75f * (1 - smooth((c.age - drop - 20) / 20f)), 0x14161E));
        }
        java.util.function.DoubleFunction<Vec3> path = t -> new Vec3(Math.sin(t * 7.0) * R * 1.4 * (1 - t), top * (1 - t), Math.cos(t * 5.0) * R * 1.4 * (1 - t));
        int frame = (int) (c.age / 2);
        if (c.age < drop) {
            float head = ease(c.age / (float) drop);
            Vec3 hp = path.apply(head);
            int segs = 18;
            java.util.List<Vec3> body = new java.util.ArrayList<>();
            for (int s = 0; s <= segs; s++) body.add(path.apply(Math.max(0, head - 0.45 + 0.45 * s / segs)));
            for (int k = 0; k < 3; k++) {
                java.util.List<Vec3> jb = new java.util.ArrayList<>();
                java.util.Random rnd = new java.util.Random(fx.getId() * 3L + k * 101 + frame);
                for (Vec3 b : body) jb.add(b.add((rnd.nextDouble() - 0.5) * 1.4, (rnd.nextDouble() - 0.5) * 1.4, (rnd.nextDouble() - 0.5) * 1.4));
                c.bolt(jb, 0.35f - k * 0.08f, GLOW, CORE, 0.95f);
            }
            Vec3 dir = path.apply(Math.min(1, head + 0.03)).subtract(hp).normalize();
            Vec3 side = perp(dir);
            for (int j = -1; j <= 1; j += 2) {
                c.bolt(FxCanvas.jag(hp, hp.add(dir.scale(3.5)).add(side.scale(j * 1.6)), 5, 0.5f, fx.getId() + j + frame * 9L), 0.2f, GLOW, CORE, 1f);
                c.bolt(FxCanvas.jag(hp, hp.subtract(dir.scale(1.5)).add(new Vec3(0, 3, 0)).add(side.scale(j * 1.2)), 4, 0.4f, fx.getId() + j * 5 + frame * 7L), 0.12f, GLOW, CORE, 1f);
            }
            c.sprite(FxTex.SOFT, 0, true, hp, 5f, 0, argb(0.7f, CORE));
            c.sprite(FxTex.SOFT, 0, true, hp, 12f, 0, argb(0.35f, GLOW));
            c.decal(FxTex.SOFT, true, ORIGIN, R * (0.5f + head), 0, argb(0.3f * head, GLOW));
        } else {
            float q = clamp((c.age - drop) / 30f), a = 1 - q;
            if (c.age - drop < 5) c.sprite(FxTex.SOFT, 0, true, new Vec3(0, 3, 0), 30, 0, argb(0.9f * (1 - (c.age - drop) / 5f), CORE));
            for (int k = 0; k < 5; k++) c.bolt(FxCanvas.jag(new Vec3((k - 2) * 0.8, top, (k % 2) * 0.8), ORIGIN.add((k - 2) * R * 0.15, 0, 0), 22, 2.5f, fx.getId() * 11L + k + frame), 0.4f * a, GLOW, CORE, a);
            for (int i = 0; i < 16; i++) {
                double ang = i * Math.PI / 8;
                Vec3 to = c.onGround(new Vec3(Math.cos(ang), 0, Math.sin(ang)).scale(R * (0.8 + c.h(i) * 0.8) * ease(q * 3)), 0.1f);
                c.bolt(FxCanvas.jag(new Vec3(0, 0.3, 0), to, 8, 0.5f, fx.getId() * 5L + i + frame), 0.08f, GLOW, CORE, a);
            }
            c.decal(FxTex.SOFT, true, ORIGIN, R * 1.5f, 0, argb(0.5f * a, GLOW));
        }
    }
}
