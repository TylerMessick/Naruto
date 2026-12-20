package com.tylermessick.shinobipath.client.voxel;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tylermessick.shinobipath.ShinobiPath;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.util.function.Supplier;

/**
 * Draws any entity with a {@link VoxelModel}: turns it to the entity's body yaw, scales it, runs the model's
 * animation with the entity's state and draws it with the shared noise texture (hurt flash included).
 */
public class VoxelRenderer<T extends Entity> extends EntityRenderer<T> {
    public static final ResourceLocation NOISE = ShinobiPath.id("textures/entity/voxel_noise.png");

    /** What an animation sees each frame. */
    public record State(Entity e, float age, float walk, float walkSpeed, float yawHead, float pitch, float pt) {}

    private final VoxelModel model;
    private final VoxelModel.Anim<State> anim;
    private final float scale;

    public VoxelRenderer(EntityRendererProvider.Context c, Supplier<VoxelModel> model, VoxelModel.Anim<State> anim, float scale, float shadow) {
        super(c);
        this.model = model.get();
        this.anim = anim;
        this.scale = scale;
        this.shadowRadius = shadow;
    }

    protected float scaleFor(T e) { return scale; }

    @Override
    public void render(T e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
        ps.pushPose();
        float body = e instanceof LivingEntity le ? Mth.rotLerp(pt, le.yBodyRotO, le.yBodyRot) : Mth.rotLerp(pt, e.yRotO, e.getYRot());
        float head = Mth.rotLerp(pt, e.yRotO, e.getYRot()) - body;
        if (e instanceof LivingEntity le) head = Mth.rotLerp(pt, le.yHeadRotO, le.yHeadRot) - body;
        float walk = 0, ws = 0;
        if (e instanceof LivingEntity le) {
            walk = le.walkAnimation.position(pt);
            ws = Math.min(1f, le.walkAnimation.speed(pt));
        }
        ps.mulPose(Axis.YP.rotationDegrees(180f - body));
        if (e instanceof LivingEntity le && le.deathTime > 0) {
            float f = Math.min(1f, (le.deathTime + pt - 1) / 20f * 1.6f);
            ps.mulPose(Axis.ZP.rotationDegrees(Mth.sqrt(f) * 90f));
        }
        float s = scaleFor(e) * (e instanceof LivingEntity le ? le.getScale() : 1f);
        ps.scale(-s, s, s);
        ps.mulPose(Axis.YP.rotationDegrees(180f));
        model.reset();
        anim.pose(model, new State(e, e.tickCount + pt, walk, ws, head, Mth.lerp(pt, e.xRotO, e.getXRot()), pt));
        int overlay = e instanceof LivingEntity le ? LivingEntityRenderer.getOverlayCoords(le, 0f) : OverlayTexture.NO_OVERLAY;
        model.render(ps, buf.getBuffer(RenderType.entityCutoutNoCull(NOISE)), light, overlay, 1f);
        ps.popPose();
        super.render(e, yaw, pt, ps, buf, light);
    }

    @Override
    public ResourceLocation getTextureLocation(T e) { return NOISE; }
}
