package com.tylermessick.shinobipath.client.voxel;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Blocky models built in code (summons, bijuu, clay creatures): a tree of parts, each a few coloured boxes around a
 * pivot, measured in pixels (16 = one block) like Blockbench. Each frame an {@link Anim} sets the parts' rotations
 * and offsets from the entity's state. Drawn with a soft noise texture tinted per box, so solid colours keep a
 * hand-painted Minecraft look and catch the world's light.
 */
public final class VoxelModel {
    private static final Vector3f NORMAL = new Vector3f();
    public static final class Box {
        final float x0, y0, z0, x1, y1, z1;
        final int rgb;
        public Box(float x0, float y0, float z0, float x1, float y1, float z1, int rgb) {
            this.x0 = x0; this.y0 = y0; this.z0 = z0; this.x1 = x1; this.y1 = y1; this.z1 = z1; this.rgb = rgb;
        }
    }

    public static final class Part {
        public final String name;
        final float px, py, pz;
        final List<Box> boxes = new ArrayList<>();
        final List<Part> kids = new ArrayList<>();
        /** Animated each frame (degrees and pixels). */
        public float rx, ry, rz, ox, oy, oz, scale = 1f;
        public boolean hidden;
        /** Rest pose, restored before each frame's animation. */
        float brx, bry, brz;

        Part(String name, float px, float py, float pz) { this.name = name; this.px = px; this.py = py; this.pz = pz; }

        /** Adds a box given in model pixels relative to the part's pivot. */
        public Part box(float x, float y, float z, float w, float h, float d, int rgb) {
            boxes.add(new Box(x, y, z, x + w, y + h, z + d, rgb));
            return this;
        }

        /** A child part whose pivot is given relative to this part's pivot. */
        public Part child(String name, float px, float py, float pz) {
            Part p = new Part(name, px, py, pz);
            kids.add(p);
            return p;
        }

        public Part rest(float rx, float ry, float rz) { brx = rx; bry = ry; brz = rz; return this; }

        void reset() {
            rx = brx; ry = bry; rz = brz; ox = oy = oz = 0; scale = 1f; hidden = false;
            for (Part k : kids) k.reset();
        }
    }

    public interface Anim<S> { void pose(VoxelModel m, S state); }

    public final Part root = new Part("root", 0, 0, 0);
    private final java.util.Map<String, Part> byName = new java.util.HashMap<>();

    public Part get(String name) {
        if (byName.isEmpty()) index(root);
        Part p = byName.get(name);
        if (p == null) throw new IllegalArgumentException("no part " + name);
        return p;
    }

    private void index(Part p) {
        byName.put(p.name, p);
        for (Part k : p.kids) index(k);
    }

    public void reset() { root.reset(); }

    /** Draws the model with its origin at the pose's origin, feet at y = 0, facing +Z. */
    public void render(PoseStack ps, VertexConsumer vc, int light, int overlay, float alpha) {
        draw(root, ps, vc, light, overlay, alpha);
    }

    private void draw(Part p, PoseStack ps, VertexConsumer vc, int light, int overlay, float alpha) {
        if (p.hidden) return;
        ps.pushPose();
        ps.translate((p.px + p.ox) / 16f, (p.py + p.oy) / 16f, (p.pz + p.oz) / 16f);
        if (p.rz != 0) ps.mulPose(Axis.ZP.rotationDegrees(p.rz));
        if (p.ry != 0) ps.mulPose(Axis.YP.rotationDegrees(p.ry));
        if (p.rx != 0) ps.mulPose(Axis.XP.rotationDegrees(p.rx));
        if (p.scale != 1f) ps.scale(p.scale, p.scale, p.scale);
        PoseStack.Pose pose = ps.last();
        for (Box b : p.boxes) cube(pose, vc, b, light, overlay, alpha);
        for (Part k : p.kids) draw(k, ps, vc, light, overlay, alpha);
        ps.popPose();
    }

    private static void cube(PoseStack.Pose pose, VertexConsumer vc, Box b, int light, int overlay, float alpha) {
        float x0 = b.x0 / 16f, y0 = b.y0 / 16f, z0 = b.z0 / 16f, x1 = b.x1 / 16f, y1 = b.y1 / 16f, z1 = b.z1 / 16f;
        float r = ((b.rgb >> 16) & 255) / 255f, g = ((b.rgb >> 8) & 255) / 255f, bl = (b.rgb & 255) / 255f;
        // UVs scale with the face size so the noise stays the same pixel size on every box
        float su = Math.max(0.0625f, (x1 - x0)), sv = Math.max(0.0625f, (y1 - y0)), sd = Math.max(0.0625f, (z1 - z0));
        face(pose, vc, light, overlay, r, g, bl, alpha, 0, 1, 0, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, su, sd);
        face(pose, vc, light, overlay, r, g, bl, alpha, 0, -1, 0, x0, y0, z1, x1, y0, z1, x1, y0, z0, x0, y0, z0, su, sd);
        face(pose, vc, light, overlay, r, g, bl, alpha, 0, 0, -1, x1, y1, z0, x0, y1, z0, x0, y0, z0, x1, y0, z0, su, sv);
        face(pose, vc, light, overlay, r, g, bl, alpha, 0, 0, 1, x0, y1, z1, x1, y1, z1, x1, y0, z1, x0, y0, z1, su, sv);
        face(pose, vc, light, overlay, r, g, bl, alpha, -1, 0, 0, x0, y1, z0, x0, y1, z1, x0, y0, z1, x0, y0, z0, sd, sv);
        face(pose, vc, light, overlay, r, g, bl, alpha, 1, 0, 0, x1, y1, z1, x1, y1, z0, x1, y0, z0, x1, y0, z1, sd, sv);
    }

    private static void face(PoseStack.Pose pose, VertexConsumer vc, int light, int overlay, float r, float g, float b, float a,
                             float nx, float ny, float nz,
                             float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz,
                             float su, float sv) {
        Matrix4f m = pose.pose();
        float u1 = su, v1 = sv;
        // the face normal is turned once, not once per corner
        Vector3f n = pose.transformNormal(nx, ny, nz, NORMAL);
        float tx = n.x(), ty = n.y(), tz = n.z();
        vc.addVertex(m, ax, ay, az).setColor(r, g, b, a).setUv(0, 0).setOverlay(overlay).setLight(light).setNormal(tx, ty, tz);
        vc.addVertex(m, bx, by, bz).setColor(r, g, b, a).setUv(u1, 0).setOverlay(overlay).setLight(light).setNormal(tx, ty, tz);
        vc.addVertex(m, cx, cy, cz).setColor(r, g, b, a).setUv(u1, v1).setOverlay(overlay).setLight(light).setNormal(tx, ty, tz);
        vc.addVertex(m, dx, dy, dz).setColor(r, g, b, a).setUv(0, v1).setOverlay(overlay).setLight(light).setNormal(tx, ty, tz);
    }
}
