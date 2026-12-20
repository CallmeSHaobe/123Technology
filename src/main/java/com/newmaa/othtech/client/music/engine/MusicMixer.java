package com.newmaa.othtech.client.music.engine;

public final class MusicMixer {

    public static final class Channel {

        public volatile float gain = 1;
        public volatile boolean mute, solo;
    }

    public final Channel[] channels;
    private final float[] level, delta;
    private boolean initial = true;

    public MusicMixer(int count) {
        channels = new Channel[count];
        level = new float[count];
        delta = new float[count];
        reset();
    }

    public void reset() {
        for (int i = 0; i < channels.length; i++) {
            if (channels[i] == null) channels[i] = new Channel();
            channels[i].gain = 1;
            channels[i].mute = false;
            channels[i].solo = false;
        }
    }

    void begin(int frames) {
        boolean solo = false;
        for (Channel c : channels) solo |= c.solo;
        for (int i = 0; i < channels.length; i++) {
            Channel c = channels[i];
            float target = c.mute || solo && !c.solo ? 0 : Math.max(0, Math.min(1.5f, c.gain));
            if (initial) level[i] = target;
            delta[i] = (target - level[i]) / frames;
        }
        initial = false;
    }

    float gain(int group, int offset) {
        return level[group] + delta[group] * offset;
    }

    void finish(int frames) {
        for (int i = 0; i < channels.length; i++) level[i] += delta[i] * frames;
    }
}
