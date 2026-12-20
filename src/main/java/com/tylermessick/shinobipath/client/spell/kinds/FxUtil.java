package com.tylermessick.shinobipath.client.spell.kinds;

import net.minecraft.world.phys.Vec3;

/** Small maths shared by the effect kinds. */
final class FxUtil {
    private FxUtil() {}

    static float clamp(float v) { return v < 0 ? 0 : (v > 1 ? 1 : v); }
    static float ease(float t) { t = clamp(t); return 1 - (1 - t) * (1 - t) * (1 - t); }
    static float smooth(float t) { t = clamp(t); return t * t * (3 - 2 * t); }

    /** Point i of n spread evenly over a unit sphere (Fibonacci). */
    static Vec3 sphere(int i, int n) {
        double y = 1 - (i + 0.5) * 2.0 / n, r = Math.sqrt(Math.max(0, 1 - y * y)), th = i * 2.399963229728653;
        return new Vec3(Math.cos(th) * r, y, Math.sin(th) * r);
    }

    /** Rotates v about unit axis k by angle a (radians). */
    static Vec3 rot(Vec3 v, Vec3 k, double a) {
        double c = Math.cos(a), s = Math.sin(a);
        return v.scale(c).add(k.cross(v).scale(s)).add(k.scale(k.dot(v) * (1 - c)));
    }

    /** A point on the unit square's edge for angle {@code a}: the square version of (cos a, 0, sin a), so layouts read as blocks, not rings. */
    static Vec3 sq(double a) {
        double x = Math.cos(a), z = Math.sin(a), m = Math.max(Math.abs(x), Math.abs(z));
        return new Vec3(x / m, 0, z / m);
    }

    static Vec3 perp(Vec3 d) {
        Vec3 p = d.cross(new Vec3(0, 1, 0));
        if (p.lengthSqr() < 1e-6) p = d.cross(new Vec3(1, 0, 0));
        return p.normalize();
    }

    static int lerpRgb(int a, int b, float t) {
        t = clamp(t);
        int r = (int) (((a >> 16) & 255) + (((b >> 16) & 255) - ((a >> 16) & 255)) * t);
        int g = (int) (((a >> 8) & 255) + (((b >> 8) & 255) - ((a >> 8) & 255)) * t);
        int bl = (int) ((a & 255) + ((b & 255) - (a & 255)) * t);
        return (r << 16) | (g << 8) | bl;
    }
}
