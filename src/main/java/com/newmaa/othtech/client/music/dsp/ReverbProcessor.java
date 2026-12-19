package com.newmaa.othtech.client.music.dsp;

/** One filtered send, stereo early reflections and decorrelated feedback delays. */
public final class ReverbProcessor {

    private final float[] history = new float[16384];
    private final float[][] comb = new float[8][];
    private final int[] cursor = new int[8];
    private final float[] feedback = new float[8], damped = new float[8];
    private final float wet;
    private int pos;
    private float hp, lp;

    public ReverbProcessor(double wet) {
        this.wet = (float) wet;
        int[] delays = { 1559, 1789, 1999, 2137, 2411, 2557, 2833, 3067 };
        for (int i = 0; i < 8; i++) {
            comb[i] = new float[delays[i]];
            feedback[i] = (float) Math.exp(-2.98 * delays[i] / 44100);
        }
    }

    public void apply(float[] stereo, int p, float send) {
        hp += .0246f * (send - hp);
        lp += .502f * (send - hp - lp);
        history[pos] = lp;
        for (int c = 0; c < 2; c++) {
            int at = pos - c * 309;
            float early = history[(at - 1235) & 16383] * .073f + history[(at - 2955) & 16383] * .043f
                + history[(at - 8705) & 16383] * .061f
                + history[(at - 13058) & 16383] * .032f;
            float sum = 0;
            for (int i = c; i < 8; i += 2) {
                float a = comb[i][cursor[i]];
                sum += a;
                damped[i] += .72f * (a - damped[i]);
                comb[i][cursor[i]] = lp + damped[i] * feedback[i];
                if (++cursor[i] == comb[i].length) cursor[i] = 0;
            }
            stereo[p + c] += wet * (early / .218f + .24f * sum);
        }
        pos = (pos + 1) & 16383;
    }
}
