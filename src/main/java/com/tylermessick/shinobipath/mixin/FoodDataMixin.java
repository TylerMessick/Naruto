package com.tylermessick.shinobipath.mixin;

import net.minecraft.world.food.FoodData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Hunger drains slower: every bit of exhaustion (running, jumping, fighting, healing) is scaled by the hunger_rate config. */
@Mixin(FoodData.class)
public abstract class FoodDataMixin {
    @ModifyVariable(method = "addExhaustion", at = @At("HEAD"), argsOnly = true)
    private float shinobipath$slowHunger(float exhaustion) {
        return exhaustion * com.tylermessick.shinobipath.config.ShinobiConfig.hungerRate();
    }
}
