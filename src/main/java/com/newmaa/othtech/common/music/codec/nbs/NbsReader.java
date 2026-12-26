package com.newmaa.othtech.common.music.codec.nbs;

import static com.newmaa.othtech.common.music.codec.MusicCodecException.require;

import java.nio.BufferUnderflowException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import com.newmaa.othtech.common.music.codec.MusicCodec;
import com.newmaa.othtech.common.music.codec.MusicCodecException;
import com.newmaa.othtech.common.music.score.MusicInstrument;
import com.newmaa.othtech.common.music.score.MusicLayer;
import com.newmaa.othtech.common.music.score.MusicMetadata;
import com.newmaa.othtech.common.music.score.MusicScore;
import com.newmaa.othtech.common.music.score.NoteEvent;
import com.newmaa.othtech.common.music.score.TempoMap;
import com.newmaa.othtech.common.music.validation.MusicLimits;

final class NbsReader {

    private final ByteBuffer input;
    private final Consumer<String> playbackWarning;
    private int corrections;
    private String firstCorrection;

    NbsReader(byte[] bytes, Consumer<String> playbackWarning) {
        require(bytes.length <= MusicLimits.BYTES, "NBS too large");
        this.playbackWarning = playbackWarning;
        input = ByteBuffer.wrap(bytes)
            .order(ByteOrder.LITTLE_ENDIAN);
    }

    private int u8() {
        return input.get() & 255;
    }

    private int level(String field, int max) {
        int value = u8();
        if (playbackWarning == null || value <= max) return value;
        if (corrections++ == 0)
            firstCorrection = field + " " + value + " -> " + max + " at byte " + (input.position() - 1);
        return max;
    }

    private boolean flag() {
        int value = u8();
        require(value <= 1, "Invalid NBS flag");
        return value == 1;
    }

    private int natural() {
        int value = input.getShort();
        require(value >= 0, "Negative NBS size or jump");
        return value;
    }

    private String text() {
        int length = input.getInt();
        require(length >= 0 && length <= MusicLimits.STRING_BYTES && length <= input.remaining(), "Invalid NBS string");
        ByteBuffer slice = input.slice();
        slice.limit(length);
        input.position(input.position() + length);
        try {
            return StandardCharsets.UTF_8.newDecoder()
                .decode(slice)
                .toString();
        } catch (CharacterCodingException legacy) {
            slice.rewind();
            return StandardCharsets.ISO_8859_1.decode(slice)
                .toString();
        }
    }

    MusicScore read() {
        try {
            MusicScore score = song();
            if (corrections > 0) playbackWarning
                .accept("Clamped " + corrections + " NBS values for playback; first: " + firstCorrection);
            return score;
        } catch (BufferUnderflowException e) {
            throw new MusicCodecException("Truncated NBS at byte " + input.position(), e);
        }
    }

    private MusicScore song() {
        int length = natural();
        int v = length == 0 ? u8() : 0;
        require(length != 0 || v != 0, "Invalid NBS header");
        NbsVersion version = NbsVersion.of(v);
        int builtins = v == 0 ? version.builtins : u8();
        require(builtins > 0 && builtins <= version.builtins, "Invalid built-in instrument count");
        if (v >= 3) length = natural();
        int height = natural();
        require(height <= MusicLimits.LAYERS, "Too many layers");
        String title = text(), author = text(), original = text(), description = text();
        int tempo = natural();
        MusicMetadata metadata = new MusicMetadata(
            title,
            author,
            original,
            description,
            flag(),
            u8(),
            u8(),
            input.getInt(),
            input.getInt(),
            input.getInt(),
            input.getInt(),
            input.getInt(),
            text());
        boolean loop = v >= 4 && flag();
        int loops = v >= 4 ? u8() : 0, start = v >= 4 ? natural() : 0;
        List<NoteEvent> notes = new ArrayList<>();
        int tick = -1;
        for (int jump; (jump = natural()) != 0;) {
            require(tick < Integer.MAX_VALUE - jump, "Tick overflow");
            tick += jump;
            int layer = -1;
            for (int step; (step = natural()) != 0;) {
                layer += step;
                require(layer < height && notes.size() < MusicLimits.NOTES, "Layer or note limit exceeded");
                notes.add(
                    new NoteEvent(
                        tick,
                        layer,
                        NbsInstrumentMapping.decode(u8(), builtins),
                        u8(),
                        v >= 4 ? level("velocity", 100) : 100,
                        v >= 4 ? level("panning", 200) : 100,
                        v >= 4 ? input.getShort() : 0));
            }
            require(layer >= 0, "Empty NBS tick");
        }
        // Old editors sometimes store the last occupied tick instead of its exclusive end.
        TempoMap timeline = new TempoMap(tempo, Math.max(length, tick + 1), loop, loops, start);
        List<MusicLayer> layers = new ArrayList<>();
        boolean layerSection = input.hasRemaining();
        for (int i = 0; i < height; i++) {
            if (!layerSection) {
                layers.add(new MusicLayer(i, "", false, 100, 100));
                continue;
            }
            String name = text();
            int state = v >= 4 ? u8() : 0;
            require(state <= 2, "Invalid NBS layer state " + state + " on layer " + i);
            int volume = level("volume", 100);
            int panning = v >= 2 ? level("layer panning", 200) : 100;
            layers.add(new MusicLayer(i, name, state == 1, state == 2, volume, panning));
        }
        List<MusicInstrument> instruments = new ArrayList<>();
        int count = input.hasRemaining() ? u8() : 0;
        require(count <= (v < 5 ? 18 : 256 - version.builtins), "Too many custom instruments");
        for (int i = 0; i < count; i++) instruments.add(new MusicInstrument(text(), text(), u8(), flag()));
        require(!input.hasRemaining(), "Unexpected trailing NBS data");
        return new MusicScore(metadata, timeline, layers, instruments, notes, null, MusicCodec.digest(input.array()));
    }
}
