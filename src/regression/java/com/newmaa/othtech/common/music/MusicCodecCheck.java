package com.newmaa.othtech.common.music;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import javax.sound.midi.MidiSystem;
import javax.sound.midi.ShortMessage;
import javax.sound.midi.Track;

import com.newmaa.othtech.common.music.broadcast.BroadcastCatalog;
import com.newmaa.othtech.common.music.broadcast.BroadcastClock;
import com.newmaa.othtech.common.music.broadcast.BroadcastSong;
import com.newmaa.othtech.common.music.broadcast.ScoreTransfer;
import com.newmaa.othtech.common.music.codec.MusicCodec;
import com.newmaa.othtech.common.music.codec.MusicCodecException;
import com.newmaa.othtech.common.music.codec.json.MusicJsonCodec;
import com.newmaa.othtech.common.music.codec.nbs.NbsCodec;
import com.newmaa.othtech.common.music.codec.nbs.NbsVersion;
import com.newmaa.othtech.common.music.registry.MusicEntry;
import com.newmaa.othtech.common.music.registry.MusicLibrary;
import com.newmaa.othtech.common.music.score.MusicInstrument;
import com.newmaa.othtech.common.music.score.MusicScore;
import com.newmaa.othtech.common.music.score.NoteEvent;
import com.newmaa.othtech.common.music.validation.MusicLimits;

public final class MusicCodecCheck {

    private static final NbsCodec NBS = new NbsCodec();
    private static final MusicJsonCodec JSON = new MusicJsonCodec();

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    private static void rejects(Runnable test) {
        try {
            test.run();
            throw new AssertionError("Expected codec rejection");
        } catch (MusicCodecException expected) {}
    }

    private static byte[] utf(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }

    // Independent little-endian fixture. First built-in, then custom #0 after a sparse tick jump.
    private static byte[] fixture(int version, boolean optional) {
        ByteBuffer b = ByteBuffer.allocate(256)
            .order(ByteOrder.LITTLE_ENDIAN);
        int count = version == 0 ? 10 : version == 6 ? 20 : 16;
        if (version > 0) b.putShort((short) 0)
            .put((byte) version)
            .put((byte) count);
        if (version == 0 || version >= 3) b.putShort((short) 16);
        b.putShort((short) 2)
            .putInt(3)
            .put(utf("\u97f3"))
            .putInt(0)
            .putInt(0)
            .putInt(0);
        b.putShort((short) 1225)
            .put(new byte[] { 1, 10, 4 });
        b.putInt(23)
            .putInt(24)
            .putInt(25)
            .putInt(26)
            .putInt(27)
            .putInt(1)
            .put((byte) 'a');
        if (version >= 4) b.put(new byte[] { 1, 2, 3, 0 });
        b.put(new byte[] { 1, 0, 1, 0, 0, 45 });
        if (version >= 4) b.put(new byte[] { 97, (byte) 180, -1, -1 });
        b.put(new byte[] { 0, 0, 15, 0, 2, 0, (byte) (optional ? count : 2), 48 });
        if (version >= 4) b.put(new byte[] { 90, 20, 0, 1 });
        b.putInt(0);
        if (optional) {
            for (int i = 0; i < 2; i++) {
                b.putInt(0);
                if (version >= 4) b.put((byte) (i + 1));
                b.put((byte) 80);
                if (version >= 2) b.put((byte) 65);
            }
            b.put((byte) 1)
                .putInt(1)
                .put((byte) 'X')
                .putInt(7)
                .put(utf("s/x.ogg"))
                .put((byte) 41)
                .put((byte) 1);
        }
        return Arrays.copyOf(b.array(), b.position());
    }

    private static void versions() {
        for (int v = 0; v <= 6; v++) {
            byte[] data = fixture(v, true);
            MusicScore s = NBS.decode(data);
            check(s.notes.size() == 2 && s.notes.get(1).instrument == 20 && s.notes.get(1).layer == 1, "custom " + v);
            check(s.timeline.lengthTicks == 16 && s.timeline.timeUs(15) == 1224490, "timing " + v);
            check(s.timeline.loop == (v >= 4) && s.notes.get(0).pitch == (v >= 4 ? -1 : 0), "pitch/loop " + v);
            check(s.layers.get(1).panning == (v >= 2 ? 65 : 100) && s.layers.get(0).locked == (v >= 4), "layer " + v);
            check(
                !s.layers.get(0)
                    .isSolo()
                    && s.layers.get(1)
                        .isSolo() == (v >= 4),
                "solo layer " + v);
            check(s.metadata.blocksRemoved == 27 && s.instruments.get(0).key == 41, "metadata " + v);
            check(NBS.decode(fixture(v, false)).layers.get(0).volume == 100, "optional sections " + v);
            MusicScore round = JSON.decode(JSON.encode(s));
            check(Arrays.equals(NBS.encode(s), NBS.encode(round)), "JSON round trip " + v);
            if (v >= 5)
                check(Arrays.equals(data, NBS.export(round, NbsVersion.of(v), false).bytes), "wire layout " + v);
            rejects(() -> NBS.decode(Arrays.copyOf(data, data.length - 1)));
        }
        byte[] damaged = fixture(6, true);
        Arrays.fill(damaged, 8, 12, (byte) 127);
        rejects(() -> NBS.decode(damaged));
        byte[] truncated = fixture(4, false);
        rejects(() -> NBS.decode(Arrays.copyOf(truncated, truncated.length - 1)));
        rejects(() -> NBS.decode(new byte[MusicLimits.BYTES + 1]));
        rejects(() -> NBS.decode(new byte[] { 0, 0, 7 }));
        String custom = new String(JSON.encode(NBS.decode(fixture(5, true))), StandardCharsets.UTF_8);
        rejects(() -> JSON.decode(utf(custom.replace("s/x.ogg", "../x.ogg"))));
        rejects(() -> JSON.decode(utf(custom.replace("\"instrument\":20", "\"instrument\":21"))));
        rejects(() -> JSON.decode(utf(custom.replace("\"tick\":15", "\"tick\":9999999999999"))));
        rejects(() -> JSON.decode(utf(custom.replace("\"tick\":15", "\"tick\":0,\"tick\":15"))));
        rejects(() -> JSON.decode(utf(custom.replace("\"tempo\":12.25", "\"tempo\":1e999999999"))));
        String huge = new String(new char[6 * MusicLimits.STRING_BYTES + 1]).replace('\0', 'a');
        rejects(() -> JSON.decode(utf(custom.replace("s/x.ogg", huge))));
        rejects(() -> JSON.decode(utf("{\"oth\":" + new String(new char[1000]).replace('\0', '['))));
        lastInstrument(NbsVersion.V5, 240);
        lastInstrument(NbsVersion.V6, 236);
    }

    private static void layerStates() {
        byte[] data = fixture(5, true);
        List<String> warnings = new ArrayList<>();
        MusicScore score = NBS.decodeForPlayback(data, warnings::add);
        check(
            warnings.isEmpty() && score.layers.get(1)
                .isSolo() && !score.layers.get(1).locked,
            "native solo");
        String json = new String(JSON.encode(score), StandardCharsets.UTF_8);
        check(json.contains("\"solo\":true") && !json.contains("\"solo\":false"), "optional solo property");
        check(
            JSON.attach(score, utf(json)).layers.get(1)
                .isSolo(),
            "paired solo");
        rejects(() -> JSON.attach(score, utf(json.replace("\"solo\":true", "\"solo\":false"))));
        rejects(() -> JSON.decode(utf(json.replace("\"locked\":false", "\"locked\":true"))));
        // Only the layer state permits 2; the final custom instrument flag is still boolean.
        data[91] = 3;
        rejects(() -> NBS.decode(data));
        rejects(() -> NBS.decodeForPlayback(data, warnings::add));
        data[91] = 0;
        check(
            !NBS.decode(data).layers.get(0).locked && !NBS.decode(data).layers.get(0)
                .isSolo(),
            "normal layer");
        data[data.length - 1] = 2;
        rejects(() -> NBS.decodeForPlayback(data, warnings::add));
    }

    private static void playbackCompatibility() throws IOException {
        byte[] data = fixture(6, true);
        // First note and layer levels in the v6 fixture, not a production score.
        data[67] = (byte) 250;
        data[68] = (byte) 201;
        data[92] = (byte) 255;
        data[93] = (byte) 254;
        rejects(() -> NBS.decode(data));
        List<String> warnings = new ArrayList<>();
        Path file = Files.createTempFile("oth-compat", ".nbs");
        try {
            Files.write(file, data);
            MusicEntry entry = new MusicEntry(file);
            MusicScore s = entry.loadForPlayback(warnings::add);
            check(
                s.notes.size() == 2 && s.notes.get(0).velocity == 100
                    && s.notes.get(0).panning == 200
                    && s.layers.get(0).volume == 100
                    && s.layers.get(0).panning == 200,
                "playback clamps");
            check(s.notes.get(1).velocity == 90 && s.layers.get(1).volume == 80, "unaffected levels");
            check(
                warnings.size() == 1 && warnings.get(0)
                    .contains("Clamped 4"),
                "one playback warning");
            check(
                Arrays.equals(data, Files.readAllBytes(file)) && MusicCodec.digest(data)
                    .equals(s.nbsSha256),
                "playback keeps original bytes and digest");
            rejects(() -> NBS.decodeForPlayback(Arrays.copyOf(data, data.length - 1), warnings::add));
            data[66] = (byte) 88;
            rejects(() -> NBS.decodeForPlayback(data, warnings::add));
            check(warnings.size() == 1, "no recovery warning on invalid score");
        } finally {
            Files.deleteIfExists(file);
        }
    }

    private static void lastInstrument(NbsVersion version, int count) {
        MusicScore template = NBS.decode(fixture(5, true));
        List<MusicInstrument> custom = new ArrayList<>();
        for (int i = 0; i < count; i++) custom.add(new MusicInstrument("sample" + i, "x.ogg", 45, false));
        NoteEvent last = new NoteEvent(0, 0, 19 + count, 45, 100, 200, Short.MIN_VALUE);
        MusicScore input = new MusicScore(
            template.metadata,
            template.timeline,
            template.layers,
            custom,
            Arrays.asList(last),
            null,
            null);
        MusicScore round = NBS.decode(NBS.export(JSON.decode(JSON.encode(input)), version, false).bytes);
        check(round.notes.get(0).instrument == 19 + count && round.instruments.size() == count, "unsigned ID 255");
        if (version == NbsVersion.V5) rejects(() -> NBS.encode(input));
    }

    private static MusicScore enhanced() throws IOException {
        MusicScore score = ProductionEvents.decode(
            utf("[[0.011,\"Lead\",\"trumpet\",64,0.521,-0.1,0.45]," + "[0.014,\"Lead\",\"bd\",61,0.83,0.3,0.2]]"),
            "check.json");
        check(score.layers.size() == 2 && score.oth.tracks.size() == 1, "chord allocation");
        rejects(() -> NBS.encode(score));
        rejects(() -> NBS.export(score.withEnhancement(null, null), NbsVersion.V5, false));
        check(NBS.export(score, NbsVersion.V5, true).warnings.size() == 2, "loss report");
        MusicScore round = roundTrip(score);
        check(
            round.oth.events.get(0).timeUs == 11000 && round.oth.events.get(0).durationUs == 450000
                && round.oth.events.get(0).pan == -.1
                && round.oth.events.get(0).gain == .521,
            "precise event");
        String original = new String(JSON.encode(round), StandardCharsets.UTF_8);
        rejects(() -> JSON.decode(utf(original.replace("\"layer\":1", "\"layer\":0"))));
        rejects(
            () -> JSON.decode(utf(original.replace("\"durationUs\":450000", "\"durationUs\":9223372036854775807"))));
        return round;
    }

    private static MusicScore roundTrip(MusicScore score) {
        MusicScore base = NBS.decode(NBS.encode(score.withEnhancement(null, null)));
        byte[] side = JSON.encode(score.withEnhancement(score.oth, base.nbsSha256));
        MusicScore loaded = JSON.attach(base, side);
        check(Arrays.equals(side, JSON.encode(loaded)), "enhancement round trip");
        return loaded;
    }

    private static void library(MusicScore score) throws IOException {
        List<String> warnings = new ArrayList<>();
        MusicLibrary library = new MusicLibrary(warnings::add);
        Path root = Files.createTempDirectory("oth-music-check");
        library.index(root);
        Path dir = root.resolve("123Technology/music"), side = dir.resolve("song.json");
        Path nested = Files.createDirectory(dir.resolve("nested"));
        byte[] raw = NBS.encode(score.withEnhancement(null, null));
        Files.write(dir.resolve("song.nbs"), raw);
        Files.write(nested.resolve("ignored.nbs"), raw);
        Files.write(dir.resolve("bad.nbs"), new byte[1]);
        Files.write(dir.resolve("other.json"), JSON.encode(score));
        library.index(root);
        check(
            library.entries()
                .size() == 2 && warnings.isEmpty(),
            "lazy flat index");
        check(
            !library.load("bad")
                .isPresent()
                && library.load("song")
                    .get().oth == null,
            "bad song isolation");
        String json = new String(JSON.encode(score), StandardCharsets.UTF_8);
        for (byte[] invalid : new byte[][] { utf("{"), JSON.encode(score.withEnhancement(score.oth, null)),
            utf(json.replace(score.nbsSha256, MusicCodec.digest(new byte[0]))),
            utf(json.replace("\"key\":43", "\"key\":44")) }) {
            Files.write(side, invalid);
            check(
                library.load("song")
                    .get().oth == null,
                "bad sidecar fallback");
        }
        Files.write(side, JSON.encode(score));
        check(
            library.load("song")
                .get().oth != null && warnings.size() == 5,
            "matched pair");
        check(Arrays.equals(raw, Files.readAllBytes(dir.resolve("song.nbs"))), "source changed");
        for (String file : new String[] { "song.nbs", "song.json", "bad.nbs", "other.json", "nested/ignored.nbs",
            "nested" }) {
            Files.delete(dir.resolve(file));
        }
        Files.delete(dir);
        Files.delete(dir.getParent());
        Files.delete(root);
    }

    private static void broadcast(MusicScore score) throws IOException {
        BroadcastClock clock = new BroadcastClock();
        clock.run(true, 0);
        clock.run(false, 5000000000L);
        check(clock.position(9000000000L) == 5000000, "paused clock");
        clock.seek(800, 9000000000L);
        clock.run(true, 10000000000L);
        check(clock.position(10001000000L) == 1800, "resume offset");
        check(
            BroadcastClock.attenuation(8, 32) == 1 && BroadcastClock.attenuation(20, 32) == .5f
                && BroadcastClock.attenuation(32, 32) == 0,
            "distance gain");
        Path root = Files.createTempDirectory("oth-public-check");
        Path nbs = root.resolve("local.nbs"), side = root.resolve("local.json");
        Files.write(nbs, NBS.encode(score.withEnhancement(null, null)));
        Files.write(side, JSON.encode(score));
        BroadcastSong song = BroadcastSong.read(new MusicEntry(nbs), true)
            .forPublication();
        byte[] wire = song.pack();
        ScoreTransfer stream = new ScoreTransfer(song.id, wire.length);
        try {
            stream.accept(song.id, 1, wire);
            throw new AssertionError("accepted reordered data");
        } catch (IOException expected) {}
        check(!stream.accept(song.id, 0, Arrays.copyOf(wire, 10)), "premature EOF");
        check(stream.accept(song.id, 10, Arrays.copyOfRange(wire, 10, wire.length)), "missing EOF");
        BroadcastSong copy = BroadcastSong.unpack(stream.data, song.id);
        check(
            copy.score.oth.events.size() == 2 && copy.tracks()
                .size() == 1 && copy.score.metadata.source.isEmpty() && copy.forPublication().id.equals(song.id),
            "publication");
        try {
            BroadcastSong.unpack(wire, "wrong");
            throw new AssertionError("accepted invalid digest");
        } catch (IOException expected) {}
        BroadcastCatalog catalog = new BroadcastCatalog(root, ignored -> {});
        catalog.scan();
        UUID owner = UUID.randomUUID();
        check(
            catalog.publish(copy, owner, 1)
                .equals("published"),
            "upload");
        catalog.scan();
        check(
            catalog.publish(copy, owner, 1)
                .equals("duplicate") && catalog.rows.size() == 1,
            "duplicate");
        Path published = catalog.get(song.id).source.file;
        Files.delete(side);
        try {
            catalog.publish(BroadcastSong.read(new MusicEntry(nbs), true), owner, 1);
            throw new AssertionError("quota not enforced");
        } catch (IOException expected) {}
        Files.delete(published.resolveSibling(catalog.get(song.id).source.id + ".json"));
        Files.delete(published);
        Files.delete(published.getParent());
        Files.delete(
            published.getParent()
                .getParent());
        Files.delete(nbs);
        Files.delete(root);
    }

    private static void production(Path root) throws Exception {
        Track[] tracks = MidiSystem.getSequence(
            root.resolve("generate/EVA_B_Noteblock_V3.mid")
                .toFile())
            .getTracks();
        int notes = 0, active = 0;
        for (Track track : tracks) {
            int count = 0;
            for (int i = 0; i < track.size(); i++) {
                if (!(track.get(i)
                    .getMessage() instanceof ShortMessage)) continue;
                ShortMessage msg = (ShortMessage) track.get(i)
                    .getMessage();
                if (msg.getCommand() == ShortMessage.NOTE_ON && msg.getData2() > 0) count++;
            }
            if (count > 0) active++;
            notes += count;
        }
        check(notes == 7402 && active == 10, "V3 baseline");
        System.out.println("V3 MIDI: " + notes + " notes, " + active + " active tracks");
        for (String file : new String[] { "events.json", "events_chamber.json" }) {
            boolean chamber = file.contains("chamber");
            byte[] rows = MusicCodec.read(
                root.resolve("build/evacover/v4")
                    .resolve(file));
            MusicScore score = roundTrip(ProductionEvents.decode(rows, file));
            long instruments = score.notes.stream()
                .mapToInt(n -> n.instrument)
                .distinct()
                .count();
            check(
                score.notes.size() == (chamber ? 9663 : 11358) && instruments == (chamber ? 13 : 20)
                    && score.oth.events.size() == score.notes.size()
                    && score.oth.tracks.size() == 10,
                file);
            System.out.println(file + ": " + score.notes.size() + " events, " + instruments + " instruments");
        }
    }

    public static void main(String[] args) throws Exception {
        versions();
        layerStates();
        playbackCompatibility();
        library(enhanced());
        broadcast(enhanced());
        if (args.length > 0 && !args[0].isEmpty()) production(Paths.get(args[0]));
        System.out.println("Music codec checks passed");
    }
}
