package com.newmaa.othtech.common.music.broadcast;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

import com.newmaa.othtech.common.music.codec.MusicCodec;
import com.newmaa.othtech.common.music.codec.json.MusicJsonCodec;
import com.newmaa.othtech.common.music.codec.nbs.NbsCodec;
import com.newmaa.othtech.common.music.registry.MusicEntry;
import com.newmaa.othtech.common.music.score.MusicLayer;
import com.newmaa.othtech.common.music.score.MusicMetadata;
import com.newmaa.othtech.common.music.score.MusicScore;
import com.newmaa.othtech.common.music.score.MusicTrack;
import com.newmaa.othtech.common.music.validation.MusicLimits;

/** A public score is identified by both files, never by a client-supplied path. */
public final class BroadcastSong {

    public static final int MAX_WIRE = 8 * 1024 * 1024;
    public final byte[] nbs, json;
    public final String id;
    public final MusicScore score;

    private BroadcastSong(byte[] nbs, byte[] json, MusicScore score) {
        this.nbs = nbs;
        this.json = json;
        this.score = score;
        id = MusicCodec.digest(nbs) + MusicCodec.digest(json);
    }

    public static BroadcastSong read(MusicEntry entry, boolean strict) throws IOException {
        if (!Files.isRegularFile(entry.file, LinkOption.NOFOLLOW_LINKS)) throw new IOException("Missing NBS");
        byte[] nbs = MusicCodec.read(entry.file);
        MusicScore base = new NbsCodec().decodeForPlayback(nbs, ignored -> {});
        Path side = entry.file.resolveSibling(entry.id + ".json");
        if (Files.isRegularFile(side, LinkOption.NOFOLLOW_LINKS)) {
            try {
                byte[] json = MusicCodec.read(side);
                MusicScore attached = new MusicJsonCodec().attach(base, json);
                if (attached.oth != null) return new BroadcastSong(nbs, json, attached);
            } catch (IOException | RuntimeException e) {
                if (strict) throw e;
            }
        }
        return new BroadcastSong(nbs, new byte[0], base);
    }

    // Rebuild uploads on BOTH sides: discard embedded import paths, edit statistics and unknown fields.
    public BroadcastSong forPublication() {
        return forPublication("");
    }

    public BroadcastSong forPublication(String fallbackTitle) {
        MusicMetadata m = score.metadata;
        String title = m.title.trim()
            .isEmpty() ? display(fallbackTitle) : m.title;
        MusicMetadata clean = new MusicMetadata(
            title,
            m.author,
            m.originalAuthor,
            m.description,
            false,
            10,
            m.timeSignature,
            0,
            0,
            0,
            0,
            0,
            "");
        MusicScore base = new MusicScore(
            clean,
            score.timeline,
            score.layers,
            score.instruments,
            score.notes,
            null,
            null);
        NbsCodec codec = new NbsCodec();
        byte[] bytes = codec.encode(base);
        MusicScore result = codec.decode(bytes)
            .withEnhancement(score.oth, MusicCodec.digest(bytes));
        return new BroadcastSong(bytes, score.oth == null ? new byte[0] : new MusicJsonCodec().encode(result), result);
    }

    public static String display(String value) {
        String clean = value.replaceAll("[\\p{Cc}\\p{Cf}\\u00a7]", " ")
            .trim();
        return clean.substring(0, Math.min(clean.length(), 80));
    }

    public List<String> tracks() {
        List<String> names = new ArrayList<>();
        boolean[] used = new boolean[score.layers.size()];
        if (score.oth != null) for (MusicTrack t : score.oth.tracks) {
            names.add(display(t.name.isEmpty() ? t.id : t.name));
            for (int layer : t.layers) used[layer] = true;
        }
        for (MusicLayer l : score.layers)
            if (!used[l.id]) names.add(display(l.name.isEmpty() ? "#" + (l.id + 1) : l.name));
        return names;
    }

    public byte[] pack() throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(new GZIPOutputStream(buffer))) {
            out.writeInt(nbs.length);
            out.writeInt(json.length);
            out.write(nbs);
            out.write(json);
        }
        if (buffer.size() > MAX_WIRE) throw new IOException("Transfer too large");
        return buffer.toByteArray();
    }

    public static BroadcastSong unpack(byte[] data, String expected) throws IOException {
        if (data.length > MAX_WIRE) throw new IOException("Transfer too large");
        try (DataInputStream in = new DataInputStream(new GZIPInputStream(new ByteArrayInputStream(data)))) {
            int a = in.readInt(), b = in.readInt();
            if (a <= 0 || a > MusicLimits.BYTES || b < 0 || b > MusicLimits.BYTES)
                throw new IOException("Invalid sizes");
            byte[] nbs = new byte[a], json = new byte[b];
            in.readFully(nbs);
            in.readFully(json);
            if (in.read() != -1 || !(MusicCodec.digest(nbs) + MusicCodec.digest(json)).equals(expected))
                throw new IOException("Score mismatch");
            MusicScore score = new NbsCodec().decodeForPlayback(nbs, ignored -> {});
            if (b != 0) score = new MusicJsonCodec().attach(score, json);
            return new BroadcastSong(nbs, json, score);
        }
    }

    /** Single writer. Publish the NBS last so an incomplete pair is never indexed. */
    public MusicEntry publish(Path dir, UUID owner, int quota) throws IOException {
        if (!Files.isDirectory(dir, LinkOption.NOFOLLOW_LINKS)) throw new IOException("Invalid music directory");
        String prefix = "oth-" + owner + "-";
        long count = 0, total = 0;
        try (java.nio.file.DirectoryStream<Path> files = Files.newDirectoryStream(dir, "oth-*.nbs")) {
            for (Path file : files) {
                if (file.getFileName()
                    .toString()
                    .startsWith(prefix)) count++;
                total++;
            }
        }
        if (count >= quota || total >= 256) throw new IOException("Upload quota exceeded");
        String stem = prefix + id.substring(0, 32) + id.substring(64, 96);
        Path dest = dir.resolve(stem + ".nbs"), side = dir.resolve(stem + ".json");
        Path tmp = Files.createTempFile(dir, ".score", ".part");
        boolean written = false;
        try {
            if (Files.exists(dest, LinkOption.NOFOLLOW_LINKS) || Files.exists(side, LinkOption.NOFOLLOW_LINKS))
                throw new IOException("Already exists");
            if (json.length > 0) {
                Files.write(tmp, json);
                Files.move(tmp, side);
                written = true;
                tmp = Files.createTempFile(dir, ".score", ".part");
            }
            Files.write(tmp, nbs);
            Files.move(tmp, dest);
            return new MusicEntry(dest);
        } catch (IOException e) {
            if (written) Files.deleteIfExists(side);
            throw e;
        } finally {
            Files.deleteIfExists(tmp);
        }
    }
}
