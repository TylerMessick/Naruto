package com.tylermessick.shinobipath.client.spell.kinds;

import com.tylermessick.shinobipath.client.spell.FxCanvas.Layer;
import com.tylermessick.shinobipath.client.spell.SpellKinds;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import static com.tylermessick.shinobipath.client.spell.FxCanvas.ORIGIN;
import static com.tylermessick.shinobipath.client.spell.FxCanvas.argb;
import static com.tylermessick.shinobipath.client.spell.kinds.FxUtil.*;

/** 0.6 effects: Gate 7 and Daytime Tiger, Flying Thunder God, the Hundred Seal, Dust Release, sage arts, the Vessels. */
public final class KageFx {
    private KageFx() {}

    static final int SKY = 0x5AB8FF, SKY_L = 0xD6F0FF, WHITE = 0xFFFFFF, VIOLET = 0xB03AD0, VIOLET_L = 0xF0C0FF, DUST = 0xE8EEF2, DUST_B = 0xA0E0FF;
    static final int SLUG = 0x3FD47A, SLUG_L = 0xBFF7D2, RINNE = 0xB8A0E8, RINNE_D = 0x5A3A8A;

    public static void register() {
        SpellKinds.register("gate_steam_seven", (fx, c) -> {
            Entity e = fx.follow();
            float h = e == null ? 1.8f : e.getBbHeight();
            for (int i = 0; i < 22; i++) {
                float t = (c.age * 0.05f + c.h(i)) % 1f;
                double a = c.h(i + 40) * Math.PI * 2;
                Vec3 p = new Vec3(Math.cos(a) * 0.45, h * 0.15 + t * h * 1.4, Math.sin(a) * 0.45);
                c.voxel(Layer.GLOW, p, 0.09f + t * 0.18f, c.h(i) * 360 + c.age * 4, argb(0.6f * (1 - t) * Math.min(1f, t * 5), i % 3 == 0 ? SKY : SKY_L));
            }
        });
        // Daytime Tiger: a tiger's head built of pale-blue air blocks: muzzle, two ears, eye slots, flying forward
        SpellKinds.register("daytime_tiger", (fx, c) -> {
            Vec3 d = fx.aimDir(), side = perp(d), up = side.cross(d).normalize();
            float r = c.size();
            c.voxel(Layer.GLOW, ORIGIN, r * 0.9f, 0, argb(0.45f, SKY_L));
            c.voxel(Layer.HOT, d.scale(r * 0.4), r * 0.45f, 0, argb(0.8f, WHITE));
            for (int k = -1; k <= 1; k += 2) {
                c.voxel(Layer.GLOW, up.scale(r * 0.9).add(side.scale(k * r * 0.55)), r * 0.25f, 45, argb(0.7f, SKY));
                c.voxel(Layer.INK, d.scale(r * 0.85).add(up.scale(r * 0.25)).add(side.scale(k * r * 0.35)), r * 0.1f, 0, argb(0.8f, 0x1A2C5E));
            }
            for (int i = 0; i < 8; i++)
                c.voxel(Layer.GLOW, d.scale(-r * (1 + i * 0.4)).add(sphere(i + (int) c.age, 20).scale(r * 0.3)), r * 0.3f * (1 - i / 8f), i * 30, argb(0.4f * (1 - i / 8f), SKY_L));
        });
        SpellKinds.register("tiger_burst", (fx, c) -> BeastFx.slam(c, SKY_L, WHITE));
        // Flying Thunder God: a flat paper seal block on the ground with an ink cross, and a flash of yellow cubes on teleport
        SpellKinds.register("ftg_mark", (fx, c) -> {
            float a = 1 - c.life01();
            c.voxel(Layer.GLOW, new Vec3(0, 0.05, 0), 0.4f, 0, argb(0.8f * a, 0xEFE3C2));
            c.rod(Layer.INK, new Vec3(-0.25, 0.1, -0.25), new Vec3(0.25, 0.1, 0.25), 0.04f, argb(a, 0x14110C));
            c.rod(Layer.INK, new Vec3(0.25, 0.1, -0.25), new Vec3(-0.25, 0.1, 0.25), 0.04f, argb(a, 0x14110C));
        });
        SpellKinds.register("ftg_flash", (fx, c) -> {
            float p = c.life01();
            for (int i = 0; i < 12; i++) {
                Vec3 at = sphere(i, 12).scale(0.3 + p * 1.4);
                c.voxel(Layer.HOT, at, 0.12f * (1 - p), i * 30 + c.age * 20, argb(0.9f * (1 - p), i % 2 == 0 ? 0xFFE060 : WHITE));
            }
        });
        // Hundred Seal: a violet diamond on the brow, then violet lines crawling over the body while it heals
        SpellKinds.register("seal_diamond", (fx, c) -> {
            Entity e = fx.follow();
            if (e == null) return;
            float a = 1 - c.life01();
            c.voxel(Layer.HOT, new Vec3(0, e.getBbHeight() * 0.9, 0).add(e.getViewVector(1f).scale(0.3)), 0.07f, 45, argb(a, VIOLET));
        });
        SpellKinds.register("hundred_seal", (fx, c) -> {
            Entity e = fx.follow();
            if (e == null) return;
            float h = e.getBbHeight();
            for (int i = 0; i < 6; i++) {
                double a = i * Math.PI / 3 + c.age * 0.02;
                Vec3 top = new Vec3(Math.cos(a) * 0.3, h * 0.9, Math.sin(a) * 0.3), bot = new Vec3(Math.cos(a + 0.6) * 0.32, h * 0.1, Math.sin(a + 0.6) * 0.32);
                c.rod(Layer.GLOW, top, bot, 0.03f, argb(0.6f, i % 2 == 0 ? VIOLET : VIOLET_L));
            }
            c.voxel(Layer.HOT, new Vec3(0, h * 0.92, 0).add(e.getViewVector(1f).scale(0.3)), 0.07f, 45, argb(0.9f, VIOLET));
        });
        // Dust Release: a crisp white cube with a cube outline turning inside it
        SpellKinds.register("dust_charge", (fx, c) -> {
            Entity e = fx.follow();
            if (e == null) return;
            Vec3 at = new Vec3(0, e.getBbHeight() * 0.6, 0).add(e.getViewVector(1f).scale(0.6));
            c.voxel(Layer.HOT, at, c.size() * 0.3f, c.age * 6, argb(0.95f, WHITE));
            c.voxel(Layer.GLOW, at, c.size() * 0.5f, -c.age * 4, argb(0.4f, DUST_B));
        });
        SpellKinds.register("dust_cube", (fx, c) -> {
            c.voxel(Layer.HOT, ORIGIN, 0.25f, c.age * 8, argb(1f, WHITE));
            c.voxel(Layer.GLOW, ORIGIN, 0.45f, -c.age * 5, argb(0.45f, DUST_B));
        });
        SpellKinds.register("dust_field", (fx, c) -> {
            float p = c.life01(), r = c.size() * Math.min(1f, p * 4f);
            Vec3 mn = new Vec3(-r, -r, -r), mx = new Vec3(r, r, r);
            c.cube(Layer.GLOW, mn, mx, argb(0.35f * (1 - p), DUST));
            for (int i = 0; i < 12; i++) {
                Vec3 at = sphere(i, 12).scale(r * (0.4 + c.h(i) * 0.5));
                c.voxel(Layer.HOT, at, 0.1f * (1 - p), i * 30, argb(0.9f * (1 - p), i % 2 == 0 ? WHITE : DUST_B));
            }
        });
        // White Snake: a pale shed skin of cubes left standing where you were, crumbling
        SpellKinds.register("white_snake_shed", (fx, c) -> {
            float p = c.life01();
            for (int i = 0; i < 16; i++) {
                double a = i * Math.PI / 4;
                Vec3 at = new Vec3(Math.cos(a) * 0.3, 0.2 + (i / 8) * 0.8 - p * p * (i % 3) * 0.6, Math.sin(a) * 0.3);
                c.voxel(Layer.GLOW, at, 0.14f, i * 20, argb(0.8f * (1 - p), i % 4 == 0 ? 0xE8E8F0 : WHITE));
            }
        });
        // Mitotic Regeneration: green cells splitting outward from the body across the ground
        SpellKinds.register("mitotic", (fx, c) -> {
            float p = c.life01(), r = c.size();
            for (int i = 0; i < 20; i++) {
                double a = c.h(i) * Math.PI * 2, d = r * p * (0.3 + c.h(i + 20) * 0.7);
                Vec3 at = new Vec3(Math.cos(a) * d, 0.2 + c.h(i + 40) * 1.4, Math.sin(a) * d);
                c.voxel(Layer.GLOW, at, 0.12f + 0.05f * (float) Math.sin(c.age * 0.5 + i), i * 17, argb(0.7f * (1 - p), i % 2 == 0 ? SLUG : SLUG_L));
            }
        });
        // Mist swords: a chakra hammer cube, and Nuibari's taut thread of steel
        SpellKinds.register("chakra_hammer", (fx, c) -> BeastFx.slam(c, 0x93EAF1, 0x33B3C4));
        SpellKinds.register("needle_thread", (fx, c) -> {
            Vec3 d = fx.aimDir();
            float a = 1 - c.life01();
            c.rod(Layer.HOT, ORIGIN, d.scale(c.len()), 0.03f, argb(0.9f * a, 0xC8CFD9));
            c.voxel(Layer.HOT, d.scale(c.len()), 0.08f, c.age * 10, argb(a, WHITE));
        });
        // Vessels: Deva's push is a wall of violet-white cubes rushing outward; Human pulls out a pale soul cube; Preta drinks
        SpellKinds.register("deva_push", (fx, c) -> {
            float p = c.life01(), r = c.size() * ease(Math.min(1f, p * 1.6f));
            for (int i = 0; i < 36; i++) {
                Vec3 d = sphere(i, 72);
                if (d.y < -0.2) d = new Vec3(d.x, -d.y * 0.3, d.z);
                c.voxel(i % 2 == 0 ? Layer.GLOW : Layer.HOT, d.scale(r), 0.25f * (1 - p * 0.7f), i * 23, argb(0.6f * (1 - p), i % 3 == 0 ? WHITE : RINNE));
            }
        });
        SpellKinds.register("soul_pull", (fx, c) -> {
            float p = c.life01();
            c.voxel(Layer.GLOW, new Vec3(0, p * 1.2, 0), 0.25f, c.age * 5, argb(0.7f * (1 - p), 0xD8E8FF));
        });
        SpellKinds.register("preta_drink", (fx, c) -> {
            float p = c.life01();
            for (int i = 0; i < 10; i++) c.voxel(Layer.GLOW, sphere(i, 10).scale(1.4 * (1 - p)), 0.1f, i * 36, argb(0.8f, RINNE_D));
        });
    }
}
