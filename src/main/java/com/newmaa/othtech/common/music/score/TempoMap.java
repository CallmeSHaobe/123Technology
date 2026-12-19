package com.newmaa.othtech.common.music.score;

import static com.newmaa.othtech.common.music.codec.MusicCodecException.require;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class TempoMap {

    public final double tempo;
    public final int lengthTicks, maxLoops, loopStart;
    public final boolean loop;
    private final transient int hundredths;
    private final transient List<Segment> changes;

    private static final class Segment {

        final int tick;
        final double startUs, usPerTick;

        Segment(int tick, double startUs, int pitch) {
            this.tick = tick;
            this.startUs = startUs;
            // OpenNBS Tempo Changer stores 15 pitch units per tick/second.
            usPerTick = 15000000.0 / Math.abs(pitch);
        }

        double at(int target) {
            return startUs + (target - tick) * usPerTick;
        }
    }

    public TempoMap(int hundredths, int lengthTicks, boolean loop, int maxLoops, int loopStart) {
        this(hundredths, lengthTicks, loop, maxLoops, loopStart, Collections.emptyList());
    }

    private TempoMap(int hundredths, int lengthTicks, boolean loop, int maxLoops, int loopStart,
        List<Segment> changes) {
        require(hundredths > 0 && hundredths <= Short.MAX_VALUE, "Invalid tempo");
        this.changes = changes;
        this.hundredths = hundredths;
        this.tempo = hundredths / 100.0;
        this.lengthTicks = lengthTicks;
        this.loop = loop;
        this.maxLoops = maxLoops;
        this.loopStart = loopStart;
    }

    public int hundredths() {
        return hundredths;
    }

    TempoMap withChanges(List<MusicInstrument> instruments, List<NoteEvent> notes) {
        if (changes.isEmpty() && instruments.stream()
            .noneMatch(MusicInstrument::isTempoChanger)) return this;
        List<Segment> segments = new ArrayList<>();
        Segment last = null;
        for (NoteEvent n : notes) {
            if (n.instrument < 20 || n.instrument >= 20 + instruments.size()
                || n.pitch == 0
                || !instruments.get(n.instrument - 20)
                    .isTempoChanger())
                continue;
            double start = last == null ? n.tick * 100000000.0 / hundredths : last.at(n.tick);
            last = new Segment(n.tick, start, n.pitch);
            segments.add(last);
        }
        return new TempoMap(hundredths, lengthTicks, loop, maxLoops, loopStart, segments);
    }

    public long timeUs(int tick) {
        int low = 0, high = changes.size();
        while (low < high) {
            int mid = (low + high) >>> 1;
            if (changes.get(mid).tick <= tick) low = mid + 1;
            else high = mid;
        }
        if (low > 0) return Math.round(
            changes.get(low - 1)
                .at(tick));
        return (tick * 100000000L + hundredths / 2) / hundredths;
    }
}
