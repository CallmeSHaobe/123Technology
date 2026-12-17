package com.newmaa.othtech.common.dimensions.structure.ross123b;

/** Stateless world-space samples shared by chunk generation, biomes, and offline sections. */
public final class RossTerrain {

    // Y167 is retained only for legacy terrain comparisons. The live provider always uses SURFACE_SEA.
    public static final int SEA_LEVEL = 167;
    public static final int SURFACE_SEA = 63;
    static final int VAULT_RADIUS = 2048;
    static final int NEW_HQ_HALF = 192;
    static final int WATER_EDGE = 152;
    static final int BANK_EDGE = WATER_EDGE + 12;
    static final int RING_EDGE = BANK_EDGE + 17;

    // Reflect around the corner between columns, giving four exactly equal quadrants.
    static int cornerDistance(int delta) {
        return delta < 0 ? -delta - 1 : delta;
    }

    static int cisternRadius(int x, int z) {
        return Math.max(cornerDistance(x - NEW_HQ_HALF), cornerDistance(z - NEW_HQ_HALF));
    }

    static int jettyY(int x) {
        return Math.max(11, HQ_FLOOR - Math.max(0, -x - 244) / 15);
    }

    static double woodland(long seed, int x, int z) {
        return 0.75 * octave(seed, x, z, 132, 1757) + 0.25 * octave(seed, x, z, 57, 1758);
    }

    public static final int HQ_FLOOR = 16;
    public static final int HQ_HALF = 112;
    public static final int HQ_TOP = HQ_FLOOR + HQ_HALF - 1;
    static final int LAKE_LEVEL = 9;
    static final int INNER_CITY = 512;
    private static final int BASIN_RADIUS = 740;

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

    static final int TERRACE = 182;
    static final int GARAGE_Z = -684;
    static final int TUNNEL_END = -448;
    static final int BRIDGE_FOOT = -164;

    static int roadHeight(int z) {
        return Math.min(TERRACE, HQ_FLOOR + Math.max(0, BRIDGE_FOOT - z) / 3);
    }

    private static final int OUTER_LIMIT = 1792;

    private RossTerrain() {}

    /** Solid through floor, air or LCL up to (but not including) roof, then solid through surface. */
    static final class Column {

        final int surface;
        final int floor;
        final int roof;
        final int waterLevel;

        Column(int surface, int waterLevel) {
            this(surface, surface, surface, waterLevel);
        }

        Column(int surface, int floor, int roof, int waterLevel) {
            this.waterLevel = waterLevel;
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
        return radius >= INNER_CITY && radius <= 730 && !northPass(x >> 4, z >> 4);
    }

    // The shared envelope expands by a lot's half-diagonal when reserving space for lift shafts.
    static boolean breach(int x, int z, double scale, double margin) {
        return Math.hypot((x + 231) / 170.0, (z + 173) / 142.0) < scale + margin / 142
            || Math.hypot(x - 268, z - 123) < 68 * scale + margin
            || Math.hypot(x - 173, z + 242) < 43 * scale + margin;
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

    // Keep each 8x8-chunk block intact when the circular vault cuts through it.
    static boolean downtown(int x, int z) {
        if (x < -VAULT_RADIUS || x >= VAULT_RADIUS || z < -VAULT_RADIUS || z >= VAULT_RADIUS) return false;
        int dx = (x < 0 ? ~x : x) & ~127;
        int dz = (z < 0 ? ~z : z) & ~127;
        return dx * dx + dz * dz < VAULT_RADIUS * VAULT_RADIUS;
    }

    static boolean cityTerrace(int x, int z, int seaLevel) {
        return seaLevel == SURFACE_SEA ? downtown(x, z) : isPlateau(x, z);
    }

    // Split surface: no low-water columns, ceiling, artificial descent or headquarters.
    private static Column surface(long seed, int x, int z) {
        // The outermost corner of a complete street block is at most 128 * sqrt(2) beyond the vault.
        int rim = VAULT_RADIUS + 182;
        double radius = Math.hypot(x, z);
        if (radius <= rim) return new Column(80, SURFACE_SEA);
        if (radius >= rim + 530) return new Column(outerHeight(seed, SURFACE_SEA, x, z), SURFACE_SEA);
        double ridge = smoothRidge(octave(seed, x, z, 247, 1704));
        double crags = smoothRidge(octave(seed, x, z, 65, 1705));
        double crest = 2420 + 70 * (octave(seed, x, z, 370, 1706) - 0.5);
        double height = 80 + (57 + 65 * ridge + 18 * crags) * fade(rim, crest, radius);
        height = blend(height, outerHeight(seed, SURFACE_SEA, x, z), fade(crest, 2760, radius));
        // Winding terrace on the inside of the caldera, above the four approach tunnels.
        if (radius < 2360) height = blend(108, height, fade(8, 26, Math.abs(ringOffset(x, z))));
        int site = Math.max(Math.abs(Math.abs(x) - 1712), Math.abs(Math.abs(z) - 1712));
        if (site < 44) height = blend(186, height, fade(16, 44, site));
        int axis = Math.min(Math.abs(x), Math.abs(z));
        if (axis < 52 && radius > 2560) {
            double cut = fade(2560, 2630, radius) * (1 - fade(2688, 2760, radius)) * (1 - fade(26, 52, axis));
            height = blend(height, 80, cut);
        }
        return new Column((int) Math.round(height), SURFACE_SEA);
    }

    static double ringOffset(int x, int z) {
        double angle = Math.atan2(z, x);
        return Math.hypot(x, z) - 2308 - 14 * Math.sin(12 * angle) - 5 * Math.sin(28 * angle);
    }

    // Independent closed volume. The top of the dimension is rock, not a second copy of Tokyo-3.
    static Column geoFront(long seed, int x, int z) {
        double radius = Math.hypot(x, z);
        if (radius >= VAULT_RADIUS) return new Column(255, LAKE_LEVEL);
        double broad = octave(seed, x, z, 211, 1740) - 0.5;
        double detail = octave(seed, x, z, 57, 1741) - 0.5;
        double lake = Math.hypot((x + 920) / 535.0, (z - 180) / 710.0) + detail * 0.18;
        // A shallow inlet brings the main western lake within walking distance of the plaza.
        if (x < -240) lake = Math.min(lake, Math.hypot((x + 620) / 365.0, z / 185.0) + detail * 0.16);
        double plain = blend(5 + 4 * detail, 20 + broad * 8 + detail * 3, fade(0.62, 1.08, lake));
        double edge = fade(NEW_HQ_HALF + 48, 360, Math.max(Math.abs(x), Math.abs(z)));
        int floor = (int) Math.round(blend(HQ_FLOOR, plain, edge));
        if (x < -240 && x >= -400 && Math.abs(z) <= 16) {
            double approach = (1 - fade(6, 16, Math.abs(z))) * (1 - fade(300, 360, -x));
            floor = (int) Math.round(blend(floor, Math.min(floor, jettyY(x)), approach));
        }
        int tank = cisternRadius(x, z);
        if (tank < RING_EDGE + 20) {
            floor = (int) Math.round(blend(HQ_FLOOR, floor, fade(RING_EDGE, RING_EDGE + 20, tank)));
        }
        double arch = Math.max(0, (radius - 360) / (VAULT_RADIUS - 360));
        double ceiling = 16 + (230 + detail * 4 + edge * broad * 6) * Math.sqrt(1 - arch * arch);
        int roof = Math.min(248, (int) Math.round(ceiling));
        if (roof <= floor + 2) return new Column(255, LAKE_LEVEL);
        return new Column(255, floor, roof, LAKE_LEVEL);
    }

    static Column sample(long seed, int seaLevel, int x, int z) {
        if (seaLevel == SURFACE_SEA) return surface(seed, x, z);
        if (Math.abs(x) >= OUTER_LIMIT || Math.abs(z) >= OUTER_LIMIT) {
            return new Column(outerHeight(seed, seaLevel, x, z), seaLevel);
        }
        double radius = Math.sqrt(x * x + z * z);
        if (radius >= OUTER_LIMIT) return new Column(outerHeight(seed, seaLevel, x, z), seaLevel);
        double broad = octave(seed, x, z, 183, 1700) - 0.5;
        double detail = octave(seed, x, z, 51, 1701) - 0.5;
        double crags = octave(seed, x, z, 21, 1702) - 0.5;
        double deck = TERRACE + broad * 5 + detail * 1.5;
        if (radius < BASIN_RADIUS) {
            // Keep at least sixteen solid layers above the vault for foundations and basements.
            deck += 5 * (1 - fade(210, 450, radius));
            double rim = radius + broad * 55 + detail * 26 + crags * 10;
            double arch = clamp01((rim - 120) / 520);
            double ceiling = 16 + (152 + detail * 6 + crags * 3) * Math.sqrt(1 - arch * arch);
            double lake = Math.hypot((x + 366) / 185.0, (z - 72) / 242.0) + detail * 0.24;
            double hills = Math.max(10, 16 + 11 * broad + 5 * detail + 2 * crags);
            double ground = blend(4.5 + crags * 3, hills, fade(0.46, 1.04, lake));
            ground = blend(HQ_FLOOR, ground, fade(130, 184, Math.max(Math.abs(x), Math.abs(z))));

            // The road is a structure, not the valley floor. Level only the forecourt and bridge abutment.
            if (z < -600 && Math.abs(x) < 32) {
                double pad = (1 - fade(14, 32, Math.abs(x))) * fade(600, 625, -z) * (1 - fade(704, 730, -z));
                deck = blend(deck, TERRACE, pad);
            }
            if (z < 0 && Math.abs(x) < 32) {
                double foot = (1 - fade(12, 32, Math.abs(x))) * (1 - fade(180, 224, -z));
                ground = blend(ground, HQ_FLOOR, foot);
            }
            int floor = (int) Math.round(ground);

            // The main breach exposes the western shore, not the pyramid. Smaller skylights light the east.
            if (radius < 495) {
                double fracture = (1 + 0.22 * detail + 0.10 * crags) * fade(160, 225, radius);
                if (breach(x, z, fracture, 0)) return new Column(floor, LAKE_LEVEL);
            }
            int surface = (int) Math.round(deck);
            int roof = Math.min((int) Math.round(ceiling), surface - 16);
            if (rim < 640 && roof > Math.max(floor, LAKE_LEVEL) + 1) {
                return new Column(surface, floor, roof, LAKE_LEVEL);
            }
            return new Column(surface, LAKE_LEVEL);
        }

        // Broken watershed, eroded saddles and drowned foothills; no repeated rings outside the capital.
        double warp = broad * 227 + detail * 66 + crags * 13;
        double distance = radius + warp * fade(BASIN_RADIUS, 936, radius);
        double spine = smoothRidge(octave(seed, x + (int) (detail * 47), z, 115, 1703));
        // Break up the old continuous rim with broad saddles and shorter, asymmetric summits.
        double exposure = fade(0.23, 0.75, octave(seed, x, z, 303, 1705));
        double peaks = (7 + 39 * spine + detail * 18 + crags * 10) * (0.15 + 0.85 * exposure);
        double ridge = deck + peaks * fade(740, 916, distance);
        double coast = seaLevel - 5 + (octave(seed, x, z, 247, 1704) - 0.5) * 52 + detail * 13 + crags * 5;
        double height = blend(ridge, coast, fade(938, 1270, distance));
        if (radius > 1390) height = blend(height, outerHeight(seed, seaLevel, x, z), fade(1390, OUTER_LIMIT, radius));
        return new Column(Math.max(6, Math.min(242, (int) Math.round(height))), seaLevel);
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

        // Preserve shoreline and river depths. Compress only high relief instead of clipping whole peaks flat.
        double shoulder = seaLevel + 18;
        if (height > shoulder) {
            double headroom = 242 - shoulder;
            height = shoulder + headroom * Math.tanh((height - shoulder) / headroom);
        }
        return Math.max(6, (int) Math.round(height));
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
        Column column = sample(seed, seaLevel, x, z);
        int height = column.surface;
        if (cityTerrace(x, z, seaLevel)) return 3;
        if (column.waterLevel == LAKE_LEVEL) {
            if (height < LAKE_LEVEL) return 0;
            return height <= LAKE_LEVEL + 3 && hasLclShore(seed, LAKE_LEVEL, x, z) ? 1 : 3;
        }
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
