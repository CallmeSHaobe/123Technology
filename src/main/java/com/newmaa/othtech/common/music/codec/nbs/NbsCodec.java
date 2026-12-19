package com.newmaa.othtech.common.music.codec.nbs;

import static com.newmaa.othtech.common.music.codec.MusicCodecException.require;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import com.newmaa.othtech.common.music.codec.MusicCodec;
import com.newmaa.othtech.common.music.codec.MusicConversionResult;
import com.newmaa.othtech.common.music.score.MusicScore;

public final class NbsCodec implements MusicCodec {

    @Override
    public MusicScore decode(byte[] bytes) {
        return new NbsReader(bytes, null).read();
    }

    public MusicScore decodeForPlayback(byte[] bytes, Consumer<String> warning) {
        return new NbsReader(bytes, warning).read();
    }

    @Override
    public byte[] encode(MusicScore score) {
        return export(score, NbsVersion.V6, false).bytes;
    }

    public MusicConversionResult export(MusicScore score, NbsVersion version, boolean allowLossy) {
        require(version == NbsVersion.V5 || version == NbsVersion.V6, "Only NBS v5/v6 can be written");
        List<String> warnings = new ArrayList<>();
        if (score.oth != null) {
            warnings.add(
                "NBS retains the tick grid only; omits " + score.oth.events.size()
                    + " precise events, duration, track grouping, tuning and effects. Use musicExportPair to preserve them.");
            require(allowLossy, warnings.get(0));
        }
        return new MusicConversionResult(new NbsWriter().write(score, version, allowLossy, warnings), warnings);
    }
}
