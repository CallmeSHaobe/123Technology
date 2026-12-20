package com.newmaa.othtech.common.music.broadcast;

/** Monotonic music time, independent of world time, daylight commands and server TPS. */
public final class BroadcastClock {

    private long offset, origin;
    private boolean running;

    public long position(long now) {
        return offset + (running ? Math.max(0, now - origin) / 1000 : 0);
    }

    public void seek(long us, long now) {
        offset = Math.max(0, us);
        origin = now;
    }

    public void run(boolean enabled, long now) {
        if (running != enabled) {
            seek(position(now), now);
            running = enabled;
        }
    }

    public static float attenuation(double distance, int radius) {
        double x = Math.max(0, Math.min(1, (distance / radius - .25) / .75));
        return (float) (1 - x * x * (3 - 2 * x));
    }
}
