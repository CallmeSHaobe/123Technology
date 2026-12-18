package com.newmaa.othtech.common.dimensions.structure.ross123b;

/** Shared by 12322 and 12324. Block origins are multiples of 128, including west/north of zero. */
final class TokyoLift {

    static final int HALF = 20;
    static final int STREET = 80;

    enum State {
        STORED,
        HALF_STORED,
        JAMMED,
        BROKEN,
        FALLEN,
        RESERVED
    }

    final int x, z, lot, style, top, bottom, exposed;
    final State state;
    final boolean rotated;

    private TokyoLift(int x, int z, int lot, int style, boolean rotated, int top, int height, State state) {
        this.x = x;
        this.z = z;
        this.lot = lot;
        this.style = style;
        this.rotated = rotated;
        this.top = top;
        this.state = state;
        exposed = switch (state) {
            case HALF_STORED -> height / 10 * 5;
            case JAMMED -> height / 15 * 5 + 2;
            default -> 0;
        };
        this.bottom = top - height + exposed + 1;
    }

    static long plan(long seed, int bx, int bz) {
        return RossTerrain.mix(seed, bx, bz, 5810);
    }

    static int style(long plan, int lot) {
        return (int) (plan >>> (8 + lot * 8)) & 255;
    }

    static int towerHeight(int style) {
        return 65 + 5 * (style % 14);
    }

    /** At most one reserved lift per city block. No other-world reads or chunk loads. */
    static TokyoLift at(long seed, int worldX, int worldZ) {
        if (!RossTerrain.downtown(worldX, worldZ)) return null;
        int bx = (worldX & ~127) + 72, bz = (worldZ & ~127) + 72;
        long plan = plan(seed, bx, bz);
        int shift = (int) (plan >>> 2);
        int lot = (3 - shift) & 3;
        // Prefer existing armoured pads; otherwise retract selected high-rises, never a parking lot.
        if ((style(plan, lot) & 3) != 0) {
            lot = -shift & 3;
            if ((style(plan, lot) & 3) == 0) return null;
            // Keep every original 1-in-4 pick, then fill a quarter of the remaining high-rise lots.
            boolean original = ((plan >>> 41) & 3) == 0;
            if (!original && ((plan >>> 47) & 3) != 0) return null;
        }
        boolean rotated = (plan & 1) != 0;
        int u = (lot & 1) == 0 ? -28 : 28, v = (lot & 2) == 0 ? -28 : 28;
        int x = bx + (rotated ? -v : u), z = bz + (rotated ? u : v);
        if (Math.max(Math.abs(x), Math.abs(z)) <= RossTerrain.NEW_HQ_HALF + 48 + HALF
            || (z < 0 && Math.abs(x) <= 48 + HALF)
            // Keep the original exclusion so existing surface shutters do not move.
            || Math.max(Math.abs(x - 352), Math.abs(z - 352)) <= 112 + HALF
            || (x < 0 && x >= -460 && Math.abs(z) <= 36)) return null;
        // The outward corner has the steepest possible arch drop. Leave spare rock for roof noise.
        int farX = x + Integer.signum(x) * HALF, farZ = z + Integer.signum(z) * HALF;
        if (Math.hypot(farX, farZ) >= RossTerrain.VAULT_RADIUS) return null;
        RossTerrain.Column corner = RossTerrain.geoFront(seed, farX, farZ);
        if (corner.floor == corner.surface) return null; // Closed perimeter uses 255 as a sentinel, not a ceiling.
        int top = corner.roof - 12;
        int style = style(plan, lot);
        int height = Math.min(towerHeight(style), (top - 61) / 5 * 5);
        if (height < 40) return null;
        return new TokyoLift(x, z, lot, style, rotated, top, height, state(seed, x, z));
    }

    int radius(int worldX, int worldZ) {
        return Math.max(Math.abs(worldX - x), Math.abs(worldZ - z));
    }

    private static State state(long seed, int x, int z) {
        if (RossTerrain.cisternRadius(x, z) <= RossTerrain.RING_EDGE + HALF) return State.RESERVED;
        if ((x >> 7) == -3 && (z >> 7) == -2) return State.STORED;
        int roll = (int) Math.floorMod(RossTerrain.mix(seed, x, z, 5811), 100L);
        if (roll < 60) return State.STORED;
        if (roll < 80) return State.HALF_STORED;
        if (roll < 90) return State.JAMMED;
        if (roll < 97) return State.BROKEN;
        // The wreck occupies +/-16, including the wider landing at the end of the jetty.
        if (x >= -448 && x <= -224 && Math.abs(z) <= 32) return State.BROKEN;
        return State.FALLEN;
    }

    boolean hasSign() {
        return (style & 16) != 0 && top - bottom >= 37
            && state != State.BROKEN
            && state != State.FALLEN
            && state != State.RESERVED;
    }

    static int inset(int a, int b) {
        return Math.min(Math.min(13 - a, 16 - b), 25 - a - b);
    }

    int glass() {
        return switch (style % 3) {
            case 0 -> 7;
            case 1 -> 11;
            default -> 9;
        };
    }
}
