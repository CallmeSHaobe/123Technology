package com.newmaa.othtech.common.machine.mint;

/** Physical item metadata starts at zero. The die library, circuits, recipes and art use one-based numbers. */
final class MintDieIds {

    static final String NAME = "othMintDie";
    static final int COUNT = MintMath.GT_GOLD - 1;

    private MintDieIds() {}

    static int slot(int damage) {
        return damage >= 0 && damage < COUNT ? damage + 1 : 0;
    }

    static int damage(int slot) {
        return slot > 0 && slot <= COUNT ? slot - 1 : -1;
    }

    static int legacySlot(String name) {
        if (!name.startsWith("123technology:" + NAME) && !name.startsWith("123Technology:" + NAME)) return 0;
        String path = name.substring(name.indexOf(':') + 1);
        for (int slot = 1; slot <= COUNT; slot++) {
            if (path.equals(NAME + slot)) return slot;
        }
        return 0;
    }
}
