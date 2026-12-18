package com.newmaa.othtech.machine.machineclass.blacksun;

import java.math.BigInteger;
import java.util.Arrays;

import com.newmaa.othtech.client.effects.BlackSunAnimationCheck;
import com.newmaa.othtech.machine.machineclass.blacksun.BlackSunMath.BreedingBatch;
import com.newmaa.othtech.machine.machineclass.blacksun.BlackSunMath.BreedingRequest;
import com.newmaa.othtech.machine.machineclass.blacksun.BlackSunMath.SiphonLoad;

public final class BlackSunCheck {

    private BlackSunCheck() {}

    private static void near(double expected, double actual) {
        if (!(Math.abs(actual - expected) < 1e-6)) throw new AssertionError(expected + " != " + actual);
    }

    public static void main(String[] args) {
        BigInteger large = BigInteger.valueOf(2147483640L)
            .multiply(BigInteger.valueOf(12288L * 1024 * 1024 * 20));
        if (!large.equals(BlackSunMath.siphon(1, 1024, false)) || large.bitLength() < 64) throw new AssertionError();
        if (BlackSunMath.siphon(1, 1024, true)
            .compareTo(large) >= 0) throw new AssertionError();
        if (!BigInteger.valueOf(2147483640L * 768 * 20)
            .equals(BlackSunMath.siphon(0, 1, false))) throw new AssertionError();
        near(1000, BlackSunMath.marginal(1000));
        near(5500, BlackSunMath.marginal(10000));
        near(23500, BlackSunMath.marginal(100000));
        near(68500, BlackSunMath.marginal(1000000));
        near(98500, BlackSunMath.production(1, 1000000000000L, 6, 3, 0));
        near(25000, BlackSunMath.production(1, 1000000000000L, 6, 3, 264600000));
        near(0, BlackSunMath.mediumCost(1000, 0, 3));
        near(750, BlackSunMath.mediumCost(1000, 6, 3));
        near(1.24, BlackSunMath.exponent(1, 512));
        near(1.40, BlackSunMath.exponent(2, 1600));
        if (BlackSunMath.exponent(2, 1599.99) >= 1.36) throw new AssertionError();
        double[] masses = { 0, 1, 64, 512, 1600 };
        double[] lives = { 0, 1800, 21600, 64800, 172800 };
        for (int i = 0; i < masses.length; i++) {
            near(lives[i], BlackSunMath.life(masses[i]));
            near(masses[i], BlackSunMath.decay(1600, 172800 - lives[i]));
        }
        double mass = 1600;
        for (int i = 1; i <= 34560; i++) {
            mass = BlackSunMath.decay(mass, 5);
            near(172800 - i * 5, BlackSunMath.life(mass));
        }
        near(64, BlackSunMath.grow(1, 0, 24 * 3600));
        near(512, BlackSunMath.grow(64, 1, 48 * 3600));
        near(1600, BlackSunMath.grow(512, 2, 96 * 3600));
        near(64, BlackSunMath.grow(1, 0, 168 * 3600));
        near(1600, BlackSunMath.grow(1, 2, 32 * 315 * 60));
        for (int d = 1; d <= 10; d++) {
            long r = BlackSunMath.reserve(d);
            near(d, BlackSunMath.depth(r, 1));
            near(d - 1, BlackSunMath.depth(r - 1, 1));
            near(Math.min(d, 6), BlackSunMath.depth(r, 0));
        }
        int[] prices = { 1, 8, 512, 512, 1024, 256, 512, 1024, 2048, 4096, 8192 };
        if (!Arrays.equals(prices, BlackSunMath.HALF_V)) throw new AssertionError();
        checkSiphonLoad();
        checkBreeding();
        checkMixedOutput();
        checkChambers();
        checkBlend();
        checkPause();
        BlackSunAnimationCheck.run();
        System.out.println("Black Sun regression passed");
    }

    private static void checkBreeding() {
        near(3.5e12, BlackSunMath.excitation(0, 1000000, 1));
        near(2.1e13, BlackSunMath.excitation(0, 1000000, 4));
        near(5.120e18 + BlackSunMath.restraint(1000000000000L), BlackSunMath.excitation(1, 1000000000000L, 64));
        near(2 * Math.sqrt(2), (BlackSunMath.excitation(1, 1000000, 2) - 1e12) / 1e13);

        BreedingRequest request = new BreedingRequest();
        request.tier = 1;
        request.percent = 100;
        request.capacity = request.halfRoom = request.fullRoom = 2000000;
        request.live = 129600000000L;
        request.rateLimit = 8000;
        BreedingBatch batch = request.select(6, true, (a, b) -> true);
        near(0, batch.log);
        near(8000, batch.split.stable);
        near(6, request.select(6, false, (a, b) -> true).log);
        request.rateLimit++;
        near(1, request.select(6, true, (a, b) -> true).log);
        request.rateLimit = 0;
        request.fullRoom = 8000;
        near(0, request.select(6, true, (a, b) -> true).log);
        request.fullRoom = 2000000;
        request.live = 1000000000000L;
        request.fatigue = BlackSunMath.BOOSTED_FATIGUE;
        request.medium = 3;
        request.mediumAvailable = 100000;
        batch = request.select(6, true, (a, b) -> true);
        near(2, batch.log);
        near(25000, batch.split.stable);
        near(6250, batch.fluidCost);
        request.fatigue = 0;
        near(98500, request.select(6, true, (a, b) -> true).split.stable);

        // Primordial Matter pays for both the product and synchrony. Without that last litre, use 16x unassisted.
        request.live = 1000000;
        request.rateLimit = 500;
        request.medium = 2;
        request.fullRoom = request.mediumAvailable = 523;
        batch = request.select(6, true, (a, b) -> true);
        near(4, batch.log);
        near(0, batch.medium);
        near(500, batch.split.stable);
        request.fullRoom = request.mediumAvailable = 524;
        batch = request.select(6, true, (a, b) -> true);
        near(3, batch.log);
        near(24, batch.fluidCost);
        near(500, batch.split.stable);
        near(0.5625, batch.mediumCredit);
        request.mediumCredit = batch.mediumCredit;
        request.fullRoom = request.mediumAvailable = 523;
        batch = request.select(6, true, (a, b) -> true);
        near(3, batch.log);
        near(23, batch.fluidCost);

        // Don't choose 1x merely because no setting can export a whole litre yet.
        request = new BreedingRequest();
        request.tier = 1;
        request.live = 1;
        request.percent = 100;
        request.capacity = request.fullRoom = 100;
        long stable = 0;
        for (int i = 0; i < 5; i++) {
            batch = request.select(2, true, (a, b) -> true);
            near(2, batch.log);
            stable += batch.split.stable;
            request.fraction = batch.fraction;
            request.stableCarry = batch.split.stableCarry;
        }
        near(1, stable);
        near(.2, request.fraction);

        request = new BreedingRequest();
        request.live = 1000000;
        request.capacity = 800;
        request.toKeep = 100;
        request.halfRoom = 300;
        batch = request.select(6, true, (a, b) -> true);
        near(1, batch.log);
        near(100, batch.keep);
        near(300, batch.split.normal);
        request.halfRoom = 10000;
        near(2, request.select(6, true, (a, b) -> true).log);
        request.tier = 1;
        request.percent = 50;
        request.toKeep = 0;
        request.capacity = request.fullRoom = 10000;
        batch = request.select(6, true, (a, b) -> a + b <= 850);
        near(1, batch.log);
        near(800, batch.split.normal);
        near(50, batch.split.stable);
        request.fullRoom = 0;
        batch = request.select(2, true, (a, b) -> false);
        near(3240, batch.split.normal);
        near(0, batch.split.stable);

        // A blocked semi-stable output must not slow the other leg's fractional progress.
        request.live = 1;
        request.halfRoom = 0;
        request.fullRoom = 100;
        batch = request.select(2, true, (a, b) -> true);
        near(2, batch.log);
        near(150, batch.split.stableCarry);

        // Releasing old progress can exceed the new-work limit without reaching the best batch.
        request.live = 100;
        request.halfRoom = 100;
        request.stableCarry = 1100;
        request.rateLimit = 1;
        batch = request.select(2, true, (a, b) -> true);
        near(1, batch.log);
        near(8, batch.split.normal);
        near(1, batch.split.stable);
    }

    private static void checkSiphonLoad() {
        // Both modes fill a small order in one parallel. Preserve the current boost tie-break.
        for (int tier = 0; tier <= 1; tier++) {
            SiphonLoad small = new SiphonLoad(SiphonLoad.demand(1000, tier == 0 ? 6000 : 48000));
            near(1, small.parallel(64, false));
            near(1, small.parallel(64, true));
            if (!small.preferBoost(tier, 1, 1)) throw new AssertionError("Boost tie-break changed");
        }
        // 32,000 / 20,000 + 4,000 / 1,000 + 192,000 / 48,000 = 9.6 = 8 boosted parallels.
        long other = SiphonLoad.demand(4000, 1000) + SiphonLoad.demand(192000, 48000);
        for (int delta = -1; delta <= 1; delta++) {
            SiphonLoad load = new SiphonLoad(other + SiphonLoad.demand(32000 + delta, 20000));
            int plain = load.parallel(1024, false), boosted = load.parallel(1024, true);
            if (plain != 10 || boosted != (delta > 0 ? 9 : 8) || !load.preferBoost(1, plain, boosted))
                throw new AssertionError("Wrong siphon choice at " + (32000 + delta));
            if (load.fraction(boosted, true) != 1 || load.fraction(boosted - 1, true) >= 1)
                throw new AssertionError("Inexact full-demand allocation");
            if (load.parallel(8, true) != 8 || load.parallel(0, true) != 0 || load.preferBoost(1, plain, 0))
                throw new AssertionError("Ignored parallel or fluid limit");
            if (delta > 0 && load.preferBoost(1, plain, 8)) throw new AssertionError("Insufficient boosted capacity");
        }
        near(7200, SiphonLoad.shared(6000, 1, 1, true));
        near(57600, SiphonLoad.shared(48000, 1, 1, true));
        SiphonLoad uxv = new SiphonLoad(
            SiphonLoad.demand(128000, 48000) + SiphonLoad.demand(8000, 1000) + SiphonLoad.demand(40000, 20000));
        near(13, uxv.parallel(1024, false));
        near(11, uxv.parallel(1024, true));
        for (int rate : new int[] { 1000, 5000, 6000, 20000, 48000, 1000000, 4000000, 8000000, 32000000 }) {
            for (int n = 1; n <= 1024; n++) {
                long litres = (long) n * rate * 6 / 5;
                SiphonLoad load = new SiphonLoad(SiphonLoad.demand(litres, rate));
                if (load.parallel(1024, true) != n || load.fraction(n, true) != 1
                    || SiphonLoad.shared(rate, 1, n, true) != litres)
                    throw new AssertionError("Siphon limit at " + rate + " L/s x " + n);
                if (new SiphonLoad(SiphonLoad.demand(litres + 1, rate)).fraction(n, true) >= 1)
                    throw new AssertionError("Accepted an extra litre");
            }
        }
        SiphonLoad max = new SiphonLoad(SiphonLoad.demand(39321600000L, 32000000));
        if (!max.preferBoost(1, 1024, 1024) || max.fraction(1024, true) != 1) throw new AssertionError();
        SiphonLoad unlimited = new SiphonLoad(Long.MAX_VALUE);
        if (unlimited.parallel(64, true) != 64 || unlimited.parallel(1024, false) != 1024)
            throw new AssertionError("Shared extraction must use the full limit");
    }

    private static void checkChambers() {
        BlackSunMath.Chambers chambers = new BlackSunMath.Chambers();
        long cap = 1000000000000L;
        for (int count = 1; count <= 16; count++) {
            for (long stock : new long[] { 1, 15, 17, cap - 1, cap }) {
                for (long requested : new long[] { 0, 7, 129600000000L, cap }) {
                    long active = chambers.distribute(stock, cap, requested, count);
                    near(Math.min(Math.min(requested, stock), count * (cap / 16)), active);
                    near(
                        active,
                        Arrays.stream(chambers.live)
                            .sum());
                    near(
                        stock,
                        active + Arrays.stream(chambers.cold)
                            .sum());
                    for (int i = 0; i < 16; i++) {
                        if (chambers.live[i] + chambers.cold[i] > cap / 16) throw new AssertionError();
                        if (i >= count && chambers.live[i] > 0) throw new AssertionError();
                    }
                }
            }
        }
    }

    private static void checkBlend() {
        int phase = 0;
        long first = 0;
        for (int i = 0; i < 1000; i++) {
            BlackSunMath.Blend b = new BlackSunMath.Blend(new int[] { 1, 1 }, phase);
            phase = b.allocate(1);
            first += b.used[0];
            near(1, b.used[0] + b.used[1]);
        }
        near(500, first);
        BlackSunMath.Blend b = new BlackSunMath.Blend(new int[] { 1 }, 0);
        near(219, b.fit(1250, new long[] { 1250 }, 10, 0, 1));
        near(1095, b.residue(0, 1));
        near(200, b.fit(1250, new long[] { 1250 }, 10, 95, 1));
        near(13, b.fit(1250, new long[] { 1250 }, 10, 0, 16));
        near(3, b.fit(1250, new long[] { 3 }, 10, 0, 16));
        // Start on LCL. A partial tank must fit the next whole litre, not the average mix.
        int[] weights = { 1, 0, 0, 0, 0, 0, 1 };
        long[] supply = { 1, 0, 0, 0, 0, 0, 1 };
        BlackSunMath.Blend lcl = new BlackSunMath.Blend(weights, 1);
        near(0, lcl.fit(1, supply, 15, 0, 16));
        near(1, lcl.fit(1, supply, 16, 0, 16));
        near(1600, lcl.residue(0, 16));
        near(1, new BlackSunMath.Blend(weights, 0).fit(1, supply, 1, 95, 16));
    }

    private static void checkMixedOutput() {
        // Filling the 128k cache first and topping up from the 64k tank would strand 32k.
        long[] tanks = { 32000, 64000 };
        int mask = BlackSunMath.assignOutputTanks(160000, 64000, 128000, tanks);
        if (mask != 0 && mask != 2) throw new AssertionError("32k tank must serve the 160k output");
        int reversed = BlackSunMath.assignOutputTanks(64000, 160000, 128000, tanks);
        if (reversed != 1 && reversed != 3) throw new AssertionError("Reversed outputs must still fit");
        near(-1, BlackSunMath.assignOutputTanks(160000, 64000, 127999, tanks));
        near(-1, BlackSunMath.assignOutputTanks(48000, 48000, 0, tanks));
        for (int pct = 0; pct <= 100; pct += 10) {
            for (boolean automatic : new boolean[] { true, false }) {
                int normal = 0, stable = 0;
                long half = 0, full = 0;
                // UXV, one litre of seed, 1x excitation. Every second earns only one half-equivalent.
                for (int i = 1; i <= 160; i++) {
                    BlackSunMath.Split s = new BlackSunMath.Split(1, pct, normal, stable, 100, 100, 100, automatic);
                    normal = s.normalCarry;
                    stable = s.stableCarry;
                    half += s.normal;
                    full += s.stable;
                    near(i * 100, (half + full * 16) * 100 + normal + stable);
                    if (i == 32 && pct == 50) {
                        near(16, half);
                        near(1, full);
                    }
                }
                near(160 - pct * 1.6, half);
                near(pct / 10, full);
            }
        }
    }

    private static void checkPause() {
        for (int interval : new int[] { 20, 100 }) {
            for (int elapsed : new int[] { 0, 1, interval / 2, interval - 1, interval }) {
                BlackSunMath.CycleClock paid = new BlackSunMath.CycleClock();
                paid.start(true, interval);
                for (int i = 0; i < elapsed; i++) paid.advance(true, interval);
                for (int i = 1; i < interval; i++) {
                    if (paid.advance(false, interval)) throw new AssertionError("Early maintenance");
                }
                BlackSunMath.CycleClock restored = new BlackSunMath.CycleClock();
                restored.restore(interval, true, paid.remaining(), paid.retry(), paid.paused());
                if (!restored.advance(false, interval)) throw new AssertionError("Missed maintenance");
                near(0, restored.paused());
                near(interval - elapsed, restored.remaining());
                for (int i = elapsed; i < interval; i++) {
                    if (restored.ready(true)) throw new AssertionError("Duplicate payment after reload");
                    restored.advance(true, interval);
                }
                if (!restored.ready(true)) throw new AssertionError("Late restart");
            }
            BlackSunMath.CycleClock legacy = new BlackSunMath.CycleClock();
            legacy.restore(interval, false, interval, null, interval - 1);
            near(0, legacy.remaining());
            for (int i = 0; i < interval; i++) {
                if (legacy.ready(true) || legacy.advance(false, interval)) throw new AssertionError("Early retry");
            }
            if (!legacy.ready(true) || !legacy.advance(false, interval)) throw new AssertionError("Lost maintenance");
            legacy.restore(interval, false, interval, 3, -1);
            near(3, legacy.retry());
            near(0, legacy.paused());
            legacy.restore(interval, true, interval + 1, 3, interval);
            near(interval, legacy.remaining());
            near(0, legacy.retry());
            near(interval - 1, legacy.paused());
        }
        BlackSunMath.CycleClock clock = new BlackSunMath.CycleClock();
        clock.start(true, 100);
        for (int i = 0; i < 37; i++) clock.advance(true, 100);
        int services = 0;
        for (int i = 0; i < 245; i++) if (clock.advance(false, 100)) services++;
        near(2, services);
        near(63, clock.remaining());
        for (int i = 0; i < 63; i++) {
            if (clock.ready(true)) throw new AssertionError("Paid cycle restarted");
            clock.advance(true, 100);
        }
        if (!clock.ready(true) || clock.ready(false)) throw new AssertionError();
        clock.start(false, 100);
        for (int i = 0; i < 100; i++) if (clock.advance(false, 100)) throw new AssertionError("Double maintenance");
        near(45, clock.paused());
    }
}
