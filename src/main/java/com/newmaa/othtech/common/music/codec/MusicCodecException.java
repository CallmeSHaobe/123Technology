package com.newmaa.othtech.common.music.codec;

public final class MusicCodecException extends IllegalArgumentException {

    public MusicCodecException(String message) {
        super(message);
    }

    public MusicCodecException(String message, Throwable cause) {
        super(message, cause);
    }

    public static void require(boolean valid, String message) {
        if (!valid) throw new MusicCodecException(message);
    }
}
