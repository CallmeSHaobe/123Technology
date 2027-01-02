package com.newmaa.othtech.common.machine.bureau;

import java.util.function.IntUnaryOperator;

/** Reusable district ledger. Each transaction reads a fresh GT snapshot, with the office at index zero. */
public final class BureauDistrict {

    public static final int MIN_TIER = 1;
    public static final int MAX_TIER = 6;
    public static final int LIMIT = 400_000;
    public static final int BUDGET = 1_230;
    private static final int CAP = LIMIT - 1;

    public static boolean validTier(int tier) {
        return tier >= MIN_TIER && tier <= MAX_TIER;
    }

    public static int radius(int tier) {
        if (!validTier(tier)) throw new IllegalArgumentException("Invalid bureau tier " + tier);
        return 1 << (tier - MIN_TIER);
    }

    public static int span(int tier) {
        return 2 * radius(tier) + 1;
    }

    public static int capacity(int tier) {
        int width = span(tier);
        return (width * width - 1) * CAP;
    }

    /** Doubling the radius quadruples the shared per-second processing budget. */
    public static int budget(int tier) {
        int r = radius(tier);
        return BUDGET * r * r;
    }

    public static boolean contains(int tier, int dx, int dz) {
        int r = radius(tier);
        return dx >= -r && dx <= r && dz >= -r && dz <= r;
    }

    @FunctionalInterface
    public interface Reader {

        int get(int chunkX, int chunkZ);
    }

    @FunctionalInterface
    public interface Writer {

        void add(int chunkX, int chunkZ, int amount);
    }

    public final int tier;
    private final int[] amounts;
    private final byte[] dx;
    private final byte[] dz;
    private int nextReceiver = 1;
    private int x;
    private int z;
    private long total;
    private int lastSmog;

    public BureauDistrict() {
        this(MIN_TIER);
    }

    public BureauDistrict(int tier) {
        this.tier = tier;
        int width = span(tier);
        int r = radius(tier);
        amounts = new int[width * width];
        dx = new byte[amounts.length];
        dz = new byte[amounts.length];
        int index = 1;
        for (int row = -r; row <= r; row++) {
            for (int col = -r; col <= r; col++) {
                if (row == 0 && col == 0) continue;
                dx[index] = (byte) col;
                dz[index++] = (byte) row;
            }
        }
    }

    public long read(int centerX, int centerZ, Reader reader) {
        x = centerX;
        z = centerZ;
        total = 0;
        for (int i = 0; i < amounts.length; i++) {
            amounts[i] = reader.get(x + dx[i], z + dz[i]);
            total += amounts[i];
        }
        return total;
    }

    public long total() {
        return total;
    }

    /** Litres accepted in the last regulation round, independent of subsequent pollution readings. */
    public int lastSmog() {
        return lastSmog;
    }

    /** Returns true only if the tanks refused part of this round's surplus. */
    public boolean regulate(Writer writer, IntUnaryOperator fillSmog) {
        lastSmog = 0;
        long movable = amounts[0];
        for (int i = 1; i < amounts.length; i++) movable += Math.max(0, amounts[i] - CAP);
        int budget = (int) Math.min(budget(tier), movable);
        if (budget == 0) return false;

        // Only successful liquefaction spends the shared budget.
        int surplus = (int) Math.min(budget, Math.max(0L, total - capacity(tier)));
        if (surplus > 0) lastSmog = fillSmog.applyAsInt(surplus);
        int remaining = budget - lastSmog;
        while (remaining > 0) {
            int receivers = 0;
            for (int i = 1; i < amounts.length; i++) {
                if (amounts[i] < CAP) receivers++;
            }
            if (receivers == 0) break;
            int share = (remaining + receivers - 1) / receivers;
            // Small emissions may cover only a few receivers. Resume where the last round stopped.
            for (int n = 1; n < amounts.length && remaining > 0; n++) {
                int i = nextReceiver++;
                if (nextReceiver == amounts.length) nextReceiver = 1;
                if (amounts[i] >= CAP) continue;
                int credit = Math.min(Math.min(remaining, share), CAP - amounts[i]);
                change(writer, i, credit);
                remaining -= credit;
            }
        }
        // Debit the center first. An outer chunk can donate only its own excess above the cap.
        int debit = budget - remaining;
        for (int i = 0; i < amounts.length && debit > 0; i++) {
            int available = i == 0 ? amounts[i] : Math.max(0, amounts[i] - CAP);
            int take = Math.min(available, debit);
            if (take > 0) change(writer, i, -take);
            debit -= take;
        }
        return lastSmog < surplus;
    }

    /** Called on a fresh snapshot immediately before any shutdown or hatch removal. */
    public long clear(Writer writer) {
        if (total < LIMIT) return 0;
        return clearFiled(writer);
    }

    /** Check the 400,000 threshold when filing. Natural decay during the reading period is not a veto. */
    public long clearFiled(Writer writer) {
        long cleared = total;
        for (int i = 0; i < amounts.length; i++) {
            if (amounts[i] > 0) change(writer, i, -amounts[i]);
        }
        return cleared;
    }

    private void change(Writer writer, int i, int delta) {
        writer.add(x + dx[i], z + dz[i], delta);
        amounts[i] += delta;
        total += delta;
    }
}
