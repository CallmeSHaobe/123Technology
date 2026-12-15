package com.newmaa.othtech.common.dimensions.solar;

import net.minecraft.block.Block;

import gregtech.api.GregTechAPI;

/** Small, inert silhouettes on low rock shelves. Clip each piece to the chunk being filled. */
final class SolarRemnants {

    // All variants are ordinary blocks. Real GT machines and pipes need tile entities.
    private enum Part {

        UEV(GregTechAPI.sBlockCasingsNH, 10),
        UIV(GregTechAPI.sBlockCasingsNH, 11),
        UMV(GregTechAPI.sBlockCasingsNH, 12),
        STABILIZER(GregTechAPI.sBlockCasings10, 8),
        MINING(GregTechAPI.sBlockCasings8, 2),
        CONDUIT(GregTechAPI.sBlockCasingsBEC, 0),
        RAIL(GregTechAPI.sBlockFenceMetal, 0);

        final Block block;
        final byte meta;

        Part(Block block, int meta) {
            this.block = block;
            this.meta = (byte) meta;
        }
    }

    private final Block[] blocks;
    private final byte[] metadata;
    private final int x;
    private final int y;
    private final int z;
    private final boolean rotated;

    private SolarRemnants(Block[] blocks, byte[] metadata, int x, int y, int z, boolean rotated) {
        this.blocks = blocks;
        this.metadata = metadata;
        this.x = x;
        this.y = y;
        this.z = z;
        this.rotated = rotated;
    }

    static void draw(Block[] blocks, byte[] metadata, int startX, int startZ, int cx, int cy, int cz, long salt) {
        SolarRemnants site = new SolarRemnants(blocks, metadata, cx - startX, cy, cz - startZ, salt < 0);
        switch ((int) ((salt >>> 32) % 3)) {
            case 0 -> site.derrick();
            case 1 -> site.receiver();
            default -> site.pipeRack();
        }
    }

    private void derrick() {
        for (int tier = 0; tier < 3; tier++) {
            int r = 3 - tier;
            int base = 1 + tier * 4;
            for (int i = -r; i <= r; i++) {
                for (int j = -r; j <= r; j++) {
                    if (Math.abs(i) == r && Math.abs(j) == r) {
                        for (int h = 0; h < 4; h++) {
                            put(i, base + h, j, h == 0 ? Part.STABILIZER : Part.UIV);
                        }
                        if (tier > 0) {
                            put(i + Integer.signum(i), base - 1, j, Part.UEV);
                            put(i, base - 1, j, Part.UEV);
                        }
                    } else if (Math.abs(i) == r || Math.abs(j) == r) {
                        put(i, base, j, Part.UEV);
                        if (i != 0 || j != -r) put(i, base + 1, j, Part.RAIL);
                    }
                }
            }
        }
        for (int h = 1; h <= 12; h++) put(0, h, 0, h == 1 ? Part.UMV : h < 4 ? Part.MINING : Part.RAIL);
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) put(i, 13, j, i == 0 && j == 0 ? Part.UMV : Part.MINING);
        }
    }

    private void receiver() {
        for (int i = -2; i <= 2; i++) {
            for (int j = -2; j <= 2; j++) put(i, 1, j, Part.UEV);
        }
        for (int h = 2; h <= 6; h++) put(0, h, 0, h == 2 ? Part.STABILIZER : Part.UIV);
        // A chipped parabolic dish with its feed above the bowl.
        for (int i = -4; i <= 4; i++) {
            for (int j = -4; j <= 4; j++) {
                int d = i * i + j * j;
                if (d > 20 || (i > 1 && j < -1)) continue;
                int height = 7 + d / 8;
                put(i, height, j, d == 0 ? Part.UMV : Part.UIV);
                if (d >= 8) put(i, height - 1, j, d >= 16 ? Part.STABILIZER : Part.UEV);
            }
        }
        for (int h = 8; h <= 10; h++) put(0, h, 0, Part.RAIL);
        put(0, 11, 0, Part.UMV);
    }

    private void pipeRack() {
        for (int i = -4; i <= 4; i += 4) {
            for (int h = 1; h <= 4; h++) {
                put(i, h, -2, Part.UIV);
                put(i, h, 2, Part.UIV);
            }
            for (int j = -2; j <= 2; j++) put(i, 5, j, Part.UEV);
        }
        for (int j = -1; j <= 1; j += 2) {
            for (int h = 1; h <= 5; h++) put(-3, h, j, Part.CONDUIT);
            int end = 6 + j;
            for (int i = -3; i <= end; i++) {
                put(i, 6, j, i == end - 1 ? Part.UMV : i % 4 == 0 ? Part.STABILIZER : Part.CONDUIT);
            }
        }
    }

    private void put(int i, int h, int j, Part part) {
        int u = x + (rotated ? -j : i);
        int v = z + (rotated ? i : j);
        if (u < 0 || u >= 16 || v < 0 || v >= 16) return;
        int index = (u << 12) | (v << 8) | (y + h);
        if (blocks[index] != null) return;
        blocks[index] = part.block;
        metadata[index] = part.meta;
    }
}
