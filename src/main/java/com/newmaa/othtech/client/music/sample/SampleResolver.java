package com.newmaa.othtech.client.music.sample;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.newmaa.othtech.common.music.registry.InstrumentRegistry;
import com.newmaa.othtech.common.music.score.MusicInstrument;
import com.newmaa.othtech.common.music.score.MusicScore;

public final class SampleResolver {

    public interface Resources {

        byte[] read(String domain, String name) throws IOException;
    }

    private final Path pack, assets;
    private final Resources resources;
    private final VanillaAssetDownloader cache;

    public SampleResolver(Path pack, Path assets, Resources resources, VanillaAssetDownloader cache) {
        this.pack = pack;
        this.assets = assets;
        this.resources = resources;
        this.cache = cache;
    }

    public static String name(int i) {
        return i == 2 ? "bd" : i == 8 ? "icechime" : i == 9 ? "xylobone" : InstrumentRegistry.BUILTINS.get(i);
    }

    private static boolean decode(SampleBank bank, int id, String source, byte[] data) {
        if (data == null) return false;
        try {
            return bank.put(InstrumentSample.decode(data, id, source));
        } catch (IOException | RuntimeException e) {
            return false;
        }
    }

    private static boolean local(SampleBank bank, int id, Path base, String file, String source) {
        try {
            Path f = base.resolve(file)
                .normalize();
            if (!f.startsWith(base) || !Files.isRegularFile(f, LinkOption.NOFOLLOW_LINKS)
                || !f.toRealPath()
                    .startsWith(base.toRealPath())
                || Files.size(f) > 4194304) return false;
            return decode(bank, id, source, Files.readAllBytes(f));
        } catch (IOException | RuntimeException e) {
            return false;
        }
    }

    public boolean hasMissingCustom(MusicScore score, int[] ids) {
        if (score.instruments.isEmpty()) return false;
        SampleBank bank = new SampleBank();
        Map<Integer, String> pending = new HashMap<>();
        for (int id : ids) if (id >= 20) custom(bank, id, score.instruments.get(id - 20), pending);
        resolveAssets(bank, pending);
        for (int id : ids) if (id >= 20 && bank.get(id).id != id) return true;
        return false;
    }

    private void custom(SampleBank bank, int id, MusicInstrument instrument, Map<Integer, String> pending) {
        String name = instrument.sound.replace('\\', '/');
        if (!name.toLowerCase(Locale.ROOT)
            .matches(".+\\.(ogg|wav)")) return;
        if (local(bank, id, pack.resolve("custom"), name, "custom")) return;
        // NBS commonly omits the sounds/ component of vanilla resource paths.
        if (name.length() > 256 || !name.matches("minecraft/[a-z0-9_/-]+\\.ogg") || name.contains("//")) return;
        String path = name.substring("minecraft/".length());
        if (!path.startsWith("sounds/")) path = "sounds/" + path;
        if (resources != null) try {
            if (decode(bank, id, "minecraft", resources.read("minecraft", path))) return;
        } catch (IOException | RuntimeException ignored) {}
        pending.put(id, "minecraft/" + path);
    }

    public SampleBank resolve(MusicScore score) {
        SampleBank bank = new SampleBank();
        for (int i = 0; i < 20; i++) {
            for (String n : new String[] { InstrumentRegistry.BUILTINS.get(i), name(i) }) {
                if (local(bank, i, pack, n + ".ogg", "pack") || local(bank, i, pack, n + ".wav", "pack")) break;
            }
            if (resources != null && bank.get(i).id != i)
                for (String domain : new String[] { "minecraft", "minecraft_1.21.10", "etfuturum" }) {
                    try {
                        if (decode(bank, i, domain, resources.read(domain, "sounds/note/" + name(i) + ".ogg"))) break;
                    } catch (IOException | RuntimeException ignored) {}
                }
        }
        Map<Integer, String> pending = new HashMap<>();
        for (int i : bank.missing()) pending.put(i, "minecraft/sounds/note/" + name(i) + ".ogg");
        resolveAssets(bank, pending);
        if (cache != null) try {
            JsonObject index = cache.cachedIndex();
            for (int i : bank.missing()) decode(bank, i, "26.1", cache.cached(index, i));
        } catch (IOException ignored) {}
        if (score != null) {
            pending.clear();
            score.notes.stream()
                .mapToInt(n -> n.instrument)
                .filter(id -> id >= 20 && !score.isTempoChanger(id))
                .distinct()
                .forEach(id -> custom(bank, id, score.instruments.get(id - 20), pending));
            resolveAssets(bank, pending);
        }
        return bank;
    }

    private void resolveAssets(SampleBank bank, Map<Integer, String> pending) {
        if (assets != null && !pending.isEmpty()) {
            pending.entrySet()
                .removeIf(e -> local(bank, e.getKey(), assets, e.getValue(), "assets"));
            if (pending.isEmpty()) return;
            try (DirectoryStream<Path> indexes = Files.newDirectoryStream(assets.resolve("indexes"), "*.json")) {
                List<Path> paths = new ArrayList<>();
                indexes.forEach(paths::add);
                paths.sort(Collections.reverseOrder());
                for (Path p : paths) {
                    if (pending.isEmpty()) break;
                    try (Reader r = Files.newBufferedReader(p)) {
                        if (Files.size(p) > 8388608) continue;
                        JsonObject objects = new JsonParser().parse(r)
                            .getAsJsonObject()
                            .getAsJsonObject("objects");
                        pending.entrySet()
                            .removeIf(e -> {
                                String hash = VanillaAssetDownloader.hash(objects, e.getValue());
                                return hash != null && local(
                                    bank,
                                    e.getKey(),
                                    assets,
                                    "objects/" + hash.substring(0, 2) + "/" + hash,
                                    "assets:" + p.getFileName());
                            });
                    } catch (IOException | RuntimeException ignored) {}
                }
            } catch (IOException ignored) {}
        }
    }
}
