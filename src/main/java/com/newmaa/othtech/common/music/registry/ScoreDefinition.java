package com.newmaa.othtech.common.music.registry;

import com.newmaa.othtech.api.music.LoopMode;
import com.newmaa.othtech.api.music.MusicRequest;
import com.newmaa.othtech.api.music.PerformanceMode;

public final class ScoreDefinition {

    public enum Source {
        AUTO,
        NBS,
        JSON
    }

    public static final ScoreDefinition DEFAULT = new ScoreDefinition(
        Source.AUTO,
        PerformanceMode.STANDARD,
        LoopMode.SCORE,
        1,
        0,
        0);
    public final Source source;
    public final PerformanceMode mode;
    public final LoopMode loop;
    public final float volume;
    public final int fadeInMs, fadeOutMs;

    public ScoreDefinition(Source source, PerformanceMode mode, LoopMode loop, float volume, int fadeIn, int fadeOut) {
        this.source = source;
        this.mode = mode;
        this.loop = loop;
        this.volume = MusicRequest.gain(volume);
        fadeInMs = Math.max(0, fadeIn);
        fadeOutMs = Math.max(0, fadeOut);
    }

    public ScoreDefinition resolve(MusicRequest request) {
        return new ScoreDefinition(
            source,
            request.mode == null ? mode : request.mode,
            request.loop == null ? loop : request.loop,
            request.volume == null ? volume : request.volume,
            request.fadeInMs == null ? fadeInMs : request.fadeInMs,
            fadeOutMs);
    }
}
