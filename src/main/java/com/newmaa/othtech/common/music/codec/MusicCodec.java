package com.newmaa.othtech.common.music.codec;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

import com.newmaa.othtech.common.music.score.MusicScore;
import com.newmaa.othtech.common.music.validation.MusicLimits;

public interface MusicCodec {

    MusicScore decode(byte[] bytes);

    byte[] encode(MusicScore score);

    static byte[] read(Path path) throws IOException {
        MusicCodecException.require(Files.size(path) <= MusicLimits.BYTES, "Music file exceeds 16 MiB");
        try (InputStream in = Files.newInputStream(path)) {
            return read(in);
        }
    }

    static byte[] read(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        for (int n; (n = in.read(buffer)) != -1;) {
            MusicCodecException.require(out.size() + n <= MusicLimits.BYTES, "Music file exceeds 16 MiB");
            out.write(buffer, 0, n);
        }
        return out.toByteArray();
    }

    static String digest(byte[] bytes) {
        try {
            StringBuilder hex = new StringBuilder(64);
            for (byte b : MessageDigest.getInstance("SHA-256")
                .digest(bytes)) {
                hex.append(Character.forDigit((b >>> 4) & 15, 16))
                    .append(Character.forDigit(b & 15, 16));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException impossible) {
            throw new AssertionError(impossible);
        }
    }
}
