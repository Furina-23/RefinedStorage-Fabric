package com.refinedmods.refinedstorage.energy;

import com.refinedmods.refinedstorage.RSBlockEntities;
import com.refinedmods.refinedstorage.blockentity.ControllerBlockEntity;
import com.refinedmods.refinedstorage.blockentity.grid.portable.PortableGridBlockEntity;
import team.reborn.energy.api.EnergyStorage;

public final class FabricEnergyRegistration {
    private FabricEnergyRegistration() {
    }

    public static void register() {
        EnergyStorage.SIDED.registerForBlockEntities((blockEntity, direction) ->
            ((ControllerBlockEntity) blockEntity).getNetwork().getEnergyStorage(),
            RSBlockEntities.CONTROLLER.get(), RSBlockEntities.CREATIVE_CONTROLLER.get());
        EnergyStorage.SIDED.registerForBlockEntities((blockEntity, direction) ->
            ((PortableGridBlockEntity) blockEntity).getEnergyStorage(),
            RSBlockEntities.PORTABLE_GRID.get(), RSBlockEntities.CREATIVE_PORTABLE_GRID.get());
        EnergyItems.register();
    }
}
