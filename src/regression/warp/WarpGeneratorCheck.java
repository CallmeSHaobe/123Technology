package com.newmaa.othtech.common.machine.single;

import java.util.BitSet;
import java.util.Random;
import java.util.function.Supplier;

import com.newmaa.othtech.common.machine.single.WarpGeneratorCycle.Warp;

/** Run with WarpGeneratorCycle and WarpTaintArea. No game, network, or saved world is needed. */
public final class WarpGeneratorCheck {

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static final class Roll extends Random {

        private final int result;
        private int count;

        private Roll(int result) {
            this.result = result;
        }

        @Override
        public int nextInt(int bound) {
            require(bound == 100, "percentage roll");
            count++;
            return result;
        }
    }

    private static void rounds() {
        require(Warp.first(1, 4, 7) == Warp.TEMPORARY, "temporary first");
        require(Warp.first(0, 4, 7) == Warp.STICKY, "sticky before permanent");
        require(Warp.first(0, 0, 7) == Warp.PERMANENT, "permanent last");
        require(Warp.first(0, 0, 0) == Warp.NONE, "no eligible player");
        Warp[] draws = { Warp.TEMPORARY, Warp.STICKY, Warp.PERMANENT, Warp.NONE, Warp.NONE };
        int[] index = { 0 };
        Supplier<Warp> next = () -> draws[index[0]++];
        Roll random = new Roll(0);
        WarpGeneratorCycle cycle = new WarpGeneratorCycle();
        long[] eu = new long[5];
        for (int tick = 1; tick <= 1000; tick++) {
            require(!cycle.tick(random, next), "unexpected disaster");
            require(index[0] == tick / 200, "draw at wrong tick");
            int amps = cycle.amperes();
            require(amps == (tick < 200 ? 0 : draws[tick / 200 - 1].amperes), "wrong output");
            if (tick < 1000) eu[tick / 200] += 512L * amps;
            if (tick == 356) {
                WarpGeneratorCycle reloaded = new WarpGeneratorCycle();
                reloaded.restore(cycle.points(), cycle.remaining(), amps);
                cycle = reloaded;
            }
        }
        require(eu[0] == 0 && eu[1] == 26_214_400L && eu[2] == 104_857_600L, "initial and consecutive rounds");
        require(eu[3] == 1_677_721_600L && eu[4] == 0, "no credit after permanent draw");
        require(cycle.points() == 3 && random.count == 3, "exactly one roll per successful draw");
    }

    private static void chance(Warp warp, int expected) {
        int hits = 0;
        for (int roll = 0; roll < 100; roll++) {
            WarpGeneratorCycle cycle = new WarpGeneratorCycle();
            cycle.restore(0, 1, 0);
            Roll random = new Roll(roll);
            require(!cycle.tick(random, () -> warp), "early disaster");
            hits += cycle.points();
        }
        require(hits == expected, "probability mismatch for " + warp);
    }

    private static void overload() {
        WarpGeneratorCycle cycle = new WarpGeneratorCycle();
        cycle.restore(6790, 0, 0);
        Roll random = new Roll(99);
        for (int tick = 1; tick < 400; tick++) {
            require(!cycle.tick(random, () -> Warp.TEMPORARY), "failed roll must not detonate");
            require(cycle.points() == 6790, "dismantling must preserve points");
        }
        require(cycle.tick(random, () -> Warp.PERMANENT), "permanent draw must detonate at 6791");
        require(cycle.points() == 6791 && cycle.amperes() == 0, "no output on detonation");
        require(random.count == 2, "unexpected roll count");
    }

    private static void disk(int x, int z) {
        for (int cx = (x >> 4) - 17; cx <= (x >> 4) + 17; cx++) {
            for (int cz = (z >> 4) - 17; cz <= (z >> 4) + 17; cz++) {
                BitSet mask = WarpTaintArea.columns(x, z, cx, cz);
                require(mask.length() <= 256 && mask.equals(BitSet.valueOf(mask.toByteArray())), "column mask");
                for (int i = 0; i < 256; i++) {
                    int dx = cx * 16 + (i & 15) - x;
                    int dz = cz * 16 + (i >> 4) - z;
                    require(mask.get(i) == (dx * dx + dz * dz <= 256 * 256), "wrong taint boundary");
                }
            }
        }
    }

    public static void main(String[] args) {
        rounds();
        chance(Warp.TEMPORARY, 20);
        chance(Warp.STICKY, 45);
        chance(Warp.PERMANENT, 100);
        overload();
        disk(0, 0);
        disk(-17, 15);
        disk(29_999_911, -29_999_983);
        System.out.println("PASS Warp generator cycles, pool, transfer, overload and taint masks");
    }
}
