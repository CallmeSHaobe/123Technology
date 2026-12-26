package com.newmaa.othtech.common.machine.machineclass;

public final class DeepSeikoDurationCheck {

    private DeepSeikoDurationCheck() {}

    public static void main(String[] args) {
        for (float card : new float[] { 1.08f, 1.16f, 1.25f, DeepSeikoMath.COMPUTE_MULT_CAP }) {
            expect(20, 1, 1, false, card);
            expect(4, 1, 1, true, card);
        }
        // D999 at base ring levels processes 625,000 points per tick after the ultimate upgrade.
        expect(4, 2_500_000, 1, true, 1.25f);
        expect(5, 2_500_001, 1, true, 1.25f);
        expect(10, 6_250_000, 1, true, 1.25f);
        expect(53, 6_250_000, 65_536, true, 1.25f);
        expect(53, 6_250_000, Integer.MAX_VALUE, true, 1.25f);
    }

    private static void expect(int expected, long points, int parallel, boolean ultimate, float card) {
        int ticks = DeepSeikoMath.becDurationTicks(points, parallel, ultimate, 1, 1, card);
        if (ticks != expected) {
            throw new AssertionError("Expected " + expected + " ticks, got " + ticks + " for " + points + " points");
        }
    }
}
