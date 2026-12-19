package com.newmaa.othtech.common.music.score;

import static com.newmaa.othtech.common.music.codec.MusicCodecException.require;

public final class TempoMap {

    public final double tempo;
    public final int lengthTicks, maxLoops, loopStart;
    public final boolean loop;
    private final transient int hundredths;

    public TempoMap(int hundredths, int lengthTicks, boolean loop, int maxLoops, int loopStart) {
        require(hundredths > 0 && hundredths <= Short.MAX_VALUE, "Invalid tempo");
        this.hundredths = hundredths;
        this.tempo = hundredths / 100.0;
        this.lengthTicks = lengthTicks;
        this.loop = loop;
        this.maxLoops = maxLoops;
        this.loopStart = loopStart;
    }

    public int hundredths() {
        return hundredths;
    }

    public long timeUs(int tick) {
        return (tick * 100000000L + hundredths / 2) / hundredths;
    }
}
