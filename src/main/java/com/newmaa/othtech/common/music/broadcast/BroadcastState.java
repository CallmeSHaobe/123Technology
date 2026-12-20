package com.newmaa.othtech.common.music.broadcast;

import java.util.Arrays;

/** Server-authored playback snapshot. Per-channel gain percent, mute and solo occupy bits 0..7, 8 and 9. */
public final class BroadcastState {

    public String song = "", title = "", author = "";
    public int radius = 24, volume = 80, mode, signal, comparator, energy, listeners, instruments, serial;
    public boolean enabled, active, lowPower, enhanced, hasEnhancement, unlocked, label = true, resume = true,
        autoPause;
    public boolean edit, owner, upload, transfer;
    public long position, length;
    public int[] mix = new int[0];

    public void reset(int count) {
        mix = new int[count];
        Arrays.fill(mix, 100);
    }

    public static boolean validMix(int v) {
        return v >= 0 && v < 1024 && (v & 255) <= 150;
    }
}
