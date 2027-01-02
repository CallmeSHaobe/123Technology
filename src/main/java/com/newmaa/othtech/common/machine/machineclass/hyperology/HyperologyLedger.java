package com.newmaa.othtech.common.machine.machineclass.hyperology;

/** Server-thread only. EU moves from free storage to a module account, then into a committed batch. */
public final class HyperologyLedger {

    // One atomic constituent per 5.1 mol batch. The smallest inventory unit is one native beam count.
    public static final long UNIT = 1_000_000L;
    public static final long CAPACITY = 51_000_000_000L * UNIT;

    public static long restoreParticles(long value, boolean legacy) {
        long scale = legacy ? UNIT : 1;
        return Math.max(0, Math.min(CAPACITY / scale, value)) * scale;
    }

    public static final int MAX_FIELD = 51_000_000;
    public static final int NEGATIVE = 5;
    public static final int LANES = 8;
    public static final int MODULE_ACCOUNTS = 9;
    public static final int CHANNELS = MODULE_ACCOUNTS + LANES - 1;

    // Lane one uses the visible account. The remaining lanes charge independently.
    public static int laneAccount(int lane) {
        return lane == 0 ? StarPart.BEAM.channel() : MODULE_ACCOUNTS + lane - 1;
    }

    public long displayCharge(int channel, boolean goal) {
        long sum = goal ? target(channel) : balance(channel);
        if (channel == StarPart.BEAM.channel()) for (int i = 1; i < LANES; i++) {
            sum += goal ? target(laneAccount(i)) : balance(laneAccount(i));
        }
        return sum;
    }

    public boolean withdrawBeam(int particle, int count, long reserve) {
        if (count <= 0 || reserve < 0 || reserve > CAPACITY) return false;
        switch (particle) {
            case 1 -> {
                if (protons - reserve < count) return false;
                protons -= count;
            }
            case 2 -> {
                if (neutrons - reserve < count) return false;
                neutrons -= count;
            }
            case 3 -> {
                if (electrons - reserve < count) return false;
                electrons -= count;
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    private static final int[] FIELDS = { 5100, 51000, 510000, 5100000, MAX_FIELD };
    public static final int STABLE_FIELD_LIMIT = field(12);

    public static boolean isUnstable(int bs, int bn) {
        return Math.max(bs, bn) > STABLE_FIELD_LIMIT;
    }

    // Even all fully paid accounts must be refundable into a single long.
    public static final long ACCOUNT_LIMIT = Long.MAX_VALUE / CHANNELS;
    private final long[] prepaid = new long[CHANNELS];
    private final long[] requested = new long[CHANNELS];
    private int next;
    // A single, indivisible batch of unobservable log0. There is no hatch access to this tank.
    public static final int LOG_BATCH = 9216;
    private boolean logReady;
    public long free;
    public long protons, neutrons, electrons;

    public int logBuffer() {
        return logReady ? LOG_BATCH : 0;
    }

    public boolean storeLog() {
        if (logReady) return false;
        logReady = true;
        return true;
    }

    public boolean takeLog() {
        if (!logReady) return false;
        logReady = false;
        return true;
    }

    public static int field(int tier) {
        return FIELDS[tier - 9];
    }

    public static int parallel(int tier, boolean atomic) {
        return atomic ? 256 << (2 * (tier - 9)) : 256 << (2 * (Math.max(11, tier) - 11));
    }

    public static long cost(long eut, int ticks, int count) {
        return Math.multiplyExact(Math.multiplyExact(eut, ticks), count);
    }

    public static int duration(int ticks, long batchPower, long power) {
        while (ticks > 1 && batchPower > 0 && batchPower <= power / 4) {
            batchPower *= 4;
            ticks = Math.max(1, ticks / 4);
        }
        return ticks;
    }

    public static final class Pole {

        public final int strength, boron, sulfur, excited;
        public final long ignition, maintenance;

        public Pole(int strength) {
            this.strength = Math.min(MAX_FIELD, Math.max(0, strength));
            long s = this.strength;
            ignition = s * 510_000L;
            maintenance = s == 0 ? 0 : (long) Math.ceil(Math.pow(s, 1.2) * 5.1 + 51000);
            boron = (int) ((4845 * s + 999) / 1000);
            sulfur = (int) ((255 * s + 999) / 1000);
            excited = (int) ((51 * s + 999) / 1000);
        }
    }

    // Positive delta deposits material, negative delta withdraws it. In atomic recipes a proton travels with an
    // electron.
    public int limit(long pairs, long n, int maximum) {
        return Math
            .min(room(protons, pairs, maximum), Math.min(room(electrons, pairs, maximum), room(neutrons, n, maximum)));
    }

    private static int room(long available, long delta, int cap) {
        if (delta < -CAPACITY || delta > CAPACITY) return 0;
        return delta == 0 ? cap : (int) Math.min(cap, delta > 0 ? (CAPACITY - available) / delta : available / -delta);
    }

    public boolean transfer(long pairs, long n, int count) {
        if (count < 1 || limit(pairs, n, count) < count) return false;
        protons += pairs * count;
        electrons += pairs * count;
        neutrons += n * count;
        return true;
    }

    public long balance(int channel) {
        return prepaid[channel];
    }

    public long target(int channel) {
        return requested[channel];
    }

    public void request(int channel, long amount) {
        if (amount < 0 || amount > ACCOUNT_LIMIT) throw new IllegalArgumentException("Invalid energy target");
        if (amount != requested[channel]) {
            free = Math.addExact(free, prepaid[channel]);
            prepaid[channel] = 0;
            requested[channel] = amount;
        }
    }

    public boolean ready(int channel) {
        return requested[channel] > 0 && prepaid[channel] == requested[channel];
    }

    public void commit(int channel) {
        if (!ready(channel)) throw new IllegalStateException("Unpaid batch");
        prepaid[channel] = requested[channel] = 0;
    }

    public long missing() {
        long total = 0;
        for (int i = 0; i < CHANNELS; i++) total = Math.addExact(total, requested[i] - prepaid[i]);
        return Math.max(0, total - free);
    }

    public void distribute() {
        int start = next;
        for (int i = 0; i < CHANNELS && free > 0; i++) {
            int k = (i + start) % CHANNELS;
            long eu = Math.min(free, requested[k] - prepaid[k]);
            if (eu == 0) continue;
            prepaid[k] += eu;
            free -= eu;
            next = (k + 1) % CHANNELS;
        }
    }

    // Reload always cancels uncommitted orders. Older saves allowed larger per-account balances.
    public void refundSaved(int channel, long amount, long paid) {
        requested[channel] = prepaid[channel] = 0;
        long refund = Math.max(0, Math.min(amount, paid));
        free += Math.min(Long.MAX_VALUE - free, refund);
    }
}
