package com.newmaa.othtech.common.dimensions.antimonia.farlands;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Arrays;

import javax.imageio.ImageIO;

public final class AntimoniaFarLandsCheck {

    private static final int LIMIT = AntimoniaFarLands.DEFAULT_BOUNDARY;
    private static final AntimoniaFarLands FIELD = new AntimoniaFarLands(12321L);
    private static final Object STONE = new Object(), ACID = new Object(), OLD = new Object();

    private static void require(boolean value, String reason) {
        if (!value) throw new AssertionError(reason);
    }

    private static Object[] chunk(int x, int z, int limit) {
        Object[] blocks = new Object[65536];
        byte[] meta = new byte[65536];
        Arrays.fill(blocks, OLD);
        Arrays.fill(meta, (byte) 9);
        FIELD.fill(x, z, limit, blocks, meta, STONE, (byte) 1, ACID, (byte) 2, 64);
        for (int i = 0; i < blocks.length; i++) {
            int y = i & 255;
            boolean inside = Math.abs(x + (i >> 12)) < limit && Math.abs(z + ((i >> 8) & 15)) < limit;
            if (inside) require(blocks[i] == OLD && meta[i] == 9, "changed inner column");
            else if (blocks[i] == STONE) require(meta[i] == 1, "rock meta");
            else if (y < 64) require(blocks[i] == ACID && meta[i] == 2, "acid sea");
            else require(blocks[i] == null && meta[i] == 0, "sky");
        }
        return blocks;
    }

    private static void seam(int x, int z, int limit) {
        double[] g = FIELD.sampleGrid(x, z, limit);
        double[] east = FIELD.sampleGrid(x + 16, z, limit);
        double[] south = FIELD.sampleGrid(x, z + 16, limit);
        require(g.length == 5 * 5 * 33, "expected 4 x 8 x 4 density cells");
        for (double d : g) require(Double.isFinite(d), "non-finite density");
        for (int i = 0; i < 5; i++) {
            for (int y = 0; y < 33; y++) {
                require(g[(20 + i) * 33 + y] == east[i * 33 + y], "X seam");
                require(g[(5 * i + 4) * 33 + y] == south[5 * i * 33 + y], "Z seam");
            }
        }
    }

    private static void sections(File output) throws Exception {
        BufferedImage image = new BufferedImage(384, 256 * 3, BufferedImage.TYPE_INT_RGB);
        int openings = 0, layered = 0, tunnels = 0, upperLayered = 0, topRock = 0;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 384; col += 16) {
                int x = row == 0 ? LIMIT : ((LIMIT + 15) & ~15) + col;
                int z = row == 0 ? col - 192 : row == 1 ? 0 : LIMIT + 50;
                Object[] blocks = chunk(x & ~15, z & ~15, LIMIT);
                for (int i = 0; i < 16; i++) {
                    int base = row == 0 ? ((x & 15) * 16 + i) * 256 : (i * 16 + (z & 15)) * 256;
                    int changes = 0, upperChanges = 0;
                    for (int y = 0; y < 256; y++) {
                        Object block = blocks[base + y];
                        int color = block == STONE ? 0xb3b8c0 : block == ACID ? 0xa65a19 : 0x0a1220;
                        image.setRGB(col + i, row * 256 + 255 - y, color);
                        if (row == 0 && y >= 128) {
                            if (y == 255 && block == STONE) topRock++;
                            if (y > 128 && block != blocks[base + y - 1]) upperChanges++;
                        } else if (row == 0 && y > 64) {
                            if (block == null) openings++;
                            if (block != blocks[base + y - 1]) changes++;
                            if (i == 0 && block == null && blocks[base + 10 * 4096 + y] == null) {
                                boolean clear = true;
                                for (int dx = 1; dx < 10; dx++) clear &= blocks[base + dx * 4096 + y] == null;
                                if (clear) tunnels++;
                            }
                        }
                    }
                    if (changes >= 3) layered++;
                    if (upperChanges >= 6) upperLayered++;
                }
            }
        }
        require(openings > 2000 && layered > 80 && tunnels > 50, "missing honeycomb or tunnels");
        require(upperLayered > 80, "missing upper honeycomb");
        require(topRock > 0 && topRock < 384, "expected rock and air at Y=255");
        BufferedImage preview = new BufferedImage(
            image.getWidth() * 3,
            image.getHeight() * 3,
            BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = preview.createGraphics();
        graphics.drawImage(image, 0, 0, preview.getWidth(), preview.getHeight(), null);
        graphics.dispose();
        output.getParentFile()
            .mkdirs();
        ImageIO.write(preview, "png", output);
        System.out.println("Y=64-127 layered columns: " + layered + "/384; clear 11-block sight lines: " + tunnels);
        System.out.println("Y=128-255 layered columns: " + upperLayered + "/384; Y=255 rock: " + topRock + "/384");
    }

    public static void main(String[] args) throws Exception {
        require(!AntimoniaFarLands.intersects(false, LIMIT, LIMIT, LIMIT), "disabled");
        require(!AntimoniaFarLands.intersects(true, 0, 0, LIMIT), "interior");
        for (int limit : new int[] { 1003, LIMIT }) {
            for (int sx = -1; sx <= 1; sx++) {
                for (int sz = -1; sz <= 1; sz++) {
                    if (sx == 0 && sz == 0) continue;
                    int x = (sx * limit) & ~15, z = (sz * limit) & ~15;
                    require(AntimoniaFarLands.intersects(true, x, z, limit), "missed edge");
                    chunk(x, z, limit);
                    seam(x, z, limit);
                }
            }
        }
        double[] g = FIELD.sampleGrid(LIMIT, 0, LIMIT);
        require(Arrays.equals(g, new AntimoniaFarLands(12321L).sampleGrid(LIMIT, 0, LIMIT)), "repeatability");
        require(!Arrays.equals(g, new AntimoniaFarLands(1L).sampleGrid(LIMIT, 0, LIMIT)), "seed ignored");
        sections(new File(args[0]));
    }
}
