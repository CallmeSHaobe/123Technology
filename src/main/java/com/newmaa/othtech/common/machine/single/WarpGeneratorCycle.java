package com.newmaa.othtech.common.machine.single;

import java.util.Random;
import java.util.function.Supplier;

/** One draw pays for exactly one interval. There is no carry-over when the output is blocked. */
final class WarpGeneratorCycle {

    static final int INTERVAL_TICKS = 200;
    static final int LIMIT = 6791;
    static final int PERMANENT_PENALTY = 1024;

    enum Warp {

        NONE(-1, 0, 0),
        TEMPORARY(2, 256, 20),
        STICKY(1, 1024, 45),
        PERMANENT(0, 16384, 100);

        final byte packetType;
        final int amperes;
        final int chance;

        Warp(int packetType, int amperes, int chance) {
            this.packetType = (byte) packetType;
            this.amperes = amperes;
            this.chance = chance;
        }

        static Warp first(int temporary, int sticky, int permanent) {
            if (temporary > 0) return TEMPORARY;
            if (sticky > 0) return STICKY;
            if (permanent > 0) return PERMANENT;
            return NONE;
        }
    }

    private int points;
    private int remaining = INTERVAL_TICKS;
    private Warp source = Warp.NONE;

    int points() {
        return points;
    }

    int remaining() {
        return remaining;
    }

    int amperes() {
        return source.amperes;
    }

    /** The draw tick is the first output tick unless that draw destroys the machine. */
    boolean tick(Random random, Supplier<Warp> draw) {
        if (--remaining > 0) return false;
        remaining = INTERVAL_TICKS;
        source = draw.get();
        if (source == Warp.NONE || random.nextInt(100) >= source.chance) return false;
        if (++points < LIMIT) return false;
        source = Warp.NONE;
        return true;
    }

    void restore(int savedPoints, int savedTicks, int savedAmperes) {
        points = Math.max(0, Math.min(LIMIT - 1, savedPoints));
        source = Warp.NONE;
        remaining = INTERVAL_TICKS;
        if (savedTicks <= 0 || savedTicks > INTERVAL_TICKS) return;
        remaining = savedTicks;
        for (Warp warp : Warp.values()) {
            if (warp.amperes == savedAmperes) source = warp;
        }
    }
}
