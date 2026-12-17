package com.newmaa.othtech.common.dimensions.structure.ross123b;

import static java.lang.Math.abs;
import static java.lang.Math.max;
import static java.lang.Math.min;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;

import com.newmaa.othtech.common.dimensions.structure.ross123b.RossCity.Stamper;

/** Fixed civil works below the lift envelope. All coordinates are local to the stamped column. */
final class VaultWorks {

    private final Stamper out;
    private int x, z;

    private VaultWorks(Stamper out) {
        this.out = out;
    }

    static void stamp(Stamper out) {
        VaultWorks works = new VaultWorks(out);
        for (int i = 0; i < 256; i++) {
            works.x = out.chunkX * 16 + i / 16;
            works.z = out.chunkZ * 16 + i % 16;
            works.column();
        }
    }

    private void put(int y, Block block) {
        out.put(x, y, z, block, 0);
    }

    private void paint(int y, int dye) {
        out.put(x, y, z, Blocks.stained_hardened_clay, dye);
    }

    private void fill(int low, int high, Block block) {
        for (int y = low; y <= high; y++) put(y, block);
    }

    private void grade(Block block) {
        fill(8, 15, Blocks.stonebrick);
        put(16, block);
        fill(17, 44, null);
    }

    private void column() {
        daylight();
        if (x < -264 || x > 460 || z < -265 || z > 1670) return;
        if (abs(x) <= 12 && z < -192) return;
        if (z <= 466) {
            roads();
            perimeter();
        }
        if (abs(x - 392) <= 15) rail();
        if (abs(x + 120) <= 30 && z >= 370 && z <= 712) power();
    }

    private static int segment(int along, int across, int start, int end) {
        return max(abs(across), max(start - along, along - end));
    }

    private void roads() {
        // The southeast quadrant follows the two outer edges of the reservoir, not its waterline.
        int horizontal = min(segment(x, z + 220, -220, 220), segment(x, z - 220, -220, 18));
        horizontal = min(horizontal, min(segment(x, z - 18, 220, 365), segment(x, z - 365, 18, 365)));
        int vertical = min(segment(z, x + 220, -220, 220), segment(z, x - 220, -220, 18));
        vertical = min(vertical, min(segment(z, x - 18, 220, 365), segment(z, x - 365, 18, 365)));
        horizontal = min(horizontal, min(segment(x, z, -236, -220), segment(x, z + 64, 220, 396)));
        vertical = min(vertical, min(segment(z, x, 192, 220), segment(z, x + 120, 220, 391)));
        horizontal = min(horizontal, segment(x, z - 365, 365, 428));
        vertical = min(vertical, segment(z, x - 428, 365, 428));
        vertical = min(vertical, segment(z, x - 365, 365, 428));
        horizontal = min(horizontal, segment(x, z - 428, 365, 428));
        horizontal = min(horizontal, segment(x, z - 428, 428, 453));
        vertical = min(vertical, segment(z, x - 428, 428, 453));
        horizontal = min(horizontal, segment(x, z - 453, 428, 453));
        vertical = min(vertical, segment(z, x - 453, 428, 453));
        int d = min(horizontal, vertical);
        if (d > 7 || RossTerrain.cisternRadius(x, z) <= RossTerrain.BANK_EDGE) return;
        int along = horizontal < vertical ? x : z;
        boolean junction = max(horizontal, vertical) <= 7;
        long wear = RossTerrain.mix(out.seed, x, z, 5840);
        boolean torn = (RossTerrain.mix(out.seed, x >> 3, z >> 3, 5841) & 7) == 0;
        grade(Blocks.stone);
        if (torn && (wear & 3) == 0) put(16, Blocks.cobblestone);
        else if (!junction && (d == 5 || d == 0 && (along & 7) < 4)) put(16, Blocks.quartz_block);
        else if (d >= 6) put(16, d == 7 && along % 12 == 0 ? Blocks.glowstone : Blocks.stonebrick);
        if (!junction && d == 7 && torn && (wear & 7) == 0) put(17, Blocks.stone_slab);
    }

    private void perimeter() {
        // South freight portal into the ground-level circulation loop, away from the east emblem.
        if (abs(x) <= 7 && z >= 165 && z <= 207) {
            int a = abs(x);
            put(16, a == 5 ? Blocks.quartz_block : Blocks.stonebrick);
            fill(17, 24, a == 7 ? Blocks.stonebrick : null);
            if (a == 7 && z % 4 == 0) put(20, Blocks.glowstone);
            put(25, a == 4 && z % 5 == 0 ? Blocks.glowstone : Blocks.iron_block);
            if (z == 207) paint(25, (x & 2) == 0 ? 1 : 15);
        }
        // Two glass guard booths flank the raised booms on the freight apron.
        int a = abs(x), b = abs(z - 211);
        if (a >= 5 && a <= 12 && b <= 4) {
            grade(Blocks.stonebrick);
            boolean wall = a == 5 || a == 12 || b == 4;
            if (wall && !(b <= 1 && a == 12)) {
                put(17, Blocks.iron_block);
                fill(18, 20, b == 4 && (a == 5 || a == 12) ? Blocks.quartz_block : Blocks.glass);
            }
            put(21, a == 8 && b == 0 ? Blocks.glowstone : Blocks.stonebrick);
        }
        if (a == 4 && z == 211) for (int y = 17; y <= 23; y++) paint(y, y % 2 == 0 ? 14 : 0);
        if (x >= -104 && x <= -24 && z >= 228 && z <= 259) {
            grade(Blocks.stone);
            if (z == 239 || z == 249 || x % 6 == 0 && (z < 239 || z > 249)) put(16, Blocks.quartz_block);
            if (z == 244 && (x & 7) < 4) paint(16, 4);
            if (z <= 239 && abs(x + 64) <= 4) put(16, Blocks.stone);
            if (z >= 230 && z <= 237 && abs(x + 81) <= 1) {
                paint(17, 7);
                put(18, z == 231 ? Blocks.glass : Blocks.stonebrick);
            }
        }
        if (abs(a - 242) <= 20 && abs(z + 144) <= 21) defense(a - 242, z + 144, x > 0);
    }

    private void defense(int u, int v, boolean ruined) {
        int a = abs(u), b = abs(v), r = max(a, b);
        if (v >= 9 && v <= 20 && u >= -15 && u <= 9) {
            grade(Blocks.stonebrick);
            if (u < -9) return;
            boolean door = u == -9 && v >= 15 && v <= 17 || v == 9 && a <= 2;
            if (!door && (a == 9 || v == 9 || v == 20)) {
                fill(17, 20, Blocks.stonebrick);
                if (v == 20 && a <= 6) put(19, Blocks.iron_bars);
            }
            put(21, a == 4 && v == 15 ? Blocks.glowstone : Blocks.iron_block);
            put(22, Blocks.grass);
            return;
        }
        if (r > 14 && !(a <= 2 && v < -14)) return;
        boolean breach = ruined && u + v < -3;
        grade(Blocks.stonebrick);
        if (breach) {
            int h = (int) RossTerrain.mix(out.seed, x, z, 5842) & 3;
            fill(17, 16 + h, Blocks.cobblestone);
            if (h == 3) put(20, Blocks.iron_bars);
        } else if (r >= 10 && r <= 14) {
            fill(17, 20, Blocks.stonebrick);
            put(21, Blocks.grass);
            if (v < 0 && a <= 7) put(19, Blocks.iron_bars);
        } else if (a + b <= 10 && r <= 7) {
            fill(17, 21, Blocks.stonebrick);
            paint(22, 13);
            if (r <= 4) put(23, Blocks.grass);
        }
        if (!breach && a == 2 && v <= -4) {
            paint(22, 7);
            if (v % 5 == 0) put(23, Blocks.iron_block);
        }
    }

    // Sample the smooth dome profile without its small-scale rock noise; keep both platforms level.
    static int track(int z) {
        double radial = Math.hypot(392, min(1536, max(0, z)));
        double t = (radial - 392) / (RossTerrain.VAULT_RADIUS - 392);
        return 46 - (int) Math.round(56 * (1 - Math.sqrt(1 - t * t)));
    }

    private void rail() {
        if (z < -98 || z > 1624) return;
        int u = x - 392, a = abs(u), y = track(z);
        int v = z < 768 ? z + 64 : z - 1570;
        boolean station = abs(v) <= 30;
        boolean landing = v > 30 && v <= 64 && u >= 5 && u <= 14;
        if (a <= 4 || station || landing) {
            if (station || landing) grade(Blocks.stonebrick);
            fill(y - 5, y + 10, null);
        }
        if (a <= 1) {
            fill(y - 3, y, Blocks.stonebrick);
            put(y + 1, a == 0 ? Blocks.iron_block : Blocks.stone_slab);
            if (a == 1) paint(y - 1, 9);
            if (z == -98 || z == 1624) fill(y + 1, y + 3, Blocks.iron_block);
        }
        if (Math.floorMod(z, 40) <= 2 && a <= 4 && !(station && abs(v) < 9)) {
            if (a <= 1) fill(10, y - 4, Blocks.stonebrick);
            fill(y - 6, y - 5, Blocks.quartz_block);
            if (a == 4) put(y - 5, Blocks.glowstone);
        }
        if (station) {
            if (u >= 3 && u <= 13) {
                put(y - 1, Blocks.stonebrick);
                if (u == 4) paint(y, 4);
                else put(y, Blocks.quartz_block);
                if (u == 13 || abs(v) == 30 && !(v > 0 && u >= 6 && u <= 10)) put(y + 1, Blocks.iron_bars);
                boolean support = abs(v) == 5 || abs(v) == 12 || abs(v) == 24;
                if (u == 12 && support) fill(17, y + 6, Blocks.stonebrick);
                if (u == 11 && support) put(y + 4, Blocks.glowstone);
                if (u == 10 && abs(v) < 20 && Math.floorMod(v, 12) < 5) put(y + 1, Blocks.stone_slab);
                if (abs(v) <= 24 && !(v > 10 && v < 16 && u <= 9)) {
                    if (v % 6 == 0 || u == 3 || u == 13) put(y + 6, Blocks.iron_block);
                    else out.put(x, y + 6, z, Blocks.stained_glass, 9);
                }
            }
        } else if (v > 30 && v <= 30 + y - 16 && u >= 5 && u <= 11) {
            int step = y - (v - 30);
            fill(16, step, Blocks.stonebrick);
            if (u == 5 || u == 11) put(step + 1, Blocks.iron_bars);
            else out.put(x, step + 1, z, Blocks.stone_brick_stairs, 3);
        }
    }

    private void power() {
        int u = x + 120, a = abs(u);
        if (a <= 27 && z <= 424) {
            grade(Blocks.stonebrick);
            if ((a == 27 || z == 370 || z == 424) && !(a <= 5 && z == 370)) {
                fill(17, 19, Blocks.iron_bars);
                if ((x + z) % 9 == 0) put(20, Blocks.glowstone);
            }
            // Four transformer banks, with porcelain bushings and exposed cooling fins.
            int p = abs(a - 14), q = abs(abs(z - 397) - 12);
            if (p <= 7 && q <= 7) {
                fill(17, 22, p == 7 && q % 2 == 0 ? Blocks.iron_bars : Blocks.stonebrick);
                paint(23, 9);
                if (p == 4 && q == 3) {
                    fill(24, 27, Blocks.quartz_block);
                    put(28, Blocks.iron_block);
                }
            }
        }
        if (z < 400 || z > 688 || a > 10) return;
        int phase = (z - 400) % 48;
        int joint = min(phase, 48 - phase);
        if (a <= 3) {
            fill(8, 13, Blocks.stonebrick);
            if (a == 2) {
                put(12, Blocks.iron_block);
                paint(13, u < 0 ? 1 : 9);
            }
            if (phase >= 6 && phase < 12 && z > 424) fill(
                14,
                max(14, RossTerrain.geoFront(out.seed, x, z).floor),
                a == 3 ? Blocks.stonebrick : Blocks.glass);
        }
        if (joint <= 1 && a <= 9) {
            if (a == 3) fill(10, 40, Blocks.stonebrick);
            if (phase == 0 && a < 3) fill(36 + a, 40, Blocks.stonebrick);
            fill(40, 41, Blocks.iron_block);
            if (a == 8) fill(42, 44, Blocks.quartz_block);
            if (a == 0) put(42, Blocks.glowstone);
        }
        if (a == 8) {
            boolean snapped = u > 0 && z > 544 && z < 592;
            if (snapped && joint > 17) return;
            int h = snapped ? 45 - joint : 45 - joint * (48 - joint) / 96;
            fill(h, h + 1, Blocks.iron_bars);
        }
    }

    private void daylight() {
        // Centre fixtures on street intersections, never over a lift. Supplement the short block-light range below.
        int u = Math.floorMod(x + 120, 256) - 128, v = Math.floorMod(z + 120, 256) - 128;
        if (abs(u) > 21 || abs(v) > 21) return;
        int cx = x - u, cz = z - v;
        if (cx == 8 || Math.hypot(cx, cz) > 1820) return;
        long group = RossTerrain.mix(out.seed, cx, cz, 5843);
        boolean lit = (group & 3) != 0;
        int r = u * u + v * v;
        if (r > 441) return;
        RossTerrain.Column c = RossTerrain.geoFront(out.seed, x, z);
        int y = c.roof - 2;
        fill(y + 1, c.roof, Blocks.stonebrick);
        if (r >= 361 || r >= 196 && r < 256 || abs(u) <= 1 || abs(v) <= 1) {
            put(y, Blocks.iron_block);
            if (r >= 361) paint(y - 1, 9);
        } else {
            boolean on = lit && !(u < 0 && v > 0 && (group & 4) == 0);
            put(y, on ? Blocks.glowstone : Blocks.stonebrick);
            out.put(x, y - 1, z, Blocks.stained_glass, on ? 4 : 7);
        }
        if (lit && abs(u) % 8 == 0
            && abs(v) % 8 == 0
            && c.floor > c.waterLevel + 1
            && max(abs(x), abs(z)) > 380
            && RossTerrain.cisternRadius(x, z) > RossTerrain.RING_EDGE
            && !(x >= -440 && x <= -240 && abs(z) <= 24)) {
            put(c.floor, Blocks.glowstone);
        }
    }
}
