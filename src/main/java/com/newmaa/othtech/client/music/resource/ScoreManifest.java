package com.newmaa.othtech.client.music.resource;

import java.io.IOException;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.newmaa.othtech.api.music.LoopMode;
import com.newmaa.othtech.api.music.MusicRequest;
import com.newmaa.othtech.api.music.OTHScoreResource;
import com.newmaa.othtech.api.music.PerformanceMode;
import com.newmaa.othtech.common.music.codec.json.MusicJsonCodec;
import com.newmaa.othtech.common.music.registry.ScoreDefinition;
import com.newmaa.othtech.common.music.registry.ScoreDefinition.Source;

public final class ScoreManifest {

    private final Map<OTHScoreResource, ScoreDefinition> entries = new HashMap<>();

    public ScoreDefinition resolve(MusicRequest request) {
        return entries.getOrDefault(request.resource, ScoreDefinition.DEFAULT)
            .resolve(request);
    }

    // Apply a pack atomically. An incomplete override must not mask a working lower pack.
    public void overlay(String domain, byte[] data) throws IOException {
        Map<OTHScoreResource, ScoreDefinition> additions = new HashMap<>();
        try (JsonReader in = MusicJsonCodec.reader(data)) {
            in.beginObject();
            while (in.hasNext()) {
                OTHScoreResource id = OTHScoreResource.of(domain + ":" + in.nextName());
                Source source = Source.AUTO;
                PerformanceMode mode = PerformanceMode.STANDARD;
                LoopMode loop = LoopMode.SCORE;
                float volume = 1;
                int fadeIn = 0, fadeOut = 0;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                        case "source":
                            source = Source.valueOf(
                                in.nextString()
                                    .toUpperCase(Locale.ROOT));
                            break;
                        case "mode":
                            mode = PerformanceMode.valueOf(
                                in.nextString()
                                    .toUpperCase(Locale.ROOT));
                            break;
                        case "loop":
                            loop = LoopMode.valueOf(
                                in.nextString()
                                    .toUpperCase(Locale.ROOT));
                            break;
                        case "volume":
                            volume = (float) in.nextDouble();
                            break;
                        case "fadeInMs":
                            fadeIn = in.nextInt();
                            break;
                        case "fadeOutMs":
                            fadeOut = in.nextInt();
                            break;
                        default:
                            in.skipValue();
                    }
                }
                in.endObject();
                additions.put(id, new ScoreDefinition(source, mode, loop, volume, fadeIn, fadeOut));
            }
            in.endObject();
            if (in.peek() != JsonToken.END_DOCUMENT) throw new IOException("Trailing manifest data");
        }
        entries.putAll(additions);
    }
}
