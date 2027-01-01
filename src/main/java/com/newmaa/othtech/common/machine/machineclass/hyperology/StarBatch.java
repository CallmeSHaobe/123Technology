package com.newmaa.othtech.common.machine.machineclass.hyperology;

/** A paid order belongs to its module. Remaining products are saved separately, never regenerated on resume. */
public final class StarBatch {

    public int ticks, elapsed, bs, bn;
    public long pairs, neutrons;
    public boolean bufferOutput;

    public boolean active() {
        return ticks > 0;
    }

    public boolean advance(int antimony, int niobium) {
        if (!active() || antimony < bs || niobium < bn) return false;
        if (elapsed < ticks) elapsed++;
        return true;
    }

    public boolean settle(HyperologyLedger ledger) {
        if (!active() || elapsed < ticks || (bufferOutput && ledger.logBuffer() != 0)) return false;
        if (!ledger.transfer(pairs, neutrons, 1)) return false;
        if (bufferOutput) ledger.storeLog();
        ticks = elapsed = bs = bn = 0;
        pairs = neutrons = 0;
        bufferOutput = false;
        return true;
    }
}
