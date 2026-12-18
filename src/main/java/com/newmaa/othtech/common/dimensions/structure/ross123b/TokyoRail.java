package com.newmaa.othtech.common.dimensions.structure.ross123b;

import static java.lang.Math.abs;
import static java.lang.Math.max;
import static java.lang.Math.min;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;

import com.newmaa.othtech.common.dimensions.structure.ross123b.RossCity.Stamper;

/** Street-centred viaducts and grade-separated approaches to the four mountain bores. */
final class TokyoRail {

    static final int INNER = 512, OUTER = 1280, DECK = 103;
    private final Stamper out;
    private int x, z;

    private TokyoRail(Stamper out) {
        this.out = out;
    }

    static boolean protectedArea(int x, int z) {
        int r = max(abs(x - 8), abs(z - 8));
        return abs(r - INNER) <= 52 || abs(r - OUTER) <= 52 || r >= 1960 && min(abs(x + 12), abs(z + 12)) <= 48;
    }

    static void stamp(Stamper out) {
        int cx = out.chunkX * 16, cz = out.chunkZ * 16;
        if (!protectedArea(cx + 8, cz + 8) && abs(cx + 20) > 15 && abs(cz + 20) > 15) return;
        TokyoRail rail = new TokyoRail(out);
        for (int i = 0; i < 256; i++) {
            rail.x = cx + i / 16;
            rail.z = cz + i % 16;
            rail.column();
        }
    }

    private void put(int y, Block block, int meta) {
        out.put(x, y, z, block, meta);
    }

    private void fill(int low, int high, Block block) {
        for (int y = low; y <= high; y++) put(y, block, 0);
    }

    private void column() {
        if (abs(x + 12) <= 6) subway(z, x + 12, true);
        if (abs(z + 12) <= 6) subway(x, z + 12, false);
        int a = abs(x - 8), b = abs(z - 8), r = max(a, b);
        int radius = r < 896 ? INNER : OUTER;
        int d = r - radius;
        if (abs(d) > 15) return;
        boolean ns = a > b;
        int along = ns ? z : x;
        boolean north = !ns && z < 8 && radius == INNER;
        boolean central = ns && x > 8 && radius == OUTER;
        int spacing = radius == INNER ? 272 : 704;
        int t = along - (north ? -116 : -12);
        boolean hub = abs(t) <= 96;
        if (!hub) t = along - 8 - (along < 8 ? -spacing : spacing);
        boolean stop = abs(t) <= (hub && central ? 96 : 42);
        int width = stop ? hub && central ? 13 : 8 : 6;
        if (abs(d) > width) return;
        if (hub && !north && d >= 4 && d <= 6) entrance(t, ns);
        if (stop || hub && !north && t >= 43 && t <= 46) concourse(t, d, central && hub, hub && !north, ns);
        if (z > 1200 && x >= -999 && x <= -976 && d >= -1) {
            if (d == -1) {
                put(DECK, Blocks.stonebrick, 0);
                put(DECK + 1, Blocks.iron_bars, 0);
            }
            if (d >= 2 && d <= 4 && x <= -990) car(x + 1000, d - 3, DECK - (x + 999) / 2);
            return;
        }
        if (abs(d) <= 1 && t >= -51 && t <= -29) {
            int y = DECK + t + 29;
            fill(81, y + 3, null);
            put(y - 1, Blocks.stonebrick, 0);
            put(y, Blocks.stone_brick_stairs, ns ? 2 : 0);
            if (y < DECK - 4) fill(DECK - 1, DECK, Blocks.stonebrick);
        } else {
            int joint = Math.floorMod(along - 8, 128);
            if (!stop && abs(t) > 55
                && joint > 12
                && joint < 116
                && abs(joint % 32 - 16) <= 2
                && abs(d) >= 4
                && abs(d) <= 5) {
                fill(81, DECK - 2, Blocks.stonebrick);
                put(83, Blocks.stained_hardened_clay, 1);
            }
            if (abs(d) == width) put(DECK - 1, Blocks.stained_hardened_clay, radius == INNER ? 9 : 1);
            else put(DECK - 1, Blocks.stonebrick, 0);
            put(DECK, abs(d) == 2 && stop ? Blocks.glowstone : abs(d) == 3 ? Blocks.planks : Blocks.stonebrick, 0);
            if (abs(d) == 3) {
                int curve = x > 8 ? z > 8 ? 8 : 7 : z > 8 ? 9 : 6;
                put(DECK + 1, Blocks.rail, a == b ? curve : ns ? 0 : 1);
            }
        }
        if (abs(d) == width) put(DECK + 1, Blocks.iron_bars, 0);
        if (stop) {
            int roof = DECK + 7 + (width - abs(d)) / 3;
            boolean rib = t % 12 == 0;
            if (abs(d) == width - 1 && rib) fill(DECK + 1, roof, Blocks.iron_block);
            if (rib || abs(d) == width || !(t > 24 && d > 2 && (t + d) % 4 != 0)) {
                put(roof, rib ? Blocks.quartz_block : Blocks.stained_glass, rib ? 0 : 9);
                if (rib && abs(d) == 4) put(roof - 1, Blocks.glowstone, 0);
            }
            if (abs(d) == width && abs(t) <= 12) {
                put(roof - 1, Blocks.stained_hardened_clay, radius == INNER ? 9 : 1);
                if (t % 6 == 0) put(roof - 2, Blocks.glowstone, 0);
            }
            if (abs(d - 3) <= 1 && t >= -22 && t <= 30 && t % 18 != 0) car(t, d - 3, DECK);
        } else if (abs(d) == 6 && along % 32 == 0) {
            fill(DECK + 2, DECK + 6, Blocks.iron_bars);
            put(DECK + 7, Blocks.glowstone, 0);
        }
    }

    private void concourse(int t, int d, boolean central, boolean transfer, boolean ns) {
        int edge = central ? 11 : 7;
        int a = abs(d);
        if (a == edge && abs(t) % 24 <= 2 && abs(t - 20) >= 12) {
            fill(81, DECK - 2, Blocks.iron_block);
            put(84, Blocks.stained_hardened_clay, 9);
            put(88, Blocks.glowstone, 0);
        }
        if (transfer && (d == 3 || d == 7)) {
            int end = ns ? 30 : 46;
            if (t >= end - 6 && t <= end) {
                fill(81, 82, Blocks.iron_bars);
                if (t == end) put(83, Blocks.glowstone, 0);
            }
        }
        if (!central) return;
        if (a == edge && abs(t) >= 35 && abs(t) <= 84 && t % 24 != 0) {
            if (abs(t) < 57 || abs(t) > 67) {
                fill(81, 90, Blocks.stonebrick);
                for (int y = 83; y <= 89; y++) put(y, Blocks.stained_glass, 9);
            }
            fill(91, 92, Blocks.quartz_block);
            put(93, Blocks.stained_hardened_clay, 1);
            if (abs(t) >= 44 && abs(t) <= 78) {
                int u = abs(t) - 45;
                if (u >= 0 && u < 32) for (int y = 94; y < 102; y++) {
                    put(
                        y,
                        NervHeadquarters.emblemAt(u, (101 - y) * 4) ? Blocks.redstone_block : Blocks.quartz_block,
                        0);
                }
            }
        }
        if (a <= 10 && abs(t) <= 86) {
            if (a == 2 || abs(t) == 62) put(80, Blocks.quartz_block, 0);
            if (a == 7 && t >= 48 && t <= 76 && t % 6 != 0) {
                put(81, Blocks.stonebrick, 0);
                put(82, Blocks.wooden_slab, 0);
            }
            if (t == -58 && d % 3 != 0) {
                put(81, Blocks.iron_block, 0);
                put(82, Blocks.glowstone, 0);
            }
            if (a == 4 && t % 8 == 0) put(101, Blocks.glowstone, 0);
        }
    }

    private void car(int t, int side, int y) {
        int bay = Math.floorMod(t, 18);
        put(y + 2, Blocks.stained_hardened_clay, 15);
        if (abs(side) == 1 || bay == 1 || bay == 17) {
            put(y + 3, Blocks.stained_hardened_clay, 14);
            put(y + 4, bay % 4 == 1 ? Blocks.quartz_block : Blocks.stained_glass, bay % 4 == 1 ? 0 : 11);
            if (bay == 1) put(y + 3, Blocks.glowstone, 0);
        }
        put(y + 5, Blocks.iron_block, 0);
    }

    // The offset matches RossRim's -14/-9 tracks, keeping the N-S bore west of the G-01 shell.
    private void subway(int along, int side, boolean ns) {
        int floor = ns ? 40 : 56;
        int y = max(floor, 80 - (2048 - abs(along)));
        int r = abs(along - 8);
        boolean platform = abs(r - OUTER) <= 36 || abs(r - INNER) <= 36 && (!ns || along > 0);
        boolean track = side == -2 || side == 3;
        put(y, track ? Blocks.planks : platform && side == 0 ? Blocks.quartz_block : Blocks.stonebrick, 0);
        fill(y + 1, y + 6, abs(side) == 6 ? Blocks.stonebrick : null);
        if (y + 7 <= 80) put(y + 7, side == 0 && along % 6 == 0 ? Blocks.glowstone : Blocks.iron_block, 0);
        else fill(y + 7, 88, null);
        if (track) {
            int slope = ns ? along > 0 ? 5 : 4 : along > 0 ? 2 : 3;
            put(y + 1, Blocks.rail, y == 80 || abs(along) < 2048 - (80 - floor) ? ns ? 0 : 1 : slope);
        }
        if (abs(side) == 6 && platform) put(y + 3, Blocks.stained_hardened_clay, ns ? 1 : 9);
    }

    private void entrance(int t, boolean ns) {
        int floor = ns ? 56 : 40;
        if (t < 6 || t > 6 + 80 - floor) return;
        int y = floor + t - 6;
        fill(y + 1, min(84, y + 5), null);
        put(y, t == 6 ? Blocks.quartz_block : Blocks.stone_brick_stairs, t == 6 ? 0 : ns ? 2 : 0);
        if (y + 6 < 80) put(y + 6, t % 6 == 0 ? Blocks.glowstone : Blocks.quartz_block, 0);
    }
}
