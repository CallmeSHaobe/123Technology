package com.newmaa.othtech.common.music.codec.nbs;

import static com.newmaa.othtech.common.music.codec.MusicCodecException.require;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import com.newmaa.othtech.common.music.score.MusicInstrument;
import com.newmaa.othtech.common.music.score.MusicLayer;
import com.newmaa.othtech.common.music.score.MusicMetadata;
import com.newmaa.othtech.common.music.score.MusicScore;
import com.newmaa.othtech.common.music.score.NoteEvent;
import com.newmaa.othtech.common.music.score.TempoMap;
import com.newmaa.othtech.common.music.validation.MusicLimits;

final class NbsWriter {

    private final ByteArrayOutputStream out = new ByteArrayOutputStream();

    private void word(int value) {
        out.write(value);
        out.write(value >>> 8);
    }

    private void integer(int value) {
        word(value);
        word(value >>> 16);
    }

    private void text(String value) {
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        require(out.size() + 4 + bytes.length <= MusicLimits.BYTES, "NBS too large");
        integer(bytes.length);
        out.write(bytes, 0, bytes.length);
    }

    byte[] write(MusicScore score, NbsVersion version, boolean allowLossy, List<String> warnings) {
        MusicMetadata m = score.metadata;
        TempoMap t = score.timeline;
        require(t.lengthTicks <= Short.MAX_VALUE, "Song exceeds signed NBS length (32767 ticks)");
        require(score.instruments.size() <= 256 - version.builtins, "Too many custom instruments for " + version);
        word(0);
        out.write(version.ordinal());
        out.write(version.builtins);
        word(t.lengthTicks);
        word(score.layers.size());
        text(m.title);
        text(m.author);
        text(m.originalAuthor);
        text(m.description);
        word(t.hundredths());
        out.write(m.autoSave ? 1 : 0);
        out.write(m.autoSaveMinutes);
        out.write(m.timeSignature);
        integer(m.minutesSpent);
        integer(m.leftClicks);
        integer(m.rightClicks);
        integer(m.blocksAdded);
        integer(m.blocksRemoved);
        text(m.source);
        out.write(t.loop ? 1 : 0);
        out.write(t.maxLoops);
        word(t.loopStart);

        int tick = -1, layer = -1, brass = 0;
        for (NoteEvent note : score.notes) {
            if (note.tick != tick) {
                if (tick >= 0) word(0);
                word(note.tick - tick);
                tick = note.tick;
                layer = -1;
            }
            word(note.layer - layer);
            layer = note.layer;
            int id = note.instrument;
            if (allowLossy && id >= version.builtins && id < 20) {
                id = id < 18 ? 6 : 5;
                brass++;
            }
            out.write(NbsInstrumentMapping.encode(id, version.builtins));
            out.write(note.key);
            out.write(note.velocity);
            out.write(note.panning);
            word(note.pitch);
        }
        if (brass > 0) warnings.add("Substituted " + brass + " brass notes with flute (16/17) or guitar (18/19)");
        if (tick >= 0) word(0);
        word(0);
        for (MusicLayer item : score.layers) {
            text(item.name);
            out.write(item.isSolo() ? 2 : item.locked ? 1 : 0);
            out.write(item.volume);
            out.write(item.panning);
        }
        out.write(score.instruments.size());
        for (MusicInstrument instrument : score.instruments) {
            text(instrument.name);
            text(instrument.sound);
            out.write(instrument.key);
            out.write(instrument.pressKey ? 1 : 0);
        }
        require(out.size() <= MusicLimits.BYTES, "NBS too large");
        return out.toByteArray();
    }
}
