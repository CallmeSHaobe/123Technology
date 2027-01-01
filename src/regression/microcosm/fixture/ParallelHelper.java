package gregtech.api.util;

/** Force the failure path, including the original refund. Count rolls across reloads. */
public final class ParallelHelper {

    public static int rolls;

    public static long calculateIntegralChancedOutputMultiplier(int chance, int parallels) {
        rolls++;
        return 0;
    }
}
