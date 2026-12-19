package com.newmaa.othtech.common.music.codec.nbs;

import static com.newmaa.othtech.common.music.codec.MusicCodecException.require;

final class NbsInstrumentMapping {

    private NbsInstrumentMapping() {}

    static int decode(int raw, int builtins) {
        return raw < builtins ? raw : 20 + raw - builtins;
    }

    static int encode(int id, int builtins) {
        require(id < builtins || id >= 20, "NBS v5 cannot represent brass instrument " + id);
        return id < builtins ? id : builtins + id - 20;
    }
}
