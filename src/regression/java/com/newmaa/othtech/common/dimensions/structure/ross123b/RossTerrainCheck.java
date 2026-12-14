package com.newmaa.othtech.common.dimensions.structure.ross123b;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;

import javax.imageio.ImageIO;

public final class RossTerrainCheck {

    private static final int SEA = 63;
    private static final int SIZE = 1200;
    private static final long SEED = 12322L;

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    private static void verify(long seed) {
        for (int x = -208; x <= 207; x++) {
            for (int z = -208; z <= 207; z++) {
                RossTerrain.Column c = RossTerrain.sample(seed, SEA, x, z);
                check(c.surface == 64 && c.floor == 64, "NERV footprint");
            }
        }
        for (int x = -16; x <= 16; x++) {
            int last = 64;
            for (int z = -208; z >= -704; z--) {
                int h = RossTerrain.terrainHeight(seed, SEA, x, z);
                check(h > SEA && Math.abs(h - last) <= 1, "North pass");
                last = h;
            }
        }
        int lake = 0, vault = 0, peaks = 0, coast = 0;
        for (int z = -1919; z <= 1919; z += 11) {
            for (int x = -1919; x <= 1919; x += 13) {
                RossTerrain.Column c = RossTerrain.sample(seed, SEA, x, z);
                double radius = Math.hypot(x, z);
                check(c.floor >= 6 && c.floor <= c.roof && c.roof <= c.surface && c.surface <= 242, "Bounds");
                if (radius >= 1792) check(c.surface == RossTerrain.outerHeight(seed, SEA, x, z), "Outer terrain");
                if (RossTerrain.isPlateau(x, z)) check(c.surface >= 178 && c.surface <= 186, "City base");
                if (c.floor < c.surface) {
                    check(c.roof - Math.max(c.floor, SEA) >= 2 && c.surface - c.roof >= 16, "Cavern cover");
                    if (c.floor < SEA) lake++;
                    if (c.roof - c.floor > 60) vault++;
                }
                if (radius > 800 && radius < 1100 && c.surface > 208) peaks++;
                if (radius > 1100 && radius < 1480 && c.surface < SEA) coast++;
            }
        }
        check(lake > 25 && vault > 1000 && peaks > 100 && coast > 100, "Missing landforms");
        System.out.printf("seed=%d lake=%d vault=%d peaks=%d coast=%d%n", seed, lake, vault, peaks, coast);
    }

    private static int color(int y, int light) {
        int rgb = y < SEA ? 0xa13438
            : y <= 66 ? 0xcf9572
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
                int y = RossTerrain.terrainHeight(SEED, SEA, 3 * i - 1800, 3 * j - 1800);
                int light = y < SEA ? y - SEA : (2 * y - north[i] - west) * 6;
                map.setRGB(i, j, color(y, light));
                north[i] = west = y;
            }
        }
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setFont(new Font(Font.MONOSPACED, Font.BOLD, 20));
        g.setColor(Color.WHITE);
        g.drawString("ROSS 123b   /   3600 x 3600    N ^    SEED 12322", 24, SIZE + 36);
        g.drawString("W    SECTION   Z = 0    E     /     TERRAIN ONLY", 24, SIZE + 70);
        for (int i = 0; i < SIZE; i++) {
            RossTerrain.Column c = RossTerrain.sample(SEED, SEA, 3 * i - 1800, 0);
            for (int y = 0; y <= Math.max(SEA, c.surface); y++) {
                if (y <= c.floor || (y >= c.roof && y <= c.surface)) {
                    map.setRGB(i, SIZE + 340 - y, y == c.surface ? 0xf6d6a0 : 0x475b69);
                } else if (y <= SEA) map.setRGB(i, SIZE + 340 - y, 0xcf4036);
            }
        }
        g.dispose();
        File out = new File(args[0]);
        out.getParentFile()
            .mkdirs();
        ImageIO.write(map, "png", out);
    }
}
