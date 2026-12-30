package com.newmaa.othtech.client;

import com.newmaa.othtech.common.machine.machineclass.hyperology.HyperologyLedger;

/** Field geometry and tick-based motion, independent of the OpenGL context. */
public final class FieldAnimation {

    private static final int UHV = HyperologyLedger.field(9);
    private static final int UMV = HyperologyLedger.STABLE_FIELD_LIMIT;
    private static final int MAX = HyperologyLedger.MAX_FIELD;
    private static final double LOG_RANGE = Math.log1p((double) MAX / UHV);

    private FieldAnimation() {}

    // Each successive field tier is ten times stronger. Keep the early tiers visually distinct.
    public static float templeRadius(int strength) {
        if (strength <= 0) return 0;
        double scale = Math.log1p((double) Math.min(strength, MAX) / UHV) / LOG_RANGE;
        return (float) (1.5 + 7.8 * scale);
    }

    // Eleven blocks of clearance to either tip. Even the halo fits: 9.3 * 1.09 + sqrt(3) * 0.45 < 11.
    public static double templeAmplitude(int strength) {
        if (strength <= UMV) return 0;
        double excess = (Math.min(strength, MAX) - UMV) / (double) (MAX - UMV);
        return 0.45 * Math.sqrt(excess);
    }

    static double jitter(long tick, float partialTicks) {
        return noise(tick) * (1 - partialTicks) + noise(tick + 1) * partialTicks;
    }

    static double noise(long tick) {
        double n = Math.sin(tick * 12.9898) * 43758.5453;
        return 2 * (n - Math.floor(n)) - 1;
    }
}
