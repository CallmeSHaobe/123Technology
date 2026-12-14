package com.newmaa.othtech.common.dimensions.structure.ross123b;

/** Stateless world-space samples shared by chunk generation, biomes, and offline sections. */
final class RossTerrain {

    /** Large-scale continents and a smaller coastal layer give the LCL sea long, irregular shorelines. */
    private static final int NOISE_CONTINENT = 3200;
    private static final int NOISE_COAST = 1200;
    private static final double SHORELINE = 0.54;
    private static final int NOISE_PLAIN = 110;
    private static final int NOISE_RIDGE = 290;
    private static final int NOISE_RIDGE_DETAIL = 95;
    private static final int NOISE_MOUNTAIN_GATE = 750;
    private static final int NOISE_RIVER = 1300;
    private static final int NOISE_RIVER_WARP = 390;
    private static final int NOISE_RIFT = 1700;

    private static final int TERRACE = 182;
    private static final int OUTER_LIMIT = 1792;

    private RossTerrain() {}

    /** Solid through floor, air or LCL up to (but not including) roof, then solid through surface. */
    static final class Column {

        final int surface;
        final int floor;
        final int roof;

        Column(int surface) {
            this(surface, surface, surface);
        }

        Column(int surface, int floor, int roof) {
            this.surface = surface;
            this.floor = floor;
            this.roof = roof;
        }
    }

    static double chunkRadius(int chunkX, int chunkZ) {
        return Math.hypot(chunkX * 16.0 + 8, chunkZ * 16.0 + 8);
    }

    static boolean northPass(int chunkX, int chunkZ) {
        return Math.abs(chunkX * 16 + 8) <= 80 && chunkZ < 0 && chunkZ >= -46;
    }

    static boolean isPlateau(int x, int z) {
        double radius = Math.hypot(x, z);
        return radius >= 405 && radius <= 730 && !northPass(x >> 4, z >> 4);
    }

    private static double fade(double start, double end, double value) {
        return smoothstep(clamp01((value - start) / (end - start)));
    }

    private static double blend(double from, double to, double weight) {
        return from + (to - from) * weight;
    }

    static int terrainHeight(long seed, int seaLevel, int x, int z) {
        return sample(seed, seaLevel, x, z).surface;
    }

    static Column sample(long seed, int seaLevel, int x, int z) {
        if (Math.abs(x) >= OUTER_LIMIT || Math.abs(z) >= OUTER_LIMIT) {
            return new Column(outerHeight(seed, seaLevel, x, z));
        }
        double radius = Math.sqrt(x * x + z * z);
        if (radius >= OUTER_LIMIT) return new Column(outerHeight(seed, seaLevel, x, z));
        // The old 396-wide pyramid still reaches build height. Leave its entire footprint open to the sky.
        if (radius <= 296) return new Column(seaLevel + 1);
        double broad = octave(seed, x, z, 183, 1700) - 0.5;
        double detail = octave(seed, x, z, 51, 1701) - 0.5;
        double crags = octave(seed, x, z, 21, 1702) - 0.5;
        double deck = TERRACE + broad * 5 + detail * 1.5;
        if (radius < 740) {
            // A dry ramp aligns with the existing north entrance. Blend the sides into the broken lip.
            double pass = z < 0 ? 1 - fade(18, 70, Math.abs(x)) : 0;
            double ramp = blend(seaLevel + 1, deck, fade(296, 675, radius));
            double lake = 1 - fade(0.38, 1.05, Math.hypot((x + 416) / 177.0, (z - 87) / 250.0) + detail * 0.26);
            double ground = seaLevel + 1 + fade(296, 350, radius) * (6 + 11 * broad + 5 * detail - lake * 24);
            int floor = (int) Math.round(blend(ground, ramp, pass));
            double warped = radius + broad * 55 + detail * 26 + crags * 10;
            if (warped < 345 || pass == 1) return new Column(floor);
            int surface = (int) Math.round(blend(deck, ramp, pass));
            // The outer vault closes into the hillside. Even a two-floor basement leaves solid cover.
            double arch = clamp01((warped - 340) / 296);
            int roof = (int) Math.round(ground + (89 + detail * 12 + crags * 5) * Math.sqrt(1 - arch * arch));
            roof = Math.min(roof, surface - 16);
            return roof > Math.max(floor, seaLevel) + 1 ? new Column(surface, floor, roof) : new Column(surface);
        }

        // Broken watershed, eroded saddles and drowned foothills; no repeated rings outside the capital.
        double warp = broad * 227 + detail * 66 + crags * 13;
        double distance = radius + warp * fade(740, 936, radius);
        double spine = smoothRidge(octave(seed, x + (int) (detail * 47), z, 115, 1703));
        double peaks = 17 + 41 * spine + detail * 24 + crags * 13;
        double ridge = deck + peaks * fade(740, 916, distance);
        double coast = seaLevel - 15 + (octave(seed, x, z, 247, 1704) - 0.5) * 69 + detail * 17 + crags * 5;
        double height = blend(ridge, coast, fade(938, 1270, distance));
        if (radius > 1390) height = blend(height, outerHeight(seed, seaLevel, x, z), fade(1390, OUTER_LIMIT, radius));
        return new Column(Math.max(6, Math.min(242, (int) Math.round(height))));
    }

    static boolean hasLclShore(long seed, int seaLevel, int x, int z) {
        int distance = 16;
        return terrainHeight(seed, seaLevel, x - distance, z) < seaLevel
            || terrainHeight(seed, seaLevel, x + distance, z) < seaLevel
            || terrainHeight(seed, seaLevel, x, z - distance) < seaLevel
            || terrainHeight(seed, seaLevel, x, z + distance) < seaLevel;
    }

    /** Broad continental noise controls LCL seas; elevation and ridges rise gradually inland. */
    static int outerHeight(long seed, int seaLevel, int x, int z) {
        double continent = octave(seed, x, z, NOISE_CONTINENT, 601) * 0.78
            + octave(seed, x, z, NOISE_COAST, 602) * 0.22;
        double inland = Math.max(0.0, (continent - SHORELINE) / (1.0 - SHORELINE));
        double deepWater = Math.max(0.0, (SHORELINE - continent) / SHORELINE);
        double relief = smoothstep(clamp01((inland - 0.10) / 0.55));
        double mountainZone = smoothstep(clamp01((inland - 0.13) / 0.32))
            * smoothstep(clamp01((octave(seed, x, z, NOISE_MOUNTAIN_GATE, 604) - 0.24) / 0.23));
        double ridge = smoothRidge(octave(seed, x, z, NOISE_RIDGE, 605)) * 0.62
            + smoothRidge(octave(seed, x, z, NOISE_RIDGE_DETAIL, 606)) * 0.38;
        double plain = (octave(seed, x, z, NOISE_PLAIN, 607) - 0.5) * 3.0;
        double height = seaLevel + 1
            + inland * 18
            + relief * (8 + ridge * 19)
            + mountainZone * (18 + ridge * ridge * 105 + smoothRidge(octave(seed, x, z, 55, 611)) * 11)
            - deepWater * (12 + deepWater * 28)
            + plain * (0.35 + relief * 1.65);

        double river = riverStrength(seed, x, z);
        height -= river * (Math.max(0, height - seaLevel) + 4);

        double riftDistance = Math.abs(octave(seed, x, z, NOISE_RIFT, 610) - 0.5);
        double rift = 1.0 - smoothstep(clamp01((riftDistance - 0.005) / 0.025));
        height -= rift * rift * 45 * smoothstep(clamp01((inland - 0.05) / 0.18));

        return Math.max(6, Math.min(226, (int) Math.round(height)));
    }

    private static double smoothstep(double value) {
        return value * value * (3.0 - 2.0 * value);
    }

    private static double clamp01(double value) {
        if (value <= 0.0) {
            return 0.0;
        }
        return value >= 1.0 ? 1.0 : value;
    }

    /** 把 0..1 的噪声折成"0.5 处最高"的三角波, 再用 smoothstep 抹掉尖角, 得到平滑的山脊线。 */
    private static double smoothRidge(double value) {
        double ridge = 1.0 - Math.abs(2.0 * value - 1.0);
        return ridge * ridge * (3.0 - 2.0 * ridge);
    }

    private static double octave(long seed, int x, int z, int scale, int salt) {
        int gridX = Math.floorDiv(x, scale);
        int gridZ = Math.floorDiv(z, scale);
        double fracX = (x - gridX * scale) / (double) scale;
        double fracZ = (z - gridZ * scale) / (double) scale;
        double smoothX = fracX * fracX * (3.0 - 2.0 * fracX);
        double smoothZ = fracZ * fracZ * (3.0 - 2.0 * fracZ);
        double v00 = lattice(seed, gridX, gridZ, salt);
        double v10 = lattice(seed, gridX + 1, gridZ, salt);
        double v01 = lattice(seed, gridX, gridZ + 1, salt);
        double v11 = lattice(seed, gridX + 1, gridZ + 1, salt);
        double a = v00 + (v10 - v00) * smoothX;
        double b = v01 + (v11 - v01) * smoothX;
        return a + (b - a) * smoothZ;
    }

    private static double lattice(long seed, int gridX, int gridZ, int salt) {
        return (mix(seed, gridX, gridZ, salt) >>> 11) * 0x1.0p-53;
    }

    /** Uses the same height and shoreline rules as terrain filling. */
    static int biomeKind(long seed, int seaLevel, int x, int z) {
        int height = terrainHeight(seed, seaLevel, x, z);
        if (isPlateau(x, z)) return 3;
        if (height >= seaLevel - 2 && height <= seaLevel + 3 && hasLclShore(seed, seaLevel, x, z)) return 1;
        double continent = octave(seed, x, z, NOISE_CONTINENT, 601) * 0.78
            + octave(seed, x, z, NOISE_COAST, 602) * 0.22;
        double inland = Math.max(0.0, (continent - SHORELINE) / (1.0 - SHORELINE));
        double river = riverStrength(seed, x, z);
        if (height < seaLevel) return inland > 0.02 && river > 0.12 ? 2 : 0;
        if (river > 0.4 && inland > 0.02 && height <= seaLevel + 5) return 2;
        if (height >= seaLevel + 58) return 5;
        if (height >= seaLevel + 20) return 4;
        return 3;
    }

    private static double riverStrength(long seed, int x, int z) {
        double warp = (octave(seed, x, z, NOISE_RIVER_WARP, 608) - 0.5) * 100;
        double distance = Math.abs(octave(seed, x + (int) warp, z - (int) warp, NOISE_RIVER, 609) - 0.5);
        return 1.0 - smoothstep(clamp01((distance - 0.008) / 0.035));
    }

    /** SplitMix 风格的确定性哈希, 只用于布局, 不参与游戏逻辑。 */
    static long mix(long seed, int a, int b, int salt) {
        long hash = seed ^ ((long) a * 0x9E3779B97F4A7C15L)
            ^ ((long) b * 0xC2B2AE3D27D4EB4FL)
            ^ ((long) salt * 0x165667B19E3779F9L);
        hash ^= hash >>> 30;
        hash *= 0xBF58476D1CE4E5B9L;
        hash ^= hash >>> 27;
        hash *= 0x94D049BB133111EBL;
        hash ^= hash >>> 31;
        return hash;
    }

}
