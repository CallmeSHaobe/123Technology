package com.newmaa.othtech.common.music.registry;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public final class InstrumentRegistry {

    public static final List<String> BUILTINS = Collections.unmodifiableList(
        Arrays.asList(
            "harp",
            "bass",
            "basedrum",
            "snare",
            "hat",
            "guitar",
            "flute",
            "bell",
            "chime",
            "xylophone",
            "iron_xylophone",
            "cow_bell",
            "didgeridoo",
            "bit",
            "banjo",
            "pling",
            "trumpet",
            "trumpet_exposed",
            "trumpet_weathered",
            "trumpet_oxidized"));

    private InstrumentRegistry() {}

    public static int id(String sample) {
        switch (sample) {
            case "bd":
                return 2;
            case "icechime":
                return 8;
            case "xylobone":
                return 9;
            default:
                return BUILTINS.indexOf(sample);
        }
    }
}
