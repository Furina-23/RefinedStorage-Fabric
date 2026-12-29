package com.refinedmods.refinedstorage.apiimpl.network.item;

import com.refinedmods.refinedstorage.RS;
import com.refinedmods.refinedstorage.RSContainerMenus;
import com.refinedmods.refinedstorage.api.network.item.INetworkItemManager;
import com.refinedmods.refinedstorage.blockentity.craftingmonitor.WirelessCraftingMonitor;
import com.refinedmods.refinedstorage.container.factory.CraftingMonitorMenuProvider;
import com.refinedmods.refinedstorage.inventory.player.PlayerSlot;
import com.refinedmods.refinedstorage.item.WirelessCraftingMonitorItem;
import com.refinedmods.refinedstorage.network.fabric.NetworkHooks;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public class WirelessCraftingMonitorNetworkItem extends WirelessNetworkItem {
    public WirelessCraftingMonitorNetworkItem(INetworkItemManager handler, Player player, ItemStack stack, PlayerSlot slot) {
        super(handler, player, stack, slot,
            () -> RS.SERVER_CONFIG.getWirelessCraftingMonitor().getUseEnergy() && ((WirelessCraftingMonitorItem) stack.getItem()).getType() != WirelessCraftingMonitorItem.Type.CREATIVE,
            () -> RS.SERVER_CONFIG.getWirelessCraftingMonitor().getOpenUsage());
    }

    @Override
    protected void openMenu(ServerPlayer player, ItemStack stack, PlayerSlot slot) {
        WirelessCraftingMonitor monitor = new WirelessCraftingMonitor(stack, player.getServer(), slot);
        NetworkHooks.openScreen(player,
            new CraftingMonitorMenuProvider(RSContainerMenus.WIRELESS_CRAFTING_MONITOR.get(), monitor, null),
            slot::writePlayerSlot);
    }

    @Override
    protected boolean requiresAutocraftingPermission() {
        return true;
    }
}
