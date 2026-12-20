package com.newmaa.othtech.client.music.engine;

import com.newmaa.othtech.client.music.sample.InstrumentSample;
import com.newmaa.othtech.client.music.sample.SampleCache;
import com.newmaa.othtech.common.music.codec.json.MusicEnhancement;
import com.newmaa.othtech.common.music.score.MusicLayer;
import com.newmaa.othtech.common.music.score.NoteEvent;

final class MusicVoice {

    static final int FADE_FRAMES = 128;
    private static final double[] MIDI = { 66, 42, 60, 60, 60, 54, 78, 90, 90, 90, 66, 78, 42, 66, 66, 66, 65.9, 65.94,
        53.75, 53.5 };
    private SampleCache.Wave wave;
    private int group, release;
    private float left, right, gain, send, level;
    long start, end;

    boolean setup(MusicScheduler s, MusicScheduler.Trigger trigger, InstrumentSample sample, SampleCache cache) {
        NoteEvent n = trigger.note;
        MusicLayer layer = s.score.layers.get(n.layer);
        MusicEnhancement.Event e = trigger.detail;
        int id = n.instrument, actual = sample.id;
        group = s.groups[n.layer];
        start = trigger.start;
        double pan = e != null ? e.pan
            : ((layer.panning == 100 ? n.panning : (n.panning + layer.panning) * .5) - 100) / 100;
        left = (float) Math.sqrt(1 - pan);
        right = (float) Math.sqrt(1 + pan);
        gain = (float) (e != null ? Math.min(64, e.gain) : n.velocity * layer.volume * .0001);
        send = s.production && id >= 1 && id <= 4 ? 0
            : s.production && s.tracks.get(group)
                .equals("Echo") ? 1.48f : 1;
        double shift = n.key - 45 + n.pitch / 100.;
        if (id >= 20) {
            if (id == actual) shift += s.score.instruments.get(id - 20).key - 45;
        } else if (e != null && !s.oth.sampleMidi.isEmpty())
            shift += 66 - (actual < 0 ? 66 : s.oth.sampleMidi.get(actual));
        else if (id != actual) shift += MIDI[id] - (actual < 0 ? 66 : MIDI[actual]);
        double ratio = Math.pow(2, shift / 12) * (e == null ? 1 : s.oth.tuningHz / 440);
        boolean ring = e != null && s.oth.effects.sustain && (id == 0 || id == 1 || id == 5 || id == 6);
        wave = cache.wave(sample, Math.max(.0001, Math.min(1e5, ratio)), s.production && e != null, ring);
        release = e == null ? 0
            : (int) Math.round(44100 * (id == 0 ? .30 : id == 1 ? .085 : id == 5 ? .21 : id == 6 ? .18 : .11));
        long length = e == null ? wave.data.length : MusicScheduler.frame(e.durationUs) + release;
        if (wave.sustain == null) length = Math.min(length, wave.data.length);
        release = (int) Math.min(length, release);
        end = start + length;
        level = gain;
        return id != actual;
    }

    float priority(long frame) {
        return (frame < end - release ? 1000 : 0) + level;
    }

    private float value(long at) {
        long age = at - start, remaining = end - at;
        float v = age < wave.data.length ? wave.data[(int) age] : 0;
        if (wave.sustain != null) v = wave.sustain.mix(age, v);
        if (remaining <= release) v *= .5 - .5 * Math.cos(Math.PI * (remaining - 1) / release);
        return v;
    }

    // Accumulate a short continuation before recycling this slot, without retaining the sample.
    void fadeOut(float[] tails, long at, int offset, MusicMixer mixer) {
        if (start >= at || level == 0) return;
        float volume = gain * mixer.gain(group, offset);
        for (int j = 0; j < FADE_FRAMES && at + j < end; j++) {
            int p = 3 * (int) ((at + j) % FADE_FRAMES);
            float v = value(at + j) * volume * (1 - j / (float) FADE_FRAMES);
            tails[p] += v * left;
            tails[p + 1] += v * right;
            tails[p + 2] += v * send;
        }
    }

    void mix(float[] out, float[] room, long frame, int from, int count, MusicMixer mixer) {
        int to = (int) Math.min(count, end - frame);
        for (int i = from; i < to; i++) {
            float v = value(frame + i) * (gain * mixer.gain(group, i));
            level += .005f * (Math.abs(v) - level);
            out[2 * i] += v * left;
            out[2 * i + 1] += v * right;
            room[i] += v * send;
        }
    }

    void clear() {
        wave = null;
    }
}
