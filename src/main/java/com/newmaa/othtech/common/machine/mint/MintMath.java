package com.newmaa.othtech.common.machine.mint;

/** Pure recipe values and batch sizing, shared by the controller, NEI and offline checks. */
public final class MintMath {

    public static final int GT_GOLD = 15;
    public static final int GOLD_PER_RUN = 4;
    public static final int MAX_PARALLEL = 64;

    private static final int LV = 32;
    private static final int UV = 524_288;

    // GTNH 2.9.0, CoreMod 2.9.99: count non-transparent pixels on the 100-value icon, excluding the common base.
    // Nearest GT dye by squared RGB distance, lowest damage on ties. Client resource packs never change a recipe.
    // Rows follow die IDs 1..14. Columns are vanilla dye damage, in this order:
    // black, red, green, brown, blue, purple, cyan, light gray, gray, pink, lime, yellow, light blue, magenta, orange,
    // white.
    // spotless:off
    private static final int[][] DYES = {
        { 0, 0, 0, 24, 0, 0, 0, 0, 0, 0, 0, 13, 0, 0, 23, 0 }, // Technician
        { 0, 12, 0, 15, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 29, 1 }, // Adventure
        { 24, 0, 0, 0, 0, 0, 0, 0, 0, 4, 0, 4, 0, 0, 25, 0 }, // Bees
        { 50, 2, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 4, 0 }, // Survivor
        { 48, 0, 0, 4, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 0 }, // Witch
        { 0, 0, 0, 14, 0, 8, 0, 5, 18, 4, 0, 0, 0, 3, 0, 0 }, // DarkWizard
        { 6, 10, 0, 6, 0, 0, 3, 11, 5, 0, 0, 2, 0, 0, 4, 1 }, // Space
        { 0, 10, 0, 28, 0, 0, 0, 0, 0, 2, 0, 0, 0, 0, 6, 0 }, // Blood
        { 11, 0, 0, 0, 0, 0, 0, 3, 9, 0, 0, 5, 0, 0, 8, 7 }, // Cook
        { 35, 0, 0, 8, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0 }, // Forestry
        { 0, 5, 0, 15, 0, 0, 0, 1, 13, 5, 1, 0, 0, 0, 0, 0 }, // Farmer
        { 8, 0, 0, 10, 0, 0, 0, 0, 8, 0, 0, 0, 0, 0, 11, 0 }, // Flower
        { 12, 0, 0, 11, 0, 0, 0, 2, 9, 0, 0, 0, 0, 0, 1, 0 }, // Smith
        { 14, 0, 0, 2, 0, 0, 0, 0, 8, 0, 10, 0, 0, 0, 0, 0 }  // Chemist
    };
    // spotless:on

    private MintMath() {}

    public static int[] denominations() {
        return new int[] { 1, 10, 100, 1_000, 10_000 };
    }

    public static int dye(int id, int vanillaDamage) {
        if (id < 1 || id > DYES.length || vanillaDamage < 0 || vanillaDamage >= 16) return 0;
        return DYES[id - 1][vanillaDamage];
    }

    public static int pixels(int id) {
        if (id < 1 || id > DYES.length) return 0;
        int count = 0;
        for (int amount : DYES[id - 1]) count += amount;
        return count;
    }

    public static int baseEUt(int id, boolean issue) {
        if (id < 1 || id > GT_GOLD) return 0;
        return issue && id != GT_GOLD ? 491_520 : 24;
    }

    public static int baseTicks(int id, boolean issue) {
        if (id < 1 || id > GT_GOLD) return 0;
        if (id == GT_GOLD) return 200;
        return issue ? pixels(id) * 10 : 400;
    }

    /** Voltage of one packet gates both the recipe and the parallel tier, independently of amperage. */
    public static int limit(int id, boolean issue, long voltage) {
        if (id < 1 || id > GT_GOLD) return 0;
        int minimum = issue && id != GT_GOLD ? UV : LV;
        if (voltage < minimum) return 0;
        int parallel = 1;
        while (parallel < MAX_PARALLEL && voltage >= minimum * parallel * 4L) parallel *= 4;
        return parallel;
    }

    /** Paid batches cannot shrink or change overclocks when hatches are replaced. */
    public static boolean canSupply(int id, boolean issue, int parallel, long cost, long voltage, long availableEUt) {
        return parallel > 0 && cost > 0 && availableEUt >= cost && limit(id, issue, voltage) >= parallel;
    }

    /** Both limits count whole recipe runs. A rejected plan has no inventory or power side effects. */
    public static Plan plan(int id, boolean issue, long voltage, long availableEUt, int materialLimit,
        int outputLimit) {
        int parallel = Math.min(limit(id, issue, voltage), Math.min(materialLimit, outputLimit));
        int unitEUt = baseEUt(id, issue);
        if (parallel <= 0 || availableEUt < unitEUt) return null;
        parallel = (int) Math.min(parallel, availableEUt / unitEUt);

        // Only the power left after maximizing parallelism may accelerate this batch.
        long eut = (long) parallel * unitEUt;
        int ticks = baseTicks(id, issue);
        while (ticks > 1 && eut <= availableEUt / 4) {
            eut *= 4;
            ticks = Math.max(1, ticks / 4);
        }
        return new Plan(parallel, ticks, eut);
    }

    public static final class Plan {

        public final int parallel;
        public final int ticks;
        /** Positive EU/t for the entire batch, including overclocks. */
        public final long eut;

        private Plan(int parallel, int ticks, long eut) {
            this.parallel = parallel;
            this.ticks = ticks;
            this.eut = eut;
        }
    }
}
