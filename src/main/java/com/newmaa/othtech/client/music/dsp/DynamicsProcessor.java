package com.newmaa.othtech.client.music.dsp;

public final class DynamicsProcessor {

    private final boolean compression, production;
    private final float[] dc = new float[2];
    private double power;
    private float gain;

    public DynamicsProcessor(boolean compression, boolean production) {
        this.compression = compression;
        this.production = production;
        gain = production ? .245f : 1;
    }

    public void apply(float[] audio, int p, float fade) {
        if (production) for (int c = 0; c < 2; c++) {
            dc[c] += .00455f * (audio[p + c] - dc[c]);
            audio[p + c] -= dc[c];
        }
        if (compression) {
            power += ((audio[p] * audio[p] + audio[p + 1] * audio[p + 1]) * .5 - power) * .00006;
            if ((p & 63) == 0) {
                double target = production ? .151 / Math.pow(Math.max(.46, Math.sqrt(power)), .62)
                    : 1 / Math.max(1, Math.sqrt(power) * 3);
                gain += (target - gain) * .015;
            }
        }
        for (int i = p; i < p + 2; i++) {
            float v = audio[i] * gain;
            if (production) v = (float) (.865 * Math.tanh(v / .865));
            else if (Math.abs(v) > .85) v = (float) Math.copySign(.85 + .15 * Math.tanh((Math.abs(v) - .85) / .15), v);
            audio[i] = Float.isFinite(v) ? v * fade : 0;
        }
    }
}
