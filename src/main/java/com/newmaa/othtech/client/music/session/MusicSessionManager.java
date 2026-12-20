package com.newmaa.othtech.client.music.session;

import java.util.concurrent.Future;

import com.newmaa.othtech.api.music.LoopMode;
import com.newmaa.othtech.api.music.MusicHandle;
import com.newmaa.othtech.api.music.MusicRequest;
import com.newmaa.othtech.api.music.MusicState;
import com.newmaa.othtech.api.music.OTHMusic;
import com.newmaa.othtech.api.music.OTHScoreResource;
import com.newmaa.othtech.client.music.engine.MusicEngine;
import com.newmaa.othtech.common.music.registry.ScoreDefinition;

/** Client-thread background slot. Only a fully buffered replacement may evict the current song. */
public final class MusicSessionManager implements OTHMusic.Player {

    public interface Output {

        boolean ready();

        boolean tick(float volume);

        boolean lost();

        void pause(boolean paused);

        long position();

        long passes();

        void close();
    }

    public interface Backend {

        ScoreDefinition definition(MusicRequest request);

        Future<MusicEngine> load(OTHScoreResource id, ScoreDefinition definition) throws Exception;

        Output open(MusicEngine engine, long from, LoopMode loop, long completed);

        void failed(OTHScoreResource id, Exception error);
    }

    private final Backend backend;
    private MusicSession current, pending;

    public MusicSessionManager(Backend backend) {
        this.backend = backend;
    }

    @Override
    public MusicHandle play(MusicRequest request) {
        if (pending != null && pending.matches(request.resource)) return pending;
        if (pending != null) pending.stop();
        pending = null;
        if (current != null && current.matches(request.resource)) {
            current.cancelStop();
            return current;
        }
        pending = new MusicSession(backend, request);
        return pending;
    }

    @Override
    public void stopBackground(int fadeMs) {
        if (pending != null) pending.stop();
        if (current != null) current.stop(fadeMs);
    }

    @Override
    public boolean isPlaying(OTHScoreResource resource) {
        return current != null && current.matches(resource)
            && (current.getState() == MusicState.PLAYING || current.getState() == MusicState.FADING_OUT);
    }

    public void tick(boolean paused, float gain, long nowMs) {
        if (pending != null) {
            boolean ready = pending.readyToTakeOver(paused || gain <= 0);
            if (pending.done()) pending = null;
            if (ready) {
                if (current != null) current.fadeForSwitch();
                if (current == null || current.done()) {
                    current = pending;
                    pending = null;
                }
            } else if (current != null) current.cancelSwitch();
        }
        if (current != null) {
            current.tick(paused, gain, nowMs);
            if (current.done()) current = null;
        }
    }

    public void reload() {
        if (current != null) current.reload();
        if (pending != null) pending.reload();
    }

    public void clear() {
        stopBackground(0);
        current = pending = null;
    }
}
