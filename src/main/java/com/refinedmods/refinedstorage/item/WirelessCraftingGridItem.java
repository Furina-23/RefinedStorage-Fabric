package com.refinedmods.refinedstorage.item;

import com.refinedmods.refinedstorage.RS;
import com.refinedmods.refinedstorage.api.network.item.INetworkItem;
import com.refinedmods.refinedstorage.api.network.item.INetworkItemManager;
import com.refinedmods.refinedstorage.apiimpl.network.item.WirelessCraftingGridNetworkItem;
import com.refinedmods.refinedstorage.inventory.player.PlayerSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nonnull;

public class WirelessCraftingGridItem extends NetworkItem {
    // Save data and datapacks refer to this namespace even after Addons is removed.
    public static final String LEGACY_NAMESPACE = "refinedstorageaddons";

    public enum Type {
        NORMAL,
        CREATIVE
    }

    private final Type type;

    public WirelessCraftingGridItem(Type type) {
        super(
            new Item.Properties().stacksTo(1),
            type == Type.CREATIVE,
            () -> RS.WIRELESS_CRAFTING_GRID_CONFIG.getCapacity()
        );

        this.type = type;
    }

    public Type getType() {
        return type;
    }

    @Override
    @Nonnull
    public INetworkItem provide(INetworkItemManager handler, Player player, ItemStack stack, PlayerSlot slot) {
        return new WirelessCraftingGridNetworkItem(handler, player, stack, slot);
    }
}
