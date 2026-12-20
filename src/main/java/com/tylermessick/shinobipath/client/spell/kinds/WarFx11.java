package com.tylermessick.shinobipath.client.spell.kinds;

import com.tylermessick.shinobipath.client.spell.FxCanvas;
import com.tylermessick.shinobipath.client.spell.FxCanvas.Layer;
import com.tylermessick.shinobipath.client.spell.SpellKinds;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import static com.tylermessick.shinobipath.client.spell.FxCanvas.ORIGIN;
import static com.tylermessick.shinobipath.client.spell.FxCanvas.argb;
import static com.tylermessick.shinobipath.client.spell.kinds.FxUtil.*;

/** 1.1 effects: Karma, Iron Sand, Purple Lightning, and the two Hollow wanderers. Cubes only. */
public final class WarFx11 {
    private WarFx11() {}

    static final int SEAL = 0x1A0E2A, SEAL_L = 0x7A5AC8, IRON = 0x2A2A30, IRON_L = 0x6A6A78, PUR = 0x8A4AE0, PUR_L = 0xE0C8FF, WHITE = 0xFFFFFF,
            PALE = 0xF0ECE4, HORN = 0xE8E0D0, RED = 0xC02A2A, FRUIT = 0xC83A5A;

    /** A zigzag of cubes from the origin along {@code d}, {@code len} long. */
    static void bolt(FxCanvas c, Vec3 d, float len, float alpha, int a, int b, int seed) {
        Vec3 side = perp(d), up = side.cross(d).normalize();
        Vec3 prev = ORIGIN;
        int n = Math.max(4, (int) (len / 1.2f));
        for (int i = 1; i <= n; i++) {
            float t = i / (float) n;
            double jx = Math.sin((i + seed) * 12.9898) * 0.35, jy = Math.sin((i + seed) * 78.233) * 0.35;
            Vec3 p = d.scale(t * len).add(side.scale(i == n ? 0 : jx)).add(up.scale(i == n ? 0 : jy));
            c.rod(Layer.HOT, prev, p, 0.07f, argb(alpha, a));
            c.voxel(Layer.GLOW, p, 0.1f, i * 30, argb(alpha * 0.6f, b));
            prev = p;
        }
    }

    public static void register() {
        // ---------------------------------------------------------------- Karma
        SpellKinds.register("karma_palm", (fx, c) -> {
            Entity e = fx.follow();
            if (e == null) return;
            Vec3 f = e.getViewVector(1f).multiply(1, 0, 1).normalize(), side = perp(f);
            Vec3 palm = f.scale(0.6).add(side.scale(0.3)).add(0, e.getBbHeight() * 0.6, 0);
            float pulse = 0.15f + 0.03f * (float) Math.sin(c.age * 0.4);
            c.voxel(Layer.INK, palm, pulse, 45, argb(0.9f, SEAL));
            c.voxel(Layer.GLOW, palm, pulse * 0.5f, 45, argb(0.9f, SEAL_L));
        });
        SpellKinds.register("karma_beam", (fx, c) -> {
            Vec3 d = fx.aimDir();
            float p = c.life01(), w = c.size();
            c.rod(Layer.INK, ORIGIN, d.scale(c.len()), 0.3f * w * (1 - p), argb(0.9f * (1 - p), SEAL));
            c.rod(Layer.GLOW, ORIGIN, d.scale(c.len()), 0.15f * w * (1 - p), argb(0.9f * (1 - p), SEAL_L));
        });
        SpellKinds.register("karma_mark", (fx, c) -> {
            Entity e = fx.follow();
            if (e == null) return;
            float h = e.getBbHeight();
            for (int y = 0; y < 5; y++) for (int k = 0; k < 4; k++) {
                if ((y + k) % 2 == 1) continue;
                double ang = k * Math.PI / 2 + Math.PI / 4;
                c.voxel(Layer.INK, new Vec3(Math.cos(ang) * 0.32, 0.3 + y * h / 5.5, Math.sin(ang) * 0.32), 0.07f, 45, argb(0.85f, SEAL));
            }
        });
        // ---------------------------------------------------------------- Iron Sand
        SpellKinds.register("iron_spikes", (fx, c) -> {
            Vec3 d = fx.aimDir().multiply(1, 0, 1).normalize();
            float p = c.life01(), reach = c.len() * ease(Math.min(1f, p * 3)), fade = 1 - Math.max(0, p - 0.7f) * 3.3f;
            for (int i = 0; i * 1.2f < reach; i++) {
                Vec3 base = c.onGround(d.scale(1 + i * 1.2), 0f);
                float h = 0.6f + (i % 3) * 0.4f;
                c.rod(Layer.INK, base, base.add(0, h * fade, 0), 0.12f, argb(0.95f, i % 2 == 0 ? IRON : IRON_L));
            }
        });
        SpellKinds.register("iron_arm", (fx, c) -> {
            Entity e = fx.follow();
            if (e == null) return;
            Vec3 d = fx.aimDir(), side = perp(d);
            float p = c.life01(), r = c.size();
            double ang = Math.toRadians(-70 + p * 140);
            Vec3 dir = d.scale(Math.cos(ang)).add(side.scale(Math.sin(ang)));
            Vec3 sh = new Vec3(0, e.getBbHeight() * 0.7, 0);
            for (int i = 1; i <= 7; i++) c.voxel(Layer.INK, sh.add(dir.scale(i * r / 7)), 0.22f + i * 0.04f, i * 15, argb(0.9f * (1 - p * 0.4f), i % 2 == 0 ? IRON : IRON_L));
        });
        SpellKinds.register("iron_rise", (fx, c) -> BeastFx.slam(c, IRON, IRON_L));
        // ---------------------------------------------------------------- Purple Lightning
        SpellKinds.register("purple_bolt", (fx, c) -> bolt(c, fx.aimDir(), c.len(), 1 - c.life01(), PUR_L, PUR, (int) (c.age / 2)));
        SpellKinds.register("lightning_hound", (fx, c) -> {
            Vec3 d = fx.aimDir().multiply(1, 0, 1).normalize(), side = perp(d);
            float flick = (float) Math.sin(c.age * 1.3) * 0.05f;
            c.voxel(Layer.HOT, ORIGIN, 0.22f, 0, argb(0.9f, PUR_L));
            c.voxel(Layer.GLOW, d.scale(0.35).add(0, 0.15, 0), 0.16f, 0, argb(0.9f, PUR));
            for (int k = -1; k <= 1; k += 2) {
                c.voxel(Layer.GLOW, d.scale(0.45).add(side.scale(k * 0.1)).add(0, 0.35, 0), 0.06f, 45, argb(0.9f, PUR_L));
                c.rod(Layer.GLOW, side.scale(k * 0.12).add(d.scale(0.15)), side.scale(k * 0.12).add(d.scale(0.15)).add(0, -0.4 + flick, 0), 0.04f, argb(0.8f, PUR));
                c.rod(Layer.GLOW, side.scale(k * 0.12).add(d.scale(-0.15)), side.scale(k * 0.12).add(d.scale(-0.15)).add(0, -0.4 - flick, 0), 0.04f, argb(0.8f, PUR));
            }
            for (int i = 1; i <= 4; i++) c.voxel(Layer.GLOW, d.scale(-0.3 - i * 0.2), 0.08f, i * 40, argb(0.6f - i * 0.12f, PUR));
        });
        SpellKinds.register("purple_burst", (fx, c) -> BeastFx.slam(c, PUR, PUR_L));
        SpellKinds.register("purple_mark", (fx, c) -> {
            float p = c.life01();
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++)
                c.voxel(Layer.GLOW, c.onGround(new Vec3(x * 0.4, 0, z * 0.4), 0.04f), 0.15f, 0, argb(0.3f + 0.5f * p, (x + z) % 2 == 0 ? PUR : PUR_L));
        });
        SpellKinds.register("purple_strike", (fx, c) -> {
            float p = c.life01();
            bolt(c, new Vec3(0, -1, 0), 0.01f, 0, PUR, PUR, 0);
            Vec3 top = new Vec3(0, 14, 0);
            Vec3 prev = top;
            for (int i = 1; i <= 8; i++) {
                Vec3 q = new Vec3(Math.sin(i * 7.1 + (int) (c.age / 2)) * 0.5, 14 - i * 1.75, Math.cos(i * 3.3) * 0.5);
                if (i == 8) q = ORIGIN;
                c.rod(Layer.HOT, prev, q, 0.1f, argb(1 - p, PUR_L));
                prev = q;
            }
        });
        // ---------------------------------------------------------------- the Hollow wanderers
        SpellKinds.register("heir_return", (fx, c) -> {
            Vec3 d = fx.aimDir();
            float p = c.life01();
            c.voxel(Layer.HOT, d.scale(c.size() * ease(p)), 0.3f, c.age * 15, argb(1 - p * 0.5f, SEAL_L));
            c.voxel(Layer.INK, d.scale(c.size() * ease(p)), 0.18f, -c.age * 15, argb(1 - p * 0.5f, SEAL));
        });
        SpellKinds.register("heir_drink", (fx, c) -> {
            float p = c.life01();
            for (int i = 0; i < 6; i++) c.voxel(Layer.GLOW, sphere(i, 6).scale(1.2 * (1 - p)), 0.1f, i * 40, argb(0.8f * (1 - p), i % 2 == 0 ? SEAL_L : WHITE));
        });
        SpellKinds.register("heir_horns", (fx, c) -> {
            Entity e = fx.follow();
            if (e == null) return;
            float yaw = (float) Math.toRadians(e.getYRot()), h = e.getBbHeight();
            Vec3 side = new Vec3(Math.cos(yaw), 0, Math.sin(yaw));
            for (int k = -1; k <= 1; k += 2) for (int i = 0; i < 4; i++)
                c.voxel(Layer.GLOW, side.scale(k * (0.14 + i * 0.03)).add(0, h + i * 0.12, 0), 0.05f, 0, argb(0.95f, i == 3 ? RED : HORN));
        });
        SpellKinds.register("chakra_fruit", (fx, c) -> {
            float p = c.life01(), s = c.size() * (1 - p * 0.7f);
            c.voxel(Layer.GLOW, ORIGIN, s * 0.5f, c.age * 3, argb(0.9f, FRUIT));
            c.voxel(Layer.GLOW, new Vec3(0, s * 0.6, 0), s * 0.15f, 0, argb(0.9f, 0x4B7546));
        });
        SpellKinds.register("elder_axe", (fx, c) -> {
            Vec3 d = fx.aimDir(), side = perp(d);
            float p = c.life01(), r = c.size();
            for (int i = 0; i < 12; i++) {
                float t = i / 11f;
                if (t > p * 1.8f) break;
                double a = Math.toRadians(-80 + t * 160);
                c.voxel(Layer.GLOW, d.scale(Math.cos(a) * r * 0.8).add(side.scale(Math.sin(a) * r * 0.8)), 0.28f, i * 30, argb(0.75f * (1 - p), i % 2 == 0 ? PALE : SEAL_L));
            }
        });
        SpellKinds.register("rod_line", (fx, c) -> {
            Vec3 d = fx.aimDir().multiply(1, 0, 1).normalize();
            float p = c.life01();
            boolean up = p > 0.45f;
            for (int i = 0; i * 1.6f < c.size(); i++) {
                Vec3 base = c.onGround(d.scale(1 + i * 1.6), 0f);
                if (up) c.rod(Layer.INK, base, base.add(0, 1.4 + (i % 2) * 0.4, 0), 0.06f, argb(1f, 0x1A1620));
                else c.voxel(Layer.GLOW, base.add(0, 0.05, 0), 0.12f, 45, argb(0.6f, SEAL_L));
            }
        });
        // ---------------------------------------------------------------- 1.1 summons
        SpellKinds.register("poison_breath", (fx, c) -> {
            Vec3 d = fx.aimDir(), side = perp(d);
            float p = c.life01(), len = c.size();
            for (int i = 0; i < 14; i++) {
                float t = (i / 14f + c.age * 0.06f) % 1f;
                Vec3 at = d.scale(t * len).add(side.scale(((i % 3) - 1) * t * len * 0.25)).add(0, ((i % 2) - 0.5) * t * 0.6, 0);
                c.voxel(Layer.GLOW, at, 0.15f + t * 0.3f, i * 25, argb(0.55f * (1 - p) * (1 - t * 0.5f), i % 2 == 0 ? 0x7AB040 : 0xB0E060));
            }
        });
        // mirage: rows of pale cubes shimmering sideways over the field
        SpellKinds.register("mirage", (fx, c) -> {
            float p = c.life01(), r = c.size();
            for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) {
                float shift = (float) Math.sin(c.age * 0.2 + z) * 0.4f;
                c.voxel(Layer.GLOW, new Vec3(x * r / 3.5 + shift, 0.4 + (x + z & 1) * 0.3, z * r / 3.5), 0.18f, 0, argb(0.25f * (1 - p), (x + z) % 2 == 0 ? 0xE8D8F0 : 0xC8E8F8));
            }
        });
        SpellKinds.register("acid_spit", (fx, c) -> BeastFx.slam(c, 0x9AD040, 0xE0F080));
        SpellKinds.register("slug_heal", (fx, c) -> {
            float p = c.life01(), r = c.size();
            for (int k = 0; k < 4; k++) {
                Vec3 dir = new Vec3(k < 2 ? (k == 0 ? 1 : -1) : 0, 0, k >= 2 ? (k == 2 ? 1 : -1) : 0);
                c.voxel(Layer.GLOW, dir.scale(r * ease(p) * 0.6).add(0, 0.3 + p, 0), 0.12f, 45, argb(0.6f * (1 - p), 0x3FD47A));
            }
        });
        SpellKinds.register("hawk_dive", (fx, c) -> {
            Vec3 d = fx.aimDir();
            float p = c.life01();
            for (int i = 1; i <= 6; i++) c.voxel(Layer.GLOW, d.scale(-i * 0.5), 0.1f, i * 30, argb(0.5f * (1 - p) * (1 - i / 7f), 0xF0E8D8));
        });
    }
}
