package com.refinedmods.refinedstorage.screen.grid;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GridStorageSlotTest {
    @Test
    void findsTheDisplayedSlotAndItsLocalPosition() {
        assertEquals(new GridStorageSlot(0, 8, 19), GridStorageSlot.find(8, 19, 3, 0, 27).orElseThrow());
        assertEquals(new GridStorageSlot(26, 152, 55), GridStorageSlot.find(167.9, 70.9, 3, 0, 27).orElseThrow());
    }

    @Test
    void scrollingChangesTheStackIndexButNotItsScreenPosition() {
        assertEquals(new GridStorageSlot(10, 26, 37), GridStorageSlot.find(30, 39, 3, 0, 41).orElseThrow());
        assertEquals(new GridStorageSlot(28, 26, 37), GridStorageSlot.find(30, 39, 3, 2, 41).orElseThrow());
    }

    @Test
    void ignoresGapsAndCoordinatesOutsideVisibleRows() {
        assertTrue(GridStorageSlot.find(24.5, 20, 3, 0, 36).isEmpty());
        assertTrue(GridStorageSlot.find(10, 36, 3, 0, 36).isEmpty());
        assertTrue(GridStorageSlot.find(7.9, 20, 3, 0, 36).isEmpty());
        assertTrue(GridStorageSlot.find(170, 20, 3, 0, 36).isEmpty());
        assertTrue(GridStorageSlot.find(10, 73, 3, 0, 36).isEmpty());
    }

    @Test
    void ignoresEmptyCellsIncludingAtTheEndOfAScrolledList() {
        assertTrue(GridStorageSlot.find(8, 19, 3, 0, 0).isEmpty());
        assertEquals(new GridStorageSlot(18, 8, 19), GridStorageSlot.find(8, 19, 3, 2, 19).orElseThrow());
        assertTrue(GridStorageSlot.find(27, 19, 3, 2, 19).isEmpty());
    }
}
