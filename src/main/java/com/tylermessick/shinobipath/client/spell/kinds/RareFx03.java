package com.tylermessick.shinobipath.client.spell.kinds;

import com.tylermessick.shinobipath.client.spell.FxCanvas;
import com.tylermessick.shinobipath.client.spell.FxCanvas.Layer;
import com.tylermessick.shinobipath.client.spell.SpellKinds;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import static com.tylermessick.shinobipath.client.spell.FxCanvas.ORIGIN;
import static com.tylermessick.shinobipath.client.spell.FxCanvas.argb;
import static com.tylermessick.shinobipath.client.spell.kinds.FxUtil.*;

/** 0.3 rare abilities in the blocky style: clay creatures and blasts, iron sand, bone, and the Curse Mark. */
public final class RareFx03 {
    private RareFx03() {}

    static final int CLAY = 0xECE2C8, CLAY_D = 0xB8AA88, IRON = 0x24242C, IRON_L = 0x5A5A68, BONE = 0xF0ECE0, BONE_D = 0xC8C0AC, CURSE = 0x14101A;
    static final BlockState BONE_B = Blocks.BONE_BLOCK.defaultBlockState();

    /** A little blocky bird: body, head, beak and two flapping wings, nose along {@code d}. */
    static void bird(FxCanvas c, Vec3 at, Vec3 d, float s, float flap) {
        Vec3 side = d.cross(new Vec3(0, 1, 0));
        if (side.lengthSqr() < 1e-4) side = new Vec3(1, 0, 0);
        side = side.normalize();
        Vec3 up = side.cross(d).normalize();
        c.box(Layer.GLOW, at, d.scale(s * 0.5), up.scale(s * 0.3), side.scale(s * 0.3), argb(1f, CLAY));
        c.box(Layer.GLOW, at.add(d.scale(s * 0.6)).add(up.scale(s * 0.15)), d.scale(s * 0.22), up.scale(s * 0.22), side.scale(s * 0.22), argb(1f, CLAY));
        c.box(Layer.GLOW, at.add(d.scale(s * 0.9)).add(up.scale(s * 0.12)), d.scale(s * 0.1), up.scale(s * 0.05), side.scale(s * 0.05), argb(1f, 0xE0A040));
        for (int k = -1; k <= 1; k += 2) {
            Vec3 w = side.scale(k).add(up.scale(flap));
            c.box(Layer.GLOW, at.add(w.normalize().scale(s * 0.55)), d.scale(s * 0.28), up.scale(s * 0.04), w.normalize().scale(s * 0.35), argb(1f, CLAY_D));
        }
        c.box(Layer.GLOW, at.subtract(d.scale(s * 0.65)), d.scale(s * 0.15), up.scale(s * 0.04), side.scale(s * 0.2), argb(1f, CLAY_D));
    }

    public static void register() {
        SpellKinds.register("clay_bird", (fx, c) -> bird(c, ORIGIN, fx.aimDir(), c.size() * 1.4f, (float) Math.sin(c.age * 0.9) * 0.8f));
        SpellKinds.register("clay_spider", (fx, c) -> {
            Vec3 d = fx.aimDir().multiply(1, 0, 1).normalize();
            Vec3 side = new Vec3(-d.z, 0, d.x);
            float s = c.size();
            c.box(Layer.GLOW, ORIGIN, d.scale(s * 0.5), new Vec3(0, s * 0.3, 0), side.scale(s * 0.4), argb(1f, CLAY));
            for (int i = 0; i < 4; i++) for (int k = -1; k <= 1; k += 2) {
                float along = (i - 1.5f) * 0.28f;
                float lift = (float) Math.sin(c.age * 1.2 + i + (k > 0 ? 1.5 : 0)) * 0.12f;
                Vec3 a = d.scale(s * along).add(side.scale(k * s * 0.35));
                Vec3 b = a.add(side.scale(k * s * 0.5)).add(0, lift - s * 0.25, 0);
                c.rod(Layer.GLOW, a, b, s * 0.12f, argb(1f, CLAY_D));
            }
        });
        // the blast: a hot white-yellow cube core, chunky orange and grey blocks flying out, then a dark smoke cube cloud
        SpellKinds.register("clay_blast", (fx, c) -> {
            float p = c.life01(), r = c.size();
            c.voxel(Layer.HOT, ORIGIN, r * 0.35f * (1 - p), c.age * 5, argb(0.9f * (1 - p), 0xFFE6A0));
            for (int i = 0; i < 22; i++) {
                Vec3 at = sphere(i, 22).scale(r * ease(Math.min(1f, p * 1.8f)) * (0.6f + 0.4f * c.h(i)));
                int col = i % 3 == 0 ? 0xFF8A2A : i % 3 == 1 ? 0xFFC040 : 0x4A4440;
                c.voxel(i % 3 == 2 ? Layer.GLOW : Layer.HOT, at, r * 0.12f * (1 - p * 0.7f), i * 30 + c.age * 4, argb(0.85f * (1 - p), col));
            }
        });
        // C3: a tall blocky clay figure that wobbles as the fuse runs down
        SpellKinds.register("clay_c3", (fx, c) -> {
            float p = c.life01(), s = c.size(), drop = Math.max(0, 1 - c.age / 8f);
            Vec3 base = new Vec3(0, drop * 12, 0);
            float wob = (float) Math.sin(c.age * (0.3 + p * 1.5)) * 4 * p;
            c.box(Layer.GLOW, base.add(0, s * 1.2, 0), new Vec3(s * 0.8, 0, 0), new Vec3(0, s * 1.2, 0), new Vec3(0, 0, s * 0.8), argb(1f, CLAY));
            c.box(Layer.GLOW, base.add(0, s * 2.8, 0), new Vec3(s * 0.55, 0, 0), new Vec3(0, s * 0.45, 0), new Vec3(0, 0, s * 0.55), argb(1f, CLAY));
            c.box(Layer.GLOW, base.add(s * 0.2, s * 2.9, s * 0.56), new Vec3(s * 0.1, 0, 0), new Vec3(0, s * 0.1, 0), new Vec3(0, 0, 0.02), argb(1f, 0x202020));
            c.box(Layer.GLOW, base.add(-s * 0.2, s * 2.9, s * 0.56), new Vec3(s * 0.1, 0, 0), new Vec3(0, s * 0.1, 0), new Vec3(0, 0, 0.02), argb(1f, 0x202020));
            for (int k = -1; k <= 1; k += 2)
                c.box(Layer.GLOW, base.add(k * s * 1.05, s * 1.6 + wob * 0.05, 0), new Vec3(s * 0.25, 0, 0), new Vec3(0, s * 0.6, 0), new Vec3(0, 0, s * 0.25), argb(1f, CLAY_D));
            if (p > 0.6f) c.voxel(Layer.HOT, base.add(0, s * 1.4, 0), s * (p - 0.6f) * 2, c.age * 10, argb((p - 0.6f) * 2, 0xFFD080));
        });
        SpellKinds.register("iron_sand", (fx, c) -> {
            Vec3 d = fx.aimDir();
            c.rod(Layer.INK, d.scale(-0.5), d.scale(0.35), 0.09f, argb(1f, IRON));
            c.rod(Layer.GLOW, d.scale(-0.9), d.scale(-0.5), 0.05f, argb(0.6f, IRON_L));
        });
        SpellKinds.register("iron_sand_burst", (fx, c) -> {
            float p = c.life01();
            for (int i = 0; i < 8; i++) c.voxel(Layer.INK, sphere(i, 8).scale(0.6 * ease(p)), 0.07f, i * 40, argb(0.9f * (1 - p), IRON));
        });
        // a line of black spikes bursting up out of the ground, tallest in the middle of the line
        SpellKinds.register("iron_spikes", (fx, c) -> {
            float p = c.life01(), len = c.len(), w = c.size();
            Vec3 d = fx.aimDir().multiply(1, 0, 1).normalize(), side = new Vec3(-d.z, 0, d.x);
            float grow = ease(Math.min(1f, c.age / 6f)), sink = Math.max(0, (p - 0.7f) / 0.3f);
            int n = (int) (len * 1.5f);
            for (int i = 0; i < n; i++) {
                float t = i / (float) n;
                if (t > c.age / 6f + 0.05f) continue;
                Vec3 base = c.onGround(d.scale(1.5 + t * len).add(side.scale((c.h(i) * 2 - 1) * w * 0.6)), 0);
                float h = (1.2f + c.h(i + 7) * 1.8f) * (float) Math.sin(Math.PI * (0.2 + t * 0.6)) * grow * (1 - sink);
                Vec3 tip = base.add(d.scale(0.3).add(side.scale((c.h(i + 3) - 0.5) * 0.6))).add(0, h, 0);
                c.rod(Layer.INK, base, tip, 0.24f * (1 - t * 0.3f), argb(1f, IRON));
            }
        });
        // World Order: a black sphere of cubes gathers, then spears out in every direction
        SpellKinds.register("world_order", (fx, c) -> {
            float r = c.size(), gather = 30f, t = c.age;
            if (t < gather) {
                float g = ease(t / gather);
                for (int i = 0; i < 40; i++) {
                    Vec3 d = sphere(i, 40);
                    c.voxel(Layer.INK, d.scale(r * (2.2 - 1.6 * g) * 0.6), 0.12f + g * 0.1f, i * 9 + t * 6, argb(0.9f, i % 4 == 0 ? IRON_L : IRON));
                }
            } else {
                float p = Math.min(1f, (t - gather) / 14f);
                c.voxel(Layer.INK, ORIGIN, r * 0.3f * (1 - p), 0, argb(1f, IRON));
                for (int i = 0; i < 30; i++) {
                    Vec3 d = sphere(i, 30);
                    c.rod(Layer.INK, d.scale(r * 0.25), d.scale(r * (0.3 + 0.9 * ease(p)) * (0.7 + 0.3 * c.h(i))), 0.12f * (1 - p * 0.5f), argb(1 - p * 0.6f, IRON));
                }
            }
        });
        SpellKinds.register("bone_bullet", (fx, c) -> {
            Vec3 d = fx.aimDir();
            c.rod(Layer.GLOW, d.scale(-0.3), d.scale(0.3), 0.1f, argb(1f, BONE));
            c.box(Layer.GLOW, d.scale(0.3), d.scale(0.06), new Vec3(0, 0.07, 0), d.cross(new Vec3(0, 1, 0)).normalize().scale(0.07), argb(1f, BONE_D));
        });
        SpellKinds.register("bone_shatter", (fx, c) -> {
            float p = c.life01();
            for (int i = 0; i < 6; i++) c.voxel(Layer.GLOW, sphere(i, 6).scale(0.5 * ease(p)), 0.05f, i * 50, argb(1 - p, BONE));
        });
        // bones spear out of the body in every direction, then draw back in
        SpellKinds.register("larch_dance", (fx, c) -> {
            float p = c.life01(), r = c.size();
            Entity f = fx.follow();
            float h = f != null ? f.getBbHeight() : 1.8f;
            float out = (float) Math.sin(Math.PI * Math.min(1f, p * 1.4f));
            for (int i = 0; i < 18; i++) {
                Vec3 d = sphere(i, 18).multiply(1, 0.5, 1).normalize();
                Vec3 base = new Vec3(0, h * (0.3 + 0.5 * c.h(i)), 0);
                c.rod(Layer.GLOW, base, base.add(d.scale(r * out * (0.6 + 0.4 * c.h(i + 9)))), 0.14f, argb(1f, i % 3 == 0 ? BONE_D : BONE));
            }
        });
        // the forest itself is real bone blocks; this adds the dust and splinters along the line as they erupt
        SpellKinds.register("bone_forest", (fx, c) -> {
            float p = c.life01(), len = c.len(), w = c.size();
            Vec3 d = fx.aimDir().multiply(1, 0, 1).normalize(), side = new Vec3(-d.z, 0, d.x);
            for (int i = 0; i < 24; i++) {
                float t = i / 24f;
                Vec3 at = c.onGround(d.scale(2 + t * len).add(side.scale((c.h(i) * 2 - 1) * w)), 0.3f).add(0, ease(p) * 2.5 * c.h(i + 4), 0);
                c.block(BONE_B, at, 0.35f * (1 - p), i * 30f, i * 12f, 0);
            }
        });
        // the Curse Mark: black flame-shaped blocks creeping up the body from the neck, flickering
        SpellKinds.register("curse_marks", (fx, c) -> {
            Entity f = fx.follow();
            if (f == null) return;
            float h = f.getBbHeight(), yaw = (float) Math.toRadians(f.getYRot());
            for (int i = 0; i < 14; i++) {
                double ang = yaw + i * 0.9;
                float y = h * (0.35f + 0.55f * ((i * 5) % 14) / 14f);
                Vec3 at = new Vec3(Math.cos(ang) * 0.33, y, Math.sin(ang) * 0.33);
                float flick = 0.06f + 0.03f * (float) Math.sin(c.age * 0.5 + i);
                c.voxel(Layer.INK, at, flick, (float) Math.toDegrees(ang), argb(0.95f, CURSE));
            }
        });
    }
}
