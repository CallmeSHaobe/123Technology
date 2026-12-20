package com.newmaa.othtech.client.music.resource;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;

import net.minecraft.client.Minecraft;
import net.minecraft.util.ResourceLocation;

import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.client.music.sample.SampleResolver;
import com.newmaa.othtech.client.music.sample.VanillaAssetDownloader;

/** Shared resource snapshot. Resolving a bank only reads local files and the verified cache. */
public final class ClientSamples {

    private final Path dir;
    private final Supplier<String> assetsPath;
    private final VanillaAssetDownloader downloader;
    private final Queue<Runnable> tasks;
    private volatile Map<String, byte[]> resources = Collections.emptyMap();

    public ClientSamples(Path dir, Supplier<String> assetsPath, VanillaAssetDownloader downloader,
        Queue<Runnable> tasks) {
        this.dir = dir;
        this.assetsPath = assetsPath;
        this.downloader = downloader;
        this.tasks = tasks;
    }

    private byte[] readSound(String domain, String path) throws IOException {
        try (InputStream in = Minecraft.getMinecraft()
            .getResourceManager()
            .getResource(new ResourceLocation(domain, path))
            .getInputStream()) {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            byte[] block = new byte[8192];
            for (int k; (k = in.read(block)) != -1;) {
                if (bytes.size() + k > 524288) throw new IOException("Oversized resource");
                bytes.write(block, 0, k);
            }
            return bytes.toByteArray();
        }
    }

    private void capture() {
        Map<String, byte[]> map = new HashMap<>();
        for (int i = 0; i < 20; i++)
            for (String domain : new String[] { "minecraft", "minecraft_1.21.10", "etfuturum" }) {
                String path = "sounds/note/" + SampleResolver.name(i) + ".ogg";
                try {
                    map.put(domain + ":" + path, readSound(domain, path));
                } catch (IOException | RuntimeException ignored) {
                    map.put(domain + ":" + path, null);
                }
            }
        resources = map;
    }

    public void invalidate() {
        resources = Collections.emptyMap();
    }

    public SampleResolver resolver() {
        if (resources.isEmpty()) capture();
        Map<String, byte[]> snapshot = resources;
        String configured = assetsPath.get();
        Path assets = null;
        try {
            if (!configured.trim()
                .isEmpty()) assets = Paths.get(configured);
        } catch (InvalidPathException e) {
            OTHTechnology.LOG.warn("Invalid music assets path", e);
        }
        return new SampleResolver(dir.resolve("instruments"), assets, (domain, path) -> {
            String key = domain + ":" + path;
            if (snapshot.containsKey(key)) return snapshot.get(key);
            // Custom paths are discovered on the worker, but resource packs belong to the client thread.
            FutureTask<byte[]> read = new FutureTask<>(() -> snapshot == resources ? readSound(domain, path) : null);
            tasks.add(read);
            try {
                return read.get(2, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread()
                    .interrupt();
                throw new IOException(e);
            } catch (ExecutionException | TimeoutException e) {
                throw new IOException(e);
            } finally {
                read.cancel(false);
            }
        }, downloader);
    }
}
