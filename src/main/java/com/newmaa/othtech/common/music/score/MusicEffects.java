package com.newmaa.othtech.common.music.score;

public final class MusicEffects {

    public final boolean sustain, compression;
    public final double reverb;
    public final String preset;

    public MusicEffects(boolean sustain, double reverb, boolean compression, String preset) {
        this.sustain = sustain;
        this.reverb = reverb;
        this.compression = compression;
        this.preset = preset;
    }
}
