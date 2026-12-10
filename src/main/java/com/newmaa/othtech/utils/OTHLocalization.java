package com.newmaa.othtech.utils;

import net.minecraft.util.StatCollector;

/** Looks up existing .lang keys in Minecraft's current language without caching translated text. */
public final class OTHLocalization {

    private OTHLocalization() {}

    public static String text(String key) {
        return StatCollector.translateToLocal(key);
    }

    public static String format(String key, Object... arguments) {
        return StatCollector.translateToLocalFormatted(key, arguments);
    }

    /** Safe to keep in a static field: the scope stores a key prefix, never a translated value. */
    public static Scope scope(String prefix) {
        return new Scope(prefix);
    }

    public static final class Scope {

        private final String prefix;

        private Scope(String prefix) {
            this.prefix = prefix + ".";
        }

        public String text(String suffix) {
            return OTHLocalization.text(prefix + suffix);
        }

        public String format(String suffix, Object... arguments) {
            return OTHLocalization.format(prefix + suffix, arguments);
        }
    }
}
