package com.refinedmods.refinedstorage;

import com.refinedmods.refinedstorage.energy.FabricEnergyRegistration;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;

/** In-process registry setup shared by tests; no server, client, or level is created. */
public final class IntegrationTestRegistries {
    private static boolean initialized;

    private IntegrationTestRegistries() {
    }

    public static synchronized void initialize() {
        if (!initialized) {
            SharedConstants.tryDetectVersion();
            Bootstrap.bootStrap();
            RSBlocks.register();
            RSItems.register();
            RSBlockEntities.register();
            FabricEnergyRegistration.register();
            initialized = true;
        }
    }
}
