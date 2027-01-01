package com.newmaa.othtech.common.machine.machineclass.hyperology;

import java.math.BigDecimal;
import java.math.BigInteger;

/** Probabilities are in basis points. Each equivalent particle costs 41 eighths of an RP per basis point. */
public final class ProbabilityInterference {

    private ProbabilityInterference() {}

    public static final int OFF = 0, STORE = 1, SPEND = 2;
    public static final int CERTAIN = 10_000;
    public static final long PARTICLES = 51_250;
    public static final int QFT_WEIGHT = 1, EYE_WEIGHT = 128, LOG_WEIGHT = 128;
    public static final long OBSERVATION = PARTICLES * LOG_WEIGHT * (HyperologyLedger.LOG_BATCH / 144);
    public static final long EIGHTHS = 8;
    private static final long STEP = PARTICLES * EIGHTHS / CERTAIN;

    public static int waterWeight(int tier) {
        return switch (tier) {
            case 1 -> 1;
            case 2 -> 2;
            case 3 -> 4;
            case 5 -> 8;
            case 6 -> 16;
            default -> throw new IllegalArgumentException("Unsupported purification tier " + tier);
        };
    }

    public static final class Result {

        public final int before, after, parallels;
        /** Signed change to the team account, in eighths. */
        public final long delta;

        private Result(int before, int after, int parallels, long batchStep) {
            this.before = before;
            this.after = after;
            this.parallels = parallels;
            delta = Math.multiplyExact(before - after, batchStep);
        }
    }

    public static Result calculate(int chance, int parallels, int weight, int mode, int target, BigInteger balance) {
        if (chance < 0 || chance > CERTAIN || parallels <= 0 || weight <= 0) throw new IllegalArgumentException();
        long batchStep = Math.multiplyExact(STEP * parallels, weight);
        int after = chance;
        if (target >= 0 && target <= CERTAIN) {
            if (mode == STORE && target < chance) after = target;
            if (mode == SPEND && target > chance && balance.signum() > 0) {
                long affordable = balance.min(BigInteger.valueOf(Long.MAX_VALUE))
                    .longValue() / batchStep;
                after += (int) Math.min(target - chance, affordable);
            }
        }
        return new Result(chance, after, parallels, batchStep);
    }

    /** GT rolls 0..9999 and compares with <= in percentage units, including a roll of zero. */
    public static float waterThreshold(int after) {
        return (after - 1) / 100.0f;
    }

    public static String particles(BigInteger eighths) {
        return new BigDecimal(eighths).divide(BigDecimal.valueOf(EIGHTHS))
            .toPlainString();
    }

    public static String percent(int chance) {
        return BigDecimal.valueOf(chance, 2)
            .toPlainString() + "%";
    }
}
