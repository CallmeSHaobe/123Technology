package com.newmaa.othtech.common.music.device;

/** Server tick ledger. Authorization alone is not a billable playback tick. */
public final class PortablePlayerPower {

    public static final int CAPACITY = 100000, TIMEOUT = 65;
    private int pending, age;
    private boolean playing;

    public void heartbeat() {
        playing = true;
        age = 0;
    }

    public boolean expired() {
        return age > TIMEOUT;
    }

    public int tick(int charge, boolean creative) {
        if (++age > TIMEOUT || !playing || creative) return flush();
        if (charge > pending) pending++;
        return pending >= 20 || pending >= charge ? flush() : 0;
    }

    public int flush() {
        int amount = pending;
        pending = 0;
        return amount;
    }
}
