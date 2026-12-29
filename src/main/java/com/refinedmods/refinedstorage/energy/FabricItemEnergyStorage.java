package com.refinedmods.refinedstorage.energy;

import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.StoragePreconditions;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import team.reborn.energy.api.EnergyStorage;

/** A single energy item in its owning slot, with the original integer Energy tag. */
final class FabricItemEnergyStorage extends SnapshotParticipant<ItemVariant> implements EnergyStorage {
    private static final String NBT_ENERGY = "Energy";

    private final ContainerItemContext context;
    private final int capacity;
    private ItemVariant expected;

    FabricItemEnergyStorage(ItemStack stack, ContainerItemContext context, int capacity) {
        this.context = context;
        this.capacity = capacity;
        this.expected = ItemVariant.of(stack);
    }

    private boolean isCurrent() {
        return !expected.isBlank() && expected.equals(context.getItemVariant()) && context.getAmount() == 1;
    }

    @Override
    public boolean supportsInsertion() {
        return isCurrent();
    }

    @Override
    public boolean supportsExtraction() {
        return isCurrent();
    }

    @Override
    public long insert(long maxAmount, TransactionContext transaction) {
        return transfer(maxAmount, transaction, true);
    }

    @Override
    public long extract(long maxAmount, TransactionContext transaction) {
        return transfer(maxAmount, transaction, false);
    }

    private long transfer(long maxAmount, TransactionContext transaction, boolean insert) {
        StoragePreconditions.notNegative(maxAmount);
        if (!isCurrent()) {
            return 0;
        }
        int stored = readAmount();
        long transferred = Math.min(maxAmount, insert ? (long) capacity - stored : stored);
        if (transferred <= 0) {
            return 0;
        }

        ItemVariant original = expected;
        CompoundTag tag = original.copyNbt();
        if (tag == null) {
            tag = new CompoundTag();
        }
        tag.putInt(NBT_ENERGY, (int) (stored + (insert ? transferred : -transferred)));
        ItemVariant updated = ItemVariant.of(original.getItem(), tag);

        // Only the original slot may receive the updated item. Never let a context's
        // overflow policy redirect the item elsewhere (or drop it into the world).
        var slot = context.getMainSlot();
        try (Transaction nested = transaction.openNested()) {
            if (slot.extract(original, 1, nested) == 1 && slot.getAmount() == 0 && slot.isResourceBlank()
                && slot.insert(updated, 1, nested) == 1 && slot.getAmount() == 1 && updated.equals(slot.getResource())) {
                updateSnapshots(nested);
                expected = updated;
                nested.commit();
                return transferred;
            }
        }
        return 0;
    }

    private int readAmount() {
        CompoundTag tag = expected.getNbt();
        return tag == null ? 0 : Math.max(0, tag.getInt(NBT_ENERGY));
    }

    @Override
    public long getAmount() {
        return isCurrent() ? readAmount() : 0;
    }

    @Override
    public long getCapacity() {
        return isCurrent() ? capacity : 0;
    }

    @Override
    protected ItemVariant createSnapshot() {
        return expected;
    }

    @Override
    protected void readSnapshot(ItemVariant snapshot) {
        expected = snapshot;
    }
}
