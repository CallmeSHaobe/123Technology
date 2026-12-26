package com.newmaa.othtech.common.music.score;

import static com.newmaa.othtech.common.music.codec.MusicCodecException.require;

public final class MusicLayer {

    public final int id, volume, panning;
    public final String name;
    public final boolean locked;
    // Omit inactive solo from Gson output so existing OTHMusic v1 files retain their wire format.
    private final Boolean solo;

    public MusicLayer(int id, String name, boolean locked, int volume, int panning) {
        this(id, name, locked, false, volume, panning);
    }

    public MusicLayer(int id, String name, boolean locked, boolean solo, int volume, int panning) {
        require(!locked || !solo, "A layer cannot be both locked and solo");
        this.id = id;
        this.name = name;
        this.locked = locked;
        this.solo = solo ? Boolean.TRUE : null;
        this.volume = volume;
        this.panning = panning;
    }

    public boolean isSolo() {
        return Boolean.TRUE.equals(solo);
    }
}
