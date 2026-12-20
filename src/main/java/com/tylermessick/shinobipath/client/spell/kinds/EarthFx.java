package com.tylermessick.shinobipath.client.spell.kinds;

import com.tylermessick.shinobipath.client.spell.FxCanvas;
import com.tylermessick.shinobipath.client.spell.FxTex;
import com.tylermessick.shinobipath.client.spell.SpellKinds;
import com.tylermessick.shinobipath.entity.SpellFx;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import static com.tylermessick.shinobipath.client.spell.FxCanvas.ORIGIN;
import static com.tylermessick.shinobipath.client.spell.FxCanvas.argb;
import static com.tylermessick.shinobipath.client.spell.kinds.FxUtil.*;

/**
 * Earth Release looks, built from real blocks of the ground they come out of: chunks thrown on arcs, an earth dragon
 * head of stacked rock, mud balls, mounds; plus dust that hangs low and cracked-ground decals.
 */
public final class EarthFx {
    private EarthFx() {}

    static final int DUST = 0x9C8A70, MUD = 0x4A3424;

    public static void register() {
        SpellKinds.register("wall_ghost", (fx, c) -> {
            Vec3 a = fx.aimDir().multiply(1, 0, 1).normalize();
            float w = c.size(), h = c.len();
            Vec3 l = a.scale(-w / 2), r = a.scale(w / 2 + 1);
            Vec3 n = new Vec3(-a.z, 0, a.x).scale(0.5);
            Vec3 b0 = c.onGround(l, 0.02f).subtract(n), b1 = c.onGround(r, 0.02f).subtract(n);
            float pulse = 0.25f + 0.1f * (float) Math.sin(c.age * 0.3);
            c.quad(FxCanvas.Layer.GLOW, b0, b1, b1.add(0, h, 0), b0.add(0, h, 0), argb(pulse, 0xE8D2A0));
            c.ribbon(FxCanvas.Layer.HOT, b0, b1, 0.06f, argb(0.7f, 0xFFE8B0));
            c.ribbon(FxCanvas.Layer.HOT, b0.add(0, h, 0), b1.add(0, h, 0), 0.06f, argb(0.7f, 0xFFE8B0));
            c.ribbon(FxCanvas.Layer.HOT, b0, b0.add(0, h, 0), 0.06f, argb(0.7f, 0xFFE8B0));
            c.ribbon(FxCanvas.Layer.HOT, b1, b1.add(0, h, 0), 0.06f, argb(0.7f, 0xFFE8B0));
        });
        SpellKinds.register("earth_rise", (fx, c) -> {
            Vec3 a = fx.aimDir().multiply(1, 0, 1).normalize();
            float p = c.life01(), w = c.size();
            for (int i = 0; i < (int) w + 2; i++) {
                float s = -w / 2 + i;
                Vec3 g = c.onGround(a.scale(s), 0.2f);
                c.sprite(FxTex.SMOKE, i, false, g.add(0, p * 1.5, 0), 0.8f + p * 1.5f, c.h(i) * 360, argb(0.55f * (1 - p), DUST));
            }
            debris(fx, c, w * 0.4f, 18, p);
            c.decal(FxTex.CRACK, false, ORIGIN, w * 0.6f, c.h(3) * 360, argb(0.6f * (1 - smooth((p - 0.6f) / 0.4f)), 0x1A120A));
        });
        SpellKinds.register("burrow", (fx, c) -> {
            float p = c.life01();
            debris(fx, c, c.size(), 14, p);
            for (int i = 0; i < 6; i++) c.sprite(FxTex.SMOKE, i, false, sphere(i, 6).multiply(1, 0.3, 1).scale(c.size() * (0.5 + p)).add(0, 0.4 + p, 0),
                    c.size() * (0.6f + p * 0.6f), c.h(i) * 360, argb(0.55f * (1 - p), DUST));
            c.decal(FxTex.CRACK, false, ORIGIN, c.size() * 1.3f, c.h(1) * 360, argb(0.7f * (1 - p), 0x1A120A));
        });
        SpellKinds.register("burrow_trail", (fx, c) -> {
            Vec3 t = fx.target();
            if (t == null) return;
            Vec3 end = t.subtract(c.world);
            float p = ease(c.life01() * 1.15f);
            for (int i = 0; i < 16; i++) {
                float f = i / 15f;
                if (f > p) break;
                Vec3 g = c.onGround(end.scale(f), 0.05f);
                float a = 1 - (p - f) * 2;
                if (a <= 0) continue;
                c.block(c.groundBlock(end.scale(f)), g.add(0, 0.1 * a, 0), 0.35f * a, c.h(i) * 360, c.h(i + 2) * 40, 0);
                c.sprite(FxTex.SMOKE, i, false, g.add(0, 0.3, 0), 0.6f, c.h(i) * 360, argb(0.45f * a, DUST));
            }
        });
        SpellKinds.register("earth_mound", (fx, c) -> {
            Entity e = fx.follow();
            if (e == null) return;
            float w = c.size() + 0.5f, h = c.len() * 0.78f * ease(c.age / 6f);
            float out = 1 - smooth((c.life01() - 0.9f) / 0.1f);
            BlockState st = Blocks.COARSE_DIRT.defaultBlockState();
            for (int i = 0; i < 10; i++) {
                double ang = i * Math.PI * 2 / 10;
                for (int k = 0; k < 3; k++) {
                    float y = h * (k + 0.5f) / 3f;
                    float rr = w * 0.55f * (1 - k * 0.12f);
                    c.block(st, new Vec3(Math.cos(ang) * rr, y, Math.sin(ang) * rr), 0.5f * out, (float) Math.toDegrees(-ang), c.h(i * 3 + k) * 20, 0);
                }
            }
        });
        SpellKinds.register("earth_dragon_head", EarthFx::dragonHead);
        SpellKinds.register("mud_bullet", (fx, c) -> {
            float r = c.size();
            c.block(Blocks.MUD.defaultBlockState(), ORIGIN, r * 1.2f, c.age * 25, c.age * 17, 0);
            for (int i = 0; i < 4; i++) c.sprite(FxTex.SMOKE, i, false, sphere(i, 4).scale(r * 0.5), r * 0.7f, c.h(i) * 360 + c.age * 9, argb(0.8f, MUD));
            java.util.List<Vec3> past = c.pastOffsets(8);
            for (int i = 2; i < past.size(); i++) c.sprite(FxTex.SMOKE, i, false, past.get(i), r * (0.6f - i * 0.05f), c.h(i) * 360, argb(0.5f * (1 - i / 8f), MUD));
        });
        SpellKinds.register("mud_burst", (fx, c) -> {
            float p = c.life01(), R = c.size();
            for (int i = 0; i < 16; i++) {
                Vec3 d = sphere(i, 16);
                d = new Vec3(d.x, Math.abs(d.y) * 0.7 + 0.3, d.z).normalize();
                float t = c.age;
                Vec3 at = d.scale(R * 0.16 * t).add(0, -0.03 * t * t, 0);
                c.sprite(FxTex.SMOKE, i, false, at, 0.25f, 0, argb(clamp(1.2f - p * 1.3f), MUD));
            }
            c.decal(FxTex.SMOKE, false, ORIGIN, R * 1.1f, c.h(1) * 360, argb(0.7f * (1 - p * p), MUD));
        });
        SpellKinds.register("light_rock", (fx, c) -> {
            Entity e = fx.follow();
            if (e == null) return;
            for (int i = 0; i < 6; i++) {
                double a = c.age * 0.07 + i * Math.PI / 3;
                Vec3 at = new Vec3(Math.cos(a) * 0.9, 0.3 + 0.35 * Math.sin(c.age * 0.1 + i), Math.sin(a) * 0.9);
                c.block(Blocks.COBBLESTONE.defaultBlockState(), at, 0.16f, c.age * 4 + i * 60, i * 30, 0);
            }
            c.sprite(FxTex.SOFT, 0, true, new Vec3(0, 0.9, 0), 1.3f, 0, argb(0.12f, 0xE8D2A0));
        });
    }

    /** Chunks of the local ground thrown up on arcs (real blocks), tumbling, plus a few pebbles. */
    static void debris(SpellFx fx, FxCanvas c, float R, int n, float p) {
        BlockState st = c.groundBlock(ORIGIN);
        for (int i = 0; i < n; i++) {
            Vec3 d = sphere(i * 2 + 1, n * 2).multiply(1, 0, 1).normalize().add(0, 1.2 + c.h(i) * 0.8, 0).normalize();
            float t = c.age;
            Vec3 at = d.scale(R * 0.12 * (0.6 + c.h(i + 4)) * t).add(0, -0.035 * t * t, 0);
            if (at.y < -0.5) continue;
            c.block(st, at, 0.18f + c.h(i + 9) * 0.22f, t * 20 * c.h(i), t * 13, 0);
        }
    }

    /** The Earth Dragon: a head of stacked rock rising from the ground; its jaw opens each time it spits (style). */
    static void dragonHead(SpellFx fx, FxCanvas c) {
        float life = fx.life(), s = c.size();
        float rise = ease(c.age / 10f), sink = 1 - smooth((c.age - (life - 15)) / 15f);
        float k = rise * sink;
        if (k <= 0.01f) return;
        Vec3 f = fx.aimDir().multiply(1, 0, 1).normalize();
        float yaw = (float) Math.toDegrees(Math.atan2(-f.x, f.z));
        BlockState rock = c.groundBlock(ORIGIN), dark = Blocks.COBBLED_DEEPSLATE.defaultBlockState();
        // neck: a column of rock leaning forward
        for (int i = 0; i < 6; i++) {
            float y = (i * 0.45f) * s * k;
            Vec3 at = new Vec3(0, y - (1 - k) * 2, 0).add(f.scale(i * 0.12 * s));
            c.block(i % 2 == 0 ? rock : dark, at, s * (0.95f - i * 0.05f), yaw + i * 7, 0, 0);
        }
        Vec3 head = new Vec3(0, 2.7 * s * k - (1 - k) * 2, 0).add(f.scale(0.9 * s));
        float open = c.style() > 0 ? 18 + 14 * (float) Math.max(0, Math.sin(c.age * 0.6)) : 6;
        c.block(rock, head, s * 0.9f, yaw, -8, 0);
        c.block(dark, head.add(f.scale(0.7 * s)).add(0, 0.12 * s, 0), s * 0.6f, yaw, -open, 0);
        c.block(dark, head.add(f.scale(0.65 * s)).add(0, -0.35 * s, 0), s * 0.5f, yaw, open, 0);
        Vec3 side = new Vec3(-f.z, 0, f.x);
        for (int j = -1; j <= 1; j += 2) {
            c.block(dark, head.add(side.scale(j * 0.35 * s)).add(0, 0.55 * s, 0).subtract(f.scale(0.3 * s)), s * 0.25f, yaw + j * 20, -40, j * 15);
            c.sprite(FxTex.SPARK, 0, true, head.add(f.scale(0.48 * s)).add(side.scale(j * 0.3 * s)).add(0, 0.25 * s, 0), 0.18f * s, 0, argb(0.9f, 0xFFC46A));
        }
        if (c.age < 12) for (int i = 0; i < 8; i++)
            c.sprite(FxTex.SMOKE, i, false, sphere(i, 8).multiply(1.4, 0.2, 1.4).scale(s), s * (0.6f + c.age * 0.05f), c.h(i) * 360, argb(0.6f * (1 - c.age / 12f), DUST));
    }
}
