package com.newmaa.othtech.client.music.sample;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InterruptedIOException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** Only the 20 pinned objects in the 26.1 asset index can be requested. */
public final class VanillaAssetDownloader {

    private static final String INDEX = "28d0cb06c1243c5e251bf183a20c2e4d31315d4e";
    private static final int[] SIZES = { 6137, 5479, 4489, 4423, 4531, 7827, 8349, 6087, 11918, 4973, 7385, 5247, 6780,
        7340, 7642, 7149, 6075, 6436, 5917, 6088 };
    private final Path dir;

    public VanillaAssetDownloader(Path root) {
        dir = root.resolve("music-cache/vanilla/26.1");
    }

    public static int bytes(int i) {
        return SIZES[i];
    }

    private Path file(int id) {
        return dir.resolve(SampleResolver.name(id) + ".ogg");
    }

    private static boolean valid(byte[] data, String hash, int length) {
        if (data.length != length) return false;
        try {
            byte[] actual = MessageDigest.getInstance("SHA-1")
                .digest(data);
            for (int i = 0; i < actual.length; i++)
                if ((actual[i] & 255) != Integer.parseInt(hash.substring(i * 2, i * 2 + 2), 16)) return false;
            return true;
        } catch (NoSuchAlgorithmException e) {
            throw new AssertionError(e);
        }
    }

    private static byte[] read(Path path, String hash, int length) throws IOException {
        if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS) || Files.size(path) != length) return null;
        byte[] bytes = Files.readAllBytes(path);
        return valid(bytes, hash, length) ? bytes : null;
    }

    private static JsonObject objects(byte[] bytes) {
        return new JsonParser().parse(new String(bytes, java.nio.charset.StandardCharsets.UTF_8))
            .getAsJsonObject()
            .getAsJsonObject("objects");
    }

    public static String hash(JsonObject objects, int id) {
        return hash(objects, "minecraft/sounds/note/" + SampleResolver.name(id) + ".ogg");
    }

    static String hash(JsonObject objects, String path) {
        JsonObject o = objects.getAsJsonObject(path);
        if (o == null) return null;
        String h = o.get("hash")
            .getAsString();
        return h.matches("[a-f0-9]{40}") ? h : null;
    }

    public JsonObject cachedIndex() throws IOException {
        byte[] bytes = read(dir.resolve("30.json"), INDEX, 548591);
        return bytes == null ? null : objects(bytes);
    }

    public byte[] cached(JsonObject index, int id) throws IOException {
        return index == null ? null : read(file(id), hash(index, id), bytes(id));
    }

    private static byte[] fetch(String address, Path path, String sha, int length, BooleanSupplier consent)
        throws IOException {
        for (int attempt = 0; attempt < 2; attempt++) {
            if (!consent.getAsBoolean()) throw new InterruptedIOException("Cancelled");
            HttpURLConnection connection = (HttpURLConnection) new URL(address).openConnection();
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(8000);
            connection.setInstanceFollowRedirects(false);
            try {
                if (connection.getResponseCode() != 200)
                    throw new IOException("Asset HTTP " + connection.getResponseCode());
                byte[] data = new byte[length];
                try (DataInputStream in = new DataInputStream(connection.getInputStream())) {
                    in.readFully(data);
                    if (in.read() != -1 || !valid(data, sha, length))
                        throw new IOException("Asset verification failed");
                }
                if (!consent.getAsBoolean()) throw new InterruptedIOException("Cancelled");
                Path tmp = Files.createTempFile(path.getParent(), "oth-", ".part");
                try {
                    Files.write(tmp, data);
                    Files.move(tmp, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                } finally {
                    Files.deleteIfExists(tmp);
                }
                return data;
            } catch (IOException e) {
                if (attempt != 0) throw e;
            } finally {
                connection.disconnect();
            }
        }
        throw new IOException("Fetch failed");
    }

    public void fill(List<Integer> ids, BooleanSupplier consent, IntConsumer ready) throws IOException {
        if (ids.isEmpty() || !consent.getAsBoolean()) return;
        Files.createDirectories(dir);
        JsonObject index = cachedIndex();
        if (index == null) index = objects(
            fetch(
                "https://piston-meta.mojang.com/v1/packages/" + INDEX + "/30.json",
                dir.resolve("30.json"),
                INDEX,
                548591,
                consent));
        for (int id : ids) {
            if (!consent.getAsBoolean()) return;
            String hash = hash(index, id);
            if (cached(index, id) == null) fetch(
                "https://resources.download.minecraft.net/" + hash.substring(0, 2) + "/" + hash,
                file(id),
                hash,
                bytes(id),
                consent);
            if (consent.getAsBoolean()) ready.accept(id);
        }
    }

    public void clear() throws IOException {
        for (int i = 0; i < 20; i++) Files.deleteIfExists(file(i));
        Files.deleteIfExists(dir.resolve("30.json"));
    }
}
