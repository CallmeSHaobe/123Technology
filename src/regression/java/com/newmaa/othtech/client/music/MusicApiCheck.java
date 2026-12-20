package com.newmaa.othtech.client.music;

import static com.newmaa.othtech.client.music.MusicSynthCheck.check;
import static com.newmaa.othtech.client.music.engine.MusicScheduler.BLOCK;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Future;

import com.newmaa.othtech.api.music.LoopMode;
import com.newmaa.othtech.api.music.MusicHandle;
import com.newmaa.othtech.api.music.MusicRequest;
import com.newmaa.othtech.api.music.MusicState;
import com.newmaa.othtech.api.music.OTHMusic;
import com.newmaa.othtech.api.music.OTHScoreResource;
import com.newmaa.othtech.api.music.PerformanceMode;
import com.newmaa.othtech.client.music.engine.LoopRenderer;
import com.newmaa.othtech.client.music.engine.MusicEngine;
import com.newmaa.othtech.client.music.resource.ScoreCache;
import com.newmaa.othtech.client.music.resource.ScoreManifest;
import com.newmaa.othtech.client.music.sample.SampleBank;
import com.newmaa.othtech.client.music.session.MusicSessionManager;
import com.newmaa.othtech.common.music.codec.MusicCodec;
import com.newmaa.othtech.common.music.codec.json.MusicJsonCodec;
import com.newmaa.othtech.common.music.codec.nbs.NbsCodec;
import com.newmaa.othtech.common.music.registry.OTHScores;
import com.newmaa.othtech.common.music.registry.ScoreDefinition;
import com.newmaa.othtech.common.music.score.MusicScore;
import com.newmaa.othtech.common.music.score.TempoMap;

public final class MusicApiCheck {

    private static final OTHScoreResource A = OTHScoreResource.of("test:short/a");
    private static final OTHScoreResource B = OTHScoreResource.of("test:short/b");

    public static void main(String[] args) throws Exception {
        check(
            OTHMusic.playBackground(A)
                .getState() == MusicState.STOPPED,
            "dedicated server");
        formats();
        loops();
        sessions();
        switches();
        ross();
        System.out.println("Music API checks passed");
    }

    private static void reject(Runnable operation) {
        try {
            operation.run();
            throw new AssertionError("Expected rejection");
        } catch (IllegalArgumentException expected) {}
    }

    private static void formats() throws Exception {
        for (String id : Arrays.asList("test:../file", "test:/absolute", "file:///music", "test:a//b", "test:C:/a"))
            reject(() -> OTHScoreResource.of(id));
        ScoreManifest manifest = new ScoreManifest();
        manifest.overlay("test", "{\"short/a\":{\"volume\":0.4}}".getBytes(StandardCharsets.UTF_8));
        manifest.overlay("test", "{\"short/a\":{\"volume\":0.8}}".getBytes(StandardCharsets.UTF_8));
        check(
            manifest.resolve(
                MusicRequest.builder(A)
                    .build()).volume
                == .8f,
            "pack priority");
        check(
            manifest.resolve(
                MusicRequest.builder(A)
                    .volume(.5f)
                    .build()).volume
                == .5f,
            "request priority");
        MusicScore score = MusicSynthCheck.score(45);
        NbsCodec codec = new NbsCodec();
        byte[] base = codec.encode(score.withEnhancement(null, null));
        MusicJsonCodec json = new MusicJsonCodec();
        byte[] side = json.encode(
            codec.decode(base)
                .withEnhancement(score.oth, MusicCodec.digest(base)));
        ScoreCache cache = new ScoreCache();
        List<String> warnings = new ArrayList<>();
        check(cache.decode(A, base, null, warnings::add).oth == null, "plain NBS");
        check(cache.decode(A, null, json.encode(score), warnings::add).oth != null, "standalone JSON");
        check(cache.decode(A, base, side, warnings::add).oth != null && warnings.isEmpty(), "paired score");
        check(cache.decode(A, base, new byte[0], warnings::add).oth == null, "broken JSON");
        byte[] other = codec.encode(
            MusicSynthCheck.score(50)
                .withEnhancement(null, null));
        check(cache.decode(A, other, side, warnings::add).oth == null, "stale digest");
        byte[] conflict = json.encode(
            codec.decode(other)
                .withEnhancement(score.oth, MusicCodec.digest(base)));
        check(cache.decode(A, base, conflict, warnings::add).oth == null && warnings.size() == 3, "base conflict");
        reject(() -> cache.decode(A, new byte[0], side, warnings::add));
        reject(() -> cache.decode(A, null, null, warnings::add));
        for (int i = 0; i < 8; i++) cache.decode(OTHScoreResource.of("test:x" + i), base, null, warnings::add);
        check(cache.get(A) == null, "LRU eviction");
    }

    private static void loops() {
        MusicScore s = MusicSynthCheck.score(45);
        MusicScore loop = new MusicScore(
            s.metadata,
            new TempoMap(1000, 20, true, 2, 5),
            s.layers,
            s.instruments,
            s.notes,
            null,
            null);
        MusicEngine engine = new MusicEngine(loop, new SampleBank(), false, 32);
        float[] block = new float[2 * BLOCK];
        LoopRenderer finite = new LoopRenderer(engine, 11, LoopMode.SCORE, 0);
        long frames = 0;
        for (int n; (n = finite.render(block)) > 0;) {
            frames += n;
            check(frames <= 220500, "finite loop terminates");
        }
        check(frames == 88200 - 11 + 2 * 66150 && finite.position(frames) == 88200, "finite loop frame count");
        LoopRenderer infinite = new LoopRenderer(engine, 88193, LoopMode.FOREVER, 0);
        check(infinite.render(block) == 7 && infinite.render(block) == BLOCK, "partial block");
        check(
            infinite.position(6) == 88199 && infinite.position(7) == 22050 && infinite.passes(7) == 1,
            "loop transport");
        check(engine.position == 22050 + BLOCK, "loop start frame");
        LoopRenderer once = new LoopRenderer(engine, 88199, LoopMode.NONE, 0);
        check(once.render(block) == 1 && once.render(block) == 0, "no loop");
    }

    private static final class Fake implements MusicSessionManager.Backend, MusicSessionManager.Output {

        CompletableFuture<MusicEngine> future;
        MusicEngine engine;
        long frame;
        float gain;
        int opens, closes, failures;
        boolean paused, lost, ready = true;

        @Override
        public ScoreDefinition definition(MusicRequest request) {
            ScoreDefinition d = ScoreDefinition.DEFAULT.resolve(request);
            return new ScoreDefinition(d.source, d.mode, d.loop, d.volume, d.fadeInMs, 100);
        }

        @Override
        public Future<MusicEngine> load(OTHScoreResource id, ScoreDefinition definition) {
            return future = new CompletableFuture<>();
        }

        void complete() {
            future.complete(new MusicEngine(MusicSynthCheck.score(45), new SampleBank(), true, 32));
        }

        @Override
        public MusicSessionManager.Output open(MusicEngine engine, long from, LoopMode loop, long completed) {
            opens++;
            this.engine = engine;
            frame = from;
            return this;
        }

        @Override
        public void failed(OTHScoreResource id, Exception error) {
            failures++;
        }

        @Override
        public boolean ready() {
            return ready;
        }

        @Override
        public boolean lost() {
            return lost;
        }

        @Override
        public boolean tick(float volume) {
            gain = volume;
            frame += 441;
            return false;
        }

        @Override
        public void pause(boolean value) {
            paused = value;
        }

        @Override
        public long position() {
            return frame;
        }

        @Override
        public long passes() {
            return 0;
        }

        @Override
        public void close() {
            closes++;
        }
    }

    private static void sessions() {
        Fake f = new Fake();
        MusicSessionManager manager = new MusicSessionManager(f);
        OTHMusic.installClient(manager);
        MusicHandle a = OTHMusic.playBackground(A);
        check(a == OTHMusic.playBackground(OTHScoreResource.of(A.toString())), "deduplication");
        Future<?> stale = f.future;
        manager.reload();
        check(stale.isCancelled() && f.opens == 0, "old loader cancelled");
        a.setTrackGain("a", 2);
        a.setTrackMuted("a", true);
        f.complete();
        f.ready = false;
        manager.tick(false, 1, 0);
        check(a.getState() == MusicState.BUFFERING && !OTHMusic.isPlaying(A), "prebuffer");
        f.ready = true;
        manager.tick(false, 1, 10);
        check(f.engine.mixer.channels[0].mute && f.engine.mixer.channels[0].gain == 1.5f, "logical track ID");
        a.setTrackMuted("a", false);
        a.pause();
        manager.tick(false, 1, 20);
        check(f.paused && a.getPositionUs() == 10000 && !f.engine.mixer.channels[0].mute, "pause");
        a.resume();
        manager.tick(false, 0, 30);
        manager.tick(true, 1, 40);
        check(a.getPositionUs() == 10000, "muted and paused clocks");
        manager.tick(false, 1, 50);
        check(!f.paused && a.getPositionUs() == 20000, "resume");
        a.seekUs(1000000);
        manager.tick(false, 1, 60);
        check(a.getPositionUs() == 1010000 && f.closes == 1, "seek clears output");
        manager.reload();
        f.complete();
        manager.tick(false, 1, 70);
        check(a.getPositionUs() == 1020000 && f.engine.mixer.channels[0].gain == 1.5f, "reload");
        MusicHandle bad = OTHMusic.playBackground(B);
        f.future.completeExceptionally(new IllegalStateException("deliberate failed replacement"));
        manager.tick(false, 1, 80);
        check(bad.getState() == MusicState.FAILED && f.failures == 1 && OTHMusic.isPlaying(A), "failed switch");
        a.stop(100);
        manager.tick(false, 1, 130);
        check(f.gain == .5f, "fade");
        manager.tick(false, 1, 180);
        check(a.getState() == MusicState.STOPPED && f.closes == f.opens, "stop releases output");
        MusicHandle next = OTHMusic.playBackground(A);
        a.stop();
        f.complete();
        manager.tick(false, 1, 190);
        check(next != a && OTHMusic.isPlaying(A), "stale handle");
        f.lost = true;
        manager.tick(false, 1, 200);
        check(next.getState() == MusicState.BUFFERING, "source eviction");
        f.lost = false;
        manager.tick(false, 1, 210);
        check(next.getPositionUs() == 30000 && OTHMusic.isPlaying(A), "rebind at listener clock");
        manager.clear();
        check(f.opens == f.closes, "disconnect releases output");
    }

    private static void switches() {
        Fake f = new Fake();
        MusicSessionManager manager = new MusicSessionManager(f);
        MusicHandle a = manager.play(
            MusicRequest.builder(A)
                .build());
        f.complete();
        manager.tick(false, 1, 0);
        MusicHandle b = manager.play(
            MusicRequest.builder(B)
                .build());
        b.pause();
        f.complete();
        manager.tick(false, 1, 50);
        check(b.getState() == MusicState.PAUSED && a.getState() == MusicState.PLAYING, "paused replacement");
        b.resume();
        manager.tick(false, 1, 100);
        check(a.getState() == MusicState.FADING_OUT && f.gain == .5f, "replacement fade");
        b.stop();
        manager.tick(false, 1, 150);
        check(a.getState() == MusicState.PLAYING && f.gain == 1, "cancel replacement during fade");
        b = manager.play(
            MusicRequest.builder(B)
                .build());
        f.complete();
        manager.tick(false, 1, 200);
        manager.reload();
        check(a.getState() == MusicState.LOADING && b.getState() == MusicState.LOADING, "reload during switch");
        f.complete();
        manager.tick(false, 1, 250);
        check(manager.isPlaying(B) && a.getState() == MusicState.STOPPED, "successful takeover");
        manager.clear();
        check(f.opens == f.closes, "switch cleanup");
    }

    private static void ross() throws Exception {
        Path root = Paths.get("src/main/resources/assets/123technology");
        ScoreManifest manifest = new ScoreManifest();
        manifest.overlay("123technology", MusicCodec.read(root.resolve("scores.json")));
        OTHScoreResource id = OTHScores.ROSS_THEME;
        ScoreDefinition d = manifest.resolve(
            MusicRequest.builder(id)
                .build());
        check(
            d.mode == PerformanceMode.ENHANCED_PREFERRED && d.loop == LoopMode.FOREVER
                && d.fadeInMs == 1000
                && d.fadeOutMs == 1500
                && d.volume == 1,
            "Ross definition");
        byte[] nbs = MusicCodec.read(root.resolve("scores/" + id.path + ".nbs"));
        byte[] json = MusicCodec.read(root.resolve("scores/" + id.path + ".json"));
        MusicScore s = new ScoreCache().decode(id, nbs, json, warning -> { throw new AssertionError(warning); });
        check(
            nbs[2] == 6 && s.notes.size() == 9663
                && s.layers.size() == 34
                && s.timeline.tempo == 20
                && s.notes.stream()
                    .map(n -> n.instrument)
                    .distinct()
                    .count() == 13,
            "V4.1 base");
        check(
            s.oth.events.size() == 9663 && s.oth.durationUs == 473440658
                && s.oth.effects.sustain
                && s.oth.effects.compression
                && s.oth.effects.reverb == .218
                && "V4.1".equals(s.oth.effects.preset),
            "V4.1 enhancement");
        boolean full = System.getProperty("musicSamples") != null;
        MusicEngine engine = new MusicEngine(s, full ? MusicRender.bank(s) : new SampleBank(), true, 128);
        check(
            engine.schedule.length == 20878733 && engine.schedule.trackIds.size() == 10
                && engine.schedule.trackIds.containsAll(
                    Arrays
                        .asList("Lead", "Choir", "Echo", "Piano", "Bass", "Guitar", "Strings", "Kick", "Snare", "Hat")),
            "V4.1 arrangement");
        if (!full) return;
        LoopRenderer renderer = new LoopRenderer(engine, 0, LoopMode.FOREVER, 0);
        float[] data = new float[2 * BLOCK];
        long start = System.nanoTime();
        for (int pass = 1; pass <= 2; pass++) {
            long frames = 0;
            double sum = 0, peak = 0;
            while (frames < engine.schedule.length) {
                int count = renderer.render(data);
                check(count > 0, "continuous render");
                frames += count;
                for (int i = 0; i < 2 * count; i++) {
                    peak = Math.max(peak, Math.abs(data[i]));
                    sum += data[i] * data[i];
                }
            }
            check(
                frames == engine.schedule.length && engine.stolen == 0
                    && engine.triggered == pass * 9663
                    && peak < 1
                    && sum > 0,
                "full cycle");
            if (System.getProperty("assets") != null) check(engine.degraded == 0, "missing samples");
            System.out.printf(
                "Ross #%d: %d frames, peak %.4f, RMS %.2f dBFS, voices %d, stolen %d, degraded %d%n",
                pass,
                frames,
                peak,
                10 * Math.log10(sum / (2 * frames)),
                engine.peakVoices,
                engine.stolen,
                engine.degraded);
        }
        System.out.printf("Ross synthesis speed: %.2fx%n", 2 * 473.440658e9 / (System.nanoTime() - start));
    }
}
