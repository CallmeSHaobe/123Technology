package com.newmaa.othtech.common.machine.machineclass;

/** Arithmetic shared by the reactor, controller tooltip and dedicated batteries. */
public final class NuclearBlastCalculator {

    public static final int EV = 4;
    public static final int UHV = 9;
    public static final int DURATION_TICKS = 100;
    private static final int[] RECOVERY_PERCENT = { 25, 30, 45, 60, 80, 100 };

    private NuclearBlastCalculator() {}

    public static int recoveryPercent(int tier) {
        return RECOVERY_PERCENT[tier - EV];
    }

    public static long capacityEU(int tier) {
        return 6_400_000L << (2 * (tier - EV));
    }

    public static boolean acceptsTier(int machineTier, int itemTier) {
        return machineTier >= EV && machineTier <= UHV && (machineTier == UHV || itemTier <= machineTier);
    }

    /** IC2 produces 5 EU/t per pulse before the pack multiplier, until the next reactor cycle. */
    public static double remainingEU(int cells, double pulseOutput, int remainingCycles, int cycleTicks,
        double nuclearMultiplier) {
        int pulsesPerCell = 1 + cells / 2;
        return 5.0D * nuclearMultiplier
            * cycleTicks
            * Math.max(0, remainingCycles)
            * pulseOutput
            * cells
            * pulsesPerCell;
    }

    public static long recoveredEU(int tier, double remainingEU) {
        return (long) (remainingEU * recoveryPercent(tier) / 100.0D);
    }

    /** Cap first so that a full reactor still benefits from the higher tiers. */
    public static float explosionPower(int tier, float rodPower, float limit) {
        if (tier == UHV || !(limit > 0) || !(rodPower > 0)) return 0;
        return Math.min(rodPower, limit) * (100 - recoveryPercent(tier)) / (100 - recoveryPercent(EV));
    }

    public static long chargeRoom(long storedEU, long capacityEU, boolean nuclear) {
        return Math.max(0L, (nuclear ? Long.MAX_VALUE : capacityEU) - storedEU);
    }
}
