package com.newmaa.othtech.common.machine.machineclass.hyperology;

/** Per-output limits. GUI energy is in MeV, the native beam packet stores float keV. */
public final class BeamSettings {

    private BeamSettings() {}

    public static final long RESERVE_UNIT = 1000L * HyperologyLedger.UNIT;
    public static final int COLUMNS = 4;
    public static final int RESERVES = COLUMNS * HyperologyLedger.LANES;
    private static final int[] MAX_RATE = { 510, 5100, 51000, 510000, 5100000 };
    private static final int[] FOCUS = { 95, 98, 99, 100, 100 };
    private static final int[] PROTON_MEV = { 1000, 1000, 51000, 510000, 5100000 };
    private static final int[] ELECTRON_MEV = { 5, 5, 510, 5100, 51000 };

    public static int maximum(int index) {
        if (index >= RESERVES) return Math.toIntExact(HyperologyLedger.CAPACITY / RESERVE_UNIT);
        return switch (index % COLUMNS) {
            case 0 -> 3;
            case 3 -> 100;
            default -> 5100000;
        };
    }

    public static int tier(int particle, int rate, int mev, int focus) {
        if (particle < 1 || particle > 3 || rate < 1 || mev < 1 || focus < 1) return 0;
        for (int i = 0; i < MAX_RATE.length; i++) {
            int energy = particle == 1 ? PROTON_MEV[i] : particle == 2 ? 15 : ELECTRON_MEV[i];
            if (rate <= MAX_RATE[i] && mev <= energy && focus <= FOCUS[i]) return 9 + i;
        }
        return 0;
    }

    public static long cost(int tier, int rate, long voltage) {
        // One second, 10% fixed lens load and 90% proportional to the requested current.
        int max = MAX_RATE[tier - 9];
        return 2 * voltage + (18 * voltage * rate + max - 1) / max;
    }
}
