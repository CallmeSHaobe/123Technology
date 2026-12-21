package com.newmaa.othtech.common.machine.gui;

/** Shared frame coordinates for the MUI2 machine panel and the MUI1 NEI page. */
public final class HyperologyFieldIcon {

    public static final String TEXTURE = "gui/hyperology/sb";
    public static final int SIZE = 32;
    private static final int FRAMES = 32;
    public static final float FRAME_HEIGHT = 1.0f / FRAMES;

    private HyperologyFieldIcon() {}

    public static float frameStart(boolean running) {
        long frameNanos = running ? 50_000_000L : 100_000_000L;
        return Math.floorMod(System.nanoTime() / frameNanos, FRAMES) * FRAME_HEIGHT;
    }
}
