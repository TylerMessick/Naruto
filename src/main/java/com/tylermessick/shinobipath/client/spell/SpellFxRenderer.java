package com.tylermessick.shinobipath.client.spell;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.entity.SpellFx;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

/**
 * Renders every SpellFx by dispatching on its kind to the draw function registered in {@link SpellKinds}.
 * A follow shape is drawn on its entity's interpolated position. Never frustum-culled by its tiny box (beams reach far);
 * the entity's own render distance (size and len based) limits it. A draw function that throws is logged once and
 * skipped for that frame, never crashing the client.
 */
public final class SpellFxRenderer extends EntityRenderer<SpellFx> {
    private static final Set<String> FAILED = new HashSet<>();

    public SpellFxRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 0;
    }

    @Override
    public boolean shouldRender(SpellFx fx, Frustum frustum, double x, double y, double z) {
        // effects behind you or out of view aren't drawn; the effects quality setting caps how far away they are drawn
        double d = fx.distanceToSqr(x, y, z);
        int q = com.tylermessick.shinobipath.config.ShinobiConfig.fxQuality();
        double cap = q == 0 ? 48 : q == 1 ? 80 : 160;
        if (d > cap * cap || !fx.shouldRenderAtSqrDistance(d)) return false;
        Entity f = fx.follow();
        var box = (f != null ? f.getBoundingBox() : fx.getBoundingBox()).inflate(Math.max(6, (fx.len() + fx.size()) * 3));
        return frustum.isVisible(box);
    }

    static final java.util.Set<String> EYE_KINDS = java.util.Set.of("eye_veins", "jogan_eye", "mangekyo_eye", "tomoe_stare", "rinnegan_wake");

    @Override
    public void render(SpellFx fx, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        Minecraft mc = Minecraft.getInstance();
        Vec3 world = fx.getPosition(partial);
        pose.pushPose();
        Entity f = fx.follow();
        // eye powers never draw over your own first-person view
        if (f != null && f == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson() && EYE_KINDS.contains(fx.kind())) {
            pose.popPose();
            return;
        }
        if (f != null) {
            Vec3 fp = f.getPosition(partial);
            pose.translate(fp.x - world.x, fp.y - world.y, fp.z - world.z);
            world = fp;
        }
        try {
            FxCanvas c = new FxCanvas(fx, pose, buffers, partial, mc.gameRenderer.getMainCamera(), world, light);
            SpellKinds.get(fx.kind()).draw(fx, c);
        } catch (Throwable t) {
            if (FAILED.add(fx.kind())) ShinobiPath.LOG.error("SpellFx kind '{}' failed to draw", fx.kind(), t);
        }
        pose.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(SpellFx fx) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
