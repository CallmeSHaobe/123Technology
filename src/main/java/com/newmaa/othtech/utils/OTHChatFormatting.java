package com.newmaa.othtech.utils;

/**
 * Import the string constants for expressions such as {@code GREEN + BOLD + text + RESET}.
 * Use {@link Code} when iterating over formats or looking one up by name.
 */
public final class OTHChatFormatting {

    private OTHChatFormatting() {}

    public enum Code {

        BLACK("§0"),
        DARK_BLUE("§1"),
        DARK_GREEN("§2"),
        DARK_AQUA("§3"),
        DARK_RED("§4"),
        DARK_PURPLE("§5"),
        GOLD("§6"),
        GRAY("§7"),
        DARK_GRAY("§8"),
        BLUE("§9"),
        GREEN("§a"),
        AQUA("§b"),
        RED("§c"),
        LIGHT_PURPLE("§d"),
        YELLOW("§e"),
        WHITE("§f"),
        OBFUSCATED("§k"),
        BOLD("§l"),
        STRIKETHROUGH("§m"),
        UNDERLINE("§n"),
        ITALIC("§o"),
        RESET("§r"),
        RAINBOW("§q"),
        EXTENDED_H("§h"),
        EXTENDED_U("§u"),
        EXTENDED_Z("§z");

        private final String code;

        Code(String code) {
            this.code = code;
        }

        public String getFormattingCode() {
            return code;
        }

        @Override
        public String toString() {
            return code;
        }
    }

    // Java needs a String operand even when the first two terms are both formatting codes.
    public static final String BLACK = Code.BLACK.code;
    public static final String DARK_BLUE = Code.DARK_BLUE.code;
    public static final String DARK_GREEN = Code.DARK_GREEN.code;
    public static final String DARK_AQUA = Code.DARK_AQUA.code;
    public static final String DARK_RED = Code.DARK_RED.code;
    public static final String DARK_PURPLE = Code.DARK_PURPLE.code;
    public static final String GOLD = Code.GOLD.code;
    public static final String GRAY = Code.GRAY.code;
    public static final String DARK_GRAY = Code.DARK_GRAY.code;
    public static final String BLUE = Code.BLUE.code;
    public static final String GREEN = Code.GREEN.code;
    public static final String AQUA = Code.AQUA.code;
    public static final String RED = Code.RED.code;
    public static final String LIGHT_PURPLE = Code.LIGHT_PURPLE.code;
    public static final String YELLOW = Code.YELLOW.code;
    public static final String WHITE = Code.WHITE.code;
    public static final String OBFUSCATED = Code.OBFUSCATED.code;
    public static final String BOLD = Code.BOLD.code;
    public static final String STRIKETHROUGH = Code.STRIKETHROUGH.code;
    public static final String UNDERLINE = Code.UNDERLINE.code;
    public static final String ITALIC = Code.ITALIC.code;
    public static final String RESET = Code.RESET.code;
    public static final String RAINBOW = Code.RAINBOW.code;
    public static final String EXTENDED_H = Code.EXTENDED_H.code;
    public static final String EXTENDED_U = Code.EXTENDED_U.code;
    public static final String EXTENDED_Z = Code.EXTENDED_Z.code;

    /** Apply one color per visible character, keeping the original spacing. */
    public static String cycleColors(String text, String... colors) {
        if (colors.length == 0 || text.indexOf('§') >= 0) return text;
        StringBuilder result = new StringBuilder();
        int index = 0;
        for (int offset = 0; offset < text.length();) {
            int point = text.codePointAt(offset);
            if (!Character.isWhitespace(point)) result.append(colors[index++ % colors.length]);
            result.appendCodePoint(point);
            offset += Character.charCount(point);
        }
        return result.toString();
    }

    /** Angelica RGB. The leading reset keeps NEI from treating §x as a tooltip handler ID. */
    public static String rgb(int color) {
        if ((color & 0xFF000000) != 0) throw new IllegalArgumentException("Expected a 24-bit RGB color");
        StringBuilder result = new StringBuilder(16).append(RESET)
            .append("§x");
        for (int shift = 20; shift >= 0; shift -= 4) {
            result.append('§')
                .append("0123456789ABCDEF".charAt((color >>> shift) & 15));
        }
        return result.toString();
    }
}
