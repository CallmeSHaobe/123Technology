package com.newmaa.othtech.common.dimensions.structure.ross123b;

import static java.lang.Math.abs;
import static java.lang.Math.max;
import static java.lang.Math.min;

import java.util.Arrays;

import net.minecraft.init.Blocks;

import com.newmaa.othtech.common.dimensions.structure.ross123b.RossCity.Stamper;

/** Surface-only infrastructure. The cardinal cuts pass under the contour road, never through its deck. */
final class RossRim {

    private RossRim() {}

    static void stamp(Stamper out) {
        for (int i = 0; i < 256; i++) {
            int x = out.chunkX * 16 + i / 16, z = out.chunkZ * 16 + i % 16;
            int u = abs(x) - 1712, v = abs(z) - 1712;
            if (max(abs(u), abs(v)) <= 15) {
                station(out, x, z, u, v, i << 8);
                continue;
            }
            boolean ns = abs(z) > abs(x);
            int d = max(abs(x), abs(z)), t = ns ? x : z;
            boolean pass = d >= 2048 && d <= 2680 && t >= -19 && t <= 19;
            boolean ramp = d >= 2200 && d <= 2308 && t >= 20 && t <= 34;
            double r = Math.hypot(x, z);
            double offset = r > 2260 && r < 2350 ? RossTerrain.ringOffset(x, z) : 100;
            boolean lookout = offset < -6 && offset >= -20 && t >= -15 && t <= 15;
            if (!pass && !ramp && !lookout && abs(offset) > 7) continue;
            int base = i << 8;
            int ground = RossTerrain.terrainHeight(out.seed, 63, x, z);
            if (pass) {
                boolean tunnel = d >= 2280 && d <= 2608;
                int deck = tunnel ? max(ground, 94) : 80;
                clear(out, base, deck + 1);
                for (int y = 75; y <= 80; y++) out.put(x, y, z, Blocks.stonebrick, 0);
                if (tunnel) {
                    for (int y = ground + 1; y <= deck; y++) out.put(x, y, z, Blocks.stonebrick, 0);
                    boolean frame = d % 16 < 2 || d <= 2281 || d >= 2607;
                    boolean wall = abs(t) >= 18 || t >= -5 && t <= -3;
                    for (int y = 81; y <= 92; y++) {
                        if (!wall && y < 92) out.clear(x, y, z);
                        else if (y == 92 && (t == 2 || t == 14 || t == -12) && d % 8 <= 3)
                            out.put(x, y, z, Blocks.glowstone, 0);
                        else if (y == 84) out.put(x, y, z, Blocks.stained_hardened_clay, 9);
                        else out.put(x, y, z, frame ? Blocks.iron_block : Blocks.stonebrick, 0);
                    }
                }
                if (t <= -6) {
                    out.put(x, 80, z, (d & 1) == 0 ? Blocks.planks : Blocks.gravel, 0);
                    if (t == -14 || t == -9) out.put(x, 81, z, Blocks.rail, ns ? 0 : 1);
                } else {
                    boolean line = t == 0 || t == 16 || t == 8 && (d & 7) < 4;
                    out.put(x, 80, z, line ? Blocks.quartz_block : Blocks.stone, 0);
                }
            }
            if (ramp && offset < -7) {
                int y = min(108, 80 + (d - 2200) / 3);
                clear(out, base, y + 1);
                for (int h = min(ground, y); h <= y; h++) out.put(x, h, z, Blocks.stonebrick, 0);
                if (t == 20 || t == 34) out.put(x, y + 1, z, Blocks.iron_bars, 0);
                else if ((d - 2200) % 3 == 2 && y < 108) {
                    int facing = ns ? (z > 0 ? 2 : 3) : (x > 0 ? 0 : 1);
                    out.put(x, y + 1, z, Blocks.stone_brick_stairs, facing);
                }
            }
            if (abs(offset) <= 7 || lookout) {
                clear(out, base, 109);
                if (lookout) {
                    out.put(x, 107, z, Blocks.iron_block, 0);
                    out.put(x, 108, z, Blocks.stonebrick, 0);
                    if (offset < -18.5 || abs(t) == 15) out.put(x, 109, z, Blocks.iron_bars, 0);
                } else {
                    boolean stripe = abs(offset) <= .6 && ((x + z) & 8) == 0 || abs(offset) >= 5;
                    out.put(x, 108, z, stripe ? Blocks.quartz_block : Blocks.stone, 0);
                    if (offset < -5.5 && !ramp) out.put(x, 109, z, Blocks.iron_bars, 0);
                }
            }
        }
    }

    private static void clear(Stamper out, int base, int y) {
        Arrays.fill(out.blocks, base + y, base + 256, null);
        Arrays.fill(out.metadata, base + y, base + 256, (byte) 0);
    }

    private static void station(Stamper out, int x, int z, int u, int v, int base) {
        clear(out, base, 187);
        out.put(x, 186, z, Blocks.stonebrick, 0);
        int r = max(abs(u), abs(v));
        if (r == 15 && abs(u) > 2) out.put(x, 187, z, Blocks.iron_bars, 0);
        if (r <= 8) {
            for (int h = 1; h <= 6; h++) {
                if (h == 6 || r == 8 && !(abs(u) < 2 && h < 4)) {
                    if (h == 4 && abs(u + v) % 5 != 0) out.put(x, 186 + h, z, Blocks.stained_glass, 7);
                    else out.put(x, 186 + h, z, Blocks.quartz_block, 0);
                }
            }
        }
        if (r <= 1) for (int y = 193; y <= 199; y++) out.put(x, y, z, Blocks.iron_block, 0);
        int rr = u * u + v * v;
        if (rr <= 64 && !(u > 4 && v < -2)) {
            out.put(x, 199 + rr / 16, z, rr >= 49 ? Blocks.iron_bars : Blocks.quartz_block, 0);
        }
        if (u == 0 && v == 0) for (int y = 200; y <= 206; y++) out.put(x, y, z, Blocks.iron_bars, 0);
        if (abs(u - 11) + abs(v - 11) <= 1) {
            for (int h = 1; h <= 30; h++) {
                if (u == 11 && v == 11 || h % 6 == 0)
                    out.put(x, 186 + h, z, Blocks.stained_hardened_clay, h % 12 < 6 ? 14 : 0);
            }
            if (u == 11 && v == 11) out.put(x, 217, z, Blocks.glowstone, 0);
        }
    }
}
