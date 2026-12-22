package com.newmaa.othtech.common.dimensions.solar;

/** One tilted lens per ore island. Coordinates are local to the island, never to the generating chunk. */
final class SolarVeinShape {

    static final int ROCK = 0, PRIMARY = 1, SECONDARY = 2, BETWEEN = 3, SPORADIC = 4;

    private final double slopeX, slopeZ, offset, width, thickness;
    private final double middleBand;
    private final int density, sporadic;

    SolarVeinShape(long salt, double height, int biome, int density) {
        boolean heavy = biome == 3;
        double angle = (salt & 65535) * Math.PI / 32768;
        slopeX = Math.cos(angle) * .52;
        slopeZ = Math.sin(angle) * .52;
        offset = ((salt >>> 16 & 255) - 127.5) / 425;
        // Match the previous per-biome ore totals by solid volume, including the guaranteed tiny cores.
        width = heavy ? .685 : .55;
        thickness = Math.min(4.5, Math.max(.51, height * (heavy ? .28 : .23)));
        this.density = density;
        // The intermediate band contains Fermium in the heavy region and Solaron in the crystal grove.
        middleBand = heavy ? .081 : .202;
        sporadic = heavy ? 42 : 79;
    }

    int layer(double u, double v, int dy, long noise) {
        // Even a one-block island has an identifiable core. Cut the whole lens off at the island surface.
        if (u == 0 && v == 0 && dy == 0) return PRIMARY;
        double t = dy / thickness - u * slopeX - v * slopeZ - offset;
        double distance = (u * u + v * v) / (width * width) + t * t;
        if (distance > 1.0 + ((noise & 255) - 127.5) / 850 || (noise >>> 8 & 1023) >= density * 1024 / 10) return ROCK;
        if ((noise >>> 19) % 1000 < sporadic) return SPORADIC;
        if (Math.abs(t) < middleBand) return BETWEEN;
        return t > 0 ? PRIMARY : SECONDARY;
    }
}
