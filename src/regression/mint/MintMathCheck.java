package com.newmaa.othtech.common.machine.mint;

import java.util.Arrays;

public final class MintMathCheck {

    private static final int GOLD = MintMath.GT_GOLD;
    private static final int UV = 524_288;
    private static final int FULL = Integer.MAX_VALUE;

    private MintMathCheck() {}

    public static void main(String[] args) {
        run();
    }

    public static void run() {
        checkDies();
        checkRejectedPlans();
        checkPaidPower();
        checkFullLoad();
        checkPartialLoad();
    }

    private static void checkDies() {
        int[] values = MintMath.denominations();
        check(Arrays.equals(values, new int[] { 1, 10, 100, 1_000, 10_000 }), "exchange denominations");
        values[0] = 0;
        check(MintMath.denominations()[0] == 1, "callers must not modify other denomination lists");
        int[] pixels = { 60, 57, 57, 56, 53, 52, 48, 46, 43, 43, 40, 37, 35, 34 };
        int[] totals = new int[16];
        for (int id = 1; id <= pixels.length; id++) {
            int count = 0;
            for (int color = 0; color < totals.length; color++) {
                int amount = MintMath.dye(id, color);
                check(amount >= 0, "negative dye count");
                totals[color] += amount;
                count += amount;
            }
            check(count == pixels[id - 1] && count == MintMath.pixels(id), "pixel count for die " + id);
            expect(MintMath.plan(id, true, UV, UV, FULL, FULL), 1, count * 10, 491_520);
            expect(MintMath.plan(id, false, 32, 32, FULL, FULL), 1, 400, 24);
        }
        int[] expected = { 208, 39, 0, 137, 0, 8, 3, 22, 70, 15, 11, 24, 0, 3, 112, 9 };
        check(Arrays.equals(totals, expected), "totals by vanilla dye damage");
        check(MintMath.dye(1, 3) == 24 && MintMath.dye(1, 14) == 23 && MintMath.dye(1, 11) == 13, "technician");
        check(MintMath.dye(12, 0) == 8 && MintMath.dye(12, 3) == 10, "gardener RGB tie");
        check(MintMath.dye(1, -1) == 0 && MintMath.dye(1, 16) == 0, "invalid dye");
        check(GOLD == 15 && MintMath.pixels(GOLD) == 0 && MintMath.dye(GOLD, 0) == 0, "gold has no dye");
        check(MintMath.GOLD_PER_RUN == 4, "native gold credit output");
    }

    private static void checkRejectedPlans() {
        for (int id : new int[] { Integer.MIN_VALUE, -1, 0, 16, FULL }) {
            check(MintMath.limit(id, false, UV) == 0 && MintMath.pixels(id) == 0, "invalid die " + id);
            check(MintMath.plan(id, true, UV, UV, FULL, FULL) == null, "unknown issue die");
            check(MintMath.plan(id, false, UV, UV, FULL, FULL) == null, "unknown exchange die");
        }
        check(MintMath.plan(1, true, UV - 1, Long.MAX_VALUE, FULL, FULL) == null, "amps cannot unlock UV");
        check(MintMath.plan(GOLD, true, 31, UV, FULL, FULL) == null, "gold below LV");
        check(MintMath.plan(1, false, 32, 23, 1, 1) == null, "insufficient exchange power");
        check(MintMath.plan(1, true, UV, 491_519, 1, 1) == null, "insufficient issue power");
        for (int n : new int[] { 0, -1 }) {
            check(MintMath.plan(1, false, 32, 32, n, 1) == null, "insufficient inputs");
            check(MintMath.plan(GOLD, false, 32, 32, 1, n) == null, "blocked outputs");
        }
    }

    private static void checkPaidPower() {
        MintMath.Plan issue = MintMath.plan(1, true, UV, UV, 1, 1);
        check(issue != null && MintMath.canSupply(1, true, issue.parallel, issue.eut, UV, issue.eut),
            "funded UV order");
        check(!MintMath.canSupply(1, true, issue.parallel, issue.eut, UV / 4, UV),
            "multiple ZPM hatches must not resume a UV order");
        MintMath.Plan gold = MintMath.plan(GOLD, false, 2048, 2048, 64, 64);
        check(gold != null && MintMath.canSupply(GOLD, false, gold.parallel, gold.eut, 2048, 1536),
            "exact EV budget");
        check(!MintMath.canSupply(GOLD, false, gold.parallel, gold.eut, 512, 2048),
            "paid 64-run order cannot shrink to HV parallelism");
        check(!MintMath.canSupply(GOLD, false, gold.parallel, gold.eut, 2048, 1535),
            "do not partially charge a short tick");
        check(!MintMath.canSupply(GOLD, false, 1, 1536, 32, 32),
            "an overclocked order must retain its original power budget");
    }

    private static void checkFullLoad() {
        int[] parallel = { 1, 4, 16, 64, 64, 64, 64, 64 };
        int[] exchange = { 400, 400, 400, 400, 100, 25, 6, 1 };
        int[] gold = { 200, 200, 200, 200, 50, 12, 3, 1 };
        int[] eut = { 24, 96, 384, 1_536, 6_144, 24_576, 98_304, 393_216 };
        for (int i = 0, v = 32; i < parallel.length; i++, v *= 4) {
            expect(MintMath.plan(1, false, v, v, FULL, FULL), parallel[i], exchange[i], eut[i]);
            expect(MintMath.plan(GOLD, false, v, v, FULL, FULL), parallel[i], gold[i], eut[i]);
            expect(MintMath.plan(GOLD, true, v, v, FULL, FULL), parallel[i], gold[i], eut[i]);
        }
        for (int i = 0, v = UV; i < 5; i++, v *= 4) {
            expect(MintMath.plan(1, true, v, v, FULL, FULL), parallel[i], i == 4 ? 150 : 600, 491_520L << (2 * i));
        }
        // At 1 tick, extra power must neither raise parallelism nor waste another overclock.
        expect(MintMath.plan(1, true, Long.MAX_VALUE, Long.MAX_VALUE, FULL, FULL), 64, 1, 32_212_254_720L);
        expect(MintMath.plan(GOLD, true, Long.MAX_VALUE, Long.MAX_VALUE, FULL, FULL), 64, 1, 393_216);
    }

    private static void checkPartialLoad() {
        expect(MintMath.plan(GOLD, false, 2048, 2048, 16, FULL), 16, 50, 1536);
        expect(MintMath.plan(GOLD, false, 2048, 2048, FULL, 16), 16, 50, 1536);
        expect(MintMath.plan(GOLD, false, 2048, 2048, 1, FULL), 1, 3, 1536);
        expect(MintMath.plan(GOLD, false, 2048, 2048, 64, FULL), 64, 200, 1536);
        expect(MintMath.plan(1, true, UV * 4, UV * 4, 1, FULL), 1, 150, 1_966_080);
        expect(MintMath.plan(1, true, UV, UV * 4, FULL, FULL), 1, 150, 1_966_080);
        // The fourth batch wins over a single accelerated run. Partial tiers need not be powers of four.
        expect(MintMath.plan(GOLD, false, 128, 95, FULL, FULL), 3, 200, 72);
        expect(MintMath.plan(GOLD, false, 128, 96, FULL, FULL), 4, 200, 96);
        expect(MintMath.plan(GOLD, false, 2048, 2048, 21, FULL), 21, 50, 2016);
        expect(MintMath.plan(GOLD, false, 2048, 2048, 22, FULL), 22, 200, 528);
    }

    private static void expect(MintMath.Plan actual, int parallel, int ticks, long eut) {
        String expected = parallel + " runs, " + ticks + " ticks, " + eut + " EU/t";
        check(actual != null, "no plan, expected " + expected);
        check(actual.parallel == parallel && actual.ticks == ticks && actual.eut == eut,
            "expected " + expected + ", got " + actual.parallel + "/" + actual.ticks + "/" + actual.eut);
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
}
