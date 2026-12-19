package com.newmaa.othtech.common.music.registry;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.function.Consumer;

import com.newmaa.othtech.common.music.codec.MusicCodec;
import com.newmaa.othtech.common.music.codec.MusicCodecException;
import com.newmaa.othtech.common.music.codec.json.MusicJsonCodec;
import com.newmaa.othtech.common.music.codec.nbs.NbsCodec;
import com.newmaa.othtech.common.music.score.MusicScore;

public final class MusicEntry {

    public final Path file;
    public final String id;

    public MusicEntry(Path file) {
        this.file = file;
        String name = file.getFileName()
            .toString();
        this.id = name.substring(0, name.length() - 4);
    }

    public MusicScore load(Consumer<String> warn) throws IOException {
        return load(warn, ignored -> {});
    }

    public MusicScore load(Consumer<String> warn, Consumer<String> enhancementDigest) throws IOException {
        return read(warn, enhancementDigest, null);
    }

    public MusicScore loadForPlayback(Consumer<String> warn) throws IOException {
        return loadForPlayback(warn, ignored -> {}, ignored -> {});
    }

    public MusicScore loadForPlayback(Consumer<String> warn, Consumer<String> enhancementDigest,
        Consumer<String> correction) throws IOException {
        return read(warn, enhancementDigest, message -> {
            warn.accept(file.getFileName() + ": " + message);
            correction.accept(message);
        });
    }

    private MusicScore read(Consumer<String> warn, Consumer<String> enhancementDigest, Consumer<String> correction)
        throws IOException {
        if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) throw new IOException("Not a regular NBS file");
        byte[] raw = MusicCodec.read(file);
        NbsCodec codec = new NbsCodec();
        MusicScore score = correction == null ? codec.decode(raw) : codec.decodeForPlayback(raw, correction);
        Path side = file.resolveSibling(id + ".json");
        if (Files.notExists(side, LinkOption.NOFOLLOW_LINKS)) return score;
        try {
            if (!Files.isRegularFile(side, LinkOption.NOFOLLOW_LINKS)) throw new IOException("Not a regular JSON file");
            byte[] bytes = MusicCodec.read(side);
            MusicScore result = new MusicJsonCodec().attach(score, bytes);
            if (result.oth != null) enhancementDigest.accept(MusicCodec.digest(bytes));
            return result;
        } catch (IOException | MusicCodecException | SecurityException e) {
            warn.accept("Ignoring " + side + ": " + e.getMessage());
            return score;
        }
    }
}
