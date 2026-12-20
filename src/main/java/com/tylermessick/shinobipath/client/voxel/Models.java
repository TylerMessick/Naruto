package com.tylermessick.shinobipath.client.voxel;

import com.tylermessick.shinobipath.client.voxel.VoxelModel.Part;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/** The blocky summons and beasts, built part by part, with their animations. All designs are our own. */
public final class Models {
    private Models() {}

    static float attack(VoxelRenderer.State s) {
        return s.e() instanceof LivingEntity le ? le.getAttackAnim(s.pt()) : 0f;
    }

    // ------------------------------------------------------------- toad

    public static VoxelModel toad(boolean giant) {
        VoxelModel m = new VoxelModel();
        int skin = giant ? 0xB2492C : 0xC07A34, belly = giant ? 0xE8B47A : 0xE6C27C, spot = giant ? 0x7A2A1A : 0x7A4A1E;
        Part body = m.root.child("body", 0, 4, 0);
        body.box(-7, 0, -7, 14, 8, 14, skin).box(-6, -1, -2, 12, 2, 8, belly);
        body.box(-4, 8, -4, 3, 1, 3, spot).box(2, 8, -1, 3, 1, 3, spot).box(-2, 8, -6, 3, 1, 2, spot);
        if (giant) {
            // a short sleeveless coat with a sash, and a scroll strapped across the back
            body.box(-7.5f, 1, -7.5f, 15, 6, 15, 0x2E4A7A).box(-7.6f, 3, -7.6f, 15.2f, 1.2f, 15.2f, 0xD8C08A);
            body.child("scroll", 0, 9, -3).rest(0, 0, 70).box(-1.5f, -7, -1.5f, 3, 14, 3, 0xE8E0C8).box(-1.8f, -7.5f, -1.8f, 3.6f, 1.2f, 3.6f, 0x8A2A2A);
        }
        Part head = body.child("head", 0, 5, 5);
        head.box(-7, 0, -2, 14, 6, 9, skin).box(-6, -1, 1, 12, 1, 6, belly);
        head.box(-6.5f, 1.5f, 6.9f, 13, 0.6f, 0.4f, 0x3A1A10);
        for (int sx = -1; sx <= 1; sx += 2) {
            Part eye = head.child(sx < 0 ? "eye_l" : "eye_r", sx * 4.5f, 6, 2);
            eye.box(-2, 0, -2, 4, 3, 4, skin).box(-1.5f, 1, 1.6f, 3, 2, 0.6f, 0xF2E6A0).box(-0.5f, 1.2f, 2.1f, 1, 1.6f, 0.2f, 0x101010);
        }
        for (int sx = -1; sx <= 1; sx += 2) {
            body.child(sx < 0 ? "fl" : "fr", sx * 5, 1, 5).box(-1.5f, -5, -1.5f, 3, 5, 3, skin).box(-2, -5, -1, 4, 1, 4, belly);
            body.child(sx < 0 ? "bl" : "br", sx * 6, 2, -4).box(-2.5f, -6, -4, 5, 6, 8, skin).box(-3, -6, 2, 6, 1, 4, belly);
        }
        return m;
    }

    public static VoxelModel.Anim<VoxelRenderer.State> toadAnim() {
        return (m, s) -> {
            float hop = Math.abs(Mth.sin(s.walk() * 0.5f)) * s.walkSpeed();
            boolean air = s.e() instanceof LivingEntity le && !le.onGround();
            Part body = m.get("body");
            body.oy = hop * 5 + (air ? 2 : 0);
            body.rx = air ? -15 : -hop * 10;
            m.get("bl").rx = air ? 60 : hop * 50;
            m.get("br").rx = air ? 60 : hop * 50;
            m.get("fl").rx = air ? -40 : -hop * 30;
            m.get("fr").rx = air ? -40 : -hop * 30;
            Part head = m.get("head");
            head.ry = Mth.clamp(s.yawHead(), -30, 30);
            head.rx = -attack(s) * 25 + Mth.sin(s.age() * 0.1f) * 1.5f;
            float blink = (s.age() % 70) < 3 ? 0.1f : 1f;
            m.get("eye_l").scale = blink < 1 ? 0.9f : 1f;
        };
    }

    // ------------------------------------------------------------- snake

    public static final int SNAKE_SEGS = 12;

    public static VoxelModel snake(boolean giant) {
        VoxelModel m = new VoxelModel();
        int top = giant ? 0x4A3A6A : 0x5A4A7A, belly = 0xD8CCE0, band = giant ? 0x2A1E40 : 0x30264A;
        Part prev = m.root.child("head", 0, 2.5f, 6);
        prev.box(-3, -2, -1, 6, 4, 7, top).box(-2.5f, -2.4f, 0, 5, 1, 5, belly);
        prev.box(-3.2f, 0.5f, 3, 1.2f, 1.2f, 1.2f, 0xE0C030).box(2, 0.5f, 3, 1.2f, 1.2f, 1.2f, 0xE0C030);
        Part jaw = prev.child("jaw", 0, -2, 0);
        jaw.box(-2.5f, -1.5f, 0, 5, 1.5f, 6, belly).box(-2, -0.3f, 4.5f, 1, 1.2f, 1, 0xFFFFFF).box(1, -0.3f, 4.5f, 1, 1.2f, 1, 0xFFFFFF);
        prev.child("tongue", 0, -1, 6).box(-0.5f, -0.2f, 0, 1, 0.4f, 3, 0xC02A3A);
        for (int i = 0; i < SNAKE_SEGS; i++) {
            float w = 5.5f - i * 0.32f;
            Part seg = m.root.child("s" + i, 0, 2.5f, -i * 4.2f);
            seg.box(-w / 2, -w * 0.4f, -2.4f, w, w * 0.8f, 4.8f, i % 3 == 1 ? band : top).box(-w / 2 + 0.4f, -w * 0.45f, -2.2f, w - 0.8f, 0.8f, 4.4f, belly);
        }
        return m;
    }

    public static VoxelModel.Anim<VoxelRenderer.State> snakeAnim() {
        return (m, s) -> {
            float sp = 0.25f + s.walkSpeed();
            for (int i = 0; i < SNAKE_SEGS; i++) {
                Part p = m.get("s" + i);
                float ph = s.age() * 0.25f * sp - i * 0.7f;
                p.ox = Mth.sin(ph) * (1.5f + i * 0.35f) * sp;
                p.ry = Mth.cos(ph) * 18 * sp;
            }
            Part head = m.get("head");
            float strike = attack(s);
            head.oz = strike * 4;
            head.oy = 1 + strike * 1.5f;
            head.ry = Mth.clamp(s.yawHead(), -35, 35);
            m.get("jaw").rx = strike * 35 + (Mth.sin(s.age() * 0.07f) > 0.95f ? 15 : 0);
            m.get("tongue").hidden = ((int) s.age() / 10) % 4 != 0;
        };
    }

    // ------------------------------------------------------------- Shukaku

    public static VoxelModel shukaku() {
        VoxelModel m = new VoxelModel();
        int sand = 0xC9A66A, light = 0xE2C792, dark = 0x8A6A3A, mark = 0x2C3868, eye = 0xF0D040;
        Part hips = m.root.child("hips", 0, 6, 0);
        hips.box(-8, 0, -6, 16, 9, 12, sand).box(-6.5f, 1, 5.6f, 13, 7, 1, light);
        hips.box(-8.2f, 3, -6.2f, 16.4f, 1, 12.4f, mark);
        Part chest = hips.child("chest", 0, 9, 0);
        chest.box(-7, 0, -5, 14, 8, 10, sand).box(-5.5f, 0.5f, 4.6f, 11, 7, 1, light);
        chest.box(-7.2f, 5, -5.2f, 14.4f, 1, 10.4f, mark).box(-1, 1, 4.8f, 2, 6, 0.6f, mark);
        Part head = chest.child("head", 0, 8, 0);
        head.box(-6, 0, -5, 12, 8, 10, sand).box(-3.5f, 0.5f, 5, 7, 3.5f, 2.5f, light);
        head.box(-3, 0.3f, 7.3f, 6, 1.2f, 0.4f, dark);
        head.box(-6.2f, 5.5f, -5.2f, 12.4f, 1, 10.4f, mark).box(-6.2f, 2, 4.9f, 2.5f, 1, 0.4f, mark).box(3.7f, 2, 4.9f, 2.5f, 1, 0.4f, mark);
        for (int sx = -1; sx <= 1; sx += 2) {
            head.box(sx < 0 ? -5 : 2, 3.5f, 4.8f, 3, 3, 0.5f, eye).box(sx < 0 ? -4 : 3, 4.2f, 5.1f, 1, 1.6f, 0.3f, 0x101010);
            head.child(sx < 0 ? "ear_l" : "ear_r", sx * 4.5f, 8, 0).box(-1.5f, 0, -1, 3, 4, 2, sand).box(-1, 0.5f, -1.1f, 2, 3, 0.4f, mark);
        }
        for (int sx = -1; sx <= 1; sx += 2) {
            Part arm = chest.child(sx < 0 ? "arm_l" : "arm_r", sx * 8.5f, 6, 0);
            arm.box(-2, -10, -2.5f, 4, 11, 5, sand).box(-2.2f, -4, -2.7f, 4.4f, 1, 5.4f, mark).box(-2.5f, -12, -1, 5, 2, 4, light);
            Part leg = hips.child(sx < 0 ? "leg_l" : "leg_r", sx * 4.5f, 1, 0);
            leg.box(-3, -7, -3, 6, 7, 6, sand).box(-3.5f, -7, -1, 7, 1.5f, 6, light);
        }
        // the great tail: segments swelling then tapering, curling up behind
        Part t = hips.child("tail0", 0, 4, -6);
        float[] w = {5, 7, 8.5f, 8, 6, 3.5f};
        Part prev = t;
        for (int i = 0; i < w.length; i++) {
            Part seg = i == 0 ? t : prev.child("tail" + i, 0, 0, -w[i - 1] * 0.8f);
            seg.box(-w[i] / 2, -w[i] / 2, -w[i] * 0.9f, w[i], w[i], w[i] * 0.9f, i % 2 == 0 ? sand : light);
            if (i == 2 || i == 4) seg.box(-w[i] / 2 - 0.2f, -w[i] / 2 - 0.2f, -w[i] * 0.5f, w[i] + 0.4f, w[i] + 0.4f, 1, mark);
            seg.rest(-16, 0, 0);
            prev = seg;
        }
        return m;
    }

    public static VoxelModel.Anim<VoxelRenderer.State> shukakuAnim() {
        return (m, s) -> {
            float sw = Mth.sin(s.walk() * 0.4f) * s.walkSpeed();
            m.get("leg_l").rx = sw * 30;
            m.get("leg_r").rx = -sw * 30;
            float atk = attack(s);
            m.get("arm_l").rx = -sw * 20 - atk * 120;
            m.get("arm_r").rx = sw * 20 - atk * 120;
            m.get("arm_l").rz = -6 + Mth.sin(s.age() * 0.06f) * 3;
            m.get("arm_r").rz = 6 - Mth.sin(s.age() * 0.06f) * 3;
            m.get("hips").oy = Math.abs(sw) * 1.2f;
            m.get("chest").rx = atk * 20 + Mth.sin(s.age() * 0.05f) * 2;
            Part head = m.get("head");
            head.ry = Mth.clamp(s.yawHead(), -40, 40);
            head.rz = Mth.sin(s.age() * 0.04f) * 3;
            for (int i = 1; i < 6; i++) m.get("tail" + i).ry = Mth.sin(s.age() * 0.08f - i * 0.5f) * 8;
            m.get("ear_l").rz = -8 + Mth.sin(s.age() * 0.2f) * 2;
            m.get("ear_r").rz = 8 - Mth.sin(s.age() * 0.2f) * 2;
        };
    }

    // ------------------------------------------------------------- battle puppet

    /** A wooden battle puppet (original): jointed limbs, a hooded head with a carved three-eyed face, blades for forearms. */
    public static VoxelModel puppet() {
        VoxelModel m = new VoxelModel();
        int wood = 0x8A5A32, woodL = 0xB07A44, cloth = 0x3A2A44, face = 0xD8C8A8, eyes = 0x7A1A1A, steel = 0xC8CFD9, joint = 0x2A1E14;
        Part hips = m.root.child("hips", 0, 14, 0);
        hips.box(-4, 0, -2.5f, 8, 3, 5, wood).box(-4.3f, 0.5f, -2.8f, 8.6f, 1.2f, 5.6f, cloth);
        Part chest = hips.child("chest", 0, 3, 0);
        chest.box(-5, 0, -3, 10, 9, 6, cloth).box(-3.5f, 1, 2.8f, 7, 6, 0.6f, woodL).box(-0.5f, 0, 3.2f, 1, 9, 0.3f, joint);
        Part head = chest.child("head", 0, 9, 0);
        head.box(-3.5f, 0, -3.5f, 7, 7, 7, wood).box(-4, 3, -4, 8, 5, 8, cloth);
        head.box(-3, 0.5f, 3.5f, 6, 5, 0.6f, face);
        head.box(-2.5f, 3, 4.1f, 1.2f, 1, 0.3f, eyes).box(1.3f, 3, 4.1f, 1.2f, 1, 0.3f, eyes).box(-0.5f, 4.4f, 4.1f, 1, 0.8f, 0.3f, eyes);
        head.box(-2, 1, 4.1f, 4, 0.4f, 0.3f, joint);
        for (int sx = -1; sx <= 1; sx += 2) {
            Part up = chest.child(sx < 0 ? "arm_l" : "arm_r", sx * 6, 8, 0);
            up.box(-1.5f, -6, -1.5f, 3, 6, 3, wood).box(-1.7f, -6.5f, -1.7f, 3.4f, 1, 3.4f, joint);
            Part lo = up.child(sx < 0 ? "fore_l" : "fore_r", 0, -6.5f, 0);
            lo.box(-1.2f, -5, -1.2f, 2.4f, 5, 2.4f, woodL).box(-0.3f, -11, -1.5f, 0.6f, 6, 3, steel);
            Part leg = hips.child(sx < 0 ? "leg_l" : "leg_r", sx * 2.3f, 0, 0);
            leg.box(-1.5f, -7, -1.5f, 3, 7, 3, wood).box(-1.7f, -7.5f, -1.7f, 3.4f, 1, 3.4f, joint);
            Part shin = leg.child(sx < 0 ? "shin_l" : "shin_r", 0, -7.5f, 0);
            shin.box(-1.3f, -6.5f, -1.3f, 2.6f, 6.5f, 2.6f, woodL).box(-1.5f, -6.5f, -1, 3, 1, 3.5f, wood);
        }
        // the scroll-box hump on its back where the puppeteer's threads attach
        chest.box(-3, 2, -4.5f, 6, 6, 2, wood).box(-3.2f, 4.5f, -4.7f, 6.4f, 0.8f, 2.4f, joint);
        return m;
    }

    public static VoxelModel.Anim<VoxelRenderer.State> puppetAnim() {
        return (m, s) -> {
            float sw = Mth.sin(s.walk() * 0.6f) * s.walkSpeed();
            float jerk = Mth.sin(s.age() * 0.7f) * Mth.sin(s.age() * 0.13f);
            m.get("leg_l").rx = sw * 40; m.get("leg_r").rx = -sw * 40;
            m.get("shin_l").rx = Math.max(0, -sw) * 30; m.get("shin_r").rx = Math.max(0, sw) * 30;
            float atk = attack(s);
            m.get("arm_l").rx = -sw * 30 - atk * 100 + jerk * 6;
            m.get("arm_r").rx = sw * 30 - atk * 140 - jerk * 6;
            m.get("fore_l").rx = -30 - atk * 40;
            m.get("fore_r").rx = -30 - atk * 40;
            m.get("hips").oy = Math.abs(sw) * 1.5f + 1.5f + Mth.sin(s.age() * 0.15f) * 0.8f;
            Part head = m.get("head");
            head.ry = Mth.clamp(s.yawHead(), -50, 50) + jerk * 10;
            head.rz = (s.age() % 50) < 4 ? 25 : jerk * 4;
            m.get("chest").rx = 6 + atk * 15;
        };
    }

    // ------------------------------------------------------------- Nine-Tails (original design: a great blocky fox)

    public static VoxelModel kurama() {
        VoxelModel m = new VoxelModel();
        int fur = 0xE0601A, light = 0xF09A3A, dark = 0x8A2A0A, mark = 0x2A0A06, eye = 0xF8E040;
        Part body = m.root.child("body", 0, 10, 0);
        body.box(-7, 0, -10, 14, 10, 20, fur).box(-6, -0.5f, -8, 12, 2, 16, light).box(-7.2f, 7, -10.2f, 14.4f, 1, 20.4f, dark);
        Part head = body.child("head", 0, 6, 10);
        head.box(-6, 0, -2, 12, 10, 10, fur).box(-3.5f, 0.5f, 7, 7, 5, 6, light).box(-1.5f, 4.5f, 12.6f, 3, 1.5f, 0.6f, mark);
        head.box(-3.4f, 0.4f, 12.9f, 6.8f, 0.6f, 0.3f, mark);
        for (int sx = -1; sx <= 1; sx += 2) {
            head.box(sx < 0 ? -5 : 2, 6, 7.9f, 3, 1.5f, 0.4f, eye).box(sx < 0 ? -4 : 3, 6, 8.2f, 1, 1.5f, 0.2f, mark);
            head.box(sx < 0 ? -6.2f : 3.2f, 4, 7.6f, 3, 0.8f, 0.4f, mark);
            head.child(sx < 0 ? "ear_l" : "ear_r", sx * 4, 10, 2).box(-2, 0, -1.5f, 4, 7, 3, fur).box(-1, 1, 1.4f, 2, 5, 0.4f, dark);
        }
        for (int sx = -1; sx <= 1; sx += 2) {
            body.child(sx < 0 ? "fl" : "fr", sx * 5, 1, 7).box(-2, -11, -2, 4, 11, 4, fur).box(-2.5f, -11, -1, 5, 2, 5, mark);
            body.child(sx < 0 ? "bl" : "br", sx * 5, 1, -7).box(-2.5f, -11, -2.5f, 5, 11, 5, fur).box(-3, -11, -1, 6, 2, 5, mark);
        }
        for (int t = 0; t < 9; t++) {
            Part prev = body.child("t" + t + "_0", (t - 4) * 1.4f, 8, -10);
            prev.rest(-30 - Math.abs(t - 4) * 4, (t - 4) * 12, 0).box(-2, -2, -6, 4, 4, 6, t % 2 == 0 ? fur : light);
            for (int k = 1; k < 4; k++) {
                Part seg = prev.child("t" + t + "_" + k, 0, 0, -5.5f);
                float w = 4 - k * 0.6f;
                seg.rest(-14, 0, 0).box(-w / 2, -w / 2, -6, w, w, 6, k == 3 ? light : fur);
                prev = seg;
            }
        }
        return m;
    }

    public static VoxelModel.Anim<VoxelRenderer.State> kuramaAnim() {
        return (m, s) -> {
            float sw = Mth.sin(s.walk() * 0.5f) * s.walkSpeed();
            m.get("fl").rx = sw * 35; m.get("br").rx = sw * 35;
            m.get("fr").rx = -sw * 35; m.get("bl").rx = -sw * 35;
            Part head = m.get("head");
            head.ry = Mth.clamp(s.yawHead(), -40, 40);
            head.rx = -attack(s) * 30 + Mth.sin(s.age() * 0.05f) * 2;
            m.get("body").oy = Math.abs(sw) * 1.5f;
            for (int t = 0; t < 9; t++) for (int k = 0; k < 4; k++) {
                Part p = m.get("t" + t + "_" + k);
                p.ry = Mth.sin(s.age() * 0.07f - k * 0.6f + t) * 10;
                p.rx = Mth.sin(s.age() * 0.05f - k * 0.5f + t * 0.7f) * 6;
            }
            m.get("ear_l").rz = -6 + Mth.sin(s.age() * 0.2f) * 3;
            m.get("ear_r").rz = 6 - Mth.sin(s.age() * 0.2f) * 3;
        };
    }

    // ------------------------------------------------------------- Eight-Tails (original design: horned ox head, octopus tails)

    public static VoxelModel gyuki() {
        VoxelModel m = new VoxelModel();
        int hide = 0x8A5A9A, light = 0xB08AC0, dark = 0x4A2A5A, horn = 0xE8DCC8, eye = 0xF0E0F0;
        Part hips = m.root.child("hips", 0, 10, 0);
        hips.box(-7, 0, -6, 14, 8, 12, hide).box(-6, 1, 5.6f, 12, 6, 1, light);
        Part chest = hips.child("chest", 0, 8, 0);
        chest.box(-9, 0, -6, 18, 10, 12, hide).box(-7, 1, 5.6f, 14, 8, 1, light).box(-9.2f, 7, -6.2f, 18.4f, 1, 12.4f, dark);
        Part head = chest.child("head", 0, 10, 2);
        head.box(-5, 0, -4, 10, 8, 9, hide).box(-4, 0, 4.5f, 8, 4, 3, light).box(-3, 1.5f, 7.4f, 1.5f, 1, 0.3f, dark).box(1.5f, 1.5f, 7.4f, 1.5f, 1, 0.3f, dark);
        for (int sx = -1; sx <= 1; sx += 2) {
            head.box(sx < 0 ? -4 : 1.5f, 5, 4.4f, 2.5f, 1.5f, 0.4f, eye);
            Part hn = head.child(sx < 0 ? "horn_l" : "horn_r", sx * 5, 6, 0);
            hn.rest(0, 0, sx * -40).box(-1.5f, 0, -1.5f, 3, 6, 3, horn);
            hn.child("tip", 0, 6, 0).rest(0, 0, sx * -40).box(-1, 0, -1, 2, 5, 2, horn);
            Part arm = chest.child(sx < 0 ? "arm_l" : "arm_r", sx * 11, 8, 0);
            arm.box(-2.5f, -14, -3, 5, 14, 6, hide).box(-3, -16, -2, 6, 3, 5, dark);
        }
        for (int t = 0; t < 8; t++) {
            double a = (t - 3.5) * 0.35;
            Part prev = hips.child("t" + t + "_0", (float) (Math.sin(a) * 6), 1, -5);
            prev.rest(-20, (float) Math.toDegrees(a) * 1.6f, 0).box(-2.5f, -2.5f, -6, 5, 5, 6, hide);
            for (int k = 1; k < 5; k++) {
                Part seg = prev.child("t" + t + "_" + k, 0, 0, -5.5f);
                float w = 5 - k * 0.8f;
                seg.rest(-8, 0, 0).box(-w / 2, -w / 2, -6, w, w, 6, k % 2 == 0 ? hide : light);
                seg.box(-w / 4, -w / 2 - 0.3f, -4, w / 2, 0.4f, 2, horn);
                prev = seg;
            }
        }
        return m;
    }

    public static VoxelModel.Anim<VoxelRenderer.State> gyukiAnim() {
        return (m, s) -> {
            float sw = Mth.sin(s.walk() * 0.4f) * s.walkSpeed(), atk = attack(s);
            m.get("arm_l").rx = -sw * 25 - atk * 110;
            m.get("arm_r").rx = sw * 25 - atk * 110;
            m.get("hips").oy = Math.abs(sw) * 1.2f + Mth.sin(s.age() * 0.06f) * 0.6f;
            Part head = m.get("head");
            head.ry = Mth.clamp(s.yawHead(), -40, 40);
            head.rx = atk * 20;
            for (int t = 0; t < 8; t++) for (int k = 0; k < 5; k++) {
                Part p = m.get("t" + t + "_" + k);
                p.ry = Mth.sin(s.age() * 0.09f - k * 0.7f + t * 0.8f) * 12;
                p.rx = Mth.sin(s.age() * 0.06f - k * 0.5f + t) * 10 - sw * 6;
            }
        };
    }
}
