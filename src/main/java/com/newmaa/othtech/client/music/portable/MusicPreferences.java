package com.newmaa.othtech.client.music.portable;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import com.google.gson.Gson;
import com.newmaa.othtech.client.music.engine.MusicMixer;

public final class MusicPreferences {

    public static final class Settings {

        public float volume = .8f, duck = .2f;
        public int polyphony = 128;
        public String assets = "";
        public boolean asked, online;

        public void validate() {
            if (!(volume >= 0 && volume <= 1)) volume = .8f;
            if (!(duck >= 0 && duck <= 1)) duck = .2f;
            if (polyphony != 32 && polyphony != 64 && polyphony != 128 && polyphony != 256) polyphony = 128;
            if (assets == null) assets = "";
            if (!asked) online = false;
        }
    }

    public String selected = "";
    public Set<String> enhanced = new HashSet<>();
    public Map<String, Long> positions = new HashMap<>();
    public Map<String, MusicMixer.Channel[]> mixes = new HashMap<>();

    public boolean enabled(String nbs, String json) {
        return !json.isEmpty() && enhanced.contains(nbs + ":" + json);
    }

    public void apply(String digest, MusicMixer mixer) {
        MusicMixer.Channel[] channels = mixes.get(digest);
        if (channels == null || channels.length != mixer.channels.length) return;
        for (int i = 0; i < channels.length; i++)
            if (channels[i] != null && channels[i].gain >= 0 && channels[i].gain <= 1.5)
                mixer.channels[i] = channels[i];
    }

    private static final Gson GSON = new Gson();

    public static void initialize(Path dir) throws IOException {
        Files.createDirectories(dir.resolve("instruments/custom"));
        createDefault(dir.resolve("settings.json"), new Settings());
        createDefault(dir.resolve("preferences.json"), new MusicPreferences());
        createDefault(dir.resolve("playlists.json"), new MusicPlaylist());
    }

    private static void createDefault(Path file, Object data) throws IOException {
        if (Files.notExists(file)) try (Writer writer = Files.newBufferedWriter(file, StandardOpenOption.CREATE_NEW)) {
            GSON.toJson(data, writer);
        }
    }

    static <T> T read(Path file, Class<T> type, T fallback) {
        if (!Files.isRegularFile(file)) return fallback;
        try (Reader r = Files.newBufferedReader(file)) {
            if (Files.size(file) > 8388608) return fallback;
            T value = GSON.fromJson(r, type);
            if (value != null) return value;
        } catch (IOException | RuntimeException ignored) {}
        return fallback;
    }

    static void save(Path file, Object data) throws IOException {
        Files.createDirectories(file.getParent());
        Path tmp = Files.createTempFile(file.getParent(), "oth-", ".tmp");
        try {
            try (Writer writer = Files.newBufferedWriter(tmp)) {
                GSON.toJson(data, writer);
            }
            Files.move(tmp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(tmp);
        }
    }
}
