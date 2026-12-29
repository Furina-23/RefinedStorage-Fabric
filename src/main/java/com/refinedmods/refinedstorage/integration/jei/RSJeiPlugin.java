package com.refinedmods.refinedstorage.integration.jei;

import com.refinedmods.refinedstorage.RS;
import com.refinedmods.refinedstorage.screen.grid.GridScreen;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.runtime.IClickableIngredient;
import mezz.jei.api.runtime.IIngredientManager;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.Optional;

public final class RSJeiPlugin implements IModPlugin {
    private static final ResourceLocation ID = new ResourceLocation(RS.ID, "plugin");

    @Override
    public ResourceLocation getPluginUid() {
        return ID;
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        IIngredientManager ingredients = registration.getJeiHelpers().getIngredientManager();
        registration.addGuiContainerHandler(GridScreen.class, new GridHandler(ingredients));
    }

    private record GridHandler(IIngredientManager ingredients) implements IGuiContainerHandler<GridScreen> {
        @Override
        public Optional<IClickableIngredient<?>> getClickableIngredientUnderMouse(GridScreen screen, double mouseX, double mouseY) {
            return screen.getHoveredStorageItem(mouseX, mouseY)
                .flatMap(hovered -> ingredients.createTypedIngredient(VanillaTypes.ITEM_STACK, hovered.stack())
                    .map(ingredient -> new ClickableItem(ingredient, hovered.area())));
        }
    }

    private record ClickableItem(ITypedIngredient<ItemStack> ingredient, Rect2i area) implements IClickableIngredient<ItemStack> {
        @Override
        public ITypedIngredient<ItemStack> getTypedIngredient() {
            return ingredient;
        }

        @Override
        public Rect2i getArea() {
            return area;
        }
    }
}
