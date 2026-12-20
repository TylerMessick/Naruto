package com.tylermessick.shinobipath.client.spell;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tylermessick.shinobipath.client.fx.FxRenderTypes;
import com.tylermessick.shinobipath.entity.SpellFx;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * What a {@link SpellDraw} draws with. One coordinate space: world-aligned block offsets from the shape's rendered
 * position ({@link #ORIGIN}). {@link #fwd()}, {@link #right()}, {@link #up()} are the shape's aim frame from
 * {@code Fx.aim} (yaw = atan2(dx, dz); a +Z model turns by +yaw), so "3 blocks along the aim" is {@code fwd().scale(3)}.
 *
 * <p>Layers: {@link Layer#GLOW} translucent colour, {@link Layer#INK} translucent dark (draw over glow for ink and
 * cores), {@link Layer#HOT} additive. Readability rules (Build spec section 8) are enforced here: HOT colours are capped
 * below white so bloom never washes out, and no helper draws screen-filling mists; keep clouds small and translucent,
 * never use vanilla LARGE_SMOKE, and keep domes or shells out of the caster's view.
 */
public final class FxCanvas {
    public enum Layer { GLOW, INK, HOT }

    public static final Vec3 ORIGIN = Vec3.ZERO;
    /** HOT colours are scaled so their brightest channel stays at or under this, and alpha under {@link #HOT_MAX_A}. */
    public static final float HOT_MAX = 0.82f, HOT_MAX_A = 0.8f;

    public final SpellFx fx;
    public final Pal pal;
    public final float partial;
    /** Ticks since the shape spawned, with partial tick. */
    public final float age;
    public final Camera camera;
    /** The camera position relative to the shape. */
    public final Vec3 cam;
    /** The shape's rendered world position (for ground sampling). */
    public final Vec3 world;
    public final int light;
    private final Matrix4f m;
    private final MultiBufferSource buffers;
    private final Vec3 fwd, right, up;
    private final Vector3f camLeft, camUp;

    FxCanvas(SpellFx fx, PoseStack pose, MultiBufferSource buffers, float partial, Camera camera, Vec3 world, int light) {
        this.fx = fx;
        this.pal = Pal.of(fx.technique());
        this.partial = partial;
        this.age = fx.tickCount + partial;
        this.camera = camera;
        this.world = world;
        this.cam = camera.getPosition().subtract(world);
        this.light = light;
        this.m = pose.last().pose();
        this.buffers = buffers;
        // the aim frame is the columns of Ry(+yaw) * Rx(pitch): a model built facing +Z, turned exactly as a renderer
        // using Axis.YP.rotationDegrees(yaw) then Axis.XP.rotationDegrees(pitch) would turn it
        double y = Math.toRadians(fx.aimYaw()), pt = Math.toRadians(fx.aimPitch());
        this.right = new Vec3(Math.cos(y), 0, -Math.sin(y));
        this.up = new Vec3(Math.sin(y) * Math.sin(pt), Math.cos(pt), Math.cos(y) * Math.sin(pt));
        this.fwd = new Vec3(Math.sin(y) * Math.cos(pt), -Math.sin(pt), Math.cos(y) * Math.cos(pt));
        this.camLeft = new Vector3f(camera.getLeftVector());
        this.camUp = new Vector3f(camera.getUpVector());
    }

    // ---------------------------------------------------------------- frame and timing

    public Vec3 fwd() { return fwd; }
    /** Where the model's +X points after the aim turn (for yaw 0 that is world +X). */
    public Vec3 right() { return right; }
    public Vec3 up() { return up; }
    public float size() { return fx.size(); }
    public float len() { return fx.len(); }
    public int style() { return fx.style(); }

    /** Offset in the aim frame, i.e. a point of a +Z-facing model turned by the aim: x = model +X, y up, z forward. */
    public Vec3 local(double x, double y, double z) {
        return right.scale(x).add(up.scale(y)).add(fwd.scale(z));
    }

    /** 0..1 progress through the shape's life (0 if it has none). */
    public float progress() {
        int life = fx.life();
        return life <= 0 ? 0f : Mth.clamp(age / life, 0f, 1f);
    }

    /** Fade-in over 3 ticks and fade-out over the last 5 ticks of life. */
    public float fade() {
        float in = Mth.clamp(age / 3f, 0f, 1f);
        int life = fx.life();
        float out = life <= 0 ? 1f : Mth.clamp((life - age) / 5f, 0f, 1f);
        return in * out;
    }

    /** Ground height offset under a point (world-aligned offset from the shape), cached per shape. */
    public float groundDy(Vec3 off) {
        return Terrain.dy(fx.getId(), world.x + off.x, world.z + off.z, world.y + off.y);
    }

    /** Snaps an offset down (or up) onto the ground, plus {@code lift} blocks. */
    public Vec3 onGround(Vec3 off, float lift) {
        return new Vec3(off.x, off.y + groundDy(off) + lift, off.z);
    }

    // ---------------------------------------------------------------- colours

    public static int argb(float a, int rgb) {
        return ((int) (Mth.clamp(a, 0f, 1f) * 255) << 24) | (rgb & 0xFFFFFF);
    }

    // ---------------------------------------------------------------- primitives

    private VertexConsumer vc(Layer l) {
        RenderType t = switch (l) {
            case GLOW -> FxRenderTypes.GLOW;
            case INK -> FxRenderTypes.INK;
            case HOT -> FxRenderTypes.HOT;
        };
        return buffers.getBuffer(t);
    }

    private void v(VertexConsumer vc, Vec3 p, float r, float g, float b, float a) {
        vc.addVertex(m, (float) p.x, (float) p.y, (float) p.z).setColor(r, g, b, a);
    }

    /** One quad (both sides draw; FX types do not cull). */
    public void quad(Layer l, Vec3 a, Vec3 b, Vec3 c, Vec3 d, int argb) {
        float al = ((argb >>> 24) & 255) / 255f;
        float r = Pal.r(argb), g = Pal.g(argb), bl = Pal.b(argb);
        if (l == Layer.HOT) {
            float mx = Math.max(r, Math.max(g, bl));
            if (mx > HOT_MAX) { float k = HOT_MAX / mx; r *= k; g *= k; bl *= k; }
            al = Math.min(al, HOT_MAX_A);
        }
        if (al <= 0.003f) return;
        VertexConsumer vc = vc(l);
        v(vc, a, r, g, bl, al);
        v(vc, b, r, g, bl, al);
        v(vc, c, r, g, bl, al);
        v(vc, d, r, g, bl, al);
    }

    /** A camera-facing square of half-size {@code half} at {@code at}, rotated {@code rollDeg} in the view plane. */
    public void billboard(Layer l, Vec3 at, float half, float rollDeg, int argb) {
        float cr = Mth.cos(rollDeg * Mth.DEG_TO_RAD), sr = Mth.sin(rollDeg * Mth.DEG_TO_RAD);
        Vec3 L = new Vec3(camLeft.x(), camLeft.y(), camLeft.z()), U = new Vec3(camUp.x(), camUp.y(), camUp.z());
        Vec3 a = L.scale(cr).add(U.scale(sr)).scale(half);
        Vec3 b = U.scale(cr).subtract(L.scale(sr)).scale(half);
        quad(l, at.subtract(a).subtract(b), at.add(a).subtract(b), at.add(a).add(b), at.subtract(a).add(b), argb);
    }

    /** A camera-facing strip from {@code a} to {@code b}, {@code width} wide. */
    public void ribbon(Layer l, Vec3 a, Vec3 b, float width, int argb) {
        ribbon(l, a, b, width, width, argb, argb);
    }

    /** A tapering camera-facing strip: width and colour blend from the {@code a} end to the {@code b} end. */
    public void ribbon(Layer l, Vec3 a, Vec3 b, float wa, float wb, int argbA, int argbB) {
        Vec3 dir = b.subtract(a);
        Vec3 mid = a.add(b).scale(0.5);
        Vec3 side = dir.cross(cam.subtract(mid));
        if (side.lengthSqr() < 1e-8) return;
        side = side.normalize();
        Vec3 sa = side.scale(wa / 2), sb = side.scale(wb / 2);
        if (argbA == argbB) {
            quad(l, a.subtract(sa), a.add(sa), b.add(sb), b.subtract(sb), argbA);
            return;
        }
        float ra = Pal.r(argbA), ga = Pal.g(argbA), ba = Pal.b(argbA), aa = ((argbA >>> 24) & 255) / 255f;
        float rb = Pal.r(argbB), gb = Pal.g(argbB), bb = Pal.b(argbB), ab = ((argbB >>> 24) & 255) / 255f;
        if (l == Layer.HOT) { aa = Math.min(aa, HOT_MAX_A); ab = Math.min(ab, HOT_MAX_A); }
        VertexConsumer vc = vc(l);
        v(vc, a.subtract(sa), ra, ga, ba, aa);
        v(vc, a.add(sa), ra, ga, ba, aa);
        v(vc, b.add(sb), rb, gb, bb, ab);
        v(vc, b.subtract(sb), rb, gb, bb, ab);
    }

    /** A flat ring in the XZ plane around {@code center}; with {@code ground} each point hugs the terrain. */
    public void ring(Layer l, Vec3 center, float radius, float width, int segments, int argb, boolean ground) {
        Vec3 prevIn = null, prevOut = null;
        for (int i = 0; i <= segments; i++) {
            double t = i * Math.PI * 2 / segments;
            double cx = Math.cos(t), cz = Math.sin(t);
            Vec3 in = center.add(cx * (radius - width / 2), 0, cz * (radius - width / 2));
            Vec3 out = center.add(cx * (radius + width / 2), 0, cz * (radius + width / 2));
            if (ground) {
                in = onGround(in, 0.03f);
                out = onGround(out, 0.03f);
            }
            if (prevIn != null) quad(l, prevIn, prevOut, out, in, argb);
            prevIn = in;
            prevOut = out;
        }
    }

    /** A glowing ball: a hot core and soft palette shells, all camera-facing. */
    public void orb(Vec3 at, float radius, int core, int glow, float alpha) {
        billboard(Layer.GLOW, at, radius * 1.9f, age * 2f, argb(alpha * 0.18f, glow));
        billboard(Layer.GLOW, at, radius * 1.35f, -age * 3f, argb(alpha * 0.35f, glow));
        billboard(Layer.GLOW, at, radius, age * 5f, argb(alpha * 0.75f, glow));
        billboard(Layer.HOT, at, radius * 0.6f, 45f, argb(alpha * 0.7f, core));
    }

    /** A straight beam from {@code a} to {@code b}: hot core and two glow sheaths. */
    public void beam(Vec3 a, Vec3 b, float radius, int core, int glow, float alpha) {
        ribbon(Layer.GLOW, a, b, radius * 2.6f, argb(alpha * 0.22f, glow));
        ribbon(Layer.GLOW, a, b, radius * 1.6f, argb(alpha * 0.5f, glow));
        ribbon(Layer.HOT, a, b, radius * 0.7f, argb(alpha * 0.75f, core));
    }

    /** An axis-aligned box from {@code min} to {@code max} (six faces). */
    public void cube(Layer l, Vec3 min, Vec3 max, int argb) {
        double x0 = min.x, y0 = min.y, z0 = min.z, x1 = max.x, y1 = max.y, z1 = max.z;
        quad(l, new Vec3(x0, y0, z0), new Vec3(x1, y0, z0), new Vec3(x1, y1, z0), new Vec3(x0, y1, z0), argb);
        quad(l, new Vec3(x0, y0, z1), new Vec3(x0, y1, z1), new Vec3(x1, y1, z1), new Vec3(x1, y0, z1), argb);
        quad(l, new Vec3(x0, y0, z0), new Vec3(x0, y1, z0), new Vec3(x0, y1, z1), new Vec3(x0, y0, z1), argb);
        quad(l, new Vec3(x1, y0, z0), new Vec3(x1, y0, z1), new Vec3(x1, y1, z1), new Vec3(x1, y1, z0), argb);
        quad(l, new Vec3(x0, y1, z0), new Vec3(x1, y1, z0), new Vec3(x1, y1, z1), new Vec3(x0, y1, z1), argb);
        quad(l, new Vec3(x0, y0, z0), new Vec3(x0, y0, z1), new Vec3(x1, y0, z1), new Vec3(x1, y0, z0), argb);
    }

    // ---------------------------------------------------------------- textured layers (FxTex)

    private void tv(VertexConsumer vc, Vec3 p, float u, float v, float r, float g, float b, float a) {
        vc.addVertex(m, (float) p.x, (float) p.y, (float) p.z).setUv(u, v).setColor(r, g, b, a);
    }

    /** A camera-facing textured square: atlas cell {@code cell} of {@code t}, additive or alpha-blended. */
    public void sprite(FxTex t, int cell, boolean add, Vec3 at, float half, float rollDeg, int argb) {
        float al = ((argb >>> 24) & 255) / 255f;
        if (al <= 0.003f || half <= 0.001f) return;
        float cr = Mth.cos(rollDeg * Mth.DEG_TO_RAD), sr = Mth.sin(rollDeg * Mth.DEG_TO_RAD);
        Vec3 L = new Vec3(camLeft.x(), camLeft.y(), camLeft.z()), U = new Vec3(camUp.x(), camUp.y(), camUp.z());
        Vec3 a = L.scale(cr).add(U.scale(sr)).scale(half);
        Vec3 b = U.scale(cr).subtract(L.scale(sr)).scale(half);
        float[] uv = t.cell(cell);
        float r = Pal.r(argb), g = Pal.g(argb), bl = Pal.b(argb);
        VertexConsumer vc = buffers.getBuffer(t.type(add));
        tv(vc, at.add(a).add(b), uv[0], uv[1], r, g, bl, al);
        tv(vc, at.subtract(a).add(b), uv[2], uv[1], r, g, bl, al);
        tv(vc, at.subtract(a).subtract(b), uv[2], uv[3], r, g, bl, al);
        tv(vc, at.add(a).subtract(b), uv[0], uv[3], r, g, bl, al);
    }

    /** A textured quad from four corners (UV 0..1 over a, b, c, d in order). */
    public void texQuad(FxTex t, int cell, boolean add, Vec3 a, Vec3 b, Vec3 c, Vec3 d, int argb) {
        float al = ((argb >>> 24) & 255) / 255f;
        if (al <= 0.003f) return;
        float[] uv = t.cell(cell);
        float r = Pal.r(argb), g = Pal.g(argb), bl = Pal.b(argb);
        VertexConsumer vc = buffers.getBuffer(t.type(add));
        tv(vc, a, uv[0], uv[1], r, g, bl, al);
        tv(vc, b, uv[2], uv[1], r, g, bl, al);
        tv(vc, c, uv[2], uv[3], r, g, bl, al);
        tv(vc, d, uv[0], uv[3], r, g, bl, al);
    }

    /** A flat textured square lying on the terrain (scorch marks, cracks), rotated {@code rollDeg} about up. */
    public void decal(FxTex t, boolean add, Vec3 center, float half, float rollDeg, int argb) {
        double c = Math.cos(Math.toRadians(rollDeg)) * half, s = Math.sin(Math.toRadians(rollDeg)) * half;
        Vec3 p0 = onGround(center.add(-c + s, 0, -s - c), 0.03f), p1 = onGround(center.add(c + s, 0, s - c), 0.03f);
        Vec3 p2 = onGround(center.add(c - s, 0, s + c), 0.03f), p3 = onGround(center.add(-c - s, 0, -s + c), 0.03f);
        texQuad(t, 0, add, p0, p1, p2, p3, argb);
    }

    /**
     * A camera-facing textured strip through {@code pts}: width and colour per point, U runs along the strip from
     * {@code u0} advancing {@code uPerBlock} per block (scroll it with age for flowing bodies), V across.
     */
    public void trail(FxTex t, boolean add, java.util.List<Vec3> pts, float[] widths, int[] colors, float u0, float uPerBlock) {
        int n = pts.size();
        if (n < 2) return;
        VertexConsumer vc = buffers.getBuffer(t.type(add));
        Vec3[] side = new Vec3[n];
        for (int i = 0; i < n; i++) {
            Vec3 d = pts.get(Math.min(n - 1, i + 1)).subtract(pts.get(Math.max(0, i - 1)));
            Vec3 sd = d.cross(cam.subtract(pts.get(i)));
            side[i] = sd.lengthSqr() < 1e-9 ? (i > 0 ? side[i - 1] : new Vec3(0, 1, 0)) : sd.normalize();
        }
        float u = u0;
        for (int i = 0; i < n - 1; i++) {
            Vec3 a = pts.get(i), b = pts.get(i + 1);
            float un = u + (float) a.distanceTo(b) * uPerBlock;
            Vec3 sa = side[i].scale(widths[i] / 2), sb = side[i + 1].scale(widths[i + 1] / 2);
            int ca = colors[i], cb = colors[i + 1];
            float aa = ((ca >>> 24) & 255) / 255f, ab = ((cb >>> 24) & 255) / 255f;
            if (aa > 0.003f || ab > 0.003f) {
                tv(vc, a.subtract(sa), u, 0, Pal.r(ca), Pal.g(ca), Pal.b(ca), aa);
                tv(vc, a.add(sa), u, 1, Pal.r(ca), Pal.g(ca), Pal.b(ca), aa);
                tv(vc, b.add(sb), un, 1, Pal.r(cb), Pal.g(cb), Pal.b(cb), ab);
                tv(vc, b.subtract(sb), un, 0, Pal.r(cb), Pal.g(cb), Pal.b(cb), ab);
            }
            u = un;
        }
    }

    /**
     * A textured tube along {@code pts} built from {@code sides} flat faces around the path (bodies of water dragons,
     * flame streams), U along the path, V around it. Radius and colour per point.
     */
    public void tube(FxTex t, boolean add, java.util.List<Vec3> pts, float[] radii, int[] colors, int sides, float u0, float uPerBlock) {
        int n = pts.size();
        if (n < 2) return;
        VertexConsumer vc = buffers.getBuffer(t.type(add));
        Vec3[][] ring = new Vec3[n][sides + 1];
        Vec3 prevN = null;
        for (int i = 0; i < n; i++) {
            Vec3 d = pts.get(Math.min(n - 1, i + 1)).subtract(pts.get(Math.max(0, i - 1)));
            if (d.lengthSqr() < 1e-9) d = new Vec3(0, 0, 1);
            d = d.normalize();
            Vec3 nrm = prevN == null ? (Math.abs(d.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)) : prevN;
            nrm = nrm.subtract(d.scale(nrm.dot(d)));
            if (nrm.lengthSqr() < 1e-9) nrm = Math.abs(d.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
            nrm = nrm.normalize();
            prevN = nrm;
            Vec3 bin = d.cross(nrm);
            for (int k = 0; k <= sides; k++) {
                double ang = k * Math.PI * 2 / sides;
                ring[i][k] = pts.get(i).add(nrm.scale(Math.cos(ang) * radii[i])).add(bin.scale(Math.sin(ang) * radii[i]));
            }
        }
        float u = u0;
        for (int i = 0; i < n - 1; i++) {
            float un = u + (float) pts.get(i).distanceTo(pts.get(i + 1)) * uPerBlock;
            int ca = colors[i], cb = colors[i + 1];
            float aa = ((ca >>> 24) & 255) / 255f, ab = ((cb >>> 24) & 255) / 255f;
            if (aa <= 0.003f && ab <= 0.003f) { u = un; continue; }
            for (int k = 0; k < sides; k++) {
                float v0 = k / (float) sides, v1 = (k + 1) / (float) sides;
                tv(vc, ring[i][k], u, v0, Pal.r(ca), Pal.g(ca), Pal.b(ca), aa);
                tv(vc, ring[i][k + 1], u, v1, Pal.r(ca), Pal.g(ca), Pal.b(ca), aa);
                tv(vc, ring[i + 1][k + 1], un, v1, Pal.r(cb), Pal.g(cb), Pal.b(cb), ab);
                tv(vc, ring[i + 1][k], un, v0, Pal.r(cb), Pal.g(cb), Pal.b(cb), ab);
            }
            u = un;
        }
    }

    /** A jagged lightning path from a to b: {@code segs} kinks of up to {@code amp} blocks, stable for one {@code seed}. */
    public static java.util.List<Vec3> jag(Vec3 a, Vec3 b, int segs, float amp, long seed) {
        java.util.Random r = new java.util.Random(seed);
        java.util.List<Vec3> out = new java.util.ArrayList<>(segs + 1);
        Vec3 d = b.subtract(a);
        Vec3 p1 = d.cross(new Vec3(0, 1, 0));
        if (p1.lengthSqr() < 1e-6) p1 = d.cross(new Vec3(1, 0, 0));
        p1 = p1.normalize();
        Vec3 p2 = d.cross(p1).normalize();
        out.add(a);
        for (int i = 1; i < segs; i++) {
            double f = i / (double) segs;
            double env = Math.sin(Math.PI * f);
            out.add(a.add(d.scale(f)).add(p1.scale((r.nextDouble() * 2 - 1) * amp * env)).add(p2.scale((r.nextDouble() * 2 - 1) * amp * env)));
        }
        out.add(b);
        return out;
    }

    /** Draws a lightning path: wide soft sheath, glow and a hot thin core (all additive). */
    public void bolt(java.util.List<Vec3> path, float width, int glow, int core, float alpha) {
        int n = path.size();
        float[] w1 = new float[n], w2 = new float[n], w3 = new float[n];
        int[] c1 = new int[n], c2 = new int[n], c3 = new int[n];
        for (int i = 0; i < n; i++) {
            float tip = i == 0 || i == n - 1 ? 0.6f : 1f;
            w1[i] = width * 5f * tip; w2[i] = width * 2f * tip; w3[i] = width * 0.7f * tip;
            c1[i] = argb(alpha * 0.18f, glow); c2[i] = argb(alpha * 0.55f, glow); c3[i] = argb(alpha * 0.95f, core);
        }
        trail(FxTex.STREAK, true, path, w1, c1, 0.5f, 0f);
        trail(FxTex.STREAK, true, path, w2, c2, 0.5f, 0f);
        trail(FxTex.STREAK, true, path, w3, c3, 0.5f, 0f);
    }

    /** Billboard roll (degrees) that turns a sprite's texture top toward world direction {@code d} on screen. */
    public float rollToward(Vec3 d) {
        double u = d.x * camUp.x() + d.y * camUp.y() + d.z * camUp.z();
        double l = d.x * camLeft.x() + d.y * camLeft.y() + d.z * camLeft.z();
        return (float) Math.toDegrees(Math.atan2(-l, u));
    }

    /** A stable pseudo-random 0..1 for this shape and index (so every client draws the same thing). */
    public float h(int i) {
        long x = fx.getId() * 0x9E3779B97F4A7C15L + i * 0xBF58476D1CE4E5B9L;
        x ^= x >>> 31; x *= 0x94D049BB133111EBL; x ^= x >>> 29;
        return (x >>> 40) / (float) (1L << 24);
    }

    /** Recent positions of this shape as offsets from where it is drawn now, newest first. */
    public java.util.List<Vec3> pastOffsets(int max) {
        java.util.List<Vec3> out = new java.util.ArrayList<>();
        int i = 0;
        for (Vec3 p : fx.history) {
            if (i++ >= max) break;
            out.add(p.subtract(world));
        }
        return out;
    }

    /** Linear life progress 0..1 for shapes with a life; 0 for endless shapes. */
    public float life01() {
        return fx.life() > 0 ? Math.min(1f, age / fx.life()) : 0f;
    }

    /**
     * A real block model, textured and lit like the world, centred at {@code at}, {@code size} blocks across, turned by
     * yaw / pitch / roll in degrees (rock chunks, earth dragon heads, mud bullets).
     */
    public void block(net.minecraft.world.level.block.state.BlockState state, Vec3 at, float size, float yaw, float pitch, float roll) {
        if (size <= 0.01f) return;
        com.mojang.blaze3d.vertex.PoseStack ps = new com.mojang.blaze3d.vertex.PoseStack();
        ps.last().pose().set(m);
        ps.translate(at.x, at.y, at.z);
        ps.mulPose(com.mojang.math.Axis.YP.rotationDegrees(yaw));
        ps.mulPose(com.mojang.math.Axis.XP.rotationDegrees(pitch));
        ps.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(roll));
        ps.scale(size, size, size);
        ps.translate(-0.5, -0.5, -0.5);
        net.minecraft.client.Minecraft.getInstance().getBlockRenderer().renderSingleBlock(state, ps, buffers, light,
                net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY);
    }

    /** The block the ground is made of under an offset (for debris that matches the terrain). */
    public net.minecraft.world.level.block.state.BlockState groundBlock(Vec3 off) {
        net.minecraft.world.level.Level lvl = fx.level();
        net.minecraft.core.BlockPos.MutableBlockPos p = net.minecraft.core.BlockPos.containing(world.add(off).add(0, 1, 0)).mutable();
        for (int i = 0; i < 8; i++) {
            net.minecraft.world.level.block.state.BlockState s = lvl.getBlockState(p);
            if (!s.isAir() && s.isSolidRender(lvl, p)) return s;
            p.move(0, -1, 0);
        }
        return net.minecraft.world.level.block.Blocks.DIRT.defaultBlockState();
    }
}
