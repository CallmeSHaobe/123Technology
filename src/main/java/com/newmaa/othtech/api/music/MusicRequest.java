package com.newmaa.othtech.api.music;

import java.util.Objects;

public final class MusicRequest {

    public final OTHScoreResource resource;
    public final long startUs;
    // Unset options inherit the active resource pack's definition.
    public final PerformanceMode mode;
    public final LoopMode loop;
    public final Float volume;
    public final Integer fadeInMs;

    private MusicRequest(Builder b) {
        resource = b.resource;
        mode = b.mode;
        loop = b.loop;
        volume = b.volume;
        fadeInMs = b.fadeInMs;
        startUs = b.startUs;
    }

    public static Builder builder(OTHScoreResource resource) {
        return new Builder(resource);
    }

    public static float gain(float value) {
        if (!Float.isFinite(value)) throw new IllegalArgumentException("Non-finite gain");
        return Math.max(0, Math.min(1.5f, value));
    }

    public static final class Builder {

        private final OTHScoreResource resource;
        private PerformanceMode mode;
        private LoopMode loop;
        private Float volume;
        private Integer fadeInMs;
        private long startUs;

        private Builder(OTHScoreResource resource) {
            this.resource = Objects.requireNonNull(resource);
        }

        public Builder mode(PerformanceMode mode) {
            this.mode = Objects.requireNonNull(mode);
            return this;
        }

        public Builder loop(LoopMode loop) {
            this.loop = Objects.requireNonNull(loop);
            return this;
        }

        public Builder volume(float volume) {
            this.volume = gain(volume);
            return this;
        }

        public Builder startUs(long us) {
            startUs = Math.max(0, us);
            return this;
        }

        public Builder fadeIn(int ms) {
            fadeInMs = Math.max(0, ms);
            return this;
        }

        public MusicRequest build() {
            return new MusicRequest(this);
        }
    }
}
