package com.newmaa.othtech.common.music.registry;

import java.io.IOException;
import java.nio.file.DirectoryIteratorException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.Collections;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.Consumer;

import com.newmaa.othtech.common.ModConfigDirectory;
import com.newmaa.othtech.common.music.codec.MusicCodecException;
import com.newmaa.othtech.common.music.score.MusicScore;

public final class MusicLibrary {

    private final Consumer<String> warn;
    private volatile Map<String, MusicEntry> entries = Collections.emptyMap();

    public MusicLibrary(Consumer<String> warn) {
        this.warn = warn;
    }

    public void initialize(Path config) {
        try {
            ModConfigDirectory.prepareMusic(config);
        } catch (IOException | SecurityException e) {
            warn.accept("Music configuration migration: " + e.getMessage());
        }
        index(config);
    }

    public void index(Path config) {
        Path directory = ModConfigDirectory.root(config)
            .resolve("music");
        Map<String, MusicEntry> found = new TreeMap<>();
        try (DirectoryStream<Path> files = Files.newDirectoryStream(Files.createDirectories(directory))) {
            for (Path path : files) {
                String name = path.getFileName()
                    .toString();
                if (name.length() <= 4 || !name.toLowerCase(Locale.ROOT)
                    .endsWith(".nbs") || !Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)) continue;
                MusicEntry entry = new MusicEntry(path);
                found.put(entry.id, entry);
            }
        } catch (IOException | DirectoryIteratorException | SecurityException e) {
            warn.accept("Cannot index " + directory + ": " + e.getMessage());
        }
        entries = Collections.unmodifiableMap(found);
    }

    public Map<String, MusicEntry> entries() {
        return entries;
    }

    public Optional<MusicScore> load(String id) {
        MusicEntry entry = entries.get(id);
        if (entry == null) return Optional.empty();
        try {
            return Optional.of(entry.loadForPlayback(warn));
        } catch (IOException | MusicCodecException | SecurityException e) {
            warn.accept("Skipping " + entry.file + ": " + e.getMessage());
            return Optional.empty();
        }
    }
}
