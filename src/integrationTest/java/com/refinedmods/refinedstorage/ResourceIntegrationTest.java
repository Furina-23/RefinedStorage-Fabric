package com.refinedmods.refinedstorage;

import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.metadata.ModDependency;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ResourceIntegrationTest {
    @Test
    void fabricMetadataAndCoreRecipeArePackagedTogether() throws IOException {
        String metadata = read("fabric.mod.json");
        String recipe = read("data/refinedstorage/recipes/1k_storage_disk.json");

        assertTrue(metadata.contains("\"id\": \"refinedstorage\""));
        assertTrue(metadata.contains("com.refinedmods.refinedstorage.fabric.RefinedStorageFabric"));
        assertTrue(metadata.contains("\"minecraft\": \"~1.20.1\""));
        assertTrue(recipe.contains("\"result\""));
        assertTrue(recipe.contains("refinedstorage:1k_storage_disk"));
    }

    @Test
    void jeiPluginIsDiscoverableOnlyViaJeiAndRsLoadsWithoutIt() throws IOException {
        var metadata = JsonParser.parseString(read("fabric.mod.json")).getAsJsonObject();
        var entrypoints = metadata.getAsJsonObject("entrypoints");
        String plugin = "com.refinedmods.refinedstorage.integration.jei.RSJeiPlugin";
        assertEquals(plugin, entrypoints.getAsJsonArray("jei_mod_plugin").get(0).getAsString());
        for (String entrypoint : entrypoints.keySet()) {
            if (!entrypoint.equals("jei_mod_plugin")) {
                assertFalse(entrypoints.get(entrypoint).toString().contains(plugin));
            }
        }
        assertFalse(metadata.getAsJsonObject("depends").has("jei"));
        assertFalse(FabricLoader.getInstance().isModLoaded("jei"));
        assertTrue(FabricLoader.getInstance().isModLoaded("refinedstorage"));
        assertTrue(getClass().getClassLoader().getResource(plugin.replace('.', '/') + ".class") != null);
    }

    @Test
    void coreShipsAddonModelsAndPreventsDuplicateRegistration() throws Exception {
        var mod = FabricLoader.getInstance().getModContainer("refinedstorage").orElseThrow();
        var addonRules = mod.getMetadata().getDependencies().stream()
            .filter(dependency -> dependency.getModId().equals("refinedstorageaddons"))
            .map(ModDependency::getKind).toList();
        assertEquals(java.util.List.of(ModDependency.Kind.BREAKS), addonRules);

        var prefix = "assets/refinedstorageaddons/";
        for (String item : new String[]{"wireless_crafting_grid", "creative_wireless_crafting_grid"}) {
            var model = JsonParser.parseString(read(prefix + "models/item/" + item + ".json")).getAsJsonObject();
            var connected = model.getAsJsonArray("overrides").get(1).getAsJsonObject();
            assertEquals(1, connected.getAsJsonObject("predicate").get("refinedstorageaddons:connected").getAsInt());
            assertEquals("refinedstorageaddons:item/wireless_crafting_grid_connected", connected.get("model").getAsString());
        }
        for (String state : new String[]{"connected", "disconnected"}) {
            assertTrue(mod.findPath(prefix + "textures/item/wireless_crafting_grid_" + state + ".png").isPresent());
        }
    }

    private static String read(String resource) throws IOException {
        var mod = FabricLoader.getInstance().getModContainer("refinedstorage").orElseThrow();
        return Files.readString(mod.findPath(resource).orElseThrow(() -> new IOException("Missing packaged resource: " + resource)));
    }
}
