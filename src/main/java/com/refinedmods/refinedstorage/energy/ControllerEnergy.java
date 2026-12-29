package com.refinedmods.refinedstorage.energy;

import net.fabricmc.fabric.api.transfer.v1.storage.StoragePreconditions;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.minecraft.nbt.CompoundTag;
import team.reborn.energy.api.EnergyStorage;
import team.reborn.energy.api.base.SimpleEnergyStorage;

/** A controller's private TRE storage and its input-only port. */
public final class ControllerEnergy {
    private static final String NBT_ENERGY = "Energy";

    private final SimpleEnergyStorage storage;
    private final EnergyStorage input;

    public ControllerEnergy(int capacity, int maxInput, Runnable onChanged) {
        storage = new SimpleEnergyStorage(capacity, Integer.MAX_VALUE, Integer.MAX_VALUE) {
            @Override
            protected void onFinalCommit() {
                onChanged.run();
            }
        };
        input = new EnergyStorage() {
            @Override
            public boolean supportsInsertion() {
                return maxInput > 0;
            }

            @Override
            public long insert(long maxAmount, TransactionContext transaction) {
                StoragePreconditions.notNegative(maxAmount);
                return storage.insert(Math.min(maxInput, maxAmount), transaction);
            }

            @Override
            public boolean supportsExtraction() {
                return false;
            }

            @Override
            public long extract(long maxAmount, TransactionContext transaction) {
                StoragePreconditions.notNegative(maxAmount);
                return 0;
            }

            @Override
            public long getAmount() {
                return storage.getAmount();
            }

            @Override
            public long getCapacity() {
                return storage.getCapacity();
            }
        };
    }

    public EnergyStorage input() {
        return input;
    }

    public void tick(boolean refill, int usage) {
        try (Transaction tx = Transaction.openOuter()) {
            if (refill) {
                if (storage.getAmount() > storage.getCapacity()) {
                    storage.extract(storage.getAmount() - storage.getCapacity(), tx);
                } else {
                    storage.insert(storage.getCapacity() - storage.getAmount(), tx);
                }
            } else {
                storage.extract(usage, tx);
            }
            tx.commit();
        }
    }

    public void load(CompoundTag tag) {
        if (tag.contains(NBT_ENERGY)) {
            storage.amount = tag.getInt(NBT_ENERGY);
        }
    }

    public void save(CompoundTag tag) {
        tag.putInt(NBT_ENERGY, (int) storage.getAmount());
    }
}
