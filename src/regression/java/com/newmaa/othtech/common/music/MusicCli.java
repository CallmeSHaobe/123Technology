package com.newmaa.othtech.common.music;

import static com.newmaa.othtech.common.music.codec.MusicCodecException.require;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.newmaa.othtech.common.music.codec.MusicCodec;
import com.newmaa.othtech.common.music.codec.MusicConversionResult;
import com.newmaa.othtech.common.music.codec.json.MusicJsonCodec;
import com.newmaa.othtech.common.music.codec.nbs.NbsCodec;
import com.newmaa.othtech.common.music.codec.nbs.NbsVersion;
import com.newmaa.othtech.common.music.registry.MusicEntry;
import com.newmaa.othtech.common.music.score.MusicScore;

public final class MusicCli {

    private MusicCli() {}

    public static void main(String[] args) throws IOException {
        String command = args[0];
        require(!args[1].isEmpty(), "Specify -Pinput=<file>");
        Path input = Paths.get(args[1]);
        boolean overwrite = Boolean.parseBoolean(args[3]);
        boolean lossy = Boolean.parseBoolean(args[4]);
        NbsVersion version = NbsVersion.of(Integer.parseInt(args[5]));
        MusicJsonCodec json = new MusicJsonCodec();
        NbsCodec nbs = new NbsCodec();
        List<String> warnings = new ArrayList<>();
        boolean production = command.equals("musicImportEvents");
        MusicScore score;
        if (production) score = ProductionEvents.decode(
            MusicCodec.read(input),
            input.getFileName()
                .toString());
        else if (suffix(input, ".nbs")) score = new MusicEntry(input).load(warnings::add);
        else {
            require(suffix(input, ".json"), "Expected .nbs or .json");
            score = json.decode(MusicCodec.read(input));
        }
        warnings.forEach(System.err::println);
        System.out.printf(
            Locale.ROOT,
            "%s | %d notes | %d layers | %d instruments used | %.2f TPS | %d us | %s%n",
            score.metadata.title,
            score.notes.size(),
            score.layers.size(),
            score.notes.stream()
                .mapToInt(n -> n.instrument)
                .distinct()
                .count(),
            score.timeline.tempo,
            score.oth == null ? score.timeline.timeUs(score.timeline.lengthTicks) : score.oth.durationUs,
            score.oth == null ? "standard"
                : score.oth.tracks.size() + " tracks, " + score.oth.events.size() + " enhanced events");
        if (command.equals("musicInfo")) return;
        if (command.equals("musicValidate")) {
            require(warnings.isEmpty(), "Invalid sidecar; game will use standard NBS");
            return;
        }
        require(!args[2].isEmpty(), "Specify -Poutput=<file>");
        Path output = Paths.get(args[2])
            .toAbsolutePath()
            .normalize();
        check(output, overwrite);
        if (production || command.equals("musicExportPair")) {
            require(suffix(output, ".nbs"), "Pair output must be .nbs");
            Path side = output.resolveSibling(new MusicEntry(output).id + ".json");
            check(side, overwrite);
            byte[] base = nbs.export(score.withEnhancement(null, null), version, false).bytes;
            MusicScore bound = nbs.decode(base);
            byte[] enhanced = json.encode(bound.withEnhancement(score.oth, bound.nbsSha256));
            json.attach(bound, enhanced);
            write(output, base, overwrite);
            write(side, enhanced, overwrite);
        } else if (suffix(output, ".json")) {
            write(output, json.encode(score), overwrite);
        } else {
            require(suffix(output, ".nbs"), "Expected .nbs or .json output");
            MusicConversionResult result = nbs.export(score, version, lossy);
            result.warnings.forEach(System.err::println);
            write(output, result.bytes, overwrite);
        }
    }

    private static boolean suffix(Path path, String extension) {
        return path.getFileName()
            .toString()
            .toLowerCase(Locale.ROOT)
            .endsWith(extension);
    }

    private static void check(Path path, boolean overwrite) {
        require(
            Files.notExists(path, LinkOption.NOFOLLOW_LINKS)
                || (overwrite && Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)),
            "Output exists or is not a regular file: " + path + " (use -Poverwrite=true for regular files)");
    }

    private static void write(Path file, byte[] data, boolean overwrite) throws IOException {
        Path tmp = Files.createTempFile(Files.createDirectories(file.getParent()), ".music-", ".tmp");
        try {
            Files.write(tmp, data);
            if (overwrite) Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            else Files.move(tmp, file);
            System.out.println(file + " (" + data.length + " bytes)");
        } finally {
            Files.deleteIfExists(tmp);
        }
    }
}
