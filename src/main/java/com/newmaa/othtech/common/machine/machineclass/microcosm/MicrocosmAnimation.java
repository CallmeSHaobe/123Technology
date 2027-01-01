package com.newmaa.othtech.common.machine.machineclass.microcosm;

/** Pure visual clock. All four segments fit inside the paid recipe, even at high OC. */
public final class MicrocosmAnimation {

    public enum Stage {
        START,
        EVOLUTION,
        CONVERGENCE,
        SETTLEMENT
    }

    public final Stage stage;
    public final int loop;
    public final double fraction, variation;

    private MicrocosmAnimation(Stage stage, int loop, double fraction, long seed) {
        this.stage = stage;
        this.loop = loop;
        this.fraction = fraction;
        variation = Math.sin((seed & 0xffff) + loop * 2.39996323);
    }

    public static MicrocosmAnimation sample(double elapsed, int ticks, long seed) {
        if (ticks <= 0) throw new IllegalArgumentException("Invalid animation duration");
        double t = Math.max(0, Math.min(ticks, elapsed));
        double unit = Math.min(20, ticks / 10.0);
        if (t < 2 * unit) return new MicrocosmAnimation(Stage.START, 0, t / (2 * unit), seed);
        if (t >= ticks - unit) return new MicrocosmAnimation(Stage.SETTLEMENT, 0, 1 - (ticks - t) / unit, seed);
        if (t >= ticks - 3 * unit)
            return new MicrocosmAnimation(Stage.CONVERGENCE, 0, 1 - (ticks - unit - t) / (2 * unit), seed);
        double span = ticks - 5 * unit;
        // Fit whole loops to the available span so convergence never cuts a loop in half.
        long loops = Math.max(1, Math.round(span / 160));
        double position = (t - 2 * unit) / span * loops;
        return new MicrocosmAnimation(Stage.EVOLUTION, (int) position, position - (int) position, seed);
    }
}
