package com.newmaa.othtech.common.music;

import static com.newmaa.othtech.common.music.codec.MusicCodecException.require;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.newmaa.othtech.common.music.codec.json.MusicEnhancement;
import com.newmaa.othtech.common.music.codec.json.MusicJsonCodec;
import com.newmaa.othtech.common.music.registry.InstrumentRegistry;
import com.newmaa.othtech.common.music.score.MusicEffects;
import com.newmaa.othtech.common.music.score.MusicLayer;
import com.newmaa.othtech.common.music.score.MusicMetadata;
import com.newmaa.othtech.common.music.score.MusicScore;
import com.newmaa.othtech.common.music.score.MusicTrack;
import com.newmaa.othtech.common.music.score.NoteEvent;
import com.newmaa.othtech.common.music.score.TempoMap;
import com.newmaa.othtech.common.music.validation.MusicLimits;
import com.newmaa.othtech.common.music.validation.MusicValidator;

/** Offline import of render_v4.py's sorted performance rows, not a game file format. */
final class ProductionEvents {

    private static final List<Double> SAMPLE_MIDI = Arrays.asList(
        66.,
        42.,
        60.,
        60.,
        60.,
        54.,
        78.,
        90.,
        90.,
        90.,
        66.,
        78.,
        42.,
        66.,
        66.,
        66.,
        65.9,
        65.94,
        53.75,
        53.5);

    private ProductionEvents() {}

    private static double number(JsonReader in) throws IOException {
        require(in.peek() == JsonToken.NUMBER, "Expected number in production row");
        return in.nextDouble();
    }

    private static long micros(JsonReader in) throws IOException {
        double seconds = number(in);
        require(seconds >= 0 && seconds <= 86400, "Invalid performance time");
        return Math.round(seconds * 1000000);
    }

    static MusicScore decode(byte[] bytes, String source) throws IOException {
        List<NoteEvent> notes = new ArrayList<>();
        List<MusicLayer> layers = new ArrayList<>();
        List<MusicEnhancement.Event> events = new ArrayList<>();
        Map<String, List<Integer>> groups = new LinkedHashMap<>();
        int[] lastTick = new int[MusicLimits.LAYERS];
        Arrays.fill(lastTick, -1);
        long end = 0, previous = -1;
        try (JsonReader in = MusicJsonCodec.reader(bytes)) {
            in.beginArray();
            while (in.hasNext()) {
                require(notes.size() < MusicLimits.NOTES, "Too many performance rows");
                in.beginArray();
                long time = micros(in);
                require(time >= previous, "Performance rows must be sorted by time");
                previous = time;
                require(in.peek() == JsonToken.STRING, "Missing track name");
                String role = in.nextString();
                MusicValidator.text(role);
                require(in.peek() == JsonToken.STRING, "Missing instrument name");
                int instrument = InstrumentRegistry.id(in.nextString());
                require(instrument >= 0, "Unknown sample at row " + notes.size());
                double midi = number(in), gain = number(in), pan = number(in);
                require(midi >= 21 && midi <= 108 && midi == Math.rint(midi), "Invalid MIDI key");
                long duration = micros(in);
                in.endArray();
                end = Math.max(end, time + duration);
                int tick = (int) ((time + 25000) / 50000);
                List<Integer> voices = groups.computeIfAbsent(role, ignored -> new ArrayList<>());
                int voice = 0;
                while (voice < voices.size() && lastTick[voices.get(voice)] == tick) voice++;
                if (voice == voices.size()) {
                    require(layers.size() < MusicLimits.LAYERS, "Too many simultaneous voices");
                    voices.add(layers.size());
                    layers.add(
                        new MusicLayer(layers.size(), role + (voice == 0 ? "" : " " + (voice + 1)), false, 100, 100));
                }
                int layer = voices.get(voice);
                lastTick[layer] = tick;
                notes.add(
                    new NoteEvent(
                        tick,
                        layer,
                        instrument,
                        (int) midi - 21,
                        (int) Math.round(Math.min(1, gain) * 100),
                        (int) Math.round(100 + pan * 100),
                        0));
                events.add(new MusicEnhancement.Event(tick, layer, time, duration, gain, pan));
            }
            in.endArray();
            require(in.peek() == JsonToken.END_DOCUMENT && !notes.isEmpty(), "Invalid performance data");
        }
        List<MusicTrack> tracks = new ArrayList<>();
        groups.forEach((role, voices) -> tracks.add(new MusicTrack(role, role, voices)));
        boolean chamber = source.equals("events_chamber.json");
        // The original renders include the reverb tail and fade after the last note.
        if (chamber || source.equals("events.json")) end = Math.max(end, Math.round(20878733L * 1000000.0 / 44100));
        String preset = chamber ? "V4.1" : "V4";
        MusicEnhancement oth = new MusicEnhancement(
            end,
            tracks,
            events,
            new MusicEffects(true, .218, true, preset),
            440,
            SAMPLE_MIDI);
        MusicMetadata metadata = new MusicMetadata(source, "", "", "", false, 10, 4, 0, 0, 0, 0, 0, source);
        int length = (int) Math.max((end + 49999) / 50000, (previous + 25000) / 50000 + 1);
        return new MusicScore(
            metadata,
            new TempoMap(2000, length, false, 0, 0),
            layers,
            Collections.emptyList(),
            notes,
            oth,
            null);
    }
}
