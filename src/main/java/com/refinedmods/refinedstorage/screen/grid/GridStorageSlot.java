package com.refinedmods.refinedstorage.screen.grid;

import java.util.Optional;

record GridStorageSlot(int index, int x, int y) {
    static final int LEFT = 8;
    static final int TOP = 19;
    static final int COLUMNS = 9;
    static final int PITCH = 18;
    static final int ITEM_SIZE = 16;

    static Optional<GridStorageSlot> find(double x, double y, int visibleRows, int scrollOffset, int stackCount) {
        double gridX = x - LEFT;
        double gridY = y - TOP;
        if (!(gridX >= 0 && gridX < COLUMNS * PITCH && gridY >= 0 && gridY < visibleRows * PITCH)) {
            return Optional.empty();
        }

        int column = (int) gridX / PITCH;
        int row = (int) gridY / PITCH;
        int cellX = column * PITCH;
        int cellY = row * PITCH;
        int index = (scrollOffset + row) * COLUMNS + column;
        if (gridX - cellX >= ITEM_SIZE || gridY - cellY >= ITEM_SIZE || index >= stackCount) {
            return Optional.empty();
        }

        return Optional.of(new GridStorageSlot(index, LEFT + cellX, TOP + cellY));
    }
}
