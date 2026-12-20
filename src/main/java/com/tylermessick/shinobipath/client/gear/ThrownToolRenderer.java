package com.tylermessick.shinobipath.client.gear;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tylermessick.shinobipath.gear.ThrownTool;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;

/** Draws the thrown kunai point-first along its flight, and the shuriken spinning flat. */
public class ThrownToolRenderer extends EntityRenderer<ThrownTool> {
    private final ItemRenderer items;

    public ThrownToolRenderer(EntityRendererProvider.Context c) {
        super(c);
        items = c.getItemRenderer();
    }

    @Override
    public void render(ThrownTool t, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(Mth.lerp(pt, t.yRotO, t.getYRot()) - 90f));
        ps.mulPose(Axis.ZP.rotationDegrees(Mth.lerp(pt, t.xRotO, t.getXRot())));
        boolean stuck = t.isNoPhysics() || t.getDeltaMovement().lengthSqr() < 1e-4;
        if (t.isShuriken()) {
            ps.mulPose(Axis.XP.rotationDegrees(90));
            if (!stuck) ps.mulPose(Axis.ZP.rotationDegrees((t.tickCount + pt) * 72f));
            ps.scale(0.6f, 0.6f, 0.6f);
        } else {
            // the item art points up-right; turn it so the blade leads
            ps.mulPose(Axis.ZP.rotationDegrees(-45f));
            ps.translate(-0.12, -0.12, 0);
            ps.scale(0.75f, 0.75f, 0.75f);
        }
        items.renderStatic(t.getItem(), ItemDisplayContext.NONE, light, OverlayTexture.NO_OVERLAY, ps, buf, t.level(), t.getId());
        if (t.tagged() && !t.isShuriken()) {
            ps.translate(-0.18, -0.18, 0.0);
            ps.scale(0.45f, 0.45f, 0.45f);
            items.renderStatic(new net.minecraft.world.item.ItemStack(com.tylermessick.shinobipath.gear.GearReg.EXPLOSIVE_TAG.get()),
                    ItemDisplayContext.NONE, light, OverlayTexture.NO_OVERLAY, ps, buf, t.level(), t.getId() + 1);
        }
        ps.popPose();
        super.render(t, yaw, pt, ps, buf, light);
    }

    @Override
    public ResourceLocation getTextureLocation(ThrownTool t) { return TextureAtlas.LOCATION_BLOCKS; }
}
