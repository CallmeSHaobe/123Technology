package com.newmaa.othtech.common.dimensions.solar;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;

import com.newmaa.othtech.common.dimensions.corona.CoronaSites;

/** Scenery occupies its own 64-block cells and never writes through a world or a neighbouring chunk. */
final class SolarTerrain {

    private static final int[] DENSITY = { 35, 46, 40, 52, 45, 19 };
    private static final long SALT = 0x3F0CA6593721L;

    private SolarTerrain() {}

    static void draw(Block[] blocks, byte[] metadata, long seed, int startX, int startZ) {
        // Each footprint stays inside [-31,31] around a multiple of 64. Cell edges coincide with chunk edges.
        int gx = (startX + 32) >> 6;
        int gz = (startZ + 32) >> 6;
        int x = gx << 6;
        int z = gz << 6;
        int gateX = CoronaSites.landing(x);
        int gateZ = CoronaSites.landing(z);
        int dx = x - gateX;
        int dz = z - gateZ;
        if (dx == 0 && dz == 0) return;

        long salt = WorldChunkManagerSolarCore.mix(seed ^ SALT, gx, gz);
        Random random = new Random(salt);
        int kind = WorldChunkManagerSolarCore.regionIndex(seed, x, z);
        boolean approach = Math.abs(dx) + Math.abs(dz) == 64;
        if (!approach && random.nextInt(100) >= DENSITY[kind]) return;

        // Two upper and two lower shelves flank each landing, with one small ruin on a lower shelf.
        int direction = dx > 0 ? 0 : dz > 0 ? 1 : dx < 0 ? 2 : 3;
        int turn = (int) WorldChunkManagerSolarCore.mix(seed ^ SALT, gateX, gateZ) & 3;
        boolean ruin = approach ? direction == turn : random.nextInt(32) == 0;
        boolean upper = approach ? ((direction + turn) & 1) != 0 : !ruin && random.nextBoolean();
        if (CoronaSites.nearCreativeLanding(x, z, 31)) upper = false;
        int radius = approach || ruin ? 12 + random.nextInt(7) : 5 + random.nextInt(18);
        int jitter = 31 - radius;
        int offset = 5 + random.nextInt(9);
        int cx = x + (approach && dx != 0 ? Integer.signum(dx) * offset : random.nextInt(2 * jitter + 1) - jitter);
        int cz = z + (approach && dz != 0 ? Integer.signum(dz) * offset : random.nextInt(2 * jitter + 1) - jitter);
        int cy = upper ? 201 + random.nextInt(27) : 25 + random.nextInt(18);
        boolean swap = random.nextBoolean();
        double phase = random.nextDouble() * Math.PI * 2;
        if (ruin) cy = 44;

        int endX = Math.min(startX + 15, cx + radius);
        int endZ = Math.min(startZ + 15, cz + radius);
        for (int u = Math.max(startX, cx - radius); u <= endX; u++) {
            for (int v = Math.max(startZ, cz - radius); v <= endZ; v++) {
                int i = swap ? v - cz : u - cx;
                int j = swap ? u - cx : v - cz;
                int base = ((u & 15) << 12) | ((v & 15) << 8);
                column(
                    blocks,
                    metadata,
                    base,
                    i,
                    j,
                    cy,
                    radius,
                    kind,
                    phase,
                    WorldChunkManagerSolarCore.mix(salt, u, v),
                    ruin);
            }
        }
        if (ruin) SolarRemnants.draw(blocks, metadata, startX, startZ, cx, cy, cz, salt);
        else if (approach || random.nextBoolean()) debris(blocks, metadata, startX, startZ, x, cy, z, swap, random);
    }

    private static void debris(Block[] blocks, byte[] metadata, int startX, int startZ, int x, int y, int z,
        boolean swap, Random random) {
        int side = random.nextBoolean() ? 1 : -1;
        for (int k = -3; k <= 3; k++) {
            int along = k * 8 + random.nextInt(5) - 2;
            int across = side * (19 + random.nextInt(5) - k * k);
            int cx = x + (swap ? across : along);
            int cz = z + (swap ? along : across);
            int cy = y + k * 2 + random.nextInt(5) - 2;
            int radius = 1 + random.nextInt(3);
            for (int u = Math.max(cx - radius, startX); u <= Math.min(cx + radius, startX + 15); u++) {
                for (int v = Math.max(cz - radius, startZ); v <= Math.min(cz + radius, startZ + 15); v++) {
                    int d = Math.abs(u - cx) + Math.abs(v - cz);
                    if (d > radius) continue;
                    int base = ((u & 15) << 12) | ((v & 15) << 8);
                    fill(blocks, metadata, base, cy - (radius - d), cy + (radius - d) / 2, 0);
                }
            }
        }
    }

    private static void column(Block[] blocks, byte[] metadata, int base, int i, int j, int cy, int radius, int kind,
        double phase, long noise, boolean ruin) {
        double u = (double) i / radius;
        double v = (double) j / radius;
        double ridge = v + 0.14 * Math.sin(4 * u + phase);
        double edge = 0.87 - u * u
            - ridge * ridge * 1.85
            + 0.10 * Math.cos(11 * v + phase)
            + 0.08 * Math.sin(9 * u + 5 * v)
            + (noise & 7) * 0.012;
        if (ruin) {
            if (edge > 0 || (Math.abs(i) <= 5 && Math.abs(j) <= 5)) {
                fill(blocks, metadata, base, cy - 2 - (int) (4 * Math.max(0, edge)), cy, 0);
            }
            return;
        }
        if (edge <= 0) return;

        int depth = 1 + (int) (edge * radius * 0.18);
        int bottom = cy - depth;
        int top = cy + depth / 2;
        int stone = 0;
        switch (kind) {
            case 1 -> {
                // Inverted basalt fingers with hot tips.
                double peak = Math.max(0, Math.cos(11 * u + phase) * Math.cos(12 * v));
                bottom -= (int) (edge * (4 + 13 * peak));
                fill(blocks, metadata, base, bottom, bottom + 2, SolarCoreLoader.HOT_ROCK_META);
            }
            case 2 -> {
                // Curved ribs with a narrow slot between the two banks.
                if (Math.abs(ridge) < 0.10) return;
                top += (int) (edge * 13 / (1 + 14 * Math.abs(Math.abs(ridge) - 0.26)));
            }
            case 3 -> {
                // Stepped beds separated by a continuous bright seam.
                int step = 3 * (int) Math.floor(2 * u + v);
                bottom += step - depth;
                top += step;
                fill(blocks, metadata, base, cy + step - 1, cy + step - 1, SolarCoreLoader.HOT_ROCK_META);
            }
            case 4 -> {
                // Amber glass tips give the spires depth without generating extra harvestable large clusters.
                if (u * u + v * v < 0.075) return;
                double facet = Math.abs(Math.sin(8 * u + phase)) + Math.abs(Math.sin(9 * v));
                top += (int) (edge * Math.max(0, 15 - 13 * facet));
                if (top > cy + 3) {
                    stone = SolarCoreLoader.HOT_ROCK_META;
                    for (int y = top - 1; y <= top; y++) {
                        if (blocks[base + y] != null) continue;
                        blocks[base + y] = Blocks.stained_glass;
                        metadata[base + y] = 4;
                    }
                }
            }
            case 5 -> {
                if (edge > 0.48) return;
                bottom = cy + (int) (5 * u);
                top = bottom + 1;
                stone = SolarCoreLoader.HOT_ROCK_META;
            }
            default -> {
                int tilt = (int) (3 * u + 2 * v);
                bottom += tilt;
                top += tilt;
            }
        }
        fill(blocks, metadata, base, bottom, top, stone);
        if ((kind == 2 || kind == 4) && (noise & 0x7F00) == 0
            && blocks[base + top + 1] == null
            && blocks[base + top] == SolarCoreLoader.ROCK
            && metadata[base + top] == stone) {
            blocks[base + top + 1] = SolarCoreLoader.FLORA;
            metadata[base + top + 1] = (byte) (kind == 2 ? 3 : 4);
        }
    }

    private static void fill(Block[] blocks, byte[] metadata, int base, int low, int high, int meta) {
        for (int y = Math.max(low, 1); y <= Math.min(high, 254); y++) {
            if (y >= 64 && y < 176) continue;
            if (blocks[base + y] != null) continue;
            blocks[base + y] = SolarCoreLoader.ROCK;
            metadata[base + y] = (byte) meta;
        }
    }
}
