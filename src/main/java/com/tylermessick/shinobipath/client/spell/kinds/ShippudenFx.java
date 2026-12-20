package com.tylermessick.shinobipath.client.spell.kinds;

import com.tylermessick.shinobipath.client.spell.FxCanvas.Layer;
import com.tylermessick.shinobipath.client.spell.SpellKinds;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import static com.tylermessick.shinobipath.client.spell.FxCanvas.ORIGIN;
import static com.tylermessick.shinobipath.client.spell.FxCanvas.argb;
import static com.tylermessick.shinobipath.client.spell.kinds.FxUtil.*;

/** 0.4 effects in the blocky style: high gates, Morning Peacock, Curse Mark 2 wings, Wood, Lava and Boil Release. */
public final class ShippudenFx {
    private ShippudenFx() {}

    static final BlockState LOG = Blocks.OAK_LOG.defaultBlockState(), BARK = Blocks.OAK_WOOD.defaultBlockState(),
            LEAF = Blocks.OAK_LEAVES.defaultBlockState(), MAGMA = Blocks.MAGMA_BLOCK.defaultBlockState(), LIME = Blocks.CALCITE.defaultBlockState();
    static final int GREEN = 0x9AF0B0, STEAM = 0xF2F6EE, LAVA = 0xE0501A, LAVA_L = 0xFFB040, ACID = 0xC8F040, CM2 = 0x4A4450;

    public static void register() {
        // gates 4-6: tall green-white steam blocks pouring up off the body
        SpellKinds.register("gate_steam_high", (fx, c) -> {
            Entity e = fx.follow();
            float h = e == null ? 1.8f : e.getBbHeight();
            for (int i = 0; i < 18; i++) {
                float t = (c.age * 0.045f + c.h(i)) % 1f;
                double a = c.h(i + 40) * Math.PI * 2;
                Vec3 p = new Vec3(Math.cos(a) * 0.4, h * 0.2 + t * h * 1.2, Math.sin(a) * 0.4);
                c.voxel(Layer.GLOW, p, 0.08f + t * 0.16f, c.h(i) * 360 + c.age * 3, argb(0.55f * (1 - t) * Math.min(1f, t * 5), i % 3 == 0 ? GREEN : STEAM));
            }
        });
        // Morning Peacock: a fan of burning fists hammering out in front, each fist a flaming cube that flies and fades
        SpellKinds.register("peacock_fists", (fx, c) -> {
            Entity e = fx.follow();
            if (e == null) return;
            Vec3 d = e.getViewVector(1f), side = perp(d), up = side.cross(d).normalize();
            Vec3 eye = new Vec3(0, e.getEyeHeight() - 0.2, 0);
            float reach = c.len();
            for (int i = 0; i < 16; i++) {
                float t = (c.age * 0.25f + c.h(i)) % 1f;
                double ang = (c.h(i + 7) - 0.5) * 1.3, el = (c.h(i + 19) - 0.5) * 0.7;
                Vec3 dir = d.add(side.scale(Math.sin(ang))).add(up.scale(el)).normalize();
                Vec3 at = eye.add(dir.scale(0.6 + t * reach));
                float s = 0.14f + 0.12f * (1 - t);
                c.voxel(Layer.HOT, at, s, i * 30, argb(0.9f * (1 - t), i % 2 == 0 ? LAVA_L : 0xFFE6A0));
                c.voxel(Layer.GLOW, at.subtract(dir.scale(0.3)), s * 0.8f, i * 30 + 15, argb(0.6f * (1 - t), LAVA));
            }
        });
        SpellKinds.register("peacock_burst", (fx, c) -> {
            float p = c.life01(), r = c.size();
            for (int i = 0; i < 26; i++) {
                Vec3 at = sphere(i, 26).scale(r * ease(p * 1.6f));
                c.voxel(i % 2 == 0 ? Layer.HOT : Layer.GLOW, at, r * 0.12f * (1 - p), i * 40 + c.age * 6, argb(0.9f * (1 - p), i % 3 == 0 ? 0xFFF0C0 : i % 3 == 1 ? LAVA_L : LAVA));
            }
        });
        // Curse Mark 2: grey hand-shaped wings of blocks from the shoulders, fingers flexing, plus the black flame marks
        SpellKinds.register("curse_wings", (fx, c) -> {
            Entity e = fx.follow();
            if (e == null) return;
            float h = e.getBbHeight(), yaw = (float) Math.toRadians(-e.getYRot());
            Vec3 back = new Vec3(-Math.sin(yaw), 0, -Math.cos(yaw)).scale(-1), right = new Vec3(Math.cos(yaw), 0, -Math.sin(yaw));
            float flap = (float) Math.sin(c.age * 0.25) * 0.2f;
            for (int k = -1; k <= 1; k += 2) {
                Vec3 root = new Vec3(0, h * 0.78, 0).add(back.scale(0.25)).add(right.scale(k * 0.2));
                Vec3 palm = root.add(right.scale(k * 0.9)).add(0, 0.35 + flap, 0).add(back.scale(0.35));
                c.rod(Layer.INK, root, palm, 0.13f, argb(1f, CM2));
                for (int f = 0; f < 4; f++) {
                    Vec3 tip = palm.add(right.scale(k * (0.4 + f * 0.12))).add(0, 0.55 - f * 0.28 + flap * 0.5, 0).add(back.scale(0.15));
                    c.rod(Layer.INK, palm, tip, 0.07f, argb(1f, f % 2 == 0 ? CM2 : 0x5A5462));
                }
            }
            for (int i = 0; i < 10; i++) {
                double ang = yaw + i * 1.1;
                Vec3 at = new Vec3(Math.cos(ang) * 0.34, h * (0.3f + 0.6f * ((i * 3) % 10) / 10f), Math.sin(ang) * 0.34);
                c.voxel(Layer.INK, at, 0.07f + 0.03f * (float) Math.sin(c.age * 0.5 + i), (float) Math.toDegrees(ang), argb(0.95f, 0x14101A));
            }
        });
        // wood bursting up: splinter blocks thrown out and a ring-less scatter of leaf cubes
        SpellKinds.register("wood_burst", (fx, c) -> {
            float p = c.life01(), r = c.size();
            for (int i = 0; i < 20; i++) {
                double a = c.h(i) * Math.PI * 2, d = c.h(i + 30) * r;
                Vec3 at = new Vec3(Math.cos(a) * d, ease(p) * (1.5 + c.h(i + 9) * 2) - p * p * 2, Math.sin(a) * d);
                if (i % 3 == 0) c.block(LEAF, at, 0.3f * (1 - p), c.age * 8 + i * 20, i * 30, 0);
                else c.voxel(Layer.GLOW, at, 0.1f * (1 - p), i * 25 + c.age * 9, argb(1 - p, i % 2 == 0 ? 0x8A6A3A : 0xC8A066));
            }
        });
        // wooden bands wrapping a target: stacked plank boxes turning around it
        SpellKinds.register("wood_bind", (fx, c) -> {
            Entity e = fx.follow();
            if (e == null) return;
            float w = c.size() * 0.6f, h = e.getBbHeight(), grow = Math.min(1f, c.age / 8f);
            for (int b = 0; b < 3; b++) {
                double rot = c.age * 0.02 + b * 0.6;
                for (int k = 0; k < 6; k++) {
                    double a = rot + k * Math.PI / 3;
                    Vec3 at = new Vec3(Math.cos(a) * w, h * (0.25 + b * 0.3) * grow, Math.sin(a) * w);
                    c.block(BARK, at, 0.28f, (float) Math.toDegrees(-a), 0, 0);
                }
            }
        });
        // Wood Dragon: a chain of real log blocks snaking out to len, a blocky head at the end; style 1 = coiled around the target
        SpellKinds.register("wood_dragon", (fx, c) -> {
            Vec3 d = fx.aimDir();
            Vec3 side = perp(d), up = side.cross(d).normalize();
            float len = Math.max(1f, c.len()), grow = Math.min(1f, c.age / 12f);
            int n = Math.max(6, (int) (len * 1.6f));
            Vec3 prev = new Vec3(0, 0.3, 0);
            Vec3 head = prev;
            for (int i = 1; i <= n; i++) {
                float t = i / (float) n;
                if (t > grow) break;
                double w = Math.sin(t * 7 - c.age * 0.25) * 0.8 * Math.sin(t * Math.PI);
                Vec3 at = d.scale(t * len).add(side.scale(w)).add(up.scale(Math.sin(t * Math.PI) * 1.4 + 0.3));
                float yaw = (float) Math.toDegrees(Math.atan2(-(at.x - prev.x), at.z - prev.z));
                c.block(i % 4 == 0 ? BARK : LOG, at, 0.62f - t * 0.18f, yaw, 90, 0);
                if (i % 5 == 0) c.block(LEAF, at.add(up.scale(0.4)), 0.25f, yaw, 0, 0);
                prev = at;
                head = at;
            }
            if (grow >= 1f) {
                c.block(BARK, head.add(d.scale(0.4)), 0.8f, 0, 0, 0);
                c.voxel(Layer.GLOW, head.add(d.scale(0.85)).add(side.scale(0.25)).add(up.scale(0.2)), 0.06f, 0, argb(1f, 0xF0D040));
                c.voxel(Layer.GLOW, head.add(d.scale(0.85)).add(side.scale(-0.25)).add(up.scale(0.2)), 0.06f, 0, argb(1f, 0xF0D040));
                if (fx.style() == 1) {
                    Vec3 end = d.scale(len);
                    for (int k = 0; k < 10; k++) {
                        double a = k * 0.9 + c.age * 0.05;
                        c.block(LOG, end.add(side.scale(Math.cos(a) * 0.9)).add(up.scale(Math.sin(a) * 0.9)).add(d.scale((k - 5) * 0.18)), 0.4f, (float) Math.toDegrees(a), 0, 0);
                    }
                }
            }
        });
        // quicklime globs in flight, and the stone they set into
        SpellKinds.register("quicklime", (fx, c) -> c.block(LIME, ORIGIN, c.size() * 0.9f, c.age * 15, c.age * 9, 0));
        SpellKinds.register("quicklime_set", (fx, c) -> {
            float p = c.life01(), r = c.size();
            for (int i = 0; i < 10; i++) {
                Vec3 at = sphere(i, 10).scale(r * 0.6).multiply(1, 0.5, 1).add(0, 0.4, 0);
                c.block(LIME, at, 0.35f * (p < 0.8f ? 1 : (1 - p) * 5), i * 36, i * 20, 0);
            }
        });
        SpellKinds.register("lava_glob", (fx, c) -> {
            c.block(MAGMA, ORIGIN, c.size() * 0.8f, c.age * 12, c.age * 7, 0);
            c.voxel(Layer.HOT, ORIGIN, c.size() * 0.5f, c.age * 20, argb(0.7f, LAVA_L));
        });
        SpellKinds.register("lava_splash", (fx, c) -> {
            float p = c.life01(), r = c.size();
            for (int i = 0; i < 16; i++) {
                Vec3 at = sphere(i, 16).multiply(1, 0.6, 1).scale(r * ease(p * 1.5f)).add(0, Math.max(0, 0.6 - p) , 0);
                c.voxel(i % 2 == 0 ? Layer.HOT : Layer.GLOW, at, r * 0.13f * (1 - p), i * 40, argb(1 - p, i % 3 == 0 ? LAVA_L : LAVA));
            }
        });
        // Melting Apparition: a travelling wall of magma blocks rolling forward along the ground
        SpellKinds.register("lava_wave", (fx, c) -> {
            Vec3 d = fx.aimDir().multiply(1, 0, 1).normalize(), side = new Vec3(-d.z, 0, d.x);
            float front = Math.min(c.len(), c.age * 1.0f), w = c.size(), fade = c.life01() > 0.8f ? (1 - c.life01()) * 5 : 1f;
            for (int k = -3; k <= 3; k++) for (int row = 0; row < 3; row++) {
                float along = front - row * 0.9f;
                if (along < 0) continue;
                Vec3 at = d.scale(along).add(side.scale(k * w / 7f)).add(0, (3 - row) * 0.35 * Math.abs(Math.sin(c.age * 0.4 + k)) , 0);
                c.block(MAGMA, at, 0.55f * fade, k * 30 + c.age * 4, 0, 0);
                if (row == 0) c.voxel(Layer.HOT, at.add(0, 0.6, 0), 0.15f * fade, c.age * 10 + k * 20, argb(0.8f * fade, LAVA_L));
            }
        });
        // Skilled Mist: a low cloud of acid-green cubes drifting and bubbling
        SpellKinds.register("acid_mist", (fx, c) -> {
            float r = c.size(), p = c.life01(), in = Math.min(1f, c.age / 10f), out = p > 0.85f ? (1 - p) / 0.15f : 1f;
            for (int i = 0; i < 40; i++) {
                double a = c.h(i) * Math.PI * 2 + c.age * 0.01 * (i % 2 == 0 ? 1 : -1), d = Math.sqrt(c.h(i + 50)) * r;
                Vec3 at = new Vec3(Math.cos(a) * d, 0.3 + c.h(i + 90) * 1.6 + Math.sin(c.age * 0.05 + i) * 0.15, Math.sin(a) * d);
                c.voxel(Layer.GLOW, at, 0.25f + c.h(i + 7) * 0.2f, i * 17 + c.age, argb(0.35f * in * out, i % 4 == 0 ? 0xF2FFD8 : ACID));
            }
        });
        // Chidori Stream: jagged blue-white rods crackling out of the body in every direction, re-rolled each tick
        SpellKinds.register("chidori_stream", (fx, c) -> {
            float r = c.size(), p = c.life01(), a = 1 - p;
            int seed = (int) c.age;
            for (int i = 0; i < 14; i++) {
                Vec3 dir = sphere((i * 7 + seed * 3) % 40, 40).multiply(1, 0.5, 1).normalize();
                Vec3 prev = new Vec3(0, 1, 0);
                for (int k = 1; k <= 4; k++) {
                    Vec3 next = new Vec3(0, 1, 0).add(dir.scale(r * k / 4.0 * Math.min(1, p * 4 + 0.3))).add(sphere((i + k + seed) % 20, 20).scale(0.25));
                    c.rod(Layer.HOT, prev, next, 0.045f, argb(a, k % 2 == 0 ? 0xD6ECFF : 0x5AA8FF));
                    prev = next;
                }
            }
            c.voxel(Layer.HOT, new Vec3(0, 1, 0), 0.5f * a, c.age * 20, argb(0.7f * a, 0xD6ECFF));
        });
        // Kusanagi: the blade shoots out to its full length and snaps back
        SpellKinds.register("kusanagi_thrust", (fx, c) -> {
            Vec3 d = fx.aimDir();
            float p = c.life01(), out = p < 0.4f ? p / 0.4f : 1 - (p - 0.4f) / 0.6f;
            Vec3 tip = d.scale(c.len() * out);
            c.rod(Layer.GLOW, ORIGIN, tip, 0.06f, argb(1f, 0xDDE4EE));
            c.rod(Layer.HOT, d.scale(0.2), tip, 0.02f, argb(0.8f, 0xFFFFFF));
        });
        // Unrivaled Strength: white steam cubes boiling up off shoulders and fists
        SpellKinds.register("boil_steam", (fx, c) -> {
            Entity e = fx.follow();
            float h = e == null ? 1.8f : e.getBbHeight();
            for (int i = 0; i < 12; i++) {
                float t = (c.age * 0.05f + c.h(i)) % 1f;
                double a = c.h(i + 40) * Math.PI * 2;
                Vec3 p = new Vec3(Math.cos(a) * 0.35, h * 0.6 + t * 1.2, Math.sin(a) * 0.35);
                c.voxel(Layer.GLOW, p, 0.1f + t * 0.2f, c.h(i) * 360 + c.age * 2, argb(0.5f * (1 - t) * Math.min(1f, t * 5), i % 4 == 0 ? ACID : STEAM));
            }
        });
    }
}
