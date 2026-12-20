package com.tylermessick.shinobipath.client.spell.kinds;

import com.tylermessick.shinobipath.client.spell.FxCanvas;
import com.tylermessick.shinobipath.client.spell.FxTex;
import com.tylermessick.shinobipath.client.spell.SpellKinds;
import net.minecraft.world.phys.Vec3;

import static com.tylermessick.shinobipath.client.spell.FxCanvas.ORIGIN;
import static com.tylermessick.shinobipath.client.spell.FxCanvas.argb;
import static com.tylermessick.shinobipath.client.spell.kinds.FxUtil.*;

/** Looks shared by every element: the white smoke puff of clones and Substitution, the swap log, the dash streaks. */
public final class CommonFx {
    private CommonFx() {}

    public static void register() {
        // a ninja-smoke "poof": a burst of round white clumps that swell, drift up and thin out
        SpellKinds.register("smoke_puff", (fx, c) -> {
            float p = c.life01(), e = ease(p * 1.5f), s = Math.max(0.5f, c.size());
            int n = 14;
            for (int i = 0; i < n; i++) {
                Vec3 d = sphere(i, n);
                Vec3 at = d.multiply(1, 0.7, 1).scale(s * (0.25 + 0.75 * e)).add(0, p * s * 0.5, 0);
                c.sprite(FxTex.SMOKE, i, false, at, s * (0.45f + 0.35f * e), c.h(i) * 360 + c.age * 3, argb(0.9f * (1 - p) * (1 - p), 0xE8E8EE));
            }
            c.sprite(FxTex.SOFT, 0, true, ORIGIN, s * 1.3f, 0, argb(0.25f * (1 - p), 0xFFFFFF));
        });
        // a smoke bomb's cloud: pops out fast, then hangs thick and rolls slowly until the last third, where it thins away
        SpellKinds.register("smoke_cloud", (fx, c) -> {
            float p = c.life01(), s = Math.max(1f, c.size());
            float grow = ease(Math.min(1f, c.age / 8f));
            float a = 1 - smooth((p - 0.65f) / 0.35f);
            int n = 30;
            for (int i = 0; i < n; i++) {
                Vec3 d = sphere(i, n);
                double up = Math.abs(d.y) * 0.75 + 0.15;
                float drift = c.age * 0.004f * (0.5f + c.h(i + 7));
                Vec3 at = new Vec3(d.x, up, d.z).scale(s * (0.35 + 0.65 * grow) * (0.55 + 0.45 * c.h(i))).add(d.x * drift * s, drift * s * 0.6, d.z * drift * s);
                float r = s * (0.55f + 0.3f * c.h(i + 3)) * (0.6f + 0.4f * grow);
                int tone = i % 3 == 0 ? 0xDADAE2 : 0xF2F2F6;
                c.sprite(FxTex.SMOKE, i, false, at, r, c.h(i) * 360 + c.age * (c.h(i + 1) - 0.5f) * 1.6f, argb(0.92f * a, tone));
            }
        });
        // the log left behind by Substitution: a short barked trunk drawn as a box that tips over and fades
        SpellKinds.register("sub_log", (fx, c) -> {
            float fall = ease(c.age / 10f), fade = 1 - smooth((c.life01() - 0.7f) / 0.3f);
            Vec3 f = fx.aimDir(), r = perp(f), up = new Vec3(0, 1, 0);
            Vec3 axis = up.scale(1 - fall).add(f.scale(fall)).normalize();
            Vec3 base = c.onGround(ORIGIN, 0f);
            Vec3 side = r.scale(0.28), depth = axis.cross(r).normalize().scale(0.28);
            Vec3 top = base.add(axis.scale(1.4));
            int bark = argb(fade, 0x6B4423), cut = argb(fade, 0xC9A26A);
            c.quad(FxCanvas.Layer.INK, base.add(side).add(depth), top.add(side).add(depth), top.subtract(side).add(depth), base.subtract(side).add(depth), bark);
            c.quad(FxCanvas.Layer.INK, base.add(side).subtract(depth), top.add(side).subtract(depth), top.subtract(side).subtract(depth), base.subtract(side).subtract(depth), bark);
            c.quad(FxCanvas.Layer.INK, base.add(side).add(depth), top.add(side).add(depth), top.add(side).subtract(depth), base.add(side).subtract(depth), bark);
            c.quad(FxCanvas.Layer.INK, base.subtract(side).add(depth), top.subtract(side).add(depth), top.subtract(side).subtract(depth), base.subtract(side).subtract(depth), bark);
            c.quad(FxCanvas.Layer.INK, top.add(side).add(depth), top.subtract(side).add(depth), top.subtract(side).subtract(depth), top.add(side).subtract(depth), cut);
        });
        // a Chakra Dash: a few speed streaks left along the body, thinning out
        SpellKinds.register("dash_blur", (fx, c) -> {
            Vec3 d = fx.aimDir().normalize();
            float p = c.life01();
            for (int i = 0; i < 7; i++) {
                Vec3 off = new Vec3((c.h(i) - 0.5) * 0.7, 0.2 + c.h(i + 7) * 1.5, (c.h(i + 13) - 0.5) * 0.7);
                c.ribbon(FxCanvas.Layer.GLOW, off, off.subtract(d.scale(1.8 + c.h(i + 3) * 1.5)), 0.06f, 0.01f,
                        argb(0.6f * (1 - p), 0xCFE6FF), argb(0f, 0xCFE6FF));
            }
        });
    }
}
