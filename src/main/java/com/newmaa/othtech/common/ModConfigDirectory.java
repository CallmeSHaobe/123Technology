package com.newmaa.othtech.common;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;

public final class ModConfigDirectory {

    public static final String NAME = "123Technology";

    private ModConfigDirectory() {}

    public static Path root(Path config) {
        return config.resolve(NAME);
    }

    public static File configFile(File original) {
        Path legacy = original.toPath()
            .toAbsolutePath();
        Path target = root(legacy.getParent()).resolve(legacy.getFileName());
        try {
            Files.createDirectories(target.getParent());
            if (Files.notExists(target, LinkOption.NOFOLLOW_LINKS)) {
                if (original.getName()
                    .equals("123technology.cfg") && Files.notExists(legacy)) {
                    legacy = legacy.resolveSibling("123Technology.cfg");
                }
                if (Files.isRegularFile(legacy)) Files.move(legacy, target);
            }
            return target.toFile();
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot prepare 123Technology configuration: " + target, e);
        }
    }

    public static void prepareMusic(Path config) throws IOException {
        Path root = root(config);
        Path legacy = config.resolve("123technology");
        if (Files.isDirectory(legacy, LinkOption.NOFOLLOW_LINKS)) {
            if (Files.exists(root) && Files.isSameFile(legacy, root)) {
                // Files.move treats a case-only rename as a no-op on Windows.
                if (legacy.toRealPath()
                    .getFileName()
                    .toString()
                    .equals("123technology")
                    && !legacy.toFile()
                        .renameTo(root.toFile())) {
                    throw new IOException("Cannot normalize directory case: " + root);
                }
                return;
            }
            Files.createDirectories(root);
            for (String name : new String[] { "music", "music-player", "music-cache" }) {
                Path source = legacy.resolve(name), target = root.resolve(name);
                if (Files.isDirectory(source, LinkOption.NOFOLLOW_LINKS)
                    && Files.notExists(target, LinkOption.NOFOLLOW_LINKS)) Files.move(source, target);
            }
        }
    }
}
