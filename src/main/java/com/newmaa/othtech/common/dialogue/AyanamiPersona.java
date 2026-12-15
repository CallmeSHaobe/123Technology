package com.newmaa.othtech.common.dialogue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.Arrays;
import java.util.Base64;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Logger;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/** Bundled story text, not a secret store. Only the sealed envelope is cached between requests. */
final class AyanamiPersona {

    static final String PATH = "/assets/123technology/dialogue/ayanami-persona.b64";
    static final int MAX_BYTES = 24 * 1024;
    static final int VERSION = 0x41503031; // AP01 | 96-bit nonce | ciphertext | 128-bit GCM tag
    static final int NONCE_BYTES = 12;
    private static final AtomicBoolean WARNED = new AtomicBoolean();

    private AyanamiPersona() {}

    private static final class Resource {

        private static final byte[] SEALED = read();

        private static byte[] read() {
            try (InputStream in = AyanamiPersona.class.getResourceAsStream(PATH)) {
                if (in == null) return null;
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] block = new byte[1024];
                for (int n; (n = in.read(block)) != -1;) {
                    if (out.size() + n > MAX_BYTES) return null;
                    out.write(block, 0, n);
                }
                return Base64.getDecoder()
                    .decode(
                        out.toString("US-ASCII")
                            .replace("\r", "")
                            .replace("\n", ""));
            } catch (IOException | IllegalArgumentException e) {
                return null;
            }
        }
    }

    static String forRequest() {
        try {
            return open(Resource.SEALED);
        } catch (GeneralSecurityException | IOException e) {
            if (WARNED.compareAndSet(false, true)) {
                Logger.getLogger(AyanamiPersona.class.getName())
                    .warning("Cannot load the bundled Ayanami persona; using the basic persona.");
            }
            return "You are Rei Ayanami, a quiet NPC in the GTNH world.";
        }
    }

    // This key ships with the mod for offline use. Never use it for player data or API credentials.
    static Cipher cipher(int mode, byte[] nonce) throws GeneralSecurityException {
        byte[] key = Base64.getDecoder()
            .decode("YqUw7snHl3PRcYZLmZsLUA==");
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(mode, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, nonce));
        cipher.updateAAD(
            ByteBuffer.allocate(4)
                .putInt(VERSION)
                .array());
        return cipher;
    }

    static String open(byte[] sealed) throws GeneralSecurityException, IOException {
        if (sealed == null || sealed.length <= 4 + NONCE_BYTES + 16 || sealed.length > MAX_BYTES) {
            throw new IOException("Invalid persona envelope size");
        }
        ByteBuffer input = ByteBuffer.wrap(sealed);
        if (input.getInt() != VERSION) throw new IOException("Unknown persona envelope");
        byte[] nonce = new byte[NONCE_BYTES];
        input.get(nonce);
        byte[] utf8 = cipher(Cipher.DECRYPT_MODE, nonce).doFinal(sealed, input.position(), input.remaining());
        try {
            String text = StandardCharsets.UTF_8.newDecoder()
                .decode(ByteBuffer.wrap(utf8))
                .toString()
                .trim();
            if (text.isEmpty() || text.length() > 6000) throw new IOException("Invalid persona length");
            return text;
        } finally {
            Arrays.fill(utf8, (byte) 0);
        }
    }
}
