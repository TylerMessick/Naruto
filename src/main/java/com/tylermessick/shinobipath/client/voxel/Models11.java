package com.tylermessick.shinobipath.client.voxel;

import com.tylermessick.shinobipath.client.voxel.VoxelModel.Part;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/**
 * The remaining summons (GDD: Summoning): a staff monkey and the Monkey King, a poison salamander, a mirage clam, a
 * healing slug and a battle hawk, each with its giant. Blocky voxel bodies in pixel units (16 = one block at scale 1).
 * All designs are our own.
 */
public final class Models11 {
    private Models11() {}

    static float attack(VoxelRenderer.State s) { return Models.attack(s); }

    // ------------------------------------------------------------- monkey

    public static VoxelModel monkey(boolean king) {
        VoxelModel m = new VoxelModel();
        int fur = king ? 0x6A6A70 : 0x8A5A32, face = 0xE0B090, dark = king ? 0x3A3A40 : 0x5A3A1E, cloth = king ? 0x8A2A2A : 0x3A5A8A, gold = 0xD8B04A;
        Part hips = m.root.child("hips", 0, 7, 0);
        hips.box(-3.5f, 0, -2, 7, 3, 4, dark);
        Part chest = hips.child("chest", 0, 3, 0);
        chest.box(-4, 0, -2.5f, 8, 7, 5, fur).box(-4.2f, 1, -2.7f, 8.4f, 3, 5.4f, cloth);
        if (king) chest.box(-4.3f, 4.5f, -2.8f, 8.6f, 1, 5.6f, gold);
        Part head = chest.child("head", 0, 7, 0);
        head.box(-3, 0, -3, 6, 6, 6, fur).box(-2.2f, 0.5f, 2.6f, 4.4f, 3.5f, 0.6f, face).box(-1.6f, 2.6f, 3.1f, 1, 1, 0.2f, 0x101010).box(0.6f, 2.6f, 3.1f, 1, 1, 0.2f, 0x101010);
        if (king) head.box(-3.2f, 5.6f, -3.2f, 6.4f, 1.2f, 6.4f, gold).box(-0.6f, 6.8f, 2.2f, 1.2f, 1.6f, 1.2f, gold);
        for (int sx = -1; sx <= 1; sx += 2) {
            Part arm = chest.child(sx < 0 ? "arm_l" : "arm_r", sx * 5, 6, 0);
            arm.box(-1.2f, -8, -1.2f, 2.4f, 8, 2.4f, fur);
            hips.child(sx < 0 ? "leg_l" : "leg_r", sx * 2, 0, 0).box(-1.3f, -7, -1.3f, 2.6f, 7, 2.6f, fur);
        }
        // the staff in the right hand
        m.get("arm_r").child("staff", 0, -8, 0).rest(90, 0, 0).box(-0.6f, -10, -0.6f, 1.2f, 20, 1.2f, king ? 0x2A2A30 : 0xB07A3A).box(-0.8f, 9, -0.8f, 1.6f, 1.6f, 1.6f, gold).box(-0.8f, -10.5f, -0.8f, 1.6f, 1.6f, 1.6f, gold);
        Models06.tail(hips, "t0", 0, 1, -2, -40, 0, 4, 1.6f, 3, fur, dark);
        return m;
    }

    public static VoxelModel.Anim<VoxelRenderer.State> monkeyAnim() {
        return (m, s) -> {
            float sw = Mth.sin(s.walk() * 0.6f) * s.walkSpeed(), atk = attack(s);
            m.get("leg_l").rx = sw * 40; m.get("leg_r").rx = -sw * 40;
            m.get("arm_l").rx = -sw * 30;
            m.get("arm_r").rx = sw * 20 - atk * 110;
            m.get("head").ry = Mth.clamp(s.yawHead(), -40, 40);
            Models06.sway(m, "t", 1, 4, s.age(), 14);
        };
    }

    // ------------------------------------------------------------- salamander

    public static VoxelModel salamander(boolean giant) {
        VoxelModel m = new VoxelModel();
        int skin = 0x4A6A2A, belly = 0xC8B060, spot = 0xE07A1A, dark = 0x2A3A1A;
        Part body = m.root.child("body", 0, 3, 0);
        body.box(-3.5f, 0, -8, 7, 4, 16, skin).box(-3, -0.5f, -7, 6, 1, 14, belly);
        for (int i = 0; i < 4; i++) body.box(-1, 4, -6 + i * 4, 2, 0.8f, 2, spot);
        Part head = body.child("head", 0, 1, 8);
        head.box(-3, 0, 0, 6, 3.5f, 6, skin).box(-2.5f, -0.5f, 1, 5, 1, 4.5f, belly);
        head.box(-3.2f, 2.4f, 2, 1.2f, 1.2f, 1.2f, 0xF0E070).box(2, 2.4f, 2, 1.2f, 1.2f, 1.2f, 0xF0E070);
        if (giant) head.box(-3.5f, 3.5f, 0, 7, 1, 2, dark).box(-2, 4.5f, 0.5f, 1, 2, 1, dark).box(1, 4.5f, 0.5f, 1, 2, 1, dark);
        for (int sx = -1; sx <= 1; sx += 2) {
            body.child(sx < 0 ? "fl" : "fr", sx * 4, 1, 5).box(-1.2f, -3, -1.2f, 2.4f, 3, 2.4f, skin);
            body.child(sx < 0 ? "bl" : "br", sx * 4, 1, -5).box(-1.2f, -3, -1.2f, 2.4f, 3, 2.4f, skin);
        }
        Models06.tail(body, "t0", 0, 2, -8, 10, 0, 4, 3f, 4, skin, dark);
        return m;
    }

    public static VoxelModel.Anim<VoxelRenderer.State> salamanderAnim() {
        return (m, s) -> {
            Models06.quadLegs(m, s, 35);
            m.get("body").ry = Mth.sin(s.walk() * 0.5f) * s.walkSpeed() * 8;
            m.get("head").rx = -attack(s) * 25;
            Models06.sway(m, "t", 1, 4, s.age(), 18);
        };
    }

    // ------------------------------------------------------------- clam

    public static VoxelModel clam(boolean giant) {
        VoxelModel m = new VoxelModel();
        int shell = giant ? 0xB8A8C8 : 0xD8C8B0, ridge = giant ? 0x8A7AA0 : 0xA8987A, inside = 0xF0D8E0, pearl = 0xF8F8FF;
        Part base = m.root.child("base", 0, 0, 0);
        base.box(-6, 0, -5, 12, 3, 10, shell);
        for (int i = 0; i < 5; i++) base.box(-5.5f + i * 2.5f, 0.2f, 4.8f, 1, 2.6f, 0.4f, ridge);
        base.box(-5, 3, -4, 10, 0.5f, 8, inside).box(-1, 3.5f, -1, 2, 2, 2, pearl);
        Part lid = base.child("lid", 0, 3, -5);
        lid.box(-6, 0, 0, 12, 3, 10, shell);
        for (int i = 0; i < 5; i++) lid.box(-5.5f + i * 2.5f, 2.8f, 0.5f, 1, 0.4f, 9, ridge);
        return m;
    }

    public static VoxelModel.Anim<VoxelRenderer.State> clamAnim() {
        return (m, s) -> m.get("lid").rx = -(15 + 10 * Mth.sin(s.age() * 0.05f) + attack(s) * 30);
    }

    // ------------------------------------------------------------- slug

    public static VoxelModel slug(boolean giant) {
        VoxelModel m = new VoxelModel();
        int skin = 0xE8E8F0, stripe = 0x5A8AD0, eye = 0x2A2A40;
        Part body = m.root.child("body", 0, 0, 0);
        body.box(-3, 0, -7, 6, 4, 14, skin).box(-3.2f, 2.5f, -6, 6.4f, 1, 12, stripe);
        Part head = body.child("head", 0, 2, 6);
        head.box(-2.5f, 0, 0, 5, 5, 3, skin);
        for (int sx = -1; sx <= 1; sx += 2) head.child(sx < 0 ? "eye_l" : "eye_r", sx * 1.5f, 5, 1).rest(-15, 0, sx * 15).box(-0.4f, 0, -0.4f, 0.8f, 3, 0.8f, skin).box(-0.6f, 3, -0.6f, 1.2f, 1.2f, 1.2f, eye);
        if (giant) body.box(-3.4f, 4, -3, 6.8f, 1.4f, 6, stripe);
        return m;
    }

    public static VoxelModel.Anim<VoxelRenderer.State> slugAnim() {
        return (m, s) -> {
            float wave = Mth.sin(s.age() * 0.12f) * (0.3f + s.walkSpeed());
            m.get("body").oy = Math.max(0, wave) * 0.6f;
            m.get("head").rx = -wave * 6;
            m.get("eye_l").rz = -15 + wave * 8;
            m.get("eye_r").rz = 15 - wave * 8;
        };
    }

    // ------------------------------------------------------------- hawk

    public static VoxelModel hawk(boolean giant) {
        VoxelModel m = new VoxelModel();
        int feather = 0x6A4A2A, light = 0xD8C8A8, dark = 0x3A2A1A, beak = 0xE0B040, cloth = 0x8A2A2A;
        Part body = m.root.child("body", 0, 5, 0);
        body.box(-2.5f, 0, -4, 5, 4, 8, feather).box(-2, -0.5f, -3, 4, 1, 6, light);
        if (giant) body.box(-2.7f, 3.5f, -2, 5.4f, 1, 4, cloth);
        Part head = body.child("head", 0, 3, 4);
        head.box(-2, 0, -1, 4, 4, 4, light).box(-0.8f, 1, 3, 1.6f, 1.4f, 2, beak).box(-1.6f, 2.4f, 2.4f, 0.8f, 0.8f, 0.4f, 0x101010).box(0.8f, 2.4f, 2.4f, 0.8f, 0.8f, 0.4f, 0x101010);
        for (int sx = -1; sx <= 1; sx += 2) {
            Part wing = body.child(sx < 0 ? "wing_l" : "wing_r", sx * 2.5f, 3, 0);
            wing.box(sx < 0 ? -9 : 0, -0.5f, -3, 9, 1, 6, feather).box(sx < 0 ? -10 : 1, -0.6f, -3.2f, 9, 0.6f, 2, dark);
            body.child(sx < 0 ? "leg_l" : "leg_r", sx * 1.2f, 0, 0).box(-0.4f, -3, -0.4f, 0.8f, 3, 0.8f, beak);
        }
        body.child("tail", 0, 2, -4).rest(20, 0, 0).box(-2, -0.5f, -4, 4, 1, 4, dark);
        return m;
    }

    public static VoxelModel.Anim<VoxelRenderer.State> hawkAnim() {
        return (m, s) -> {
            boolean air = s.e() instanceof LivingEntity le && !le.onGround();
            float flap = air ? Mth.sin(s.age() * 0.6f) * 40 : 10;
            m.get("wing_l").rz = -flap;
            m.get("wing_r").rz = flap;
            m.get("head").rx = -attack(s) * 30;
        };
    }
}
