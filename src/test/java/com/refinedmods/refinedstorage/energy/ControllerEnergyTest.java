package com.refinedmods.refinedstorage.energy;

import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import org.junit.jupiter.api.Test;
import team.reborn.energy.api.EnergyStorageUtil;
import team.reborn.energy.api.base.SimpleEnergyStorage;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class ControllerEnergyTest {
    @Test
    void inputLimitFullRejectionAndPrivateConsumption() {
        var changes = new AtomicInteger();
        var controller = new ControllerEnergy(100, 30, changes::incrementAndGet);
        var port = controller.input();
        var source = new SimpleEnergyStorage(200, 200, 200);
        source.amount = 200;
        assertTrue(port.supportsInsertion());
        assertFalse(port.supportsExtraction());
        assertEquals(30, EnergyStorageUtil.move(source, port, Long.MAX_VALUE, null));
        assertEquals(170, source.getAmount());
        assertEquals(0, EnergyStorageUtil.move(port, source, 100, null));
        assertEquals(30, port.getAmount());

        controller.tick(false, 7);
        assertEquals(23, port.getAmount());
        controller.tick(false, 500);
        assertEquals(0, port.getAmount());
        // The creative and energy-disabled paths refill without applying the external input limit.
        controller.tick(true, 500);
        assertEquals(100, port.getAmount());
        assertEquals(0, EnergyStorageUtil.move(source, port, Long.MAX_VALUE, null));
        assertEquals(170, source.getAmount());
        assertEquals(4, changes.get());
    }

    @Test
    void loadsAndSavesLegacyIntAndCommitsOnlySuccessfulChanges() {
        var changes = new AtomicInteger();
        var controller = new ControllerEnergy(100, 30, changes::incrementAndGet);
        var port = controller.input();
        var tag = new CompoundTag();
        tag.putInt("Energy", 88);
        tag.putString("Other", "preserved");
        controller.load(tag);
        try (Transaction outer = Transaction.openOuter()) {
            try (Transaction nested = outer.openNested()) {
                assertEquals(12, port.insert(Long.MAX_VALUE, nested));
                assertEquals(0, port.insert(1, nested));
                nested.commit();
            }
            assertEquals(100, port.getAmount());
            assertThrows(IllegalArgumentException.class, () -> port.insert(-1, outer));
        }
        assertEquals(88, port.getAmount());
        assertEquals(0, changes.get());
        controller.tick(false, 8);
        controller.save(tag);
        assertTrue(tag.contains("Energy", Tag.TAG_INT));
        assertEquals(80, tag.getInt("Energy"));
        assertEquals("preserved", tag.getString("Other"));
    }
}
