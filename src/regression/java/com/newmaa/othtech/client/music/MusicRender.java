package com.newmaa.othtech.client.music;

import static com.newmaa.othtech.client.music.engine.MusicScheduler.BLOCK;
import static com.newmaa.othtech.client.music.engine.MusicScheduler.RATE;

import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Objects;

import com.newmaa.othtech.client.music.engine.MusicEngine;
import com.newmaa.othtech.client.music.sample.InstrumentSample;
import com.newmaa.othtech.client.music.sample.SampleBank;
import com.newmaa.othtech.client.music.sample.SampleResolver;
import com.newmaa.othtech.client.music.sample.VanillaAssetDownloader;
import com.newmaa.othtech.common.ModConfigDirectory;
import com.newmaa.othtech.common.music.registry.MusicEntry;
import com.newmaa.othtech.common.music.score.MusicScore;

public final class MusicRender {

    private static final Path ROOT = ModConfigDirectory.root(Paths.get("config"));

    static SampleBank bank(MusicScore score) {
        String assets = System.getProperty("assets");
        return new SampleResolver(
            Paths.get(
                System.getProperty(
                    "samples",
                    ROOT.resolve("music-player/instruments")
                        .toString())),
            assets == null ? null : Paths.get(assets),
            null,
            new VanillaAssetDownloader(ROOT)).resolve(score);
    }

    public static void main(String[] args) throws Exception {
        if (args[0].equals("musicSynthCheck")) {
            MusicSynthCheck.run();
            return;
        }
        boolean info = args[0].equals("musicSampleInfo");
        MusicScore score = info ? null
            : new MusicEntry(Paths.get(Objects.requireNonNull(System.getProperty("input"), "-Pinput required")))
                .loadForPlayback(System.err::println);
        SampleBank bank = bank(score);
        for (int i = 0; i < 20 + (info ? 0 : score.instruments.size()); i++) {
            if (!info && score.isTempoChanger(i)) continue;
            InstrumentSample s = bank.get(i);
            System.out.printf(
                "%2d %-22s %s %s%n",
                i,
                i < 20 ? SampleResolver.name(i) : score.instruments.get(i - 20).name,
                s.source,
                s.id == i ? "" : "fallback #" + s.id);
        }
        if (info) return;
        boolean enhanced = Boolean.getBoolean("enhanced");
        if (enhanced && score.oth == null) throw new IOException("Missing valid enhancement");
        MusicEngine engine = new MusicEngine(score, bank, enhanced, Integer.getInteger("polyphony", 128));
        select(engine, "mute", true);
        select(engine, "solo", false);
        Path file = Paths.get(Objects.requireNonNull(System.getProperty("output"), "-Poutput required"))
            .toAbsolutePath();
        if (!file.toString()
            .toLowerCase(Locale.ROOT)
            .endsWith(".wav")) throw new IOException("Expected .wav output");
        Files.createDirectories(file.getParent());
        if (!Boolean.getBoolean("overwrite") && Files.exists(file))
            throw new FileAlreadyExistsException(file.toString());
        Path tmp = Files.createTempFile(file.getParent(), "render-", ".tmp");
        try {
            try (OutputStream out = new BufferedOutputStream(Files.newOutputStream(tmp))) {
                render(engine, out, Boolean.getBoolean("float"));
            }
            if (Boolean.getBoolean("overwrite")) Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            else Files.move(tmp, file);
        } finally {
            Files.deleteIfExists(tmp);
        }
    }

    private static void select(MusicEngine e, String key, boolean mute) {
        for (String name : System.getProperty(key, "")
            .split(","))
            if (!name.trim()
                .isEmpty()) {
                    boolean found = false;
                    for (int i = 0; i < e.schedule.tracks.size(); i++) if (e.schedule.tracks.get(i)
                        .equalsIgnoreCase(name.trim())) {
                            if (mute) e.mixer.channels[i].mute = true;
                            else e.mixer.channels[i].solo = true;
                            found = true;
                        }
                    if (!found) throw new IllegalArgumentException(
                        "Unknown track " + name + "; available: " + e.schedule.tracks);
                }
    }

    static void render(MusicEngine e, OutputStream out, boolean fp) throws IOException {
        int size = fp ? 8 : 4;
        long length = e.schedule.length * size;
        if (length > 0xffffffffL - 36) throw new IOException("WAV exceeds RIFF limit");
        ByteBuffer b = ByteBuffer.allocate(BLOCK * size)
            .order(ByteOrder.LITTLE_ENDIAN);
        b.putInt(0x46464952)
            .putInt((int) (36 + length))
            .putInt(0x45564157)
            .putInt(0x20746d66)
            .putInt(16)
            .putShort((short) (fp ? 3 : 1))
            .putShort((short) 2)
            .putInt(RATE)
            .putInt(RATE * size)
            .putShort((short) size)
            .putShort((short) (size * 4))
            .putInt(0x61746164)
            .putInt((int) length);
        out.write(b.array(), 0, 44);
        float[] buf = new float[BLOCK * 2];
        float peak = 0;
        double power = 0;
        long before = System.nanoTime();
        for (int n; (n = e.render(buf)) > 0;) {
            b.clear();
            for (int i = 0; i < n * 2; i++) {
                peak = Math.max(peak, Math.abs(buf[i]));
                power += buf[i] * buf[i];
                if (fp) b.putFloat(buf[i]);
            }
            if (!fp) MusicEngine.pcm(buf, n, b.array());
            out.write(b.array(), 0, n * size);
        }
        double t = (System.nanoTime() - before) / 1e9;
        System.out.printf(
            Locale.ROOT,
            "frames=%d events=%d tracks=%d voices=%d stolen=%d fallback=%d peak=%.5f RMS=%.2f dBFS time=%.2fs speed=%.1fx%n",
            e.position,
            e.triggered,
            e.schedule.tracks.size(),
            e.peakVoices,
            e.stolen,
            e.degraded,
            peak,
            10 * Math.log10(power / (e.position * 2)),
            t,
            e.position / RATE / t);
    }
}
