package com.refinedmods.refinedstorage.apiimpl.network.item;

import com.refinedmods.refinedstorage.RS;
import com.refinedmods.refinedstorage.api.network.item.INetworkItemManager;
import com.refinedmods.refinedstorage.apiimpl.API;
import com.refinedmods.refinedstorage.apiimpl.network.grid.factory.WirelessFluidGridGridFactory;
import com.refinedmods.refinedstorage.inventory.player.PlayerSlot;
import com.refinedmods.refinedstorage.item.WirelessFluidGridItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public class WirelessFluidGridNetworkItem extends WirelessNetworkItem {
    public WirelessFluidGridNetworkItem(INetworkItemManager handler, Player player, ItemStack stack, PlayerSlot slot) {
        super(handler, player, stack, slot,
            () -> RS.SERVER_CONFIG.getWirelessFluidGrid().getUseEnergy() && ((WirelessFluidGridItem) stack.getItem()).getType() != WirelessFluidGridItem.Type.CREATIVE,
            () -> RS.SERVER_CONFIG.getWirelessFluidGrid().getOpenUsage());
    }

    @Override
    protected void openMenu(ServerPlayer player, ItemStack stack, PlayerSlot slot) {
        API.instance().getGridManager().openGrid(WirelessFluidGridGridFactory.ID, player, stack, slot);
    }
}
