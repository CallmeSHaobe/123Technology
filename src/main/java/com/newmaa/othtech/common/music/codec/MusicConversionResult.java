package com.newmaa.othtech.common.music.codec;

import java.util.List;

import com.newmaa.othtech.common.music.score.MusicScore;

public final class MusicConversionResult {

    public final byte[] bytes;
    public final List<String> warnings;

    public MusicConversionResult(byte[] bytes, List<String> warnings) {
        this.bytes = bytes;
        this.warnings = MusicScore.freeze(warnings);
    }
}
