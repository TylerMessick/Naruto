package com.tylermessick.shinobipath.gear;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;

/** A shaped recipe that only matches in a Ninja Workbench ({@code shinobipath:ninja_shaped}). Same JSON as minecraft:crafting_shaped. */
public class NinjaRecipe implements CraftingRecipe {
    final ShapedRecipe inner;

    public NinjaRecipe(ShapedRecipe inner) { this.inner = inner; }

    /** Grid size, for recipe viewers. */
    public int width() { return inner.getWidth(); }
    public int height() { return inner.getHeight(); }

    @Override
    public boolean matches(CraftingInput in, Level level) { return NinjaMenu.ACTIVE.get() && inner.matches(in, level); }

    @Override
    public ItemStack assemble(CraftingInput in, HolderLookup.Provider reg) { return inner.assemble(in, reg); }

    @Override
    public boolean canCraftInDimensions(int w, int h) { return inner.canCraftInDimensions(w, h); }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider reg) { return inner.getResultItem(reg); }

    @Override
    public NonNullList<Ingredient> getIngredients() { return inner.getIngredients(); }

    @Override
    public CraftingBookCategory category() { return inner.category(); }

    @Override
    public String getGroup() { return inner.getGroup(); }

    @Override
    public boolean isSpecial() { return true; } // keep it out of the vanilla recipe book, which would show it in plain tables

    @Override
    public RecipeSerializer<?> getSerializer() { return GearReg.NINJA_RECIPE.get(); }

    public static final class Serializer implements RecipeSerializer<NinjaRecipe> {
        @SuppressWarnings("unchecked")
        private static final MapCodec<ShapedRecipe> SHAPED = (MapCodec<ShapedRecipe>) RecipeSerializer.SHAPED_RECIPE.codec();
        @SuppressWarnings("unchecked")
        private static final StreamCodec<RegistryFriendlyByteBuf, ShapedRecipe> SHAPED_NET =
                (StreamCodec<RegistryFriendlyByteBuf, ShapedRecipe>) RecipeSerializer.SHAPED_RECIPE.streamCodec();
        private static final MapCodec<NinjaRecipe> CODEC = SHAPED.xmap(NinjaRecipe::new, r -> r.inner);
        private static final StreamCodec<RegistryFriendlyByteBuf, NinjaRecipe> NET = SHAPED_NET.map(NinjaRecipe::new, r -> r.inner);

        @Override
        public MapCodec<NinjaRecipe> codec() { return CODEC; }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, NinjaRecipe> streamCodec() { return NET; }
    }
}
