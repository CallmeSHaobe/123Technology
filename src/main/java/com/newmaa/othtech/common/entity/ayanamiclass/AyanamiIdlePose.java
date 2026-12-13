package com.newmaa.othtech.common.entity.ayanamiclass;

/** Server ticks only. Wandering is idle time, but never interrupt a walk to sit down. */
public final class AyanamiIdlePose {

    private static final int IDLE_TICKS = 30 * 20;
    private static final int SETTLE_TICKS = 20;
    private int idleTicks;
    private int stillTicks;

    public void reset() {
        idleTicks = stillTicks = 0;
    }

    public boolean ready(boolean busy, boolean still) {
        if (busy) {
            reset();
            return false;
        }
        idleTicks = Math.min(IDLE_TICKS, idleTicks + 1);
        stillTicks = still ? stillTicks + 1 : 0;
        if (idleTicks < IDLE_TICKS || stillTicks < SETTLE_TICKS) return false;
        stillTicks = 0; // Unsuitable ground or rain: retry at most once per second.
        return true;
    }
}
