package com.newmaa.othtech.common.machine.machineclass.blacksun;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.util.function.BiPredicate;

/**
 * Black Sun tuning. Flows are litres per second except the five-second annihilation batch.
 * Wireless transfers use integer EU for the complete interval, never a narrowed long EU/t.
 */
public final class BlackSunMath {

    private BlackSunMath() {}

    /** remaining is always paid work. A failed attempt has already covered its idle interval. */
    public static final class CycleClock {

        private int remaining, retry, paused;

        public int remaining() {
            return remaining;
        }

        public int retry() {
            return retry;
        }

        public int paused() {
            return paused;
        }

        // Before batchPower existed, remaining was a delay, not proof of payment.
        public void restore(int interval, boolean paid, int left, Integer delay, int stopped) {
            remaining = paid ? Math.max(0, Math.min(interval, left)) : 0;
            retry = remaining > 0 ? 0 : Math.max(0, Math.min(interval, delay == null ? left : delay));
            paused = Math.max(0, Math.min(interval - 1, stopped));
        }

        public boolean ready(boolean enabled) {
            return enabled && remaining == 0 && retry == 0;
        }

        public void start(boolean accepted, int interval) {
            if (accepted) remaining = interval;
            else retry = interval;
        }

        public boolean advance(boolean enabled, int interval) {
            if (retry > 0) retry--;
            else if (enabled) {
                if (remaining > 0) remaining--;
            } else if (++paused >= interval) {
                paused = 0;
                return true;
            }
            return false;
        }
    }

    public static final long NORMAL_FATIGUE = 211680000L, BOOSTED_FATIGUE = 264600000L;
    public static final int[] MAX_MASS = { 64, 512, 1600 };
    private static final double[] MASS = { 0, 1, 64, 512, 1600 };
    private static final double[] LIFE = { 0, 1800, 21600, 64800, 172800 };
    private static final double[] HOURS = { 0, 0, 24, 72, 168 };
    private static final int[] SYNC = { 100, 95, 90, 85, 80, 73, 65 };
    public static final double[] EXPONENT = { 1.24, 1.36, 1.40, 1.06, 1.09, 1.15, .50 };
    public static final double[] RESIDUE = { .05, .08, .25, .01, .02, .03, 1 };
    public static final double[] GROWTH = { 1, 1, 1, 1.5, 2, 4, .1 };
    // Half-points of polarization energy per litre. Time and space are independent products.
    public static final int[] HALF_V = { 1, 8, 512, 512, 1024, 256, 512, 1024, 2048, 4096, 8192 };
    public static final int[] DEPTH = { 1, 2, 3, 3, 4, 5, 6, 7, 8, 9, 10 };
    public static final long EU_PER_HALF_V = 10000000000000L;

    public static BigInteger energy(double power, int ticks) {
        if (!Double.isFinite(power) || power < 0) throw new IllegalArgumentException("Invalid power");
        return BigDecimal.valueOf(power)
            .multiply(BigDecimal.valueOf(ticks))
            .setScale(0, RoundingMode.CEILING)
            .toBigIntegerExact();
    }

    public static BigInteger siphon(int tier, int n, boolean boosted) {
        long base = 2147483640L * (tier == 0 ? 768 : 12288);
        if (!boosted) return BigInteger.valueOf(base)
            .multiply(BigInteger.valueOf(20L * n * n));
        return energy(base * Math.pow(n, 1.8), 20);
    }

    // Use a common multiple of all source rates, including both protomatter tiers.
    // This keeps mixed requests and the 6/5 boost exact up to allocation.
    public static final class SiphonLoad {

        private static final long NORMAL = 96000000L, BOOSTED = NORMAL * 6 / 5;
        private final long units;

        public SiphonLoad(long units) {
            this.units = units;
        }

        public static long demand(long litres, int rate) {
            if (rate <= 0 || NORMAL % rate != 0) throw new IllegalArgumentException("Invalid siphon rate: " + rate);
            return litres * (NORMAL / rate);
        }

        public int parallel(int limit, boolean boosted) {
            long perParallel = boosted ? BOOSTED : NORMAL;
            return (int) Math.min(limit, 1 + (units - 1) / perParallel);
        }

        public boolean preferBoost(int tier, int plain, int enhanced) {
            if (enhanced == 0) return false;
            if (plain * NORMAL >= units && enhanced * BOOSTED >= units) {
                return siphon(tier, enhanced, true).compareTo(siphon(tier, plain, false)) <= 0;
            }
            return enhanced * BOOSTED >= plain * NORMAL;
        }

        public double fraction(int n, boolean boosted) {
            long work = n * (boosted ? BOOSTED : NORMAL);
            return work >= units ? 1 : (double) work / units;
        }

        public static double shared(int rate, int count, int n, boolean boosted) {
            return n * (boosted ? BOOSTED : NORMAL) / (double) demand(count, rate);
        }
    }

    public static double restraint(long inventory) {
        return 1e12 * Math.pow(inventory / 1e6, .25);
    }

    public static double excitation(int tier, long inventory, int n) {
        return restraint(inventory) + 1e10 * Math.sqrt(inventory) * (tier == 0 ? .25 : 1) * Math.pow(n, 1.5);
    }

    public static double marginal(double x) {
        return Math.min(1000, x) + .5 * Math.max(0, Math.min(9000, x - 1000))
            + .2 * Math.max(0, Math.min(90000, x - 10000))
            + .05 * Math.max(0, Math.min(900000, x - 100000))
            + .01 * Math.max(0, x - 1000000);
    }

    public static double production(int tier, long inventory, int logN, int medium, double fatigue) {
        double sync = Math.min(100, SYNC[logN] + (medium == 1 ? 10 : medium == 2 ? 20 : medium == 3 ? 35 : 0)) * .01;
        double x = Math.sqrt(inventory) * (tier == 0 ? .25 : 1) * (1 << logN) * sync * sync / 16;
        double ratio = 1 - fatigue / (medium == 3 ? BOOSTED_FATIGUE : NORMAL_FATIGUE);
        return Math.min(marginal(x), 25000 + 73500 * Math.sqrt(Math.max(0, ratio)));
    }

    // Each bit assigns one unfiltered tank to the second fluid. Only the shared ME cache can
    // hold both. A negative result means no whole-batch assignment fits, even after splitting.
    public static int assignOutputTanks(long first, long second, long shared, long[] tanks) {
        for (int mask = 0; mask < (1 << tanks.length); mask++) {
            long a = first;
            long b = second;
            for (int i = 0; i < tanks.length; i++) {
                if ((mask & (1 << i)) == 0) a -= tanks[i];
                else b -= tanks[i];
            }
            if (Math.max(0, a) <= shared - Math.max(0, b)) return mask;
        }
        return -1;
    }

    // Split the new half-stable equivalent before rounding. A half litre costs 100
    // hundredths, a full litre 1,600. Only fractional work carries into the next batch.
    public static final class Split {

        public final long normal, stable;
        public final int normalCarry, stableCarry;

        public Split(long free, int percent, int previousNormal, int previousStable, long capacity, long halfRoom,
            long fullRoom, boolean automatic) {
            long fullUnits = free * percent + previousStable;
            long halfUnits = free * (100 - percent) + previousNormal;
            long maxFull = Math.min(fullRoom, capacity / 16);
            stable = Math.min(maxFull, fullUnits / 1600);
            if (automatic && percent > 0 && percent < 100 && (maxFull == 0 || stable < fullUnits / 1600)) {
                // Redirect only newly blocked work. Don't spend the fraction held for future stable output.
                halfUnits += Math.max(0, free * percent - 1600 * stable);
                stableCarry = previousStable;
            } else {
                stableCarry = maxFull == 0 ? previousStable : (int) (fullUnits % 1600);
            }
            normal = Math.min(Math.min(halfRoom, capacity - stable * 16), halfUnits / 100);
            normalCarry = halfRoom == 0 ? previousNormal : (int) (halfUnits % 100);
        }
    }

    public static double mediumCost(double x, int logN, int medium) {
        if (medium == 0) return 0;
        return x * logN / (medium == 1 ? 16 : medium == 2 ? 64 : 8);
    }

    /** Read-only during selection. All candidates start with the same stock, output space and rounding credits. */
    public static final class BreedingRequest {

        public int tier, percent, medium, normalCarry, stableCarry;
        public long live, toKeep, capacity, rateLimit, halfRoom, fullRoom, mediumAvailable;
        public double fatigue, fraction, mediumCredit;

        public BreedingBatch select(int maxLog, boolean automatic, BiPredicate<Long, Long> fits) {
            BreedingBatch best = null;
            long limit = rateLimit > 0 ? Math.min(capacity, rateLimit * 16) : capacity;
            long room = toKeep + (percent < 100 ? halfRoom : 0) + (percent > 0 ? fullRoom * 16 : 0);
            // A higher setting can run out of medium while a lower one still has enough.
            // Scan in ascending order so ties always use the cheaper excitation.
            for (int log = automatic ? 0 : maxLog; log <= maxLog; log++) {
                int med = log == 0 ? 0 : medium;
                BreedingBatch trial = plan(log, med, limit, automatic, fits);
                if (med != 0 && mediumAvailable < trial.fluidCost + (med == 2 ? trial.split.stable : 0)) {
                    trial = plan(log, 0, limit, automatic, fits);
                }
                if (best == null || trial.betterThan(best)) best = trial;
                // Carried work can finish this cycle on top of the rate limit for new work.
                if (best.actual >= capacity || best.actual >= room) break;
            }
            return best;
        }

        private BreedingBatch plan(int log, int med, long limit, boolean automatic, BiPredicate<Long, Long> fits) {
            double physical = production(tier, live, log, med, fatigue) * 16 + fraction;
            long total = Math.min(limit, (long) physical);
            long keep = Math.min(toKeep, total);
            long free = total - keep;
            Split split = new Split(
                free,
                percent,
                normalCarry,
                stableCarry,
                capacity - keep,
                halfRoom,
                fullRoom,
                automatic);
            split = fitMixed(split, free, capacity - keep, fits);
            long credited = (keep + split.normal + 16 * split.stable) * 100 + split.normalCarry
                + split.stableCarry
                - normalCarry
                - stableCarry;
            // Ignore discarded work when breaking ties on a full tank or a shared ME cache.
            boolean clipped = credited < total * 100 || total >= limit;
            return new BreedingBatch(log, med, keep, split, physical, med == medium ? mediumCredit : 0, clipped);
        }

        // Shrink both outputs together on a shared ME cache. A single-fluid tank uses a second, prepaid pass.
        private Split fitMixed(Split plan, long free, long remaining, BiPredicate<Long, Long> fits) {
            if (plan.normal == 0 || plan.stable == 0 || fits.test(plan.normal, plan.stable)) return plan;
            if (!fits.test(1L, 1L)) return plan;
            long lo = 0, hi = free;
            Split best = null;
            while (lo < hi) {
                long mid = (lo + hi + 1) / 2;
                Split trial = new Split(
                    mid,
                    percent,
                    normalCarry,
                    stableCarry,
                    remaining,
                    plan.normal,
                    plan.stable,
                    false);
                if (trial.stable == 0 || trial.normal == 0 || fits.test(trial.normal, trial.stable)) {
                    lo = mid;
                    best = trial;
                } else hi = mid - 1;
            }
            return best == null ? plan : best;
        }
    }

    public static final class BreedingBatch {

        public final int log, medium;
        public final long keep, actual, fluidCost;
        public final Split split;
        public final double fraction, mediumCredit;
        private final boolean clipped;

        private BreedingBatch(int log, int medium, long keep, Split split, double physical, double credit,
            boolean clipped) {
            this.log = log;
            this.medium = medium;
            this.keep = keep;
            this.split = split;
            this.clipped = clipped;
            actual = keep + split.normal + 16 * split.stable;
            fraction = physical - Math.floor(physical);
            double cost = mediumCost(actual / 16D, log, medium);
            fluidCost = Math.max(0, (long) Math.ceil(cost - credit));
            mediumCredit = credit + fluidCost - cost;
        }

        private boolean betterThan(BreedingBatch other) {
            if (actual != other.actual) return actual > other.actual;
            // At low seed counts an entire cycle can be fractional. Don't stall those batches at 1x.
            int pending = split.normalCarry + split.stableCarry;
            int previous = other.split.normalCarry + other.split.stableCarry;
            if (pending != previous) return pending > previous;
            return !clipped && fraction > other.fraction;
        }
    }

    public static int depth(long halfV, int tier) {
        return Math.min(tier == 0 ? 6 : 10, 63 - Long.numberOfLeadingZeros(1 + halfV / 2000000));
    }

    public static long reserve(int depth) {
        return ((1L << depth) - 1) * 2000000;
    }

    public static double exponent(int index, double mass) {
        if (index == 2 && mass >= 1600) return 1.4;
        return Math.min(EXPONENT[index], 1.24 + .12 * Math.max(0, Math.min(1, (mass - 512) / 1088)));
    }

    private static double cube(double n) {
        return n * n * n;
    }

    public static double life(double m) {
        for (int i = 1; i < MASS.length; i++) if (m <= MASS[i]) {
            double low = cube(MASS[i - 1]);
            return LIFE[i - 1] + (LIFE[i] - LIFE[i - 1]) * (cube(m) - low) / (cube(MASS[i]) - low);
        }
        return LIFE[4];
    }

    public static double decay(double m, double seconds) {
        double s = life(m) - seconds;
        if (s <= 1e-6) return 0;
        for (int i = 1; i < LIFE.length; i++) if (s <= LIFE[i]) {
            double low = cube(MASS[i - 1]);
            return Math.cbrt(low + (cube(MASS[i]) - low) * (s - LIFE[i - 1]) / (LIFE[i] - LIFE[i - 1]));
        }
        return MASS[4];
    }

    public static double grow(double m, int tier, double seconds) {
        if (m <= 0 || seconds <= 0 || m >= MAX_MASS[tier]) return m;
        // Below mass one, recover along the first growth segment.
        for (int i = 2; i < MASS.length && m < MAX_MASS[tier]; i++) {
            if (m >= MASS[i]) continue;
            double speed = (MASS[i] - MASS[i - 1]) / ((HOURS[i] - HOURS[i - 1]) * 3600);
            double toNext = (MASS[i] - m) / speed;
            if (seconds + 1e-7 < toNext) return m + speed * seconds;
            seconds -= toNext;
            m = MASS[i];
        }
        return Math.min(m, MAX_MASS[tier]);
    }

    // A chamber can be cold while a neighbouring chamber is working. Within each bank
    // the automatic equalizer divides whole litres exactly, including very small seeds.
    public static final class Chambers {

        public static final int COUNT = 16;
        public final long[] live = new long[COUNT];
        public final long[] cold = new long[COUNT];

        public long activeLitres(int chamber) {
            return live[chamber];
        }

        public long distribute(long total, long capacity, long requested, int channels) {
            long perChamber = capacity / COUNT;
            long active = Math.min(total, Math.min(requested, channels * perChamber));
            long rest = total - active;
            for (int i = 0; i < COUNT; i++) {
                live[i] = i >= channels ? 0 : active / channels + (i < active % channels ? 1 : 0);
                cold[i] = Math.min(rest, perChamber - live[i]);
                rest -= cold[i];
            }
            return active;
        }
    }

    // One deterministic weighted round, repeated in bulk. Every prefix is monotone
    // so a partial batch can be fitted to both fuel availability and exhaust space.
    public static final class Blend {

        final int[] weights;
        final int[] sequence;
        final int offset;
        public final long[] used;

        public Blend(int[] weights, int phase) {
            this.weights = weights;
            int total = 0;
            for (int value : weights) total += value;
            sequence = new int[total];
            used = new long[weights.length];
            offset = Math.floorMod(phase, total);
            int[] credit = new int[weights.length];
            for (int j = 0; j < total; j++) {
                int best = 0;
                for (int i = 0; i < weights.length; i++) {
                    credit[i] += weights[i];
                    if (credit[i] > credit[best]) best = i;
                }
                sequence[j] = best;
                credit[best] -= total;
            }
        }

        public long used(int index) {
            return used[index];
        }

        public int allocate(long amount) {
            int size = sequence.length;
            for (int i = 0; i < weights.length; i++) used[i] = amount / size * weights[i];
            for (int j = 0; j < amount % size; j++) used[sequence[(offset + j) % size]]++;
            return (int) ((offset + amount) % size);
        }

        public long residue(long carry, int scale) {
            long units = carry;
            for (int i = 0; i < weights.length; i++) units += used[i] * scale * Math.round(RESIDUE[i] * 100);
            return units;
        }

        public long fit(long fuel, long[] available, long room, long carry, int scale) {
            long lo = 0, hi = fuel;
            while (lo < hi) {
                long mid = (lo + hi + 1) / 2;
                allocate(mid);
                boolean ok = residue(carry, scale) / 100 <= room;
                for (int i = 0; i < used.length; i++) if (used[i] > available[i]) ok = false;
                if (ok) lo = mid;
                else hi = mid - 1;
            }
            allocate(lo);
            return lo;
        }
    }
}
