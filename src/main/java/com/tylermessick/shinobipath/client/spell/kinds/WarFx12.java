package com.tylermessick.shinobipath.client.spell.kinds;

import com.tylermessick.shinobipath.client.spell.FxCanvas;
import com.tylermessick.shinobipath.client.spell.FxCanvas.Layer;
import com.tylermessick.shinobipath.client.spell.SpellKinds;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import static com.tylermessick.shinobipath.client.spell.FxCanvas.ORIGIN;
import static com.tylermessick.shinobipath.client.spell.FxCanvas.argb;
import static com.tylermessick.shinobipath.client.spell.kinds.FxUtil.*;

/** Effects for the roster-gap jutsu. Cubes and straight rods only, square layouts, no rings. */
public final class WarFx12 {
    private WarFx12() {}

    static final int TEAL = 0x4AE0C0, TEAL_L = 0xC8FFF0, STEEL = 0x3A3A44, STEEL_L = 0xB0B0C0, BARK = 0x5A3A1E, BARK_L = 0x8A6A3A, LEAF = 0x3A7A2A,
            SHADOW = 0x0A0A12, SHADOW_L = 0x3A3A5A, VIOLET = 0x8A3AE0, VIOLET_L = 0xE0B0FF, RED = 0xD0101A, BLACK = 0x101010,
            AIR = 0xE8F4FF, AIR_L = 0xFFFFFF, LION = 0x5AA0FF, LION_L = 0xD8ECFF, BONE = 0xEAE2CC, BONE_D = 0xA89E86, CLAY = 0xE8DCC0, CLAY_D = 0x8A7A5A, FIRE = 0xFFB040;

    static void hands(FxCanvas c, Entity e, float size, int a, int b) {
        Vec3 f = e.getViewVector(1f).multiply(1, 0, 1).normalize(), side = perp(f);
        for (int k = -1; k <= 1; k += 2) {
            Vec3 h = f.scale(0.5).add(side.scale(k * 0.3)).add(0, e.getBbHeight() * 0.55, 0);
            c.voxel(Layer.HOT, h, size, c.age * 12, argb(0.9f, a));
            c.voxel(Layer.GLOW, h, size * 0.55f, -c.age * 12, argb(0.9f, b));
        }
    }

    public static void register() {
        // messenger hawk: a blocky brown bird with two flat wings that flap, rising off (or dropping onto) a shoulder
        SpellKinds.register("hawk_wings", (fx, c) -> {
            float p = c.life01(), a = p < 0.8f ? 1 : (1 - p) * 5, flap = (float) Math.sin(c.age * 1.2) * 0.35f;
            Vec3 at = new Vec3(0, p * 1.2, 0);
            int body = 0x6A3D1E, chest = 0xEFE4C4, beak = 0xE0B85A;
            c.voxel(Layer.GLOW, at, 0.14f, 0, argb(a, body));
            c.voxel(Layer.GLOW, at.add(0, 0.02, 0.15), 0.08f, 0, argb(a, chest));
            c.voxel(Layer.HOT, at.add(0, 0.06, 0.24), 0.035f, 0, argb(a, beak));
            for (int k = -1; k <= 1; k += 2)
                for (int i = 1; i <= 3; i++)
                    c.voxel(Layer.GLOW, at.add(k * (0.12 + i * 0.12), flap * i * 0.35, 0), 0.06f, 0, argb(a, i == 3 ? 0x4A2A14 : body));
        });
        // Totsuka Blade: a long straight blade of pale red-orange cubes rising from a gourd, raised then thrust along aim
        SpellKinds.register("totsuka", (fx, c) -> {
            Vec3 f = fx.aimDir().normalize();
            float t = c.age, a = t < 30 ? 1 : (34 - t) / 4f;
            float out = t < 20 ? 0.25f + 0.1f * t / 20f : Math.min(1f, 0.35f + (t - 20) / 3f * 0.65f);
            int len = Math.round(c.size() * 2.5f);
            float rise = t < 20 ? 1.2f * (1 - t / 20f) : 0;
            for (int i = 0; i < len; i++) {
                Vec3 at = f.scale(i * 0.4 * out).add(0, rise, 0);
                float w = i < 2 ? 0.16f : 0.11f * (1 - (float) i / len * 0.5f);
                c.voxel(Layer.GLOW, at, w, 0, argb(0.75f * a, i % 3 == 0 ? 0xFF9A5A : 0xFFC08A));
                c.voxel(Layer.HOT, at, w * 0.45f, 0, argb(0.9f * a, 0xFFF0D8));
            }
            // the gourd at the hilt
            c.voxel(Layer.GLOW, f.scale(-0.4).add(0, rise - 0.1, 0), 0.22f, 0, argb(a, 0x8A2A3A));
            c.voxel(Layer.GLOW, f.scale(-0.4).add(0, rise + 0.22, 0), 0.13f, 0, argb(a, 0x8A2A3A));
        });
        // jutsu clash mark: an up-pointing triangle of cubes for a win on advantage, a small square for an even clash
        SpellKinds.register("clash_mark", (fx, c) -> {
            float p = c.life01(), a = p < 0.6f ? 1 : (1 - p) / 0.4f, s = 0.07f, y = p * 0.4f;
            int col = c.pal.light();
            if (fx.style() == 1) {
                for (int row = 0; row < 3; row++)
                    for (int i = -row; i <= row; i++) c.voxel(Layer.HOT, new Vec3(i * s * 2.2, y + (2 - row) * s * 2.2, 0), s, 0, argb(a, col));
            } else {
                for (int i = -1; i <= 1; i++)
                    for (int j = -1; j <= 1; j++)
                        if (i != 0 || j != 0) c.voxel(Layer.HOT, new Vec3(i * s * 2.2, y + (j + 1) * s * 2.2, 0), s, 0, argb(a, 0xFFFFFF));
            }
        });
        // dash kick-off: a square of grey-white cubes that rise and shrink
        SpellKinds.register("step_puff", (fx, c) -> {
            float p = c.life01(), a = 1 - p, s = 0.09f * (1 - p * 0.6f), off = c.size() * (0.35f + p * 0.4f);
            for (int i = -1; i <= 1; i++)
                for (int j = -1; j <= 1; j++)
                    if (i != 0 || j != 0) c.voxel(Layer.GLOW, new Vec3(i * off, s + p * 0.3, j * off), s, 0, argb(0.8f * a, AIR));
        });
        // weapon sweep: a straight stepped bar of cubes across the swing, no arc
        SpellKinds.register("block_sweep", (fx, c) -> {
            Vec3 side = perp(fx.aimDir());
            float p = c.life01(), a = 1 - p;
            for (int k = -3; k <= 3; k++)
                c.voxel(Layer.HOT, side.scale(k * 0.22 * c.size()).add(0, Math.abs(k) * -0.06, 0), 0.07f * (1 - p * 0.5f), 0, argb(0.9f * a, k == 0 ? AIR_L : STEEL_L));
        });
        SpellKinds.register("scalpel_hands", (fx, c) -> {
            Entity e = fx.follow();
            if (e != null) hands(c, e, 0.09f, TEAL, TEAL_L);
        });
        SpellKinds.register("scalpel_cut", (fx, c) -> {
            Vec3 side = perp(fx.aimDir());
            float p = c.life01(), a = 1 - p;
            for (int k = -1; k <= 1; k++)
                c.rod(Layer.HOT, side.scale(-0.5).add(0, k * 0.2, 0), side.scale(0.5).add(0, k * 0.2 + 0.15, 0), 0.04f, argb(a, k == 0 ? TEAL_L : TEAL));
        });
        SpellKinds.register("shadow_shuriken", (fx, c) -> {
            Vec3 d = fx.aimDir(), side = perp(d), up = side.cross(d).normalize();
            float p = Math.min(1f, c.life01() * 2f), s = 0.45f * c.size();
            Vec3 at = d.scale(c.len() * ease(p));
            double spin = c.age * 0.9;
            for (int k = 0; k < 4; k++) {
                double ang = spin + k * Math.PI / 2;
                Vec3 arm = side.scale(Math.cos(ang) * s).add(up.scale(Math.sin(ang) * s));
                c.rod(Layer.INK, at, at.add(arm), 0.07f, argb(0.95f, k % 2 == 0 ? STEEL : STEEL_L));
            }
            c.voxel(Layer.INK, at, 0.1f, (int) (spin * 57), argb(0.95f, STEEL));
        });
        SpellKinds.register("tree_bind", (fx, c) -> {
            Entity e = fx.follow();
            if (e == null) return;
            float grow = ease(Math.min(1f, c.age / 10f)), h = e.getBbHeight() * 1.2f, w = e.getBbWidth() * 0.6f + 0.2f;
            for (int k = 0; k < 4; k++) {
                double x = (k < 2 ? -1 : 1) * w, z = (k % 2 == 0 ? -1 : 1) * w;
                c.rod(Layer.INK, new Vec3(x, 0, z), new Vec3(x * 0.6, h * grow, z * 0.6), 0.12f, argb(0.95f, k % 2 == 0 ? BARK : BARK_L));
            }
            for (int y = 1; y <= 3; y++) {
                float yy = y * h / 4 * grow;
                c.rod(Layer.INK, new Vec3(-w, yy, -w), new Vec3(w, yy, w), 0.08f, argb(0.9f, BARK_L));
                c.rod(Layer.INK, new Vec3(w, yy, -w), new Vec3(-w, yy, w), 0.08f, argb(0.9f, BARK));
            }
            c.voxel(Layer.INK, new Vec3(0, h * grow + 0.2, 0), 0.35f * grow, 0, argb(0.85f, LEAF));
        });
        SpellKinds.register("sea_shadows", (fx, c) -> {
            float p = c.life01(), r = c.size(), reach = r * ease(Math.min(1f, p * 3)), fade = 1 - Math.max(0, p - 0.6f) * 2.5f;
            for (int x = -6; x <= 6; x++) for (int z = -6; z <= 6; z++) {
                Vec3 o = new Vec3(x * r / 6.0, 0, z * r / 6.0);
                if (Math.max(Math.abs(o.x), Math.abs(o.z)) > reach) continue;
                float bob = 0.04f * (float) Math.sin(c.age * 0.3 + x + z);
                c.voxel(Layer.INK, c.onGround(o, 0.05f + bob), r / 14f, 0, argb(0.75f * fade, (x + z) % 2 == 0 ? SHADOW : SHADOW_L));
            }
        });
        SpellKinds.register("barrier_flash", (fx, c) -> {
            float p = c.life01(), r = c.size() + 0.5f, a = 1 - p;
            for (int k = 0; k < 4; k++) {
                double x = (k < 2 ? -1 : 1) * r, z = (k % 2 == 0 ? -1 : 1) * r;
                c.rod(Layer.HOT, new Vec3(x, 0, z), new Vec3(x, 6 * ease(Math.min(1f, p * 4)), z), 0.15f, argb(a, VIOLET_L));
            }
            c.rod(Layer.GLOW, new Vec3(-r, 0.1, -r), new Vec3(r, 0.1, -r), 0.1f, argb(a, VIOLET));
            c.rod(Layer.GLOW, new Vec3(r, 0.1, -r), new Vec3(r, 0.1, r), 0.1f, argb(a, VIOLET));
            c.rod(Layer.GLOW, new Vec3(r, 0.1, r), new Vec3(-r, 0.1, r), 0.1f, argb(a, VIOLET));
            c.rod(Layer.GLOW, new Vec3(-r, 0.1, r), new Vec3(-r, 0.1, -r), 0.1f, argb(a, VIOLET));
        });
        SpellKinds.register("tomoe_stare", (fx, c) -> {
            Entity e = fx.follow();
            if (e == null) return;
            float h = e.getBbHeight() + 0.5f;
            for (int k = -1; k <= 1; k++)
                c.voxel(Layer.INK, new Vec3(k * 0.32, h + 0.25, 0), 0.1f, 45, argb(0.95f, BLACK));
            c.voxel(Layer.HOT, new Vec3(0, h, 0), 0.16f, 45, argb(0.9f, RED));
        });
        SpellKinds.register("vacuum_palm", (fx, c) -> {
            Vec3 d = fx.aimDir(), side = perp(d), up = side.cross(d).normalize();
            float p = c.life01(), at = c.len() * ease(Math.min(1f, p * 2)), a = 1 - p;
            Vec3 o = d.scale(at);
            for (int i = -2; i <= 2; i++) for (int j = -2; j <= 2; j++) {
                if (Math.abs(i) < 2 && Math.abs(j) < 2) continue;
                c.voxel(Layer.GLOW, o.add(side.scale(i * 0.35)).add(up.scale(j * 0.35)), 0.12f, 0, argb(a * 0.8f, (i + j) % 2 == 0 ? AIR : AIR_L));
            }
        });
        SpellKinds.register("lion_fists", (fx, c) -> {
            Entity e = fx.follow();
            if (e == null) return;
            Vec3 f = e.getViewVector(1f).multiply(1, 0, 1).normalize(), side = perp(f);
            for (int k = -1; k <= 1; k += 2) {
                Vec3 h = f.scale(0.55).add(side.scale(k * 0.32)).add(0, e.getBbHeight() * 0.55, 0);
                c.voxel(Layer.GLOW, h, 0.28f, 0, argb(0.75f, LION));
                c.voxel(Layer.HOT, h.add(f.scale(0.18)).add(0, 0.12, 0), 0.06f, 45, argb(0.95f, LION_L));
                c.voxel(Layer.GLOW, h.add(0, 0.28, 0).add(side.scale(k * 0.1)), 0.09f, 45, argb(0.85f, LION));
            }
        });
        SpellKinds.register("lion_hit", (fx, c) -> BeastFx.slam(c, LION, LION_L));
        SpellKinds.register("bone_spear", (fx, c) -> {
            Entity e = fx.follow();
            if (e == null) return;
            Vec3 f = e.getViewVector(1f).normalize();
            Vec3 base = new Vec3(0, e.getBbHeight() * 0.5, 0);
            c.rod(Layer.INK, base, base.add(f.scale(1.6)), 0.1f, argb(0.95f, BONE));
            c.voxel(Layer.INK, base.add(f.scale(1.75)), 0.12f, 45, argb(0.95f, BONE_D));
        });
        SpellKinds.register("bone_spikes", (fx, c) -> {
            float p = c.life01(), r = c.size(), rise = ease(Math.min(1f, p * 4)), fade = 1 - Math.max(0, p - 0.7f) * 3.3f;
            for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
                if ((x + z) % 2 != 0) continue;
                Vec3 b = c.onGround(new Vec3(x * r / 2.5, 0, z * r / 2.5), 0f);
                float h = (1.0f + ((x * 3 + z * 7) & 3) * 0.3f) * rise * fade;
                c.rod(Layer.INK, b, b.add(0, h, 0), 0.1f, argb(0.95f, (x & 1) == 0 ? BONE : BONE_D));
            }
        });
        SpellKinds.register("c2_dragon", (fx, c) -> {
            Entity e = fx.follow();
            if (e == null) return;
            Vec3 f = e.getViewVector(1f).multiply(1, 0, 1).normalize(), side = perp(f);
            Vec3 body = new Vec3(0, e.getBbHeight() + 2.2, 0).add(f.scale(-0.5));
            float flap = (float) Math.sin(c.age * 0.5) * 0.4f;
            for (int i = 0; i < 6; i++) c.voxel(Layer.INK, body.add(f.scale(1.2 - i * 0.45)).add(0, Math.sin(c.age * 0.2 + i) * 0.1, 0), 0.32f - i * 0.03f, 0, argb(0.95f, i % 2 == 0 ? CLAY : CLAY_D));
            c.voxel(Layer.INK, body.add(f.scale(1.6)).add(0, 0.15, 0), 0.26f, 0, argb(0.95f, CLAY));
            for (int k = -1; k <= 1; k += 2) {
                Vec3 root = body.add(side.scale(k * 0.3));
                c.rod(Layer.INK, root, root.add(side.scale(k * 1.6)).add(0, flap, 0), 0.12f, argb(0.95f, CLAY_D));
                c.rod(Layer.INK, root.add(f.scale(-0.3)), root.add(side.scale(k * 1.4)).add(f.scale(-0.6)).add(0, flap, 0), 0.08f, argb(0.95f, CLAY));
            }
        });
        SpellKinds.register("clay_burst", (fx, c) -> BeastFx.slam(c, FIRE, CLAY));
        // combos: a square column of cubes rising over a slam, in the two elements' colors
        int[][] combo = {{0xFF6A1F, 0x7FE3C2}, {0x2F7BEA, 0xF2F8FF}, {0x6A4A2A, 0x2F7BEA}, {0xFF4A10, 0x5A3A2A}, {0x7FE3C2, 0x7FB8FF}};
        String[] ids = {"fire_tornado", "storm_surge", "mud_flood", "lava_burst", "thunder_gale"};
        for (int i = 0; i < ids.length; i++) {
            int a = combo[i][0], b = combo[i][1];
            SpellKinds.register("combo_" + ids[i], (fx, c) -> {
                BeastFx.slam(c, a, b);
                float p = c.life01(), r = c.size() * 0.5f, fade = 1 - p;
                for (int y = 0; y < 8; y++) {
                    float yy = y * 0.6f * ease(Math.min(1f, p * 3));
                    float rr = r * (0.4f + y * 0.08f);
                    for (int k = 0; k < 4; k++) {
                        double x = (k < 2 ? -1 : 1) * rr, z = (k % 2 == 0 ? -1 : 1) * rr;
                        c.voxel(Layer.GLOW, new Vec3(x, yy, z), 0.22f, 0, argb(0.85f * fade, (y + k) % 2 == 0 ? a : b));
                    }
                }
            });
        }
        SpellKinds.register("kusanagi", (fx, c) -> {
            Vec3 d = fx.aimDir();
            float p = c.life01(), out = c.size() * ease(Math.min(1f, p * 3)) * (1 - Math.max(0, p - 0.6f) * 2.5f);
            c.rod(Layer.INK, ORIGIN, d.scale(out), 0.07f, argb(0.95f, STEEL_L));
            c.rod(Layer.HOT, d.scale(out * 0.1), d.scale(out), 0.025f, argb(0.9f, 0xFFFFFF));
            c.voxel(Layer.INK, d.scale(out), 0.09f, 45, argb(0.95f, STEEL));
        });
    }

    static Vec3 origin() { return ORIGIN; }
}
