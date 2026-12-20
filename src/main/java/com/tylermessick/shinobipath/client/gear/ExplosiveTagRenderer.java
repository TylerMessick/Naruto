package com.tylermessick.shinobipath.client.gear;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tylermessick.shinobipath.gear.ExplosiveTagEntity;
import com.tylermessick.shinobipath.gear.GearReg;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** A paper tag flat against the face it is stuck to; a burning fuse makes it flicker bright. */
public class ExplosiveTagRenderer extends EntityRenderer<ExplosiveTagEntity> {
    private final ItemRenderer items;
    private ItemStack stack;

    public ExplosiveTagRenderer(EntityRendererProvider.Context c) {
        super(c);
        items = c.getItemRenderer();
    }

    @Override
    public void render(ExplosiveTagEntity t, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
        if (stack == null) stack = new ItemStack(GearReg.EXPLOSIVE_TAG.get());
        ps.pushPose();
        Direction f = t.face();
        if (t.attached()) {
            ps.mulPose(Axis.YP.rotationDegrees(-t.getYRot()));
        } else if (f.getAxis().isVertical()) {
            ps.mulPose(Axis.XP.rotationDegrees(f == Direction.UP ? -90 : 90));
            ps.mulPose(Axis.ZP.rotationDegrees((t.getId() * 37) % 360));
        } else {
            ps.mulPose(Axis.YP.rotationDegrees(-f.toYRot()));
        }
        ps.scale(0.5f, 0.5f, 0.5f);
        int fuse = t.fuse();
        int l = fuse > 0 && (t.tickCount / 2) % 2 == 0 ? 0xF000F0 : light;
        items.renderStatic(stack, ItemDisplayContext.FIXED, l, OverlayTexture.NO_OVERLAY, ps, buf, t.level(), t.getId());
        ps.popPose();
        super.render(t, yaw, pt, ps, buf, light);
    }

    @Override
    public ResourceLocation getTextureLocation(ExplosiveTagEntity t) { return TextureAtlas.LOCATION_BLOCKS; }
}
