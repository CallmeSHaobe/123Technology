package com.newmaa.othtech.client.music.session;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Future;

import com.newmaa.othtech.api.music.MusicHandle;
import com.newmaa.othtech.api.music.MusicRequest;
import com.newmaa.othtech.api.music.MusicState;
import com.newmaa.othtech.api.music.OTHScoreResource;
import com.newmaa.othtech.client.music.engine.MusicEngine;
import com.newmaa.othtech.client.music.engine.MusicMixer;
import com.newmaa.othtech.client.music.engine.MusicScheduler;
import com.newmaa.othtech.common.music.registry.ScoreDefinition;
import com.newmaa.othtech.common.music.validation.MusicLimits;

final class MusicSession implements MusicHandle {

    private final MusicSessionManager.Backend backend;
    private final MusicRequest request;
    private final Map<String, MusicMixer.Channel> mix = new HashMap<>();
    private MusicState state = MusicState.LOADING;
    private Future<MusicEngine> loading;
    private MusicEngine engine;
    private MusicSessionManager.Output output;
    private boolean started, suspended, enhanced, stopping, switching;
    private long position, completed, duration, lastMs;
    private float volume = 1, target = 1, envelope;
    private int volumeMs, envelopeMs;
    private int recoveries;
    private long recoveryWindow;
    ScoreDefinition definition;
    private boolean paused;

    MusicSession(MusicSessionManager.Backend backend, MusicRequest request) {
        this.backend = backend;
        this.request = request;
        position = frame(request.startUs);
        reload();
    }

    private static long frame(long us) {
        return MusicScheduler.frame(Math.max(0, Math.min(MusicLimits.DURATION_US, us)));
    }

    boolean matches(OTHScoreResource id) {
        return !done() && request.resource.equals(id);
    }

    boolean done() {
        return state == MusicState.STOPPED || state == MusicState.FAILED;
    }

    void reload() {
        if (done()) return;
        cancelSwitch();
        if (stopping) {
            stop();
            return;
        }
        if (output != null) completed += output.passes();
        release();
        state = MusicState.LOADING;
        try {
            definition = backend.definition(request);
            envelopeMs = definition.fadeInMs;
            envelope = envelopeMs == 0 ? 1 : 0;
            // Only the current future is polled. An abandoned load cannot install its result.
            loading = backend.load(request.resource, definition);
        } catch (Exception ex) {
            fail(ex);
        }
    }

    private void closeOutput() {
        if (output != null) {
            output.close();
            output = null;
        }
        started = suspended = false;
    }

    private void release() {
        if (loading != null) loading.cancel(true);
        loading = null;
        closeOutput();
        engine = null;
    }

    private void fail(Exception ex) {
        state = MusicState.FAILED;
        release();
        backend.failed(request.resource, ex);
    }

    boolean readyToTakeOver(boolean blocked) {
        if (!prepare()) return false;
        state = paused || blocked ? MusicState.PAUSED : MusicState.BUFFERING;
        return state != MusicState.PAUSED;
    }

    private boolean prepare() {
        if (done()) return false;
        try {
            if (loading != null) {
                if (!loading.isDone()) return false;
                engine = loading.get();
                loading = null;
                enhanced = engine.schedule.isEnhanced();
                duration = engine.schedule.length;
                position = Math.min(duration, position);
                mix.forEach(this::apply);
                state = MusicState.BUFFERING;
            }
            if (output == null) output = backend.open(engine, position, definition.loop, completed);
            return output != null && (started || output.ready());
        } catch (Exception ex) {
            fail(ex);
            return false;
        }
    }

    void tick(boolean gamePaused, float gain, long nowMs) {
        if (!prepare()) return;
        try {
            if (paused || gamePaused || gain <= 0) {
                if (stopping) {
                    stop();
                    return;
                }
                if (started && !suspended) output.pause(true);
                suspended = true;
                state = MusicState.PAUSED;
                return;
            }
            int elapsed = !started || suspended ? 0 : (int) Math.max(0, Math.min(1000, nowMs - lastMs));
            if (suspended && started) output.pause(false);
            suspended = false;
            lastMs = nowMs;
            if (volumeMs > 0) {
                int step = Math.min(elapsed, volumeMs);
                volume += (target - volume) * step / volumeMs;
                volumeMs -= step;
            }
            if (envelopeMs > 0) {
                int step = Math.min(elapsed, envelopeMs);
                envelope += ((stopping ? 0 : 1) - envelope) * step / envelopeMs;
                envelopeMs -= step;
            }
            if (stopping && envelopeMs == 0) {
                stop();
                return;
            }
            boolean finished = output.tick(gain * definition.volume * volume * envelope);
            started = true;
            position = output.position();
            // Some sound managers remove even untracked PCM sources when switching worlds.
            // Resume from the listener clock, never the producer's prebuffered position.
            if (output.lost()) {
                if (stopping) {
                    stop();
                    return;
                }
                if (nowMs - recoveryWindow > 10000) {
                    recoveryWindow = nowMs;
                    recoveries = 0;
                }
                if (++recoveries > 3) throw new IllegalStateException("Background source repeatedly lost");
                completed += output.passes();
                closeOutput();
                state = MusicState.BUFFERING;
                return;
            }
            state = stopping ? MusicState.FADING_OUT : MusicState.PLAYING;
            if (finished) {
                position = duration;
                stop();
            }
        } catch (RuntimeException ex) {
            fail(ex);
        }
    }

    @Override
    public void pause() {
        if (!done()) paused = true;
    }

    @Override
    public void resume() {
        if (!done()) paused = false;
    }

    @Override
    public void stop(int fadeMs) {
        switching = false;
        if (done()) return;
        if (fadeMs <= 0 || !started || suspended) {
            state = MusicState.STOPPED;
            release();
        } else if (!stopping) {
            stopping = true;
            envelopeMs = fadeMs;
            state = MusicState.FADING_OUT;
        }
    }

    void fadeForSwitch() {
        if (done() || stopping) return;
        stop(definition.fadeOutMs);
        switching = stopping;
    }

    // A failed or cancelled replacement must not cancel an explicit stop by the owner.
    void cancelSwitch() {
        if (switching) cancelStop();
    }

    void cancelStop() {
        if (!stopping || done()) return;
        switching = stopping = false;
        envelopeMs = Math.max(50, definition.fadeInMs);
        state = MusicState.PLAYING;
    }

    @Override
    public void seekUs(long us) {
        if (done() || stopping) return;
        closeOutput();
        completed = 0;
        position = frame(us);
        if (engine != null) {
            position = Math.min(duration, position);
            state = MusicState.BUFFERING;
        }
    }

    @Override
    public void fadeTo(float value, int ms) {
        if (done()) return;
        target = MusicRequest.gain(value);
        volumeMs = Math.max(0, ms);
        if (volumeMs == 0) volume = target;
    }

    private void apply(String id, MusicMixer.Channel channel) {
        if (engine == null) return;
        int index = engine.schedule.trackIds.indexOf(id);
        if (index < 0) return;
        MusicMixer.Channel dest = engine.mixer.channels[index];
        dest.gain = channel.gain;
        dest.mute = channel.mute;
    }

    @Override
    public void setTrackGain(String id, float gain) {
        if (done()) return;
        MusicMixer.Channel channel = mix.computeIfAbsent(id, key -> new MusicMixer.Channel());
        channel.gain = MusicRequest.gain(gain);
        apply(id, channel);
    }

    @Override
    public void setTrackMuted(String id, boolean muted) {
        if (done()) return;
        MusicMixer.Channel channel = mix.computeIfAbsent(id, key -> new MusicMixer.Channel());
        channel.mute = muted;
        apply(id, channel);
    }

    @Override
    public long getPositionUs() {
        return MusicScheduler.micros(position);
    }

    @Override
    public long getDurationUs() {
        return MusicScheduler.micros(duration);
    }

    @Override
    public MusicState getState() {
        return state;
    }

    @Override
    public boolean isEnhanced() {
        return enhanced;
    }
}
