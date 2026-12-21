package com.tylermessick.shinobipath.client.spell.kinds;

import com.tylermessick.shinobipath.client.spell.FxCanvas;
import com.tylermessick.shinobipath.client.spell.FxCanvas.Layer;
import com.tylermessick.shinobipath.client.spell.SpellKinds;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import static com.tylermessick.shinobipath.client.spell.FxCanvas.ORIGIN;
import static com.tylermessick.shinobipath.client.spell.FxCanvas.argb;
import static com.tylermessick.shinobipath.client.spell.kinds.FxUtil.*;

/** 0.5 effects in the blocky style: Mangekyo powers, Susanoo, Sage Mode, Storm and Scorch Release. */
public final class MangekyoFx {
    private MangekyoFx() {}

    static final int BLACK = 0x0C0810, BF_EDGE = 0x3A1A4A, SUS = 0x8A4AE0, SUS_L = 0xC8A0FF, SAGE = 0xE07A2A, NATURE = 0x9AE07A, STORM = 0x40E0D0, SCORCH = 0xFF7A2A;

    /** Black flame cubes licking upward: short-lived columns that re-roll as they rise. */
    static void blackFlames(FxCanvas c, float w, float h, int n) {
        for (int i = 0; i < n; i++) {
            float t = (c.age * 0.07f + c.h(i)) % 1f;
            double a = c.h(i + 30) * Math.PI * 2, d = c.h(i + 60) * w * 0.5;
            Vec3 at = new Vec3(Math.cos(a) * d, t * h, Math.sin(a) * d);
            c.voxel(Layer.INK, at, 0.12f * (1 - t * 0.6f) * Math.max(0.6f, w), c.h(i) * 360 + c.age * 4, argb(0.95f * (1 - t * 0.5f), i % 5 == 0 ? BF_EDGE : BLACK));
        }
    }

    /** A Susanoo body made of translucent purple boxes, built up by stage around the caster. */
    static void susanoo(FxCanvas c, Entity e, int style) {
        int stage = style % 10;
        boolean swing = style >= 10;
        float yaw = (float) Math.toRadians(e.getYRot());
        Vec3 fwd = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw)), side = new Vec3(Math.cos(yaw), 0, Math.sin(yaw));
        float s = stage == 3 ? 1.6f : stage == 2 ? 1.25f : 1f;
        float pulse = 0.5f + 0.08f * (float) Math.sin(c.age * 0.2);
        // the ribcage: curved bars on each side and a spine
        for (int r = 0; r < 5; r++) for (int k = -1; k <= 1; k += 2) {
            Vec3 a = new Vec3(0, (0.7 + r * 0.32) * s, 0).subtract(fwd.scale(0.5 * s));
            Vec3 b = a.add(side.scale(k * 0.9 * s)).add(fwd.scale(0.4 * s));
            Vec3 m = b.add(fwd.scale(0.55 * s)).add(side.scale(-k * 0.25 * s));
            c.rod(Layer.GLOW, a, b, 0.09f * s, argb(pulse, SUS));
            c.rod(Layer.GLOW, b, m, 0.08f * s, argb(pulse, SUS_L));
        }
        c.rod(Layer.GLOW, new Vec3(0, 0.6 * s, 0).subtract(fwd.scale(0.5 * s)), new Vec3(0, 2.4 * s, 0).subtract(fwd.scale(0.5 * s)), 0.12f * s, argb(pulse, SUS));
        if (stage >= 2) {
            // skull and a great skeletal arm
            c.box(Layer.GLOW, new Vec3(0, 2.7 * s, 0).subtract(fwd.scale(0.3 * s)), side.scale(0.45 * s), new Vec3(0, 0.45 * s, 0), fwd.scale(0.45 * s), argb(pulse, SUS));
            c.voxel(Layer.HOT, new Vec3(0, 2.75 * s, 0).add(fwd.scale(0.16 * s)).add(side.scale(0.18 * s)), 0.07f * s, 0, argb(0.9f, 0xFFE0FF));
            c.voxel(Layer.HOT, new Vec3(0, 2.75 * s, 0).add(fwd.scale(0.16 * s)).add(side.scale(-0.18 * s)), 0.07f * s, 0, argb(0.9f, 0xFFE0FF));
            Vec3 sh = new Vec3(0, 2.2 * s, 0).add(side.scale(1.1 * s));
            Vec3 el = sh.add(fwd.scale((swing ? 1.4 : 0.6) * s)).add(0, (swing ? 0.3 : -0.6) * s, 0).add(side.scale(0.3 * s));
            Vec3 hand = el.add(fwd.scale((swing ? 1.6 : 0.9) * s)).add(0, (swing ? -0.4 : 0.2) * s, 0);
            c.rod(Layer.GLOW, sh, el, 0.16f * s, argb(pulse, SUS));
            c.rod(Layer.GLOW, el, hand, 0.13f * s, argb(pulse, SUS_L));
            c.voxel(Layer.GLOW, hand, 0.22f * s, c.age, argb(pulse, SUS));
            if (stage >= 3) {
                // full warrior, built in cubes: a tiled chest plate, layered pauldrons, a crested helm over the skull,
                // a second arm with a forearm guard, and a segmented blade
                float yawDeg = (float) Math.toDegrees(Math.atan2(-fwd.x, fwd.z)) * -1f;
                Vec3 chest = new Vec3(0, 1.75 * s, 0).add(fwd.scale(0.35 * s));
                for (int x = -3; x <= 3; x++) for (int y = -2; y <= 2; y++) {
                    if (Math.abs(x) == 3 && Math.abs(y) == 2) continue;
                    Vec3 at = chest.add(side.scale(x * 0.27 * s)).add(0, y * 0.27 * s, 0).add(fwd.scale(-Math.abs(x) * 0.05 * s));
                    c.voxel(Layer.GLOW, at, 0.115f * s, yawDeg, argb(pulse * (y == 2 ? 0.95f : 0.7f), (x + y) % 2 == 0 ? SUS : SUS_L));
                }
                // belt of plates and a skirt of hanging tassets
                for (int x = -3; x <= 3; x++) for (int y = 0; y < (Math.abs(x) % 2 == 0 ? 3 : 2); y++)
                    c.voxel(Layer.GLOW, new Vec3(0, (1.0 - y * 0.26) * s, 0).add(side.scale(x * 0.27 * s)).add(fwd.scale(0.32 * s)), 0.11f * s, yawDeg, argb(pulse * 0.75f, y == 0 ? SUS_L : SUS));
                // pauldrons: three stepped layers each side
                for (int k = -1; k <= 1; k += 2) for (int l = 0; l < 3; l++) for (int z = -1; z <= 1; z++)
                    c.voxel(Layer.GLOW, new Vec3(0, (2.45 - l * 0.22) * s, 0).add(side.scale(k * (1.0 + l * 0.18) * s)).add(fwd.scale(z * 0.26 * s)), 0.13f * s, yawDeg, argb(pulse, l == 0 ? SUS_L : SUS));
                // helm: a brow band and a tall crest over the skull
                for (int x = -2; x <= 2; x++) c.voxel(Layer.GLOW, new Vec3(0, 3.0 * s, 0).add(side.scale(x * 0.2 * s)).add(fwd.scale(0.1 * s)), 0.1f * s, yawDeg, argb(pulse, SUS_L));
                for (int k = -1; k <= 1; k += 2) for (int i = 0; i < 4; i++)
                    c.voxel(Layer.GLOW, new Vec3(0, (3.1 + i * 0.2) * s, 0).add(side.scale(k * (0.32 + i * 0.12) * s)).add(fwd.scale(0.1 * s)), (0.09f - i * 0.012f) * s, yawDeg, argb(pulse, SUS_L));
                // second arm with a forearm guard
                Vec3 sh2 = new Vec3(0, 2.2 * s, 0).add(side.scale(-1.1 * s));
                Vec3 el2 = sh2.add(fwd.scale(0.4 * s)).add(0, -0.8 * s, 0).add(side.scale(-0.15 * s));
                Vec3 hand2 = el2.add(fwd.scale(0.8 * s)).add(0, 0.1 * s, 0);
                c.rod(Layer.GLOW, sh2, el2, 0.15f * s, argb(pulse, SUS));
                c.rod(Layer.GLOW, el2, hand2, 0.13f * s, argb(pulse, SUS_L));
                for (int i = 0; i < 3; i++) c.voxel(Layer.GLOW, el2.add(hand2.subtract(el2).scale(0.2 + i * 0.3)), 0.16f * s, yawDeg, argb(pulse * 0.8f, SUS));
                c.voxel(Layer.GLOW, hand2, 0.2f * s, yawDeg, argb(pulse, SUS));
                for (int i = 0; i < 3; i++) c.voxel(Layer.GLOW, el.add(hand.subtract(el).scale(0.2 + i * 0.3)), 0.16f * s, yawDeg, argb(pulse * 0.8f, SUS));
                // the blade: a hilt guard, then a line of cubes with a bright core
                Vec3 tip = hand.add(fwd.scale((swing ? 3.2 : 0.4) * s)).add(0, (swing ? -0.6 : 2.6) * s, 0);
                Vec3 dir = tip.subtract(hand);
                c.voxel(Layer.GLOW, hand.add(dir.scale(0.06)), 0.2f * s, yawDeg + 45, argb(0.9f, SUS_L));
                int n = 9;
                for (int i = 1; i <= n; i++) {
                    float t = i / (float) n;
                    c.voxel(Layer.GLOW, hand.add(dir.scale(0.08 + t * 0.92)), (0.13f - t * 0.05f) * s, yawDeg, argb(0.55f, SUS));
                    c.voxel(Layer.HOT, hand.add(dir.scale(0.08 + t * 0.92)), (0.06f - t * 0.025f) * s, yawDeg, argb(0.9f, SUS_L));
                }
            }
        }
    }

    public static void register() {
        SpellKinds.register("amaterasu_flame", (fx, c) -> {
            Entity e = fx.follow();
            if (e == null) return;
            blackFlames(c, c.size(), e.getBbHeight() * 1.1f, 18);
        });
        SpellKinds.register("black_fire_tiles", (fx, c) -> {
            float r = c.size(), fade = c.life01() > 0.85f ? (1 - c.life01()) / 0.15f : 1f;
            for (int i = 0; i < 16; i++) {
                double a = c.h(i) * Math.PI * 2, d = Math.sqrt(c.h(i + 20)) * r;
                Vec3 base = new Vec3(Math.cos(a) * d, 0, Math.sin(a) * d);
                float t = (c.age * 0.08f + c.h(i + 40)) % 1f;
                c.voxel(Layer.INK, base.add(0, 0.1 + t * 0.9, 0), 0.16f * (1 - t * 0.5f) * fade, i * 30 + c.age * 5, argb(0.95f * fade, i % 4 == 0 ? BF_EDGE : BLACK));
            }
        });
        // the Mangekyo flaring: a blood-red glow and a turning black pinwheel of three blocks in front of the eyes
        SpellKinds.register("mangekyo_eye", (fx, c) -> {
            if (!(fx.follow() instanceof LivingEntity e)) return;
            Vec3 look = e.getViewVector(1f);
            Vec3 eye = new Vec3(0, e.getEyeHeight(), 0).add(look.scale(0.3));
            Vec3 side = perp(look), up = side.cross(look).normalize();
            float a = 1 - c.life01();
            for (int k = -1; k <= 1; k += 2) {
                Vec3 at = eye.add(side.scale(k * 0.12));
                c.voxel(Layer.HOT, at, 0.05f, c.age * 12, argb(a, 0xE0101A));
                for (int b = 0; b < 3; b++) {
                    double ang = c.age * 0.4 + b * Math.PI * 2 / 3;
                    c.voxel(Layer.INK, at.add(side.scale(Math.cos(ang) * 0.04)).add(up.scale(Math.sin(ang) * 0.04)), 0.018f, 0, argb(a, 0x080808));
                }
            }
        });
        // Tsukuyomi: the target sits in a red-and-black cube cage of drifting blocks
        SpellKinds.register("tsukuyomi", (fx, c) -> {
            Entity e = fx.follow();
            if (e == null) return;
            float h = e.getBbHeight();
            for (int i = 0; i < 20; i++) {
                double a = c.h(i) * Math.PI * 2 + c.age * 0.02;
                Vec3 at = new Vec3(Math.cos(a) * 0.9, c.h(i + 9) * h * 1.2, Math.sin(a) * 0.9);
                c.voxel(i % 2 == 0 ? Layer.INK : Layer.GLOW, at, 0.12f, c.age * 2 + i * 20, argb(0.85f, i % 2 == 0 ? 0x101010 : 0xC0101A));
            }
        });
        SpellKinds.register("susanoo", (fx, c) -> { if (fx.follow() != null) susanoo(c, fx.follow(), fx.style()); });
        // Kagutsuchi: spikes of black flame stab up out of the ground along the line, front first
        SpellKinds.register("kagutsuchi", (fx, c) -> {
            Vec3 d = fx.aimDir().multiply(1, 0, 1).normalize(), side = new Vec3(-d.z, 0, d.x);
            float len = c.len(), w = c.size(), p = c.life01(), fade = p > 0.7f ? (1 - p) / 0.3f : 1f;
            int n = (int) (len * 1.3f);
            for (int i = 0; i < n; i++) {
                float t = i / (float) n;
                if (t > c.age / 8f) break;
                Vec3 base = d.scale(1.5 + t * len).add(side.scale((c.h(i) - 0.5) * w * 1.6));
                float hgt = (1.2f + c.h(i + 30) * 1.8f) * Math.min(1f, (c.age - t * 8) / 4f);
                c.rod(Layer.INK, base, base.add(0, hgt, 0).add(d.scale(0.2)), 0.18f * fade, argb(fade, BLACK));
                c.voxel(Layer.GLOW, base.add(0, hgt, 0), 0.08f * fade, i * 40, argb(fade, BF_EDGE));
            }
        });
        // gathering natural energy: green-gold cubes drift in toward the body from all around; red when overfilling
        SpellKinds.register("nature_gather", (fx, c) -> {
            Entity e = fx.follow();
            if (e == null) return;
            boolean over = fx.style() == 1;
            for (int i = 0; i < 16; i++) {
                float t = (c.age * 0.03f + c.h(i)) % 1f;
                Vec3 at = sphere(i, 16).multiply(1, 0.5, 1).scale(3 * (1 - t)).add(0, 1, 0);
                c.voxel(Layer.GLOW, at, 0.07f + 0.05f * t, i * 30, argb(0.7f * t, over ? 0xE04030 : i % 3 == 0 ? 0xF0D060 : NATURE));
            }
        });
        // Sage Mode: orange toad pigment blocks round the eyes and a faint warm haze
        SpellKinds.register("sage_marks", (fx, c) -> {
            if (!(fx.follow() instanceof LivingEntity e)) return;
            Vec3 look = e.getViewVector(1f), side = perp(look);
            Vec3 eye = new Vec3(0, e.getEyeHeight(), 0).add(look.scale(0.27));
            for (int k = -1; k <= 1; k += 2) {
                c.voxel(Layer.GLOW, eye.add(side.scale(k * 0.12)).add(0, 0.04, 0), 0.045f, 0, argb(0.95f, SAGE));
                c.voxel(Layer.GLOW, eye.add(side.scale(k * 0.18)).add(0, -0.03, 0), 0.03f, 0, argb(0.9f, SAGE));
            }
            for (int i = 0; i < 6; i++) {
                float t = (c.age * 0.03f + c.h(i)) % 1f;
                double a = c.h(i + 9) * Math.PI * 2;
                c.voxel(Layer.GLOW, new Vec3(Math.cos(a) * 0.4, 0.4 + t * 1.6, Math.sin(a) * 0.4), 0.06f, i * 50, argb(0.3f * (1 - t), NATURE));
            }
        });
        SpellKinds.register("laser", (fx, c) -> {
            Vec3 d = fx.aimDir();
            c.rod(Layer.HOT, d.scale(-1.2), ORIGIN, 0.07f, argb(1f, 0xE0F0FF));
            c.rod(Layer.GLOW, d.scale(-1.6), ORIGIN, 0.13f, argb(0.5f, STORM));
        });
        // the storm dragon: a cloud-grey head with lightning cubes crackling off it, a short tail of storm cubes
        SpellKinds.register("storm_dragon", (fx, c) -> {
            Vec3 d = fx.aimDir(), side = perp(d), up = side.cross(d).normalize();
            float s = c.size();
            c.box(Layer.GLOW, ORIGIN, d.scale(s * 0.8), up.scale(s * 0.45), side.scale(s * 0.5), argb(0.9f, 0x4A5A7A));
            c.box(Layer.GLOW, d.scale(s * 0.9).add(up.scale(-s * 0.15)), d.scale(s * 0.45), up.scale(s * 0.2), side.scale(s * 0.35), argb(0.9f, 0x3A4A6A));
            c.voxel(Layer.HOT, d.scale(s * 0.5).add(up.scale(s * 0.3)).add(side.scale(s * 0.3)), s * 0.08f, 0, argb(1f, 0xE0F0FF));
            c.voxel(Layer.HOT, d.scale(s * 0.5).add(up.scale(s * 0.3)).add(side.scale(-s * 0.3)), s * 0.08f, 0, argb(1f, 0xE0F0FF));
            for (int i = 1; i <= 8; i++) {
                Vec3 at = d.scale(-s * 0.7 * i).add(side.scale(Math.sin(c.age * 0.4 + i) * s * 0.3));
                c.voxel(Layer.GLOW, at, s * (0.4f - i * 0.035f), i * 20 + c.age * 3, argb(0.8f, i % 2 == 0 ? 0x5A6A8A : 0x3A4A6A));
                if (i % 2 == 1) c.voxel(Layer.HOT, at.add(sphere((i + (int) c.age) % 12, 12).scale(s * 0.4)), s * 0.06f, 0, argb(1f, i % 3 == 0 ? STORM : 0xFFFFFF));
            }
        });
        SpellKinds.register("scorch_orbs", (fx, c) -> {
            Entity e = fx.follow();
            if (e == null) return;
            int n = Math.max(1, fx.style());
            for (int i = 0; i < n; i++) {
                double a = c.age * 0.12 + i * Math.PI * 2 / n;
                Vec3 at = new Vec3(Math.cos(a) * 1.3, 1.2 + Math.sin(c.age * 0.1 + i) * 0.3, Math.sin(a) * 1.3);
                c.voxel(Layer.HOT, at, 0.2f, c.age * 10 + i * 40, argb(0.95f, 0xFFE0A0));
                c.voxel(Layer.GLOW, at, 0.3f, c.age * 6 + i * 40, argb(0.55f, SCORCH));
            }
        });
        SpellKinds.register("scorch_strike", (fx, c) -> {
            Vec3 to = fx.target() == null ? fx.aimDir().scale(8) : fx.target().subtract(fx.position());
            float t = Math.min(1f, c.age / 10f);
            for (int i = 0; i < 4; i++) {
                Vec3 off = sphere(i, 4).scale(0.6 * (1 - t));
                Vec3 at = to.scale(t).add(off);
                c.voxel(Layer.HOT, at, 0.22f, c.age * 10 + i * 40, argb(1f, 0xFFE0A0));
                c.voxel(Layer.GLOW, at, 0.32f, c.age * 6 + i * 40, argb(0.55f, SCORCH));
            }
        });
        SpellKinds.register("steam_burst", (fx, c) -> {
            float p = c.life01(), r = c.size();
            for (int i = 0; i < 20; i++) {
                Vec3 at = sphere(i, 20).scale(r * ease(p * 1.4f)).add(0, p * 1.2, 0);
                c.voxel(Layer.GLOW, at, r * 0.12f * (0.5f + p), i * 30 + c.age * 3, argb(0.6f * (1 - p), i % 3 == 0 ? 0xFFE0C0 : 0xF4F4F0));
            }
        });
        // the Clay Artist's mount: a big blocky clay bird under his feet, wings flapping
        SpellKinds.register("clay_mount", (fx, c) -> {
            Entity e = fx.follow();
            if (e == null) return;
            Vec3 d = e.getViewVector(1f).multiply(1, 0, 1);
            if (d.lengthSqr() < 1e-4) d = new Vec3(0, 0, 1);
            RareFx03.bird(c, new Vec3(0, -0.6, 0), d.normalize(), c.size(), (float) Math.sin(c.age * 0.35) * 0.9f);
        });
        // the Zealot's ritual seal: a square of dark red blocks with a cross-hatched inner square, painted on the ground
        SpellKinds.register("zealot_ritual", (fx, c) -> {
            float r = c.size(), fade = c.life01() > 0.9f ? (1 - c.life01()) * 10 : Math.min(1f, c.age / 10f);
            int n = 8;
            for (int i = -n; i <= n; i++) {
                float u = i / (float) n * r;
                for (Vec3 p : new Vec3[]{new Vec3(u, 0.05, r), new Vec3(u, 0.05, -r), new Vec3(r, 0.05, u), new Vec3(-r, 0.05, u),
                        new Vec3(u * 0.5, 0.05, u * 0.5), new Vec3(u * 0.5, 0.05, -u * 0.5)})
                    c.voxel(Layer.INK, p, 0.09f, 0, argb(0.95f * fade, 0x8A0A14));
            }
        });
        SpellKinds.register("zealot_mark", (fx, c) -> {
            Entity e = fx.follow();
            if (e == null) return;
            float a = 1 - c.life01();
            for (int k = 0; k < 6; k++) c.voxel(Layer.INK, new Vec3((k % 3 - 1) * 0.25, e.getBbHeight() * 0.6 + (k / 3) * 0.25, 0.3), 0.06f, 0, argb(a, 0x8A0A14));
        });
        // genjutsu crows: a scatter of blocky black crows bursting outward, flapping
        SpellKinds.register("crow_swarm", (fx, c) -> {
            float p = c.life01(), r = c.size();
            for (int i = 0; i < 18; i++) {
                Vec3 dir = sphere(i, 18).multiply(1, 0.5, 1);
                Vec3 at = dir.scale(r * ease(p * 1.2f) * (0.5 + c.h(i) * 0.5));
                Vec3 side = perp(dir.normalize());
                float flap = (float) Math.sin(c.age * 1.1 + i) * 0.15f;
                c.box(Layer.INK, at, dir.normalize().scale(0.16), new Vec3(0, 0.1, 0), side.scale(0.1), argb(1 - p * 0.6f, 0x0E0E12));
                c.box(Layer.INK, at.add(side.scale(0.22)).add(0, flap, 0), dir.normalize().scale(0.08), new Vec3(0, 0.02, 0), side.scale(0.16), argb(1 - p * 0.6f, 0x1A1A22));
                c.box(Layer.INK, at.add(side.scale(-0.22)).add(0, flap, 0), dir.normalize().scale(0.08), new Vec3(0, 0.02, 0), side.scale(0.16), argb(1 - p * 0.6f, 0x1A1A22));
                c.voxel(Layer.HOT, at.add(dir.normalize().scale(0.14)).add(0, 0.05, 0), 0.025f, 0, argb(1 - p, 0xE0101A));
            }
        });
    }
}
