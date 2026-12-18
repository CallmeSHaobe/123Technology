package com.newmaa.othtech.common.dimensions.structure.ross123b;

import static java.lang.Math.abs;
import static java.lang.Math.max;
import static java.lang.Math.min;

import net.minecraft.init.Blocks;

import com.newmaa.othtech.common.dimensions.structure.ross123b.RossCity.Stamper;

/** TT-08. Street furniture is keyed by road segment and side, not by owning chunk. */
final class TokyoStreet {

    private TokyoStreet() {}

    static void stamp(Stamper out) {
        int cx = out.chunkX * 16, cz = out.chunkZ * 16;
        if (abs(Math.floorMod(cx + 64, 128) - 64) > 16 && abs(Math.floorMod(cz + 64, 128) - 64) > 16) return;
        for (int i = 0; i < 256; i++) {
            int x = cx + i / 16, z = cz + i % 16;
            if (abs(x - 8) <= 66 && z >= -800 && z <= 32 || max(abs(x), abs(z)) >= 1984) continue;
            int dx = Math.floorMod(x + 56, 128) - 64, dz = Math.floorMod(z + 56, 128) - 64;
            if (min(abs(dx), abs(dz)) < 3 || min(abs(dx), abs(dz)) > 12) continue;
            int radius = max(abs(x - 8), abs(z - 8));
            if (abs(radius - TokyoRail.INNER) <= 16 || abs(radius - TokyoRail.OUTER) <= 16) continue;
            boolean ns = abs(dx) < abs(dz);
            int offset = ns ? dx : dz, axis = (ns ? x : z) - offset, along = ns ? z : x;
            int width = Math.floorMod(axis - 8, 512) == 0 ? 12 : 8;
            int side = abs(offset), p = Math.floorMod(along - 8, 128);
            if (side > width || width == 12 && abs(abs(along - 8) - 1584) <= 10) continue;
            int curb = width - side;
            int segment = along - p;
            long hash = RossTerrain.mix(out.seed, axis, segment, 6132 + (ns ? 3 : 0) + Integer.signum(offset));
            if (offset < 0) p = 128 - p;
            if (width == 12 && curb == 0 && p >= 20 && p <= 108) {
                int span = (p - 20) % 44;
                if (span == 0) for (int h = 81; h <= 93; h++) out.put(x, h, z, Blocks.iron_bars, 0);
                if ((hash & 64) == 0 || p < 33 || p > 56) {
                    int sag = min(span, 44 - span) / 6;
                    out.put(x, 92 - sag, z, Blocks.iron_bars, 0);
                    if (span % 6 == 0 && span != 0) out.put(x, 93 - sag, z, Blocks.iron_bars, 0);
                }
            }
            if (curb <= 1 && p >= 112 && p <= 115 && (hash & 128) != 0) {
                out.put(x, 81, z, Blocks.stonebrick, 0);
                out.put(x, 82, z, Blocks.iron_block, 0);
                out.put(x, 83, z, Blocks.stone_slab, 0);
            }
            if (p == 18 && curb == 0) {
                for (int h = 81; h <= 85; h++) out.put(x, h, z, Blocks.iron_bars, 0);
                for (int h = 86; h <= 88; h++) out.put(x, h, z, Blocks.stained_hardened_clay, 15);
                out.put(x, 88, z, Blocks.redstone_block, 0);
            }
            if (p >= 28 && p <= 42 && curb <= 2 && (hash & 3) == 0) {
                if (curb == 0) for (int h = 81; h <= 84; h++) {
                    boolean post = p == 28 || p == 42 || p == 35;
                    out.put(x, h, z, post ? Blocks.iron_block : Blocks.stained_glass, post ? 0 : 9);
                }
                if (curb == 1 && p >= 31 && p <= 37) out.put(x, 81, z, Blocks.wooden_slab, 0);
                out.put(x, 85, z, Blocks.quartz_block, 0);
                if (curb == 2) out.put(x, 86, z, Blocks.stained_hardened_clay, 9);
                if (curb == 1 && p == 35) out.put(x, 84, z, Blocks.glowstone, 0);
            }
            if (p >= 46 && p <= 48 && curb <= 1 && (hash & 4) != 0) {
                for (int y = 81; y <= 84; y++) out.put(x, y, z, Blocks.stained_hardened_clay, 14);
                if (curb == 1) out.put(x, 83, z, p == 48 ? Blocks.glowstone : Blocks.stained_glass, 0);
            }
            if (curb == 0 && p >= 95 && p <= 106 && (hash & 16) != 0) {
                if (p == 95 || p == 106) for (int h = 81; h <= 86; h++) out.put(x, h, z, Blocks.iron_bars, 0);
                for (int h = 84; h <= 88; h++) {
                    if (p > 101 && h > 86 && (hash & 32) != 0) continue;
                    out.put(x, h, z, Blocks.stained_hardened_clay, h == 84 || h == 88 ? 15 : (p / 3 % 2 == 0 ? 1 : 9));
                }
            }
            if (p >= 51 && p <= 91 && abs(curb - 3) <= 1) {
                int index = p < 72 ? 0 : 1;
                int roll = (int) (hash >>> (8 + index * 8)) & 255;
                if (roll < 100) return;
                int model = roll < 135 ? 1 : roll < 165 ? 2 : roll < 182 ? 6 : 0;
                vehicle(out, x, z, curb - 3, p - (index == 0 ? 61 : 82), model);
            }
        }
    }

    // Sedan, bus, box truck, ambulance, fire engine, patrol car, burnt shell.
    static void vehicle(Stamper out, int x, int z, int side, int along, int model) {
        int half = model == 1 ? 7 : model == 0 || model >= 5 ? 3 : 5;
        if (abs(along) > half || abs(side) > 1) return;
        boolean wheel = side != 0 && abs(along) == half - 1;
        if (wheel || side == 0) out.put(x, 81, z, Blocks.stained_hardened_clay, 15);
        boolean end = abs(along) == half;
        if (model == 6) {
            out.put(x, 82, z, Blocks.stonebrick, 2);
            if (side != 0 && along <= 0) out.put(x, 83, z, Blocks.iron_bars, 0);
            return;
        }
        int color = switch (model) {
            case 1 -> 9;
            case 2 -> 1;
            case 3, 4 -> 14;
            case 5 -> 11;
            default -> 7;
        };
        out.put(x, 82, z, Blocks.stained_hardened_clay, color);
        if (end && side != 0) out.put(x, 82, z, along > 0 ? Blocks.glowstone : Blocks.redstone_block, 0);
        if (half == 3 && abs(along) > 1) return;
        boolean box = model >= 2 && model <= 4 && along < half - 2;
        if (box) {
            for (int y = 83; y <= 85; y++)
                out.put(x, y, z, model == 4 ? Blocks.stained_hardened_clay : Blocks.quartz_block, model == 4 ? 14 : 0);
            if (model == 3 && along >= -2 && along <= 0) {
                out.put(x, 84, z, Blocks.stained_hardened_clay, 14);
                if (along == -1) for (int y = 83; y <= 85; y++) out.put(x, y, z, Blocks.stained_hardened_clay, 14);
            }
            if (model == 4 && side == 0) out.put(x, 86, z, Blocks.iron_bars, 0);
        } else {
            if (side != 0 || end || half == 3 && abs(along) == 1) {
                boolean pillar = model == 1 && along % 4 == 0;
                out.put(x, 83, z, pillar ? Blocks.iron_block : Blocks.stained_glass, pillar ? 0 : 7);
            }
            out.put(x, 84, z, Blocks.quartz_block, 0);
            if (model >= 3 && along == half - 2) out.put(x, 85, z, Blocks.stained_hardened_clay, side < 0 ? 14 : 11);
        }
    }
}
