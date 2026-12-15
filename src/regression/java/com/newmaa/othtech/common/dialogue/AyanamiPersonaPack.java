package com.newmaa.othtech.common.dialogue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;

import javax.crypto.Cipher;

/** Offline only. UTF-8 stdin to one sealed resource. Never echo the input or package this tool. */
public final class AyanamiPersonaPack {

    public static void main(String[] args) throws Exception {
        if (args.length != 1) throw new IllegalArgumentException("Expected the output resource path");
        ByteArrayOutputStream input = new ByteArrayOutputStream();
        byte[] block = new byte[1024];
        for (int n; (n = System.in.read(block)) != -1;) {
            if (input.size() + n > AyanamiPersona.MAX_BYTES) throw new IOException("Oversize input");
            input.write(block, 0, n);
        }
        byte[] sealed = seal(input.toByteArray());
        AyanamiPersona.open(sealed); // Validate UTF-8, tag and length before opening the destination.
        String encoded = Base64.getMimeEncoder(76, new byte[] { '\n' })
            .encodeToString(sealed) + "\n";
        if (encoded.length() > AyanamiPersona.MAX_BYTES) throw new IOException("Oversize resource");
        Files.write(Paths.get(args[0]), encoded.getBytes(StandardCharsets.US_ASCII));
    }

    private static byte[] seal(byte[] utf8) throws GeneralSecurityException {
        byte[] nonce = new byte[AyanamiPersona.NONCE_BYTES];
        new SecureRandom().nextBytes(nonce);
        byte[] ciphertext = AyanamiPersona.cipher(Cipher.ENCRYPT_MODE, nonce)
            .doFinal(utf8);
        return ByteBuffer.allocate(4 + nonce.length + ciphertext.length)
            .putInt(AyanamiPersona.VERSION)
            .put(nonce)
            .put(ciphertext)
            .array();
    }

    static void checkEnvelope() throws Exception {
        byte[] input = "测试 café".getBytes(StandardCharsets.UTF_8);
        byte[] sealed = seal(input);
        if (!"测试 café".equals(AyanamiPersona.open(sealed)) || Arrays.equals(sealed, seal(input))) {
            throw new AssertionError("Persona UTF-8 round trip or fresh nonce failed");
        }
        for (int i : new int[] { 0, 4, 4 + AyanamiPersona.NONCE_BYTES, sealed.length - 1 }) {
            byte[] damaged = sealed.clone();
            damaged[i] ^= 1;
            reject(damaged);
        }
        reject(Arrays.copyOf(sealed, sealed.length - 1));
        reject(new byte[80]);
        reject(null);
    }

    private static void reject(byte[] bad) throws Exception {
        try {
            AyanamiPersona.open(bad);
            throw new AssertionError("Accepted invalid persona envelope");
        } catch (GeneralSecurityException | IOException expected) {
            // Invalid resources must not be interpreted as plain UTF-8.
        }
    }
}
