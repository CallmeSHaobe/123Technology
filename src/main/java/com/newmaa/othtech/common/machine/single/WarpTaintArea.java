package com.newmaa.othtech.common.machine.single;

import java.util.BitSet;

/** A horizontal disk, measured from the machine rather than the corner of its chunk. */
final class WarpTaintArea {

    static final int RADIUS = 16 * 16;

    private WarpTaintArea() {}

    // One bit per biome column, indexed the same way as Chunk's biome array.
    static BitSet columns(int x, int z, int chunkX, int chunkZ) {
        BitSet columns = new BitSet(256);
        int left = chunkX << 4;
        int top = chunkZ << 4;
        for (int row = 0; row < 16; row++) {
            int dz = top + row - z;
            if (Math.abs(dz) > RADIUS) continue;
            int extent = (int) Math.sqrt(RADIUS * RADIUS - dz * dz);
            int start = Math.max(0, x - extent - left);
            int end = Math.min(16, x + extent - left + 1);
            if (start < end) columns.set(row * 16 + start, row * 16 + end);
        }
        return columns;
    }
}
