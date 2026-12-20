package com.newmaa.othtech.client.music.output;

import static com.newmaa.othtech.client.music.engine.MusicScheduler.BLOCK;
import static com.newmaa.othtech.client.music.engine.MusicScheduler.RATE;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;

import com.newmaa.othtech.api.music.LoopMode;
import com.newmaa.othtech.client.music.engine.LoopRenderer;
import com.newmaa.othtech.client.music.engine.MusicEngine;
import com.newmaa.othtech.client.radio.GameRadioOutput;

import paulscode.sound.SoundSystem;

public final class MusicPcmOutput {

    public final GameRadioOutput output;
    private final Future<?> worker;
    private final long length;
    private final LoopRenderer renderer;
    private volatile boolean finished;
    public volatile Exception error;
    public final float[] bands = new float[32];
    public boolean started;
    private long played;
    private int idle;

    public MusicPcmOutput(SoundSystem sound, MusicEngine engine, long from, ExecutorService audio) {
        this(sound, engine, from, audio, LoopMode.NONE, 0, true);
    }

    public MusicPcmOutput(SoundSystem sound, MusicEngine engine, long from, ExecutorService audio, LoopMode loop,
        long completed, boolean analyze) {
        renderer = new LoopRenderer(engine, from, loop, completed);
        output = new GameRadioOutput(sound, 5);
        length = engine.schedule.length;
        worker = audio.submit(() -> {
            try {
                float[] buf = new float[2 * BLOCK];
                byte[] bytes = new byte[4 * BLOCK];
                long block = 0;
                for (int n; !Thread.currentThread()
                    .isInterrupted() && (n = renderer.render(buf)) > 0;) {
                    if (analyze && (block++ & 1) == 0) spectrum(buf);
                    MusicEngine.pcm(buf, n, bytes);
                    output.write(bytes, n * 4, RATE, 2);
                }
                if (!Thread.currentThread()
                    .isInterrupted()) output.finish();
                finished = true;
            } catch (Exception e) {
                error = e;
            }
        });
    }

    // Goertzel bins, logarithmically spaced from 64 Hz to 12 kHz.
    private void spectrum(float[] buf) {
        for (int i = 0; i < bands.length; i++) {
            double c = 2 * Math.cos(2 * Math.PI * 64 * Math.pow(190, i / 31.) / RATE), a = 0, b = 0;
            for (int j = 0; j < BLOCK; j++) {
                double v = buf[j * 2] + buf[j * 2 + 1] + c * a - b;
                b = a;
                a = v;
            }
            bands[i] = (float) Math
                .min(1, Math.max(bands[i] * .76, Math.log1p(Math.sqrt(Math.max(0, a * a + b * b - c * a * b))) / 5));
        }
    }

    public boolean ready() {
        return output.ready();
    }

    public boolean endedBeforeStart() {
        return finished && !started && !output.ready();
    }

    public boolean lost() {
        return !finished && idle >= 4;
    }

    public long position() {
        return renderer.position(played);
    }

    public long passes() {
        return renderer.passes(played);
    }

    public boolean tick(float volume) {
        started |= output.update(volume);
        float ms = output.millisecondsPlayed();
        if (ms >= 0) {
            played = Math.max(played, Math.round(ms * (RATE / 1000.0)));
            idle = 0;
        } else if (started) idle++;
        if (!finished && idle > 40) error = new IllegalStateException("Lost music source");
        return finished && (idle > 2 || position() >= length || !started && !ready());
    }

    public void close(SoundSystem sound) {
        worker.cancel(true);
        output.close(sound);
    }
}
