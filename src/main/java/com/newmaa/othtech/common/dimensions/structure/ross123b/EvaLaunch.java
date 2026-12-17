package com.newmaa.othtech.common.dimensions.structure.ross123b;

import static java.lang.Math.abs;
import static java.lang.Math.max;

import net.minecraft.init.Blocks;

import com.newmaa.othtech.common.dimensions.structure.ross123b.RossCity.Stamper;

/** E-01. The two pressure doors are independent, never a dimension crossing. */
final class EvaLaunch {

    static final int CENTER = 428;
    private static final String[] NUMBER = { "11110000111100100", "10000000100101100", "11110110100100100",
        "10000000100100100", "11110000111101110" };

    private EvaLaunch() {}

    static int distance(int x, int z) {
        return max(abs(x - CENTER), abs(z - CENTER));
    }

    static void surface(Stamper out) {
        if (!out.touches(CENTER, 80, CENTER, 20, 32, 20)) return;
        for (int i = 0; i < 256; i++) {
            int x = out.chunkX * 16 + i / 16, z = out.chunkZ * 16 + i % 16;
            int u = x - CENTER, v = z - CENTER, r = distance(x, z);
            if (r > 20) continue;
            for (int y = 48; y < 80; y++) {
                if (y == 48 || r == 20 || r >= 16 && y % 8 == 0 && v != 0) out.put(x, y, z, Blocks.stonebrick, 0);
                else if (abs(u) == 19 && v == 0) out.put(x, y, z, Blocks.ladder, u < 0 ? 5 : 4);
                else if (abs(u) == 14 && abs(v) <= 2 || y == 78 && abs(v) == 10) out.put(x, y, z, Blocks.iron_block, 0);
                else out.clear(x, y, z);
            }
            if (r == 20 && (u + v) % 5 == 0) out.put(x, 80, z, Blocks.glowstone, 0);
            else if (r >= 18) out.put(x, 80, z, Blocks.stained_hardened_clay, ((u + v) & 4) == 0 ? 1 : 15);
            else if (abs(u) <= 1) out.put(x, 80, z, Blocks.stained_hardened_clay, 14);
            else out.put(x, 80, z, v % 6 == 0 ? Blocks.stonebrick : Blocks.iron_block, 0);
        }
    }

    static void vault(Stamper out) {
        if (!out.touches(CENTER, 128, CENTER, 20, 128, 20)) return;
        for (int i = 0; i < 256; i++) {
            int x = out.chunkX * 16 + i / 16, z = out.chunkZ * 16 + i % 16;
            int u = x - CENTER, v = z - CENTER, a = abs(u), b = abs(v), r = max(a, b);
            if (r > 20) continue;
            int roof = RossTerrain.geoFront(out.seed, x, z).roof;
            boolean exit = a <= 4 || b <= 4;
            for (int y = 10; y <= roof; y++) {
                if (y < 16) out.put(x, y, z, Blocks.stonebrick, 0);
                else if (y == 16) {
                    if (r == 10 || r == 17) out.put(x, y, z, Blocks.stained_hardened_clay, ((u + v) & 4) == 0 ? 1 : 15);
                    else out.put(x, y, z, r < 10 && u % 4 != 0 ? Blocks.iron_block : Blocks.stonebrick, 0);
                } else if (y >= 224) {
                    if (y == 224 && a <= 1) out.put(x, y, z, Blocks.stained_hardened_clay, 14);
                    else out.put(x, y, z, y == 224 && r <= 13 ? Blocks.iron_block : Blocks.stonebrick, 0);
                } else if (r >= 18 && (y > 24 || !exit)) {
                    int along = a > b ? v : u;
                    boolean panel = abs(along) <= 10 && y >= 177 && y <= 191;
                    int col = (a > b ? -Integer.signum(u) : Integer.signum(v)) * along + 8;
                    if (panel) {
                        boolean ink = col >= 0 && col < 17 && NUMBER[(191 - y) / 3].charAt(col) == '1';
                        out.put(x, y, z, ink ? Blocks.stained_hardened_clay : Blocks.quartz_block, ink ? 14 : 0);
                    } else if (r == 20 && abs(along) < 16 && y % 24 > 3 && abs(along) % 8 != 0) out.clear(x, y, z);
                    else if (y % 24 == 2 && abs(along) % 6 == 0) out.put(x, y, z, Blocks.glowstone, 0);
                    else if (y % 24 == 1) out.put(x, y, z, Blocks.stained_hardened_clay, 14);
                    else if (r == 18 && abs(along) < 16 && y % 24 > 3 && y > 28 && abs(along) % 8 != 0)
                        out.put(x, y, z, Blocks.stained_glass, 9);
                    else out
                        .put(x, y, z, r == 19 && abs(along) < 16 && y % 24 > 3 && y > 28 ? null : Blocks.stonebrick, 0);
                } else if (a == 14 && b <= 2) {
                    out.put(x, y, z, v == 0 && y % 6 == 0 ? Blocks.glowstone : Blocks.iron_block, 0);
                } else if (a >= 10 && a <= 13 && b <= 2 && y <= 19) {
                    out.put(x, y, z, y == 19 ? Blocks.iron_block : Blocks.stonebrick, 0);
                } else if (a >= 12 && a <= 16 && b >= 5 && b <= 8 && (y <= 35 || y >= 210)) {
                    out.put(x, y, z, Blocks.stained_hardened_clay, (y / 2 & 1) == 0 ? 1 : 7);
                } else if (r >= 13 && r <= 17 && y % 24 == 0 && y >= 48) out.put(x, y, z, Blocks.stonebrick, 0);
                else if (r == 13 && y % 24 == 1 && y >= 49) out.put(x, y, z, Blocks.iron_bars, 0);
                else out.clear(x, y, z);
            }
        }
    }
}
