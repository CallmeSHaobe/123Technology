package com.newmaa.othtech.common.dimensions.geofront;

import com.newmaa.othtech.common.dimensions.dogma.CentralDogmaTransit.Action;

/** The two direction-specific volumes never overlap after mapping. */
public final class NorthTransit {

    public static final int SURFACE_X = 8;
    static final int OFFSET = -1280, TOP = 32, BOTTOM = 208, CLEARANCE = 12;
    static final int EXIT_X = 8, EXIT_Z = -1760, SAFE_Z = -550;
    static final int DOWN = -504, UP = -528;
    private boolean ready, inside;

    static int feet(boolean lower) {
        return lower ? BOTTOM : TOP;
    }

    static double mapX(double x, boolean lower) {
        return lower ? x + SURFACE_X : x - SURFACE_X;
    }

    static double mapZ(double z, boolean lower) {
        return lower ? z - OFFSET : z + OFFSET;
    }

    Action sample(boolean lower, double x, double y, double z, boolean sneak, boolean enabled) {
        boolean pad = lower && y == BOTTOM && x >= EXIT_X - 1 && x < EXIT_X + 2 && z >= EXIT_Z - 1 && z < EXIT_Z + 2;
        boolean escape = pad && ready && sneak;
        ready = pad && !sneak;
        if (escape) return Action.ESCAPE;
        double local = lower ? z - OFFSET : z;
        double lateral = lower ? x : x - SURFACE_X;
        boolean here = lateral >= -10 && lateral < 11
            && y >= feet(lower)
            && y <= feet(lower) + CLEARANCE - 2
            && (lower ? local <= UP && local > UP - 12 : local >= DOWN && local < DOWN + 12);
        boolean entered = here && !inside;
        inside = here;
        if (!entered) return Action.NONE;
        return lower ? Action.ASCEND : enabled ? Action.DESCEND : Action.CLOSED;
    }
}
