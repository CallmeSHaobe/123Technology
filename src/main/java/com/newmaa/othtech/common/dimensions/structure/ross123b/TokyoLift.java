package com.newmaa.othtech.common.dimensions.structure.ross123b;

/** Shared by 12322 and 12324. Block origins are multiples of 128, including west/north of zero. */
final class TokyoLift {

    static final int HALF = 20;
    static final int STREET = 80;
    final int x, z, lot, style, top, bottom;
    final boolean rotated;

    private TokyoLift(int x, int z, int lot, int style, boolean rotated, int top, int height) {
        this.x = x;
        this.z = z;
        this.lot = lot;
        this.style = style;
        this.rotated = rotated;
        this.top = top;
        this.bottom = top - height + 1;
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
            if ((style(plan, lot) & 3) == 0 || ((plan >>> 41) & 3) != 0) return null;
        }
        boolean rotated = (plan & 1) != 0;
        int u = (lot & 1) == 0 ? -28 : 28, v = (lot & 2) == 0 ? -28 : 28;
        int x = bx + (rotated ? -v : u), z = bz + (rotated ? u : v);
        if (Math.max(Math.abs(x), Math.abs(z)) <= RossTerrain.NEW_HQ_HALF + 48 + HALF
            || (z < 0 && Math.abs(x) <= 48 + HALF)
            || RossTerrain.cisternRadius(x, z) <= 112 + HALF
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
        return new TokyoLift(x, z, lot, style, rotated, top, height);
    }

    int radius(int worldX, int worldZ) {
        return Math.max(Math.abs(worldX - x), Math.abs(worldZ - z));
    }

    /** The old 48-grid frame spans +/-12. Reject it as a whole, never trim individual columns. */
    static boolean blocksFrame(long seed, int cx, int cz) {
        int x = Math.floorDiv(cx, 3) * 48 + 24, z = Math.floorDiv(cz, 3) * 48 + 24;
        // Frame centres are >=8 from block boundaries; lift centres are >=28 inside their own block.
        TokyoLift lift = at(seed, x, z);
        return lift != null && lift.radius(x, z) <= HALF + 12;
    }
}
