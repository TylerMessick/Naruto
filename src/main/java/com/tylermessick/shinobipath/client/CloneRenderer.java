package com.tylermessick.shinobipath.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tylermessick.shinobipath.entity.clone.CloneEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidArmorModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

/** Draws a clone as its owner: the owner's skin on the player model, with its armour and held items. */
public final class CloneRenderer extends HumanoidMobRenderer<CloneEntity, PlayerModel<CloneEntity>> {
    public CloneRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new PlayerModel<>(ctx.bakeLayer(ModelLayers.PLAYER), false), 0.5f);
        addLayer(new HumanoidArmorLayer<>(this, new HumanoidArmorModel<>(ctx.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                new HumanoidArmorModel<>(ctx.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)), ctx.getModelManager()));
    }

    @Override
    public ResourceLocation getTextureLocation(CloneEntity e) {
        UUID id = e.ownerId();
        if (id != null && Minecraft.getInstance().getConnection() != null) {
            PlayerInfo info = Minecraft.getInstance().getConnection().getPlayerInfo(id);
            if (info != null) return info.getSkin().texture();
        }
        return id == null ? DefaultPlayerSkin.getDefaultTexture() : DefaultPlayerSkin.get(id).texture();
    }

    @Override
    public void render(CloneEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buf, int light) {
        getModel().setAllVisible(true);
        super.render(e, yaw, partial, pose, buf, light);
    }
}
