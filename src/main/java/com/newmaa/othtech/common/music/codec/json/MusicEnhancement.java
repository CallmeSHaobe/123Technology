package com.newmaa.othtech.common.music.codec.json;

import java.util.List;

import com.newmaa.othtech.common.music.score.MusicEffects;
import com.newmaa.othtech.common.music.score.MusicScore;
import com.newmaa.othtech.common.music.score.MusicTrack;

public final class MusicEnhancement {

    public final long durationUs;
    public final List<MusicTrack> tracks;
    public final List<Event> events;
    public final MusicEffects effects;
    public final double tuningHz;
    public final List<Double> sampleMidi;

    public MusicEnhancement(long durationUs, List<MusicTrack> tracks, List<Event> events, MusicEffects effects,
        double tuningHz, List<Double> sampleMidi) {
        this.durationUs = durationUs;
        this.tracks = MusicScore.freeze(tracks);
        this.events = MusicScore.freeze(events);
        this.effects = effects;
        this.tuningHz = tuningHz;
        this.sampleMidi = MusicScore.freeze(sampleMidi);
    }

    public static final class Event {

        public final int tick, layer;
        public final long timeUs, durationUs;
        public final double gain, pan;

        public Event(int tick, int layer, long timeUs, long durationUs, double gain, double pan) {
            this.tick = tick;
            this.layer = layer;
            this.timeUs = timeUs;
            this.durationUs = durationUs;
            this.gain = gain;
            this.pan = pan;
        }
    }
}
