package com.newmaa.othtech.client.music.resource;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

import com.newmaa.othtech.api.music.OTHScoreResource;
import com.newmaa.othtech.common.music.codec.MusicCodecException;
import com.newmaa.othtech.common.music.codec.json.MusicJsonCodec;
import com.newmaa.othtech.common.music.codec.nbs.NbsCodec;
import com.newmaa.othtech.common.music.score.MusicScore;

/** One cache per resource generation; old loads can only populate their own generation. */
public final class ScoreCache {

    private final Map<OTHScoreResource, MusicScore> entries = new LinkedHashMap<>(8, .75f, true);
    private int notes;

    public synchronized MusicScore get(OTHScoreResource id) {
        return entries.get(id);
    }

    public MusicScore decode(OTHScoreResource id, byte[] nbs, byte[] json, Consumer<String> warn) {
        MusicCodecException.require(nbs != null || json != null, "No score: " + id);
        MusicJsonCodec codec = new MusicJsonCodec();
        MusicScore score = nbs == null ? codec.decode(json) : new NbsCodec().decode(nbs);
        if (nbs != null && json != null) {
            try {
                score = codec.attach(score, json);
            } catch (MusicCodecException badSidecar) {
                warn.accept(id + ": ignoring enhancement: " + badSidecar.getMessage());
            }
        }
        if (score.notes.size() <= 100000) remember(id, score);
        return score;
    }

    private synchronized void remember(OTHScoreResource id, MusicScore score) {
        MusicScore previous = entries.put(id, score);
        if (previous != null) notes -= previous.notes.size();
        notes += score.notes.size();
        while (entries.size() > 8 || notes > 100000) {
            notes -= entries.remove(
                entries.keySet()
                    .iterator()
                    .next()).notes.size();
        }
    }
}
