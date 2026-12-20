package com.tylermessick.shinobipath.client.spell.kinds;

import com.tylermessick.shinobipath.client.spell.FxCanvas;
import com.tylermessick.shinobipath.client.spell.FxTex;
import com.tylermessick.shinobipath.client.spell.SpellKinds;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import static com.tylermessick.shinobipath.client.spell.FxCanvas.ORIGIN;
import static com.tylermessick.shinobipath.client.spell.FxCanvas.argb;
import static com.tylermessick.shinobipath.client.spell.kinds.FxUtil.*;

/** Effects for the 0.2 jutsu: medical glow, gate steam, eye veins, palm strikes, Rotation, ice needles. */
public final class ChuninFx {
    private ChuninFx() {}

    static final int HEAL = 0x5CFF8A, HEAL_CORE = 0xD8FFE4, STEAM = 0xF4F4F4, GATE = 0x6CFF7A, ICE = 0xA8E6FF, ICE_CORE = 0xFFFFFF,
            BYAKU = 0xD8D2FF, SHARIN = 0xE01818, CHAKRA = 0x9FD8FF;

    public static void register() {
        // green medical chakra: soft glow wrapping the body, motes drifting upward along it (style 1: just the hands)
        SpellKinds.register("heal_glow", (fx, c) -> {
            Entity e = fx.follow();
            float h = e == null ? 1.8f : e.getBbHeight(), w = Math.max(0.4f, c.size());
            float pulse = 0.75f + 0.25f * (float) Math.sin(c.age * 0.3);
            if (c.style() == 1) {
                Vec3 hand = e == null ? new Vec3(0, 1.2, 0) : e.getLookAngle().scale(0.55).add(0, h * 0.62, 0);
                c.sprite(FxTex.SOFT, 0, true, hand, 0.35f * pulse, 0, argb(0.8f, HEAL));
                c.sprite(FxTex.SOFT, 0, true, hand, 0.14f, 0, argb(0.9f, HEAL_CORE));
                return;
            }
            for (int i = 0; i < 3; i++) c.sprite(FxTex.SOFT, 0, true, new Vec3(0, h * (0.25 + i * 0.25), 0), w * 1.3f * pulse, 0, argb(0.18f, HEAL));
            for (int i = 0; i < 10; i++) {
                float t = ((c.age * 0.02f + c.h(i)) % 1f);
                double a = c.h(i + 20) * Math.PI * 2 + c.age * 0.04;
                Vec3 p = new Vec3(Math.cos(a) * w * 0.55, t * h * 1.1, Math.sin(a) * w * 0.55);
                c.sprite(FxTex.SPARK, 0, true, p, 0.06f + 0.04f * c.h(i + 3), 0, argb(0.9f * (1 - t), HEAL_CORE));
            }
        });
        // Eight Gates: white steam rolling up off the body, a faint green rim
        SpellKinds.register("gate_steam", (fx, c) -> {
            Entity e = fx.follow();
            float h = e == null ? 1.8f : e.getBbHeight();
            for (int i = 0; i < 12; i++) {
                float t = ((c.age * 0.03f + c.h(i)) % 1f);
                double a = c.h(i + 40) * Math.PI * 2;
                Vec3 p = new Vec3(Math.cos(a) * 0.35, h * 0.3 + t * h * 0.9, Math.sin(a) * 0.35).add(0, 0, 0);
                c.sprite(FxTex.SMOKE, i, false, p, 0.25f + t * 0.45f, c.h(i) * 360 + c.age * 2, argb(0.45f * (1 - t) * Math.min(1f, t * 4), STEAM));
            }
            c.sprite(FxTex.SOFT, 0, true, new Vec3(0, h * 0.5, 0), 1.1f, 0, argb(0.10f, GATE));
        });
        // eye veins: a thin glow at the eyes (style 0 Byakugan pale violet, 1 Sharingan red)
        SpellKinds.register("eye_veins", (fx, c) -> {
            if (!(fx.follow() instanceof LivingEntity e)) return;
            Vec3 look = e.getViewVector(1f);
            Vec3 eye = new Vec3(0, e.getEyeHeight(), 0).add(look.scale(0.26));
            Vec3 side = perp(look).scale(0.11);
            int col = c.style() == 1 ? SHARIN : BYAKU;
            for (int s = -1; s <= 1; s += 2) {
                c.sprite(FxTex.SOFT, 0, true, eye.add(side.scale(s)), 0.09f, 0, argb(0.95f, col));
                c.sprite(FxTex.SOFT, 0, true, eye.add(side.scale(s)), 0.035f, 0, argb(1f, 0xFFFFFF));
            }
        });
        // a palm strike: a bright chakra flash at the hit with short spikes away from the striker
        SpellKinds.register("palm_strike", (fx, c) -> {
            float p = c.life01(), r = c.size();
            Vec3 d = fx.aimDir();
            c.sprite(FxTex.SOFT, 0, true, ORIGIN, r * (1.2f + p), 0, argb(0.7f * (1 - p), CHAKRA));
            c.sprite(FxTex.SOFT, 0, true, ORIGIN, r * 0.5f, 0, argb(0.95f * (1 - p), 0xFFFFFF));
            int n = Math.min(12, 2 + c.style() / 6);
            for (int i = 0; i < n; i++) {
                Vec3 s = d.add(sphere(i, n).scale(0.6)).normalize();
                c.ribbon(FxCanvas.Layer.GLOW, s.scale(r * 0.2), s.scale(r * (0.6 + 1.2 * ease(p * 2))), 0.05f * r, 0.01f, argb(0.8f * (1 - p), 0xFFFFFF), argb(0f, CHAKRA));
            }
        });
        // Rotation: a solid spinning shell of chakra (textured patches over the dome, streaming around it), no rings
        SpellKinds.register("rotation_dome", (fx, c) -> {
            float r = c.size(), p = c.life01();
            float a = p < 0.15f ? ease(p / 0.15f) : 1 - smooth((p - 0.8f) / 0.2f);
            // a stepped dome of chakra blocks: square layers shrinking toward the top, shimmering as it spins
            int layers = 6;
            for (int i = 0; i < layers; i++) {
                float y = r * i / layers, half = r * (float) Math.cos(Math.PI / 2 * i / layers);
                int per = Math.max(2, (int) (half * 2 / 0.45f));
                double step = half * 2 / per;
                for (int side = 0; side < 4; side++) for (int k = 0; k < per; k++) {
                    double s0 = -half + (k + 0.5) * step;
                    Vec3 at = switch (side) { case 0 -> new Vec3(s0, y, -half); case 1 -> new Vec3(half, y, s0); case 2 -> new Vec3(-s0, y, half); default -> new Vec3(-half, y, -s0); };
                    float shade = 0.35f + 0.25f * (float) Math.sin(k * 1.7 + i * 0.9 + side * 2 + c.age * 0.45);
                    double hh = Math.min(step, r / layers) * 0.5;
                    c.cube(FxCanvas.Layer.HOT, at.subtract(hh, 0, hh), at.add(hh, hh * 2, hh), argb(shade * a, CHAKRA));
                }
            }
            c.cube(FxCanvas.Layer.HOT, new Vec3(-r * 0.2, r, -r * 0.2), new Vec3(r * 0.2, r * 1.1, r * 0.2), argb(0.5f * a, CHAKRA));
            c.sprite(FxTex.SOFT, 0, true, new Vec3(0, r * 0.35, 0), r * 2.2f, 0, argb(0.22f * a, 0xFFFFFF));
        });
        // an ice needle in flight: a thin pale shard with a short frost trail
        SpellKinds.register("ice_needle", (fx, c) -> {
            Vec3 d = fx.aimDir();
            c.ribbon(FxCanvas.Layer.GLOW, d.scale(0.35), d.scale(-0.55), 0.05f, 0.01f, argb(1f, ICE_CORE), argb(0.6f, ICE));
            c.ribbon(FxCanvas.Layer.GLOW, d.scale(-0.55), d.scale(-1.6), 0.08f, 0.0f, argb(0.35f, ICE), argb(0f, ICE));
        });
        // needles shattering: a few bright shards and a puff of frost
        SpellKinds.register("ice_shatter", (fx, c) -> {
            float p = c.life01(), r = c.size();
            for (int i = 0; i < 8; i++) {
                Vec3 s = sphere(i, 8);
                c.ribbon(FxCanvas.Layer.GLOW, s.scale(r * 0.3 * ease(p)), s.scale(r * (0.4 + ease(p))), 0.04f, 0.01f, argb(0.9f * (1 - p), ICE_CORE), argb(0f, ICE));
            }
            c.sprite(FxTex.SMOKE, 0, false, ORIGIN, r * (0.6f + p), c.age * 4, argb(0.5f * (1 - p), 0xEAF8FF));
        });
    
        // Flash Bomb: a white block burst that pops out and fades fast, with straight block rays in six directions
        SpellKinds.register("flash_burst", (fx, c) -> {
            float p = c.life01(), a = 1 - p;
            float r = c.size() * (0.25f + 0.75f * ease(Math.min(1f, p * 3f)));
            c.voxel(FxCanvas.Layer.HOT, ORIGIN, r * 0.35f, c.age * 8f, argb(0.85f * a, 0xFFFFF0));
            c.voxel(FxCanvas.Layer.GLOW, ORIGIN, r * 0.55f, -c.age * 5f, argb(0.35f * a, 0xFFF6C8));
            Vec3[] dirs = {new Vec3(1, 0, 0), new Vec3(-1, 0, 0), new Vec3(0, 1, 0), new Vec3(0, -1, 0), new Vec3(0, 0, 1), new Vec3(0, 0, -1)};
            for (Vec3 d : dirs) c.rod(FxCanvas.Layer.HOT, d.scale(r * 0.3), d.scale(r), 0.18f * (1 - p), argb(0.7f * a, 0xFFFFE0));
        });
        // Chakra Blade flows: a wind edge (pale green blocks swept along the cut) and a lightning crackle (blue rods)
        SpellKinds.register("blade_flow_wind", (fx, c) -> {
            float p = c.life01(), a = 1 - p;
            Vec3 f = fx.aimDir(), side = f.cross(new Vec3(0, 1, 0)).normalize();
            for (int i = -3; i <= 3; i++) {
                Vec3 at = side.scale(i * 0.28 * c.size()).add(f.scale(p * 1.4 + Math.abs(i) * -0.08));
                c.voxel(FxCanvas.Layer.GLOW, at, 0.09f * c.size() * (1 - Math.abs(i) / 4f), i * 30f, argb(0.75f * a, 0xB8FFE0));
            }
        });
        SpellKinds.register("blade_flow_lightning", (fx, c) -> {
            float a = 1 - c.life01();
            java.util.List<Vec3> path = FxCanvas.jag(new Vec3(0, 0.6, 0).scale(c.size()), new Vec3(0, -0.6, 0).scale(c.size()), 5, 0.3f, fx.getId() + (int) (c.age / 2));
            c.bolt(path, 0.06f, 0x5AA8FF, 0xE8F4FF, a);
        });
}
}
