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
 * Water Release looks: bodies are translucent tubes of scrolling flowing strands with a lighter inner sheen, edged
 * with foam, shedding drops that fall on real arcs. Water is alpha-blended (it should look heavy), only glints are
 * additive.
 */
public final class WaterFx {
    private WaterFx() {}

    static final int DEEP = 0x1D63C9, MID = 0x3F94EE, LIGHT = 0xB4E2FF, FOAMC = 0xF0FAFF;

    public static void register() {
        SpellKinds.register("water_dragon", (fx, c) -> body(fx, c, c.size(), Math.max(6, c.len()), true));
        SpellKinds.register("shark", (fx, c) -> shark(fx, c, c.size()));
        SpellKinds.register("water_burst", WaterFx::splash);
        SpellKinds.register("water_wall", WaterFx::wall);
        SpellKinds.register("water_prison", WaterFx::prison);
        SpellKinds.register("wave", WaterFx::wave);
        SpellKinds.register("steam", (fx, c) -> {
            float p = c.life01();
            for (int i = 0; i < 6; i++)
                c.sprite(FxTex.SMOKE, i, false, new Vec3((c.h(i) - 0.5) * c.size(), p * 2 + i * 0.2, (c.h(i + 6) - 0.5) * c.size()), c.size() * (0.5f + p), c.h(i) * 360, argb(0.5f * (1 - p), 0xF2F4F6));
        });
    }

    /** A water serpent drawn through its own recent path: tube, sheen, foam, drops, and a head at the front. */
    static void body(SpellFx fx, FxCanvas c, float r, float length, boolean dragonHead) {
        List<Vec3> past = c.pastOffsets(64);
        List<Vec3> pts = new ArrayList<>();
        float acc = 0;
        Vec3 prev = null;
        for (Vec3 p : past) {
            if (prev != null) acc += (float) p.distanceTo(prev);
            if (acc > length) break;
            pts.add(p);
            prev = p;
        }
        if (pts.isEmpty()) pts.add(ORIGIN);
        int n = pts.size();
        if (n >= 2) {
            float[] rad = new float[n], rad2 = new float[n];
            int[] col = new int[n], col2 = new int[n];
            for (int i = 0; i < n; i++) {
                float f = i / (float) (n - 1);
                rad[i] = r * (1 - 0.75f * f) * (i == 0 ? 0.9f : 1f);
                rad2[i] = rad[i] * 0.72f;
                col[i] = argb(0.62f * (1 - f * 0.4f), MID);
                col2[i] = argb(0.3f * (1 - f), LIGHT);
            }
            c.tube(FxTex.FLOW, false, pts, rad, col, 10, c.age * 0.09f, 0.18f);
            c.tube(FxTex.FLOW, true, pts, rad2, col2, 8, -c.age * 0.12f, 0.25f);
            for (int i = 1; i < n; i += 2) {
                float f = i / (float) (n - 1);
                Vec3 p = pts.get(i);
                c.sprite(FxTex.FOAM, i, false, p.add(0, rad[i] * 0.6, 0), rad[i] * 0.8f, c.h(i) * 360 + c.age * 3, argb(0.45f * (1 - f), FOAMC));
                if (i % 4 == 1) {
                    float t = (c.age + i * 3) % 14;
                    Vec3 drop = p.add(perp(pts.get(Math.max(0, i - 1)).subtract(p).normalize().add(1e-3, 0, 0)).scale(rad[i] * (c.h(i) - 0.5) * 2)).add(0, -0.04 * t * t, 0);
                    c.sprite(FxTex.WATER, i, false, drop, 0.16f, 0, argb(0.8f * (1 - t / 14f), LIGHT));
                }
            }
        }
        Vec3 dir = n >= 2 ? pts.get(0).subtract(pts.get(1)).normalize() : fx.aimDir();
        if (dragonHead) head(c, ORIGIN, dir, r);
    }

    /** A water dragon's head facing {@code d}: a long snout of water, open jaws, swept-back horns and two bright eyes. */
    static void head(FxCanvas c, Vec3 at, Vec3 d, float r) {
        Vec3 side = perp(d), up = side.cross(d).normalize();
        if (up.y < 0) up = up.scale(-1);
        for (int i = 0; i < 6; i++) {
            float f = i / 5f;
            c.sprite(FxTex.WATER, i, false, at.add(d.scale(r * 1.6f * f)).add(up.scale(r * 0.15f * (1 - f))), r * (1.0f - 0.55f * f), c.age * 2 + i * 40, argb(0.8f, MID));
        }
        float bite = 0.35f + 0.15f * (float) Math.sin(c.age * 0.4);
        for (int j = -1; j <= 1; j += 2) {
            List<Vec3> jaw = new ArrayList<>();
            for (int s = 0; s <= 6; s++) {
                float f = s / 6f;
                jaw.add(at.add(d.scale(r * (0.6 + 1.6 * f))).add(up.scale(j * r * bite * f * 1.2)));
            }
            float[] w = new float[jaw.size()];
            int[] col = new int[jaw.size()];
            for (int s = 0; s < jaw.size(); s++) { w[s] = r * 0.55f * (1 - s / 7f); col[s] = argb(0.75f, s > 4 ? LIGHT : MID); }
            c.trail(FxTex.WATER, false, jaw, w, col, 0.5f, 0f);
        }
        for (int j = -1; j <= 1; j += 2) {
            List<Vec3> horn = new ArrayList<>();
            for (int s = 0; s <= 6; s++) {
                float f = s / 6f;
                horn.add(at.add(up.scale(r * (0.5 + f * 0.9))).add(side.scale(j * r * (0.35 + f * 0.4))).subtract(d.scale(r * f * 1.8)));
            }
            float[] w = new float[horn.size()];
            int[] col = new int[horn.size()];
            for (int s = 0; s < horn.size(); s++) { w[s] = r * 0.22f * (1 - s / 7f); col[s] = argb(0.8f, LIGHT); }
            c.trail(FxTex.STREAK, true, horn, w, col, 0.5f, 0f);
        }
        for (int j = -1; j <= 1; j += 2)
            c.sprite(FxTex.SPARK, 0, true, at.add(d.scale(r * 0.7)).add(up.scale(r * 0.45)).add(side.scale(j * r * 0.4)), r * 0.25f, 0, argb(1f, 0xFFFFFF));
        c.sprite(FxTex.SOFT, 0, true, at.add(d.scale(r)), r * 2.2f, 0, argb(0.25f, LIGHT));
    }

    /** Water Shark Bomb: a short body with a dorsal fin and tail, a toothy pale belly, eyes, foam trail. */
    static void shark(SpellFx fx, FxCanvas c, float r) {
        body(fx, c, r, r * 4.5f, false);
        Vec3 d = fx.aimDir().normalize(), side = perp(d), up = side.cross(d).normalize();
        if (up.y < 0) up = up.scale(-1);
        for (int i = 0; i < 5; i++) {
            float f = i / 4f;
            c.sprite(FxTex.WATER, i + 3, false, d.scale(r * (1.2 - f * 1.6)), r * (0.9f - 0.2f * Math.abs(f - 0.3f)), c.age * 3 + i * 50, argb(0.85f, i < 2 ? MID : DEEP));
        }
        Vec3 finBase = up.scale(r * 0.7), fin0 = finBase.add(d.scale(r * 0.3)), fin1 = finBase.subtract(d.scale(r * 0.6)), finTip = finBase.add(up.scale(r * 1.1)).subtract(d.scale(r * 0.5));
        c.texQuad(FxTex.WATER, 2, false, fin0, finTip, finTip, fin1, argb(0.85f, MID));
        Vec3 tailBase = d.scale(-r * 1.8);
        c.texQuad(FxTex.WATER, 5, false, tailBase, tailBase.add(up.scale(r * 0.9)).subtract(d.scale(r * 0.7)), tailBase.subtract(up.scale(r * 0.6)).subtract(d.scale(r * 0.6)), tailBase, argb(0.85f, MID));
        c.ribbon(FxCanvas.Layer.GLOW, d.scale(r * 1.7).subtract(up.scale(r * 0.25)), d.scale(r * 0.6).subtract(up.scale(r * 0.4)), r * 0.25f, r * 0.15f, argb(0.6f, FOAMC), argb(0.3f, LIGHT));
        for (int j = -1; j <= 1; j += 2) c.sprite(FxTex.SPARK, 0, true, d.scale(r * 1.4).add(up.scale(r * 0.25)).add(side.scale(j * r * 0.45)), r * 0.2f, 0, argb(1f, 0xFFFFFF));
    }

    /** A splash: drops thrown out and up on arcs, a crown of upward streaks, spray mist. */
    static void splash(SpellFx fx, FxCanvas c) {
        float p = c.life01(), R = c.size();
        if (c.age < 4) c.sprite(FxTex.FOAM, 0, false, ORIGIN, R * (0.8f + c.age * 0.3f), 0, argb(0.8f, FOAMC));
        for (int i = 0; i < 26; i++) {
            Vec3 d = sphere(i, 26);
            d = new Vec3(d.x, Math.abs(d.y) * 0.8 + 0.4, d.z).normalize();
            float sp = R * (0.18f + c.h(i) * 0.14f);
            float t = c.age;
            Vec3 at = d.scale(sp * t).add(0, -0.025 * t * t, 0);
            c.sprite(FxTex.WATER, i, false, at, 0.18f + R * 0.06f, 0, argb(clamp(1.2f - p * 1.3f), LIGHT));
        }
        for (int i = 0; i < 10; i++) {
            Vec3 d = new Vec3(Math.cos(i * 0.628), 0, Math.sin(i * 0.628));
            float hgt = R * 1.4f * (float) Math.sin(Math.PI * clamp(p * 1.6f));
            Vec3 b = d.scale(R * (0.4 + 0.5 * ease(p * 2)));
            c.ribbon(FxCanvas.Layer.GLOW, b, b.add(d.scale(0.3)).add(0, hgt, 0), R * 0.35f, 0.05f, argb(0.5f * (1 - p), MID), argb(0.1f, FOAMC));
        }
        for (int i = 0; i < 8; i++) c.sprite(FxTex.FOAM, i, false, sphere(i, 8).scale(R * (0.4 + p)).add(0, R * 0.3, 0), R * (0.5f + 0.6f * p), c.h(i) * 360, argb(0.5f * (1 - p), FOAMC));
    }

    /** Water Wall: a helix of water climbing around the caster with sheets between its turns and foam at the top. */
    static void wall(SpellFx fx, FxCanvas c) {
        float life = fx.life(), R = c.size(), H = c.len();
        float rise = ease(c.age / 10f), fall = 1 - smooth((c.age - (life - 12)) / 12f);
        float h = H * rise * fall;
        if (h < 0.1f) return;
        // a square wall of water blocks around the caster, its top edge bobbing
        int per = Math.max(3, (int) (R * 2 / 0.6f));
        for (int side = 0; side < 4; side++) for (int k = 0; k < per; k++) {
            double s0 = -R + (k + 0.5) * (R * 2 / per);
            Vec3 b = switch (side) { case 0 -> new Vec3(s0, 0, -R); case 1 -> new Vec3(R, 0, s0); case 2 -> new Vec3(-s0, 0, R); default -> new Vec3(-R, 0, -s0); };
            float hk = h * (0.85f + 0.15f * (float) Math.sin(k * 0.9 + side + c.age * 0.3));
            int rows = Math.max(1, (int) (hk / 0.6f));
            for (int y = 0; y < rows; y++) {
                Vec3 at = b.add(0, 0.3 + y * 0.6, 0);
                c.cube(FxCanvas.Layer.GLOW, at.subtract(0.27, 0.27, 0.27), at.add(0.27, 0.27, 0.27), argb(0.5f, (k + y) % 2 == 0 ? MID : LIGHT));
            }
            if (k % 2 == 0) c.sprite(FxTex.FOAM, k, false, b.add(0, hk + 0.2, 0), 0.6f, 0, argb(0.7f, FOAMC));
        }
        List<Vec3> helix = new ArrayList<>();
        int seg = 48;
        for (int s = 0; s <= seg; s++) {
            double t = s / (double) seg;
            double a = t * Math.PI * 4 + c.age * 0.25;
            helix.add(new Vec3(Math.cos(a) * R * 1.02, t * h, Math.sin(a) * R * 1.02));
        }
        float[] rad = new float[helix.size()];
        int[] col = new int[helix.size()];
        for (int s = 0; s < helix.size(); s++) { rad[s] = 0.32f; col[s] = argb(0.7f, LIGHT); }
        c.tube(FxTex.FLOW, false, helix, rad, col, 6, c.age * 0.2f, 0.3f);
    }

    /** Water Prison: a wobbling sphere of water around the target, with a sheen and glints. */
    static void prison(SpellFx fx, FxCanvas c) {
        Entity e = fx.follow();
        Vec3 ctr = new Vec3(0, e == null ? 1 : e.getBbHeight() * 0.5, 0);
        float R = c.size() * ease(c.age / 6f);
        // a cube of water around the target: a shell of translucent blocks, wobbling a little
        int n = Math.max(3, (int) (R * 2 / 0.5f));
        double cell = R * 2 / n;
        for (int x = 0; x < n; x++) for (int y = 0; y < n; y++) for (int z = 0; z < n; z++) {
            if (x != 0 && y != 0 && z != 0 && x != n - 1 && y != n - 1 && z != n - 1) continue;
            float wob = 0.03f * (float) Math.sin(c.age * 0.3 + x + y * 2 + z);
            Vec3 at = ctr.add(-R + (x + 0.5) * cell, -R + (y + 0.5) * cell + wob, -R + (z + 0.5) * cell);
            double hh = cell * 0.48;
            c.cube(FxCanvas.Layer.GLOW, at.subtract(hh, hh, hh), at.add(hh, hh, hh), argb(0.38f, (x + y + z) % 3 == 0 ? LIGHT : MID));
        }
        c.sprite(FxTex.SOFT, 0, true, ctr.add(-R * 0.35, R * 0.4, 0), R * 0.4f, 0, argb(0.6f, 0xFFFFFF));
        c.sprite(FxTex.SOFT, 0, true, ctr, R * 1.6f, 0, argb(0.15f, LIGHT));
    }

    static Vec3 sph(double th, double ph, double r) {
        return new Vec3(Math.sin(th) * Math.cos(ph) * r, Math.cos(th) * r, Math.sin(th) * Math.sin(ph) * r);
    }

    /** Exploding Water Shockwave: a curling wall of water rolling forward, foam on the crest, a sheet behind it. */
    static void wave(SpellFx fx, FxCanvas c) {
        int travel = 22;
        float len = c.len(), R = c.size();
        float p = clamp(c.age / travel), front = len * ease(p);
        float fade = 1 - smooth((c.age - travel) / 30f);
        Vec3 d = fx.aimDir().multiply(1, 0, 1).normalize(), right = perp(d);
        float half = R * (0.4f + 0.6f * Math.min(1f, front / Math.max(1f, len * 0.5f)));
        float h = (2.2f + R * 0.25f) * (1 - p * 0.55f) * fade;
        int cols = Math.max(6, (int) (half * 2 / 0.9f));
        for (int k = 0; k < cols; k++) {
            float s0 = -half + k * (half * 2 / cols), s1 = s0 + half * 2 / cols;
            Vec3 g0 = c.onGround(d.scale(front).add(right.scale(s0)), 0f), g1 = c.onGround(d.scale(front).add(right.scale(s1)), 0f);
            float e0 = 1 - Math.abs(s0) / half * 0.5f, e1 = 1 - Math.abs(s1) / half * 0.5f;
            Vec3 t0 = g0.add(d.scale(0.6)).add(0, h * e0, 0), t1 = g1.add(d.scale(0.6)).add(0, h * e1, 0);
            c.texQuad(FxTex.FLOW, 0, false, g0.subtract(d.scale(1.2)), g1.subtract(d.scale(1.2)), t1, t0, argb(0.6f * fade, MID));
            c.texQuad(FxTex.FLOW, 0, true, g0.subtract(d.scale(1.0)), g1.subtract(d.scale(1.0)), t1.subtract(0, 0.2, 0), t0.subtract(0, 0.2, 0), argb(0.2f * fade, LIGHT));
            c.sprite(FxTex.FOAM, k, false, t0.add(0, 0.2, 0), 0.7f + h * 0.15f, c.age * 6 + k * 23, argb(0.75f * fade, FOAMC));
        }
        int rows = (int) (front / 1.6f);
        for (int j = 0; j < rows; j++) {
            float along = j * 1.6f;
            float hw = R * (0.4f + 0.6f * Math.min(1f, along / Math.max(1f, len * 0.5f)));
            c.decal(FxTex.FOAM, false, d.scale(along), hw * 0.8f, c.h(j) * 360, argb(0.25f * fade, LIGHT));
        }
    }
}
