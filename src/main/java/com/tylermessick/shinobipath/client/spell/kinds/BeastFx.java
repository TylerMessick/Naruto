package com.tylermessick.shinobipath.client.spell.kinds;

import com.tylermessick.shinobipath.client.spell.FxCanvas;
import com.tylermessick.shinobipath.client.spell.FxCanvas.Layer;
import com.tylermessick.shinobipath.client.spell.SpellKinds;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import static com.tylermessick.shinobipath.client.spell.FxCanvas.ORIGIN;
import static com.tylermessick.shinobipath.client.spell.FxCanvas.argb;
import static com.tylermessick.shinobipath.client.spell.kinds.FxUtil.*;

/** Effects for the Eight-Tails and Nine-Tails and the Tailed Beast Bomb, in the blocky style. */
public final class BeastFx {
    private BeastFx() {}

    static final int FOX = 0xFF6A1A, FOX_L = 0xFFC060, FOX_D = 0x9A1A0A, INK = 0x2A1A3A, INK_L = 0x6A4A8A, OX = 0x8A5A9A;

    /** A blocky chakra cloak: chunky cubes around the body, ears, and n tails of stacked cubes swaying behind. */
    static void cloak(FxCanvas c, Entity f, int tails, int col, int light, boolean horns) {
        float yaw = (float) Math.toRadians(f.getYRot()), h = f.getBbHeight();
        Vec3 back = new Vec3(Math.sin(yaw), 0, -Math.cos(yaw)), side = new Vec3(Math.cos(yaw), 0, Math.sin(yaw));
        for (int i = 0; i < 14; i++) {
            double ang = Math.PI * 2 * i / 14 + c.age * 0.03;
            Vec3 at = new Vec3(Math.cos(ang) * 0.42, 0.25 + (i % 5) * 0.36, Math.sin(ang) * 0.42);
            c.voxel(Layer.GLOW, at, 0.11f + 0.03f * (float) Math.sin(c.age * 0.4 + i), c.age * 3 + i * 40, argb(0.6f, i % 3 == 0 ? light : col));
        }
        for (int k = -1; k <= 1; k += 2) {
            Vec3 base = new Vec3(0, h + 0.05, 0).add(side.scale(k * 0.2));
            if (horns) c.rod(Layer.GLOW, base, base.add(side.scale(k * 0.3)).add(0, 0.25, 0), 0.07f, argb(0.85f, light));
            else c.voxel(Layer.GLOW, base.add(0, 0.12, 0), 0.1f, f.getYRot(), argb(0.85f, col));
        }
        for (int tIdx = 0; tIdx < tails; tIdx++) {
            double spread = (tIdx - (tails - 1) / 2.0) * 0.35;
            Vec3 prev = back.scale(0.3).add(0, 0.9, 0);
            for (int s = 1; s <= 6; s++) {
                float t = s / 6f;
                Vec3 at = back.scale(0.3 + t * 1.3).add(side.scale(spread * t * 2 + Math.sin(c.age * 0.15 - s * 0.7 + tIdx) * 0.2 * t))
                        .add(0, 0.9 + Math.sin(t * Math.PI * 0.8) * 0.9, 0);
                c.rod(Layer.GLOW, prev, at, 0.16f - t * 0.08f, argb(0.75f, s % 2 == 0 ? light : col));
                prev = at;
            }
        }
    }

    static void slam(FxCanvas c, int a, int b) {
        float p = c.life01(), r = c.size();
        for (int i = 0; i < 22; i++) {
            Vec3 d = sphere(i, 44);
            if (d.y < 0) d = new Vec3(d.x, -d.y, d.z);
            Vec3 at = d.scale(r * ease(Math.min(1f, p * 2f))).add(0, -p * p * r * 0.5, 0);
            c.voxel(i % 2 == 0 ? Layer.GLOW : Layer.HOT, at, r * 0.09f * (1 - p * 0.6f), i * 37f + c.age * 6, argb(0.85f * (1 - p), i % 2 == 0 ? a : b));
        }
    }

    public static void register() {
        SpellKinds.register("kurama_cloak", (fx, c) -> { if (fx.follow() != null) cloak(c, fx.follow(), 4, FOX, FOX_L, false); });
        SpellKinds.register("gyuki_cloak", (fx, c) -> { if (fx.follow() != null) cloak(c, fx.follow(), 4, INK_L, OX, true); });
        SpellKinds.register("chakra_slam", (fx, c) -> slam(c, FOX, FOX_L));
        SpellKinds.register("chakra_collapse", (fx, c) -> slam(c, FOX_D, FOX));
        SpellKinds.register("chakra_burst", (fx, c) -> slam(c, FOX_L, FOX));
        SpellKinds.register("ink_slam", (fx, c) -> slam(c, INK, INK_L));
        SpellKinds.register("ink_collapse", (fx, c) -> slam(c, INK, 0x111111));
        SpellKinds.register("ink_burst", (fx, c) -> slam(c, INK_L, OX));
        SpellKinds.register("fox_fire", (fx, c) -> {
            c.voxel(Layer.HOT, ORIGIN, c.size() * 0.7f, c.age * 18, argb(0.95f, FOX_L));
            c.voxel(Layer.GLOW, ORIGIN, c.size(), c.age * 11, argb(0.6f, FOX));
        });
        SpellKinds.register("fox_burst", (fx, c) -> slam(c, FOX_L, FOX));
        // Tailed Beast Bomb: a black core inside a dark violet shell of cubes, swirling inward while it charges
        SpellKinds.register("beast_bomb_charge", (fx, c) -> {
            float r = c.size();
            c.voxel(Layer.INK, ORIGIN, r * 0.55f, c.age * 6, argb(1f, 0x0A0610));
            for (int i = 0; i < 20; i++) {
                float t = (c.age * 0.06f + c.h(i)) % 1f;
                Vec3 at = sphere(i, 20).scale(r * (1.8f - t * 1.2f));
                c.voxel(Layer.GLOW, at, r * 0.1f, i * 40 + c.age * 9, argb(0.8f * t, i % 2 == 0 ? 0xFFFFFF : 0x6A4A9A));
            }
        });
        SpellKinds.register("beast_bomb", (fx, c) -> {
            float r = c.size();
            c.voxel(Layer.INK, ORIGIN, r * 0.75f, c.age * 8, argb(1f, 0x0A0610));
            c.voxel(Layer.GLOW, ORIGIN, r, c.age * 5, argb(0.45f, 0x6A4A9A));
        });
        SpellKinds.register("beast_bomb_blast", (fx, c) -> {
            float p = c.life01(), r = c.size();
            c.voxel(Layer.HOT, ORIGIN, r * 0.6f * ease(p * 3) * (1 - p), c.age * 4, argb(0.9f * (1 - p), 0xFFF4E0));
            for (int i = 0; i < 36; i++) {
                Vec3 at = sphere(i, 36).scale(r * ease(Math.min(1f, p * 1.6f)) * (0.7f + 0.3f * c.h(i)));
                c.voxel(i % 3 == 0 ? Layer.INK : Layer.GLOW, at, r * 0.08f * (1 - p * 0.7f), i * 31 + c.age * 5, argb(0.9f * (1 - p), i % 3 == 0 ? 0x1A1020 : i % 3 == 1 ? 0x8A6AB0 : 0xFFFFFF));
            }
        });
        // a great purple-grey tentacle of stacked boxes from origin to the target, suckers on the underside
        SpellKinds.register("tentacle", (fx, c) -> {
            Vec3 to = fx.target() == null ? fx.aimDir().scale(6) : fx.target().subtract(fx.position());
            float grow = Math.min(1f, c.age / 5f), w = c.size();
            Vec3 side = perp(to.normalize());
            Vec3 prev = ORIGIN;
            for (int i = 1; i <= 12; i++) {
                float t = i / 12f * grow;
                Vec3 at = to.scale(t).add(side.scale(Math.sin(t * Math.PI * 2 + c.age * 0.3) * 0.3 * w)).add(0, Math.sin(t * Math.PI) * 0.6 * w, 0);
                c.rod(Layer.INK, prev, at, w * (0.32f - t * 0.18f), argb(1f, i % 2 == 0 ? OX : 0x7A4A8A));
                if (i % 2 == 0) c.voxel(Layer.GLOW, at.add(0, -w * 0.25f, 0), w * 0.06f, 0, argb(1f, 0xE8C8E8));
                prev = at;
            }
        });
        // Lariat: lightning cubes streaming off an outstretched arm while charging
        SpellKinds.register("lariat", (fx, c) -> {
            Entity e = fx.follow();
            if (e == null) return;
            Vec3 d = fx.aimDir(), side = perp(d);
            Vec3 arm = new Vec3(0, e.getBbHeight() * 0.7, 0).add(side.scale(0.8));
            c.rod(Layer.HOT, new Vec3(0, e.getBbHeight() * 0.7, 0), arm, 0.12f, argb(0.8f, 0xD6ECFF));
            for (int i = 0; i < 10; i++) {
                Vec3 at = arm.add(sphere((i + (int) c.age) % 20, 20).scale(0.5)).subtract(d.scale(c.h(i) * 1.5));
                c.voxel(Layer.HOT, at, 0.07f, i * 30, argb(0.9f, i % 2 == 0 ? 0x5AA8FF : 0xFFFFFF));
            }
        });
    }
}
