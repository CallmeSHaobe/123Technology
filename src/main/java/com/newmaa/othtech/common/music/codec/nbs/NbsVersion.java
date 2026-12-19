package com.newmaa.othtech.common.music.codec.nbs;

import static com.newmaa.othtech.common.music.codec.MusicCodecException.require;

public enum NbsVersion {

    CLASSIC(10),
    V1(16),
    V2(16),
    V3(16),
    V4(16),
    V5(16),
    V6(20);

    public final int builtins;

    NbsVersion(int builtins) {
        this.builtins = builtins;
    }

    public static NbsVersion of(int number) {
        require(number >= 0 && number <= 6, "Unsupported NBS version: " + number);
        return values()[number];
    }
}
