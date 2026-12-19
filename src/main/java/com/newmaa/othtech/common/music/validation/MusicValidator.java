package com.newmaa.othtech.common.music.validation;

import static com.newmaa.othtech.common.music.codec.MusicCodecException.require;

import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;

import com.newmaa.othtech.common.music.codec.json.MusicEnhancement;
import com.newmaa.othtech.common.music.score.MusicInstrument;
import com.newmaa.othtech.common.music.score.MusicLayer;
import com.newmaa.othtech.common.music.score.MusicMetadata;
import com.newmaa.othtech.common.music.score.MusicScore;
import com.newmaa.othtech.common.music.score.MusicTrack;
import com.newmaa.othtech.common.music.score.NoteEvent;
import com.newmaa.othtech.common.music.score.TempoMap;

public final class MusicValidator {

    private MusicValidator() {}

    public static void text(String value) {
        require(
            value != null && value.length() <= MusicLimits.STRING_BYTES
                && value.getBytes(StandardCharsets.UTF_8).length <= MusicLimits.STRING_BYTES
                && StandardCharsets.UTF_8.newEncoder()
                    .canEncode(value),
            "Invalid or oversized string");
    }

    private static void range(int value, int max, String field) {
        require(value >= 0 && value <= max, "Invalid " + field + ": " + value);
    }

    public static void validate(MusicScore score) {
        require(score.nbsSha256 == null || score.nbsSha256.matches("[A-Fa-f0-9]{64}"), "Invalid SHA-256");
        MusicMetadata m = score.metadata;
        text(m.title);
        text(m.author);
        text(m.originalAuthor);
        text(m.description);
        text(m.source);
        range(m.autoSaveMinutes, 60, "autoSaveMinutes");
        require(m.timeSignature >= 2 && m.timeSignature <= 8, "Invalid time signature");
        TempoMap t = score.timeline;
        require(t.lengthTicks >= 0 && t.timeUs(t.lengthTicks) <= MusicLimits.DURATION_US, "Invalid song length");
        range(t.maxLoops, 255, "maxLoops");
        range(t.loopStart, Short.MAX_VALUE, "loopStart");
        require(!t.loop || t.loopStart < t.lengthTicks, "Loop starts outside song");
        range(score.layers.size(), MusicLimits.LAYERS, "layer count");
        range(score.notes.size(), MusicLimits.NOTES, "note count");
        range(score.instruments.size(), 240, "instrument count");
        int id = 0;
        for (MusicLayer layer : score.layers) {
            require(layer.id == id++, "Layer IDs must start at zero and be contiguous");
            text(layer.name);
            range(layer.volume, 100, "volume");
            range(layer.panning, 200, "layer panning");
        }
        for (MusicInstrument instrument : score.instruments) {
            text(instrument.name);
            text(instrument.sound);
            range(instrument.key, 87, "sample key");
            String path = instrument.sound.replace('\\', '/');
            require(!path.startsWith("/") && !path.contains(":") && path.indexOf(0) < 0, "Invalid sound path");
            for (String part : path.split("/", -1)) {
                require(
                    !part.trim()
                        .equals("..") && !part.endsWith("."),
                    "Invalid sound path");
            }
        }
        long last = -1;
        for (NoteEvent note : score.notes) {
            range(note.tick, t.lengthTicks - 1, "tick");
            range(note.layer, score.layers.size() - 1, "layer");
            range(note.instrument, 19 + score.instruments.size(), "instrument");
            range(note.key, 87, "key");
            range(note.velocity, 100, "velocity");
            range(note.panning, 200, "panning");
            require(note.pitch == (short) note.pitch, "Invalid pitch");
            require(note.position() > last, "Duplicate note position");
            last = note.position();
        }
        if (score.oth != null) validateEnhancement(score, score.oth);
    }

    private static void validateEnhancement(MusicScore score, MusicEnhancement oth) {
        require(oth.durationUs >= 0 && oth.durationUs <= MusicLimits.DURATION_US, "Invalid duration");
        require(Double.isFinite(oth.tuningHz) && oth.tuningHz > 0, "Invalid tuning");
        require(oth.sampleMidi.isEmpty() || oth.sampleMidi.size() == 20, "Expected 20 sample keys");
        for (double key : oth.sampleMidi) require(key >= 0 && key <= 127, "Invalid sample tuning");
        require(oth.effects.reverb >= 0 && oth.effects.reverb <= 1, "Invalid reverb");
        text(oth.effects.preset);
        Set<Integer> assigned = new HashSet<>();
        Set<String> ids = new HashSet<>();
        for (MusicTrack track : oth.tracks) {
            text(track.id);
            text(track.name);
            require(!track.id.isEmpty() && ids.add(track.id) && !track.layers.isEmpty(), "Invalid track");
            for (int layer : track.layers) {
                range(layer, score.layers.size() - 1, "track layer");
                require(assigned.add(layer), "Layer assigned twice");
            }
        }
        Set<Long> remaining = new HashSet<>();
        for (NoteEvent note : score.notes) remaining.add(note.position());
        for (MusicEnhancement.Event e : oth.events) {
            require(remaining.remove(NoteEvent.position(e.tick, e.layer)), "Duplicate or unbound event");
            require(
                e.timeUs >= 0 && e.durationUs > 0 && e.durationUs <= oth.durationUs - e.timeUs,
                "Invalid event time");
            require(e.gain >= 0 && Double.isFinite(e.gain) && Math.abs(e.pan) <= 1, "Invalid gain or pan");
        }
        for (NoteEvent note : score.notes) {
            require(
                !remaining.contains(note.position()) || score.timeline.timeUs(note.tick) < oth.durationUs,
                "Note outside enhanced timeline");
        }
    }
}
