package com.tylermessick.shinobipath.client.spell.kinds;

import com.tylermessick.shinobipath.client.spell.FxCanvas;
import com.tylermessick.shinobipath.client.spell.FxCanvas.Layer;
import com.tylermessick.shinobipath.client.spell.SpellKinds;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import static com.tylermessick.shinobipath.client.spell.FxCanvas.ORIGIN;
import static com.tylermessick.shinobipath.client.spell.FxCanvas.argb;
import static com.tylermessick.shinobipath.client.spell.kinds.FxUtil.*;

/** 1.0 effects: Six Paths Sage Mode, Tenseigan, Jogan, and the Horned Empress's realm. All cubes and blocks. */
public final class WarFx10 {
    private WarFx10() {}

    static final int ORB = 0x0A0610, ORB_L = 0x3A3A4A, GOLD = 0xF0D060, GOLD_L = 0xFFF0B0, SKY = 0x7AC8FF, SKY_L = 0xE8F6FF, JO = 0x5A9AFF, JO_L = 0xA0F0FF,
            WHITE = 0xFFFFFF, BONE = 0xE8E4D8, HAIR = 0xF4F2EE, HORN = 0xE8E0D0, VIOLET = 0x7A5AC8, FIRE = 0xF0661A, FIRE_L = 0xFFD46B, ICE = 0xBFE8FF, SAND = 0xE0C890, GREEN = 0x3FD47A;

    /** A blocky body-hugging glow in two colours, four columns around the body. */
    static void cloak(FxCanvas c, Entity e, int a, int b, float alpha) {
        float h = e.getBbHeight();
        for (int y = 0; y < 7; y++) for (int k = 0; k < 4; k++) {
            double ang = k * Math.PI / 2 + Math.PI / 4;
            float bob = (float) Math.sin(c.age * 0.2 + y + k) * 0.03f;
            c.voxel(Layer.GLOW, new Vec3(Math.cos(ang) * 0.4, 0.1 + y * h / 7 + bob, Math.sin(ang) * 0.4), 0.09f, c.age * 2 + k * 30, argb(alpha, (y + k) % 2 == 0 ? a : b));
        }
    }

    public static void register() {
        SpellKinds.register("six_paths_cloak", (fx, c) -> { if (fx.follow() != null) cloak(c, fx.follow(), GOLD, GOLD_L, 0.55f); });
        SpellKinds.register("truth_orb", (fx, c) -> {
            Vec3 d = fx.aimDir();
            c.voxel(Layer.INK, ORIGIN, 0.3f, c.age * 8, argb(1f, ORB));
            for (int i = 1; i <= 3; i++) c.voxel(Layer.INK, d.scale(-i * 0.35), 0.2f - i * 0.04f, i * 30, argb(0.7f - i * 0.18f, ORB_L));
        });
        SpellKinds.register("six_rasengan", (fx, c) -> {
            float p = c.life01(), r = c.size();
            c.voxel(Layer.HOT, ORIGIN, r * 0.45f * (1 - p * 0.5f), c.age * 12, argb(0.9f * (1 - p), 0xD6ECFF));
            c.voxel(Layer.GLOW, ORIGIN, r * 0.7f * (0.6f + p), -c.age * 8, argb(0.5f * (1 - p), 0x5AA8FF));
            for (int k = 0; k < 6; k++) {
                Vec3 o = sphere(k, 6).scale(r * (0.6 + p * 0.8));
                c.voxel(Layer.INK, o, 0.22f, c.age * 5, argb(1 - p, ORB));
            }
        });
        SpellKinds.register("six_heal", (fx, c) -> {
            Entity e = fx.follow();
            if (e == null) return;
            float p = c.life01(), h = e.getBbHeight();
            for (int i = 0; i < 10; i++) {
                float t = (i / 10f + c.age * 0.05f) % 1f;
                c.voxel(Layer.GLOW, new Vec3((i % 2 == 0 ? 0.35 : -0.35), t * h * 1.2, (i % 4 < 2 ? 0.35 : -0.35)), 0.1f, 45, argb(0.7f * (1 - p), i % 3 == 0 ? GOLD : GREEN));
            }
        });
        // Tenseigan: four lines of blue cubes sliding into the well, then a burst
        SpellKinds.register("tensei_well", (fx, c) -> {
            float p = c.life01(), r = c.size();
            c.voxel(Layer.INK, ORIGIN, 0.35f + p * 0.3f, c.age * 10, argb(1f, ORB));
            for (int k = 0; k < 4; k++) {
                Vec3 dir = new Vec3(k < 2 ? (k == 0 ? 1 : -1) : 0, 0, k >= 2 ? (k == 2 ? 1 : -1) : 0);
                for (int i = 0; i < 6; i++) {
                    float t = ((i / 6f) - c.age * 0.06f) % 1f;
                    if (t < 0) t += 1f;
                    c.voxel(Layer.GLOW, dir.scale(t * r), 0.14f, 45, argb(0.7f * t, i % 2 == 0 ? SKY : SKY_L));
                }
            }
        });
        SpellKinds.register("tensei_burst", (fx, c) -> BeastFx.slam(c, SKY, SKY_L));
        SpellKinds.register("tensei_cloak", (fx, c) -> { if (fx.follow() != null) cloak(c, fx.follow(), GOLD, SKY, 0.5f); });
        // Jogan: a small pale-blue eye of cubes over your shoulder
        SpellKinds.register("jogan_eye", (fx, c) -> {
            Entity e = fx.follow();
            if (e == null) return;
            float yaw = (float) Math.toRadians(e.getYRot());
            Vec3 side = new Vec3(Math.cos(yaw), 0, Math.sin(yaw));
            Vec3 at = side.scale(-0.5).add(0, e.getBbHeight() + 0.25, 0);
            for (int x = -1; x <= 1; x++) c.voxel(Layer.GLOW, at.add(side.scale(x * 0.12)), 0.07f, 0, argb(0.8f, x == 0 ? 0x14204A : JO_L));
        });
        // a rift: a tall jagged crack of blue cubes
        SpellKinds.register("rift", (fx, c) -> {
            float p = c.life01(), s = c.size();
            for (int i = 0; i < 9; i++) c.voxel(Layer.GLOW, new Vec3((i % 2 == 0 ? 0.12 : -0.12) * s, (i - 4) * 0.25 * s, 0), 0.1f * s, 0, argb(0.85f * (1 - p), i % 3 == 0 ? WHITE : JO));
        });
        SpellKinds.register("rift_portal", (fx, c) -> {
            float a = 0.7f * (1 - Math.max(0, c.life01() - 0.9f) * 10);
            for (int y = -4; y <= 4; y++) for (int x = -1; x <= 1; x++) {
                if (Math.abs(x) == 1 && Math.abs(y) == 4) continue;
                float flick = (float) Math.sin(c.age * 0.3 + y) * 0.04f;
                c.voxel(x == 0 ? Layer.HOT : Layer.GLOW, new Vec3(x * 0.22 + flick, y * 0.22, 0), 0.11f, 0, argb(a, x == 0 ? JO_L : JO));
            }
        });
        // ---------------------------------------------------------------- the Horned Empress
        SpellKinds.register("empress_aura", (fx, c) -> {
            Entity e = fx.follow();
            if (e == null) return;
            float yaw = (float) Math.toRadians(e.getYRot()), h = e.getBbHeight();
            Vec3 back = new Vec3(Math.sin(yaw), 0, -Math.cos(yaw)), side = new Vec3(Math.cos(yaw), 0, Math.sin(yaw));
            // two horns
            for (int k = -1; k <= 1; k += 2) for (int i = 0; i < 4; i++)
                c.voxel(Layer.GLOW, side.scale(k * (0.15 + i * 0.05)).add(0, h + 0.05 + i * 0.13, 0).add(back.scale(i * 0.04)), 0.06f - i * 0.008f, 0, argb(0.95f, HORN));
            // long white hair falling down her back to the ground
            for (int y = 0; y < 9; y++) for (int x = -1; x <= 1; x++)
                c.voxel(Layer.GLOW, back.scale(0.28 + y * 0.03).add(side.scale(x * 0.13)).add(0, h - 0.1 - y * h / 8.5, 0), 0.08f, 0, argb(0.85f, (x + y) % 3 == 0 ? 0xDCD8D0 : HAIR));
        });
        SpellKinds.register("empress_palm", (fx, c) -> BeastFx.slam(c, HAIR, VIOLET));
        SpellKinds.register("empress_gate", (fx, c) -> {
            float p = c.life01(), s = c.size();
            for (int y = -3; y <= 3; y++) for (int x = -2; x <= 2; x++) {
                if (Math.abs(x) < 2 && Math.abs(y) < 3) continue;
                c.voxel(Layer.GLOW, new Vec3(x * 0.3 * s, y * 0.3 * s, 0), 0.12f * s, 0, argb(0.8f * (1 - p), VIOLET));
            }
        });
        SpellKinds.register("sand_gust", (fx, c) -> {
            float p = c.life01();
            for (int i = 0; i < 12; i++) {
                Vec3 o = new Vec3(((i * 7) % 5 - 2) * 0.5, (i % 4) * 0.4, ((i * 3) % 5 - 2) * 0.5).add(p * 3 * ((i % 2) * 2 - 1), 0, 0);
                c.voxel(Layer.GLOW, o, 0.25f, i * 30 + c.age * 8, argb(0.5f * (1 - p), SAND));
            }
        });
        SpellKinds.register("lava_mark", (fx, c) -> {
            float p = c.life01(), r = c.size();
            for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++)
                c.voxel(Layer.HOT, c.onGround(new Vec3(x * r / 2.5, 0, z * r / 2.5), 0.05f), r / 6f, 0, argb(0.3f + 0.5f * p, (x + z) % 2 == 0 ? FIRE : 0x8A1A0A));
        });
        SpellKinds.register("lava_geyser", (fx, c) -> {
            float p = c.life01(), r = c.size(), h = 6 * ease(Math.min(1f, p * 3)) * (1 - Math.max(0, p - 0.6f) * 2.5f);
            for (int y = 0; y < (int) (h / 0.6f); y++) for (int k = 0; k < 4; k++)
                c.block(k % 2 == 0 ? Blocks.MAGMA_BLOCK.defaultBlockState() : Blocks.ORANGE_CONCRETE.defaultBlockState(),
                        new Vec3((k < 2 ? 0.3 : -0.3) * r / 1.8, y * 0.6 + 0.3, (k % 2 == 0 ? 0.3 : -0.3) * r / 1.8), 0.55f, y * 20, 0, 0);
        });
        SpellKinds.register("ice_lock", (fx, c) -> {
            float a = 1 - c.life01() * 0.5f;
            for (int y = 0; y < 3; y++) for (int k = 0; k < 4; k++)
                c.block(Blocks.ICE.defaultBlockState(), new Vec3(k < 2 ? 0.4 : -0.4, y * 0.6 + 0.3, k % 2 == 0 ? 0.4 : -0.4), 0.5f * a, 0, 0, 0);
        });
        SpellKinds.register("bone_mark", (fx, c) -> {
            Vec3 d = fx.aimDir().multiply(1, 0, 1).normalize();
            for (int i = 0; i * 1.5f < c.size(); i++) c.voxel(Layer.INK, c.onGround(d.scale(i * 1.5), 0.04f), 0.22f, 45, argb(0.6f, BONE));
        });
        // the expansive orb: a black cube swelling slowly, with a pale outline, then a burst
        SpellKinds.register("empress_orb", (fx, c) -> {
            float p = c.life01(), r = c.size() * ease(p);
            c.voxel(Layer.INK, ORIGIN, Math.max(0.3f, r * 0.55f), c.age * 2, argb(0.92f, ORB));
            for (int k = 0; k < 8; k++) {
                Vec3 corner = new Vec3((k & 1) == 0 ? -1 : 1, (k & 2) == 0 ? -1 : 1, (k & 4) == 0 ? -1 : 1).scale(Math.max(0.4, r * 0.6));
                c.voxel(Layer.GLOW, corner, 0.2f, 45, argb(0.7f, VIOLET));
            }
        });
        SpellKinds.register("empress_orb_burst", (fx, c) -> BeastFx.slam(c, ORB_L, VIOLET));
    }
}
