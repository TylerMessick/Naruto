package com.tylermessick.shinobipath.client.spell.kinds;

import com.tylermessick.shinobipath.client.spell.FxCanvas;
import com.tylermessick.shinobipath.client.spell.FxCanvas.Layer;
import com.tylermessick.shinobipath.client.spell.SpellKinds;
import net.minecraft.world.phys.Vec3;

import static com.tylermessick.shinobipath.client.spell.FxCanvas.argb;

/** 0.3 enemy moves in the blocky style: the Sound ninja's blast and the Serpent Sage's snake hands. */
public final class ArcFx03 {
    private ArcFx03() {}

    static Vec3[] frame(Vec3 d) {
        Vec3 side = d.cross(new Vec3(0, 1, 0));
        if (side.lengthSqr() < 1e-4) side = new Vec3(1, 0, 0);
        side = side.normalize();
        return new Vec3[]{side, side.cross(d).normalize()};
    }

    public static void register() {
        // Sound blast: square pressure panels of pale violet blocks marching out along the aim, each a little bigger
        SpellKinds.register("sound_wave", (fx, c) -> {
            Vec3 d = fx.aimDir();
            Vec3[] f = frame(d);
            float p = c.life01(), len = c.size();
            for (int i = 0; i < 4; i++) {
                float t = (p * 1.4f + i * 0.18f) % 1f;
                float half = 0.4f + t * len * 0.35f, a = (1 - t) * (1 - p) * 0.8f;
                Vec3 at = d.scale(t * len);
                int n = 5;
                for (int k = -n; k <= n; k++) {
                    float u = k / (float) n * half;
                    for (Vec3 e : new Vec3[]{f[0].scale(u).add(f[1].scale(half)), f[0].scale(u).add(f[1].scale(-half)),
                            f[1].scale(u).add(f[0].scale(half)), f[1].scale(u).add(f[0].scale(-half))})
                        c.voxel(Layer.GLOW, at.add(e), 0.07f + t * 0.06f, 0, argb(a, i % 2 == 0 ? 0xC8B4F0 : 0xF2ECFF));
                }
            }
        });
        // Snake Hands: three blocky snakes of square segments shoot out and coil toward the target, heads first
        SpellKinds.register("snake_hands", (fx, c) -> {
            Vec3 d = fx.aimDir();
            Vec3[] f = frame(d);
            float p = c.life01(), reach = c.size() * Math.min(1f, p * 3f), fade = p > 0.75f ? (1 - p) * 4 : 1f;
            for (int s = 0; s < 3; s++) {
                double ph = s * 2.1;
                int segs = 14;
                Vec3 prev = Vec3.ZERO;
                for (int k = 1; k <= segs; k++) {
                    float t = k / (float) segs;
                    double w = Math.sin(t * 9 + c.age * 0.8 + ph) * 0.35 * (1 - t * 0.5);
                    Vec3 at = d.scale(t * reach).add(f[0].scale(w * Math.cos(ph))).add(f[1].scale(w * Math.sin(ph) + Math.sin(ph) * 0.25 * (1 - t)));
                    boolean head = k == segs;
                    float th = head ? 0.17f : 0.12f - t * 0.02f;
                    c.rod(Layer.INK, prev, at, th, argb(fade, k % 3 == 0 ? 0x3E5A2A : 0x2A3E1E));
                    if (head) {
                        c.voxel(Layer.INK, at, 0.16f, c.age * 3, argb(fade, 0x4A6A30));
                        c.voxel(Layer.GLOW, at.add(f[1].scale(0.12)).add(f[0].scale(0.08)), 0.035f, 0, argb(fade, 0xF0D040));
                        c.voxel(Layer.GLOW, at.add(f[1].scale(0.12)).add(f[0].scale(-0.08)), 0.035f, 0, argb(fade, 0xF0D040));
                    }
                    prev = at;
                }
            }
        });
    }
}
