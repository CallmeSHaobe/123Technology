package com.newmaa.othtech.common.dimensions.structure.ross123b;

import static java.lang.Math.abs;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;

import com.newmaa.othtech.common.dimensions.structure.ross123b.RossCity.Stamper;

/** Local axes follow the shutter, including the mirrored lot quadrants. */
final class TokyoLiftTower {

    private TokyoLiftTower() {}

    static void column(Stamper out, TokyoLift lift, int x, int z, int roof) {
        int dx = x - lift.x, dz = z - lift.z;
        int u = (lift.rotated ? dz : dx) * ((lift.lot & 1) == 0 ? -1 : 1);
        int v = (lift.rotated ? -dx : dz) * ((lift.lot & 2) == 0 ? -1 : 1);
        int a = abs(u), b = abs(v);
        // Mount the sign outside the rails. World axes keep the lettering readable on rotated lots.
        int across = lift.rotated ? dx : -dz;
        boolean sign = lift.hasSign() && (lift.rotated ? dz : dx) == 16 && across >= -16 && across < 16;
        int inset = TokyoLift.inset(a, b);
        boolean rail = a == 15 && (b == 9 || b == 10);
        boolean beam = a <= 15 && (b == 9 || b == 10) || a <= 1 && b <= 16;
        boolean anchor = a >= 13 && a <= 16 && b >= 8 && b <= 11 || a <= 1 && b <= 1;
        // Only the suspension posts span the variable gap between the level cradle and the rock.
        if (anchor) {
            for (int y = lift.top + 1; y < roof; y++) {
                out.put(x, y, z, rail ? Blocks.iron_block : Blocks.stonebrick, 0);
            }
        }
        if (sign) {
            for (int row = 0; row < 29; row++) {
                boolean red = NervHeadquarters.emblemAt(across + 16, row);
                out.put(
                    x,
                    lift.top - 6 - row,
                    z,
                    red ? Blocks.stained_hardened_clay : Blocks.quartz_block,
                    red ? 14 : 0);
            }
            return;
        }
        if (inset < -2 && !anchor) return;
        if (lift.state == TokyoLift.State.FALLEN) {
            if (beam || anchor) out.put(x, lift.top, z, Blocks.stonebrick, 0);
            if (rail) {
                int end = lift.top - 4 - (u > 0 ? 7 : 0) - (v > 0 ? 3 : 0);
                for (int y = lift.top - 1; y >= end; y--)
                    out.put(x, y, z, y == end ? Blocks.glowstone : Blocks.iron_bars, 0);
            }
            return;
        }
        int glass = lift.glass();
        boolean broken = lift.state == TokyoLift.State.BROKEN;
        int cut = broken ? 14 + (u + v / 2) / 2 + ((u ^ v) & 3) : 0;
        for (int y = lift.top; y >= lift.bottom + cut; y--) {
            int depth = lift.top - y, h = y - lift.bottom;
            Block block;
            int meta = 0;
            if (depth <= 1 && (beam || anchor)) {
                block = depth == 0 ? Blocks.stonebrick : Blocks.iron_block;
            } else if (rail && lift.state == TokyoLift.State.JAMMED && h < 8) {
                block = h == 3 ? Blocks.glowstone : Blocks.stained_hardened_clay;
                if (block != Blocks.glowstone) meta = h % 2 == 0 ? 15 : 1;
            } else if (rail && h >= 2) {
                block = h % 20 == 3 ? Blocks.glowstone : Blocks.stained_hardened_clay;
                if (block != Blocks.glowstone) meta = b == 9 ? 7 : 14;
            } else if (inset < 0) {
                if (depth % 25 == 4 && h > 4) block = Blocks.stonebrick;
                else if (depth % 25 == 3 && h > 5 && inset == -2) block = Blocks.iron_bars;
                else continue;
            } else if (broken && h < cut + 5 && inset == 0) {
                if (depth % 5 == 4) block = Blocks.cobblestone;
                else if ((a + b) % 4 == 0) block = Blocks.iron_bars;
                else continue;
            } else if (h == 0) {
                boolean lamp = a <= 9 && a % 4 <= 1 && b <= 12 && b % 6 != 3;
                block = lamp ? Blocks.glowstone : inset == 0 ? Blocks.quartz_block : Blocks.stained_hardened_clay;
                if (block == Blocks.stained_hardened_clay) meta = 15;
            } else if (h <= 2 || depth == 0 || depth % 5 == 4) {
                block = inset == 0 ? Blocks.quartz_block : Blocks.stonebrick;
            } else if (inset == 0) {
                int along = a == 13 ? b : a;
                if (v == 16 && a <= 1) {
                    block = Blocks.stained_hardened_clay;
                    meta = 14;
                } else if (a + b == 25 || along % 6 == 0) block = Blocks.quartz_block;
                else {
                    block = Blocks.stained_glass;
                    meta = glass;
                }
            } else if (a == 3 && b <= 4 || b == 4 && a <= 3) {
                block = a == 0 && depth % 5 == 0 ? Blocks.glowstone : Blocks.stonebrick;
            } else continue;
            out.put(x, y, z, block, meta);
        }
    }

    static void wreck(Stamper out, TokyoLift lift, int x, int z, int floor) {
        int u = lift.rotated ? z - lift.z : x - lift.x;
        int v = lift.rotated ? x - lift.x : z - lift.z;
        int grit = (int) RossTerrain.mix(out.seed, x, z, 5812) & 7;
        int edge = TokyoLift.inset(abs(u), abs(v));
        int split = abs(v + u / 2 - 2);
        int bevel = Math.max(0, (abs(v) - 8) / 2);
        int height = 3 + u / 3 - bevel + grit / 3;
        if (edge < 0) height = grit + edge - 6;
        else if (split <= 2) height = grit / 3;
        else if (v < -u / 2) height = 2 + (12 - u) / 4 - bevel + grit / 4;
        if (height < 0) return;
        // Two slabs have sheared in opposite directions. Expose their edges through the rubble.
        for (int h = 0; h <= height; h++) {
            Block block = Blocks.cobblestone;
            if (h > 0) {
                if (abs(v) == 9 && h == height) block = Blocks.iron_block;
                else if (split <= 2 || h == height && grit == 7) block = Blocks.iron_bars;
                else if ((height - h - grit / 3) % 4 == 0) block = Blocks.stonebrick;
                else if (edge == 0 && grit >= 4) block = Blocks.stained_glass;
                else if (h == height && grit == 3) block = Blocks.stained_hardened_clay;
            }
            out.put(
                x,
                floor + h,
                z,
                block,
                block == Blocks.stained_glass ? lift.glass() : block == Blocks.stained_hardened_clay ? 14 : 0);
        }
    }
}
