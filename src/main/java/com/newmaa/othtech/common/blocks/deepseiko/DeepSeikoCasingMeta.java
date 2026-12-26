package com.newmaa.othtech.common.blocks.deepseiko;

public final class DeepSeikoCasingMeta {

    public static final int BLUBBER_CASING = 0;
    public static final int BALEEN_GRILLE = 2;
    public static final int ASSEMBLY_CASING = 4;
    public static final int CONDENSATE_ADAPTER = 6;
    public static final int BLUBBER_LIGHT = 7;
    public static final int BLUBBER_DARK = 8;

    // 1 (filler), 3 (tail frame) and 5 (UXV) retain their old textures for existing builds.
    static final int TEXTURE_COUNT = BLUBBER_DARK + 1;
    static final int[] ACTIVE = { BLUBBER_CASING, BALEEN_GRILLE, ASSEMBLY_CASING, CONDENSATE_ADAPTER, BLUBBER_LIGHT,
        BLUBBER_DARK };

    /** Old left, right and top fins are interchangeable level-one casings. */
    public static int canonical(int meta) {
        return meta >= 9 && meta <= 11 ? BLUBBER_CASING : meta;
    }

    private DeepSeikoCasingMeta() {}
}
