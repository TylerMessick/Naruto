package com.tylermessick.shinobipath.client.gear;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tylermessick.shinobipath.gear.WireHook;
import com.tylermessick.shinobipath.gear.WireTrap;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** Ninja Wire: the taut line from the hook back to the thrower's hand, and a trap's wire strung low across a block. */
public class WireRenderer<T extends Entity> extends EntityRenderer<T> {
    public WireRenderer(EntityRendererProvider.Context c) { super(c); }

    @Override
    public void render(T e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
        VertexConsumer vc = buf.getBuffer(RenderType.lines());
        Matrix4f m = ps.last().pose();
        if (e instanceof WireHook h && h.getOwner() instanceof Player p) {
            Vec3 self = e.getPosition(pt);
            float bodyYaw = Mth.lerp(pt, p.yBodyRotO, p.yBodyRot) * Mth.DEG_TO_RAD;
            Vec3 hand = p.getPosition(pt).add(0, p.getEyeHeight() * 0.72, 0)
                    .add(-Math.cos(bodyYaw) * 0.35, 0, -Math.sin(bodyYaw) * 0.35);
            Vec3 d = hand.subtract(self);
            line(vc, ps, m, Vec3.ZERO, d);
            // the hook: a small dark cross
            line(vc, ps, m, new Vec3(-0.15, 0, 0), new Vec3(0.15, 0, 0));
            line(vc, ps, m, new Vec3(0, -0.15, 0), new Vec3(0, 0.15, 0));
        } else if (e instanceof WireTrap t) {
            Vec3 a = t.alongX() ? new Vec3(-0.5, 0.2, 0) : new Vec3(0, 0.2, -0.5);
            line(vc, ps, m, a, a.scale(-1).add(0, 0.4, 0));
            line(vc, ps, m, a.add(0, -0.2, 0), a);
            line(vc, ps, m, a.scale(-1).add(0, 0.2, 0), a.scale(-1).add(0, 0.4, 0).add(0, -0.4, 0));
        }
        super.render(e, yaw, pt, ps, buf, light);
    }

    static void line(VertexConsumer vc, PoseStack ps, Matrix4f m, Vec3 a, Vec3 b) {
        Vec3 n = b.subtract(a).normalize();
        vc.addVertex(m, (float) a.x, (float) a.y, (float) a.z).setColor(0.16f, 0.16f, 0.18f, 1f).setNormal(ps.last(), (float) n.x, (float) n.y, (float) n.z);
        vc.addVertex(m, (float) b.x, (float) b.y, (float) b.z).setColor(0.16f, 0.16f, 0.18f, 1f).setNormal(ps.last(), (float) n.x, (float) n.y, (float) n.z);
    }

    @Override
    public boolean shouldRender(T e, net.minecraft.client.renderer.culling.Frustum f, double x, double y, double z) { return true; }

    @Override
    public ResourceLocation getTextureLocation(T e) { return TextureAtlas.LOCATION_BLOCKS; }
}
