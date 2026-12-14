package com.newmaa.othtech.common.dimensions.dogma;

/** Coordinates use the player's feet, not the block below. No world or client dependencies. */
public final class CentralDogmaTransit {

    public static final int WEST = -96, EAST = -48, Z = 32;
    public static final int TOP = 12, BOTTOM = 240, DOWN = -76, UP = -60;
    public static final int EXIT_X = -120, EXIT_Z = 18;
    public static final int SAFE_X = 0, SAFE_Y = 17, SAFE_Z = -64;

    public enum Action {
        NONE,
        CLOSED,
        DESCEND,
        ASCEND,
        ESCAPE
    }

    private boolean inside, exitHeld;

    public static int feet(boolean lower) {
        return lower ? BOTTOM : TOP;
    }

    public static double mapHeight(double y, boolean lower) {
        return y + feet(!lower) - feet(lower);
    }

    /** Opposite ends have disjoint trigger volumes, so the arrival cannot bounce back. */
    public Action sample(boolean lower, double x, double y, double z, boolean sneak, boolean enabled) {
        boolean pad = lower && Math.abs(x - EXIT_X - 0.5) <= 1.5 && Math.abs(z - EXIT_Z - 0.5) <= 1.5 && y == BOTTOM;
        boolean escape = pad && sneak && exitHeld;
        exitHeld = pad && !sneak;
        if (escape) return Action.ESCAPE;
        boolean here = y >= feet(lower) && y <= feet(lower) + 4
            && z >= Z - 4
            && z < Z + 5
            && (lower ? x >= UP && x < UP + 8 : x <= DOWN && x > DOWN - 8);
        boolean entered = here && !inside;
        inside = here;
        if (!entered) return Action.NONE;
        return lower ? Action.ASCEND : enabled ? Action.DESCEND : Action.CLOSED;
    }
}
