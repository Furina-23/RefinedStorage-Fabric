package com.refinedmods.refinedstorage.apiimpl.network.item;

import com.google.gson.JsonParser;
import com.refinedmods.refinedstorage.IntegrationTestRegistries;
import com.refinedmods.refinedstorage.RS;
import com.refinedmods.refinedstorage.RSItems;
import com.refinedmods.refinedstorage.api.network.grid.GridType;
import com.refinedmods.refinedstorage.apiimpl.network.grid.factory.WirelessCraftingGridGridFactory;
import com.refinedmods.refinedstorage.blockentity.grid.WirelessCraftingGrid;
import com.refinedmods.refinedstorage.energy.EnergyItems;
import com.refinedmods.refinedstorage.inventory.player.PlayerSlot;
import com.refinedmods.refinedstorage.item.NetworkItem;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.item.PlayerInventoryStorage;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import team.reborn.energy.api.EnergyStorage;
import team.reborn.energy.api.EnergyStorageUtil;
import team.reborn.energy.api.base.SimpleEnergyStorage;

import java.nio.file.Files;

import static org.junit.jupiter.api.Assertions.*;

class WirelessCraftingGridIntegrationTest {
    @BeforeAll
    static void registerCore() {
        IntegrationTestRegistries.initialize();
    }

    @Test
    void loadsFormerAddonItemIdsAndRestoresBoundGridAndMatrix() throws Exception {
        assertFalse(FabricLoader.getInstance().isModLoaded("refinedstorageaddons"));
        var legacy = TagParser.parseTag("""
            {id:"refinedstorageaddons:wireless_crafting_grid",Count:1b,tag:{
                Energy:1024,Dimension:"minecraft:overworld",NodeX:12,NodeY:64,NodeZ:-10,
                Inventory_1:[{id:"minecraft:oak_planks",Count:3b,Slot:0},
                             {id:"minecraft:stick",Count:2b,Slot:8}]
            }}
            """);
        var stack = ItemStack.of(legacy);
        assertSame(RSItems.WIRELESS_CRAFTING_GRID.get(), stack.getItem());
        assertSame(RSItems.CREATIVE_WIRELESS_CRAFTING_GRID.get(), ItemStack.of(TagParser.parseTag(
            "{id:\"refinedstorageaddons:creative_wireless_crafting_grid\",Count:1b}")).getItem());
        assertEquals(RSItems.WIRELESS_CRAFTING_GRID.getId(), WirelessCraftingGridGridFactory.ID);
        assertTrue(NetworkItem.isValid(stack));
        assertEquals(Level.OVERWORLD, NetworkItem.getDimension(stack));
        assertEquals(-10, NetworkItem.getZ(stack));
        assertEquals(1024, EnergyItems.view(stack).getAmount());

        var grid = new WirelessCraftingGrid(stack, null, null, new PlayerSlot(3));
        assertEquals(GridType.CRAFTING, grid.getGridType());
        assertEquals(9, grid.getCraftingMatrix().getContainerSize());
        assertTrue(grid.getCraftingMatrix().getItem(0).is(Items.OAK_PLANKS));
        assertEquals(3, grid.getCraftingMatrix().getItem(0).getCount());
        assertTrue(grid.getCraftingMatrix().getItem(8).is(Items.STICK));
        assertEquals(2, grid.getCraftingMatrix().getItem(8).getCount());
        assertEquals(legacy, stack.save(new net.minecraft.nbt.CompoundTag()));
    }

    @Test
    void coreRecipeMakesTheRegisteredTerminal() throws Exception {
        var id = new ResourceLocation("refinedstorageaddons", "wireless_crafting_grid");
        var mod = FabricLoader.getInstance().getModContainer(RS.ID).orElseThrow();
        var path = mod.findPath("data/refinedstorageaddons/recipes/wireless_crafting_grid.json").orElseThrow();
        var recipe = RecipeSerializer.SHAPED_RECIPE.fromJson(id, JsonParser.parseString(Files.readString(path)).getAsJsonObject());
        var result = recipe.getResultItem(net.minecraft.core.RegistryAccess.EMPTY);
        assertTrue(result.is(RSItems.WIRELESS_CRAFTING_GRID.get()));
        assertEquals(1, result.getCount());
    }

    @Test
    void chargingAndOpeningUseTheSameActualSlot() {
        var item = RSItems.WIRELESS_CRAFTING_GRID.get();
        var inventory = new Inventory(null);
        var stack = new ItemStack(item);
        inventory.setItem(3, stack);
        var session = (WirelessCraftingGridNetworkItem) item.provide(null, null, stack, new PlayerSlot(3));
        int openUsage = RS.WIRELESS_CRAFTING_GRID_CONFIG.getOpenUsage();
        assertFalse(session.hasOpenEnergy(inventory));

        var charge = ContainerItemContext.ofSingleSlot(PlayerInventoryStorage.of(inventory).getSlot(3)).find(EnergyStorage.ITEM);
        var battery = new SimpleEnergyStorage(openUsage + 20, openUsage + 20, openUsage + 20);
        battery.amount = openUsage + 20;
        assertEquals(openUsage, EnergyStorageUtil.move(battery, charge, openUsage, null));
        assertFalse(session.hasOpenEnergy(inventory));
        assertEquals(20, EnergyStorageUtil.move(battery, charge, 20, null));
        assertTrue(session.hasOpenEnergy(inventory));
        assertTrue(session.hasEnergyAfterDrain(inventory, openUsage));
        assertSame(stack, inventory.getItem(3));
        assertEquals(20, EnergyItems.view(stack).getAmount());

        var replacement = stack.copy();
        inventory.setItem(3, replacement);
        assertFalse(session.hasEnergyAfterDrain(inventory, 7));
        assertEquals(20, EnergyItems.view(replacement).getAmount());
    }

    @Test
    void creativeTerminalDoesNotUseEnergy() {
        var item = RSItems.CREATIVE_WIRELESS_CRAFTING_GRID.get();
        var inventory = new Inventory(null);
        var stack = new ItemStack(item);
        inventory.setItem(Inventory.SLOT_OFFHAND, stack);
        var session = (WirelessCraftingGridNetworkItem) item.provide(null, null, stack, new PlayerSlot(Inventory.SLOT_OFFHAND));
        assertTrue(session.hasOpenEnergy(inventory));
        assertTrue(session.hasEnergyAfterDrain(inventory, 30));
        assertEquals(0, EnergyItems.view(stack).getAmount());
    }
}
