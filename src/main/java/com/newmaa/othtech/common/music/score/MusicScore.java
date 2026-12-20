package com.newmaa.othtech.common.music.score;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import com.newmaa.othtech.common.music.codec.json.MusicEnhancement;
import com.newmaa.othtech.common.music.validation.MusicValidator;

public final class MusicScore {

    public final String format = "OTHMusic";
    public final int version = 1;
    public final String nbsSha256;
    public final MusicMetadata metadata;
    public final TempoMap timeline;
    public final List<MusicLayer> layers;
    public final List<MusicInstrument> instruments;
    public final List<NoteEvent> notes;
    public final MusicEnhancement oth;

    public MusicScore(MusicMetadata metadata, TempoMap timeline, List<MusicLayer> layers,
        List<MusicInstrument> instruments, List<NoteEvent> notes, MusicEnhancement oth, String nbsSha256) {
        this.metadata = metadata;
        this.layers = freeze(layers);
        this.instruments = freeze(instruments);
        List<NoteEvent> ordered = new ArrayList<>(notes);
        ordered.sort(Comparator.comparingLong(NoteEvent::position));
        this.notes = Collections.unmodifiableList(ordered);
        this.timeline = timeline.withChanges(this.instruments, this.notes);
        this.oth = oth;
        this.nbsSha256 = nbsSha256;
        MusicValidator.validate(this);
    }

    public MusicScore withEnhancement(MusicEnhancement enhancement, String digest) {
        return new MusicScore(metadata, timeline, layers, instruments, notes, enhancement, digest);
    }

    public boolean isTempoChanger(int id) {
        return id >= 20 && instruments.get(id - 20)
            .isTempoChanger();
    }

    public static <T> List<T> freeze(List<T> items) {
        return Collections.unmodifiableList(new ArrayList<>(items));
    }
}
