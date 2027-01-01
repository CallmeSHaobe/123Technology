package com.newmaa.othtech.common.machine.mint;

/** One candidate batch. The controller classifies stacks and supplies only genuine coins of the chosen value. */
public final class MintBatch {

    public static final int COIN = 0;
    public static final int PLATE = 1;
    public static final int FOIL = 2;
    public static final int BLANK = 3;
    public static final int FEATHER = 4;
    public static final int BREAD = 5;
    public static final int DYE = 6;

    private static final int[] VALUES = MintMath.denominations();
    private final int[] perRun = new int[DYE + 16];
    private final int[] counted = new int[perRun.length];
    private final int output;
    private int[] remaining;

    public MintBatch(int id, boolean issue, int value) {
        if (id == MintMath.GT_GOLD && value == 0) {
            perRun[PLATE] = 1;
            perRun[FOIL] = 1;
            output = MintMath.GOLD_PER_RUN;
        } else if (id < 1 || id >= MintMath.GT_GOLD || !validValue(issue, value)) {
            output = 0;
        } else if (issue) {
            perRun[BLANK] = 1;
            perRun[FEATHER] = 1;
            perRun[BREAD] = 64;
            for (int damage = 0; damage < 16; damage++) perRun[DYE + damage] = MintMath.dye(id, damage);
            output = 1;
        } else {
            perRun[COIN] = 101;
            output = 100;
        }
    }

    private static boolean validValue(boolean issue, int value) {
        if (issue) return value == 100;
        for (int denomination : VALUES) {
            if (denomination == value) return true;
        }
        return false;
    }

    public static int circuit(int previous, int incoming) {
        if (incoming < 1 || incoming > MintMath.GT_GOLD) return -1;
        return previous == 0 || previous == incoming ? incoming : -1;
    }

    public int yieldPerRun() {
        return output;
    }

    public void add(int kind, int amount) {
        if (remaining != null) throw new IllegalStateException("Mint batch already reserved");
        if (kind < 0 || kind >= perRun.length || amount <= 0) return;
        // Saturate before adding, even for a bus reporting Integer.MAX_VALUE items.
        int capacity = perRun[kind] * MintMath.MAX_PARALLEL;
        counted[kind] += Math.min(amount, capacity - counted[kind]);
    }

    public int limit() {
        if (output == 0) return 0;
        int runs = MintMath.MAX_PARALLEL;
        for (int kind = 0; kind < perRun.length; kind++) {
            if (perRun[kind] > 0) runs = Math.min(runs, counted[kind] / perRun[kind]);
        }
        return runs;
    }

    public void reserve(int parallel) {
        if (remaining != null) throw new IllegalStateException("Mint batch already reserved");
        if (parallel < 1 || parallel > limit())
            throw new IllegalArgumentException("Invalid mint parallel: " + parallel);
        remaining = new int[perRun.length];
        for (int kind = 0; kind < perRun.length; kind++) remaining[kind] = perRun[kind] * parallel;
    }

    /** Return the exact debit for this stack, leaving extra ingredients untouched. */
    public int take(int kind, int available) {
        if (remaining == null || kind < 0 || kind >= remaining.length || available <= 0) return 0;
        int debit = Math.min(remaining[kind], available);
        remaining[kind] -= debit;
        return debit;
    }

    public boolean settled() {
        if (remaining == null) return false;
        for (int amount : remaining) {
            if (amount != 0) return false;
        }
        return true;
    }
}
