package com.refinedmods.refinedstorage.energy;

import com.refinedmods.refinedstorage.IntegrationTestRegistries;
import com.refinedmods.refinedstorage.RSBlocks;
import com.refinedmods.refinedstorage.RSBlockEntities;
import com.refinedmods.refinedstorage.RSItems;
import com.refinedmods.refinedstorage.inventory.player.PlayerSlot;
import com.refinedmods.refinedstorage.item.WirelessGridItem;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.item.InventoryStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import team.reborn.energy.api.EnergyStorage;
import team.reborn.energy.api.EnergyStorageUtil;
import team.reborn.energy.api.base.SimpleEnergyStorage;

import static org.junit.jupiter.api.Assertions.*;

class FabricItemEnergyIntegrationTest {
    private static WirelessGridItem item;

    @BeforeAll
    static void bootstrap() {
        IntegrationTestRegistries.initialize();
        item = RSItems.WIRELESS_GRID.get();
    }

    @Test
    void partialTransferAndFullRejectionWithRealContainerSlot() {
        int capacity = item.getEnergyCapacity();
        var container = new SimpleContainer(charged(capacity - 25));
        var storage = storage(container);
        var source = source(100);
        try (Transaction tx = Transaction.openOuter()) {
            assertEquals(25, EnergyStorageUtil.move(source, storage, Long.MAX_VALUE, tx));
            assertEquals(capacity, stored(container.getItem(0)));
            assertEquals(75, source.getAmount());
        }
        assertEquals(capacity - 25, stored(container.getItem(0)));
        assertEquals(100, source.getAmount());
        assertEquals(25, EnergyStorageUtil.move(source, storage, Long.MAX_VALUE, null));
        assertEquals(0, EnergyStorageUtil.move(source, storage, Long.MAX_VALUE, null));
        assertEquals(capacity, stored(container.getItem(0)));
        assertEquals(75, source.getAmount());
        assertEquals(1, container.getItem(0).getCount());
        assertEquals("unchanged", container.getItem(0).getTag().getString("Other"));
    }

    @Test
    void refusesEmptyReplacedAndOverstackedSlots() {
        var container = new SimpleContainer(charged(50));
        var stale = storage(container);
        var source = source(100);
        assertEquals(50, EnergyStorageUtil.move(stale, new SimpleEnergyStorage(100, 100, 100), 100, null));
        assertEquals(0, stored(container.getItem(0)));
        container.setItem(0, ItemStack.EMPTY);
        assertEquals(0, EnergyStorageUtil.move(source, stale, 100, null));
        assertTrue(container.getItem(0).isEmpty());
        container.setItem(0, new ItemStack(Items.DIAMOND));
        assertEquals(0, EnergyStorageUtil.move(source, stale, 100, null));
        assertTrue(container.getItem(0).is(Items.DIAMOND));
        container.setItem(0, charged(5));
        assertEquals(0, EnergyStorageUtil.move(source, stale, 100, null));
        assertEquals(5, stored(container.getItem(0)));
        container.getItem(0).setCount(2);
        assertEquals(0, EnergyStorageUtil.move(source, storage(container), 100, null));
        assertEquals(2, container.getItem(0).getCount());
        assertEquals(5, stored(container.getItem(0)));
        assertEquals(100, source.getAmount());
    }

    @Test
    void refusingTheReplacementRollsBackExtractionAndSource() {
        var original = charged(25);
        var container = new SimpleContainer(original, ItemStack.EMPTY) {
            @Override
            public boolean canPlaceItem(int slot, ItemStack stack) {
                return slot != 0;
            }
        };
        var source = source(100);
        assertEquals(0, EnergyStorageUtil.move(source, storage(container), 50, null));
        assertEquals(100, source.getAmount());
        assertSame(original, container.getItem(0));
        assertEquals(1, original.getCount());
        assertEquals(25, stored(original));
        assertTrue(container.getItem(1).isEmpty());
    }

    @Test
    void playerSlotWritesBackToOffhandAndDoesNotChargeAnIdenticalReplacement() {
        var inventory = new Inventory(null);
        var offhand = new PlayerSlot(Inventory.SLOT_OFFHAND);
        ItemStack original = charged(30);
        inventory.setItem(Inventory.SLOT_OFFHAND, original);
        var storage = offhand.findEnergy(inventory, original);
        assertNotNull(storage);
        try (Transaction tx = Transaction.openOuter()) {
            assertEquals(10, storage.extract(10, tx));
            tx.commit();
        }
        assertSame(original, inventory.getItem(Inventory.SLOT_OFFHAND));
        assertEquals(20, stored(original));
        var replacement = original.copy();
        inventory.setItem(Inventory.SLOT_OFFHAND, replacement);
        assertNull(offhand.findEnergy(inventory, original));
        assertEquals(20, stored(replacement));
        assertTrue(inventory.getItem(0).isEmpty());
    }

    @Test
    void controllerDropAndPlacementKeepLegacyIntAndExistingTransferLimit() {
        var original = new ControllerEnergy(100, 30, () -> {});
        var tag = new CompoundTag();
        tag.putInt("Energy", 55);
        original.load(tag);
        var loot = new ItemStack(RSBlocks.CONTROLLER.getBlocks()[0]);
        loot.getOrCreateTag().putString("Other", "unchanged");
        ItemStack drop = EnergyItems.initializeDrop(loot, original.input().getAmount());
        assertEquals(1, drop.getCount());
        assertEquals(55, stored(drop));
        assertEquals("unchanged", drop.getTag().getString("Other"));
        var placed = new ControllerEnergy(100, 30, () -> {});
        EnergyItems.applyPlacementCharge(drop, placed.input());
        placed.save(tag);
        assertTrue(tag.contains("Energy", Tag.TAG_INT));
        assertEquals(30, tag.getInt("Energy"));
        assertEquals(55, stored(drop)); // Vanilla, not the energy API, consumes the placed item.
    }

    @Test
    void sidedRegistrationAndPortableGridDropAndReloadDoNotNeedAWorld() {
        for (var controller : RSBlocks.CONTROLLER.getBlocks()) {
            assertNotNull(EnergyStorage.SIDED.getProvider(controller));
        }
        for (var controller : RSBlocks.CREATIVE_CONTROLLER.getBlocks()) {
            assertNotNull(EnergyStorage.SIDED.getProvider(controller));
        }
        for (var block : new com.refinedmods.refinedstorage.block.PortableGridBlock[] {
            RSBlocks.PORTABLE_GRID.get(), RSBlocks.CREATIVE_PORTABLE_GRID.get()
        }) {
            var state = block.defaultBlockState();
            var entityType = block == RSBlocks.PORTABLE_GRID.get() ? RSBlockEntities.PORTABLE_GRID.get()
                : RSBlockEntities.CREATIVE_PORTABLE_GRID.get();
            var entity = entityType.create(BlockPos.ZERO, state);
            assertNotNull(entity);
            var legacy = new CompoundTag();
            legacy.putInt("Energy", 40);
            entity.load(legacy);
            var provider = EnergyStorage.SIDED.getProvider(block);
            assertNotNull(provider);
            var port = provider.find(null, BlockPos.ZERO, state, entity, Direction.NORTH);
            assertSame(entity.getEnergyStorage(), port);
            assertEquals(40, port.getAmount());
            assertEquals(10, EnergyStorageUtil.move(source(10), port, 10, null));
            var saved = entity.saveWithoutMetadata();
            assertTrue(saved.contains("Energy", Tag.TAG_INT));
            assertEquals(50, saved.getInt("Energy"));
            var drop = entity.applyDataFromBlockEntityToItem(new ItemStack(block));
            assertEquals(50, stored(drop));
            assertEquals(1, drop.getCount());
            var placed = entityType.create(BlockPos.ZERO, state);
            assertNotNull(placed);
            EnergyItems.applyPlacementCharge(drop, placed.getEnergyStorage());
            assertEquals(50, placed.getEnergyStorage().getAmount());
            entity.load(saved);
            assertEquals(50, port.getAmount());
        }
    }

    @Test
    void registersEveryBuiltInBatteryThroughTheItemLookup() {
        for (var battery : new net.minecraft.world.item.Item[] {
            RSItems.PORTABLE_GRID.get(), RSItems.CREATIVE_PORTABLE_GRID.get(),
            RSItems.WIRELESS_GRID.get(), RSItems.CREATIVE_WIRELESS_GRID.get(),
            RSItems.WIRELESS_FLUID_GRID.get(), RSItems.CREATIVE_WIRELESS_FLUID_GRID.get(),
            RSItems.WIRELESS_CRAFTING_GRID.get(), RSItems.CREATIVE_WIRELESS_CRAFTING_GRID.get(),
            RSItems.WIRELESS_CRAFTING_MONITOR.get(), RSItems.CREATIVE_WIRELESS_CRAFTING_MONITOR.get()
        }) {
            var container = new SimpleContainer(new ItemStack(battery));
            assertEquals(10, EnergyStorageUtil.move(source(10), storage(container), 10, null));
            assertEquals(10, stored(container.getItem(0)));
        }
    }

    private static ItemStack charged(int energy) {
        var stack = new ItemStack(item);
        stack.getOrCreateTag().putInt("Energy", energy);
        stack.getTag().putString("Other", "unchanged");
        return stack;
    }

    private static int stored(ItemStack stack) {
        assertTrue(stack.getTag().contains("Energy", Tag.TAG_INT));
        return stack.getTag().getInt("Energy");
    }

    private static EnergyStorage storage(SimpleContainer container) {
        var slot = InventoryStorage.of(container, null).getSlot(0);
        return ContainerItemContext.ofSingleSlot(slot).find(EnergyStorage.ITEM);
    }

    private static SimpleEnergyStorage source(int amount) {
        var storage = new SimpleEnergyStorage(amount, amount, amount);
        storage.amount = amount;
        return storage;
    }
}
