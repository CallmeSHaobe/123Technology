package com.newmaa.othtech.client.music.engine;

import com.newmaa.othtech.api.music.LoopMode;
import com.newmaa.othtech.common.music.score.TempoMap;

/** Each partial last block flows straight into the next iteration in the PCM queue. */
public final class LoopRenderer {

    private final MusicEngine engine;
    private final long start, length, restart, span, repeats;
    private long pass, rendered;
    private boolean initialized;

    public LoopRenderer(MusicEngine engine, long from, LoopMode mode, long completed) {
        this.engine = engine;
        length = engine.schedule.length;
        if (length <= 0) throw new IllegalArgumentException("Empty performance");
        start = Math.max(0, Math.min(length, from));
        TempoMap map = engine.schedule.score.timeline;
        long point = MusicScheduler.frame(map.timeUs(map.loopStart));
        restart = point >= 0 && point < length ? point : 0;
        span = length - restart;
        repeats = mode == LoopMode.FOREVER || mode == LoopMode.SCORE && map.loop && map.maxLoops == 0 ? Long.MAX_VALUE
            : mode == LoopMode.SCORE && map.loop ? Math.max(0, map.maxLoops - completed) : 0;
    }

    public long passes(long elapsed) {
        long after = elapsed - (length - start);
        return after < 0 ? 0 : Math.min(repeats, 1 + after / span);
    }

    public long position(long elapsed) {
        return Math.min(length, start + elapsed - passes(elapsed) * span);
    }

    public int render(float[] buffer) {
        // Seeking replaces the producer. A cancelled worker must not advance the new one's engine.
        synchronized (engine) {
            if (Thread.currentThread()
                .isInterrupted()) return 0;
            if (!initialized) {
                engine.seek(start);
                initialized = true;
            }
            if (engine.position == length) {
                if (pass == repeats) return 0;
                pass++;
                engine.seek(restart);
            }
            long before = engine.position;
            int count = engine.render(buffer);
            int edge = (int) Math.min(441, Math.max(1, (pass == 0 ? length : span) / 4));
            for (int i = 0; i < count; i++) {
                long head = pass == 0 ? rendered + i : before - restart + i;
                float gain = Math.min(1f, Math.min(head, length - before - i) / (float) edge);
                buffer[2 * i] *= gain;
                buffer[2 * i + 1] *= gain;
            }
            rendered += count;
            return count;
        }
    }
}
