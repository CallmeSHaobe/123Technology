package com.newmaa.othtech.common.machine.mint;

import static com.newmaa.othtech.common.machine.mint.MintBatch.BLANK;
import static com.newmaa.othtech.common.machine.mint.MintBatch.BREAD;
import static com.newmaa.othtech.common.machine.mint.MintBatch.COIN;
import static com.newmaa.othtech.common.machine.mint.MintBatch.DYE;
import static com.newmaa.othtech.common.machine.mint.MintBatch.FEATHER;
import static com.newmaa.othtech.common.machine.mint.MintBatch.FOIL;
import static com.newmaa.othtech.common.machine.mint.MintBatch.PLATE;

public final class MintBatchCheck {

    private MintBatchCheck() {}

    public static void main(String[] args) {
        run();
    }

    public static void run() {
        checkCircuits();
        checkExchange();
        checkIssue();
        checkParallelIssue();
        checkGold();
        reject(new MintBatch(0, false, 1));
        reject(new MintBatch(16, true, 100));
        reject(new MintBatch(1, false, 99));
        reject(new MintBatch(1, true, 10));
        reject(new MintBatch(15, false, 1));
        reject(new MintBatch(15, true, 100));
    }

    private static void checkCircuits() {
        for (int id = 1; id <= 15; id++) {
            check(MintBatch.circuit(0, id) == id, "initial circuit");
            check(MintBatch.circuit(id, id) == id, "matching circuits");
            check(MintBatch.circuit(id, id % 15 + 1) == -1, "conflicting circuits");
            check(MintBatch.circuit(-1, id) == -1, "conflict must survive later inputs");
        }
        for (int invalid : new int[] { -1, 0, 16, Integer.MAX_VALUE }) {
            check(MintBatch.circuit(0, invalid) == -1, "invalid circuit");
        }
    }

    private static void checkExchange() {
        for (int value : MintMath.denominations()) {
            MintBatch batch = new MintBatch(2, false, value);
            batch.add(COIN, 60);
            batch.add(COIN, 40);
            batch.add(COIN, -1);
            batch.add(-1, 100);
            batch.add(DYE + 16, 1);
            batch.add(PLATE, 1);
            batch.add(FOIL, 1);
            check(batch.limit() == 0, "100 eligible coins must not start an exchange");
            refuse(batch, 1);
            batch.add(COIN, 1);
            check(batch.limit() == 1 && batch.yieldPerRun() == 100, "101 genuine coins");
            refuse(batch, 0);
            batch.reserve(1);
            check(batch.take(COIN, 60) == 60 && !batch.settled(), "first bus");
            check(batch.take(-1, 2) == 0 && batch.take(PLATE, 1) == 0, "irrelevant stacks");
            check(batch.take(COIN, 64) == 41 && batch.settled(), "second bus, preserve excess");
            check(batch.take(COIN, 1) == 0 && batch.settled(), "no duplicate debit");
            try {
                batch.reserve(1);
                throw new AssertionError("duplicate reservation");
            } catch (IllegalStateException expected) {
                check(batch.settled(), "failed reservation changed debits");
            }
        }

        MintBatch full = new MintBatch(14, false, 10_000);
        full.add(COIN, Integer.MAX_VALUE);
        full.add(COIN, Integer.MAX_VALUE);
        check(full.limit() == 64, "overflow in oversized bus");
        refuse(full, 65);
        full.reserve(64);
        check(full.take(COIN, Integer.MAX_VALUE) == 6464 && full.settled(), "full exchange debit");
    }

    private static void checkIssue() {
        for (int id = 1; id <= 14; id++) {
            int[] costs = new int[DYE + 16];
            costs[BLANK] = 1;
            costs[FEATHER] = 1;
            costs[BREAD] = 64;
            for (int damage = 0; damage < 16; damage++) costs[DYE + damage] = MintMath.dye(id, damage);
            for (int missing = BLANK; missing < costs.length; missing++) {
                if (costs[missing] == 0) continue;
                MintBatch batch = new MintBatch(id, true, 100);
                batch.add(COIN, 101);
                for (int kind = BLANK; kind < costs.length; kind++) {
                    batch.add(kind, costs[kind] - (kind == missing ? 1 : 0));
                }
                check(batch.limit() == 0, "missing input " + missing + " for die " + id);
                refuse(batch, 1);
                batch.add(missing, 1);
                check(batch.limit() == 1 && batch.yieldPerRun() == 1, "single hand-painted coin");
                batch.reserve(1);
                for (int kind = 0; kind < costs.length; kind++) {
                    check(batch.take(kind, 64) == costs[kind], "wrong debit for die " + id + " input " + kind);
                }
                check(batch.settled(), "unsettled issue");
            }
        }
    }

    private static void checkParallelIssue() {
        MintBatch batch = new MintBatch(1, true, 100);
        batch.add(BLANK, 4);
        batch.add(FEATHER, 4);
        batch.add(BREAD, 256);
        batch.add(DYE + 3, 96);
        batch.add(DYE + 14, 92);
        batch.add(DYE + 11, 51);
        check(batch.limit() == 3, "one yellow dye short of four runs");
        batch.add(DYE + 11, 1);
        MintMath.Plan plan = MintMath.plan(1, true, 2_097_152, 2_097_152, batch.limit(), 64);
        check(plan != null && plan.parallel == 4 && plan.ticks == 600, "UHV technician batch");
        batch.reserve(plan.parallel);
        check(batch.take(BLANK, 64) == 4 && batch.take(FEATHER, 64) == 4, "four sets of tools");
        for (int i = 0; i < 4; i++) check(batch.take(BREAD, 64) == 64, "stack of bread");
        check(batch.take(DYE + 3, 64) == 64 && batch.take(DYE + 3, 64) == 32, "brown dye");
        check(batch.take(DYE + 14, 64) == 64 && batch.take(DYE + 14, 64) == 28, "orange dye");
        check(!batch.settled() && batch.take(DYE + 11, 64) == 52 && batch.settled(), "yellow dye");
    }

    private static void checkGold() {
        for (boolean issue : new boolean[] { false, true }) {
            MintBatch batch = new MintBatch(15, issue, 0);
            batch.add(COIN, 101);
            batch.add(PLATE, 64);
            check(batch.limit() == 0, "missing foil");
            batch.add(FOIL, 16);
            check(batch.limit() == 16 && batch.yieldPerRun() == 4, "foil-limited gold");
            refuse(batch, 17);
            batch.reserve(16);
            check(batch.take(COIN, 101) == 0 && batch.take(FOIL, 16) == 16, "independent gold recipe");
            check(!batch.settled() && batch.take(PLATE, 64) == 16 && batch.settled(), "gold plate debit");
        }
    }

    private static void reject(MintBatch batch) {
        for (int kind = 0; kind < DYE + 16; kind++) batch.add(kind, Integer.MAX_VALUE);
        check(batch.limit() == 0 && batch.yieldPerRun() == 0, "invalid die or denomination");
        refuse(batch, 1);
    }

    private static void refuse(MintBatch batch, int runs) {
        try {
            batch.reserve(runs);
            throw new AssertionError("accepted invalid reservation of " + runs);
        } catch (IllegalArgumentException expected) {
            check(!batch.settled() && batch.take(COIN, 101) == 0, "failed reservation allowed a debit");
        }
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
}
