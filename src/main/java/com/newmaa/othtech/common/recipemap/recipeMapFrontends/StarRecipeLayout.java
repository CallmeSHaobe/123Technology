package com.newmaa.othtech.common.recipemap.recipeMapFrontends;

import java.util.Locale;

import com.gtnewhorizons.modularui.api.math.Pos2d;
import com.newmaa.othtech.common.machine.machineclass.hyperology.StarPart;

/** Pixel centers in the 170 x 84 recipe panel. Items precede fluids in each NEI stack list. */
public enum StarRecipeLayout {

    SPLIT(55, 39, 0x24DDED, 0x006274),
    BUILD(115, 39, 0x67B9FF, 0x174B91),
    COMBINE(41, 39, 0x67B9FF, 0x174B91),
    DECAY(41, 39, 0x67B9FF, 0x174B91),
    REACTION(102, 39, 0xDD8AFA, 0x6B2680),
    PARTICLES(118, 40, 0xDD8AFA, 0x6B2680),
    PRECURSOR(118, 40, 0xDD8AFA, 0x6B2680),
    POLYMERIZE(106, 39, 0x47E8A4, 0x006241),
    OBSERVE(85, 43, 0xFFAC4D, 0x883B09);

    public final String texture = "gui/hyperology/nei/" + name().toLowerCase(Locale.ROOT);
    final int x, y, accent, ink;

    StarRecipeLayout(int x, int y, int accent, int ink) {
        this.x = x;
        this.y = y;
        this.accent = accent;
        this.ink = ink;
    }

    public static StarRecipeLayout select(StarPart part, long pairs, long neutrons, int inputs, int outputs) {
        return switch (part) {
            case SPLIT -> SPLIT;
            case BUILD -> outputs > 0 ? BUILD : pairs > 0 ? DECAY : COMBINE;
            case REACT -> pairs == 0 && neutrons == 0 ? REACTION : inputs <= 3 ? PARTICLES : PRECURSOR;
            case POLYMERIZE -> POLYMERIZE;
            case OBSERVE -> OBSERVE;
            default -> throw new IllegalArgumentException(part.key);
        };
    }

    public Pos2d input(int index, int items, int fluids) {
        return switch (this) {
            case SPLIT -> new Pos2d(18, 39);
            case OBSERVE -> index == 0 ? new Pos2d(24, 43) : new Pos2d(54, index == 1 ? 17 : 69);
            case POLYMERIZE -> index < items ? new Pos2d(16 + 21 * index, 17)
                : new Pos2d(16 + 21 * (index - items), 60);
            case PARTICLES -> new Pos2d(24 + 31 * index, 15);
            case PRECURSOR -> new Pos2d(14 + 20 * index, 15);
            case REACTION -> index < items ? row(index, items, 17) : row(index - items, fluids, 59);
            default -> throw new IllegalStateException(name());
        };
    }

    private static Pos2d row(int index, int count, int y) {
        int step = count == 4 ? 20 : 25;
        return new Pos2d(43 + step * index - step * (count - 1) / 2, y);
    }

    public Pos2d output(int index, int count) {
        if (this == BUILD) return new Pos2d(151, 39);
        if (this == PARTICLES || this == PRECURSOR) return new Pos2d(152, y);
        if (this == OBSERVE) return new Pos2d(145, 43);
        if (count == 1) return new Pos2d(146, y);
        if (count == 2) return new Pos2d(146, 19 + 40 * index);
        return new Pos2d(132 + 24 * (index % 2), 19 + 40 * (index / 2));
    }
}
