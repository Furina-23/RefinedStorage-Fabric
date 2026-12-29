package com.refinedmods.refinedstorage;

import com.refinedmods.refinedstorage.apiimpl.API;
import com.refinedmods.refinedstorage.config.ClientConfig;
import com.refinedmods.refinedstorage.config.ServerConfig;
import com.refinedmods.refinedstorage.config.WirelessCraftingGridConfig;
import com.refinedmods.refinedstorage.network.NetworkHandler;

public final class RS {
    public static final String ID = "refinedstorage";
    public static final String NAME = "Refined Storage";

    public static final NetworkHandler NETWORK_HANDLER = new NetworkHandler();
    public static final ServerConfig SERVER_CONFIG = new ServerConfig();
    public static final WirelessCraftingGridConfig WIRELESS_CRAFTING_GRID_CONFIG = new WirelessCraftingGridConfig();
    public static final ClientConfig CLIENT_CONFIG = new ClientConfig();

    private RS() { }
}


