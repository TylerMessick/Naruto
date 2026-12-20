package com.tylermessick.shinobipath.client.voxel;

import com.tylermessick.shinobipath.client.voxel.VoxelModel.Part;
import net.minecraft.util.Mth;

/** The six 0.6 tailed beasts as blocky voxel bodies. All designs are our own. */
public final class Models06 {
    private Models06() {}

    static float attack(VoxelRenderer.State s) { return Models.attack(s); }

    /** A chain of shrinking cube segments, a tail or tentacle. Parts are named prefix_0..n-1. */
    static void tail(Part from, String prefix, float x, float y, float z, float pitch, float yaw, int segs, float w0, float len, int a, int b) {
        Part prev = from.child(prefix + "_0", x, y, z);
        prev.rest(pitch, yaw, 0).box(-w0 / 2, -w0 / 2, -len, w0, w0, len, a);
        for (int k = 1; k < segs; k++) {
            Part seg = prev.child(prefix + "_" + k, 0, 0, -len + 0.5f);
            float w = w0 * (1 - k * 0.7f / segs);
            seg.rest(-10, 0, 0).box(-w / 2, -w / 2, -len, w, w, len, k % 2 == 0 ? a : b);
            prev = seg;
        }
    }

    static void sway(VoxelModel m, String prefix, int tails, int segs, float age, float amp) {
        for (int t = 0; t < tails; t++) for (int k = 0; k < segs; k++) {
            Part p = m.get(prefix + t + "_" + k);
            if (p == null) continue;
            p.ry = Mth.sin(age * 0.08f - k * 0.6f + t * 1.3f) * amp;
            p.rx = Mth.sin(age * 0.05f - k * 0.5f + t) * amp * 0.6f;
        }
    }

    static void quadLegs(VoxelModel m, VoxelRenderer.State s, float amp) {
        float sw = Mth.sin(s.walk() * 0.5f) * s.walkSpeed();
        m.get("fl").rx = sw * amp; m.get("br").rx = sw * amp;
        m.get("fr").rx = -sw * amp; m.get("bl").rx = -sw * amp;
    }

    // ------------------------------------------------------------- Two-Tails: a cat of blue flame

    public static VoxelModel matatabi() {
        VoxelModel m = new VoxelModel();
        int body = 0x1A2A6A, flame = 0x3A8AF0, pale = 0xA0E0FF, eye0 = 0xF0E060, eye1 = 0x2AF0A0, dark = 0x0A0E2A;
        Part b = m.root.child("body", 0, 12, 0);
        b.box(-5, 0, -9, 10, 8, 18, body).box(-4, -0.5f, -7, 8, 2, 14, flame).box(-5.2f, 6.5f, -9.2f, 10.4f, 1, 18.4f, flame);
        for (int i = 0; i < 4; i++) b.box(-1.5f, 8, -7 + i * 4.5f, 3, 2 + (i % 2) * 1.5f, 2.5f, i % 2 == 0 ? flame : pale);
        Part head = b.child("head", 0, 5, 9);
        head.box(-5, 0, -2, 10, 8, 8, body).box(-3, 0.5f, 5.5f, 6, 3.5f, 3, flame).box(-1, 3, 8.4f, 2, 1, 0.3f, dark);
        head.box(-4, 4.5f, 5.9f, 3, 2, 0.4f, eye0).box(1, 4.5f, 5.9f, 3, 2, 0.4f, eye1);
        head.box(-3, 4.5f, 6.2f, 1, 2, 0.2f, dark).box(2, 4.5f, 6.2f, 1, 2, 0.2f, dark);
        for (int sx = -1; sx <= 1; sx += 2) {
            head.child(sx < 0 ? "ear_l" : "ear_r", sx * 3.5f, 8, 1).box(-1.5f, 0, -1.5f, 3, 6, 3, body).box(-1, 4, -1, 2, 4, 2, flame).box(-0.5f, 7, -0.5f, 1, 2, 1, pale);
            b.child(sx < 0 ? "fl" : "fr", sx * 3.5f, 1, 6).box(-1.5f, -13, -1.5f, 3, 13, 3, body).box(-2, -13, -1, 4, 2, 4, flame);
            b.child(sx < 0 ? "bl" : "br", sx * 3.5f, 1, -6).box(-2, -13, -2, 4, 13, 4, body).box(-2.5f, -13, -1, 5, 2, 4, flame);
        }
        tail(b, "t0", -1.5f, 7, -9, -40, -14, 5, 3.5f, 5, flame, pale);
        tail(b, "t1", 1.5f, 7, -9, -40, 14, 5, 3.5f, 5, flame, pale);
        return m;
    }

    public static VoxelModel.Anim<VoxelRenderer.State> matatabiAnim() {
        return (m, s) -> {
            quadLegs(m, s, 40);
            Part head = m.get("head");
            head.ry = Mth.clamp(s.yawHead(), -45, 45);
            head.rx = -attack(s) * 25;
            m.get("body").oy = Mth.sin(s.age() * 0.09f) * 0.6f;
            m.get("fl").rx -= attack(s) * 70;
            sway(m, "t", 2, 5, s.age(), 16);
        };
    }

    // ------------------------------------------------------------- Three-Tails: a coral-shelled turtle

    public static VoxelModel isobu() {
        VoxelModel m = new VoxelModel();
        int skin = 0x7A8A7A, shell = 0x5A6A5A, shellD = 0x3A4A40, coral = 0xF07A6A, bone = 0xE8E0D0, eye = 0xE02A2A;
        Part b = m.root.child("body", 0, 7, 0);
        b.box(-9, 0, -10, 18, 6, 20, shell).box(-8, 6, -9, 16, 4, 18, shell).box(-6, 10, -7, 12, 3, 14, shellD).box(-9.2f, 0, -10.2f, 18.4f, 1.2f, 20.4f, shellD);
        int[][] spikes = {{-5, -5}, {4, -6}, {0, 0}, {-6, 4}, {5, 5}, {0, 7}, {-2, -8}};
        for (int i = 0; i < spikes.length; i++) {
            int x = spikes[i][0], z = spikes[i][1];
            b.box(x - 1, 10 + (i % 2), z - 1, 2, 4 + i % 3, 2, i % 2 == 0 ? coral : bone).box(x - 0.6f, 14 + (i % 2) + i % 3, z - 0.6f, 1.2f, 2, 1.2f, bone);
        }
        Part head = b.child("head", 0, 3, 10);
        head.box(-4, -1, -1, 8, 6, 8, skin).box(-4.4f, 3, -1, 8.8f, 2.5f, 7, shell).box(-1.5f, 2.2f, 6.9f, 3, 2.4f, 0.5f, eye).box(-0.5f, 2.6f, 7.3f, 1, 1.6f, 0.2f, 0x200000);
        for (int k = -1; k <= 1; k += 2) head.box(k * 2.5f - 0.75f, 5.5f, 1, 1.5f, 4, 1.5f, bone);
        for (int sx = -1; sx <= 1; sx += 2) {
            b.child(sx < 0 ? "fl" : "fr", sx * 8, 1, 6).box(-2.5f, -8, -2.5f, 5, 8, 5, skin).box(-3, -8, -1, 6, 1.5f, 5, shellD);
            b.child(sx < 0 ? "bl" : "br", sx * 8, 1, -6).box(-2.5f, -8, -2.5f, 5, 8, 5, skin).box(-3, -8, -1, 6, 1.5f, 5, shellD);
        }
        for (int t = 0; t < 3; t++) tail(b, "t" + t, (t - 1) * 4, 3, -10, -15, (t - 1) * 22, 5, 3.5f, 4.5f, skin, shell);
        return m;
    }

    public static VoxelModel.Anim<VoxelRenderer.State> isobuAnim() {
        return (m, s) -> {
            quadLegs(m, s, 22);
            Part head = m.get("head");
            head.ry = Mth.clamp(s.yawHead(), -35, 35);
            head.oz = attack(s) * 3;
            head.rx = -attack(s) * 15;
            m.get("body").oy = Mth.sin(s.age() * 0.04f) * 0.4f;
            sway(m, "t", 3, 5, s.age(), 12);
        };
    }

    // ------------------------------------------------------------- Four-Tails: a red ape with magma-veined stone shoulders

    public static VoxelModel sonGoku() {
        VoxelModel m = new VoxelModel();
        int fur = 0xA02A1A, furL = 0xD0603A, stone = 0x5A4A42, magma = 0xFF8A1A, horn = 0xE8D8B8, face = 0xE0B08A, eye = 0xFFE040;
        Part hips = m.root.child("hips", 0, 11, 0);
        hips.box(-6, 0, -4, 12, 6, 8, fur);
        Part chest = hips.child("chest", 0, 6, 0);
        chest.rest(14, 0, 0).box(-8, 0, -5, 16, 11, 10, fur).box(-6, 1, 4.6f, 12, 8, 1, furL).box(-8.2f, 9, -5.2f, 16.4f, 1, 10.4f, magma);
        Part head = chest.child("head", 0, 11, 2);
        head.box(-4.5f, 0, -3.5f, 9, 8, 8, fur).box(-3.5f, 0.5f, 4.3f, 7, 5, 1, face).box(-3, 3.5f, 4.9f, 2, 1.2f, 0.3f, eye).box(1, 3.5f, 4.9f, 2, 1.2f, 0.3f, eye);
        head.box(-2, 0.8f, 5, 4, 1, 0.3f, 0x3A0A06).box(-1, 8, -1, 2, 4, 2, horn).box(-0.5f, 12, -0.5f, 1, 2, 1, horn);
        for (int sx = -1; sx <= 1; sx += 2) {
            Part arm = chest.child(sx < 0 ? "arm_l" : "arm_r", sx * 10, 9, 0);
            arm.box(-3, -2, -3.5f, 6, 5, 7, stone).box(-3.2f, 1.5f, -3.7f, 6.4f, 0.6f, 7.4f, magma);
            arm.box(-2.5f, -16, -2.5f, 5, 14, 5, fur).box(-3.5f, -20, -3, 7, 5, 6, stone).box(-3.7f, -18, -3.2f, 7.4f, 0.8f, 6.4f, magma);
            hips.child(sx < 0 ? "leg_l" : "leg_r", sx * 3.5f, 1, 0).box(-2.5f, -11, -2.5f, 5, 11, 5, fur).box(-3, -11, -1.5f, 6, 2, 5, stone);
        }
        for (int t = 0; t < 4; t++) tail(hips, "t" + t, (t - 1.5f) * 2.5f, 2, -4, -35, (t - 1.5f) * 16, 5, 3, 5, fur, furL);
        return m;
    }

    public static VoxelModel.Anim<VoxelRenderer.State> sonGokuAnim() {
        return (m, s) -> {
            float sw = Mth.sin(s.walk() * 0.45f) * s.walkSpeed(), atk = attack(s);
            m.get("leg_l").rx = sw * 30; m.get("leg_r").rx = -sw * 30;
            m.get("arm_l").rx = -sw * 30 - atk * 120;
            m.get("arm_r").rx = sw * 30 - atk * 120;
            m.get("hips").oy = Math.abs(sw) * 1.2f;
            Part head = m.get("head");
            head.ry = Mth.clamp(s.yawHead(), -40, 40);
            head.rx = -14 + atk * 10;
            sway(m, "t", 4, 5, s.age(), 14);
        };
    }

    // ------------------------------------------------------------- Five-Tails: a white horse-dolphin with steam horns

    public static VoxelModel kokuo() {
        VoxelModel m = new VoxelModel();
        int hide = 0xE8E8E0, shade = 0xB0B4B0, horn = 0xD8C8A0, mane = 0xC8E0E8, eye = 0x2A2A2A, red = 0xC03A3A;
        Part b = m.root.child("body", 0, 14, 0);
        b.box(-5, 0, -9, 10, 9, 18, hide).box(-4, -0.5f, -8, 8, 2, 16, shade);
        Part neck = b.child("neck", 0, 6, 8);
        neck.rest(-35, 0, 0).box(-3, 0, -2, 6, 10, 5, hide).box(-0.8f, 2, -2.6f, 1.6f, 8, 1, mane);
        Part head = neck.child("head", 0, 10, 0);
        head.rest(40, 0, 0).box(-3.5f, -1, -2, 7, 6, 7, hide).box(-2.5f, -1, 5, 5, 4, 6, hide).box(-2.6f, -1.2f, 10.4f, 5.2f, 1.6f, 0.6f, shade);
        head.box(-3.7f, 2.5f, 3, 1, 1.5f, 1.5f, eye).box(2.7f, 2.5f, 3, 1, 1.5f, 1.5f, eye).box(-3.6f, 1, 5, 0.3f, 1, 4, red).box(3.3f, 1, 5, 0.3f, 1, 4, red);
        for (int sx = -1; sx <= 1; sx += 2) {
            Part hn = head.child(sx < 0 ? "horn_l" : "horn_r", sx * 2.5f, 5, 1);
            hn.rest(-30, 0, sx * -20).box(-1, 0, -1, 2, 6, 2, horn);
            hn.child("tip", 0, 6, 0).rest(-30, 0, 0).box(-0.7f, 0, -0.7f, 1.4f, 4, 1.4f, horn);
            b.child(sx < 0 ? "fl" : "fr", sx * 3.5f, 1, 6).box(-1.5f, -15, -1.5f, 3, 15, 3, hide).box(-2, -15, -2, 4, 2.5f, 4, shade);
            b.child(sx < 0 ? "bl" : "br", sx * 3.5f, 1, -6).box(-1.7f, -15, -1.7f, 3.4f, 15, 3.4f, hide).box(-2, -15, -2, 4, 2.5f, 4, shade);
        }
        for (int t = 0; t < 5; t++) tail(b, "t" + t, (t - 2) * 1.8f, 7, -9, -30, (t - 2) * 13, 5, 2.6f, 5, hide, mane);
        return m;
    }

    public static VoxelModel.Anim<VoxelRenderer.State> kokuoAnim() {
        return (m, s) -> {
            quadLegs(m, s, 45);
            m.get("neck").rx = -35 + attack(s) * 30 + Mth.sin(s.age() * 0.06f) * 2;
            m.get("head").ry = Mth.clamp(s.yawHead(), -35, 35);
            m.get("body").oy = Math.abs(Mth.sin(s.walk() * 0.5f) * s.walkSpeed()) * 1.6f;
            sway(m, "t", 5, 5, s.age(), 14);
        };
    }

    // ------------------------------------------------------------- Six-Tails: a pale slug with eye stalks

    public static VoxelModel saiken() {
        VoxelModel m = new VoxelModel();
        int skin = 0xD8E8D0, belly = 0xF0F4E8, slime = 0xA8D878, red = 0xC84A3A, eye = 0x2A2A1A;
        Part b = m.root.child("body", 0, 0, 0);
        b.box(-6, 0, -12, 12, 6, 24, skin).box(-6.4f, 0, -12.4f, 12.8f, 1.5f, 24.8f, slime).box(-5, 6, -10, 10, 3, 20, skin).box(-3, 9, -7, 6, 2, 14, belly);
        for (int i = 0; i < 4; i++) b.box(-6.2f, 3, -8 + i * 5, 0.3f, 2, 2, red).box(5.9f, 3, -8 + i * 5, 0.3f, 2, 2, red);
        Part front = b.child("front", 0, 3, 12);
        front.box(-5, 0, -2, 10, 9, 6, skin).box(-3, 0, 3.8f, 6, 2.5f, 0.5f, 0x5A3A2A).box(-4, 5, 3.6f, 8, 1, 0.5f, red);
        for (int sx = -1; sx <= 1; sx += 2) {
            Part st = front.child(sx < 0 ? "stalk_l" : "stalk_r", sx * 2.5f, 9, 1);
            st.rest(-15, 0, sx * -18).box(-0.8f, 0, -0.8f, 1.6f, 6, 1.6f, skin).box(-1.5f, 6, -1.5f, 3, 3, 3, belly).box(-0.6f, 6.8f, 1.4f, 1.2f, 1.4f, 0.3f, eye);
            front.box(sx * 4 - 0.8f, 0, 3, 1.6f, 1, 3, slime);
        }
        for (int t = 0; t < 6; t++) tail(b, "t" + t, (t - 2.5f) * 1.8f, 5, -12, -10, (t - 2.5f) * 14, 4, 3, 4.5f, skin, slime);
        return m;
    }

    public static VoxelModel.Anim<VoxelRenderer.State> saikenAnim() {
        return (m, s) -> {
            float sw = Mth.sin(s.walk() * 0.3f) * s.walkSpeed(), atk = attack(s);
            Part f = m.get("front");
            f.oz = sw * 1.5f + atk * 3;
            f.rx = -atk * 25;
            f.ry = Mth.clamp(s.yawHead(), -30, 30);
            m.get("body").scale = 1f + Mth.sin(s.walk() * 0.3f) * 0.03f * s.walkSpeed();
            m.get("stalk_l").rz = 18 + Mth.sin(s.age() * 0.11f) * 8;
            m.get("stalk_r").rz = -18 - Mth.sin(s.age() * 0.13f) * 8;
            sway(m, "t", 6, 4, s.age(), 18);
        };
    }

    // ------------------------------------------------------------- Seven-Tails: a horned beetle; its tails are wings

    public static VoxelModel chomei() {
        VoxelModel m = new VoxelModel();
        int shell = 0x3A8A3A, shellL = 0x7AC04A, dark = 0x1A3A1A, wing = 0x9AE0C0, horn = 0x2A4A2A, eye = 0xF0E070, leg = 0x2A3A2A;
        Part b = m.root.child("body", 0, 8, 0);
        b.box(-5, 0, -10, 10, 7, 18, shell).box(-5.2f, 4, -10.2f, 10.4f, 3.2f, 18.4f, shellL).box(-0.3f, 7, -10, 0.6f, 0.4f, 18, dark).box(-4, -1, -8, 8, 2, 14, dark);
        Part head = b.child("head", 0, 2, 8);
        head.box(-3.5f, -1, -1, 7, 6, 6, shell).box(-3, 2, 4.8f, 2, 1.5f, 0.4f, eye).box(1, 2, 4.8f, 2, 1.5f, 0.4f, eye);
        Part hn = head.child("horn", 0, 5, 3);
        hn.rest(-40, 0, 0).box(-1, 0, -1, 2, 7, 2, horn);
        hn.child("tip", 0, 7, 0).rest(-35, 0, 0).box(-0.7f, 0, -0.7f, 1.4f, 3, 1.4f, horn).box(-2, 2.5f, -0.5f, 4, 0.8f, 1, horn);
        for (int sx = -1; sx <= 1; sx += 2)
            for (int k = 0; k < 3; k++)
                b.child("leg" + (sx < 0 ? "l" : "r") + k, sx * 5, 1, 5 - k * 6).rest(0, 0, sx * 40).box(-0.8f, -9, -0.8f, 1.6f, 9, 1.6f, leg);
        for (int w = 0; w < 6; w++) {
            int sx = w % 2 == 0 ? -1 : 1, row = w / 2;
            Part wp = b.child("wing" + w, sx * 3, 7, 4 - row * 5);
            wp.rest(0, sx * (20 + row * 25), sx * 15).box(sx < 0 ? -14 : 0, 0, -2.5f, 14, 0.5f, 5, wing).box(sx < 0 ? -14 : 0, 0.2f, -0.3f, 14, 0.3f, 0.6f, shell);
        }
        tail(b, "t0", 0, 3, -10, -5, 0, 5, 2.8f, 4, shell, shellL);
        return m;
    }

    public static VoxelModel.Anim<VoxelRenderer.State> chomeiAnim() {
        return (m, s) -> {
            float flap = Mth.sin(s.age() * 1.6f);
            for (int w = 0; w < 6; w++) m.get("wing" + w).rz = (w % 2 == 0 ? -1 : 1) * (15 + flap * 30);
            for (int k = 0; k < 3; k++) {
                float q = Mth.sin(s.age() * 0.3f + k) * 8;
                m.get("legl" + k).rx = q; m.get("legr" + k).rx = -q;
            }
            m.get("head").ry = Mth.clamp(s.yawHead(), -40, 40);
            m.get("head").rx = -attack(s) * 30;
            m.get("body").oy = Mth.sin(s.age() * 0.12f) * 1.2f;
            sway(m, "t", 1, 5, s.age(), 8);
        };
    }

    // ------------------------------------------------------------- Ten-Tails: a hulking grey-violet titan with one ringed eye

    public static VoxelModel tenTails() {
        VoxelModel m = new VoxelModel();
        int hide = 0x5A4A6A, dark = 0x3A2E48, light = 0x8A7AA0, eye = 0xC02A2A, ring = 0x200808, horn = 0x9A8AB0;
        Part hips = m.root.child("hips", 0, 12, 0);
        hips.box(-9, 0, -7, 18, 9, 14, hide);
        Part chest = hips.child("chest", 0, 9, 0);
        chest.rest(18, 0, 0).box(-12, 0, -8, 24, 14, 16, hide).box(-10, 2, 7.6f, 20, 10, 1, dark);
        for (int i = 0; i < 4; i++) chest.box(-11 + i * 6, 13, -6, 4, 3 + i % 2, 4, light);
        Part head = chest.child("head", 0, 14, 4);
        head.box(-6, 0, -4, 12, 10, 10, hide).box(-3, 3, 5.6f, 6, 5, 0.8f, eye).box(-1.5f, 4.5f, 6.2f, 3, 2, 0.3f, ring);
        head.box(-3.3f, 2.7f, 6.1f, 6.6f, 0.4f, 0.2f, ring).box(-3.3f, 7.9f, 6.1f, 6.6f, 0.4f, 0.2f, ring);
        head.box(-4, -2, 4, 8, 3, 3, dark);
        for (int k = 0; k < 5; k++) head.box(-6 + k * 3, 10, -2 + (k % 2), 2, 4 + (k % 3) * 2, 2, horn);
        for (int sx = -1; sx <= 1; sx += 2) {
            Part arm = chest.child(sx < 0 ? "arm_l" : "arm_r", sx * 14, 11, 0);
            arm.box(-4, -20, -4, 8, 20, 8, hide).box(-4.5f, -24, -3, 9, 5, 8, dark);
            hips.child(sx < 0 ? "leg_l" : "leg_r", sx * 5, 1, 0).box(-3.5f, -13, -3.5f, 7, 13, 7, hide).box(-4, -13, -2, 8, 2, 7, dark);
        }
        for (int t = 0; t < 10; t++) tail(hips, "t" + t, (t - 4.5f) * 1.6f, 4, -7, -25, (t - 4.5f) * 11, 5, 3.6f, 6, t % 2 == 0 ? hide : dark, light);
        return m;
    }

    public static VoxelModel.Anim<VoxelRenderer.State> tenTailsAnim() {
        return (m, s) -> {
            float sw = Mth.sin(s.walk() * 0.35f) * s.walkSpeed(), atk = attack(s);
            m.get("leg_l").rx = sw * 25; m.get("leg_r").rx = -sw * 25;
            m.get("arm_l").rx = -sw * 20 - atk * 100;
            m.get("arm_r").rx = sw * 20 - atk * 60;
            Part head = m.get("head");
            head.ry = Mth.clamp(s.yawHead(), -35, 35);
            head.rx = -18 + Mth.sin(s.age() * 0.04f) * 3;
            m.get("hips").oy = Math.abs(sw) * 1.5f;
            sway(m, "t", 10, 5, s.age(), 12);
        };
    }
}
