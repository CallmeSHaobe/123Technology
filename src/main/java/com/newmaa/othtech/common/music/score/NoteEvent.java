package com.newmaa.othtech.common.music.score;

public final class NoteEvent {

    public final int tick, layer, instrument, key, velocity, panning, pitch;

    public NoteEvent(int tick, int layer, int instrument, int key, int velocity, int panning, int pitch) {
        this.tick = tick;
        this.layer = layer;
        this.instrument = instrument;
        this.key = key;
        this.velocity = velocity;
        this.panning = panning;
        this.pitch = pitch;
    }

    public long position() {
        return position(tick, layer);
    }

    public static long position(int tick, int layer) {
        return ((long) tick << 32) | (layer & 0xffffffffL);
    }
}
