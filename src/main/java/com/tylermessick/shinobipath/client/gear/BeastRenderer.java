package com.tylermessick.shinobipath.client.gear;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.village.ForestBeast;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.OcelotModel;
import net.minecraft.client.model.SilverfishModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Forest of Death beasts on vanilla body shapes, scaled up, with our own skins: the centipede and leech on the
 * segmented silverfish body, the tiger on the ocelot body.
 */
public class BeastRenderer extends MobRenderer<ForestBeast, EntityModel<ForestBeast>> {
    private final float scale;
    private final ResourceLocation tex;

    BeastRenderer(EntityRendererProvider.Context c, EntityModel<ForestBeast> model, float scale, float shadow, String tex) {
        super(c, model, shadow);
        this.scale = scale;
        this.tex = ShinobiPath.id("textures/entity/beast/" + tex + ".png");
    }

    public static BeastRenderer centipede(EntityRendererProvider.Context c) {
        return new BeastRenderer(c, new SilverfishModel<>(c.bakeLayer(ModelLayers.SILVERFISH)), 4.2f, 1.2f, "giant_centipede");
    }

    public static BeastRenderer leech(EntityRendererProvider.Context c) {
        return new BeastRenderer(c, new SilverfishModel<>(c.bakeLayer(ModelLayers.SILVERFISH)), 3.2f, 1.0f, "giant_leech");
    }

    public static BeastRenderer tiger(EntityRendererProvider.Context c) {
        return new BeastRenderer(c, new OcelotModel<>(c.bakeLayer(ModelLayers.OCELOT)), 2.1f, 1.0f, "forest_tiger");
    }

    @Override
    protected void scale(ForestBeast e, PoseStack ps, float pt) {
        ps.scale(scale, scale, scale);
    }

    @Override
    protected float getFlipDegrees(ForestBeast e) { return 180f; }

    @Override
    public ResourceLocation getTextureLocation(ForestBeast e) { return tex; }
}
