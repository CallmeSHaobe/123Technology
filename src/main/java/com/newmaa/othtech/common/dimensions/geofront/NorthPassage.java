package com.newmaa.othtech.common.dimensions.geofront;

import java.util.Arrays;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;

/** Paired north tunnels. The corridor is written last, and only into the current chunk. */
public final class NorthPassage {

    private static final int FRONT = -724;
    private static final int MOUTH = -1432;

    private NorthPassage() {}

    public static int road(boolean lower, int z) {
        if (!lower) return 31 + Math.min(49, Math.max(0, -z - 560) / 3);
        return 16 + Math.min(191, Math.max(0, -z - 216) / 8);
    }

    private static Block paving(boolean lower, int x, int z) {
        int padX = lower ? NorthTransit.EXIT_X : 0, padZ = lower ? NorthTransit.EXIT_Z : NorthTransit.SAFE_Z;
        if (Math.abs(x - padX) <= 1 && Math.abs(z - padZ) <= 1) return Blocks.lapis_block;
        return Math.abs(x) == 7 || x == 0 && (z & 7) < 4 ? Blocks.quartz_block : Blocks.stone;
    }

    public static void stamp(Block[] blocks, byte[] meta, int cx, int cz, boolean lower) {
        int axis = lower ? 0 : NorthTransit.SURFACE_X;
        if (cx < (axis - 12 >> 4) || cx > (axis + 12 >> 4)) return;
        for (int i = 0; i < 256; i++) {
            int x = (cx << 4) + (i >> 4) - axis, z = (cz << 4) + (i & 15);
            int edge = Math.abs(x);
            if (edge > 12 || (lower ? z < -1840 || z > -193 : z < -736 || z > -465)) continue;
            int y = road(lower, z), base = (i << 8) + y;
            boolean apron = !lower && z < FRONT;
            boolean covered = lower ? z <= MOUTH : !apron;
            boolean cap = lower ? z == -1840 : z == -465;
            boolean step = road(lower, z - 1) > y;
            int end = !lower && z <= -660 ? (i + 1) << 8 : base + 15;
            Arrays.fill(blocks, base, end, null);
            Arrays.fill(meta, base, end, (byte) 0);
            blocks[base] = paving(lower, x, z);
            if (step && edge <= 10) {
                blocks[base + 1] = Blocks.stone_brick_stairs;
                meta[base + 1] = 3;
            }
            int joint = Math.abs(Math.floorMod(z - MOUTH + 24, 48) - 24);
            int depth = lower ? Math.max(2, 7 - joint) : 2;
            Arrays.fill(blocks, base - depth, base, Blocks.stonebrick);
            Arrays.fill(meta, base - depth, base, (byte) 0);
            if (lower && joint <= 1 && edge >= 7 && edge <= 9 || !lower && z <= -700) {
                // Descend through rock above the cavern as well: the first free span starts inside the hood.
                for (int h = y - depth - 1; h > 2; h--) {
                    int p = (i << 8) + h;
                    if (blocks[p] != null) {
                        if (!lower || h <= 26) break;
                        continue;
                    }
                    blocks[p] = Blocks.stonebrick;
                }
            }
            if (apron) {
                if (x == 9 && z == FRONT - 1) blocks[base + 1] = Blocks.stone_pressure_plate;
                continue;
            }
            if (covered) {
                boolean rib = (z & 15) <= 1 || z == MOUTH;
                if (edge >= 11 || cap) {
                    Arrays.fill(blocks, base + 1, base + 13, rib ? Blocks.stonebrick : Blocks.quartz_block);
                    blocks[base + 3] = rib ? Blocks.glowstone : Blocks.stained_hardened_clay;
                    meta[base + 3] = (byte) (rib ? 0 : 9);
                }
                blocks[base + 13] = edge == 5 && !rib ? Blocks.glowstone
                    : rib ? Blocks.iron_block : Blocks.quartz_block;
                blocks[base + 14] = Blocks.stonebrick;
                if (!lower && z == FRONT) facade(blocks, meta, base, x);
                if (!lower && z == FRONT + 1 && x == 9) blocks[base + 1] = Blocks.stone_pressure_plate;
            } else if (edge >= 11 && z < -238) {
                boolean post = edge == 12 && z % 16 == 0;
                blocks[base + 1] = edge == 11 && z % 4 == 0 ? Blocks.glowstone : Blocks.stonebrick;
                if (edge == 12) blocks[base + 2] = Blocks.iron_bars;
                if (post) {
                    Arrays.fill(blocks, base + 2, base + 8, Blocks.quartz_block);
                    blocks[base + 8] = Blocks.glowstone;
                    blocks[base + 9] = Blocks.iron_block;
                }
            }
        }
    }

    private static void facade(Block[] b, byte[] m, int base, int x) {
        int edge = Math.abs(x);
        for (int h = 1; h <= 12; h++) {
            int p = base + h;
            b[p] = Blocks.quartz_block;
            m[p] = 0;
            if (edge <= 6 && h <= 8) {
                b[p] = h % 2 == 0 ? Blocks.iron_block : Blocks.stained_hardened_clay;
                if (h % 2 != 0) m[p] = 7;
            } else if (edge == 7 || edge <= 6 && h == 9) {
                b[p] = Blocks.stained_hardened_clay;
                m[p] = (byte) (((x + h) & 2) == 0 ? 4 : 15);
            } else if (x == 9 && h <= 2) {
                b[p] = Blocks.iron_door;
                m[p] = (byte) (h == 1 ? 1 : 8);
            } else if (x == 9 && h == 3 || edge <= 5 && h == 11) b[p] = Blocks.glowstone;
        }
    }

    public static boolean insideTunnel(boolean lower, double x, double y, double z) {
        if (lower ? z < -1840 || z > MOUTH : z < FRONT + 1 || z >= -465) return false;
        if (!lower) x -= NorthTransit.SURFACE_X;
        int floor = road(lower, (int) Math.floor(z));
        return x >= -10 && x < 11 && y >= floor && y < floor + 13;
    }

    public static int curtainZ(boolean lower) {
        // Just beyond each trigger, never between an arrival point and its exit.
        return lower ? NorthTransit.UP + NorthTransit.OFFSET - 1 : NorthTransit.DOWN + 1;
    }

    public static float fog(boolean lower, double x, double y, double z) {
        double local = lower ? NorthTransit.mapZ(z, true) : z;
        if (!lower) x -= NorthTransit.SURFACE_X;
        int feet = NorthTransit.feet(lower);
        if (x < -10 || x >= 11 || y < feet || y >= feet + NorthTransit.CLEARANCE) return 0;
        double distance = Math.min(Math.abs(local - NorthTransit.DOWN), Math.abs(local - NorthTransit.UP));
        double t = Math.min(1, Math.max(0, (11 - distance) / 8));
        return (float) (t * t * (3 - 2 * t));
    }
}
