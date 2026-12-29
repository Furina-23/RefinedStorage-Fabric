package com.refinedmods.refinedstorage.energy;

import com.refinedmods.refinedstorage.item.EnergyItem;
import com.refinedmods.refinedstorage.item.blockitem.EnergyBlockItem;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.item.InventoryStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import team.reborn.energy.api.EnergyStorage;

import javax.annotation.Nullable;

public final class EnergyItems {
    private EnergyItems() {
    }

    public static void register() {
        // Also covers addon items deriving from these base classes, regardless of entrypoint order.
        EnergyStorage.ITEM.registerFallback((stack, context) -> {
            if (stack.getItem() instanceof EnergyItem item) {
                return new FabricItemEnergyStorage(stack, context, item.getEnergyCapacity());
            }
            if (stack.getItem() instanceof EnergyBlockItem item) {
                return new FabricItemEnergyStorage(stack, context, item.getEnergyCapacity());
            }
            return null;
        });
    }

    /** Read only; the snapshot cannot write to the inventory. */
    public static EnergyStorage view(ItemStack stack) {
        if (stack.isEmpty()) {
            return EnergyStorage.EMPTY;
        }
        // Preserve the per-item display even when looking at a stack from an old save.
        EnergyStorage storage = ContainerItemContext.withConstant(ItemVariant.of(stack), 1).find(EnergyStorage.ITEM);
        return storage == null ? EnergyStorage.EMPTY : storage;
    }

    /** Vanilla consumes the placed stack; transfer only its saved charge into the new block. */
    public static void applyPlacementCharge(ItemStack stack, @Nullable EnergyStorage target) {
        if (target != null) {
            long amount = view(stack).getAmount();
            if (amount > 0) {
                try (Transaction tx = Transaction.openOuter()) {
                    target.insert(amount, tx);
                    tx.commit();
                }
            }
        }
    }

    /** Initialize the actual loot output before it is returned to vanilla. Never used on held items. */
    public static ItemStack initializeDrop(ItemStack stack, long amount) {
        if (stack.isEmpty() || amount <= 0) {
            return stack;
        }
        var output = new SimpleContainer(stack);
        var context = ContainerItemContext.ofSingleSlot(InventoryStorage.of(output, null).getSlot(0));
        var storage = context.find(EnergyStorage.ITEM);
        if (storage != null) {
            try (Transaction tx = Transaction.openOuter()) {
                storage.insert(amount, tx);
                tx.commit();
            }
        }
        return output.getItem(0);
    }
}
