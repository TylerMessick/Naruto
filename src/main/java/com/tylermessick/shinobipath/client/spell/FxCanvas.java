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
    /** The pose matrix's rows, read once: every vertex is transformed here with plain floats (no per-vertex objects). */
    private final float m00, m10, m20, m30, m01, m11, m21, m31, m02, m12, m22, m32;
    /** True when the shape is far enough for the thinning rule (checked once, not per block). */
    private final boolean far;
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
        this.m00 = m.m00(); this.m10 = m.m10(); this.m20 = m.m20(); this.m30 = m.m30();
        this.m01 = m.m01(); this.m11 = m.m11(); this.m21 = m.m21(); this.m31 = m.m31();
        this.m02 = m.m02(); this.m12 = m.m12(); this.m22 = m.m22(); this.m32 = m.m32();
        this.far = this.cam.lengthSqr() > 32 * 32;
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
        pv(vc, (float) p.x, (float) p.y, (float) p.z, r, g, b, a);
    }

    /** One vertex from a shape-space point. */
    private void pv(VertexConsumer vc, float x, float y, float z, float r, float g, float b, float a) {
        vc.addVertex(m00 * x + m10 * y + m20 * z + m30, m01 * x + m11 * y + m21 * z + m31, m02 * x + m12 * y + m22 * z + m32).setColor(r, g, b, a);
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

    /** Voxel style: a small tumbling cube of half-size {@code half} at {@code at} (turned by {@code rollDeg}). */
    public void billboard(Layer l, Vec3 at, float half, float rollDeg, int argb) {
        voxel(l, at, half * 0.8f, rollDeg, argb);
    }

    /** A camera-facing strip from {@code a} to {@code b}, {@code width} wide. */
    public void ribbon(Layer l, Vec3 a, Vec3 b, float width, int argb) {
        ribbon(l, a, b, width, width, argb, argb);
    }

    /** Voxel style: a square rod from {@code a} to {@code b}, its thickness and colour taken from the {@code a} end. */
    public void ribbon(Layer l, Vec3 a, Vec3 b, float wa, float wb, int argbA, int argbB) {
        rod(l, a, b, Math.max(0.04f, (wa + wb) * 0.3f), argbA);
    }

    /** Voxel style: a ring of small cubes in the XZ plane; with {@code ground} each hugs the terrain. */
    public void ring(Layer l, Vec3 center, float radius, float width, int segments, int argb, boolean ground) {
        int n = Math.max(6, (int) (Math.PI * 2 * radius / Math.max(0.2f, width * 1.2f)));
        for (int i = 0; i < n; i++) {
            double t = i * Math.PI * 2 / n;
            double ct = Math.cos(t), st = Math.sin(t);
            Vec3 p = center.add(ct * radius, 0, st * radius);
            if (ground) p = onGround(p, width * 0.3f);
            float w4 = width * 0.4f;
            boxF(l, (float) p.x, (float) p.y, (float) p.z, (float) ct * w4, 0, (float) st * w4, 0, width * 0.3f, 0,
                    (float) -st * w4, 0, (float) ct * w4, argb);
        }
    }

    /** Voxel style: a glowing block ball, a turning shell cube around a hot core cube. */
    public void orb(Vec3 at, float radius, int core, int glow, float alpha) {
        voxel(Layer.GLOW, at, radius * 0.95f, age * 4f, argb(alpha * 0.55f, glow));
        voxel(Layer.HOT, at, radius * 0.55f, -age * 6f + 45f, argb(alpha * 0.8f, core));
    }

    /** Voxel style: a square beam, a hot core rod inside a translucent sheath rod. */
    public void beam(Vec3 a, Vec3 b, float radius, int core, int glow, float alpha) {
        rod(Layer.GLOW, a, b, radius * 1.4f, argb(alpha * 0.45f, glow));
        rod(Layer.HOT, a, b, radius * 0.6f, argb(alpha * 0.8f, core));
    }

    /** An axis-aligned box from {@code min} to {@code max} (six faces, one flat colour). */
    public void cube(Layer l, Vec3 min, Vec3 max, int argb) {
        float hx = (float) (max.x - min.x) / 2, hy = (float) (max.y - min.y) / 2, hz = (float) (max.z - min.z) / 2;
        emit(l, (float) (min.x + max.x) / 2, (float) (min.y + max.y) / 2, (float) (min.z + max.z) / 2,
                hx, 0, 0, 0, hy, 0, 0, 0, hz, argb, false);
    }

    // ---------------------------------------------------------------- textured layers (FxTex)

    /**
     * Voxel style: what used to be a soft textured sprite is drawn as a cube about the sprite's visible size, so every
     * effect reads as blocks. Faint wide glows (halos) are skipped: they read as fog, not blocks.
     */
    public void sprite(FxTex t, int cell, boolean add, Vec3 at, float half, float rollDeg, int argb) {
        float al = ((argb >>> 24) & 255) / 255f;
        if (al <= 0.003f || half <= 0.001f) return;
        if (t == FxTex.SOFT && al < 0.3f && half > 0.6f) return;
        float k = t == FxTex.SOFT ? 0.6f : t == FxTex.SPARK || t == FxTex.STREAK ? 0.35f : 0.55f;
        voxel(add ? Layer.HOT : Layer.GLOW, at, half * k, rollDeg + cell * 37f, argb);
    }

    /** Voxel style: what used to be a flat panel is filled with a grid of square blocks across its area. */
    public void texQuad(FxTex t, int cell, boolean add, Vec3 a, Vec3 b, Vec3 c, Vec3 d, int argb) {
        double edge = Math.max(Math.max(a.distanceTo(b), b.distanceTo(c)), Math.max(c.distanceTo(d), d.distanceTo(a)));
        if (edge < 1e-4) return;
        int n = Math.max(1, Math.min(6, (int) Math.ceil(edge / 0.4)));
        double half = edge / n * 0.42;
        Layer l = add ? Layer.HOT : Layer.GLOW;
        for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) {
            double u = (i + 0.5) / n, v = (j + 0.5) / n;
            Vec3 ab = a.add(b.subtract(a).scale(u)), dc = d.add(c.subtract(d).scale(u));
            Vec3 at = ab.add(dc.subtract(ab).scale(v));
            cube(l, at.subtract(half, half, half), at.add(half, half, half), argb);
        }
    }

    /** Voxel style: a ground mark made of square tiles, thinning out toward its edge. */
    public void decal(FxTex t, boolean add, Vec3 center, float half, float rollDeg, int argb) {
        float tile = Math.max(0.25f, half / 5f);
        int n = (int) Math.ceil(half / tile);
        float al = ((argb >>> 24) & 255) / 255f;
        Layer l = add ? Layer.HOT : Layer.INK;
        for (int i = -n; i < n; i++) for (int j = -n; j < n; j++) {
            double x = (i + 0.5) * tile, z = (j + 0.5) * tile;
            double r = Math.sqrt(x * x + z * z) / half;
            if (r > 1) continue;
            long hsh = (long) (Math.floor((center.x + world.x + x) / tile)) * 73856093L ^ (long) (Math.floor((center.z + world.z + z) / tile)) * 19349663L;
            float noise = ((hsh >>> 8) & 255) / 255f;
            if (noise < r * 0.9f) continue;
            Vec3 p = onGround(center.add(x, 0, z), 0.02f + (float) ((hsh >>> 16) & 7) * 0.001f);
            int c = (argb & 0xFFFFFF) | ((int) (al * (1 - r * 0.5f) * 255) << 24);
            float hf = tile / 2;
            quad(l, p.add(-hf, 0, -hf), p.add(hf, 0, -hf), p.add(hf, 0, hf), p.add(-hf, 0, hf), c);
        }
    }

    /** Voxel style: a chain of cubes along {@code pts}, sized and coloured per point. */
    public void trail(FxTex t, boolean add, java.util.List<Vec3> pts, float[] widths, int[] colors, float u0, float uPerBlock) {
        chain(add ? Layer.HOT : Layer.GLOW, pts, widths, colors, 0.45f, u0);
    }

    /** Voxel style: a segmented body of blocks along {@code pts}, each segment turned to follow the path. */
    public void tube(FxTex t, boolean add, java.util.List<Vec3> pts, float[] radii, int[] colors, int sides, float u0, float uPerBlock) {
        float[] w = new float[radii.length];
        for (int i = 0; i < w.length; i++) w[i] = radii[i] * 2f;
        chain(add ? Layer.HOT : Layer.GLOW, pts, w, colors, 0.55f, u0);
    }

    /** Places path-aligned blocks along a polyline, spaced by their own size; {@code k} scales width to half-size. */
    private void chain(Layer l, java.util.List<Vec3> pts, float[] widths, int[] colors, float k, float phase) {
        int n = pts.size();
        if (n < 2) return;
        for (int i = 0; i < n - 1; i++) {
            Vec3 a = pts.get(i), b = pts.get(i + 1);
            Vec3 d = b.subtract(a);
            double len = d.length();
            if (len < 1e-5) continue;
            Vec3 f = d.scale(1 / len);
            Vec3 upv = Math.abs(f.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
            Vec3 sx = f.cross(upv).normalize(), sy = sx.cross(f).normalize();
            float wa = widths[i] * k, wb = widths[i + 1] * k;
            float step = Math.max(0.12f, Math.min(wa, wb) * 1.6f);
            int m = Math.max(1, (int) Math.ceil(len / step));
            for (int s = 0; s < m; s++) {
                float tt = (s + 0.5f) / m;
                float h = wa + (wb - wa) * tt;
                if (h < 0.015f) continue;
                int c = lerpColor(colors[i], colors[i + 1], tt);
                if (((c >>> 24) & 255) < 2) continue;
                // a slight twist down the chain keeps it from looking like a pipe
                double tw = (i * 7 + s) * 0.35 + phase;
                double ct = Math.cos(tw) * h, st = Math.sin(tw) * h, fl = Math.min(h, len / m * 0.55);
                boxF(l, (float) (a.x + d.x * tt), (float) (a.y + d.y * tt), (float) (a.z + d.z * tt),
                        (float) (f.x * fl), (float) (f.y * fl), (float) (f.z * fl),
                        (float) (sx.x * ct + sy.x * st), (float) (sx.y * ct + sy.y * st), (float) (sx.z * ct + sy.z * st),
                        (float) (sy.x * ct - sx.x * st), (float) (sy.y * ct - sx.y * st), (float) (sy.z * ct - sx.z * st), c);
            }
        }
    }

    static int lerpColor(int a, int b, float t) {
        int r = 0;
        for (int sh = 0; sh < 32; sh += 8) {
            int ca = (a >>> sh) & 255, cb = (b >>> sh) & 255;
            r |= Math.round(ca + (cb - ca) * t) << sh;
        }
        return r;
    }

    // ---------------------------------------------------------------- voxel primitives

    /** A cube of half-size {@code half}, turned about Y by {@code spinDeg} and tipped 25 degrees, Minecraft-shaded. */
    public void voxel(Layer l, Vec3 at, float half, float spinDeg, int argb) {
        if (half <= 0.005f) return;
        double y = Math.toRadians(spinDeg), x = Math.toRadians(25 + (spinDeg * 0.37) % 40);
        float cy = (float) Math.cos(y), sy = (float) Math.sin(y), cx = (float) Math.cos(x), sx = (float) Math.sin(x);
        // ax = (cos y, 0, -sin y); ay = (-sin y sin x, cos x, -cos y sin x); az = (sin y cos x, sin x, cos y cos x)
        boxF(l, (float) at.x, (float) at.y, (float) at.z,
                cy * half, 0, -sy * half,
                -sy * sx * half, cx * half, -cy * sx * half,
                sy * cx * half, sx * half, cy * cx * half, argb);
    }

    /** A square rod from {@code a} to {@code b}, {@code thick} across. */
    public void rod(Layer l, Vec3 a, Vec3 b, float thick, int argb) {
        double dx = b.x - a.x, dy = b.y - a.y, dz = b.z - a.z;
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-5) return;
        double fx = dx / len, fy = dy / len, fz = dz / len;
        // sx = f x up, sy = sx x f (up is +X for near-vertical rods, +Y otherwise)
        double ux = Math.abs(fy) > 0.9 ? 1 : 0, uy = Math.abs(fy) > 0.9 ? 0 : 1;
        double sxx = -fz * uy, sxy = fz * ux, sxz = fx * uy - fy * ux;
        double sl = Math.sqrt(sxx * sxx + sxy * sxy + sxz * sxz);
        if (sl < 1e-9) return;
        sxx /= sl; sxy /= sl; sxz /= sl;
        double syx = sxy * fz - sxz * fy, syy = sxz * fx - sxx * fz, syz = sxx * fy - sxy * fx;
        double h = thick / 2;
        boxF(l, (float) (a.x + dx / 2), (float) (a.y + dy / 2), (float) (a.z + dz / 2),
                (float) (dx / 2), (float) (dy / 2), (float) (dz / 2),
                (float) (sxx * h), (float) (sxy * h), (float) (sxz * h),
                (float) (syx * h), (float) (syy * h), (float) (syz * h), argb);
    }

    /** Boxes drawn this frame across every effect, and the frame they belong to (see {@link #newFrame}). */
    static int frameBoxes;
    static int budget = 6000;
    private int own;
    private final boolean thin = com.tylermessick.shinobipath.config.ShinobiConfig.fxQuality() < 2;

    // ---- measuring (the CI scene logs these per jutsu, so heavy effects are found from numbers, not by eye)
    static int frameWanted, peakBoxes, peakWanted, frames;
    static long lastFrameNs, sumNs, maxNs;

    /** Starts a new measurement window. */
    public static void perfReset() { peakBoxes = peakWanted = frames = 0; sumNs = maxNs = 0; }

    /** "boxes=<most blocks drawn in a frame> wanted=<most asked for> avg_ms=.. max_ms=.." since {@link #perfReset}. */
    public static String perfLine() {
        return "boxes=" + peakBoxes + " wanted=" + peakWanted + " avg_ms=" + String.format(java.util.Locale.ROOT, "%.1f", frames == 0 ? 0 : sumNs / 1e6 / frames)
                + " max_ms=" + String.format(java.util.Locale.ROOT, "%.1f", maxNs / 1e6);
    }

    /** Called once per frame: resets the shared block budget from the effects quality setting. */
    public static void newFrame() {
        long now = System.nanoTime();
        if (lastFrameNs != 0) { long dt = now - lastFrameNs; sumNs += dt; frames++; if (dt > maxNs) maxNs = dt; }
        lastFrameNs = now;
        if (frameBoxes > peakBoxes) peakBoxes = frameBoxes;
        if (frameWanted > peakWanted) peakWanted = frameWanted;
        frameWanted = 0;
        frameBoxes = 0;
        int q = com.tylermessick.shinobipath.config.ShinobiConfig.fxQuality();
        budget = q == 0 ? 2500 : q == 1 ? 6000 : 16000;
    }

    /**
     * An oriented box centred at {@code c} with half-extent axes {@code ax}, {@code ay}, {@code az}. Faces are shaded
     * like Minecraft blocks (top brightest, bottom darkest) by how they face up, so solid colours still read as 3D.
     */
    public void box(Layer l, Vec3 c, Vec3 ax, Vec3 ay, Vec3 az, int argb) {
        boxF(l, (float) c.x, (float) c.y, (float) c.z, (float) ax.x, (float) ax.y, (float) ax.z,
                (float) ay.x, (float) ay.y, (float) ay.z, (float) az.x, (float) az.y, (float) az.z, argb);
    }

    /** {@link #box} on plain floats: the path every block of every effect takes, so it makes no objects at all. */
    public void boxF(Layer l, float cx, float cy, float cz, float ax, float ay, float az,
                     float bx, float by, float bz, float dx, float dy, float dz, int argb) {
        // the budget keeps a screen full of jutsu from dropping frames; far effects draw every other block below high
        frameWanted++;
        if (frameBoxes >= budget) return;
        if (thin && (own++ & 1) == 1 && far) return;
        frameBoxes++;
        emit(l, cx, cy, cz, ax, ay, az, bx, by, bz, dx, dy, dz, argb, true);
    }

    private VertexConsumer vcOf(Layer l) {
        // fetched per box, never cached across boxes: Layer.block() draws through the same buffer source between them
        return vc(l);
    }

    /** Six faces of an oriented box. {@code shaded}: block-style face shading; otherwise one flat colour. */
    private void emit(Layer l, float cx, float cy, float cz, float ax, float ay, float az,
                      float bx, float by, float bz, float dx, float dy, float dz, int argb, boolean shaded) {
        float al = ((argb >>> 24) & 255) / 255f;
        boolean hot = l == Layer.HOT;
        if (hot) al = Math.min(al, HOT_MAX_A);
        if (al <= 0.003f) return;
        int cr = (argb >> 16) & 255, cg = (argb >> 8) & 255, cb = argb & 255;
        // a nearly opaque block hides its own far side: only the faces turned toward the camera are sent
        boolean cull = !hot && al >= 0.9f;
        float ex = (float) cam.x - cx, ey = (float) cam.y - cy, ez = (float) cam.z - cz;
        VertexConsumer vc = vcOf(l);
        for (int i = 0; i < 3; i++) {
            float nx, ny, nz, ux, uy, uz, vx, vy, vz;
            if (i == 0) { nx = ax; ny = ay; nz = az; ux = bx; uy = by; uz = bz; vx = dx; vy = dy; vz = dz; }
            else if (i == 1) { nx = bx; ny = by; nz = bz; ux = dx; uy = dy; uz = dz; vx = ax; vy = ay; vz = az; }
            else { nx = dx; ny = dy; nz = dz; ux = ax; uy = ay; uz = az; vx = bx; vy = by; vz = bz; }
            float n2 = nx * nx + ny * ny + nz * nz;
            float inv = n2 < 1e-12f ? 0f : (float) (1.0 / Math.sqrt(n2));
            float uny = ny * inv, unx = nx * inv;
            // which side faces the camera: sign of n . (camera - centre), compared against the face offset |n|^2
            float d = nx * ex + ny * ey + nz * ez;
            for (int sgn = -1; sgn <= 1; sgn += 2) {
                if (cull && d * sgn - n2 <= 0) continue;
                float r, g, b;
                if (shaded) {
                    float yy = uny * sgn;
                    float shade = yy > 0.5f ? 1.0f : yy < -0.5f ? 0.55f : 0.8f - 0.1f * Math.abs(unx);
                    float k = hot ? 0.75f + shade * 0.25f : shade;
                    r = (int) (cr * k) / 255f; g = (int) (cg * k) / 255f; b = (int) (cb * k) / 255f;
                } else {
                    r = cr / 255f; g = cg / 255f; b = cb / 255f;
                }
                if (hot) {
                    float mx = Math.max(r, Math.max(g, b));
                    if (mx > HOT_MAX) { float k = HOT_MAX / mx; r *= k; g *= k; b *= k; }
                }
                float fx = cx + nx * sgn, fy = cy + ny * sgn, fz = cz + nz * sgn;
                pv(vc, fx - ux - vx, fy - uy - vy, fz - uz - vz, r, g, b, al);
                pv(vc, fx + ux - vx, fy + uy - vy, fz + uz - vz, r, g, b, al);
                pv(vc, fx + ux + vx, fy + uy + vy, fz + uz + vz, r, g, b, al);
                pv(vc, fx - ux + vx, fy - uy + vy, fz - uz + vz, r, g, b, al);
            }
        }
    }

    static int shadeOf(int argb, float k) {
        int r = (int) (((argb >> 16) & 255) * k), g = (int) (((argb >> 8) & 255) * k), b = (int) ((argb & 255) * k);
        return (argb & 0xFF000000) | (r << 16) | (g << 8) | b;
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

    /** Voxel style lightning: each kink is a square rod, a hot core inside a translucent sheath. */
    public void bolt(java.util.List<Vec3> path, float width, int glow, int core, float alpha) {
        for (int i = 0; i < path.size() - 1; i++) {
            Vec3 a = path.get(i), b = path.get(i + 1);
            rod(Layer.GLOW, a, b, width * 2.2f, argb(alpha * 0.45f, glow));
            rod(Layer.HOT, a, b, width * 0.9f, argb(alpha * 0.9f, core));
        }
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
