package com.newmaa.othtech.common.dimensions.structure.ross123b;

import static java.lang.Math.abs;
import static java.lang.Math.max;
import static java.lang.Math.min;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;

import com.newmaa.othtech.common.dimensions.structure.ross123b.RossCity.City;
import com.newmaa.othtech.common.dimensions.structure.ross123b.RossCity.Stamper;
import com.newmaa.othtech.common.dimensions.structure.ross123b.RossCity.Terrain;

/** Surface beyond the caldera. Each 128-block landscape cell belongs to exactly one 512-block city cell. */
final class RossOutskirts {

    private RossOutskirts() {}

    private static int roll(long seed, int x, int z, int salt) {
        return (int) (RossTerrain.mix(seed, x, z, salt) & 0x7fffffff);
    }

    private static int ground(long seed, int x, int z) {
        return RossTerrain.terrainHeight(seed, RossTerrain.SURFACE_SEA, x, z);
    }

    static void stamp(Stamper out, Terrain terrain, City city) {
        int sx = (out.chunkX >> 3) * 128, sz = (out.chunkZ >> 3) * 128;
        if (city != null && RossTerrain.chunkRadius(city.centerChunkX, city.centerChunkZ)
            > 2760 + Math.sqrt(2) * (city.radius * 16 + 8)) {
            int cx = city.centerChunkX * 16 + 8, cz = city.centerChunkZ * 16 + 8;
            if (city.contains(out.chunkX, out.chunkZ)) {
                town(out, terrain, city, cx, cz);
                return;
            }
            // Reserve whole intersecting cells, not just the chunks occupied by streets.
            if (max(abs(sx + 64 - cx), abs(sz + 64 - cz)) <= city.radius * 16 + 72) return;
        }
        int cx = sx + 45 + roll(out.seed, sx, sz, 2010) % 38;
        int cz = sz + 45 + roll(out.seed, sx, sz, 2011) % 38;
        if (Math.hypot(cx, cz) < 2840) return;
        int y = ground(out.seed, cx, cz);
        int pick = roll(out.seed, sx, sz, 2012) % 100;
        boolean turn = (roll(out.seed, sx, sz, 2013) & 1) != 0;
        if (pick < 6 && y >= 51 && y <= 108) {
            RossCity.Cross cross = new RossCity.Cross(cx, cz, y, 105 + pick * 7, turn, pick % 2 == 0 ? 1 : -1, 1);
            if (cross.intersects(out.chunkX * 16, out.chunkZ * 16)) cross.stamp(out);
        } else if (y >= 60 && y <= 79 && pick < 21) {
            ribs(out, cx, cz, y, turn);
        } else if (y >= 67 && y <= 84 && pick < 33) {
            memorial(out, cx, cz, turn);
        } else if (y >= 67 && RossTerrain.woodland(out.seed, cx, cz) > 0.43) {
            grove(out, sx, sz, cx, cz, turn);
        }
    }

    // Every rib follows the same arc from the submerged backbone. Clip the tips, not individual blocks.
    private static void ribs(Stamper out, int cx, int cz, int base, boolean turn) {
        for (int i = 0; i < 256; i++) {
            int x = out.chunkX * 16 + i / 16, z = out.chunkZ * 16 + i % 16;
            int u = turn ? z - cz : x - cx, v = turn ? x - cx : z - cz;
            if (abs(u) > 36 || abs(v) > 23) continue;
            int side = v - (u * u / 150 - 3);
            int reach = abs(side);
            int floor = ground(out.seed, x, z);
            int crest = base + 4 - abs(u) / 12;
            if (reach <= (u > 19 ? 1 : 2)) {
                if (Math.floorMod(u, 7) <= 2 && reach <= 1) crest += 2;
                for (int h = floor; h <= crest; h++) out.put(x, h, z, Blocks.quartz_block, 0);
            }
            int swept = u + reach / 4;
            if (swept < -28 || swept > 23 || Math.floorMod(swept, 7) >= 3) continue;
            int pair = Math.floorDiv(swept, 7);
            int width = 16 - (pair + 1) * (pair + 1) / 2;
            int tip = width + 5 - Math.floorMod(pair * 5 + (side < 0 ? 3 : 0), 8);
            for (int rise = 0; rise <= tip; rise++) {
                int arc = 2 + 4 * rise * (width - 2) * (width + 6 - rise) / ((width + 6) * (width + 6));
                if (abs(reach - arc) > (rise < tip - 2 ? 2 : 1)) continue;
                int low = rise == 0 ? floor : max(floor, base + rise - 1);
                for (int h = low; h <= base + rise; h++) out.put(x, h, z, Blocks.quartz_block, 0);
            }
        }
    }

    private static void memorial(Stamper out, int cx, int cz, boolean turn) {
        for (int row = -2; row <= 2; row++) {
            for (int col = -4; col <= 4; col++) {
                if (col == 0 && row != -2) continue;
                int x = cx + (turn ? row * 6 : col * 5), z = cz + (turn ? col * 5 : row * 6);
                if (x >> 4 != out.chunkX || z >> 4 != out.chunkZ) continue;
                int y = ground(out.seed, x, z);
                if (y < 66 || out.blocks[((x & 15) * 16 + (z & 15)) * 256 + y] == null) continue;
                int height = col == 0 ? 9 : 2 + roll(out.seed, x, z, 2020) % 2;
                out.put(x, y, z, Blocks.stonebrick, 0);
                for (int h = 1; h <= height; h++) out.put(x, y + h, z, Blocks.stonebrick, 2);
                out.put(x, y + height + 1, z, Blocks.stone_slab, 0);
            }
        }
    }

    private static void grove(Stamper out, int sx, int sz, int cx, int cz, boolean turn) {
        for (int a = sx + 4; a < sx + 124; a += 10) {
            for (int b = sz + 4; b < sz + 124; b += 10) {
                if (abs(a - out.chunkX * 16 - 8) > 17 || abs(b - out.chunkZ * 16 - 8) > 17) continue;
                int hash = roll(out.seed, a, b, 2030);
                int x = a + hash % 5, z = b + (hash / 5) % 5;
                int u = turn ? x - cx : z - cz, v = turn ? z - cz : x - cx;
                double density = RossTerrain.octave(out.seed, x, z, 23, 2031);
                if (u * u + 2 * v * v > 740 + 1450 * density || RossTerrain.woodland(out.seed, x, z) < 0.46) continue;
                int y = ground(out.seed, x, z);
                if (y < 68 || y > 180) continue;
                int height = 5 + hash / 25 % 9;
                if (x >> 4 == out.chunkX && z >> 4 == out.chunkZ) {
                    int root = y;
                    int base = ((x & 15) * 16 + (z & 15)) << 8;
                    while (root > 2 && out.blocks[base + root] == null) root--;
                    for (int h = root; h <= y + height; h++) out.put(x, h, z, Blocks.log, 13);
                }
                for (int arm = 0; arm < height / 4; arm++) {
                    int dir = (hash / 227 + arm * 3) & 3;
                    int dx = dir == 0 ? 1 : dir == 2 ? -1 : 0, dz = dir == 1 ? 1 : dir == 3 ? -1 : 0;
                    int h = y + height - 2 - arm * 2;
                    for (int j = 1; j <= 2 + (hash >> arm & 1); j++) {
                        out.put(x + j * dx, h, z + j * dz, Blocks.log, 13);
                        out.put(x + j * dx, ++h, z + j * dz, Blocks.log, 13);
                    }
                }
            }
        }
    }

    // A closed ring with a market street through its middle. The innermost two northern lots
    // form one clock square. Rotate whole towns, including doors, stairs and the damage front.
    private static void town(Stamper out, Terrain terrain, City city, int cx, int cz) {
        boolean turn = (roll(out.seed, cx, cz, 2040) & 1) != 0;
        int half = (city.radius * 16 - 6) / 36 * 36;
        int grade = max(61, city.grade);
        for (int i = 0; i < 256; i++) {
            int x = out.chunkX * 16 + i / 16, z = out.chunkZ * 16 + i % 16;
            int u = turn ? z - cz : x - cx, v = turn ? x - cx : z - cz;
            int a = abs(u), b = abs(v);
            if (a > half + 6 || b > 76) continue;
            int ring = abs(max(max(a - half, b - 48), a + b - half - 38));
            int road = min(ring, a <= half ? b : 100);
            boolean square = v < 0 && b < 43 && a < 33;
            int lot = Math.floorDiv(u, 36) * 36 + 18;
            int row = (v < 0 ? -1 : 1) * (b < 48 ? 24 : 66);
            int hash = roll(out.seed, cx + lot, cz + row, 2041);
            int dx = u - lot, dz = (b < 48 ? 24 : 66) - b;
            int length = abs(lot) == half - 18 ? 10 : 11 + hash % 4;
            boolean building = !square && abs(lot) < half
                && abs(dx) <= length
                && abs(dz) <= 7
                && (b < 48 || hash % 5 < 2);
            boolean path = abs(lot) < half && abs(dx) <= 2 && (b < 25 || b >= 48 && b < 67 && hash % 5 < 2);
            boolean pier = grade < terrain.seaLevel && a <= 2 && v >= -18 && v <= 47;
            if (road > 6 && !square && !building && !path && !pier) continue;
            int y = ground(out.seed, x, z);
            int base = min(y, grade);
            while (base > 2 && out.blocks[(i << 8) + base] == null) base--;
            for (int h = base; h < grade; h++) out.put(x, h, z, Blocks.stonebrick, 0);
            for (int h = grade + 1; h <= max(y, terrain.seaLevel); h++) {
                if (h <= terrain.seaLevel) out.put(x, h, z, terrain.water, terrain.waterMeta);
                else out.clear(x, h, z);
            }
            if (road <= 6) {
                boolean line = road == 4 || road == 0 && (a + b) % 10 < 5;
                Block paving = road >= 5 ? Blocks.stonebrick : line ? Blocks.quartz_block : Blocks.stone;
                out.put(x, grade, z, paving, 0);
                if (b == 6 && a % 36 == 6 && a < half - 10) {
                    for (int h = 1; h <= 5; h++) out.put(x, grade + h, z, Blocks.iron_bars, 0);
                    out.put(x, grade + 6, z, Blocks.glowstone, 0);
                }
            } else {
                out.put(x, grade, z, Blocks.stonebrick, 0);
                if (square) {
                    if (grade < terrain.seaLevel) lighthouse(out, x, grade, z, u, v + 25);
                    else clock(out, x, grade, z, u, v + 25);
                }
                if (building) {
                    if (b >= 48) warehouse(out, x, grade, z, dx, dz, length, hash);
                    else apartment(out, x, grade, z, dx, dz, length, hash, turn);
                }
            }
            if (pier) {
                int deck = terrain.seaLevel + 1;
                out.put(x, deck, z, Blocks.planks, 1);
                out.clear(x, deck + 1, z);
                out.clear(x, deck + 2, z);
                if (a == 2 && v % 7 == 0) {
                    for (int h = grade + 1; h <= deck + 1; h++) out.put(x, h, z, Blocks.log, 13);
                }
            }
        }
    }

    private static void clock(Stamper out, int x, int y, int z, int u, int v) {
        int r = max(abs(u), abs(v));
        if (r > 13) return;
        if (r == 13) out.put(x, y, z, Blocks.quartz_block, 0);
        for (int h = 1; h <= 45; h++) {
            int width = h <= 2 ? 9 - h : h <= 7 ? 7 : h <= 26 ? 4 : h <= 37 ? 5 : max(0, 43 - h);
            if (r > width) continue;
            int face = min(abs(u), abs(v));
            if (h <= 7 && h > 2 && face <= 1) continue;
            Block material = Blocks.stonebrick;
            int meta = 0;
            if (h >= 38 || h == 26 || h == 37) {
                material = Blocks.stained_hardened_clay;
                meta = 9;
            } else if (h >= 28 && h <= 36 && face * face + (h - 32) * (h - 32) <= 16) {
                int offset = abs(u) > abs(v) ? -v * Integer.signum(u) : u * Integer.signum(v);
                boolean hand = face == 0 && h >= 32 || offset == h - 32 && face <= 2;
                material = hand ? Blocks.stone : Blocks.quartz_block;
            } else if (h >= 10 && h <= 23 && face <= 1) {
                material = Blocks.stained_glass;
                meta = 7;
            } else if (h == 8 || h == 25 || h == 27 || r == face) material = Blocks.quartz_block;
            out.put(x, y + h, z, material, meta);
        }
    }

    private static void lighthouse(Stamper out, int x, int y, int z, int u, int v) {
        double r = Math.hypot(u, v);
        if (r > 8) return;
        for (int h = 1; h <= 52; h++) {
            if (h <= RossTerrain.SURFACE_SEA + 2 - y && r <= 8 || h == 39 && r <= 6 || h == 40 && r <= 5) {
                out.put(x, y + h, z, Blocks.stonebrick, 0);
            } else if (h <= 38 && r <= 6 - h / 12) {
                boolean stripe = h >= 15 && h <= 20 || h >= 31;
                out.put(x, y + h, z, stripe ? Blocks.stained_hardened_clay : Blocks.quartz_block, stripe ? 14 : 0);
            } else if (h == 40 && r > 5 && r <= 6 || h > 49 && r == 0) {
                out.put(x, y + h, z, Blocks.iron_bars, 0);
            } else if (h >= 41 && h <= 45 && r <= 3.5) {
                out.put(x, y + h, z, r < 2 ? Blocks.glowstone : Blocks.stained_glass, 0);
            } else if (h >= 46 && r <= 50 - h) {
                out.put(x, y + h, z, Blocks.stained_hardened_clay, 7);
            }
        }
    }

    private static void warehouse(Stamper out, int x, int y, int z, int u, int v, int length, int hash) {
        int roof = 11 - abs(v) / 2;
        if (hash % 2 == 0 && u + v > length - 2) roof = max(2, roof - (u + v - length + 2));
        for (int h = 1; h <= roof; h++) {
            if (h == roof && roof >= 8) {
                out.put(x, y + h, z, Blocks.stained_hardened_clay, hash % 2 == 0 ? 7 : 9);
            } else if (abs(u) == length || abs(v) == 7) {
                if (v == 7 && abs(u) <= 3 && h <= 5) continue;
                if (h == 6 && abs(u) < length && u % 5 != 0) out.put(x, y + h, z, Blocks.stained_glass, 7);
                else out.put(x, y + h, z, h <= 2 || u % 5 == 0 ? Blocks.stonebrick : Blocks.stained_hardened_clay, 0);
            }
        }
    }

    private static void apartment(Stamper out, int x, int y, int z, int u, int v, int length, int hash, boolean turn) {
        int floors = 3 + hash / 7 % 4;
        int roof = floors * 5;
        int end = (hash & 1) == 0 ? length - u : length + u;
        int damage = hash / 17 % 5;
        int limit = damage == 0 ? roof + 1 : 2 + end * (damage == 1 ? 1 : 3) + (v + 7) / 2;
        if (damage >= 3) limit += roof / 2;
        if (limit < roof) limit += (end % 4 == 1 ? 2 : 0);
        boolean edge = abs(u) == length;
        boolean front = v == 5;
        boolean wall = front || v == -7 || edge && v < 5;
        boolean post = edge || (u + length) % 5 == 0;
        for (int h = 1; h <= min(roof + 1, limit); h++) {
            int level = h % 5;
            int flight = (h - 1) / 5;
            boolean reverse = (flight & 1) != 0;
            int step = (reverse ? -u : u) + 3;
            boolean stair = v == (reverse ? -3 : -4) && step >= 1 && step <= 5;
            if (stair && (h - 1) % 5 + 1 == step) {
                out.put(x, y + h, z, Blocks.stone_brick_stairs, (turn ? 2 : 0) + (reverse ? 1 : 0));
            } else if (level == 0) {
                if (!stair) out.put(x, y + h, z, v > 4 ? Blocks.quartz_block : Blocks.stonebrick, 0);
            } else if (h > roof) {
                if (edge || v == 7 || v == -7) out.put(x, y + h, z, Blocks.stone_slab, 0);
            } else if (wall) {
                if (front && abs(u) <= 1 && level <= 3) continue;
                if ((level == 2 || level == 3) && !post && end >= 5) {
                    out.put(x, y + h, z, Blocks.stained_glass, hash % 3 == 0 ? 9 : 7);
                    continue;
                }
                if (edge && v < -1) out.put(x, y + h, z, Blocks.stained_hardened_clay, hash % 3 == 0 ? 9 : 7);
                else out.put(x, y + h, z, post ? Blocks.stonebrick : Blocks.stained_hardened_clay, 0);
            } else if (v == 7 && level == 1 && h > 1) {
                out.put(x, y + h, z, Blocks.iron_bars, 0);
            } else if (h == 6 && u == 4 && v == -5 && hash % 3 != 0) {
                out.put(x, y + h, z, Blocks.chest, 0);
            }
        }
    }
}
