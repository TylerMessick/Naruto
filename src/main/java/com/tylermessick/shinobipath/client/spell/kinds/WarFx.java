package com.tylermessick.shinobipath.client.spell.kinds;

import com.tylermessick.shinobipath.client.spell.FxCanvas;
import com.tylermessick.shinobipath.client.spell.FxCanvas.Layer;
import com.tylermessick.shinobipath.client.spell.SpellKinds;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import static com.tylermessick.shinobipath.client.spell.FxCanvas.ORIGIN;
import static com.tylermessick.shinobipath.client.spell.FxCanvas.argb;
import static com.tylermessick.shinobipath.client.spell.kinds.FxUtil.*;

/** 0.7 effects: Kamui, Kotoamatsukami, Perfect Susanoo, Impure World, the Gunbai and the Spiral Mask's Ten-Tails power. */
public final class WarFx {
    private WarFx() {}

    static final int VOID = 0x2A1A3A, VOID_L = 0x8A6AB0, SUS = 0x5A7AFF, SUS_L = 0xC8D8FF, SUS_D = 0x1A2A8A, ASH = 0x8A8478, BONE = 0xE8E4D8;

    /** A spiral of cubes winding into a point: Kamui's warp. */
    static void spiral(FxCanvas c, Vec3 at, float r, float alpha) {
        for (int i = 0; i < 28; i++) {
            float t = i / 28f;
            double a = t * Math.PI * 6 + c.age * 0.3;
            Vec3 p = at.add(Math.cos(a) * r * (1 - t), Math.sin(a) * r * (1 - t), 0);
            c.voxel(Layer.GLOW, p, 0.1f + (1 - t) * 0.12f, i * 20 + c.age * 9, argb(alpha * (0.4f + t * 0.6f), i % 2 == 0 ? VOID : VOID_L));
        }
    }

    public static void register() {
        SpellKinds.register("kamui_swirl", (fx, c) -> spiral(c, ORIGIN, c.size() * (1 - c.life01() * 0.6f), 1 - c.life01()));
        SpellKinds.register("kamui_phase", (fx, c) -> {
            Entity e = fx.follow();
            if (e == null) return;
            spiral(c, new Vec3(0, e.getBbHeight() * 0.55, 0), 0.6f, 0.5f);
        });
        SpellKinds.register("kamui_phase_boss", (fx, c) -> {
            Entity e = fx.follow();
            if (e == null) return;
            spiral(c, new Vec3(0, e.getBbHeight() * 0.55, 0), 0.9f, 0.6f);
        });
        SpellKinds.register("koto_mark", (fx, c) -> {
            Entity e = fx.follow();
            if (e == null) return;
            float a = 1 - c.life01();
            for (int k = 0; k < 4; k++) {
                double ang = k * Math.PI / 2 + c.age * 0.1;
                c.voxel(Layer.HOT, new Vec3(Math.cos(ang) * 0.4, e.getBbHeight() + 0.3, Math.sin(ang) * 0.4), 0.08f, 45, argb(a, 0xC0101A));
            }
        });
        // Impure World: a coffin of dark planks rising out of the ground and falling open
        SpellKinds.register("impure_coffin", (fx, c) -> {
            float p = c.life01(), rise = Math.min(1f, p * 3f), open = Math.max(0f, (p - 0.4f) / 0.6f);
            for (int y = 0; y < 5; y++) {
                Vec3 at = new Vec3(0, -1.6 + rise * 1.6 + y * 0.4, 0);
                c.voxel(Layer.INK, at.add(-0.35 - open * 0.4, 0, 0), 0.18f, 0, argb(1 - open * 0.8f, 0x3A2A1E));
                c.voxel(Layer.INK, at.add(0.35 + open * 0.4, 0, 0), 0.18f, 0, argb(1 - open * 0.8f, 0x3A2A1E));
            }
            for (int i = 0; i < 10; i++)
                c.voxel(Layer.GLOW, sphere(i, 10).scale(0.5 + p), 0.08f, i * 36, argb(0.6f * (1 - p), i % 2 == 0 ? ASH : BONE));
        });
        SpellKinds.register("gunbai_guard", (fx, c) -> {
            Entity e = fx.follow();
            if (e == null) return;
            Vec3 f = e.getViewVector(1f).multiply(1, 0, 1).normalize(), side = perp(f);
            Vec3 center = f.scale(0.7).add(0, e.getBbHeight() * 0.6, 0);
            for (int x = -2; x <= 2; x++) for (int y = -2; y <= 2; y++)
                if (x * x + y * y <= 5) c.voxel(Layer.GLOW, center.add(side.scale(x * 0.18)).add(0, y * 0.18, 0), 0.09f, 0, argb(0.55f, (x + y) % 2 == 0 ? 0xE8E4DC : 0xC0303A));
        });
        // Perfect Susanoo: a towering armored warrior of blue blocks around you: legs, torso, a crested helm, wings and a long blade
        SpellKinds.register("perfect_susanoo", (fx, c) -> {
            Entity e = fx.follow();
            if (e == null) return;
            float yaw = (float) Math.toRadians(e.getYRot());
            Vec3 fw = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw)), side = new Vec3(Math.cos(yaw), 0, Math.sin(yaw));
            boolean swing = c.style() >= 10;
            float H = 9f, a = 0.42f;
            for (int k = -1; k <= 1; k += 2) {
                for (int y = 0; y < 6; y++) c.voxel(Layer.GLOW, side.scale(k * 1.1).add(0, -1 + y * 0.6, 0), 0.4f, 0, argb(a, SUS));
            }
            for (int y = 0; y < 7; y++) for (int x = -2; x <= 2; x++)
                c.voxel(Layer.GLOW, side.scale(x * 0.75).add(0, 2.6 + y * 0.6, 0).add(fw.scale(0.2)), 0.42f, 0, argb(a, (x + y) % 3 == 0 ? SUS_L : SUS));
            Vec3 head = new Vec3(0, H - 1, 0);
            c.voxel(Layer.GLOW, head, 0.8f, 0, argb(a + 0.1f, SUS));
            c.voxel(Layer.HOT, head.add(fw.scale(0.75)).add(side.scale(-0.3)), 0.14f, 0, argb(0.9f, 0xFFFFFF));
            c.voxel(Layer.HOT, head.add(fw.scale(0.75)).add(side.scale(0.3)), 0.14f, 0, argb(0.9f, 0xFFFFFF));
            for (int i = 0; i < 4; i++) c.voxel(Layer.GLOW, head.add(0, 0.9 + i * 0.35, -0.2 - i * 0.25), 0.22f, 0, argb(a, SUS_L));
            for (int k = -1; k <= 1; k += 2) for (int i = 0; i < 6; i++) {
                Vec3 w = side.scale(k * (2 + i * 0.7)).add(0, 6 + Math.sin(c.age * 0.08 + i) * 0.3 - i * 0.25, 0).add(fw.scale(-0.8));
                c.voxel(Layer.GLOW, w, 0.35f, 0, argb(a * 0.8f, i % 2 == 0 ? SUS : SUS_D));
            }
            Vec3 hand = side.scale(2.3).add(0, 5.5, 0).add(fw.scale(1.2));
            Vec3 tip = swing ? hand.add(fw.scale(7)).add(side.scale(-4)).add(0, -3, 0) : hand.add(0, 6, 0).add(fw.scale(1));
            c.rod(Layer.HOT, hand, tip, 0.18f, argb(0.85f, SUS_L));
            c.rod(Layer.GLOW, hand, tip, 0.35f, argb(0.4f, SUS));
        });
        // the Ten-Tails' black orbs circling the Spiral Mask
        SpellKinds.register("ten_tails_orbs", (fx, c) -> {
            Entity e = fx.follow();
            if (e == null) return;
            for (int i = 0; i < 9; i++) {
                double a = i * Math.PI * 2 / 9 + c.age * 0.05;
                c.voxel(Layer.INK, new Vec3(Math.cos(a) * 0.9, e.getBbHeight() * 0.8 + Math.sin(c.age * 0.1 + i) * 0.1, Math.sin(a) * 0.9), 0.12f, c.age * 4, argb(1f, 0x0A0A0E));
            }
        });
        SpellKinds.register("black_rod", (fx, c) -> {
            float p = c.life01(), up = Math.min(1f, p * 5f);
            c.rod(Layer.INK, ORIGIN, new Vec3(0, 3 * up, 0), 0.12f, argb(1f - Math.max(0, p - 0.7f) / 0.3f, 0x0A0A0E));
        });
    }
}
