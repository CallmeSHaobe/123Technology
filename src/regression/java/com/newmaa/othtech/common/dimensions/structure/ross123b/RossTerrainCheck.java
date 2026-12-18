package com.newmaa.othtech.common.dimensions.structure.ross123b;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;

import javax.imageio.ImageIO;

public final class RossTerrainCheck {

    private static final int SEA = RossTerrain.SEA_LEVEL;
    private static final int SIZE = 1200;
    private static final long SEED = 12322L;

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    private static void verifySplit(long seed) {
        int water = 0;
        for (int z = -3200; z <= 3200; z += 16) {
            for (int x = -3200; x <= 3200; x += 16) {
                RossTerrain.Column land = RossTerrain.sample(seed, RossTerrain.SURFACE_SEA, x, z);
                check(land.floor == land.surface && land.roof == land.surface && land.waterLevel == 63, "Surface leak");
                double radius = Math.hypot(x, z);
                if (radius < RossTerrain.VAULT_RADIUS) check(RossTerrain.downtown(x, z), "Incomplete city");
                if (RossTerrain.downtown(x, z)) check(land.surface == 80, "Unlevel Tokyo-3");
                if (radius >= 2760) check(land.surface == RossTerrain.outerHeight(seed, 63, x, z), "Outer sea");
                if (land.surface < 63) water++;
                RossTerrain.Column cave = RossTerrain.geoFront(seed, x, z);
                check(cave.surface == 255 && cave.floor >= 3 && cave.waterLevel == 9, "GeoFront bounds");
                if (radius >= 2048) check(cave.floor == 255, "Open outer wall");
                if (radius <= 2000) check(cave.roof <= 248 && cave.roof > cave.floor + 2, "Open roof or blocked vault");
            }
        }
        check(water > 0 && RossTerrain.geoFront(seed, -920, 180).floor < 9, "Independent seas");
        for (int degree = 0; degree < 360; degree++) {
            double angle = Math.toRadians(degree);
            int high = 0;
            for (int radius = 2380; radius <= 2460; radius += 4) {
                int x = (int) Math.round(radius * Math.cos(angle));
                int z = (int) Math.round(radius * Math.sin(angle));
                high = Math.max(high, RossTerrain.terrainHeight(seed, 63, x, z));
            }
            check(high >= 135 && high <= 220, "Missing or oversized caldera crest");
        }
        for (int x = -192; x < 192; x++) {
            for (int z = -192; z < 192; z++) {
                RossTerrain.Column c = RossTerrain.geoFront(seed, x, z);
                check(c.floor == 16 && c.roof >= 244, "384-wide HQ reserve");
            }
        }
        check(RossTerrain.sample(seed, SEA, 0, 0).floor == 16, "Legacy layout changed");
        System.out.printf("split seed=%d sea samples=%d HQ reserve=147456%n", seed, water);
    }

    private static void verify(long seed) {
        verifySplit(seed);
        for (int x = -112; x <= 111; x++) {
            for (int z = -112; z <= 111; z++) {
                RossTerrain.Column c = RossTerrain.sample(seed, SEA, x, z);
                check(c.roof >= 160 && c.floor == 16 && c.waterLevel == 9, "NERV footprint");
            }
        }
        for (int x = -16; x <= 16; x++) {
            int last = 16;
            for (int z = -112; z >= -704; z--) {
                RossTerrain.Column slope = RossTerrain.sample(seed, SEA, x, z);
                int h = RossTerrain.roadHeight(z);
                check(slope.surface >= 176, "No open north trench");
                if (z > RossTerrain.TUNNEL_END) {
                    check(slope.roof > h + 6 && slope.floor <= h, "Bridge clearance");
                    if (z <= -300) check(h - slope.floor > 30, "Free span, not an embankment");
                }
                if (z <= RossTerrain.GARAGE_Z && Math.abs(x) <= 12) check(slope.surface == h, "Forecourt");
                check(h > slope.waterLevel && Math.abs(h - last) <= 1, "North pass");
                last = h;
            }
            check(last > SEA, "Pass must reach city");
        }
        RossTerrain.Column west = RossTerrain.sample(seed, SEA, -366, 72);
        check(west.floor >= 3 && west.floor <= 6 && west.waterLevel == 9, "Lake bed");
        check(RossTerrain.sample(seed, SEA, -213, -176).surface <= 24, "West skylight");
        check(RossTerrain.sample(seed, SEA, 268, 123).surface <= 24, "East skylight");
        int lake = 0, vault = 0, peaks = 0, coast = 0;
        for (int z = -1919; z <= 1919; z += 11) {
            for (int x = -1919; x <= 1919; x += 13) {
                RossTerrain.Column c = RossTerrain.sample(seed, SEA, x, z);
                double radius = Math.hypot(x, z);
                check(c.floor >= 3 && c.floor <= c.roof && c.roof <= c.surface && c.surface <= 242, "Bounds");
                if (radius >= 1792) {
                    check(c.surface == RossTerrain.outerHeight(seed, SEA, x, z), "Outer terrain");
                    int old = RossTerrain.outerHeight(seed, 63, x, z);
                    if (old >= 10 && old <= 80) check(c.surface == old + 104, "Coastal uplift");
                }
                if (radius >= 740) check(c.waterLevel == 167, "Sea level");
                if (radius > 700 && radius < 780) check(c.surface > SEA, "Dry divide");
                if (RossTerrain.isPlateau(x, z)) check(c.surface >= 178 && c.surface <= 186, "City base");
                if (c.floor < c.surface) {
                    check(c.roof - Math.max(c.floor, c.waterLevel) >= 2 && c.surface - c.roof >= 16, "Cavern cover");
                    check(c.waterLevel == 9, "GeoFront waterline");
                    if (c.floor < c.waterLevel) lake++;
                    if (c.roof - c.floor > 60) vault++;
                }
                if (radius > 800 && radius < 1100 && c.surface > 208) peaks++;
                if (radius > 1100 && radius < 1480 && c.surface < SEA) coast++;
            }
        }
        check(lake > 25 && vault > 5500 && peaks > 100 && coast > 100, "Missing landforms");
        System.out.printf("seed=%d lake=%d vault=%d peaks=%d coast=%d%n", seed, lake, vault, peaks, coast);
    }

    private static int color(int y, int waterLevel, int light) {
        int rgb = y < waterLevel ? 0xa13438
            : y <= waterLevel + 3 ? 0xcf9572
                : y < 100 ? 0x637471 : y < 176 ? 0x56646a : y < 190 ? 0x9caea6 : y < 214 ? 0x958777 : 0xd6c6a7;
        int out = 0;
        for (int bit = 0; bit <= 16; bit += 8) {
            int channel = (rgb >> bit & 255) + Math.max(-74, Math.min(56, light));
            out |= Math.max(0, Math.min(255, channel)) << bit;
        }
        return out;
    }

    public static void main(String[] args) throws Exception {
        for (long seed : new long[] { SEED, 0, -97, Long.MAX_VALUE }) verify(seed);
        BufferedImage map = new BufferedImage(SIZE, SIZE + 360, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = map.createGraphics();
        g.setColor(new Color(0x101d29));
        g.fillRect(0, 0, SIZE, map.getHeight());
        int[] north = new int[SIZE];
        for (int j = 0; j < SIZE; j++) {
            int west = 0;
            for (int i = 0; i < SIZE; i++) {
                RossTerrain.Column c = RossTerrain.sample(SEED, SEA, 3 * i - 1800, 3 * j - 1800);
                int y = c.surface;
                int light = y < c.waterLevel ? y - c.waterLevel : (2 * y - north[i] - west) * 6;
                map.setRGB(i, j, color(y, c.waterLevel, light));
                north[i] = west = y;
            }
        }
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setFont(new Font(Font.MONOSPACED, Font.BOLD, 20));
        g.setColor(Color.WHITE);
        g.drawString("ROSS 123b   /   3600 x 3600    N ^    SEED 12322", 24, SIZE + 36);
        g.drawString("W    SECTION   Z = 0    E     /     SEA 167   /   LAKE 9", 24, SIZE + 70);
        for (int i = 0; i < SIZE; i++) {
            RossTerrain.Column c = RossTerrain.sample(SEED, SEA, 3 * i - 1800, 0);
            for (int y = 0; y <= Math.max(c.waterLevel, c.surface); y++) {
                if (y <= c.floor || (y >= c.roof && y <= c.surface)) {
                    map.setRGB(i, SIZE + 340 - y, y == c.surface ? 0xf6d6a0 : 0x475b69);
                } else if (y <= c.waterLevel) map.setRGB(i, SIZE + 340 - y, 0xcf4036);
            }
        }
        g.dispose();
        File out = new File(args[0]);
        out.getParentFile()
            .mkdirs();
        ImageIO.write(map, "png", out);
    }
}
