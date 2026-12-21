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
 * 0.8 effects, all built from blocks and cubes: the Six Paths (Rinnegan), the Eighth Gate and Night Guy, the Reaper, Wood
 * Golem and the Thousand-Armed statue, the Ten-Tails raid, the Old Ghost's golem, meteor and Susanoo, and the war items.
 */
public final class WarFx08 {
    private WarFx08() {}

    static final int RIN = 0xB8A0E8, RIN_L = 0xE8E0FF, RIN_D = 0x3A2A5A, RED = 0xC8141E, RED_L = 0xFF6A5A, TEN = 0x5A4A6A, TEN_L = 0x8A7AA0,
            EYE = 0xC02A2A, WHITE = 0xFFFFFF, GOLD = 0xE0C040, SUS = 0x5A7AFF, SUS_L = 0xC8D8FF, INK = 0x14110C, ASH = 0x8A8478, BONE = 0xE8E4D8,
            PAPER = 0xEFE3C2, ROD = 0x1A1620, FIRE = 0xF0661A, FIRE_L = 0xFFD46B, LEAF = 0x5A9A3A;

    static final BlockState LOG = Blocks.OAK_LOG.defaultBlockState(), LOG_D = Blocks.DARK_OAK_LOG.defaultBlockState(), LEAVES = Blocks.OAK_LEAVES.defaultBlockState(),
            STONE = Blocks.DEEPSLATE.defaultBlockState(), MAGMA = Blocks.MAGMA_BLOCK.defaultBlockState(), BLACK = Blocks.BLACKSTONE.defaultBlockState();

    static float yawOf(Vec3 d) { return (float) Math.toDegrees(Math.atan2(-d.x, d.z)); }

    /** The 0.8 golem, kept for the before/after lookbook shot. A blocky giant of logs facing {@code fw}: legs, body, shoulders, head with two leaf-green eyes, and its right arm raised by {@code lift} (0..1). */
    static void golemOld(FxCanvas c, Vec3 base, Vec3 fw, float s, float lift, float alpha) {
        Vec3 side = perp(fw);
        float yaw = yawOf(fw);
        for (int k = -1; k <= 1; k += 2) for (int y = 0; y < 3; y++) c.block(LOG_D, base.add(side.scale(k * 0.8 * s)).add(0, (y + 0.5) * s, 0), s, yaw, 0, 0);
        for (int y = 3; y < 6; y++) for (int x = -1; x <= 1; x++) c.block(LOG, base.add(side.scale(x * s)).add(0, (y + 0.5) * s, 0), s, yaw, 0, 0);
        c.block(LOG, base.add(0, 6.6 * s, 0), s * 1.2f, yaw, 0, 0);
        for (int k = -1; k <= 1; k += 2) c.voxel(Layer.GLOW, base.add(side.scale(k * 0.3 * s)).add(fw.scale(0.62 * s)).add(0, 6.7 * s, 0), 0.12f * s, 0, argb(alpha, LEAF));
        // left arm hangs
        for (int y = 0; y < 3; y++) c.block(LOG_D, base.add(side.scale(-2 * s)).add(0, (5 - y) * s, 0), s * 0.9f, yaw, 0, 0);
        // right arm: from shoulder, raised then brought down forward
        double ang = Math.toRadians(-30 + lift * 150);
        Vec3 shoulder = base.add(side.scale(2 * s)).add(0, 5.5 * s, 0);
        for (int i = 1; i <= 3; i++) {
            Vec3 at = shoulder.add(fw.scale(Math.sin(ang) * i * s)).add(0, Math.cos(ang) * i * s, 0);
            c.block(i == 3 ? LOG : LOG_D, at, s * (i == 3 ? 1.3f : 0.9f), yaw, 0, 0);
        }
    }

    static final BlockState BARK = Blocks.OAK_WOOD.defaultBlockState(), BARK_D = Blocks.DARK_OAK_WOOD.defaultBlockState(),
            PLATE = Blocks.STRIPPED_DARK_OAK_WOOD.defaultBlockState(), MOSS = Blocks.MOSS_BLOCK.defaultBlockState(), ROOT = Blocks.MANGROVE_ROOTS.defaultBlockState();

    /**
     * The Wood Golem: a hunched giant of bark blocks facing {@code fw}, built in two scales (heavy blocks for mass, half
     * blocks for detail). Root feet that spread on the ground, bent legs with knee plates, a belted waist, a broad chest
     * with a green chakra core showing through a crack, stripped-wood pauldrons with moss on top, a heavy head with a
     * brow ridge, glowing eyes and a leaf crown, and two jointed arms with big fists. {@code lift} 0..1 takes the right
     * arm from raised behind the head to slammed down in front.
     */
    static void golem(FxCanvas c, Vec3 base, Vec3 fw, float s, float lift, float alpha) {
        Vec3 side = perp(fw);
        float yaw = yawOf(fw);
        java.util.function.BiFunction<double[], Float, Vec3> at = (q, k) -> base.add(side.scale(q[0] * s)).add(0, q[1] * s, 0).add(fw.scale(q[2] * s));
        float h = 0.5f; // detail block size, in s
        // feet: a heavy block each, toes and roots spreading out
        for (int k = -1; k <= 1; k += 2) {
            c.block(BARK_D, at.apply(new double[]{k * 1.0, 0.45, 0.15}, 1f), s * 0.95f, yaw, 0, 0);
            for (int t = -1; t <= 1; t++) c.block(BARK_D, at.apply(new double[]{k * 1.0 + t * 0.32, 0.2, 0.85}, 1f), s * 0.34f, yaw, 0, 0);
            for (int r = 0; r < 3; r++) {
                double ang = Math.toRadians(k * (40 + r * 35));
                c.block(ROOT, at.apply(new double[]{k * 1.0 + Math.sin(ang) * (0.9 + r * 0.25), 0.12, Math.cos(ang) * (0.9 + r * 0.25) - 0.3}, 1f), s * 0.3f, yaw + r * 20, 0, 0);
            }
            // legs: shin and thigh, the thigh leaning back so the golem stands hunched
            c.block(BARK, at.apply(new double[]{k * 1.0, 1.35, 0.1}, 1f), s * 0.85f, yaw, 0, 0);
            c.block(BARK_D, at.apply(new double[]{k * 0.95, 2.25, -0.1}, 1f), s * 0.95f, yaw, 0, 0);
            c.block(PLATE, at.apply(new double[]{k * 1.0, 1.75, 0.55}, 1f), s * h * 0.8f, yaw, 0, 0); // knee plate
        }
        // waist and belt
        for (int x = -1; x <= 1; x++) c.block(BARK_D, at.apply(new double[]{x * 0.8, 3.0, -0.15}, 1f), s * 0.85f, yaw, 0, 0);
        for (int x = -2; x <= 2; x++) c.block(PLATE, at.apply(new double[]{x * 0.45, 3.0, 0.32}, 1f), s * h * 0.75f, yaw, 0, 0);
        // chest: two rows of heavy bark, wider at the top, pushed forward (hunch)
        for (int x = -1; x <= 1; x++) {
            c.block(BARK, at.apply(new double[]{x * 0.95, 3.9, 0.0}, 1f), s, yaw, 0, 0);
            c.block(BARK, at.apply(new double[]{x * 0.95, 3.9, -0.9}, 1f), s * 0.9f, yaw, 0, 0);
        }
        for (int x = -2; x <= 2; x++) c.block(x == 0 ? BARK_D : BARK, at.apply(new double[]{x * 0.82, 4.9, 0.2}, 1f), s * (Math.abs(x) == 2 ? 0.8f : 1f), yaw, 0, 0);
        for (int x = -1; x <= 1; x++) c.block(BARK_D, at.apply(new double[]{x * 0.95, 4.9, -0.8}, 1f), s * 0.9f, yaw, 0, 0);
        // the chakra core: a green cube in a dark crack down the middle of the chest
        float pulse = 0.65f + 0.25f * (float) Math.sin(c.age * 0.25);
        c.block(BLACK, at.apply(new double[]{0, 4.35, 0.52}, 1f), s * 0.36f, yaw, 0, 0);
        c.voxel(Layer.GLOW, at.apply(new double[]{0, 4.35, 0.62}, 1f), 0.16f * s, c.age * 3, argb(alpha * pulse, LEAF));
        // back: moss and leaves growing over the shoulders
        for (int x = -2; x <= 2; x++) c.block(x % 2 == 0 ? MOSS : LEAVES, at.apply(new double[]{x * 0.7, 5.5, -1.0}, 1f), s * h * 0.9f, yaw, 0, 0);
        // pauldrons: stripped wood plates, moss on top
        for (int k = -1; k <= 1; k += 2) {
            c.block(PLATE, at.apply(new double[]{k * 2.15, 5.35, 0.05}, 1f), s * 1.05f, yaw, 0, 0);
            c.block(PLATE, at.apply(new double[]{k * 2.55, 4.85, 0.05}, 1f), s * 0.55f, yaw, 0, 0);
            c.block(MOSS, at.apply(new double[]{k * 2.1, 5.95, 0.0}, 1f), s * 0.6f, yaw, 0, 0);
        }
        // head: set low and forward between the shoulders
        Vec3 head = at.apply(new double[]{0, 5.85, 0.55}, 1f);
        c.block(BARK_D, head, s * 1.05f, yaw, 0, 0);
        for (int x = -1; x <= 1; x++) c.block(PLATE, at.apply(new double[]{x * 0.36, 6.3, 1.0}, 1f), s * 0.36f, yaw, 0, 0); // brow
        for (int x = -1; x <= 1; x += 2) c.block(BARK, at.apply(new double[]{x * 0.3, 5.42, 1.0}, 1f), s * 0.3f, yaw, 0, 0); // jaw tusks
        for (int k = -1; k <= 1; k += 2) c.voxel(Layer.GLOW, at.apply(new double[]{k * 0.26, 5.98, 1.1}, 1f), 0.1f * s, 0, argb(alpha, LEAF));
        for (int x = -1; x <= 1; x++) c.block(LEAVES, at.apply(new double[]{x * 0.4, 6.55, 0.35 - Math.abs(x) * 0.15}, 1f), s * 0.4f, yaw, 0, 0); // crown
        // arms: shoulder, elbow, fist. Angles are measured from straight up, toward the front.
        double rUp = Math.toRadians(-35 + lift * 155), rFore = rUp + Math.toRadians(20 + 15 * (1 - lift));
        double sway = Math.sin(c.age * 0.12) * 0.08;
        arm(c, at.apply(new double[]{2.3, 5.0, 0.1}, 1f), side.scale(1), fw, s, yaw, rUp, rFore);
        arm(c, at.apply(new double[]{-2.3, 5.0, 0.1}, 1f), side.scale(-1), fw, s, yaw, Math.toRadians(165) + sway, Math.toRadians(140) + sway);
    }

    private static void arm(FxCanvas c, Vec3 shoulder, Vec3 out, Vec3 fw, float s, float yaw, double up, double fore) {
        Vec3 d1 = new Vec3(0, Math.cos(up), 0).add(fw.scale(Math.sin(up))).add(out.scale(0.12));
        Vec3 elbow = shoulder.add(d1.scale(1.5 * s));
        float p1 = (float) Math.toDegrees(up);
        for (int i = 0; i < 2; i++) c.block(i == 0 ? BARK_D : BARK, shoulder.add(d1.scale((0.45 + i * 0.8) * s)), s * (0.8f - i * 0.05f), yaw, p1, 0);
        c.block(PLATE, elbow, s * 0.55f, yaw, p1, 0);
        Vec3 d2 = new Vec3(0, Math.cos(fore), 0).add(fw.scale(Math.sin(fore)));
        for (int i = 0; i < 2; i++) c.block(BARK, elbow.add(d2.scale((0.5 + i * 0.7) * s)), s * (0.75f + i * 0.08f), yaw, (float) Math.toDegrees(fore), 0);
        Vec3 fist = elbow.add(d2.scale(1.95 * s));
        c.block(BARK_D, fist, s * 1.2f, yaw, (float) Math.toDegrees(fore), 0);
        // knuckles: three half blocks on the striking face
        Vec3 face = fist.add(d2.scale(0.62 * s));
        Vec3 across = out.normalize();
        for (int k = -1; k <= 1; k++) c.block(PLATE, face.add(across.scale(k * 0.38 * s)), s * 0.32f, yaw, (float) Math.toDegrees(fore), 0);
        // a vine hanging from the forearm
        c.rod(Layer.INK, elbow.add(d2.scale(0.6 * s)), elbow.add(d2.scale(0.6 * s)).add(0, -0.9 * s, 0), 0.05f * s, argb(1f, 0x3A6A2A));
    }

    /** A burst of cubes thrown up from a point (a landing blow), two colours. */
    static void debris(FxCanvas c, int a, int b) { BeastFx.slam(c, a, b); }

    /** A flat square shadow on the ground growing to {@code r}, drawn as a grid of dark plates. */
    static void shadow(FxCanvas c, float r, float p, int col) {
        int n = 6;
        float half = r * ease(p);
        for (int x = -n; x <= n; x++) for (int z = -n; z <= n; z++) {
            Vec3 off = new Vec3(x * half / n, 0, z * half / n);
            c.voxel(Layer.INK, c.onGround(off, 0.04f), half / n * 0.55f, 0, argb(0.25f + 0.45f * p, col));
        }
    }

    public static void register() {
        // ---------------------------------------------------------------- Six Paths
        SpellKinds.register("universal_pull", (fx, c) -> {
            Vec3 d = fx.aimDir();
            float len = c.len(), p = c.life01();
            for (int i = 0; i < 18; i++) {
                float t = ((i / 18f) - c.age * 0.07f) % 1f;
                if (t < 0) t += 1f;
                c.voxel(Layer.GLOW, d.scale(t * len), 0.12f, i * 20, argb(0.75f * (1 - p) * t, i % 3 == 0 ? RIN_L : RIN));
            }
        });
        SpellKinds.register("asura_missile", (fx, c) -> {
            Vec3 d = fx.aimDir();
            c.rod(Layer.INK, d.scale(-0.3), d.scale(0.3), 0.12f, argb(1f, 0x8A8A9A));
            c.voxel(Layer.INK, d.scale(0.35), 0.1f, 45, argb(1f, 0xC8C8D8));
            for (int i = 1; i <= 4; i++) c.voxel(Layer.HOT, d.scale(-0.3 - i * 0.18), 0.09f - i * 0.015f, i * 40 + c.age * 20, argb(0.9f - i * 0.18f, i % 2 == 0 ? FIRE : FIRE_L));
        });
        // Preta: three by three translucent purple panels standing in front of you
        SpellKinds.register("preta_field", (fx, c) -> {
            Entity e = fx.follow();
            if (e == null) return;
            Vec3 f = e.getViewVector(1f).multiply(1, 0, 1).normalize(), side = perp(f);
            Vec3 center = f.scale(0.9).add(0, e.getBbHeight() * 0.55, 0);
            float pulse = 0.35f + 0.1f * (float) Math.sin(c.age * 0.3);
            for (int x = -1; x <= 1; x++) for (int y = -1; y <= 1; y++)
                c.voxel(Layer.GLOW, center.add(side.scale(x * 0.42)).add(0, y * 0.42, 0), 0.19f, 0, argb(pulse, (x + y) % 2 == 0 ? RIN : RIN_L));
        });
        // Naraka: a huge crowned head rising out of the ground behind you, red eyes, mouth open
        SpellKinds.register("naraka_king", (fx, c) -> {
            Vec3 f = fx.aimDir(), side = perp(f);
            float p = c.life01(), rise = ease(Math.min(1f, p * 2.5f)) * (p > 0.8f ? 1 - (p - 0.8f) * 5 : 1);
            float a = 0.9f;
            Vec3 base = new Vec3(0, -3 + rise * 3, 0);
            for (int y = 0; y < 5; y++) for (int x = -2; x <= 2; x++) c.voxel(Layer.INK, base.add(side.scale(x * 0.5)).add(0, y * 0.5, 0), 0.26f, 0, argb(a, y == 1 && Math.abs(x) < 2 ? 0x0A0610 : 0x2A1A3A));
            for (int k = -1; k <= 1; k += 2) c.voxel(Layer.HOT, base.add(side.scale(k * 0.5)).add(f.scale(0.28)).add(0, 1.6, 0), 0.12f, 0, argb(a, RED));
            for (int x = -2; x <= 2; x++) c.voxel(Layer.GLOW, base.add(side.scale(x * 0.5)).add(0, 2.6 + (x % 2 == 0 ? 0.25 : 0), 0), 0.14f, 45, argb(a, GOLD));
        });
        // ---------------------------------------------------------------- Eighth Gate, Night Guy
        SpellKinds.register("gate_steam_eight", (fx, c) -> {
            Entity e = fx.follow();
            float h = e == null ? 1.8f : e.getBbHeight();
            for (int i = 0; i < 30; i++) {
                float t = (c.age * 0.06f + c.h(i)) % 1f;
                double a = c.h(i + 40) * Math.PI * 2;
                Vec3 p = new Vec3(Math.cos(a) * 0.5, h * 0.1 + t * h * 1.7, Math.sin(a) * 0.5);
                c.voxel(Layer.GLOW, p, 0.1f + t * 0.22f, c.h(i) * 360 + c.age * 5, argb(0.65f * (1 - t) * Math.min(1f, t * 5), i % 3 == 0 ? RED_L : RED));
            }
        });
        // Night Guy: a dragon of red cubes kicked straight down the line, its head leading
        SpellKinds.register("night_guy", (fx, c) -> {
            Vec3 d = fx.aimDir(), side = perp(d);
            float p = c.life01(), reach = 24 * ease(Math.min(1f, p * 2f));
            for (int i = 0; i < 40; i++) {
                float t = i / 40f;
                if (t * 24 > reach) break;
                Vec3 at = d.scale(t * 24).add(side.scale(Math.sin(t * 9 + c.age * 0.5) * 0.6)).add(0, 1 + Math.cos(t * 7) * 0.4, 0);
                c.voxel(i % 4 == 0 ? Layer.HOT : Layer.GLOW, at, 0.35f * (1 - t * 0.5f), i * 25, argb(0.8f * (1 - p * 0.6f), i % 2 == 0 ? RED : RED_L));
            }
            Vec3 head = d.scale(reach).add(0, 1, 0);
            c.voxel(Layer.HOT, head, 0.7f, c.age * 8, argb(0.9f * (1 - p * 0.5f), RED_L));
            for (int k = -1; k <= 1; k += 2) c.rod(Layer.GLOW, head, head.add(side.scale(k * 0.6)).add(0, 0.8, 0).add(d.scale(-0.4)), 0.1f, argb(0.8f, WHITE));
        });
        // ---------------------------------------------------------------- Reaper
        SpellKinds.register("reaper", (fx, c) -> {
            Vec3 f = fx.aimDir(), side = perp(f);
            float p = c.life01(), a = Math.min(1f, p * 4f) * (1 - Math.max(0, p - 0.8f) * 5) * 0.75f;
            Vec3 base = f.scale(-1.2);
            for (int y = 0; y < 7; y++) for (int x = -1; x <= 1; x++) c.voxel(Layer.GLOW, base.add(side.scale(x * 0.4)).add(0, 0.5 + y * 0.42, 0), 0.22f, 0, argb(a * 0.6f, BONE));
            Vec3 head = base.add(0, 3.6, 0);
            c.voxel(Layer.GLOW, head, 0.4f, 0, argb(a, 0xD8D8EC));
            for (int k = -1; k <= 1; k += 2) {
                c.voxel(Layer.HOT, head.add(side.scale(k * 0.16)).add(f.scale(0.35)), 0.07f, 0, argb(a, RED));
                c.rod(Layer.GLOW, head.add(side.scale(k * 0.25)).add(0, 0.25, 0), head.add(side.scale(k * 0.5)).add(0, 0.8, 0), 0.07f, argb(a, BONE));
            }
            for (int i = 0; i < 7; i++) c.voxel(Layer.INK, base.add(side.scale(-0.7 + i * 0.23)).add(f.scale(0.3)).add(0, 2.6 - Math.abs(i - 3) * 0.08, 0), 0.07f, 45, argb(a, 0x5A3A8A));
            // the arm reaching forward through you
            Vec3 sh = base.add(side.scale(0.5)).add(0, 2.8, 0);
            c.rod(Layer.GLOW, sh, sh.add(f.scale(1.2 + 2.5 * ease(p))).add(0, -0.8, 0), 0.12f, argb(a, BONE));
        });
        // ---------------------------------------------------------------- Wood Golem, Thousand-Armed statue
        SpellKinds.register("wood_golem", (fx, c) -> {
            float p = c.life01();
            float rise = ease(Math.min(1f, p * 3f)), lift = p < 0.4f ? p / 0.4f * 0.3f : Math.min(1f, 0.3f + (p - 0.4f) * 3.5f);
            golem(c, new Vec3(0, -6 + rise * 6, 0), fx.aimDir(), 0.9f, lift, 0.9f);
        });
        SpellKinds.register("wood_golem_old", (fx, c) -> golemOld(c, ORIGIN, fx.aimDir(), 0.9f, 0.55f, 0.9f));
        SpellKinds.register("wood_golem_new", (fx, c) -> golem(c, ORIGIN, fx.aimDir(), 0.9f, 0.55f, 0.9f));
        SpellKinds.register("wood_golem_boss", (fx, c) -> {
            Entity e = fx.follow();
            if (e == null) return;
            float yaw = (float) Math.toRadians(e.getYRot());
            Vec3 fw = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
            float swing = (c.age % 90) / 90f;
            golem(c, fw.scale(-3), fw, 1.1f, swing > 0.7f ? 1f : swing / 0.7f * 0.35f, 0.9f);
        });
        SpellKinds.register("kannon", (fx, c) -> {
            Vec3 f = fx.aimDir(), side = perp(f);
            float p = c.life01(), rise = ease(Math.min(1f, p * 4f)) * (p > 0.9f ? 1 - (p - 0.9f) * 10 : 1);
            float yaw = yawOf(f);
            Vec3 base = new Vec3(0, -10 + rise * 10, 0);
            for (int y = 0; y < 9; y++) c.block(y > 6 ? LOG : LOG_D, base.add(0, y * 1.2 + 0.6, 0), 1.2f, yaw, 0, 0);
            for (int y = 0; y < 6; y++) for (int k = -1; k <= 1; k += 2) {
                int reach = 2 + (y % 2);
                for (int x = 1; x <= reach; x++) c.block(LOG, base.add(side.scale(k * (0.6 + x * 0.9))).add(0, 3 + y * 1.0, 0), 0.8f, yaw, 0, 0);
                c.block(LEAVES, base.add(side.scale(k * (0.6 + (reach + 1) * 0.9))).add(0, 3 + y * 1.0, 0), 0.7f, yaw, 0, 0);
            }
        });
        SpellKinds.register("kannon_palm", (fx, c) -> {
            float p = c.life01(), s = c.size();
            float drop = p < 0.5f ? (1 - p * 2) * 8 : 0;
            c.block(LOG, new Vec3(0, s * 0.5 + drop, 0), s, 0, 0, 0);
            for (int k = -2; k <= 2; k++) c.block(LOG, new Vec3(k * s * 0.22, s + drop + 0.3, 0), s * 0.2f, 0, 0, 0);
            if (p >= 0.5f) {
                float q = (p - 0.5f) * 2;
                for (int i = 0; i < 12; i++) {
                    Vec3 d = sphere(i, 24);
                    c.voxel(Layer.INK, new Vec3(d.x, Math.abs(d.y), d.z).scale(s * ease(q)), 0.15f * (1 - q), i * 30, argb(1 - q, 0x8A6A3A));
                }
            }
        });
        // ---------------------------------------------------------------- Ten-Tails raid
        SpellKinds.register("ten_rise", (fx, c) -> {
            float p = c.life01(), s = c.size();
            int n = 5;
            for (int x = -n; x <= n; x++) for (int z = -n; z <= n; z++) {
                if (Math.abs(x) + Math.abs(z) > n + 1) continue;
                float h = (n + 2 - Math.abs(x) - Math.abs(z)) * 0.6f * ease(Math.min(1f, p * 2)) * (1 - Math.max(0, p - 0.6f) * 2.5f);
                Vec3 off = new Vec3(x * s / n, 0, z * s / n);
                for (int y = 0; y < (int) h; y++) c.voxel(Layer.INK, c.onGround(off, y * 0.8f + 0.4f), s / n * 0.45f, 0, argb(0.85f, y % 2 == 0 ? TEN : TEN_L));
            }
        });
        SpellKinds.register("ten_crack", (fx, c) -> {
            Vec3 d = fx.aimDir();
            float p = c.life01(), len = c.len() * ease(Math.min(1f, p * 1.5f));
            for (int i = 0; i * 0.8f < len; i++) {
                Vec3 off = d.multiply(1, 0, 1).normalize().scale(i * 0.8);
                c.voxel(Layer.INK, c.onGround(off, 0.03f), 0.32f, i * 17, argb(0.75f, i % 2 == 0 ? 0x2A2430 : 0x4A3A5A));
            }
        });
        SpellKinds.register("ten_charge", (fx, c) -> {
            Entity e = fx.follow();
            if (e == null) return;
            float yaw = (float) Math.toRadians(e.getYRot()), p = c.life01();
            Vec3 fw = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
            Vec3 mouth = fw.scale(e.getBbWidth() * 0.55).add(0, e.getBbHeight() * 0.72, 0);
            c.voxel(Layer.INK, mouth, 0.4f + p * 1.6f, c.age * 6, argb(0.9f, 0x0A0610));
            c.voxel(Layer.GLOW, mouth, 0.6f + p * 2.0f, -c.age * 4, argb(0.35f, RIN));
            for (int k = 0; k < 4; k++) {
                Vec3 o = new Vec3(k < 2 ? (k == 0 ? 1 : -1) : 0, k >= 2 ? (k == 2 ? 1 : -1) : 0, 0).scale(2.5 * (1 - p));
                c.voxel(Layer.HOT, mouth.add(o), 0.25f, 45, argb(0.8f, k % 2 == 0 ? RIN_L : WHITE));
            }
        });
        SpellKinds.register("ten_bloom", (fx, c) -> {
            Entity e = fx.follow();
            if (e == null) return;
            Vec3 top = new Vec3(0, e.getBbHeight() + 0.5, 0);
            float open = 0.6f + 0.1f * (float) Math.sin(c.age * 0.08);
            for (int k = 0; k < 8; k++) {
                double a = k * Math.PI / 4;
                Vec3 dir = new Vec3(Math.cos(a), open, Math.sin(a)).normalize();
                for (int i = 1; i <= 4; i++) c.voxel(Layer.GLOW, top.add(dir.scale(i * 1.1)), 0.6f - i * 0.08f, k * 45, argb(0.75f, i == 4 ? 0xE8E0FF : 0xC8A0D8));
            }
            c.voxel(Layer.HOT, top.add(0, 0.6, 0), 1.0f, c.age * 2, argb(0.9f, EYE));
        });
        SpellKinds.register("ten_root", (fx, c) -> {
            float p = c.life01(), g = ease(Math.min(1f, p * 3f));
            for (int k = 0; k < 4; k++) {
                Vec3 base = new Vec3(k < 2 ? (k == 0 ? 1 : -1) : 0, -0.5, k >= 2 ? (k == 2 ? 1 : -1) : 0).scale(1.1);
                c.rod(Layer.INK, base, base.scale(0.3).add(0, 0.4 + g * 1.3, 0), 0.13f, argb(1 - p * 0.6f, 0x4A3A28));
            }
            c.voxel(Layer.GLOW, new Vec3(0, 1, 0), 0.3f * (1 - p), c.age * 9, argb(0.7f * (1 - p), RIN));
        });
        SpellKinds.register("ten_slam", (fx, c) -> debris(c, TEN, TEN_L));
        SpellKinds.register("ten_collapse", (fx, c) -> debris(c, TEN, 0x2A2430));
        SpellKinds.register("ten_burst", (fx, c) -> debris(c, RIN, WHITE));
        SpellKinds.register("ten_fall", (fx, c) -> {
            debris(c, TEN, TEN_L);
            float p = c.life01();
            for (int i = 0; i < 10; i++) c.voxel(Layer.GLOW, new Vec3(0, i * c.size() * 0.15 * ease(p), 0), c.size() * 0.12f * (1 - p), i * 20, argb(0.7f * (1 - p), i % 2 == 0 ? RIN : WHITE));
        });
        SpellKinds.register("spore_split", (fx, c) -> debris(c, 0xE8ECE4, 0x4A8A3A));
        // ---------------------------------------------------------------- Old Ghost
        SpellKinds.register("golem_fist_mark", (fx, c) -> shadow(c, c.size(), c.life01(), 0x3A2A14));
        SpellKinds.register("golem_fist", (fx, c) -> {
            float p = c.life01(), s = c.size();
            float drop = p < 0.25f ? (1 - p * 4) * 10 : 0;
            c.block(LOG, new Vec3(0, s * 0.4 + drop, 0), s * 0.8f, 0, 0, 0);
            if (p > 0.25f) debris(c, 0x8A6A3A, 0xC8A066);
        });
        SpellKinds.register("meteor_fall", (fx, c) -> {
            float p = c.life01(), s = c.size();
            shadow(c, s, p, 0x3A0A0A);
            float h = (1 - p) * 40;
            if (p > 0.35f) {
                Vec3 at = new Vec3(0, h + s * 0.4, 0);
                for (int x = -1; x <= 1; x++) for (int y = -1; y <= 1; y++) for (int z = -1; z <= 1; z++)
                    c.block((x + y + z) % 2 == 0 ? BLACK : MAGMA, at.add(x * s * 0.3, y * s * 0.3, z * s * 0.3), s * 0.3f, 0, 0, 0);
                for (int i = 1; i <= 6; i++) c.voxel(Layer.HOT, at.add(0, i * s * 0.35, 0), s * 0.25f * (1 - i / 7f), i * 30 + c.age * 9, argb(0.8f - i * 0.1f, i % 2 == 0 ? FIRE : FIRE_L));
            }
        });
        SpellKinds.register("meteor_impact", (fx, c) -> {
            debris(c, FIRE, FIRE_L);
            float p = c.life01(), s = c.size();
            for (int i = 0; i < 8; i++) {
                Vec3 d = sphere(i, 16);
                c.block(BLACK, new Vec3(d.x, Math.abs(d.y) + 0.3, d.z).scale(s * 0.6 * ease(p)).add(0, -p * p * 2, 0), 0.5f * (1 - p * 0.6f), i * 40, i * 30, 0);
            }
        });
        SpellKinds.register("susanoo_cut", (fx, c) -> {
            Vec3 d = fx.aimDir(), side = perp(d);
            float p = c.life01(), r = c.size();
            for (int i = 0; i < 14; i++) {
                float t = i / 13f;
                if (t > p * 1.6f) break;
                double a = Math.toRadians(-60 + t * 120);
                Vec3 at = d.scale(Math.cos(a) * r * 0.8).add(side.scale(Math.sin(a) * r * 0.8));
                c.voxel(Layer.GLOW, at, 0.3f, i * 25, argb(0.7f * (1 - p), i % 2 == 0 ? SUS : SUS_L));
            }
        });
        SpellKinds.register("seeker_orb", (fx, c) -> {
            Vec3 d = fx.aimDir();
            float p = c.life01(), len = c.size();
            Vec3 head = d.scale(len * ease(Math.min(1f, p * 2)));
            c.voxel(Layer.INK, head, 0.3f, c.age * 10, argb(1f, 0x0A0610));
            for (int i = 1; i <= 5; i++) c.voxel(Layer.INK, head.subtract(d.scale(i * 0.4)), 0.2f - i * 0.03f, i * 30, argb(0.7f - i * 0.12f, 0x2A2A3A));
        });
        SpellKinds.register("six_paths_orbs", (fx, c) -> {
            Entity e = fx.follow();
            if (e == null) return;
            float yaw = (float) Math.toRadians(e.getYRot());
            Vec3 back = new Vec3(Math.sin(yaw), 0, -Math.cos(yaw)), side = new Vec3(Math.cos(yaw), 0, Math.sin(yaw));
            for (int i = 0; i < 9; i++) {
                double x = (i - 4) * 0.32;
                Vec3 at = back.scale(0.55).add(side.scale(x)).add(0, e.getBbHeight() * 0.9 - (x * x) * 0.5 + Math.sin(c.age * 0.1 + i) * 0.05, 0);
                c.voxel(Layer.INK, at, 0.13f, c.age * 3 + i * 40, argb(1f, 0x0A0610));
            }
        });
        // ---------------------------------------------------------------- war systems and items
        SpellKinds.register("pure_return", (fx, c) -> {
            Entity e = fx.follow();
            float h = e == null ? 1.8f : e.getBbHeight(), p = c.life01();
            for (int i = 0; i < 12; i++) {
                float t = (i / 12f + c.age * 0.04f) % 1f;
                c.voxel(Layer.GLOW, new Vec3(0, t * h * 2.2, 0), 0.25f + 0.1f * (1 - t), i * 30, argb(0.6f * (1 - p) * (1 - t), i % 2 == 0 ? WHITE : GOLD));
            }
        });
        SpellKinds.register("seal_mark", (fx, c) -> {
            Entity e = fx.follow();
            if (e == null) return;
            Vec3 at = new Vec3(0, e.getBbHeight() + 0.45, 0);
            float a = 0.9f * (1 - c.life01() * 0.5f);
            c.voxel(Layer.GLOW, at, 0.22f, 0, argb(a, PAPER));
            c.rod(Layer.INK, at.add(-0.15, 0, 0), at.add(0.15, 0, 0), 0.03f, argb(a, INK));
            c.rod(Layer.INK, at.add(0, -0.15, 0), at.add(0, 0.15, 0), 0.03f, argb(a, INK));
        });
        SpellKinds.register("seal_bind", (fx, c) -> {
            float p = c.life01(), s = c.size();
            float w = 0.45f * s * (1 - p * 0.4f);
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
                if (x == 0 && z == 0) continue;
                for (int y = 0; y < 5; y++)
                    c.voxel(Layer.GLOW, new Vec3(x * w, -0.9 + y * 0.45, z * w), 0.12f, 0, argb(0.9f * (1 - p), y % 2 == 0 ? PAPER : RED));
            }
        });
        SpellKinds.register("ash_reform", (fx, c) -> {
            float p = c.life01(), s = c.size();
            for (int i = 0; i < 24; i++) c.voxel(Layer.INK, sphere(i, 24).scale(s * 1.6 * (1 - ease(p))), 0.09f, i * 15 + c.age * 6, argb(0.8f * (1 - p * 0.5f), i % 3 == 0 ? BONE : ASH));
        });
        SpellKinds.register("chakra_rod", (fx, c) -> {
            Vec3 d = fx.aimDir();
            float p = c.life01(), len = c.len(), reach = len * ease(Math.min(1f, p * 3f));
            c.rod(Layer.INK, d.scale(Math.max(0, reach - 1.6)), d.scale(reach), 0.06f, argb(1f, ROD));
            c.voxel(Layer.GLOW, d.scale(reach), 0.07f, 45, argb(0.9f, RIN));
        });
        SpellKinds.register("rod_pinned", (fx, c) -> {
            Entity e = fx.follow();
            if (e == null) return;
            float h = e.getBbHeight(), a = 1 - Math.max(0, c.life01() - 0.85f) * 6;
            c.rod(Layer.INK, new Vec3(-0.6, h * 0.9, -0.3), new Vec3(0.1, h * 0.45, 0.05), 0.05f, argb(a, ROD));
            c.rod(Layer.INK, new Vec3(0.5, h * 0.8, 0.5), new Vec3(-0.05, h * 0.4, 0), 0.05f, argb(a, ROD));
        });
        SpellKinds.register("seed_bloom", (fx, c) -> {
            float p = c.life01();
            for (int y = 0; y < 8; y++) {
                if (y > p * 12) break;
                c.voxel(Layer.GLOW, new Vec3(0, y * 0.3, 0), 0.08f, 0, argb(0.8f * (1 - p), 0x4B7546));
                if (y > 3) for (int k = -1; k <= 1; k += 2) c.voxel(Layer.GLOW, new Vec3(k * (y - 3) * 0.12, y * 0.3, 0), 0.07f, 45, argb(0.8f * (1 - p), RIN));
            }
        });
        SpellKinds.register("fan_gale", (fx, c) -> {
            Vec3 d = fx.aimDir(), side = perp(d);
            float p = c.life01(), front = c.size() * ease(p);
            for (int x = -2; x <= 2; x++) for (int y = 0; y < 3; y++) {
                Vec3 at = d.scale(front).add(side.scale(x * 0.6)).add(0, y * 0.6, 0);
                c.voxel((x + y) % 2 == 0 ? Layer.HOT : Layer.GLOW, at, 0.28f, x * 30 + y * 50 + c.age * 7, argb(0.85f * (1 - p), (x + y) % 2 == 0 ? FIRE_L : FIRE));
            }
        });
        SpellKinds.register("rinnegan_wake", (fx, c) -> {
            Entity e = fx.follow();
            if (e == null) return;
            float p = c.life01();
            Vec3 f = e.getViewVector(1f), side = perp(f.multiply(1, 0, 1).normalize());
            Vec3 face = f.scale(0.6).add(0, e.getEyeHeight(), 0);
            for (int k = 1; k <= 3; k++) {
                float r = k * 0.25f * (0.5f + ease(Math.min(1f, p * 2)));
                for (int i = -k; i <= k; i++) {
                    c.voxel(Layer.GLOW, face.add(side.scale(i * 0.25)).add(0, r, 0), 0.06f, 0, argb(0.8f * (1 - p), RIN));
                    c.voxel(Layer.GLOW, face.add(side.scale(i * 0.25)).add(0, -r, 0), 0.06f, 0, argb(0.8f * (1 - p), RIN));
                    c.voxel(Layer.GLOW, face.add(side.scale(r * 4)).add(0, i * 0.25, 0), 0.06f, 0, argb(0.8f * (1 - p), RIN_D));
                    c.voxel(Layer.GLOW, face.add(side.scale(-r * 4)).add(0, i * 0.25, 0), 0.06f, 0, argb(0.8f * (1 - p), RIN_D));
                }
            }
        });
    }
}
