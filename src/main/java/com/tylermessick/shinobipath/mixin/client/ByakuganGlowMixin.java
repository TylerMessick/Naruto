package com.tylermessick.shinobipath.mixin.client;

import com.tylermessick.shinobipath.client.cast.CastClient;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Byakugan sight: with the Byakugan open, every living thing within 64 blocks shows through walls for this player only. */
@Mixin(Minecraft.class)
public abstract class ByakuganGlowMixin {
    @Inject(method = "shouldEntityAppearGlowing", at = @At("HEAD"), cancellable = true)
    private void shinobipath$byakugan(Entity e, CallbackInfoReturnable<Boolean> cir) {
        Minecraft mc = (Minecraft) (Object) this;
        if (mc.player != null && e != mc.player && e instanceof LivingEntity && CastClient.toggleOn("byakugan") && e.distanceToSqr(mc.player) < 64 * 64) {
            cir.setReturnValue(true);
        }
    }
}
