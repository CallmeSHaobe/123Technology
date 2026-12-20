package com.newmaa.othtech.client.music.sample;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

import com.newmaa.othtech.client.music.dsp.PitchResampler;
import com.newmaa.othtech.client.music.dsp.SustainProcessor;

/** Per session: 48 MiB shifted plus 16 MiB decoded. Active voices retain their attack on reload. */
public final class SampleCache {

    public static final class Wave {

        public final float[] data;
        public final SustainProcessor sustain;
        final InstrumentSample source;

        Wave(InstrumentSample sample, double ratio, boolean normalize, boolean ring) {
            source = sample;
            data = PitchResampler.shift(sample, ratio * sample.rate / 44100, normalize);
            sustain = ring && data.length >= 256 ? new SustainProcessor(data, sample.id) : null;
        }

        int bytes() {
            return data.length * 4 + (sustain == null ? 0 : sustain.bytes());
        }
    }

    private final Map<Long, Wave> cache = new LinkedHashMap<>(128, .75f, true);
    private int bytes;

    public Wave wave(InstrumentSample sample, double ratio, boolean normalize, boolean ring) {
        long key = (Math.round(120000 * Math.log(ratio) / Math.log(2)) << 12) | ((sample.id + 1) << 2)
            | (normalize ? 2 : 0)
            | (ring ? 1 : 0);
        Wave wave = cache.get(key);
        if (wave != null && wave.source == sample) return wave;
        if (wave != null) bytes -= wave.bytes();
        wave = new Wave(sample, ratio, normalize, ring);
        cache.put(key, wave);
        bytes += wave.bytes();
        Iterator<Wave> it = cache.values()
            .iterator();
        while (bytes > 48 * 1024 * 1024) {
            bytes -= it.next()
                .bytes();
            it.remove();
        }
        return wave;
    }
}
