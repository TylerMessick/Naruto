package com.tylermessick.shinobipath.client.spell.kinds;

import com.tylermessick.shinobipath.client.spell.FxCanvas;
import com.tylermessick.shinobipath.client.spell.FxCanvas.Layer;
import com.tylermessick.shinobipath.client.spell.SpellKinds;
import net.minecraft.world.phys.Vec3;

import static com.tylermessick.shinobipath.client.spell.FxCanvas.argb;

/** Puppet Master path effects, in the mod's blocky style: chakra threads as chains of small cubes, poison as purple voxel clumps. */
public final class PuppetFx {
    private PuppetFx() {}

    public static void register() {
        // Chakra Threads: a line of little glowing cubes shooting from the hand to the target, then going slack
        SpellKinds.register("chakra_thread", (fx, c) -> {
            Vec3 to = fx.target() == null ? fx.aimDir().scale(10) : fx.target().subtract(fx.position());
            float p = c.life01(), reach = Math.min(1f, p * 3f), a = 1f - Math.max(0f, (p - 0.6f) / 0.4f);
            int n = 18;
            for (int i = 0; i <= n * reach; i++) {
                float t = i / (float) n;
                Vec3 at = to.scale(t).add(0, -Math.sin(t * Math.PI) * 0.35 * p, 0);
                c.voxel(Layer.HOT, at, 0.045f, c.age * 20 + i * 30, argb(0.8f * a, 0x7FD0FF));
            }
        });
        // Poison Mist: chunky purple cubes roll out of the puppet and hang, slowly tumbling, then thin away
        SpellKinds.register("poison_cloud", (fx, c) -> {
            float p = c.life01(), s = Math.max(1f, c.size()), grow = Math.min(1f, c.age / 10f);
            float a = 1f - Math.max(0f, (p - 0.7f) / 0.3f);
            int n = 34;
            for (int i = 0; i < n; i++) {
                double ang = c.h(i) * Math.PI * 2, rr = Math.sqrt(c.h(i + 11)) * s * grow;
                Vec3 at = new Vec3(Math.cos(ang) * rr, (c.h(i + 5) - 0.3) * s * 0.6 + c.age * 0.004, Math.sin(ang) * rr);
                float half = 0.18f + 0.22f * c.h(i + 3);
                int tone = i % 3 == 0 ? 0x5A2A7A : i % 3 == 1 ? 0x8A3AA8 : 0xB070D0;
                c.voxel(Layer.GLOW, at, half, c.age * 2 + c.h(i) * 360, argb(0.55f * a, tone));
            }
        });
    }
}
