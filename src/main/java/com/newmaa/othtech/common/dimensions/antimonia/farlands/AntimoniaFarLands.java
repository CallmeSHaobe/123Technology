package com.newmaa.othtech.common.dimensions.antimonia.farlands;

import java.util.Random;

/** Beta-style terrain density, independent of Minecraft's coordinate-wrapping noise generators. */
public final class AntimoniaFarLands {

    public static final int DEFAULT_BOUNDARY = 12_550_820;
    private static final double SCALE = 684.412D;
    private static final int HEIGHT = 256;
    // Extend the lattice rather than stretching the original 16 vertical cells.
    private static final int Y_SAMPLES = HEIGHT / 8 + 1;
    private static final int X_STRIDE = 5 * Y_SAMPLES;
    private final Noise[] low, high, selector;

    public AntimoniaFarLands(long seed) {
        Random random = new Random(seed);
        low = octaves(random, 16);
        high = octaves(random, 16);
        selector = octaves(random, 8);
    }

    public static boolean isFar(int x, int z, int boundary) {
        return Math.abs((long) x) >= boundary || Math.abs((long) z) >= boundary;
    }

    public static boolean intersects(boolean enabled, int x, int z, int boundary) {
        return enabled && (isFar(x, z, boundary) || isFar(x + 15, z + 15, boundary));
    }

    /** Rewrite only outlying columns, including the top block at Y=255. */
    public <T> void fill(int minX, int minZ, int boundary, T[] blocks, byte[] metadata, T rock, byte rockMeta, T sea,
        byte seaMeta, int seaLevel) {
        double[] grid = sampleGrid(minX, minZ, boundary);
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                if (!isFar(minX + x, minZ + z, boundary)) continue;
                int column = (x * 16 + z) * HEIGHT;
                for (int y = 0; y < HEIGHT; y++) {
                    boolean solid = density(grid, x, y, z) > 0;
                    blocks[column + y] = solid ? rock : y < seaLevel ? sea : null;
                    metadata[column + y] = solid ? rockMeta : y < seaLevel ? seaMeta : 0;
                }
            }
        }
    }

    // Shift only the overflowing axis. Even a test boundary between lattice points must
    // reach the first saturated sample. Negative Perlin offsets need one extra step.
    private static double coordinate(int block, int boundary) {
        if (Math.abs((long) block) < boundary) return block / 4.0;
        long steps = (Math.abs((long) block) - boundary) / 4;
        long first = DEFAULT_BOUNDARY / 4 + 1L;
        return block < 0 ? -(first + 1 + steps) : first + steps;
    }

    double[] sampleGrid(int minX, int minZ, int boundary) {
        double[] grid = new double[5 * X_STRIDE];
        for (int x = 0; x <= 4; x++) {
            double nx = coordinate(minX + 4 * x, boundary) * SCALE;
            for (int z = 0; z <= 4; z++) {
                double nz = coordinate(minZ + 4 * z, boundary) * SCALE;
                for (int y = 0; y < Y_SAMPLES; y++) {
                    double ny = y * SCALE;
                    double blend = sum(selector, nx / 80, ny / 160, nz / 80) / 20 + 0.5;
                    double a = sum(low, nx, ny, nz) / 512;
                    double b = sum(high, nx, ny, nz) / 512;
                    // Outside the limit the unbounded first octave dominates normal biome relief.
                    double value = blend <= 0 ? a : blend >= 1 ? b : lerp(blend, a, b);
                    value -= (y - 8.5) * (y < 8.5 ? 48 : 12);
                    double cap = Math.max(0, (y - (Y_SAMPLES - 4)) / 3.0);
                    grid[x * X_STRIDE + z * Y_SAMPLES + y] = value * (1 - cap) - 10 * cap;
                }
            }
        }
        return grid;
    }

    // Interpolate continuous density (not occupancy) over each 4 x 8 x 4 cell.
    private static double density(double[] g, int x, int y, int z) {
        int i = (x >> 2) * X_STRIDE + (z >> 2) * Y_SAMPLES + (y >> 3);
        int j = i + X_STRIDE;
        double u = (x & 3) * 0.25, v = (y & 7) * 0.125, w = (z & 3) * 0.25;
        double a = lerp(v, g[i], g[i + 1]);
        double b = lerp(v, g[i + Y_SAMPLES], g[i + Y_SAMPLES + 1]);
        double c = lerp(v, g[j], g[j + 1]);
        double d = lerp(v, g[j + Y_SAMPLES], g[j + Y_SAMPLES + 1]);
        return lerp(w, lerp(u, a, c), lerp(u, b, d));
    }

    private static Noise[] octaves(Random random, int count) {
        Noise[] result = new Noise[count];
        for (int i = 0; i < count; i++) result[i] = new Noise(random);
        return result;
    }

    private static double sum(Noise[] octaves, double x, double y, double z) {
        double scale = 1, result = 0;
        for (Noise noise : octaves) {
            result += noise.sample(x * scale, y * scale, z * scale) / scale;
            scale *= 0.5;
        }
        return result;
    }

    private static double lerp(double t, double a, double b) {
        return a + t * (b - a);
    }

    private static final class Noise {

        private final int[] p = new int[512];
        private final double ox, oy, oz;

        Noise(Random random) {
            ox = random.nextDouble() * 256;
            oy = random.nextDouble() * 256;
            oz = random.nextDouble() * 256;
            for (int i = 0; i < 256; i++) p[i] = i;
            for (int i = 0; i < 256; i++) {
                int j = i + random.nextInt(256 - i);
                int tmp = p[j];
                p[j] = p[i];
                p[i] = p[i + 256] = tmp;
            }
        }

        // Deliberately preserve Java's saturating double-to-int cast and MIN_VALUE - 1 wrap.
        // The residual escapes [0,1], stretching the same lattice across the overflowing axis.
        private static int legacyFloor(double value) {
            int i = (int) value;
            return value < i ? i - 1 : i;
        }

        private double sample(double x, double y, double z) {
            x += ox;
            y += oy;
            z += oz;
            int ix = legacyFloor(x), iy = legacyFloor(y), iz = legacyFloor(z);
            x -= ix;
            y -= iy;
            z -= iz;
            int a = p[ix & 255] + (iy & 255);
            int b = p[(ix & 255) + 1] + (iy & 255);
            int aa = p[a] + (iz & 255), ab = p[a + 1] + (iz & 255);
            int ba = p[b] + (iz & 255), bb = p[b + 1] + (iz & 255);
            double u = fade(x), v = fade(y), w = fade(z);
            double near = lerp(v, row(aa, ba, u, x, y, z), row(ab, bb, u, x, y - 1, z));
            double far = lerp(v, row(aa + 1, ba + 1, u, x, y, z - 1), row(ab + 1, bb + 1, u, x, y - 1, z - 1));
            return lerp(w, near, far);
        }

        private double row(int left, int right, double u, double x, double y, double z) {
            return lerp(u, gradient(p[left], x, y, z), gradient(p[right], x - 1, y, z));
        }

        private static double fade(double t) {
            return t * t * t * (t * (t * 6 - 15) + 10);
        }

        private static double gradient(int hash, double x, double y, double z) {
            int h = hash & 15;
            double u = h < 8 ? x : y;
            double v = h < 4 ? y : h == 12 || h == 14 ? x : z;
            return ((h & 1) == 0 ? u : -u) + ((h & 2) == 0 ? v : -v);
        }
    }
}
