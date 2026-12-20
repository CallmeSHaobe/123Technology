package com.newmaa.othtech.client.music.engine;

import static com.newmaa.othtech.client.music.engine.MusicScheduler.BLOCK;
import static com.newmaa.othtech.client.music.engine.MusicScheduler.Trigger;
import static com.newmaa.othtech.client.music.engine.MusicScheduler.frame;

import java.util.Arrays;

import com.newmaa.othtech.client.music.dsp.DynamicsProcessor;
import com.newmaa.othtech.client.music.dsp.PeakLimiter;
import com.newmaa.othtech.client.music.dsp.ReverbProcessor;
import com.newmaa.othtech.client.music.sample.SampleBank;
import com.newmaa.othtech.client.music.sample.SampleCache;
import com.newmaa.othtech.common.music.score.MusicEffects;
import com.newmaa.othtech.common.music.score.MusicScore;

/** A finite, single-producer performance. Playback and offline export pull identical blocks. */
public final class MusicEngine {

    private static final long V4_FADE = frame(464400000);
    public final MusicScheduler schedule;
    public final MusicMixer mixer;
    private final MusicVoice[] pool;
    private final SampleBank bank;
    private final SampleCache cache = new SampleCache();
    private final float[] room = new float[BLOCK];
    private final float[] tails = new float[3 * MusicVoice.FADE_FRAMES];
    private final float[] preview = new float[2 * PeakLimiter.WINDOW];
    private PeakLimiter limiter;
    private int ahead;
    private ReverbProcessor reverb;
    private DynamicsProcessor dynamics;
    private int next;
    private final MusicVoice candidate = new MusicVoice();
    public volatile int active;
    public int peakVoices, stolen, degraded, triggered;
    public long position;

    public MusicEngine(MusicScore score, SampleBank bank, boolean enhanced, int limit) {
        if (limit != 32 && limit != 64 && limit != 128 && limit != 256)
            throw new IllegalArgumentException("Invalid polyphony");
        this.bank = bank;
        schedule = new MusicScheduler(score, enhanced);
        mixer = new MusicMixer(schedule.tracks.size());
        pool = new MusicVoice[limit];
        for (int i = 0; i < limit; i++) pool[i] = new MusicVoice();
        seek(0);
    }

    public void seek(long frame) {
        position = Math.max(0, Math.min(schedule.length, frame));
        MusicEffects fx = schedule.oth == null ? null : schedule.oth.effects;
        reverb = fx != null && fx.reverb > 0 ? new ReverbProcessor(fx.reverb) : null;
        dynamics = new DynamicsProcessor(fx != null && fx.compression, schedule.production);
        limiter = schedule.production ? null : new PeakLimiter();
        ahead = 0;
        Arrays.fill(tails, 0);
        for (MusicVoice v : pool) v.clear();
        active = next = 0;
        while (next < schedule.events.length && schedule.events[next].start < position) {
            Trigger t = schedule.events[next++];
            long age = position - t.start;
            if (age > 441000 && (t.detail == null || age > frame(t.detail.durationUs) + 13230)) continue;
            if (t.detail != null && age > frame(t.detail.durationUs) + 13230) continue;
            if (active == pool.length) {
                candidate.setup(schedule, t, bank.get(t.note.instrument), cache);
                candidate.clear();
                if (candidate.end <= position) continue;
            }
            add(t, position, -1);
        }
    }

    private void add(Trigger t, long at, int offset) {
        triggered++;
        if (t.detail == null ? t.note.velocity == 0 || schedule.score.layers.get(t.note.layer).volume == 0
            : t.detail.gain == 0) return;
        int slot = active;
        if (slot == pool.length) {
            slot = 0;
            for (int i = 1; i < active; i++) {
                float diff = pool[i].priority(at) - pool[slot].priority(at);
                if (diff < 0 || diff == 0 && pool[i].start < pool[slot].start) slot = i;
            }
            if (offset >= 0) pool[slot].fadeOut(tails, at, offset, mixer);
            stolen++;
        } else active++;
        if (pool[slot].setup(schedule, t, bank.get(t.note.instrument), cache)) degraded++;
        if (pool[slot].end <= at) remove(slot);
        peakVoices = Math.max(active, peakVoices);
    }

    private void remove(int i) {
        MusicVoice v = pool[i];
        v.clear();
        pool[i] = pool[--active];
        pool[active] = v;
    }

    public int render(float[] out) {
        int count = (int) Math.min(BLOCK, schedule.length - position);
        if (count <= 0) return 0;
        mix(out, position + ahead, count - ahead);
        if (limiter != null) {
            // Reuse the preview as the next block's prefix. The output clock never includes lookahead.
            if (ahead > 0) {
                System.arraycopy(out, 0, out, 2 * ahead, 2 * (count - ahead));
                System.arraycopy(preview, 0, out, 0, 2 * ahead);
            }
            ahead = (int) Math.min(PeakLimiter.WINDOW, schedule.length - position - count);
            mix(preview, position + count, ahead);
            limiter.apply(out, count, preview, ahead);
        }
        position += count;
        return count;
    }

    private void mix(float[] out, long start, int count) {
        Arrays.fill(out, 0);
        if (count == 0) return;
        Arrays.fill(room, 0);
        mixer.begin(count);
        int offset = 0;
        while (offset < count) {
            long at = start + offset;
            while (next < schedule.events.length && schedule.events[next].start <= at)
                add(schedule.events[next++], at, offset);
            int stop = next < schedule.events.length ? (int) Math.min(count, schedule.events[next].start - start)
                : count;
            for (int i = active - 1; i >= 0; i--) {
                MusicVoice v = pool[i];
                v.mix(out, room, start, offset, stop, mixer);
                if (v.end <= start + stop) remove(i);
            }
            for (int i = offset; i < stop; i++) {
                int p = 3 * (int) ((start + i) % MusicVoice.FADE_FRAMES);
                out[2 * i] += tails[p];
                out[2 * i + 1] += tails[p + 1];
                room[i] += tails[p + 2];
                tails[p] = tails[p + 1] = tails[p + 2] = 0;
            }
            offset = stop;
        }
        mixer.finish(count);
        for (int i = 0; i < count; i++) {
            if (reverb != null) reverb.apply(out, i * 2, room[i]);
            float fade = 1;
            if (schedule.production && start + i > V4_FADE)
                fade = (float) (.5 + .5 * Math.cos(Math.PI * (start + i - V4_FADE) / (schedule.length - V4_FADE)));
            dynamics.apply(out, 2 * i, fade);
        }
    }

    public static void pcm(float[] samples, int frames, byte[] bytes) {
        for (int i = 0; i < frames * 2; i++) {
            int n = Math.round(Math.max(-1, Math.min(1, samples[i])) * 32767);
            bytes[i * 2] = (byte) n;
            bytes[i * 2 + 1] = (byte) (n >> 8);
        }
    }
}
