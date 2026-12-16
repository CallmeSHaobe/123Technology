package com.newmaa.othtech.common.world;

/** Whole points shared by orbital launches and resolver recipes in the same dimension. */
public final class EntanglementPoints {

    public static final long SATELLITE = 1L;
    public static final long ALEPH_MATRIX_YIELD = 12L;
    public static final long ALEPH_CORE_COST = 3L;

    private EntanglementPoints() {}

    public static long launchPoints(int count, int matrices) {
        if (matrices < 0 || matrices > count) throw new IllegalArgumentException("Invalid matrix count");
        return (count - matrices) * SATELLITE + matrices * ALEPH_MATRIX_YIELD;
    }
}
