package com.tylermessick.shinobipath.client.spell.kinds;

import com.tylermessick.shinobipath.client.spell.FxCanvas;
import com.tylermessick.shinobipath.client.spell.FxCanvas.Layer;
import com.tylermessick.shinobipath.client.spell.SpellKinds;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import static com.tylermessick.shinobipath.client.spell.FxCanvas.ORIGIN;
import static com.tylermessick.shinobipath.client.spell.FxCanvas.argb;
import static com.tylermessick.shinobipath.client.spell.kinds.FxUtil.*;

/** Effects for the six 0.6 tailed beasts and their jutsu, all built from cubes and rods. */
public final class BeastFx06 {
    private BeastFx06() {}

    static final int BLUE = 0x3A8AF0, BLUE_L = 0xA0E0FF, BLUE_D = 0x1A2A6A;
    static final int CORAL = 0xF07A6A, SEA = 0x5A8A7A, BONE = 0xE8E0D0;
    static final int MAGMA = 0xFF8A1A, MAGMA_D = 0xA02A1A, BASALT = 0x4A3A36;
    static final int STEAM = 0xF0F4F4, STEAM_D = 0xB0B4B0, HORN = 0xD8C8A0;
    static final int SLIME = 0xA8D878, SLIME_L = 0xE8F4D0, SLIME_D = 0x5A7A3A;
    static final int SCALE = 0x7AC04A, SCALE_L = 0xE8FFB0, WING = 0x9AE0C0;

    static void set(String id, int a, int b, int dark) {
        SpellKinds.register(id + "_slam", (fx, c) -> BeastFx.slam(c, a, b));
        SpellKinds.register(id + "_collapse", (fx, c) -> BeastFx.slam(c, dark, a));
        SpellKinds.register(id + "_burst", (fx, c) -> BeastFx.slam(c, b, a));
    }

    /** A fan of chunky blocks sweeping across the cone, front to back. */
    static void fan(FxCanvas c, Vec3 d, float reach, float angle, int a, int b, float lift, boolean drift) {
        float p = c.life01(), sweep = Math.min(1f, p * 2.2f);
        Vec3 side = perp(d);
        int n = 18;
        double half = Math.toRadians(angle * 0.5);
        for (int i = 0; i < n; i++) {
            double t = -half + 2 * half * i / (n - 1);
            if ((i / (float) n) > sweep) break;
            Vec3 dir = d.scale(Math.cos(t)).add(side.scale(Math.sin(t)));
            for (int k = 1; k <= 4; k++) {
                float r = reach * k / 4f * (drift ? 0.5f + p * 0.5f : 1f);
                Vec3 at = dir.scale(r).add(0, lift + (drift ? Math.sin(c.age * 0.3 + i + k) * 0.3 : 0), 0);
                c.voxel(k % 2 == 0 ? Layer.GLOW : Layer.HOT, at, (0.12f + k * 0.05f) * (1 - p * 0.7f), i * 31 + k * 17 + c.age * 9,
                        argb(0.85f * (1 - p), (i + k) % 3 == 0 ? b : a));
            }
        }
    }

    public static void register() {
        set("blue", BLUE, BLUE_L, BLUE_D);
        set("coral", CORAL, SEA, 0x2A3A30);
        set("magma", MAGMA, MAGMA_D, BASALT);
        set("steam", STEAM, STEAM_D, 0x8A8A8A);
        set("slime", SLIME, SLIME_L, SLIME_D);
        set("scale", SCALE, SCALE_L, 0x1A3A1A);

        SpellKinds.register("matatabi_cloak", (fx, c) -> { if (fx.follow() != null) BeastFx.cloak(c, fx.follow(), 2, BLUE, BLUE_L, false); });
        SpellKinds.register("isobu_cloak", (fx, c) -> { if (fx.follow() != null) { BeastFx.cloak(c, fx.follow(), 3, SEA, CORAL, false); spines(c, fx.follow(), CORAL); } });
        SpellKinds.register("son_goku_cloak", (fx, c) -> { if (fx.follow() != null) BeastFx.cloak(c, fx.follow(), 4, MAGMA_D, MAGMA, true); });
        SpellKinds.register("kokuo_cloak", (fx, c) -> { if (fx.follow() != null) { BeastFx.cloak(c, fx.follow(), 5, STEAM_D, STEAM, true); puffs(c, fx.follow()); } });
        SpellKinds.register("saiken_cloak", (fx, c) -> { if (fx.follow() != null) BeastFx.cloak(c, fx.follow(), 6, SLIME_D, SLIME, false); });
        SpellKinds.register("chomei_cloak", (fx, c) -> { if (fx.follow() != null) { BeastFx.cloak(c, fx.follow(), 1, SCALE, SCALE_L, true); wings(c, fx.follow()); } });

        // Will-o'-Wisp: a tumbling block of blue fire with a pale core
        SpellKinds.register("blue_fire", (fx, c) -> {
            c.voxel(Layer.HOT, ORIGIN, c.size() * 0.5f, c.age * 15, argb(0.95f, BLUE_L));
            c.voxel(Layer.GLOW, ORIGIN, c.size() * 0.9f, -c.age * 9, argb(0.6f, BLUE));
            for (int i = 0; i < 3; i++)
                c.voxel(Layer.GLOW, new Vec3(0, 0.3 + i * 0.25, 0).add(sphere((int) c.age + i * 5, 20).scale(0.2)), c.size() * 0.25f * (1 - i * 0.25f), i * 50, argb(0.5f, BLUE));
        });
        // Corrosive Bubbles: a wobbling pale-green cube with a bright highlight
        SpellKinds.register("acid_bubble", (fx, c) -> {
            float w = 1f + (float) Math.sin(c.age * 0.5) * 0.12f;
            c.voxel(Layer.GLOW, ORIGIN, c.size() * 0.7f * w, c.age * 4, argb(0.55f, SLIME));
            c.voxel(Layer.HOT, new Vec3(-0.15, 0.2, 0), c.size() * 0.18f, 0, argb(0.9f, SLIME_L));
        });
        SpellKinds.register("cat_claws", (fx, c) -> {
            Vec3 d = fx.aimDir();
            fan(c, d, c.len(), c.size(), BLUE, BLUE_L, 0, false);
            Vec3 side = perp(d);
            for (int k = -1; k <= 1; k++) {
                float p = Math.min(1f, c.life01() * 2.5f);
                Vec3 a = d.scale(1).add(side.scale(-2.5 + p * 5)).add(0, 1.6 + k * 0.4 - p * 1.4, 0);
                c.rod(Layer.HOT, a, a.add(d.scale(c.len() * 0.6)).add(side.scale(0.5)), 0.12f, argb(0.9f * (1 - c.life01()), BLUE_L));
            }
        });
        SpellKinds.register("scale_powder", (fx, c) -> fan(c, fx.aimDir(), c.len(), c.size(), SCALE_L, SCALE, 0.4f, true));
        SpellKinds.register("wing_gust", (fx, c) -> {
            Vec3 d = fx.aimDir(), side = perp(d);
            float p = c.life01();
            for (int row = 0; row < 3; row++)
                for (int i = -6; i <= 6; i++) {
                    Vec3 at = d.scale(c.len() * p + row * 0.8).add(side.scale(i * 0.6 * (1 + p))).add(0, 0.5 + row * 0.7, 0);
                    c.voxel(Layer.GLOW, at, 0.18f * (1 - p * 0.5f), i * 40 + row * 15, argb(0.5f * (1 - p), row == 1 ? WING : 0xE8FFF4));
                }
        });
        SpellKinds.register("coral_burst", (fx, c) -> {
            Vec3 d = fx.aimDir();
            float p = c.life01();
            for (int i = 0; i < 14; i++) {
                Vec3 at = d.scale((i / 14.0 - 0.5) * c.len()).add(0, 0.2 + c.h(i) * 2 * (1 - p), 0);
                c.voxel(Layer.GLOW, at, 0.15f, i * 30 + c.age * 5, argb(0.8f * (1 - p), i % 2 == 0 ? CORAL : BONE));
            }
        });
        // Shell Spin: a spinning dome of shell plates and coral studs carried with the body
        SpellKinds.register("shell_spin", (fx, c) -> {
            Entity e = fx.follow();
            if (e == null) return;
            float r = c.size() * 0.6f, spin = c.age * 40;
            for (int i = 0; i < 16; i++) {
                double a = Math.toRadians(spin + i * 22.5);
                for (int k = 0; k < 2; k++) {
                    Vec3 at = new Vec3(Math.cos(a) * r * (1 - k * 0.35), e.getBbHeight() * (0.3 + k * 0.4), Math.sin(a) * r * (1 - k * 0.35));
                    c.voxel(Layer.GLOW, at, 0.22f, spin + i * 22.5f, argb(0.7f, i % 4 == 0 ? CORAL : SEA));
                }
            }
        });
        SpellKinds.register("magma_fist", (fx, c) -> {
            Entity e = fx.follow();
            if (e == null) return;
            Vec3 d = fx.aimDir(), fist = d.scale(e.getBbWidth() * 0.6 + 0.6).add(0, e.getBbHeight() * 0.6, 0);
            c.voxel(Layer.HOT, fist, 0.35f + e.getBbWidth() * 0.1f, c.age * 12, argb(0.95f, MAGMA));
            c.voxel(Layer.INK, fist, 0.45f + e.getBbWidth() * 0.12f, c.age * 7, argb(0.6f, BASALT));
            for (int i = 0; i < 6; i++)
                c.voxel(Layer.HOT, fist.subtract(d.scale(0.4 + i * 0.4)).add(sphere(i + (int) c.age, 30).scale(0.25)), 0.1f, i * 40, argb(0.8f * (1 - i / 6f), MAGMA));
        });
        SpellKinds.register("steam_ram", (fx, c) -> {
            Entity e = fx.follow();
            if (e == null) return;
            Vec3 d = fx.aimDir();
            for (int i = 0; i < 12; i++) {
                Vec3 at = d.scale(-0.5 - c.h(i) * 2).add(perp(d).scale((c.h(i + 20) - 0.5) * 1.6)).add(0, 0.4 + c.h(i + 40) * e.getBbHeight(), 0);
                c.voxel(Layer.GLOW, at, 0.25f + c.h(i + 60) * 0.2f, i * 23 + c.age * 3, argb(0.45f, i % 3 == 0 ? STEAM : STEAM_D));
            }
            for (int k = -1; k <= 1; k += 2) {
                Vec3 base = new Vec3(0, e.getBbHeight() + 0.05, 0).add(perp(d).scale(k * 0.25));
                c.rod(Layer.GLOW, base, base.add(d.scale(0.4)).add(0, 0.35, 0), 0.07f, argb(0.85f, HORN));
            }
        });
    }

    static void spines(FxCanvas c, Entity f, int col) {
        float yaw = (float) Math.toRadians(f.getYRot());
        Vec3 back = new Vec3(Math.sin(yaw), 0, -Math.cos(yaw));
        for (int i = 0; i < 4; i++) {
            Vec3 a = back.scale(0.28).add(0, 0.7 + i * 0.3, 0);
            c.rod(Layer.GLOW, a, a.add(back.scale(0.35)).add(0, 0.1, 0), 0.06f, argb(0.85f, col));
        }
    }

    static void puffs(FxCanvas c, Entity f) {
        for (int i = 0; i < 5; i++) {
            float t = (c.age * 0.03f + c.h(i)) % 1f;
            c.voxel(Layer.GLOW, new Vec3((c.h(i + 9) - 0.5) * 0.8, f.getBbHeight() * 0.6 + t * 1.6, (c.h(i + 19) - 0.5) * 0.8), 0.12f + t * 0.2f, i * 40, argb(0.4f * (1 - t), STEAM));
        }
    }

    static void wings(FxCanvas c, Entity f) {
        float yaw = (float) Math.toRadians(f.getYRot()), flap = (float) Math.sin(c.age * 1.2) * 0.4f;
        Vec3 back = new Vec3(Math.sin(yaw), 0, -Math.cos(yaw)), side = new Vec3(Math.cos(yaw), 0, Math.sin(yaw));
        for (int k = -1; k <= 1; k += 2)
            for (int w = 0; w < 3; w++) {
                Vec3 root = back.scale(0.25).add(0, f.getBbHeight() * (0.75 - w * 0.12), 0);
                Vec3 tip = root.add(side.scale(k * (1.4 - w * 0.25))).add(back.scale(0.3 + w * 0.2)).add(0, flap * (1 - w * 0.3), 0);
                c.rod(Layer.GLOW, root, tip, 0.05f, argb(0.6f, WING));
                c.rod(Layer.GLOW, root.add(0, -0.12, 0), tip.add(0, -0.18, 0), 0.04f, argb(0.4f, SCALE_L));
            }
    }
}
