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

/** 0.9 effects: Chibaku Tensei's ball of real blocks, Steel Release, and the Horned Sentinel's beam and well. */
public final class WarFx09 {
    private WarFx09() {}

    static final int CORE = 0x0A0610, RIN = 0xB8A0E8, STEEL = 0x5A6068, STEEL_L = 0xC8D0D8, STEEL_D = 0x1A1C22, HORN = 0xF4F0E8, HORN_G = 0xE8D8A0;
    static final BlockState[] ROCK = {Blocks.STONE.defaultBlockState(), Blocks.DIRT.defaultBlockState(), Blocks.DEEPSLATE.defaultBlockState(),
            Blocks.COBBLESTONE.defaultBlockState(), Blocks.GRASS_BLOCK.defaultBlockState(), Blocks.ANDESITE.defaultBlockState()};

    public static void register() {
        SpellKinds.register("chibaku_core", (fx, c) -> {
            Vec3 d = fx.aimDir();
            float p = c.life01(), at = c.len() * ease(p);
            c.voxel(Layer.INK, d.scale(at), 0.25f, c.age * 12, argb(1f, CORE));
            for (int i = 1; i <= 5; i++) c.voxel(Layer.GLOW, d.scale(Math.max(0, at - i * 0.5)), 0.12f, i * 30, argb(0.6f - i * 0.1f, RIN));
        });
        // a rough ball of real blocks gathering around the core, filling in from the bottom
        SpellKinds.register("chibaku_sphere", (fx, c) -> {
            float p = c.life01(), R = c.size();
            int n = Math.max(2, Math.round(R));
            float fill = Math.min(1f, p * 1.6f);
            c.voxel(Layer.INK, ORIGIN, 0.5f, c.age * 6, argb(1f, CORE));
            for (int x = -n; x <= n; x++) for (int y = -n; y <= n; y++) for (int z = -n; z <= n; z++) {
                int d2 = x * x + y * y + z * z;
                if (d2 > n * n || d2 < (n - 1) * (n - 1)) continue;
                float order = (y + n) / (2f * n);
                if (order > fill) continue;
                int k = Math.floorMod(x * 31 + y * 17 + z * 7, ROCK.length);
                float wob = (float) Math.sin(c.age * 0.1 + x + z) * 0.05f;
                c.block(ROCK[k], new Vec3(x, y + wob, z), 1.0f, (x * 13 + z * 7) % 4 * 90, 0, 0);
            }
        });
        SpellKinds.register("chibaku_crush", (fx, c) -> BeastFx.slam(c, 0x7A6A5A, RIN));
        // Steel Skin: dark plates on the body; they shine when you stand still
        SpellKinds.register("steel_skin", (fx, c) -> {
            Entity e = fx.follow();
            if (e == null) return;
            boolean still = c.style() == 1;
            float h = e.getBbHeight();
            for (int y = 0; y < 6; y++) for (int k = 0; k < 4; k++) {
                double ang = k * Math.PI / 2 + Math.PI / 4;
                Vec3 at = new Vec3(Math.cos(ang) * 0.3, 0.15 + y * h / 6.5, Math.sin(ang) * 0.3);
                c.voxel(Layer.GLOW, at, 0.12f, 45, argb(still ? 0.75f : 0.45f, (y + k) % 2 == 0 ? STEEL : (still ? STEEL_L : STEEL_D)));
            }
        });
        SpellKinds.register("steel_limbs", (fx, c) -> {
            Entity e = fx.follow();
            if (e == null) return;
            float yaw = (float) Math.toRadians(e.getYRot()), h = e.getBbHeight();
            Vec3 side = new Vec3(Math.cos(yaw), 0, Math.sin(yaw));
            for (int k = -1; k <= 1; k += 2) {
                for (int y = 0; y < 3; y++) c.voxel(Layer.GLOW, side.scale(k * 0.38).add(0, h * 0.45 + y * 0.18, 0), 0.1f, 0, argb(0.6f, y % 2 == 0 ? STEEL : STEEL_L));
                for (int y = 0; y < 3; y++) c.voxel(Layer.GLOW, side.scale(k * 0.13).add(0, 0.1 + y * 0.22, 0), 0.1f, 0, argb(0.6f, y % 2 == 0 ? STEEL : STEEL_L));
            }
        });
        SpellKinds.register("steel_spear", (fx, c) -> {
            Entity e = fx.follow();
            if (e == null) return;
            Vec3 d = fx.aimDir();
            float p = c.life01();
            for (int i = 0; i < 6; i++) c.voxel(Layer.GLOW, d.scale(0.6 + i * 0.3).add(0, 0.9, 0), 0.14f - i * 0.015f, 45, argb(0.8f * (1 - p), i % 2 == 0 ? STEEL_L : STEEL));
            for (int i = 1; i <= 5; i++) c.voxel(Layer.GLOW, d.scale(-i * 0.5).add(0, 0.9, 0), 0.12f, i * 20, argb(0.35f * (1 - p), STEEL_L));
        });
        SpellKinds.register("steel_spark", (fx, c) -> BeastFx.slam(c, STEEL_L, 0xFFE8A0));
        // the Sentinel's horn beam: a row of dim marker cubes first, then a solid white beam
        SpellKinds.register("horn_beam_mark", (fx, c) -> {
            Vec3 d = fx.aimDir();
            for (int i = 0; i < (int) c.size(); i += 2) c.voxel(Layer.GLOW, d.scale(i), 0.08f, 45, argb(0.5f, HORN_G));
        });
        SpellKinds.register("horn_beam", (fx, c) -> {
            Vec3 d = fx.aimDir();
            float p = c.life01();
            c.rod(Layer.HOT, ORIGIN, d.scale(c.size()), 0.35f * (1 - p), argb(0.9f * (1 - p), HORN));
            c.rod(Layer.GLOW, ORIGIN, d.scale(c.size()), 0.6f * (1 - p), argb(0.4f * (1 - p), HORN_G));
        });
        // gravity well: four columns of cubes leaning in toward it
        SpellKinds.register("sentinel_well", (fx, c) -> {
            Entity e = fx.follow();
            if (e == null) return;
            float p = c.life01();
            for (int k = 0; k < 4; k++) {
                Vec3 dir = new Vec3(k < 2 ? (k == 0 ? 1 : -1) : 0, 0, k >= 2 ? (k == 2 ? 1 : -1) : 0);
                for (int i = 0; i < 8; i++) {
                    float t = ((i / 8f) - c.age * 0.05f) % 1f;
                    if (t < 0) t += 1f;
                    c.voxel(Layer.GLOW, dir.scale(t * 12).add(0, 1, 0), 0.18f, 45, argb(0.6f * (1 - p) * t, i % 2 == 0 ? RIN : HORN));
                }
            }
        });
        SpellKinds.register("sentinel_return", (fx, c) -> {
            Vec3 d = fx.aimDir();
            float p = c.life01();
            c.voxel(Layer.HOT, d.scale(c.size() * ease(p)), 0.35f, c.age * 15, argb(1f - p * 0.5f, RIN));
        });
    }
}
