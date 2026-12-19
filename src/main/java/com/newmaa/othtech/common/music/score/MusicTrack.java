package com.newmaa.othtech.common.music.score;

import java.util.List;

public final class MusicTrack {

    public final String id, name;
    public final List<Integer> layers;

    public MusicTrack(String id, String name, List<Integer> layers) {
        this.id = id;
        this.name = name;
        this.layers = MusicScore.freeze(layers);
    }
}
