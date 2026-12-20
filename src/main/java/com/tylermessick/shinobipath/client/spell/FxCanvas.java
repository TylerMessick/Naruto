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
            Vec3 p = center.add(Math.cos(t) * radius, 0, Math.sin(t) * radius);
            if (ground) p = onGround(p, width * 0.3f);
            box(l, p, new Vec3(Math.cos(t), 0, Math.sin(t)).scale(width * 0.4), new Vec3(0, width * 0.3, 0),
                    new Vec3(-Math.sin(t), 0, Math.cos(t)).scale(width * 0.4), argb);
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
                Vec3 ax = sx.scale(Math.cos(tw)).add(sy.scale(Math.sin(tw)));
                Vec3 ay = sy.scale(Math.cos(tw)).subtract(sx.scale(Math.sin(tw)));
                box(l, a.add(d.scale(tt)), f.scale(Math.min(h, len / m * 0.55)), ax.scale(h), ay.scale(h), c);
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
        Vec3 ax = new Vec3(Math.cos(y), 0, -Math.sin(y));
        Vec3 az0 = new Vec3(Math.sin(y), 0, Math.cos(y));
        Vec3 ay = new Vec3(0, Math.cos(x), 0).add(az0.scale(-Math.sin(x)));
        Vec3 az = az0.scale(Math.cos(x)).add(0, Math.sin(x), 0);
        box(l, at, ax.scale(half), ay.scale(half), az.scale(half), argb);
    }

    /** A square rod from {@code a} to {@code b}, {@code thick} across. */
    public void rod(Layer l, Vec3 a, Vec3 b, float thick, int argb) {
        Vec3 d = b.subtract(a);
        double len = d.length();
        if (len < 1e-5) return;
        Vec3 f = d.scale(1 / len);
        Vec3 upv = Math.abs(f.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 sx = f.cross(upv).normalize(), sy = sx.cross(f).normalize();
        box(l, a.add(d.scale(0.5)), d.scale(0.5), sx.scale(thick / 2), sy.scale(thick / 2), argb);
    }

    /**
     * An oriented box centred at {@code c} with half-extent axes {@code ax}, {@code ay}, {@code az}. Faces are shaded
     * like Minecraft blocks (top brightest, bottom darkest) by how they face up, so solid colours still read as 3D.
     */
    /** Boxes drawn this frame across every effect, and the frame they belong to (see {@link #newFrame}). */
    static int frameBoxes;
    static int budget = 6000;
    private int own;
    private final boolean thin = com.tylermessick.shinobipath.config.ShinobiConfig.fxQuality() < 2;

    /** Called once per frame: resets the shared block budget from the effects quality setting. */
    public static void newFrame() {
        frameBoxes = 0;
        int q = com.tylermessick.shinobipath.config.ShinobiConfig.fxQuality();
        budget = q == 0 ? 2500 : q == 1 ? 6000 : 16000;
    }

    public void box(Layer l, Vec3 c, Vec3 ax, Vec3 ay, Vec3 az, int argb) {
        // the budget keeps a screen full of jutsu from dropping frames; far effects draw every other block below high
        if (frameBoxes >= budget) return;
        if (thin && (own++ & 1) == 1 && cam.lengthSqr() > 32 * 32) return;
        frameBoxes++;
        Vec3[] axes = {ax, ay, az};
        for (int i = 0; i < 3; i++) {
            Vec3 n = axes[i], u = axes[(i + 1) % 3], v = axes[(i + 2) % 3];
            for (int sgn = -1; sgn <= 1; sgn += 2) {
                Vec3 fc = c.add(n.scale(sgn));
                double ny = n.lengthSqr() < 1e-12 ? 0 : n.normalize().y * sgn;
                float shade = (float) (ny > 0.5 ? 1.0 : ny < -0.5 ? 0.55 : 0.8 - 0.1 * Math.abs(n.normalize().x * sgn));
                quad(l, fc.subtract(u).subtract(v), fc.add(u).subtract(v), fc.add(u).add(v), fc.subtract(u).add(v), shadeOf(argb, l == Layer.HOT ? 0.75f + shade * 0.25f : shade));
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
