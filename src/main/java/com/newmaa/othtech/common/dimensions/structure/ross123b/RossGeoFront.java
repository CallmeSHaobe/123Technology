package com.newmaa.othtech.common.dimensions.structure.ross123b;

import java.util.Arrays;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;

import com.newmaa.othtech.common.dimensions.structure.ross123b.RossCity.Stamper;
import com.newmaa.othtech.common.dimensions.structure.ross123b.RossTerrain.Column;

/** Column-local details for the two faces of the same city deck. No neighbouring chunk reads. */
public final class RossGeoFront {

    private RossGeoFront() {}

    /** Standalone vault. Legacy city lots and machine placement remain exclusive to the combined layout. */
    public static void stamp(Block[] blocks, byte[] metadata, int chunkX, int chunkZ, long seed) {
        Arrays.fill(blocks, Blocks.stone);
        Stamper out = new Stamper(blocks, metadata, chunkX, chunkZ, seed);
        TokyoLift lift = TokyoLift.at(seed, chunkX << 4, chunkZ << 4);
        boolean reserved = TokyoLift.blocksFrame(seed, chunkX, chunkZ);
        for (int i = 0; i < 256; i++) {
            int x = (chunkX << 4) + (i >> 4);
            int z = (chunkZ << 4) + (i & 15);
            int base = i << 8;
            blocks[base] = blocks[base + 1] = blocks[base + 255] = Blocks.bedrock;
            Column c = RossTerrain.geoFront(seed, x, z);
            if (c.floor == c.surface) continue;
            Arrays.fill(blocks, base + c.floor + 1, base + c.roof, null);
            if (c.floor < c.waterLevel) {
                Arrays.fill(blocks, base + c.floor + 1, base + c.waterLevel + 1, Blocks.water);
            }
            // The northern crossing is stamped after us. Its complete cross-section belongs to that route.
            if (Math.abs(x) <= 18 && z < -RossTerrain.NEW_HQ_HALF) continue;
            int u = Math.floorMod(x, 32), v = Math.floorMod(z, 32);
            if (u == 0 || v == 0) {
                boolean strip = u == 0 && v >= 9 && v <= 22 || v == 0 && u >= 9 && u <= 22;
                blocks[base + c.roof] = strip ? Blocks.glowstone : Blocks.stonebrick;
            }
            int radius = Math.max(Math.abs(x), Math.abs(z));
            if (radius <= RossTerrain.NEW_HQ_HALF + 48) {
                if (radius >= RossTerrain.NEW_HQ_HALF) plaza(out, c.floor, x, z, radius);
            } else {
                landscape(out, c, x, z);
                if (!reserved) suspendedCity(out, c, x, z);
                // Mark the recessed socket only. The future building occupies [bottom, top].
                if (lift != null && lift.radius(x, z) == TokyoLift.HALF) {
                    int along = Math.min(Math.abs(x - lift.x), Math.abs(z - lift.z));
                    blocks[base + c.roof] = along <= 2 || along == TokyoLift.HALF ? Blocks.glowstone
                        : Blocks.iron_block;
                }
            }
        }
        forest(out, chunkX << 4, chunkZ << 4);
        NervHeadquarters.stampGeoFront(blocks, metadata, chunkX, chunkZ);
    }

    private static void landscape(Stamper out, Column c, int x, int z) {
        int y = c.floor;
        int tank = RossTerrain.cisternRadius(x, z);
        if (tank <= 92) {
            cistern(out, x, z, tank);
            return;
        }
        if (tank < 112 && Math.abs(x - z) <= 5 && x < RossTerrain.CISTERN && z < RossTerrain.CISTERN) {
            boolean edge = Math.abs(x - z) == 5;
            out.put(x, y, z, edge ? (x + z) % 8 == 1 ? Blocks.glowstone : Blocks.quartz_block : Blocks.stonebrick, 0);
            return;
        }
        long hash = RossTerrain.mix(out.seed, x, z, 1760);
        if (y <= c.waterLevel + 1) {
            boolean shallows = y >= c.waterLevel - 1;
            out.put(x, y, z, shallows && (hash & 7) < 6 ? Blocks.sand : Blocks.gravel, 0);
            if (y < c.waterLevel && (hash & 511) == 0) out.put(x, y, z, Blocks.glowstone, 0);
        } else {
            out.put(x, y - 2, z, Blocks.dirt, 0);
            out.put(x, y - 1, z, Blocks.dirt, 0);
            out.put(x, y, z, Blocks.grass, 0);
            // Recessed garden lighting. Do not depend on daylight for the persistent tree canopies.
            if ((x & 15) == 5 && (z & 15) == 5 && c.roof > y + 3) {
                out.put(x, y + 1, z, Blocks.glowstone, 0);
                out.put(x, y + 2, z, Blocks.stone_slab, 0);
            }
        }
        if (x >= -432 && x < -240 && Math.abs(z) <= (x <= -403 ? 16 : 4)) {
            int deck = RossTerrain.jettyY(x);
            boolean border = Math.abs(z) == (x <= -403 ? 16 : 4) || x == -432 || x == -403 && Math.abs(z) > 4;
            boolean post = border && x % 12 == 0 && z % 4 == 0;
            for (int h = deck + 1; h <= Math.max(deck + 2, y + 2); h++) out.clear(x, h, z);
            if (x % 12 == 0 && z % 4 == 0) {
                for (int h = y + 1; h < deck; h++) out.put(x, h, z, Blocks.log, 0);
            }
            out.put(x, deck, z, border ? Blocks.log : Blocks.planks, border ? 0 : 1);
            if (border) out.put(x, deck + 1, z, Blocks.fence, 0);
            if (post) {
                out.put(x, deck + 2, z, Blocks.glowstone, 0);
                out.put(x, deck + 3, z, Blocks.stone_slab, 0);
            }
        }
    }

    // A square, stepped inverse pyramid. Leave two bedrock courses plus solid backing below the sump.
    private static void cistern(Stamper out, int x, int z, int r) {
        int dx = Math.abs(x - RossTerrain.CISTERN), dz = Math.abs(z - RossTerrain.CISTERN);
        int along = Math.min(dx, dz), deck = RossTerrain.DECK;
        boolean axis = dx <= 2 || dz <= 2;
        if (r < RossTerrain.WATER_EDGE) {
            int bed = 4 + r / 6;
            boolean strip = r % 12 == 0 || dx == dz;
            out.put(x, bed, z, strip ? Blocks.glowstone : Blocks.quartz_block, 0);
            for (int h = bed + 1; h <= deck - 2; h++) out.put(x, h, z, Blocks.water, 0);
            out.clear(x, deck - 1, z);
            out.clear(x, deck, z);
            if (!axis && r > 9) return;
            if (r % 24 == 0 && along == 2 || r == 8 && along == 8) {
                for (int h = bed + 1; h < deck; h++) out.put(x, h, z, Blocks.iron_block, 0);
            }
            boolean rail = r > 9 && along == 2 || r == 9 && along > 2;
            out.put(x, deck, z, r <= 9 ? Blocks.quartz_block : Blocks.iron_block, 0);
            if (rail) out.put(x, deck + 1, z, r % 8 == 0 ? Blocks.glowstone : Blocks.iron_bars, 0);
            if (r <= 3) {
                out.put(x, deck + 1, z, Blocks.stonebrick, 0);
                out.put(x, deck + 2, z, r == 3 ? Blocks.stained_hardened_clay : Blocks.glowstone, r == 3 ? 14 : 0);
                out.put(x, deck + 3, z, Blocks.stained_glass, 9);
            }
            return;
        }
        if (r == RossTerrain.WATER_EDGE) {
            for (int h = deck - 4; h < deck; h++) out.put(x, h, z, Blocks.quartz_block, 0);
            if (!axis) out.put(x, deck + 1, z, Blocks.iron_bars, 0);
        }
        boolean rim = r == 80 || r == 92;
        out.put(
            x,
            deck,
            z,
            rim && along % 6 == 0 ? Blocks.glowstone : rim || r == 83 ? Blocks.quartz_block : Blocks.stonebrick,
            0);
        if (r == 89 && along % 24 == 0 && along >= 24) {
            for (int h = 1; h <= 6; h++) out.put(x, deck + h, z, Blocks.quartz_block, 2);
            out.put(x, deck + 7, z, Blocks.glowstone, 0);
            out.put(x, deck + 8, z, Blocks.iron_block, 0);
        }
    }

    // Reconstruct every intersecting crown from its world-space cell, including across chunk seams.
    private static void forest(Stamper out, int baseX, int baseZ) {
        for (int cx = Math.floorDiv(baseX, 12); cx <= Math.floorDiv(baseX + 15, 12); cx++) {
            for (int cz = Math.floorDiv(baseZ, 12); cz <= Math.floorDiv(baseZ + 15, 12); cz++) {
                long hash = RossTerrain.mix(out.seed, cx, cz, 1761);
                int x = cx * 12 + 4 + (int) (hash & 3);
                int z = cz * 12 + 4 + (int) (hash >> 2 & 3);
                if (Math.hypot(x, z) >= 2010 || Math.max(Math.abs(x), Math.abs(z)) < 249
                    || z < 0 && Math.abs(x) <= 24
                    || RossTerrain.cisternRadius(x, z) <= 116
                    || x >= -438 && x < -240 && Math.abs(z) <= 22) continue;
                double density = RossTerrain.woodland(out.seed, x, z);
                if ((hash >>> 8 & 255) >= Math.max(0, (density - 0.27) * 530)) continue;
                Column root = RossTerrain.geoFront(out.seed, x, z);
                int ground = root.floor;
                if (ground <= root.waterLevel + 1 || root.roof < ground + 17) continue;
                boolean birch = (hash & 48) == 0;
                int species = birch ? 2 : 0;
                int height = (birch ? 8 : 6) + (int) (hash >> 18 & 3);
                int top = ground + height;
                out.put(x, ground, z, Blocks.dirt, 0);
                for (int h = ground + 1; h <= top; h++) out.put(x, h, z, Blocks.log, species);
                for (int h = -3; h <= 2; h++) {
                    int width = (birch ? 3 : 4) - Math.max(0, Math.abs(h + 1) - 1);
                    for (int dx = -width; dx <= width; dx++) {
                        for (int dz = -width; dz <= width; dz++) {
                            int distance = dx * dx + dz * dz;
                            if (distance == 0 && h <= 0 || distance > width * width + 1) continue;
                            if (distance >= width * width - 1 && (RossTerrain.mix(hash, dx, dz, h) & 3) == 0) continue;
                            out.put(x + dx, top + h, z + dz, Blocks.leaves, species | 4);
                        }
                    }
                }
            }
        }
    }

    private static void plaza(Stamper out, int y, int x, int z, int radius) {
        int lane = radius - RossTerrain.NEW_HQ_HALF;
        int along = Math.min(Math.abs(x), Math.abs(z));
        int joint = Math.min(along % 24, 24 - along % 24);
        boolean road = lane >= 21 && lane <= 35;
        boolean border = lane == 20 || lane == 36 || lane == 4;
        boolean light = border && along % 6 == 0 || lane % 12 == 0 && along % 12 == 0;
        boolean dash = lane == 28 && along % 8 < 4;
        Block surface = light ? Blocks.glowstone
            : dash ? Blocks.quartz_block
                : road ? Blocks.stone
                    : border || lane % 8 == 0 || along % 8 == 0 ? Blocks.stonebrick : Blocks.quartz_block;
        out.put(x, y, z, surface, 0);
        if (along < 20 || along > 192 || joint > 2) return;
        int delta = Math.abs(lane - 12);
        if (delta > 1) return;
        if (joint <= 1) out.put(x, y + 1, z, Blocks.stonebrick, 0);
        if (joint == 0 && delta == 0) {
            for (int h = 2; h <= 10; h++) out.put(x, y + h, z, Blocks.quartz_block, 2);
            out.put(x, y + 4, z, Blocks.stained_hardened_clay, 14);
        }
        if (delta == 0) {
            out.put(x, y + 10, z, Blocks.glowstone, 0);
            out.put(x, y + 11, z, Blocks.iron_block, 0);
        }
    }

    // A whole building shares its cap elevation, while each shaft reaches its own local roof column.
    private static void suspendedCity(Stamper out, Column c, int x, int z) {
        int dx = Math.floorMod(x, 48) - 24, dz = Math.floorMod(z, 48) - 24;
        int edge = Math.max(Math.abs(dx), Math.abs(dz));
        if (edge > 12) return;
        int cx = x - dx, cz = z - dz;
        if (Math.max(Math.abs(cx), Math.abs(cz)) < 264 || (cz < 0 && Math.abs(cx) < 48)) return;
        if (cx * cx + cz * cz > 1540 * 1540) return;
        int type = (int) (RossTerrain.mix(out.seed, cx, cz, 1751) & 15);
        if (type < 4) return;
        int roof = RossTerrain.geoFront(out.seed, cx, cz).roof;
        int bottom = Math.max(62, roof - 40 - (type - 4) * 8);
        int panel = Math.abs(dx) + Math.abs(dz);
        if (edge <= 9) {
            tower(out, x, z, bottom, c.roof - 1, edge, panel, bottom, type);
            if (edge == 9 && panel == 18) {
                out.put(x, bottom - 1, z, Blocks.glowstone, 0);
                out.put(x, bottom - 2, z, Blocks.stained_glass, 14);
            }
        }
        // Cantilevered docking frame, with a pair of continuous light strips around the socket.
        int lip = roof - 12;
        for (int y = lip; y < c.roof; y++) {
            if (edge >= 9) out.put(x, y, z, edge == 12 ? Blocks.stonebrick : Blocks.quartz_block, 0);
        }
        if (edge == 10 && panel % 6 != 0) out.put(x, lip, z, Blocks.glowstone, 0);
    }

    // Legacy 12322 only: paired surface towers and the old overland approach.
    static void decorate(Stamper out, Column c, int x, int z) {
        boolean vault = c.roof < c.surface;
        int ax = Math.abs(x);
        int az = Math.abs(z);
        if (z < -RossTerrain.HQ_HALF && z >= -704 && ax <= 12) {
            approach(out, c, x, z);
            return;
        } else if (Math.max(ax, az) > 144 && c.floor > RossTerrain.LAKE_LEVEL
            && c.floor <= 24
            && (vault ? c.roof - c.floor > 24 : c.surface == c.floor)) {
                grove(out, c.floor, x, z);
            }
        if (!vault) return;
        // Dark armoured ribs, with paired recessed light strips between the lift sockets.
        int u = Math.floorMod(x, 32), v = Math.floorMod(z, 32);
        if (u < 2 || v < 2) {
            boolean lamp = (u == 0 && v >= 9 && v <= 22) || (v == 0 && u >= 9 && u <= 22);
            out.put(x, c.roof, z, lamp ? Blocks.glowstone : Blocks.stonebrick, 0);
        }
        if (c.roof - c.floor < 90 || (z < 0 && x >= -96 && x < 96)) return;
        if (x * x + z * z < 495 * 495 && (u < 5 || v < 5 || u >= 28 || v >= 28)) {
            // Grid marks the edges of the retractable city above the ceiling ribs.
            boolean line = (u == 0 && v % 8 < 4) || (v == 0 && u % 8 < 4);
            boolean walk = Math.min(u, v) == 4 || Math.max(u, v) == 28;
            out.put(x, c.surface, z, line ? Blocks.quartz_block : walk ? Blocks.stonebrick : Blocks.stone, 0);
        }
        int cx = x - u + 16;
        int cz = z - v + 16;
        int distance2 = cx * cx + cz * cz;
        if (distance2 > 420 * 420 || Math.max(Math.abs(cx), Math.abs(cz)) < 144) return;
        int type = (int) (RossTerrain.mix(out.seed, cx, cz, 1724) & 15);
        if (type < 6) return;
        // Entire lots must be on the intact deck. Exclude a conservative margin around each sky opening.
        if (RossTerrain.breach(cx, cz, 1.16, 17)) return;
        int dx = Math.abs(u - 16), dz = Math.abs(v - 16);
        int edge = Math.max(dx, dz);
        if (edge > 11) return;
        int suspended = 24 + (type - 6) * 4;
        int exposed = 60 - suspended;
        int bottom = 160 - suspended;
        int top = 191 + exposed;
        // A 23-wide collar and a narrower tower. Both halves use one datum, not the local slope.
        if (edge >= 10) {
            out.put(x, c.surface, z, Blocks.quartz_block, edge == 11 && dx == dz ? 1 : 0);
            out.put(x, c.roof, z, Blocks.quartz_block, 0);
            return;
        }
        tower(out, x, z, bottom, c.roof - 1, edge, dx + dz, bottom, type);
        tower(out, x, z, c.surface + 1, top, edge, dx + dz, top, type);
    }

    private static void tower(Stamper out, int x, int z, int from, int to, int edge, int panel, int cap, int type) {
        // Match the upper and lower sections of each retractable tower.
        int glass = type % 3 == 0 ? 9 : type % 3 == 1 ? 3 : 7;
        int bay = panel - 9;
        boolean pier = edge == 9 && (bay == 9 || bay % (3 + type % 3) == 0);
        for (int y = from; y <= to; y++) {
            int course = Math.abs(y - cap);
            if (course == 0 || course % 5 == 0) {
                boolean light = course == 0 && edge == 7 && panel % 4 != 0;
                out.put(x, y, z, light ? Blocks.glowstone : Blocks.quartz_block, pier ? 1 : 0);
            } else if (edge == 9) {
                if (pier) out.put(x, y, z, Blocks.quartz_block, 2);
                else if (course % 5 == 1 && type % 2 == 0) out.put(x, y, z, Blocks.quartz_block, 0);
                else out.put(x, y, z, Blocks.stained_glass, glass);
            }
        }
    }

    private static void approach(Stamper out, Column c, int x, int z) {
        int edge = Math.abs(x);
        int y = RossTerrain.roadHeight(z);
        int front = RossTerrain.GARAGE_Z;
        if (z < front) {
            boolean stripe = edge == 7 || edge < 7 && z == front - 5;
            out.put(x, y, z, stripe ? Blocks.quartz_block : Blocks.stone, 0);
            if (x == 9 && z == front - 1) out.put(x, y + 1, z, Blocks.stone_pressure_plate, 0);
            return;
        }
        boolean tunnel = z <= RossTerrain.TUNNEL_END;
        if (tunnel) {
            // Constant headroom below the intact city; the short surface hood steps down into the deck.
            int roof = y + 10;
            for (int h = y + 1; h < roof; h++) {
                if (edge >= 11) {
                    boolean lamp = edge == 11 && h == y + 5 && z % 8 == 0;
                    out.put(x, h, z, lamp ? Blocks.glowstone : z < -625 ? Blocks.quartz_block : Blocks.stonebrick, 0);
                } else out.clear(x, h, z);
            }
            boolean light = edge == 5 && z % 8 != 0;
            out.put(x, roof, z, light ? Blocks.glowstone : Blocks.iron_block, 0);
            out.put(x, roof + 1, z, Blocks.stonebrick, 0);
        }
        if (!tunnel || y < c.roof && c.floor < y) {
            // Thin deck with transverse beams and paired piers. Keep the cavern open underneath.
            int span = Math.floorMod(z - RossTerrain.TUNNEL_END, 32);
            int joint = Math.min(span, 32 - span);
            int depth = Math.max(2, 6 - joint);
            int bottom = joint <= 1 && edge >= 7 && edge <= 9 ? c.floor : Math.max(c.floor, y - depth);
            for (int h = bottom; h < y; h++) out.put(x, h, z, Blocks.stonebrick, 0);
            if (!tunnel && edge == 12) {
                out.put(x, y + 1, z, Blocks.stonebrick, 0);
                out.put(x, y + 2, z, Blocks.iron_bars, 0);
                if (z % 16 == 0) {
                    for (int h = 3; h <= 5; h++) out.put(x, y + h, z, Blocks.iron_bars, 0);
                    out.put(x, y + 6, z, Blocks.glowstone, 0);
                }
            }
        }
        out.put(x, y, z, edge >= 11 ? Blocks.stonebrick : edge == 7 ? Blocks.quartz_block : Blocks.stone, 0);
        if (edge <= 10 && RossTerrain.roadHeight(z - 1) > y) out.put(x, y + 1, z, Blocks.stone_brick_stairs, 3);
        if (z == front) garageFront(out, x, y, z);
        if (x == 9 && z == front + 1) out.put(x, y + 1, z, Blocks.stone_pressure_plate, 0);
    }

    // Static roller shutter. A separate pedestrian door opens from either side without a tile entity.
    private static void garageFront(Stamper out, int x, int y, int z) {
        int edge = Math.abs(x);
        for (int h = 1; h <= 10; h++) {
            if (edge <= 6 && h <= 7) {
                out.put(x, y + h, z, h % 2 == 0 ? Blocks.iron_block : Blocks.stained_hardened_clay, h % 2 == 0 ? 0 : 7);
            } else if (edge == 7 || edge <= 6 && h == 8) {
                out.put(x, y + h, z, Blocks.stained_hardened_clay, (x + h & 2) == 0 ? 4 : 15);
            } else if (x == 9 && h <= 2) {
                out.put(x, y + h, z, Blocks.iron_door, h == 1 ? 1 : 8);
            } else if (x == 9 && h == 3 || edge <= 5 && h == 9) {
                out.put(x, y + h, z, Blocks.glowstone, 0);
            } else out.put(x, y + h, z, Blocks.quartz_block, 0);
        }
    }

    private static void grove(Stamper out, int ground, int x, int z) {
        // One charred trunk per selected 8x8 plot; keep the crown and branches inside it.
        long hash = RossTerrain.mix(out.seed, x >> 3, z >> 3, 1726);
        if ((hash & 7) > 2) return;
        int dx = (x & 7) - 3 - (int) (hash >> 4 & 1);
        int dz = (z & 7) - 3 - (int) (hash >> 5 & 1);
        if (Math.abs(dx) + Math.abs(dz) > 3 || dx * dz != 0) return;
        int height = 6 + (int) (hash >> 6 & 7);
        if (dx == 0 && dz == 0) {
            for (int y = 1; y <= height; y++) out.put(x, ground + y, z, Blocks.log, 1);
        } else {
            int dir = dx < 0 ? 0 : dx > 0 ? 1 : dz < 0 ? 2 : 3;
            int length = (int) (hash >> (10 + dir * 2) & 3);
            if (Math.abs(dx + dz) > length) return;
            int base = RossTerrain.sample(out.seed, RossTerrain.SEA_LEVEL, x - dx, z - dz).floor;
            if (base <= RossTerrain.LAKE_LEVEL || base > 24) return;
            out.put(x, base + height - 4 + dir, z, Blocks.log, dx == 0 ? 9 : 5);
        }
    }
}
