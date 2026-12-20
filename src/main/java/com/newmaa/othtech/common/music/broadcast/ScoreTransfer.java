package com.newmaa.othtech.common.music.broadcast;

import java.io.IOException;

/** Sequential, bounded transfer. No allocation from an unchecked length or offset. */
public final class ScoreTransfer {

    public final String id;
    public final byte[] data;
    public int offset;

    public ScoreTransfer(String id, int length) throws IOException {
        if (length <= 0 || length > BroadcastSong.MAX_WIRE || !id.matches("[0-9a-f]{128}"))
            throw new IOException("Invalid transfer header");
        this.id = id;
        this.data = new byte[length];
    }

    public boolean accept(String key, int start, byte[] chunk) throws IOException {
        if (!id.equals(key) || start != offset || chunk.length <= 0 || chunk.length > data.length - offset)
            throw new IOException("Out of sequence");
        System.arraycopy(chunk, 0, data, offset, chunk.length);
        offset += chunk.length;
        return offset == data.length;
    }
}
