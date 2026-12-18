package com.newmaa.othtech.common.dimensions.structure.ross123b;

import static java.lang.Math.abs;
import static java.lang.Math.max;

import net.minecraft.init.Blocks;

import com.newmaa.othtech.common.dimensions.structure.ross123b.RossCity.Stamper;

/** E-01 through E-12. The two pressure doors are independent, never a dimension crossing. */
final class EvaLaunch {

    private static final String[] DIGITS = { "111101101101111", "010110010010111", "111001111100111", "111001111001111",
        "101101111001001", "111100111001111", "111100111101111", "111001001001001", "111101111101111",
        "111101111001111" };

    private EvaLaunch() {}

    private static boolean ink(int id, int col, int row) {
        if (col < 0 || col > 16) return false;
        if (col < 4) return col == 0 || row % 2 == 0;
        if (col < 8) return row == 2 && col >= 5 && col <= 6;
        if (col < 12 && id < 10) return col == 8 || col == 11 || row == 0 || row == 4;
        if (col == 11 || col == 12 || col == 16) return false;
        return DIGITS[col < 12 ? id / 10 : id % 10].charAt(row * 3 + col - (col < 12 ? 8 : 13)) == '1';
    }

    static TokyoFort.Site site(long seed, int x, int z) {
        TokyoFort.Site s = TokyoFort.at(x, z, null);
        if (s == null || s.kind != TokyoFort.Kind.LAUNCH) return null;
        return TokyoFort.at(x, z, TokyoLift.at(seed, x, z));
    }

    private static TokyoFort.Site shaft(Stamper out) {
        TokyoFort.Site s = site(out.seed, out.chunkX * 16, out.chunkZ * 16);
        return s != null && out.touches(s.x, 128, s.z, 20, 128, 33) ? s : null;
    }

    static void surface(Stamper out) {
        TokyoFort.Site s = shaft(out);
        if (s == null) return;
        for (int i = 0; i < 256; i++) {
            int x = out.chunkX * 16 + i / 16, z = out.chunkZ * 16 + i % 16;
            int u = x - s.x, v = z - s.z, r = max(abs(u), abs(v));
            if (r > 20) continue;
            for (int y = 48; y < 80; y++) {
                if (y == 48 || r == 20 || r >= 16 && y % 8 == 0 && v != 0) out.put(x, y, z, Blocks.stonebrick, 0);
                else if (abs(u) == 19 && v == 0) out.put(x, y, z, Blocks.ladder, u < 0 ? 5 : 4);
                else if (abs(u) == 14 && abs(v) <= 2 || y == 78 && abs(v) == 10) out.put(x, y, z, Blocks.iron_block, 0);
                else out.clear(x, y, z);
            }
            if (r == 20 && (u + v) % 5 == 0) out.put(x, 80, z, Blocks.glowstone, 0);
            else if (r >= 18) out.put(x, 80, z, Blocks.stained_hardened_clay, ((u + v) & 4) == 0 ? 1 : 15);
            else if (v >= 9 && v <= 13 && ink(s.id, u + 8, v - 9)) out.put(x, 80, z, Blocks.stained_hardened_clay, 15);
            else if (abs(u) <= 1) out.put(x, 80, z, Blocks.stained_hardened_clay, 14);
            else out.put(x, 80, z, v % 6 == 0 ? Blocks.stonebrick : Blocks.iron_block, 0);
        }
    }

    static void vault(Stamper out) {
        TokyoFort.Site s = shaft(out);
        if (s == null) return;
        int landing = RossTerrain.geoFront(out.seed, s.x, s.z + 33).floor;
        for (int i = 0; i < 256; i++) {
            int x = out.chunkX * 16 + i / 16, z = out.chunkZ * 16 + i % 16;
            int u = x - s.x, v = z - s.z, a = abs(u), b = abs(v), r = max(a, b);
            // E-01 has dedicated roads. The other exits meet the natural floor before the next lift parcel.
            if (s.id != 1 && a <= 4 && v > 20 && v <= 33) {
                int y = 16 + Integer.signum(landing - 16) * Math.min(v - 21, abs(landing - 16));
                for (int h = 6; h < y; h++) out.put(x, h, z, Blocks.stonebrick, 0);
                for (int h = y + 1; h <= 41; h++) out.clear(x, h, z);
                boolean step = v - 21 < abs(landing - 16);
                if (step && landing > 16) out.put(x, y + 1, z, Blocks.stone_brick_stairs, 2);
                if (step && landing < 16) out.put(x, y, z, Blocks.stone_brick_stairs, 3);
                else out.put(x, y, z, a == 4 ? Blocks.glowstone : Blocks.stonebrick, 0);
            }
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
                        boolean ink = ink(s.id, col, (191 - y) / 3);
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
