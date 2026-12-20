package com.newmaa.othtech.client.music.dsp;

import com.newmaa.othtech.client.music.sample.InstrumentSample;

/** Windowed sinc, with cutoff reduced on upward shifts. */
public final class PitchResampler {

    private PitchResampler() {}

    public static float[] shift(InstrumentSample sample, double step, boolean normalize) {
        float[] x = sample.data;
        int length = (int) Math.min(441000, Math.max(1, Math.round(x.length / step)));
        float[] y = new float[length];
        double cutoff = Math.min(1, 1 / step);
        float[] kernel = new float[256 * 24];
        for (int p = 0; p < 256; p++) {
            double sum = 0;
            for (int k = 0; k < 24; k++) {
                double t = k - 11 - p / 256.;
                double v = (.5 + .5 * Math.cos(Math.PI * t / 12))
                    * (t == 0 ? cutoff : Math.sin(Math.PI * cutoff * t) / (Math.PI * t));
                sum += v;
                kernel[p * 24 + k] = (float) v;
            }
            for (int k = 0; k < 24; k++) kernel[p * 24 + k] /= sum;
        }
        double energy = 0;
        for (int i = 0; i < length; i++) {
            double pos = i * step;
            int base = (int) pos - 11, offset = ((int) ((pos - (int) pos) * 256)) * 24;
            float value = 0;
            for (int k = Math.max(0, -base); k < 24 && base + k < x.length; k++)
                value += x[base + k] * kernel[offset + k];
            y[i] = value;
            if (i < 8820) energy += value * value;
        }
        float gain = normalize ? (float) Math.min(100, 1 / (Math.sqrt(energy / 8820) + 1e-7)) : 1;
        for (int i = 0; i < length; i++) y[i] *= gain * Math.min(1, (length - 1 - i) / 200f);
        return y;
    }
}
