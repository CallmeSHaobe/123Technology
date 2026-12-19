package com.newmaa.othtech.common.music.score;

public final class MusicLayer {

    public final int id, volume, panning;
    public final String name;
    public final boolean locked;

    public MusicLayer(int id, String name, boolean locked, int volume, int panning) {
        this.id = id;
        this.name = name;
        this.locked = locked;
        this.volume = volume;
        this.panning = panning;
    }
}
