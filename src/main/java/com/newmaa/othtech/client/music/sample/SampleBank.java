package com.newmaa.othtech.client.music.sample;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReferenceArray;

public final class SampleBank {

    private static final int[] NEXT = { -1, -1, -1, -1, -1, 0, 0, 15, 15, 15, 15, 15, 1, 0, 0, -1, 6, 6, 5, 5 };
    private final AtomicReferenceArray<InstrumentSample> samples = new AtomicReferenceArray<>(260);
    private final InstrumentSample emergency;
    private int used;

    public SampleBank() {
        float[] wave = new float[22050];
        for (int i = 0; i < wave.length; i++)
            wave[i] = (float) (.5 * Math.sin(i * 2 * Math.PI * 369.994 / 44100) * Math.exp(-i / 4200.));
        emergency = new InstrumentSample(wave, 44100, -1, "sine");
    }

    public synchronized boolean put(InstrumentSample sample) {
        InstrumentSample old = samples.get(sample.id);
        int n = used + sample.data.length - (old == null ? 0 : old.data.length);
        if (n > 4 * 1024 * 1024) return false;
        used = n;
        samples.set(sample.id, sample);
        return true;
    }

    public InstrumentSample get(int id) {
        while (id >= 0) {
            InstrumentSample s = samples.get(id);
            if (s != null) return s;
            id = id >= 20 ? 0 : NEXT[id];
        }
        return emergency;
    }

    public List<Integer> missing() {
        List<Integer> ids = new ArrayList<>();
        for (int i = 0; i < 20; i++) if (samples.get(i) == null) ids.add(i);
        return ids;
    }
}
