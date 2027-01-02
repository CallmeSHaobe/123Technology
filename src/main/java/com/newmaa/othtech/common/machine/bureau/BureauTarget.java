package com.newmaa.othtech.common.machine.bureau;

/** A controller in the issuing bureau's world. No live chunk, tile, or emission log survives issue. */
public final class BureauTarget {

    public final int x;
    public final int y;
    public final int z;
    public final int meta;

    public BureauTarget(int x, int y, int z, int meta) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.meta = meta;
    }
}
