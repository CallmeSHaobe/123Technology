package com.newmaa.othtech.client.music.resource;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.Callable;

import net.minecraft.client.resources.IResource;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.util.ResourceLocation;

import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.api.music.MusicRequest;
import com.newmaa.othtech.api.music.OTHScoreResource;
import com.newmaa.othtech.api.music.PerformanceMode;
import com.newmaa.othtech.client.music.engine.MusicEngine;
import com.newmaa.othtech.client.music.sample.SampleResolver;
import com.newmaa.othtech.common.music.codec.MusicCodec;
import com.newmaa.othtech.common.music.codec.MusicCodecException;
import com.newmaa.othtech.common.music.registry.ScoreDefinition;
import com.newmaa.othtech.common.music.registry.ScoreDefinition.Source;
import com.newmaa.othtech.common.music.score.MusicScore;

/** Each instance belongs to one resource pack generation. Only immutable snapshots leave the client thread. */
public final class ScoreResourceManager {

    private final IResourceManager packs;
    private final ClientSamples samples;
    private final ScoreManifest manifest = new ScoreManifest();
    private final ScoreCache cache = new ScoreCache();
    private final Set<String> warnings = new HashSet<>();

    public ScoreResourceManager(IResourceManager packs, ClientSamples samples) {
        this.packs = packs;
        this.samples = samples;
        for (String domain : packs.getResourceDomains()) {
            try {
                for (IResource resource : packs.getAllResources(new ResourceLocation(domain, "scores.json"))) {
                    try (InputStream in = resource.getInputStream()) {
                        manifest.overlay(domain, MusicCodec.read(in));
                    } catch (IOException | RuntimeException e) {
                        warn(domain + ":scores.json: " + e);
                    }
                }
            } catch (FileNotFoundException absent) {
                // Most resource domains do not declare any scores.
            } catch (IOException | RuntimeException e) {
                warn(domain + ":scores.json: " + e);
            }
        }
    }

    public synchronized void warn(String message) {
        if (warnings.add(message)) OTHTechnology.LOG.warn("Background music: " + message);
    }

    public ScoreDefinition definition(MusicRequest request) {
        return manifest.resolve(request);
    }

    private byte[] read(OTHScoreResource id, String extension) throws IOException {
        ResourceLocation path = new ResourceLocation(id.domain, "scores/" + id.path + extension);
        IResource resource;
        try {
            resource = packs.getResource(path);
        } catch (FileNotFoundException absent) {
            return null;
        }
        try (InputStream in = resource.getInputStream()) {
            return MusicCodec.read(in);
        }
    }

    public Callable<MusicEngine> snapshot(OTHScoreResource id, ScoreDefinition definition) throws IOException {
        MusicScore cached = cache.get(id);
        byte[] nbs = cached != null || definition.source == Source.JSON ? null : read(id, ".nbs");
        byte[] side = null;
        if (cached == null && definition.source != Source.NBS) {
            try {
                side = read(id, ".json");
            } catch (IOException | MusicCodecException e) {
                if (nbs == null) throw e;
                warn(id + ": ignoring enhancement: " + e);
            }
        }
        byte[] json = side;
        SampleResolver resolver = samples.resolver();
        return () -> {
            MusicScore score = cached != null ? cached : cache.decode(id, nbs, json, this::warn);
            boolean enhanced = definition.mode != PerformanceMode.STANDARD && score.oth != null;
            MusicCodecException.require(
                enhanced || definition.mode != PerformanceMode.ENHANCED_REQUIRED,
                "Enhanced score required: " + id);
            if (Thread.currentThread()
                .isInterrupted()) throw new InterruptedException();
            return new MusicEngine(score, resolver.resolve(score), enhanced, 128);
        };
    }
}
