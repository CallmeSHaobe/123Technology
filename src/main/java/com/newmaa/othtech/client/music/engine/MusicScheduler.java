package com.newmaa.othtech.client.music.engine;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.newmaa.othtech.common.music.codec.json.MusicEnhancement;
import com.newmaa.othtech.common.music.score.MusicLayer;
import com.newmaa.othtech.common.music.score.MusicScore;
import com.newmaa.othtech.common.music.score.MusicTrack;
import com.newmaa.othtech.common.music.score.NoteEvent;

public final class MusicScheduler {

    public static final int RATE = 44100, BLOCK = 1024;

    public static long frame(long us) {
        return (us * RATE + 500000) / 1000000;
    }

    public static long micros(long frame) {
        return (frame * 1000000 + 22050) / RATE;
    }

    public static final class Trigger {

        final NoteEvent note;
        final MusicEnhancement.Event detail;
        final long start;

        Trigger(MusicScore score, NoteEvent note, MusicEnhancement.Event detail) {
            this.note = note;
            this.detail = detail;
            start = frame(detail == null ? score.timeline.timeUs(note.tick) : detail.timeUs);
        }
    }

    final Trigger[] events;
    final MusicScore score;
    final MusicEnhancement oth;
    final int[] groups;
    public final List<String> tracks = new ArrayList<>();
    public final List<String> trackIds = new ArrayList<>();
    public final long length;
    final boolean production;

    public boolean isEnhanced() {
        return oth != null;
    }

    public MusicScheduler(MusicScore score, boolean enhanced) {
        this.score = score;
        oth = enhanced ? score.oth : null;
        production = oth != null && ("V4".equals(oth.effects.preset) || "V4.1".equals(oth.effects.preset));
        long end = frame(oth == null ? score.timeline.timeUs(score.timeline.lengthTicks) : oth.durationUs);
        groups = new int[score.layers.size()];
        Arrays.fill(groups, -1);
        if (score.oth != null) for (MusicTrack track : score.oth.tracks) {
            for (int layer : track.layers) groups[layer] = tracks.size();
            tracks.add(track.name.isEmpty() ? track.id : track.name);
            trackIds.add(track.id);
        }
        for (MusicLayer layer : score.layers) if (groups[layer.id] < 0) {
            groups[layer.id] = tracks.size();
            tracks.add(layer.name.isEmpty() ? "#" + (layer.id + 1) : layer.name);
            trackIds.add("layer:" + layer.id);
        }
        Map<Long, MusicEnhancement.Event> details = new HashMap<>();
        if (oth != null)
            for (MusicEnhancement.Event e : oth.events) details.put(NoteEvent.position(e.tick, e.layer), e);
        Trigger[] triggers = new Trigger[score.notes.size()];
        int i = 0;
        for (NoteEvent n : score.notes) {
            if (!score.isTempoChanger(n.instrument)) triggers[i++] = new Trigger(score, n, details.get(n.position()));
        }
        events = i == triggers.length ? triggers : Arrays.copyOf(triggers, i);
        if (oth != null) Arrays.sort(events, Comparator.comparingLong(e -> e.start));
        // A valid sub-frame note may round to the same frame as the exclusive end.
        length = events.length == 0 ? end : Math.max(end, events[events.length - 1].start + 1);
    }
}
