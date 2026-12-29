package com.refinedmods.refinedstorage.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class WirelessCraftingGridConfigTest {
    @TempDir
    Path configDir;

    @Test
    void retainsTheStandaloneAddonsDefaults() {
        var config = new WirelessCraftingGridConfig();
        config.load(configDir);
        assertTrue(config.getUseEnergy());
        assertEquals(3200, config.getCapacity());
        assertEquals(30, config.getOpenUsage());
        assertEquals(1, config.getCraftUsage());
        assertEquals(10, config.getClearUsage());
    }

    @Test
    void readsExistingAddonsSettingsWithoutChangingTheFileName() throws IOException {
        var legacyPath = configDir.resolve("refinedstorageaddons-server.json");
        Files.writeString(legacyPath, """
            {"wirelessCraftingGrid": {
              "useEnergy": false, "capacity": 8000, "openUsage": 40, "craftUsage": 2, "clearUsage": 11
            }}
            """);

        var config = new WirelessCraftingGridConfig();
        config.load(configDir);
        assertFalse(config.getUseEnergy());
        assertEquals(8000, config.getCapacity());
        assertEquals(40, config.getOpenUsage());
        assertEquals(2, config.getCraftUsage());
        assertEquals(11, config.getClearUsage());
        assertTrue(Files.isRegularFile(legacyPath));
    }
}
