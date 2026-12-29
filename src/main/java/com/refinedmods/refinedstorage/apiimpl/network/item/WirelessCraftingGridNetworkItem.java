package com.refinedmods.refinedstorage.apiimpl.network.item;

import com.refinedmods.refinedstorage.RS;
import com.refinedmods.refinedstorage.api.network.item.INetworkItemManager;
import com.refinedmods.refinedstorage.apiimpl.API;
import com.refinedmods.refinedstorage.apiimpl.network.grid.factory.WirelessCraftingGridGridFactory;
import com.refinedmods.refinedstorage.inventory.player.PlayerSlot;
import com.refinedmods.refinedstorage.item.WirelessCraftingGridItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public class WirelessCraftingGridNetworkItem extends WirelessNetworkItem {
    public WirelessCraftingGridNetworkItem(INetworkItemManager handler, Player player, ItemStack stack, PlayerSlot slot) {
        super(handler, player, stack, slot,
            () -> RS.WIRELESS_CRAFTING_GRID_CONFIG.getUseEnergy() && ((WirelessCraftingGridItem) stack.getItem()).getType() != WirelessCraftingGridItem.Type.CREATIVE,
            () -> RS.WIRELESS_CRAFTING_GRID_CONFIG.getOpenUsage());
    }

    @Override
    protected void openMenu(ServerPlayer player, ItemStack stack, PlayerSlot slot) {
        API.instance().getGridManager().openGrid(WirelessCraftingGridGridFactory.ID, player, stack, slot);
    }
}
