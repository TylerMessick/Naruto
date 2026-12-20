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

/**
 * 0.3 effects in the blocky style: summoning smoke and seal, the toad's tongue, quakes and sweeps, and all of
 * Shukaku's sand (real sand blocks plus sand-coloured voxels).
 */
public final class SummonFx {
    private SummonFx() {}

    static final int SAND = 0xD8B878, SAND_D = 0xA8844A, SMOKE = 0xE8E8EC, INK = 0x15151A;
    static final BlockState SAND_B = Blocks.SAND.defaultBlockState(), SANDSTONE = Blocks.SMOOTH_SANDSTONE.defaultBlockState();

    public static void register() {
        // a big puff of blocky smoke that bursts out, hangs and thins away
        SpellKinds.register("summon_smoke", (fx, c) -> {
            float p = c.life01(), r = c.size();
            int n = 26;
            for (int i = 0; i < n; i++) {
                Vec3 d = sphere(i, n);
                float out = ease(Math.min(1f, p * 4f)) * (0.55f + 0.45f * c.h(i));
                Vec3 at = d.multiply(1, 0.7, 1).scale(r * out).add(0, p * r * 0.25, 0);
                float half = r * (0.18f + 0.12f * c.h(i + 40)) * (1f - p * 0.5f);
                c.voxel(Layer.GLOW, at, half, c.h(i + 9) * 360 + c.age * 2, argb(0.75f * (1 - p), i % 3 == 0 ? 0xD0D0D8 : SMOKE));
            }
        });
        // the summoning formula: ink lines spread across the ground from the hand, straight spokes and a square frame
        SpellKinds.register("summon_seal", (fx, c) -> {
            float p = c.life01(), r = c.size(), grow = ease(Math.min(1f, p * 3)), a = 1 - smooth(Math.max(0, (p - 0.6f) / 0.4f));
            for (int i = 0; i < 8; i++) {
                double ang = Math.PI * 2 * i / 8;
                Vec3 e = new Vec3(Math.cos(ang), 0, Math.sin(ang)).scale(r * grow);
                c.rod(Layer.INK, c.onGround(ORIGIN, 0.03f), c.onGround(e, 0.03f), 0.08f, argb(0.9f * a, INK));
            }
            float s = r * 0.55f * grow;
            Vec3[] corners = {new Vec3(-s, 0, -s), new Vec3(s, 0, -s), new Vec3(s, 0, s), new Vec3(-s, 0, s)};
            for (int i = 0; i < 4; i++) c.rod(Layer.INK, c.onGround(corners[i], 0.03f), c.onGround(corners[(i + 1) % 4], 0.03f), 0.1f, argb(0.9f * a, INK));
        });
        SpellKinds.register("toad_tongue", (fx, c) -> {
            float p = c.life01();
            Vec3 d = fx.target() != null ? fx.target() : fx.aimDir().scale(6);
            Vec3 tip = d.scale(p < 0.5f ? p * 2 : (1 - p) * 2);
            c.rod(Layer.GLOW, ORIGIN, tip, 0.22f, argb(1f, 0xE07A90));
            c.voxel(Layer.GLOW, tip, 0.18f, 0, argb(1f, 0xF09AB0));
        });
        // a heavy landing: chunks of the ground jump up along eight spokes and fall back
        SpellKinds.register("summon_quake", (fx, c) -> {
            float p = c.life01(), r = c.size();
            BlockState g = c.groundBlock(ORIGIN);
            for (int i = 0; i < 8; i++) for (int k = 1; k <= 3; k++) {
                double ang = Math.PI * 2 * i / 8 + k * 0.2;
                float dist = r * k / 3f * Math.min(1f, p * 2.5f);
                float lift = (float) Math.sin(Math.PI * Math.min(1, p * 1.6f)) * (1.2f - k * 0.25f);
                Vec3 at = c.onGround(new Vec3(Math.cos(ang) * dist, 0, Math.sin(ang) * dist), 0.2f).add(0, lift, 0);
                c.block(g, at, 0.6f * (1 - p * 0.6f), i * 40f, k * 20f, 0);
            }
        });
        // a tail or claw sweep: a curved line of cubes swinging round
        SpellKinds.register("summon_sweep", (fx, c) -> {
            float p = c.life01(), r = c.size();
            for (int i = 0; i < 14; i++) {
                double ang = Math.PI * 2 * (p * 0.8 + i * 0.025);
                Vec3 at = new Vec3(Math.cos(ang) * r, 0.2, Math.sin(ang) * r);
                c.voxel(Layer.GLOW, at, 0.22f * (1 - i / 16f), (float) (ang * 57), argb(0.7f * (1 - p), 0xD8D0E8));
            }
        });

        // ------------------------------------------------------------- sand
        SpellKinds.register("sand_slam", (fx, c) -> {
            float p = c.life01(), r = c.size();
            for (int i = 0; i < 18; i++) {
                Vec3 d = sphere(i, 36);
                if (d.y < 0) d = new Vec3(d.x, -d.y, d.z);
                Vec3 at = d.scale(r * ease(Math.min(1f, p * 2f))).add(0, -p * p * r * 0.6, 0);
                c.block(i % 2 == 0 ? SAND_B : SANDSTONE, at, 0.5f + c.h(i) * 0.4f, i * 37f + c.age * 6, i * 23f, 0);
            }
            for (int i = 0; i < 10; i++) {
                Vec3 at = sphere(i + 50, 10).multiply(1, 0.3, 1).scale(r * 0.8 * ease(p));
                c.voxel(Layer.GLOW, at, r * 0.12f, i * 30, argb(0.5f * (1 - p), SAND));
            }
        });
        SpellKinds.register("sand_collapse", (fx, c) -> {
            float p = c.life01(), r = c.size();
            for (int i = 0; i < 40; i++) {
                Vec3 d = sphere(i, 40);
                Vec3 at = d.multiply(r * 0.5, r, r * 0.5).add(d.multiply(1, 0, 1).scale(p * r * 0.5)).add(0, -p * p * r * 1.2, 0);
                if (at.y < -r * 0.5) continue;
                c.block(SAND_B, at, 0.8f * (1 - p * 0.5f), i * 13f, i * 7f, 0);
            }
        });
        // sand pours over the target and packs into a blocky shell
        SpellKinds.register("sand_coffin", (fx, c) -> {
            float p = c.life01(), r = c.size(), rise = ease(Math.min(1f, c.age / 12f));
            int rings = 6, per = 8;
            for (int k = 0; k < rings; k++) {
                float y = (k / (float) (rings - 1)) * r * 2.2f;
                if (y > rise * r * 2.2f) continue;
                for (int i = 0; i < per; i++) {
                    double ang = Math.PI * 2 * i / per + k * 0.3;
                    Vec3 at = new Vec3(Math.cos(ang) * r * 0.55, y, Math.sin(ang) * r * 0.55);
                    c.block(SAND_B, at, r * 0.42f, (float) Math.toDegrees(ang), 0, 0);
                }
            }
            if (p > 0.92f) for (int i = 0; i < 12; i++) c.voxel(Layer.GLOW, sphere(i, 12).scale(r * (1 + (p - 0.92f) * 20)), 0.2f, i * 30, argb(0.6f, SAND));
        });
        // the ground erupts in a pillar of sand blocks that crushes inward
        SpellKinds.register("sand_burial", (fx, c) -> {
            float p = c.life01(), r = c.size();
            float h = r * 1.6f * (float) Math.sin(Math.PI * Math.min(1f, p * 1.3f));
            for (int i = 0; i < 28; i++) {
                double ang = Math.PI * 2 * i / 14;
                float lvl = (i / 14) * 0.5f;
                float in = 1 - ease(Math.min(1f, p * 2.2f)) * 0.7f;
                Vec3 at = new Vec3(Math.cos(ang) * r * in, h * (0.3f + lvl + c.h(i) * 0.4f), Math.sin(ang) * r * in);
                c.block(i % 3 == 0 ? SANDSTONE : SAND_B, at, 0.9f, (float) Math.toDegrees(ang), 0, c.h(i + 3) * 30);
            }
        });
        // sand cubes drifting in a slow orbit around the body, ready to block
        SpellKinds.register("sand_shield", (fx, c) -> {
            Entity f = fx.follow();
            float h = f != null ? f.getBbHeight() : 1.8f;
            for (int i = 0; i < 10; i++) {
                double ang = c.age * 0.04 + Math.PI * 2 * i / 10;
                Vec3 at = new Vec3(Math.cos(ang) * 1.1, h * (0.2 + 0.6 * ((i * 7) % 10) / 10.0) + Math.sin(c.age * 0.05 + i) * 0.1, Math.sin(ang) * 1.1);
                c.voxel(Layer.GLOW, at, 0.09f, c.age * 3 + i * 40, argb(0.9f, i % 2 == 0 ? SAND : SAND_D));
            }
        });
        SpellKinds.register("sand_block", (fx, c) -> {
            float p = c.life01();
            Vec3 d = fx.aimDir(), side = d.cross(new Vec3(0, 1, 0)).normalize();
            for (int i = -2; i <= 2; i++) for (int k = -1; k <= 2; k++) {
                Vec3 at = side.scale(i * 0.32).add(0, k * 0.32, 0);
                c.block(SAND_B, at, 0.3f * (1 - p * 0.4f), 0, 0, 0);
            }
        });
        // the one-tail cloak: sand plates on the body and a tail of sand blocks swaying behind
        SpellKinds.register("shukaku_cloak", (fx, c) -> {
            Entity f = fx.follow();
            if (f == null) return;
            float yaw = (float) Math.toRadians(f.getYRot());
            Vec3 back = new Vec3(Math.sin(yaw), 0, -Math.cos(yaw));
            Vec3 side = new Vec3(Math.cos(yaw), 0, Math.sin(yaw));
            for (int i = 0; i < 7; i++) {
                float t = i / 6f;
                Vec3 at = back.scale(0.4 + t * 1.6).add(0, 0.8 + Math.sin(t * Math.PI) * 0.9, 0).add(side.scale(Math.sin(c.age * 0.12 - i * 0.6) * 0.25 * t));
                c.block(SAND_B, at, 0.42f - t * 0.18f, f.getYRot(), i * 12f, 0);
            }
            for (int i = 0; i < 8; i++) {
                double ang = Math.PI * 2 * i / 8;
                Vec3 at = new Vec3(Math.cos(ang) * 0.36, 0.3 + (i % 4) * 0.4, Math.sin(ang) * 0.36);
                c.voxel(Layer.GLOW, at, 0.12f, c.age * 2 + i * 45, argb(0.55f, SAND_D));
            }
        });
        SpellKinds.register("sand_burst", (fx, c) -> {
            float p = c.life01(), r = c.size();
            for (int i = 0; i < 24; i++) {
                Vec3 at = sphere(i, 24).scale(r * ease(p)).add(0, -p * p * r * 0.3, 0);
                c.block(SAND_B, at, 0.35f * (1 - p), i * 30f + c.age * 8, i * 17f, 0);
            }
        });
    }
}
