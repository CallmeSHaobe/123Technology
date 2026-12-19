package com.newmaa.othtech.client.music.dsp;

/** Match a short ringing body by normalized cross-correlation, retaining the dry attack. */
public final class SustainProcessor {

    private final int start;
    private final float[] loop;
    private final float level, decay;
    private final double blend;

    public SustainProcessor(float[] x, int id) {
        int n = Math.min(x.length, 88200);
        start = (int) (n * (id == 6 ? .126 : .161));
        int w = (int) (.078 * n), lo = (int) (.071 * n), hi = (int) (.155 * n), step = lo;
        double best = -Double.MAX_VALUE;
        for (int d = lo; d <= hi; d++) {
            double dot = 0, energy = 1e-8;
            for (int j = start; j < start + w; j += Math.max(1, w / 128)) {
                dot += x[j] * x[j + d];
                energy += x[j + d] * x[j + d];
            }
            double corr = dot / Math.sqrt(energy);
            if (corr > best) {
                best = corr;
                step = d;
            }
        }
        loop = new float[step];
        int cross = Math.min(w, step);
        double[] power = new double[start + step + w + 1];
        for (int j = 0; j < power.length - 1; j++) power[j + 1] = power[j] + x[j] * x[j];
        float[] body = new float[step + cross];
        for (int j = 0; j < body.length; j++) {
            int a = Math.max(0, start + j - n / 30), b = Math.min(power.length - 1, start + j + n / 30);
            body[j] = (float) (x[start + j] / Math.max(.09, Math.sqrt((power[b] - power[a]) / (b - a))));
        }
        for (int j = 0; j < step; j++) {
            double f = j >= cross ? 1 : .5 - .5 * Math.cos(Math.PI * j / cross);
            loop[j] = j >= cross ? body[j] : (float) (body[step + j] * (1 - f) + body[j] * f);
        }
        level = id == 6 ? .74f : id == 5 ? .41f : id == 1 ? .36f : .44f;
        decay = id == 6 ? .56f : id == 5 ? 1.92f : id == 1 ? 1.9f : 1.78f;
        blend = w * 1.5;
    }

    public float mix(long age, float dry) {
        long t = age - start;
        if (t < 0) return dry;
        double weight = t >= blend ? .82 : .41 * (1 - Math.cos(Math.PI * t / blend));
        return (float) (dry * (1 - weight)
            + weight * loop[(int) (t % loop.length)] * level * Math.exp(-decay * t / 44100.));
    }

    public int bytes() {
        return loop.length * 4;
    }
}
