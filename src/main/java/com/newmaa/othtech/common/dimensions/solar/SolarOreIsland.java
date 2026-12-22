package com.newmaa.othtech.common.dimensions.solar;

import java.util.Random;
import java.util.function.IntFunction;

import net.minecraft.block.Block;

import com.gtnewhorizon.gtnhlib.util.data.ImmutableBlockMeta;
import com.newmaa.othtech.common.dimensions.corona.CoronaSites;

import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;

/** One deterministic 128-block cell, shared by chunk generation and the centre's GT event. */
final class SolarOreIsland {

    private static final int[] OCCURRENCE = { 17, 46, 26, 64, 60, 7 };

    final int cx, cy, cz, kind, radius;
    private final long salt;
    private final double aspect, height;

    static SolarOreIsland at(long seed, int gx, int gz) {
        long salt = WorldChunkManagerSolarCore.mix(seed ^ 0x27A4F9DBL, gx, gz);
        Random random = new Random(salt);
        int cx = (gx << 7) + 16 + random.nextInt(96);
        int cz = (gz << 7) + 16 + random.nextInt(96);
        int kind = WorldChunkManagerSolarCore.regionIndex(seed, cx, cz);
        if (random.nextInt(100) >= OCCURRENCE[kind] || CoronaSites.reserved(cx, cz)) return null;
        return new SolarOreIsland(salt, random, cx, cz, kind);
    }

    private SolarOreIsland(long salt, Random random, int cx, int cz, int kind) {
        this.salt = salt;
        this.cx = cx;
        this.cz = cz;
        this.kind = kind;
        int size = random.nextInt(100);
        radius = size < 42 ? 1 + random.nextInt(3)
            : size < 80 ? 4 + random.nextInt(5) : size < 96 ? 10 + random.nextInt(9) : 20 + random.nextInt(13);
        cy = random.nextBoolean() ? 27 + random.nextInt(14) : 200 + random.nextInt(25);
        aspect = 0.56 + random.nextDouble() * 0.44;
        height = Math.max(1.4, radius * (0.26 + random.nextDouble() * 0.28));
    }

    boolean centeredIn(int chunkX, int chunkZ) {
        return chunkX == (cx >> 4) && chunkZ == (cz >> 4);
    }

    boolean intersects(int startX, int startZ) {
        return cx + radius >= startX && cz + radius >= startZ && cx - radius < startX + 16 && cz - radius < startZ + 16;
    }

    void draw(Block[] blocks, byte[] metadata, Int2ObjectOpenHashMap<ImmutableBlockMeta> ores, int startX, int startZ,
        int density, IntFunction<ImmutableBlockMeta> layerOre) {
        SolarVeinShape shape = new SolarVeinShape(salt, height, kind, density);
        for (int x = Math.max(cx - radius, startX); x <= Math.min(cx + radius, startX + 15); x++) {
            for (int z = Math.max(cz - radius, startZ); z <= Math.min(cz + radius, startZ + 15); z++) {
                if (CoronaSites.reserved(x, z)) continue;
                double u = (double) (x - cx) / radius;
                double v = (z - cz) / (radius * aspect);
                double edge = 0.86 - u * u - v * v + 0.10 * Math.sin(u * 7 + v * 3) + 0.12 * Math.cos(v * 6 - u * 4);
                if (edge <= 0) continue;
                long columnSeed = WorldChunkManagerSolarCore.mix(salt, x, z);
                Random column = new Random(columnSeed);
                int middle = cy + (int) (height * 0.20 * Math.sin(4 * u - 3 * v));
                double thickness = height * Math.sqrt(edge);
                int top = middle + (int) (thickness * (0.66 + 0.31 * column.nextDouble()));
                int bottom = middle - (int) (thickness * (0.62 + 0.35 * column.nextDouble()));
                int base = ((x & 15) << 12) | ((z & 15) << 8);
                for (int y = bottom; y <= top; y++) {
                    int index = base + y;
                    // Keep the old column RNG stream for terrain, clusters and vegetation.
                    int pick = column.nextInt(1000);
                    int layer = shape.layer(u, v, y - middle, WorldChunkManagerSolarCore.mix(columnSeed, y, 0));
                    if (layerOre != null && layer != SolarVeinShape.ROCK) {
                        ImmutableBlockMeta ore = layerOre.apply(layer);
                        ores.put(index, ore);
                        blocks[index] = ore.getBlock();
                        metadata[index] = 0;
                    } else {
                        blocks[index] = SolarCoreLoader.ROCK;
                        metadata[index] = (byte) (pick < (kind == 1 ? 632 : kind == 3 ? 65 : 132)
                            ? SolarCoreLoader.HOT_ROCK_META
                            : 0);
                    }
                }
                int decor = column.nextInt(10000);
                if (decor < (kind == 4 ? 95 : 8)) {
                    blocks[base + top + 1] = SolarCoreLoader.LARGE_CLUSTER;
                    metadata[base + top + 1] = 0;
                } else if (decor < (kind == 4 ? 120 : 10)) {
                    if (x != cx || z != cz || top != cy) {
                        blocks[base + top] = SolarCoreLoader.ROCK;
                        metadata[base + top] = SolarCoreLoader.MOTHER_ROCK_META;
                    }
                } else if (decor < 610) {
                    blocks[base + top + 1] = SolarCoreLoader.FLORA;
                    metadata[base + top + 1] = (byte) (kind == 2 ? 3 : kind == 4 ? 4 : column.nextInt(2));
                }
                if (column.nextInt(55) == 0) {
                    int length = 1 + column.nextInt(4);
                    for (int i = 1; i <= length; i++) {
                        blocks[base + bottom - i] = SolarCoreLoader.FLORA;
                        metadata[base + bottom - i] = 2;
                    }
                }
            }
        }
    }
}
