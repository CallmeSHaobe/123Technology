package com.newmaa.othtech.client.music;

import static com.newmaa.othtech.client.music.engine.MusicScheduler.BLOCK;
import static com.newmaa.othtech.client.music.engine.MusicScheduler.RATE;
import static com.newmaa.othtech.client.music.engine.MusicScheduler.frame;
import static java.util.Collections.emptyList;
import static java.util.Collections.singletonList;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import com.newmaa.othtech.client.music.engine.MusicEngine;
import com.newmaa.othtech.client.music.engine.MusicMixer;
import com.newmaa.othtech.client.music.portable.MusicPlaylist;
import com.newmaa.othtech.client.music.portable.MusicPreferences;
import com.newmaa.othtech.client.music.sample.InstrumentSample;
import com.newmaa.othtech.client.music.sample.SampleBank;
import com.newmaa.othtech.client.music.sample.SampleResolver;
import com.newmaa.othtech.client.music.sample.VanillaAssetDownloader;
import com.newmaa.othtech.common.ModConfigDirectory;
import com.newmaa.othtech.common.music.codec.json.MusicEnhancement;
import com.newmaa.othtech.common.music.device.MusicDeviceState;
import com.newmaa.othtech.common.music.device.PortablePlayerPower;
import com.newmaa.othtech.common.music.registry.MusicEntry;
import com.newmaa.othtech.common.music.score.MusicEffects;
import com.newmaa.othtech.common.music.score.MusicInstrument;
import com.newmaa.othtech.common.music.score.MusicLayer;
import com.newmaa.othtech.common.music.score.MusicMetadata;
import com.newmaa.othtech.common.music.score.MusicScore;
import com.newmaa.othtech.common.music.score.MusicTrack;
import com.newmaa.othtech.common.music.score.NoteEvent;
import com.newmaa.othtech.common.music.score.TempoMap;

final class MusicSynthCheck {

    static void check(boolean ok, String name) {
        if (!ok) throw new AssertionError(name);
    }

    static MusicScore score(int key) {
        MusicEnhancement fx = new MusicEnhancement(
            2000000,
            singletonList(new MusicTrack("a", "Lead", singletonList(0))),
            singletonList(new MusicEnhancement.Event(1, 0, 123456, 1400000, .5, -1)),
            new MusicEffects(true, 0, false, ""),
            440,
            emptyList());
        return new MusicScore(
            new MusicMetadata("test", "", "", "", false, 1, 4, 0, 0, 0, 0, 0, ""),
            new TempoMap(1000, 20, false, 0, 0),
            singletonList(new MusicLayer(0, "layer", false, 50, 100)),
            emptyList(),
            singletonList(new NoteEvent(1, 0, 0, key, 100, 100, 0)),
            fx,
            null);
    }

    private static void configuration() throws Exception {
        Path config = Files.createTempDirectory("oth-player");
        Path legacy = config.resolve("123technology");
        Path root = ModConfigDirectory.root(config);
        Files.createDirectories(legacy.resolve("music-player"));
        Files.createDirectories(legacy.resolve("music-cache"));
        Files.createDirectories(legacy.resolve("music"));
        byte[] saved = "{\"volume\":0.35}".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        Files.write(legacy.resolve("music-player/settings.json"), saved);
        Files.createFile(legacy.resolve("music/song.nbs"));
        ModConfigDirectory.prepareMusic(config);
        Path dir = root.resolve("music-player");
        MusicPreferences.initialize(dir);
        ModConfigDirectory.prepareMusic(config);
        MusicPreferences.initialize(dir);
        try (java.util.stream.Stream<Path> paths = Files.list(config)) {
            check(
                paths.anyMatch(
                    p -> p.getFileName()
                        .toString()
                        .equals("123Technology")),
                "config directory case");
        }
        check(Arrays.equals(saved, Files.readAllBytes(dir.resolve("settings.json"))), "existing settings preserved");
        check(
            Files.isRegularFile(root.resolve("music/song.nbs")) && Files.isDirectory(root.resolve("music-cache")),
            "legacy music");
        for (String name : new String[] { "preferences.json", "playlists.json" }) {
            check(Files.size(dir.resolve(name)) > 0, "default " + name);
            Files.delete(dir.resolve(name));
        }
        for (String name : new String[] { "settings.json", "instruments/custom", "instruments" })
            Files.delete(dir.resolve(name));
        for (String name : new String[] { "music/song.nbs", "music", "music-cache", "music-player" })
            Files.delete(root.resolve(name));
        Files.delete(root);
        Files.deleteIfExists(legacy);
        Files.delete(config);
    }

    private static void customInstruments(Path dir, byte[] wav) {
        MusicScore base = score(45);
        MusicScore song = new MusicScore(
            base.metadata,
            base.timeline,
            base.layers,
            Arrays.asList(
                new MusicInstrument("Tempo Changer", "", 45, false),
                new MusicInstrument("Effect", "minecraft/test/hit.ogg", 45, false)),
            Arrays.asList(
                new NoteEvent(0, 0, 20, 45, 100, 100, 300),
                new NoteEvent(5, 0, 20, 45, 100, 100, 0),
                new NoteEvent(10, 0, 20, 45, 100, 100, -150),
                new NoteEvent(11, 0, 21, 45, 100, 100, 0)),
            null,
            null);
        check(
            song.timeline.timeUs(10) == 500000 && song.timeline.timeUs(11) == 600000
                && song.timeline.timeUs(20) == 1500000
                && base.timeline.timeUs(20) == 2000000,
            "tempo map");
        SampleResolver resolver = new SampleResolver(dir, null, (domain, path) -> {
            if (path.startsWith("sounds/note/")) return null;
            check(domain.equals("minecraft") && path.equals("sounds/test/hit.ogg"), "vanilla sound path");
            return wav;
        }, null);
        check(!resolver.hasMissingCustom(song, new int[] { 21 }), "custom sound index");
        SampleBank bank = resolver.resolve(song);
        check(bank.get(21).id == 21 && bank.get(20).id != 20, "custom resource playback");
        MusicEngine engine = new MusicEngine(song, bank, false, 32);
        float[] out = new float[BLOCK * 2];
        engine.seek(frame(600000) - 1);
        engine.render(out);
        check(
            engine.schedule.length == frame(1500000) && engine.triggered == 1
                && engine.degraded == 0
                && out[0] == 0
                && out[2] > 0,
            "tempo control is silent, event scheduled after change");
    }

    private static void denseMix() {
        MusicScore base = score(45);
        List<MusicLayer> layers = new ArrayList<>();
        List<NoteEvent> notes = new ArrayList<>();
        for (int i = 0; i < 33; i++) {
            layers.add(new MusicLayer(i, "", i == 0, i == 1, 100, 100));
            notes.add(new NoteEvent(0, i, 0, 45, i == 32 ? 0 : 100, 100, 0));
            if (i < 32) notes.add(new NoteEvent(1, i, 1, 45, 100, 100, 0));
        }
        TempoMap time = new TempoMap(4300, 4, false, 0, 0);
        MusicScore song = new MusicScore(base.metadata, time, layers, emptyList(), notes, null, null);
        float[] tone = new float[8192], out = new float[BLOCK * 2];
        Arrays.fill(tone, .01f);
        SampleBank bank = new SampleBank();
        bank.put(new InstrumentSample(tone, RATE, 0, "constant"));
        bank.put(new InstrumentSample(new float[tone.length], RATE, 1, "silent"));
        MusicEngine cut = new MusicEngine(song, bank, false, 32);
        cut.render(out);
        check(Math.abs(out[0] - .32f) < .0001, "all 32 voices play at unity gain despite editor lock and solo");
        cut.render(out);
        int attack = (int) frame(time.timeUs(1)) - BLOCK;
        check(
            cut.stolen == 32 && Math.abs(out[2 * attack] - .32f) < .0001
                && Math.abs(out[2 * (attack + 64)] - .16f) < .0001
                && out[2 * (attack + 128)] == 0,
            "stolen tails span preview boundary; zero velocity does not steal");

        float[] chord = new float[tone.length];
        Arrays.fill(chord, .25f);
        bank.put(new InstrumentSample(chord, RATE, 1, "loud"));
        MusicEngine loud = new MusicEngine(song, bank, false, 32);
        int frames = 0;
        float previous = 0;
        for (int n; (n = loud.render(out)) > 0;) {
            for (int i = 0; i < n; i++, frames++) {
                float v = out[2 * i];
                check(v >= 0 && v <= .88001f && v == out[2 * i + 1], "linked dense peak limit");
                if (frames == BLOCK - 1) check(v < .05f, "pre-attenuate across block boundary");
                if (frames == BLOCK) check(Math.abs(v - previous) < .002f, "continuous limiter ramp");
                if (frames == BLOCK + attack) check(v > .87f, "peak not delayed");
                previous = v;
            }
        }
        check(frames == frame(time.timeUs(4)) && loud.position == frames, "partial final preview");
        loud.seek(0);
        loud.render(out);
        loud.seek(0);
        loud.render(out);
        check(Math.abs(out[0] - .32f) < .0001, "seek clears preview, tails and limiter gain");
        byte[] pcm = new byte[4];
        MusicEngine.pcm(new float[] { 2, -2 }, 1, pcm);
        check(Arrays.equals(pcm, new byte[] { -1, 127, 1, -128 }), "PCM saturates instead of wrapping");
    }

    static void run() throws Exception {
        denseMix();
        configuration();
        MusicPreferences prefs = new MusicPreferences();
        check(!prefs.enabled("abc", "123"), "standard first");
        prefs.enhanced.add("abc:123");
        check(
            prefs.enabled("abc", "123") && !prefs.enabled("abc", "124")
                && !prefs.enabled("def", "123")
                && !prefs.enabled("abc", ""),
            "pair opt-in");
        MusicPlaylist list = new MusicPlaylist();
        list.queue.addAll(Arrays.asList("b", "missing", "a"));
        check(
            list.next(Arrays.asList("a", "b"), "b", 1, true)
                .equals("a") && list.next(Arrays.asList("a", "b"), "a", 1, true) == null,
            "queue");
        list.mode = 2;
        check(
            list.next(Arrays.asList("a", "b"), "a", 1, true)
                .equals("b"),
            "repeat list");
        MusicPlaylist manual = new MusicPlaylist();
        List<String> library = Arrays.asList("a", "b", "c");
        check(
            "a".equals(manual.next(library, "", 1, false)) && "c".equals(manual.next(library, "", -1, false)),
            "first hotkey without a selected song");
        manual.queue.addAll(Arrays.asList("c", "missing", "a", "b"));
        check(
            "c".equals(manual.next(library, "b", 1, false)) && "b".equals(manual.next(library, "c", -1, false)),
            "manual queue wrap in both directions");
        manual.mode = 1;
        check(
            "a".equals(manual.next(library, "c", 1, false)) && "c".equals(manual.next(library, "a", -1, false))
                && "c".equals(manual.next(library, "c", 1, true)),
            "manual skip overrides repeat one");
        MusicDeviceState device = new MusicDeviceState(UUID.randomUUID(), 9);
        check(
            device.matches(device.id, 9) && !device.matches(UUID.randomUUID(), 9) && !device.matches(device.id, 8),
            "device lease");
        PortablePlayerPower power = device.power;
        for (int i = 0; i < 10; i++) check(power.tick(100, false) == 0, "loading");
        power.heartbeat();
        int paid = 0;
        for (int i = 0; i < 27; i++) paid += power.tick(100, false);
        check(paid == 20 && power.flush() == 7 && power.flush() == 0, "partial settlement");
        check(power.tick(0, false) == 0 && power.tick(1, false) == 1, "depletion");
        for (int i = 0; i < 66; i++) check(power.tick(100, true) == 0, "creative");
        check(power.expired(), "lost heartbeat");
        MusicMixer mix = new MusicMixer(3);
        mix.channels[0].solo = mix.channels[2].solo = true;
        prefs.mixes.put("abc", mix.channels);
        MusicMixer restored = new MusicMixer(3);
        prefs.apply("abc", restored);
        check(restored.channels[0].solo && restored.channels[2].solo && !restored.channels[1].solo, "multi solo");
        SampleBank bank = new SampleBank();
        float[] sine = new float[RATE];
        for (int i = 0; i < sine.length; i++) sine[i] = (float) Math.cos(i * 2 * Math.PI * 440 / RATE);
        for (int i = 0; i < 20; i++) {
            bank.put(new InstrumentSample(sine, RATE, i, "test"));
            check(bank.get(i).id == i, "id " + i);
        }
        float[] data = new float[BLOCK * 2];
        for (int k : new int[] { 33, 45, 57 }) {
            MusicEngine e = new MusicEngine(score(k), bank, false, 128);
            int first = -1, cross = 0;
            float last = 0;
            for (int n; (n = e.render(data)) != 0;) for (int i = 0; i < n; i++) {
                float v = data[i * 2];
                check(v == data[i * 2 + 1], "center");
                if (first < 0 && Math.abs(v) > .01) first = (int) e.position - n + i;
                if (last < 0 && v >= 0 && e.position - n + i < 4410 + 22050) cross++;
                last = v;
            }
            check(
                first == 4410 && Math.abs(cross - (220 * Math.pow(2, (k - 45) / 12.))) <= 1,
                "pitch/time " + k + " " + cross);
        }
        MusicEngine e = new MusicEngine(score(45), bank, true, 32);
        e.seek(frame(123456) - 1);
        e.render(data);
        check(data[0] == 0 && data[2] > .5 && data[3] == 0, "enhanced start/pan");
        e.seek(frame(1300000));
        e.render(data);
        check(max(data) > .001, "seek into sustain");
        e.mixer.channels[0].mute = true;
        e.render(data);
        e.render(data);
        check(max(data) == 0, "mute");
        e.mixer.reset();
        e.render(data);
        check(max(data) > .001, "reset");
        new VanillaAssetDownloader(Paths.get("build/music/test"))
            .fill(singletonList(0), () -> false, i -> { throw new AssertionError(); });
        check(new SampleBank().get(19).id == -1, "offline fallback");
        SampleBank fallback = new SampleBank();
        fallback.put(new InstrumentSample(sine, RATE, 0, "test"));
        check(fallback.get(16).id == 0 && fallback.get(20).id == 0, "fallback chain");
        Path dir = Files.createTempDirectory("music-check");
        try {
            Path index = dir.resolve("music-cache/vanilla/26.1/30.json");
            Files.createDirectories(index.getParent());
            Files.write(index, new byte[548591]);
            check(new VanillaAssetDownloader(dir).cachedIndex() == null, "corrupt index");
            new VanillaAssetDownloader(dir).clear();
            check(!Files.exists(index), "cache clear");
            byte[] wav = java.nio.ByteBuffer.allocate(48)
                .order(java.nio.ByteOrder.LITTLE_ENDIAN)
                .putInt(0x46464952)
                .putInt(40)
                .putInt(0x45564157)
                .putInt(0x20746d66)
                .putInt(16)
                .putInt(65537)
                .putInt(44100)
                .putInt(88200)
                .putInt(1048578)
                .putInt(0x61746164)
                .putInt(4)
                .putInt(16384)
                .array();
            check(InstrumentSample.decode(wav, 0, "test").data[0] == .5f, "PCM WAV");
            customInstruments(dir, wav);
        } finally {
            for (String path : new String[] { "music-cache/vanilla/26.1", "music-cache/vanilla", "music-cache", "" })
                Files.deleteIfExists(dir.resolve(path));
        }
        String root = System.getProperty("musicSamples");
        if (root != null) for (boolean chamber : new boolean[] { true, false }) {
            MusicScore s = new MusicEntry(Paths.get(root, "build/music", chamber ? "EVA_B.nbs" : "EVA_B_V4.nbs"))
                .load(System.err::println);
            check(
                s.notes.stream()
                    .map(n -> n.instrument)
                    .distinct()
                    .count() == (chamber ? 13 : 20),
                "instruments");
            MusicEngine full = new MusicEngine(s, MusicRender.bank(s), true, 128);
            MusicRender.render(full, new java.io.OutputStream() {

                public void write(int n) {}

                public void write(byte[] b, int from, int n) {}
            }, false);
            check(
                full.triggered == (chamber ? 9663 : 11358) && full.schedule.tracks.size() == 10
                    && full.position == 20878733,
                "production");
            if (System.getProperty("assets") != null) check(full.degraded == 0, "missing production samples");
        }
        System.out.println("Music synthesis checks passed");
    }

    private static float max(float[] data) {
        float peak = 0;
        for (float v : data) peak = Math.max(peak, Math.abs(v));
        return peak;
    }
}
