package com.newmaa.othtech.api.music;

/** Client-thread controls. Defaults describe an inert handle on a dedicated server. */
public interface MusicHandle {

    default void pause() {}

    default void resume() {}

    default void stop() {
        stop(0);
    }

    default void stop(int fadeMs) {}

    default void seekUs(long timeUs) {}

    default void setVolume(float gain) {
        fadeTo(gain, 0);
    }

    default void fadeTo(float gain, int ms) {}

    default void setTrackGain(String id, float gain) {}

    default void setTrackMuted(String id, boolean muted) {}

    default long getPositionUs() {
        return 0;
    }

    default long getDurationUs() {
        return 0;
    }

    default MusicState getState() {
        return MusicState.STOPPED;
    }

    default boolean isEnhanced() {
        return false;
    }
}
