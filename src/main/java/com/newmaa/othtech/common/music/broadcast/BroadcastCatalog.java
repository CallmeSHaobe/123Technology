package com.newmaa.othtech.common.music.broadcast;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

import com.newmaa.othtech.common.ModConfigDirectory;
import com.newmaa.othtech.common.music.registry.MusicEntry;
import com.newmaa.othtech.common.music.registry.MusicLibrary;
import com.newmaa.othtech.common.music.score.MusicScore;

/** Immutable index snapshots. Only the server's single file worker scans or publishes. */
public final class BroadcastCatalog {

    public static final class Entry {

        public final String id, title, author, file;
        public final long length, enhancedLength;
        public final int instruments;
        public final transient MusicEntry source;
        public final transient List<String> tracks;

        public Entry(MusicEntry source, BroadcastSong data) {
            this.source = source;
            file = BroadcastSong.display(source.id);
            MusicScore score = data == null ? null : data.score;
            id = data == null ? "" : data.id;
            title = score == null || score.metadata.title.trim()
                .isEmpty() ? file : BroadcastSong.display(score.metadata.title);
            author = score == null ? "" : BroadcastSong.display(score.metadata.author);
            length = score == null ? 0 : score.timeline.timeUs(score.timeline.lengthTicks);
            enhancedLength = score == null || score.oth == null ? 0 : score.oth.durationUs;
            tracks = data == null ? Collections.emptyList() : data.tracks();
            instruments = score == null ? 0
                : (int) score.notes.stream()
                    .filter(n -> !score.isTempoChanger(n.instrument))
                    .mapToInt(n -> n.instrument)
                    .distinct()
                    .count();
        }
    }

    private final Path config;
    private final Consumer<String> warn;
    private volatile Map<String, Entry> entries = Collections.emptyMap();
    public volatile List<Entry> rows = Collections.emptyList();
    public volatile boolean ready;

    public BroadcastCatalog(Path config, Consumer<String> warn) {
        this.config = config;
        this.warn = warn;
    }

    public Entry get(String id) {
        return entries.get(id);
    }

    public void scan() {
        MusicLibrary library = new MusicLibrary(warn);
        library.index(config);
        Map<String, Entry> next = new LinkedHashMap<>();
        List<Entry> list = new ArrayList<>();
        for (MusicEntry source : library.entries()
            .values()) {
            if (Thread.currentThread()
                .isInterrupted()) return;
            try {
                Entry e = new Entry(source, BroadcastSong.read(source, false));
                if (next.putIfAbsent(e.id, e) == null) list.add(e);
            } catch (IOException | RuntimeException bad) {
                warn.accept("Skipping " + source.file + ": " + bad.getMessage());
                list.add(new Entry(source, null));
            }
        }
        entries = Collections.unmodifiableMap(next);
        rows = Collections.unmodifiableList(list);
        ready = true;
    }

    public String publish(BroadcastSong data, UUID owner, int limit) throws IOException {
        BroadcastSong clean = data.forPublication();
        if (entries.containsKey(clean.id) || entries.containsKey(data.id)) return "duplicate";
        clean.pack(); // A published score must also fit the listener transfer budget.
        MusicEntry source = clean.publish(
            ModConfigDirectory.root(config)
                .resolve("music"),
            owner,
            limit);
        Entry e = new Entry(source, clean);
        Map<String, Entry> next = new LinkedHashMap<>(entries);
        List<Entry> list = new ArrayList<>(rows);
        next.put(e.id, e);
        list.add(e);
        entries = Collections.unmodifiableMap(next);
        rows = Collections.unmodifiableList(list);
        return "published";
    }
}
