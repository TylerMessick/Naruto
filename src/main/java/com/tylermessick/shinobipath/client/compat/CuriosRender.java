package com.tylermessick.shinobipath.client.compat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tylermessick.shinobipath.compat.CuriosCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.lang.reflect.Proxy;
import java.util.function.Supplier;

/**
 * Draws a headband or ANBU mask worn in a Curios head slot exactly as it looks in the helmet slot: the vanilla armor head
 * cube with the item's own armor texture, following the wearer's head. Registered through Curios' renderer registry by
 * reflection (a dynamic proxy stands in for its ICurioRenderer), so Curios stays optional.
 */
public final class CuriosRender {
    private CuriosRender() {}

    private static HumanoidModel<LivingEntity> head;

    public static void register() {
        if (!CuriosCompat.loaded()) return;
        try {
            Class<?> iface = Class.forName("top.theillusivec4.curios.api.client.ICurioRenderer");
            Class<?> reg = Class.forName("top.theillusivec4.curios.api.client.CuriosRendererRegistry");
            var register = reg.getMethod("register", Item.class, Supplier.class);
            Object renderer = Proxy.newProxyInstance(CuriosRender.class.getClassLoader(), new Class<?>[]{iface}, (proxy, m, args) -> {
                switch (m.getName()) {
                    case "render" -> { draw(args); return null; }
                    case "hashCode" -> { return System.identityHashCode(proxy); }
                    case "equals" -> { return proxy == args[0]; }
                    case "toString" -> { return "ShinobiPathCurioRenderer"; }
                    default -> { return m.isDefault() ? java.lang.reflect.InvocationHandler.invokeDefault(proxy, m, args) : null; }
                }
            });
            Supplier<Object> sup = () -> renderer;
            int n = 0;
            for (Item it : BuiltInRegistries.ITEM) {
                var key = BuiltInRegistries.ITEM.getKey(it);
                if (!key.getNamespace().equals(com.tylermessick.shinobipath.ShinobiPath.MOD_ID) || !(it instanceof ArmorItem a) || a.getType() != ArmorItem.Type.HELMET) continue;
                if (key.getPath().endsWith("headband") || key.getPath().equals("anbu_mask")) { register.invoke(null, it, sup); n++; }
            }
            com.mojang.logging.LogUtils.getLogger().info("Shinobi Path: Curios head renderers for {} items", n);
        } catch (Throwable t) {
            com.mojang.logging.LogUtils.getLogger().warn("Shinobi Path: Curios renderers not registered: {}", t.toString());
        }
    }

    // render(ItemStack, SlotContext, PoseStack, RenderLayerParent, MultiBufferSource, int light, float limbSwing, ...)
    @SuppressWarnings("unchecked")
    static void draw(Object[] a) {
        if (a == null || a.length < 6 || !(a[0] instanceof ItemStack stack) || !(stack.getItem() instanceof ArmorItem armor)) return;
        if (!(a[2] instanceof PoseStack pose) || !(a[3] instanceof RenderLayerParent<?, ?> parent) || !(a[4] instanceof MultiBufferSource buf) || !(a[5] instanceof Integer light)) return;
        if (!(parent.getModel() instanceof HumanoidModel<?> body)) return;
        if (head == null) head = new HumanoidModel<>(Minecraft.getInstance().getEntityModels().bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR));
        head.head.copyFrom(body.head);
        head.hat.copyFrom(body.hat);
        for (ArmorMaterial.Layer layer : armor.getMaterial().value().layers()) {
            var vc = buf.getBuffer(RenderType.armorCutoutNoCull(layer.texture(false)));
            head.head.render(pose, vc, light, OverlayTexture.NO_OVERLAY);
            head.hat.render(pose, vc, light, OverlayTexture.NO_OVERLAY);
        }
    }
}
