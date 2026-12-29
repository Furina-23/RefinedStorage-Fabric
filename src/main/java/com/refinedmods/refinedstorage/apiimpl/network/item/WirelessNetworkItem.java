package com.refinedmods.refinedstorage.apiimpl.network.item;

import com.refinedmods.refinedstorage.api.network.INetwork;
import com.refinedmods.refinedstorage.api.network.item.INetworkItem;
import com.refinedmods.refinedstorage.api.network.item.INetworkItemManager;
import com.refinedmods.refinedstorage.api.network.security.Permission;
import com.refinedmods.refinedstorage.inventory.player.PlayerSlot;
import com.refinedmods.refinedstorage.util.LevelUtils;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import team.reborn.energy.api.EnergyStorage;

import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;

/** Shared wireless item session. The opening stack is an identity check, never a write target. */
public abstract class WirelessNetworkItem implements INetworkItem {
    private final INetworkItemManager handler;
    private final Player player;
    private final ItemStack openingStack;
    private final PlayerSlot slot;
    private final BooleanSupplier usesEnergy;
    private final IntSupplier openUsage;

    protected WirelessNetworkItem(INetworkItemManager handler, Player player, ItemStack stack, PlayerSlot slot,
                                  BooleanSupplier usesEnergy, IntSupplier openUsage) {
        this.handler = handler;
        this.player = player;
        this.openingStack = stack;
        this.slot = slot;
        this.usesEnergy = usesEnergy;
        this.openUsage = openUsage;
    }

    @Override
    public Player getPlayer() {
        return player;
    }

    @Override
    public boolean onOpen(INetwork network) {
        if (!slot.containsSingle(player.getInventory(), openingStack)) {
            return false;
        }
        if (!hasOpenEnergy(player.getInventory())) {
            sendOutOfEnergyMessage();
            return false;
        }
        if (!network.getSecurityManager().hasPermission(Permission.MODIFY, player)
            || (requiresAutocraftingPermission() && !network.getSecurityManager().hasPermission(Permission.AUTOCRAFTING, player))) {
            LevelUtils.sendNoPermissionMessage(player);
            return false;
        }

        openMenu((ServerPlayer) player, openingStack, slot);
        drainEnergy(openUsage.getAsInt());
        return slot.containsSingle(player.getInventory(), openingStack);
    }

    protected abstract void openMenu(ServerPlayer player, ItemStack stack, PlayerSlot slot);

    protected boolean requiresAutocraftingPermission() {
        return false;
    }

    @Override
    public void drainEnergy(int energy) {
        if (!slot.containsSingle(player.getInventory(), openingStack)) {
            close();
            return;
        }
        if (!hasEnergyAfterDrain(player.getInventory(), energy)) {
            close();
            sendOutOfEnergyMessage();
        }
    }

    final boolean hasOpenEnergy(Inventory inventory) {
        if (!usesEnergy.getAsBoolean()) {
            return true;
        }
        EnergyStorage storage = slot.findEnergy(inventory, openingStack);
        return storage != null && storage.getAmount() > openUsage.getAsInt();
    }

    final boolean hasEnergyAfterDrain(Inventory inventory, int energy) {
        if (!usesEnergy.getAsBoolean()) {
            return true;
        }
        EnergyStorage storage = slot.findEnergy(inventory, openingStack);
        if (storage == null) {
            return false;
        }
        try (Transaction tx = Transaction.openOuter()) {
            storage.extract(energy, tx);
            tx.commit();
        }
        return storage.getAmount() > 0;
    }

    private void close() {
        handler.close(player);
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.closeContainer();
        }
    }

    private void sendOutOfEnergyMessage() {
        player.sendSystemMessage(Component.translatable("misc.refinedstorage.network_item.out_of_energy", openingStack.getItem().getDescription()));
    }
}
