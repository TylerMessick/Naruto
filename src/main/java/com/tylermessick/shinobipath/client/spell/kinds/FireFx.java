package com.tylermessick.shinobipath.client.spell.kinds;

import com.tylermessick.shinobipath.client.spell.FxCanvas;
import com.tylermessick.shinobipath.client.spell.FxTex;
import com.tylermessick.shinobipath.client.spell.SpellKinds;
import com.tylermessick.shinobipath.entity.SpellFx;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;

import static com.tylermessick.shinobipath.client.spell.FxCanvas.ORIGIN;
import static com.tylermessick.shinobipath.client.spell.FxCanvas.argb;
import static com.tylermessick.shinobipath.client.spell.kinds.FxUtil.*;

/**
 * Fire Release looks. Every flame is a tongue from the flame atlas: fireballs are a turning shell of tongues around a
 * hot core with a tail that cools into smoke, streams are tongues pouring along the aim and widening, seas are rows
 * of tall tongues rolling across the ground behind an advancing front. Smoke is alpha-blended, fire is additive.
 */
public final class FireFx {
    private FireFx() {}

    static final int CORE = 0xFFF2C0, GLOW = 0xFF8A2A, EMBER = 0xFFB050, SMOKE = 0x2A2522;

    public static void register() {
        SpellKinds.register("fireball", (fx, c) -> ball(fx, c, c.size(), 22, 14));
        SpellKinds.register("ember", (fx, c) -> ball(fx, c, c.size(), 9, 8));
        SpellKinds.register("magma_bullet", (fx, c) -> {
            ball(fx, c, c.size(), 8, 7);
            c.sprite(FxTex.SMOKE, fx.getId(), false, ORIGIN, c.size() * 0.75f, c.age * 9, argb(0.9f, 0x3a1206));
        });
        SpellKinds.register("fire_burst", (fx, c) -> burst(fx, c, c.size(), 26, true));
        SpellKinds.register("ember_burst", (fx, c) -> burst(fx, c, c.size(), 10, false));
        SpellKinds.register("scorch", (fx, c) -> {
            float fade = 1 - smooth((c.life01() - 0.75f) / 0.25f);
            c.decal(FxTex.SCORCH, false, ORIGIN, c.size() * 1.15f, c.h(1) * 360, argb(0.8f * fade, 0x050302));
            float hot = 1 - clamp(c.age / 60f);
            if (hot > 0) c.decal(FxTex.SOFT, true, ORIGIN, c.size() * 0.9f, 0, argb(0.35f * hot, 0xFF5A10));
        });
        SpellKinds.register("flame_stream", FireFx::stream);
        SpellKinds.register("flame_sea", FireFx::sea);
    }

    /** A fireball of radius r: glow, a turning shell of n tongues, a hot core and a tail of the last tail positions. */
    static void ball(SpellFx fx, FxCanvas c, float r, int n, int tail) {
        float spawn = ease(c.age / 4f);
        r *= 0.4f + 0.6f * spawn;
        c.sprite(FxTex.SOFT, 0, true, ORIGIN, r * 3.2f, 0, argb(0.22f, GLOW));
        Vec3 axis = fx.aimDir();
        List<Vec3> past = c.pastOffsets(tail + 10);
        // tail first so the ball draws over it
        for (int i = 1; i < past.size(); i++) {
            float f = i / (float) (tail + 10);
            Vec3 p = past.get(i);
            if (i <= tail) {
                float s = r * (1.05f - f * 0.9f);
                c.sprite(FxTex.FLAME, i * 5 + (int) (c.age / 2), true, p, s, c.rollToward(axis.scale(-1)) + (c.h(i) - 0.5f) * 40,
                        argb(0.8f * (1 - f), 0xFFFFFF));
            }
            if (i > tail / 3) {
                float sf = (i - tail / 3f) / (tail + 10 - tail / 3f);
                c.sprite(FxTex.SMOKE, i * 3, false, p.add(0, sf * r * 1.2, 0), r * (0.6f + sf * 1.2f), c.h(i + 50) * 360 + c.age * 2,
                        argb(0.55f * (1 - sf) * spawn, SMOKE));
            }
        }
        for (int i = 0; i < n; i++) {
            Vec3 d = rot(sphere(i, n), axis, c.age * 0.22 + i);
            Vec3 at = d.scale(r * 0.62);
            float roll = c.rollToward(d.add(axis.scale(-0.8)));
            c.sprite(FxTex.FLAME, i * 7 + (int) (c.age / 1.5f), true, at, r * 0.72f, roll, argb(0.9f, 0xFFFFFF));
        }
        c.sprite(FxTex.SOFT, 0, true, ORIGIN, r * 1.25f, 0, argb(0.85f, EMBER));
        c.sprite(FxTex.SOFT, 0, true, ORIGIN, r * 0.75f, 0, argb(0.9f, CORE));
    }

    /** An exploding fireball: a swelling shell of tongues, a flash, embers on arcs and smoke rolling up. */
    static void burst(SpellFx fx, FxCanvas c, float R, int n, boolean smoke) {
        float p = c.life01(), e = ease(p * 1.6f);
        if (c.age < 6) c.sprite(FxTex.SOFT, 0, true, ORIGIN, R * (1.2f + c.age * 0.25f), 0, argb(0.7f * (1 - c.age / 6f), CORE));
        for (int i = 0; i < n; i++) {
            Vec3 d = sphere(i, n);
            if (d.y < -0.35) d = new Vec3(d.x, -0.35 + (d.y + 0.35) * 0.2, d.z);
            Vec3 at = d.scale(R * (0.25f + 0.65f * e)).add(0, R * 0.2 * p, 0);
            float a = (1 - p) * (1 - p) * 0.95f;
            c.sprite(FxTex.FLAME, i * 3 + (int) (c.age / 2), true, at, R * (0.55f - 0.2f * p), c.rollToward(d.add(0, 0.6, 0)), argb(a, 0xFFFFFF));
        }
        int sparks = n;
        for (int i = 0; i < sparks; i++) {
            Vec3 d = sphere(i * 3 + 1, sparks * 3).add(0, 0.55, 0).normalize();
            float sp = R * (0.9f + c.h(i) * 0.9f);
            float t = c.age;
            Vec3 at = d.scale(sp * ease(t / 12f)).add(0, -0.012 * t * t, 0);
            c.sprite(FxTex.SPARK, 0, true, at, 0.12f + R * 0.02f, 0, argb(clamp(1 - p * 1.4f), EMBER));
        }
        if (smoke) {
            for (int i = 0; i < 10; i++) {
                float t0 = 0.15f + i * 0.03f;
                if (p < t0) continue;
                float q = (p - t0) / (1 - t0);
                Vec3 at = new Vec3((c.h(i) - 0.5) * R * 0.8, R * (0.3 + q * 1.6 + i * 0.05), (c.h(i + 9) - 0.5) * R * 0.8);
                c.sprite(FxTex.SMOKE, i, false, at, R * (0.45f + q * 0.7f), c.h(i + 3) * 360 + c.age * 2, argb(0.6f * (1 - q), SMOKE));
            }
        }
        c.sprite(FxTex.SOFT, 0, true, ORIGIN, R * 2.4f, 0, argb(0.3f * (1 - p), GLOW));
    }

    /** Dragon Flame: tongues poured from the mouth along the aim, widening and cooling; a hot core line; smoke past 70%. */
    static void stream(SpellFx fx, FxCanvas c) {
        Entity e = fx.follow();
        float eye = e instanceof LivingEntity le ? le.getEyeHeight() : 1.6f;
        Vec3 d = fx.aimDir();
        Vec3 mouth = new Vec3(0, eye - 0.18, 0).add(d.scale(0.55));
        float len = Math.max(0.5f, c.len()), w = c.size();
        Vec3 right = perp(d), up = right.cross(d).normalize();
        int m = Math.max(12, (int) (len * 2.2f));
        float speed = 0.85f;
        for (int i = 0; i < m; i++) {
            float dist = (c.age * speed + i * len / m) % len;
            float f = dist / len;
            float rad = w * (0.12f + 0.55f * f);
            double wob = c.h(i) * 6.28;
            Vec3 at = mouth.add(d.scale(dist)).add(right.scale(Math.sin(wob + c.age * 0.4) * rad * 0.35)).add(up.scale(Math.cos(wob) * rad * 0.25 + f * f * 0.6));
            float a = clamp(f * 8) * (1 - f * f) * 0.95f;
            c.sprite(FxTex.FLAME, i * 5 + (int) (c.age / 1.5f), true, at, rad * 1.5f + 0.15f, c.rollToward(d.add(0, 0.25, 0)), argb(a, 0xFFFFFF));
            if (f > 0.65f) c.sprite(FxTex.SMOKE, i, false, at.add(0, rad * 0.9, 0), rad * 1.4f, c.h(i + 7) * 360, argb(0.35f * (f - 0.65f) / 0.35f, SMOKE));
        }
        c.ribbon(FxCanvas.Layer.HOT, mouth, mouth.add(d.scale(len * 0.6)), w * 0.35f, w * 0.05f, argb(0.6f, CORE), argb(0f, EMBER));
        c.sprite(FxTex.SOFT, 0, true, mouth, 0.45f, 0, argb(0.9f, CORE));
        c.sprite(FxTex.SOFT, 0, true, mouth.add(d.scale(len)), w * 1.6f, 0, argb(0.35f, GLOW));
    }

    /** Fire seas: rows of tall tongues on the ground behind a front that rolls out, tallest at the front edge. */
    static void sea(SpellFx fx, FxCanvas c) {
        boolean giant = c.style() > 0;
        int maxT = Math.max(10, fx.life() - 50);
        float len = c.len(), width = c.size();
        float grow = clamp(c.age / (maxT * 0.55f));
        float front = len * ease(grow);
        float fade = 1 - smooth((c.age - maxT) / 50f);
        Vec3 d = fx.aimDir(), right = perp(d);
        float step = giant ? 1.4f : 1.15f;
        int rows = (int) (front / step) + 1;
        for (int j = 0; j < rows; j++) {
            float along = j * step;
            float half = width * 0.5f * (0.35f + 0.65f * Math.min(1f, along / Math.max(1f, len * 0.6f)));
            float behind = (front - along) / Math.max(1f, len * 0.35f);
            float inten = clamp(1.2f - behind) * fade;
            if (inten <= 0.02f) continue;
            int cols = Math.max(1, (int) (half * 2 / step));
            for (int k = 0; k <= cols; k++) {
                float side = -half + k * (half * 2 / cols) + (c.h(j * 97 + k) - 0.5f) * step * 0.6f;
                Vec3 g = c.onGround(d.scale(along).add(right.scale(side)), 0f);
                float edge = 1 - Math.abs(side) / (half + 0.01f) * 0.4f;
                float hgt = (giant ? 5.5f : 3.2f) * inten * edge * (0.75f + 0.25f * (float) Math.sin(c.age * 0.35 + j * 1.3 + k));
                int cell = j * 13 + k * 7 + (int) (c.age / 2);
                c.sprite(FxTex.FLAME, cell, true, g.add(0, hgt * 0.45, 0), hgt * 0.55f, (c.h(j + k * 31) - 0.5f) * 14, argb(0.85f * inten, 0xFFFFFF));
                if ((j + k) % 2 == 0)
                    c.sprite(FxTex.FLAME, cell + 5, true, g.add(0, hgt * 0.95, 0), hgt * 0.32f, (c.h(j * 3 + k) - 0.5f) * 20, argb(0.7f * inten, 0xFFFFFF));
                if ((j * 7 + k) % 5 == 0)
                    c.sprite(FxTex.SMOKE, cell, false, g.add(0, hgt * 1.4 + behind * 1.5, 0), hgt * 0.5f + behind, c.h(j * 11 + k) * 360,
                            argb(0.4f * inten, SMOKE));
            }
            c.decal(FxTex.SOFT, true, d.scale(along), half + 0.6f, 0, argb(0.18f * inten, GLOW));
        }
    }
}
