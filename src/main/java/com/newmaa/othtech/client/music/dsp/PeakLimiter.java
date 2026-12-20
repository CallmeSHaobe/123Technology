package com.newmaa.othtech.client.music.dsp;

/** Stereo-linked peak protection. Both ends of each ramp are safe for the entire window. */
public final class PeakLimiter {

    public static final int WINDOW = 256;
    private static final float CEILING = .88f;
    // Recover about 3 dB per 100 ms at 44.1 kHz.
    private static final float RELEASE = 1.02f;
    private float gain = 1;

    private static float safeGain(float[] samples, int start, int end) {
        float peak = CEILING;
        for (int i = 2 * start; i < 2 * end; i++) peak = Math.max(peak, Math.abs(samples[i]));
        return CEILING / peak;
    }

    public void apply(float[] samples, int count, float[] preview, int ahead) {
        float safe = safeGain(samples, 0, Math.min(count, WINDOW));
        gain = Math.min(gain, safe);
        for (int start = 0; start < count; start += WINDOW) {
            int end = Math.min(count, start + WINDOW);
            float next = end < count ? safeGain(samples, end, Math.min(count, end + WINDOW))
                : safeGain(preview, 0, ahead);
            float target = Math.min(gain * RELEASE, Math.min(safe, next));
            float slope = (target - gain) / (end - start);
            for (int i = start; i < end; i++) {
                float g = gain + slope * (i - start);
                samples[2 * i] *= g;
                samples[2 * i + 1] *= g;
            }
            gain = target;
            safe = next;
        }
    }
}
