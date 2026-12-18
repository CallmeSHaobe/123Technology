package com.newmaa.othtech.common.dimensions.structure.ross123b;

import static java.lang.Math.abs;
import static java.lang.Math.max;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;

import com.newmaa.othtech.common.dimensions.structure.ross123b.RossCity.Stamper;

/** One reserved parcel per selected block. Site numbers are stable even when a lift changes corner. */
final class TokyoFort {

    enum Kind {
        LAUNCH,
        RACK,
        ARSENAL,
        CANNON,
        SILO,
        BATTERY,
        RADAR,
        FEED,
        SHELTER,
        DEPOT
    }

    static final class Site {

        final int x, z, id;
        final Kind kind;

        Site(int x, int z, Kind kind, int id) {
            this.x = x;
            this.z = z;
            this.kind = kind;
            this.id = id;
        }

        boolean owns(int worldX, int worldZ) {
            return max(abs(worldX - x), abs(worldZ - z)) <= 24;
        }
    }

    private static final Site[][] PLAN = new Site[32][32];

    static {
        int[][] shafts = { { 3, 3 }, { -3, -4 }, { -2, -5 }, { 1, -5 }, { 3, -4 }, { 4, -2 }, { 4, 1 }, { 2, 4 },
            { 1, 5 }, { -1, 4 }, { -3, 3 }, { -3, -3 } };
        for (int i = 0; i < shafts.length; i++) reserve(shafts[i][0], shafts[i][1], Kind.LAUNCH, i + 1);
        reserve(10, -2, Kind.DEPOT, 1);
        reserve(10, 1, Kind.DEPOT, 2);
        List<Integer> blocks = new ArrayList<>();
        for (int i = 0; i < 1024; i++) {
            int bx = i / 32 - 16, bz = i % 32 - 16;
            int x = bx * 128 + 72, z = bz * 128 + 72;
            if (!RossTerrain.downtown(x, z) || max(abs(x), abs(z)) < 264
                || abs(x) < 100 && z < 0
                || abs(x) > 1920
                || abs(z) > 1920
                || PLAN[bx + 16][bz + 16] != null) continue;
            blocks.add(i);
        }
        blocks.sort(Comparator.comparingLong(i -> RossTerrain.mix(12322L, i / 32, i % 32, 5921)));
        distribute(blocks, Kind.BATTERY, 16, 1800);
        distribute(blocks, Kind.RADAR, 12, 1450);
        distribute(blocks, Kind.RACK, 32, 0);
        distribute(blocks, Kind.CANNON, 8, 0);
        distribute(blocks, Kind.ARSENAL, 16, 0);
        distribute(blocks, Kind.SILO, 48, 0);
        distribute(blocks, Kind.FEED, 24, 0);
        distribute(blocks, Kind.SHELTER, 40, 0);
    }

    private static void distribute(List<Integer> blocks, Kind kind, int count, int minRadius) {
        int id = 0;
        for (int i : blocks) {
            int bx = i / 32 - 16, bz = i % 32 - 16;
            if (PLAN[bx + 16][bz + 16] != null || Math.hypot(bx * 128 + 72, bz * 128 + 72) < minRadius) continue;
            reserve(bx, bz, kind, ++id);
            if (id == count) return;
        }
        throw new IllegalStateException(kind.name());
    }

    private static void reserve(int bx, int bz, Kind kind, int id) {
        PLAN[bx + 16][bz + 16] = new Site(bx * 128 + 44, bz * 128 + 44, kind, id);
    }

    static Site at(int x, int z, TokyoLift lift) {
        if (x < -2048 || x >= 2048 || z < -2048 || z >= 2048) return null;
        Site site = PLAN[(x >> 7) + 16][(z >> 7) + 16];
        if (site == null || lift == null || !site.owns(lift.x, lift.z)) return site;
        return new Site(site.x + 56, site.z, site.kind, site.id);
    }

    static boolean nearSite(long seed, int x, int z) {
        for (int i = x - 60; i <= x + 60; i += 120) for (int j = z - 60; j <= z + 60; j += 120) {
            if (at(i, j, null) == null) continue;
            Site s = at(i, j, TokyoLift.at(seed, i, j));
            if (max(abs(x - s.x), abs(z - s.z)) <= 60) return true;
        }
        return false;
    }

    private final Stamper out;
    private final Site site;
    private int x, z, u, v, a, b;

    private TokyoFort(Stamper out, Site site) {
        this.out = out;
        this.site = site;
    }

    static void stamp(Stamper out, Site site) {
        if (site == null || site.kind == Kind.LAUNCH || !out.touches(site.x, 80, site.z, 22, 90, 22)) return;
        TokyoFort fort = new TokyoFort(out, site);
        for (int i = 0; i < 256; i++) fort.column(out.chunkX * 16 + i / 16, out.chunkZ * 16 + i % 16);
    }

    private void put(int y, Block block) {
        out.put(x, y, z, block, 0);
    }

    private void paint(int y, int dye) {
        out.put(x, y, z, Blocks.stained_hardened_clay, dye);
    }

    private void fill(int lo, int hi, Block block) {
        for (int y = lo; y <= hi; y++) put(y, block);
    }

    private void column(int worldX, int worldZ) {
        x = worldX;
        z = worldZ;
        u = x - site.x;
        v = z - site.z;
        a = abs(u);
        b = abs(v);
        int r = max(a, b);
        if (r > 22) return;
        if (r == 22) {
            paint(80, ((u + v) & 4) == 0 ? 15 : 1);
            if (a == b) {
                fill(81, 85, Blocks.iron_bars);
                put(86, Blocks.glowstone);
            }
            return;
        }
        switch (site.kind) {
            case RACK, ARSENAL -> rack();
            case CANNON, BATTERY -> battery();
            case RADAR -> radar();
            case SILO -> silo();
            case FEED -> feed();
            case SHELTER -> shelter();
            case DEPOT -> depot();
            default -> throw new IllegalStateException();
        }
    }

    private void rack() {
        boolean tall = site.kind == Kind.RACK;
        int state = tall ? site.id % 6 : 3;
        int top = tall ? 164 : 117;
        if (state == 5) top = 99 + (u + 20) / 2 + ((x ^ z) & 3);
        if (a > 18 || b > 16) return;
        boolean rib = a >= 16 || b >= 14;
        int opening = switch (state) {
            case 0 -> 0;
            case 2 -> 6;
            default -> 14;
        };
        for (int y = 81; y <= top; y++) {
            if (y == top || y == 88 || a >= 16 && b >= 14) put(y, Blocks.iron_block);
            else if (rib) {
                if (a <= 3 && y <= 85 || v >= 14 && y > 88 && a < opening && y < top - 4) continue;
                if (state == 4 && v > 0 && u > 0 && y > 120 + a) continue;
                if (y % 12 < 2) paint(y, 14);
                else if (a == 18 || b == 16) {
                    if (v == 16 && a < 14 && y > 88) paint(y, y % 5 == 0 ? 7 : 15);
                    else out.put(x, y, z, y % 6 < 3 ? Blocks.stained_glass : Blocks.stonebrick, y % 6 < 3 ? 9 : 0);
                }
            } else if (y > 88 && (a == 12 && v == -8 || v == -10 && y % 12 == 0)) {
                put(y, y % 8 == 0 ? Blocks.glowstone : Blocks.iron_block);
            }
        }
        if (v == 16 && a <= 10 && top == 164 && state == 0) {
            for (int y = 123; y <= 142; y++) {
                if (NervHeadquarters.emblemAt((u + 10) * 3 / 2, (142 - y) * 3 / 2)) paint(y, 14);
            }
        }
        if (state == 3 || rib) return;
        // Twin suspended equipment frames, yellow clamps and a moving gantry stopped mid-travel.
        int j = abs(a - 6);
        for (int y = 90; y <= top - 4; y++) {
            if (j <= 2 && b <= 2 && y < top - 8) paint(y, y % 16 == 0 ? 4 : 15);
            if (j <= 3 && b <= 3 && y > 99 && y < 126) put(y, Blocks.iron_block);
            if (j <= 4 && v >= -9 && v <= 4 && (y == 96 || y == 128)) paint(y, 1);
            if (j == 0 && v == 4 && y == 112) put(y, Blocks.glowstone);
        }
    }

    private void battery() {
        boolean heavy = site.kind == Kind.CANNON;
        int r = u * u + v * v;
        if (r <= 256) fill(81, 85, Blocks.stonebrick);
        if (r <= 121) fill(86, 90, Blocks.iron_block);
        if (r >= 196 && r <= 256 && b > 3) fill(86, 88, Blocks.cobblestone);
        if (a <= 9 && b <= 7) {
            fill(91, 97 - a / 3, Blocks.stonebrick);
            paint(93, 14);
        }
        int barrel = heavy ? a : abs(a - 4);
        if (v >= 3 && v <= 21 && barrel <= (heavy ? 2 : 1)) {
            int y = 94 + v / 3;
            fill(y - 1, y + 1, Blocks.iron_block);
            if (v > 17) paint(y, 15);
        }
    }

    private void radar() {
        int r = u * u + v * v;
        if (r <= 81) fill(81, 86, Blocks.stonebrick);
        if (r <= 16) fill(87, 110, Blocks.iron_block);
        if (r <= 289) {
            int y = 110 + r / 32;
            put(y, r >= 256 ? Blocks.iron_block : Blocks.quartz_block);
            if (a == 0 || b == 0) fill(y + 1, 120 - max(a, b) / 3, Blocks.iron_bars);
        }
        if (r == 0) put(121, Blocks.glowstone);
    }

    private void silo() {
        int r = max(abs(a - 10), abs(b - 10));
        if (r > 8) return;
        if (r == 8) paint(80, ((u + v) & 4) == 0 ? 1 : 15);
        else if (r == 7 || u * v < 0) put(80, Blocks.iron_block);
        else {
            fill(66, 80, r == 6 ? Blocks.stonebrick : null);
            put(65, Blocks.iron_block);
            if (r <= 3) {
                fill(66, 84 - r, Blocks.quartz_block);
                paint(79, 14);
            }
            if (r == 6) put(81, Blocks.iron_bars);
        }
    }

    private void feed() {
        if (a >= 9 && a <= 13 && b <= 2) {
            fill(81, 118, Blocks.iron_block);
            for (int y = 84; y <= 116; y += 8) paint(y, 1);
        }
        if (a <= 13 && b <= 2) fill(116, 119, Blocks.stonebrick);
        if (a <= 1 && b <= 1) fill(100, 115, Blocks.iron_bars);
        if (a <= 3 && b <= 3) {
            fill(95, 100, Blocks.iron_block);
            paint(96, 4);
        }
        if (a < 7 && b >= 9 && b <= 16) {
            fill(81, 85, Blocks.stonebrick);
            if (a % 3 == 0) fill(86, 88, Blocks.iron_bars);
            put(89, Blocks.glowstone);
        }
    }

    private void shelter() {
        if (a > 18 || b > 18) return;
        put(63, Blocks.stonebrick);
        fill(64, 70, max(a, b) == 18 ? Blocks.iron_block : null);
        put(71, u % 6 == 0 && v % 6 == 0 ? Blocks.glowstone : Blocks.stonebrick);
        if (a <= 2 && v >= -9 && v <= 7) {
            int y = 71 - v;
            fill(y + 1, y + 4, null);
            out.put(x, y, z, Blocks.stone_brick_stairs, 3);
        }
        if (a <= 4 && b <= 10) {
            if (a == 4) fill(81, 85, Blocks.stonebrick);
            put(86, Blocks.iron_block);
            if (v == -10 && a <= 3) paint(85, 9);
        }
        if (a > 6 && a < 16 && b % 4 == 1) {
            put(64, Blocks.planks);
            if (a == 7 || a == 15) put(65, Blocks.iron_bars);
        }
    }

    private void depot() {
        if (a <= 19 && b <= 21) {
            if (a == 19 || a % 10 == 0 && b == 20) fill(81, 94, Blocks.stonebrick);
            put(95 + (19 - a) / 5, b % 6 == 0 ? Blocks.quartz_block : Blocks.iron_block);
            if (a == 5 || a == 14) {
                put(80, Blocks.planks);
                put(81, Blocks.rail);
            }
            if (b < 17 && v != 0 && (abs(u - 5) <= 1 || abs(u - 14) <= 1)) {
                put(82, Blocks.iron_block);
                put(85, Blocks.quartz_block);
                if (u != 5 && u != 14 || b == 1 || b == 16) {
                    paint(83, 9);
                    if (v % 4 == 0) put(84, Blocks.iron_block);
                    else out.put(x, 84, z, Blocks.stained_glass, 11);
                }
            }
        }
    }
}
