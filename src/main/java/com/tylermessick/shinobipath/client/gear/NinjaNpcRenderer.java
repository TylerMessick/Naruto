package com.tylermessick.shinobipath.client.gear;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.village.HasRole;
import net.minecraft.client.model.HumanoidArmorModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;

import java.util.HashMap;
import java.util.Map;

/** Villagers and foes on the player model, skinned by role (textures/entity/npc/&lt;role&gt;_&lt;n&gt;.png). */
public class NinjaNpcRenderer<T extends Mob & HasRole> extends HumanoidMobRenderer<T, PlayerModel<T>> {
    private static final Map<String, ResourceLocation> TEX = new HashMap<>();

    public NinjaNpcRenderer(EntityRendererProvider.Context c) {
        super(c, new PlayerModel<>(c.bakeLayer(ModelLayers.PLAYER), false), 0.5f);
        addLayer(new HumanoidArmorLayer<>(this, new HumanoidArmorModel<>(c.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                new HumanoidArmorModel<>(c.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)), c.getModelManager()));
    }

    @Override
    public ResourceLocation getTextureLocation(T e) {
        String k = e.role().id() + "_" + e.skin();
        return TEX.computeIfAbsent(k, s -> ShinobiPath.id("textures/entity/npc/" + s + ".png"));
    }

    @Override
    protected void scale(T e, com.mojang.blaze3d.vertex.PoseStack ps, float pt) {
        float s = e.role().boss() ? 1.06f : 0.9375f;
        ps.scale(s, s, s);
    }
}
