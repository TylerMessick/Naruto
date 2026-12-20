package com.tylermessick.shinobipath.compat.jei;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.gear.GearReg;
import com.tylermessick.shinobipath.gear.NinjaRecipe;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.drawable.IDrawableStatic;
import mezz.jei.api.gui.ingredient.ICraftingGridHelper;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;

import java.util.ArrayList;
import java.util.List;

/**
 * JEI (optional): Ninja Workbench recipes get their own page with the workbench as the station, since they don't show in
 * the plain crafting table's pages. Chakra metal smelting and blasting already show in JEI's own furnace pages.
 */
@JeiPlugin
public final class ShinobiJeiPlugin implements IModPlugin {
    static final RecipeType<NinjaRecipe> NINJA = RecipeType.create(ShinobiPath.MOD_ID, "ninja_workbench", NinjaRecipe.class);

    @Override
    public ResourceLocation getPluginUid() { return ShinobiPath.id("jei"); }

    @Override
    public void registerCategories(IRecipeCategoryRegistration r) {
        r.addRecipeCategories(new Category(r.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration r) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        List<NinjaRecipe> out = new ArrayList<>();
        for (RecipeHolder<?> h : level.getRecipeManager().getRecipes()) if (h.value() instanceof NinjaRecipe n) out.add(n);
        r.addRecipes(NINJA, out);
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration r) {
        r.addRecipeCatalysts(NINJA, GearReg.NINJA_WORKBENCH.get());
    }

    static final class Category implements IRecipeCategory<NinjaRecipe> {
        private final IDrawable icon;
        private final IDrawableStatic arrow;
        private final IGuiHelper gui;

        Category(IGuiHelper gui) {
            this.gui = gui;
            this.icon = gui.createDrawableItemStack(new ItemStack(GearReg.NINJA_WORKBENCH.get()));
            this.arrow = gui.getRecipeArrow();
        }

        @Override public RecipeType<NinjaRecipe> getRecipeType() { return NINJA; }
        @Override public Component getTitle() { return Component.translatable("block.shinobipath.ninja_workbench"); }
        @Override public IDrawable getIcon() { return icon; }
        @Override public int getWidth() { return 116; }
        @Override public int getHeight() { return 54; }

        @Override
        public void setRecipe(IRecipeLayoutBuilder b, NinjaRecipe r, IFocusGroup focuses) {
            ICraftingGridHelper grid = gui.createCraftingGridHelper();
            List<List<ItemStack>> inputs = new ArrayList<>();
            for (Ingredient i : r.getIngredients()) inputs.add(List.of(i.getItems()));
            grid.createAndSetInputs(b, VanillaTypes.ITEM_STACK, inputs, r.width(), r.height());
            var level = Minecraft.getInstance().level;
            ItemStack result = level == null ? ItemStack.EMPTY : r.getResultItem(level.registryAccess());
            grid.createAndSetOutputs(b, VanillaTypes.ITEM_STACK, List.of(result));
        }

        @Override
        public void draw(NinjaRecipe r, IRecipeSlotsView slots, GuiGraphics g, double mx, double my) {
            arrow.draw(g, 61, 19);
        }
    }
}
