package com.newmaa.othtech.common.machine.machineclass;

/** Large reactor field math, shared by the server and the settings preview. */
public final class AntimonyField {

    public static final int MAX_STRENGTH = 1000;

    private AntimonyField() {}

    public static int clampStrength(int strength) {
        return Math.max(1, Math.min(MAX_STRENGTH, strength));
    }

    public static int idleEUt(int strength) {
        return strength * strength;
    }

    public static int durationTicks(int tier, int sulfur, int boron) {
        if (tier <= 0 || sulfur < 2 || boron < 2) return 0;
        double seconds = tier * Math.pow(Math.log10(sulfur), 1.1) * Math.pow(Math.log10(boron), 1.5);
        return (int) Math.round(seconds * 20);
    }
}
