package com.newmaa.othtech.common.dimensions.structure.ross123b;

import static com.newmaa.othtech.common.dimensions.geofront.NorthTransit.SURFACE_X;
import static java.lang.Math.abs;
import static java.lang.Math.max;

import java.util.Arrays;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;

import com.newmaa.othtech.common.dimensions.structure.ross123b.RossCity.Stamper;

/** G-01 surface furniture. Stamp after NorthPassage; never cut into its roof, door or overlap. */
public final class NorthGate {

    private NorthGate() {}

    public static void stamp(Block[] blocks, byte[] meta, int cx, int cz) {
        if (cx < -3 || cx > 3 || cz < -48 || cz > 0) return;
        Stamper out = new Stamper(blocks, meta, cx, cz, 0);
        for (int i = 0; i < 256; i++) {
            int worldX = cx * 16 + i / 16, z = cz * 16 + i % 16;
            int x = worldX - SURFACE_X;
            if (z > 8) continue;
            int a = abs(x), depth = z + 724;
            if (a <= 48 && z >= -768 && z <= -641) {
                boolean bore = a <= 12 && depth >= 0;
                if (!bore) {
                    if (z > -725 || a > 12) {
                        Arrays.fill(blocks, (i << 8) + 81, (i + 1) << 8, null);
                        Arrays.fill(meta, (i << 8) + 81, (i + 1) << 8, (byte) 0);
                    }
                    boolean road = a <= 12 || a >= 38 || z <= -741 || z >= -652;
                    boolean trim = a == 37 || a == 48 || z == -740 && a > 12;
                    out.put(worldX, 80, z, trim ? Blocks.quartz_block : road ? Blocks.stone : Blocks.stonebrick, 0);
                }
                if (a <= 32 && depth >= 0 && depth < 48) hall(out, x, z, depth);
                if (depth == 0 && abs(x - 9) <= 1) out.put(worldX, 85 + abs(x - 9), z, Blocks.glowstone, 0);
                if (depth >= -16 && depth <= -10 && x >= -22 && x <= -14) {
                    boolean wall = x == -22 || x == -14 || depth == -16 || depth == -10;
                    if (wall && !(x == -14 && depth == -13)) {
                        out.put(worldX, 81, z, Blocks.stonebrick, 2);
                        if (x % 4 == 0 || depth == -10) {
                            for (int y = 82; y <= 84; y++) out.put(worldX, y, z, Blocks.iron_block, 0);
                        } else if (x + depth < -29) out.put(worldX, 82, z, Blocks.stained_glass, 9);
                    }
                    if (x - depth > -9) out.put(worldX, 85, z, Blocks.stone_slab, 0);
                    if (x == -18 && depth == -12) out.put(worldX, 81, z, Blocks.planks, 0);
                }
                if (depth == -13 && x >= -13 && x <= -5) {
                    if (x == -13) out.put(worldX, 81, z, Blocks.iron_block, 0);
                    out.put(worldX, 82, z, Blocks.stained_hardened_clay, (x & 2) == 0 ? 14 : 0);
                }
                if (depth >= -10 && depth <= 9 && a >= 24 && a <= 34) beacon(out, x, z, depth);
                if (a >= 16 && a <= 33 && depth >= -36 && depth <= -16) {
                    if ((a - 16) % 4 == 0 || depth == -16) out.put(worldX, 80, z, Blocks.quartz_block, 0);
                    if (a == 32 && depth == -17) {
                        for (int y = 81; y <= 87; y++) out.put(worldX, y, z, Blocks.iron_bars, 0);
                        out.put(worldX, 88, z, Blocks.glowstone, 0);
                    }
                }
            }
            guide(out, worldX, z);
            signs(out, worldX, z);
        }
    }

    private static void hall(Stamper out, int x, int z, int depth) {
        int a = abs(x);
        for (int h = 1; h <= 30; h++) {
            if (a <= 12 && h <= 14 && (depth != 47 || h <= 4)) continue;
            boolean skin = a == 32 || depth == 0 || depth == 47;
            if (!skin && h != 30 && h != 15 && h != 1 && !(a == 13 && h < 15)) continue;
            Block b = Blocks.quartz_block;
            int m = 0;
            if (h == 29 || h == 14 || h <= 2) b = Blocks.stonebrick;
            if (a == 32 && depth > 10 && depth < 44 && (h >= 6 && h <= 10 || h >= 19 && h <= 25)) {
                b = depth % 6 == 0 ? Blocks.iron_block : Blocks.stained_glass;
                m = depth % 6 == 0 ? 0 : 9;
            }
            if (depth == 0 && a <= 22 && h >= 15 && h <= 28) {
                // A player looking south sees negative world X on the right.
                boolean letters = title(-x, 27 - h) || text("G-01", -x, 21 - h);
                b = letters ? Blocks.glowstone : Blocks.stained_hardened_clay;
                m = letters ? 0 : h >= 22 ? 15 : 9;
            }
            if (depth == 0 && a >= 14 && a <= 21 && h >= 3 && h <= 12) {
                b = Blocks.stained_hardened_clay;
                m = abs(h - 8) == (a - 14) / 2 ? 0 : 9;
            }
            if (depth == 47 && a <= 16) {
                b = NervHeadquarters.emblemAt(x + 16, 30 - h) ? Blocks.redstone_block : Blocks.quartz_block;
            }
            out.put(x + SURFACE_X, 80 + h, z, b, m);
        }
        if (depth >= 10 && depth < 39 && x >= -16 && x < 16) {
            if (NervHeadquarters.emblemAt(x + 16, depth - 10)) out.put(x + SURFACE_X, 110, z, Blocks.redstone_block, 0);
        }
        if (a == 31 || depth == 1 || depth == 46)
            out.put(x + SURFACE_X, 111, z, (x + z) % 6 == 0 ? Blocks.glowstone : Blocks.iron_block, 0);
    }

    private static void beacon(Stamper out, int x, int z, int depth) {
        int u = abs(x) - 29, v = depth + 3, r = max(abs(u), abs(v));
        if (r > 5) return;
        for (int h = 1; h <= 60; h++) {
            if (h > 52 && r > 0 && h != 53) continue;
            if (h > 32 && h < 44 && r == 5) continue;
            if (h < 44 && r < 4 && h > 30) continue;
            Block b = Blocks.quartz_block;
            int m = 0;
            if (h > 53) b = h == 60 ? Blocks.glowstone : Blocks.iron_bars;
            else if (h == 53 || h == 44 || h == 31 || h == 12) b = Blocks.iron_block;
            else if (h >= 45 && h <= 51) {
                boolean number = abs(v) == 5 && text(x > 0 ? "0" : "1", u, 50 - h);
                b = number || abs(u) == 5 && abs(v) == 5 ? Blocks.glowstone : Blocks.stained_hardened_clay;
                if (b != Blocks.glowstone) m = 9;
            } else if (h >= 37 && h <= 40 || h >= 24 && h <= 26 || h >= 5 && h <= 7) {
                b = Blocks.stained_hardened_clay;
                m = 14;
            } else if (abs(u) <= 1 && abs(v) >= 4) b = h % 5 == 0 ? Blocks.glowstone : Blocks.stained_glass;
            out.put(x + SURFACE_X, 80 + h, z, b, m);
        }
    }

    // The door faces north. Loop around the east tower and return along the side-door axis.
    private static void guide(Stamper out, int x, int z) {
        int side, along;
        int local = x - SURFACE_X;
        if (z >= -632 && abs(local) <= 3) {
            side = local;
            along = -z;
        } else if (local >= 0 && local <= 43 && abs(z + 632) <= 3) {
            side = z + 632;
            along = x;
        } else if (abs(local - 43) <= 3 && z >= -751 && z <= -632) {
            side = local - 43;
            along = -z;
        } else if (local >= 9 && local <= 43 && abs(z + 751) <= 3) {
            side = z + 751;
            along = -x;
        } else if (abs(local - 9) <= 3 && z >= -751 && z <= -725) {
            side = local - 9;
            along = z;
        } else return;
        if (abs(side) <= 1) out.put(x, 80, z, Blocks.stained_hardened_clay, 9);
        if (Math.floorMod(along + abs(side), 16) == 0) out.put(x, 80, z, Blocks.quartz_block, 0);
        if (abs(side) == 2 && (along & 15) == 8) out.put(x, 80, z, Blocks.glowstone, 0);
    }

    static void signs(Stamper out, int x, int z) {
        if (abs(x - 8) > 11 || z < -612 || z > -20 || Math.floorMod(z + 96, 128) != 0) return;
        int dx = x - 8;
        if (abs(dx) == 11) {
            for (int y = 81; y <= 95; y++) out.put(x, y, z, Blocks.iron_block, 0);
        } else {
            for (int row = -1; row <= 5; row++) {
                boolean arrow = z == -608 ? dx == 9 - abs(row - 2) || row == 2 && dx >= 5 && dx <= 9
                    : dx == 7 && row >= 0 && row <= 4 || row == abs(dx - 7) && row <= 2;
                if (text("G-01", dx + 3, row) || arrow) out.put(x, 94 - row, z, Blocks.glowstone, 0);
                else out.put(x, 94 - row, z, Blocks.stained_hardened_clay, 9);
            }
        }
    }

    private static final String[] TITLE = { ".###. #### .##. #### ###. .##. #...# #####",
        "#.... #... #..# #... #..# #..# ##..# ..#..", "#.### ###. #..# ###. ###. #..# #.#.# ..#..",
        "#...# #... #..# #... #.#. #..# #..## ..#..", ".###. #### .##. #... #..# .##. #...# ..#.." };

    private static boolean title(int x, int row) {
        if (row < 0 || row >= TITLE.length) return false;
        int col = x + TITLE[row].length() / 2;
        return col >= 0 && col < TITLE[row].length() && TITLE[row].charAt(col) == '#';
    }

    private static boolean text(String label, int x, int row) {
        int col = x + label.length() * 2 - 1;
        if (row < 0 || row > 4 || col < 0 || col >= label.length() * 4 || (col & 3) == 3) return false;
        int bits = switch (label.charAt(col / 4)) {
            case 'G' -> 074557;
            case '0' -> 075557;
            case '1' -> 026227;
            case '-' -> 000700;
            default -> 0;
        };
        return (bits & 1 << ((4 - row) * 3 + 2 - (col & 3))) != 0;
    }
}
