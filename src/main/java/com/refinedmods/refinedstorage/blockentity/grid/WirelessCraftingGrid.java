package com.refinedmods.refinedstorage.blockentity.grid;

import com.refinedmods.refinedstorage.RS;
import com.refinedmods.refinedstorage.api.network.INetwork;
import com.refinedmods.refinedstorage.api.network.grid.GridType;
import com.refinedmods.refinedstorage.api.network.grid.ICraftingGridListener;
import com.refinedmods.refinedstorage.api.network.security.Permission;
import com.refinedmods.refinedstorage.api.util.Action;
import com.refinedmods.refinedstorage.api.util.IStackList;
import com.refinedmods.refinedstorage.apiimpl.API;
import com.refinedmods.refinedstorage.inventory.player.PlayerSlot;
import com.refinedmods.refinedstorage.util.StackUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.Set;

public class WirelessCraftingGrid extends WirelessGrid {
    private static final int CRAFTING_MATRIX_NBT_ID = 1;

    @Nullable
    private final MinecraftServer server;
    private final Level level;
    private final Set<ICraftingGridListener> listeners = new HashSet<>();
    private boolean loadingMatrix = true;
    private boolean queuedSave;

    private final AbstractContainerMenu craftingMenu = new AbstractContainerMenu(null, 0) {
        @Override
        public boolean stillValid(Player player) {
            return false;
        }

        @Override
        public ItemStack quickMoveStack(Player player, int index) {
            return ItemStack.EMPTY;
        }

        @Override
        public void slotsChanged(Container container) {
            if (server != null && !loadingMatrix) {
                onCraftingMatrixChanged();
            }
        }
    };
    private CraftingRecipe currentRecipe;
    private final CraftingContainer craftingContainer = new TransientCraftingContainer(craftingMenu, 3, 3) {
        @Override
        public void setChanged() {
            super.setChanged();
            if (!loadingMatrix && !queuedSave && server != null) {
                queuedSave = true;
                server.execute(() -> {
                    saveMatrix();
                    queuedSave = false;
                });
            }
        }
    };
    private final ResultContainer craftingResultContainer = new ResultContainer();

    public WirelessCraftingGrid(ItemStack stack, Level level, @Nullable MinecraftServer server, PlayerSlot slot) {
        super(stack, server, slot);

        this.server = server;
        this.level = level;

        if (stack.hasTag()) {
            StackUtils.readItems(craftingContainer, CRAFTING_MATRIX_NBT_ID, stack.getTag());
        }
        loadingMatrix = false;
        if (server != null) {
            updateCraftingResult();
        }
    }

    @Override
    public Component getTitle() {
        return Component.translatable("gui.refinedstorage.crafting_grid");
    }

    @Override
    public GridType getGridType() {
        return GridType.CRAFTING;
    }

    @Override
    public CraftingContainer getCraftingMatrix() {
        return craftingContainer;
    }

    @Override
    public ResultContainer getCraftingResult() {
        return craftingResultContainer;
    }

    @Override
    public void onCraftingMatrixChanged() {
        if (server == null || loadingMatrix) {
            return;
        }
        updateCraftingResult();
        saveMatrix();
        listeners.forEach(ICraftingGridListener::onCraftingMatrixChanged);
    }

    private void saveMatrix() {
        StackUtils.writeItems(craftingContainer, CRAFTING_MATRIX_NBT_ID, getStack().getOrCreateTag());
    }

    private void updateCraftingResult() {
        if (currentRecipe == null || !currentRecipe.matches(craftingContainer, level)) {
            currentRecipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, craftingContainer, level).orElse(null);
        }
        if (currentRecipe == null) {
            craftingResultContainer.setItem(0, ItemStack.EMPTY);
        } else {
            craftingResultContainer.setItem(0, currentRecipe.assemble(craftingContainer, level.registryAccess()));
        }
    }

    @Override
    public void onCrafted(Player player, @Nullable IStackList<ItemStack> availableItems, @Nullable IStackList<ItemStack> usedItems) {
        if (currentRecipe == null) {
            return;
        }
        API.instance().getCraftingGridBehavior().onCrafted(this, currentRecipe, player, availableItems, usedItems);

        INetwork network = getNetwork();

        if (network != null) {
            network.getNetworkItemManager().drainEnergy(player, RS.WIRELESS_CRAFTING_GRID_CONFIG.getCraftUsage());
        }
    }

    @Override
    public void onClear(Player player) {
        INetwork network = getNetwork();

        if (network != null && network.getSecurityManager().hasPermission(Permission.INSERT, player)) {
            for (int i = 0; i < craftingContainer.getContainerSize(); ++i) {
                ItemStack slot = craftingContainer.getItem(i);

                if (!slot.isEmpty()) {
                    craftingContainer.setItem(i, network.insertItem(slot, slot.getCount(), Action.PERFORM));

                    network.getItemStorageTracker().changed(player, slot.copy());
                }
            }

            network.getNetworkItemManager().drainEnergy(player, RS.WIRELESS_CRAFTING_GRID_CONFIG.getClearUsage());
        }
    }

    @Override
    public void onCraftedShift(Player player) {
        API.instance().getCraftingGridBehavior().onCraftedShift(this, player);
    }

    @Override
    public void onRecipeTransfer(Player player, ItemStack[][] recipe) {
        API.instance().getCraftingGridBehavior().onRecipeTransfer(this, player, recipe);
    }

    @Override
    public void addCraftingListener(ICraftingGridListener listener) {
        listeners.add(listener);
    }

    @Override
    public void removeCraftingListener(ICraftingGridListener listener) {
        listeners.remove(listener);
    }
}
