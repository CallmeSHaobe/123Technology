package com.newmaa.othtech.common.dimensions.structure.ross123b;

import static java.lang.Math.abs;
import static java.lang.Math.max;
import static java.lang.Math.min;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;

/** Third Tokyo pilot. Plan in world coordinates; a writer owns exactly one chunk, never its neighbours. */
final class TokyoDistrict {

    private final Block[] blocks;
    private final byte[] meta;
    private final long seed;
    private final TokyoLift lift;
    private final Zone zone;
    private final TokyoFort.Site site;
    private final TokyoCivic civic;
    private final int impactX, impactZ;
    private int base, damage, grit, stairFacing;
    private long salvage;

    enum Zone {

        RESEARCH,
        CIVIC,
        HOUSING,
        OLD,
        CENTRE,
        RAIL,
        RUINS,
        MILITARY,
        INDUSTRY;

        static Zone at(int x, int z) {
            int i = (x >> 7) * 128 + 72, j = (z >> 7) * 128 + 72;
            if (j < -504) return i < -504 ? RESEARCH : i > 520 ? HOUSING : CIVIC;
            if (j > 520) return i < -504 ? RUINS : i > 520 ? INDUSTRY : MILITARY;
            return i < -504 ? OLD : i > 520 ? RAIL : CENTRE;
        }
    }

    private enum Room {
        LOBBY,
        OFFICE,
        FLAT,
        SHOP,
        ARCADE,
        TOWER
    }

    private TokyoDistrict(Block[] blocks, byte[] meta, long seed, int cx, int cz) {
        this.blocks = blocks;
        this.meta = meta;
        this.seed = seed;
        lift = TokyoLift.at(seed, cx << 4, cz << 4);
        zone = Zone.at(cx << 4, cz << 4);
        site = TokyoFort.at(cx << 4, cz << 4, lift);
        civic = TokyoCivic.at(seed, cx << 4, cz << 4);
        // Keep the original blast at the centre. Outer impacts stay inside their 512-block cells.
        int gx = Math.floorDiv(cx + 16, 32), gz = Math.floorDiv(cz + 16, 32);
        long epicentre = RossTerrain.mix(seed, gx, gz, 5800);
        boolean core = gx == 0 && gz == 0;
        impactX = core ? -132 + (int) (epicentre & 31) : gx * 512 + (int) (epicentre & 255) - 128;
        impactZ = core ? 93 + (int) ((epicentre >>> 8) & 63) : gz * 512 + (int) ((epicentre >>> 8) & 255) - 128;
    }

    static void stamp(Block[] blocks, byte[] meta, int cx, int cz, long seed) {
        TokyoDistrict district = new TokyoDistrict(blocks, meta, seed, cx, cz);
        for (int i = 0; i < 256; i++) {
            district.base = i << 8;
            district.column(cx * 16 + i / 16, cz * 16 + i % 16);
        }
        RossCity.Stamper out = new RossCity.Stamper(blocks, meta, cx, cz, seed);
        TokyoFort.stamp(out, district.site);
        if (district.civic != null) district.civic.stamp(out);
        TokyoStreet.stamp(out);
    }

    private void put(int y, Block block, int data) {
        blocks[base + y] = block;
        meta[base + y] = (byte) data;
    }

    private void column(int x, int z) {
        grit = (int) RossTerrain.mix(seed, x, z, 5801) & 255;
        // One oblique impact front cuts across the street, fittings, glass and floor plates alike.
        int dx = x - impactX, dz = z - impactZ;
        int shear = dz + dx / 2;
        int fracture = (int) RossTerrain.mix(seed, x >> 2, z >> 2, 5802) & 15;
        damage = max(0, 109 - (int) Math.sqrt(dx * dx + 2 * shear * shear) + fracture - 8);
        if (zone == Zone.RUINS) {
            int scar = TokyoImpact.distance(x, z);
            damage = max(damage, max(28 + fracture, 115 - scar / 2 + fracture));
        }
        int u = Math.floorMod(x - 8, 128) - 64, v = Math.floorMod(z - 8, 128) - 64;
        int a = 64 - abs(u), b = 64 - abs(v);
        int wx = abs(Math.floorMod(x + 248, 512) - 256) <= 12 ? 12 : 8;
        int wz = abs(Math.floorMod(z + 248, 512) - 256) <= 12 ? 12 : 8;
        if (a <= wx || b <= wz) {
            int ground = RossTerrain.sample(seed, 63, x, z).surface;
            if (a - wx <= b - wz) avenue(ground, a, wx, z, b, wz);
            else avenue(ground, b, wz, x, a, wx);
            return;
        }
        salvage = RossTerrain.mix(seed, x, z, 5820);
        stairFacing = 2; // Landmark: local +t is south. Vanilla stairs: east/west/south/north = 0/1/2/3.
        int bx = x - u, bz = z - v;
        int p = abs(u), q = abs(v);
        put(80, damage > 35 && grit < damage ? Blocks.cobblestone : Blocks.stonebrick, damage > 50 ? 2 : 0);
        if (site != null && site.owns(x, z)) return;
        if (civic != null) return;
        if (max(abs(x), abs(z)) >= 2036 && min(abs(x + 12), abs(z + 12)) <= 6) return;
        if (bx == 72 && bz == 72) {
            gardens(p, q);
            return;
        }
        if (bx == -56 && bz == -56) {
            landmark(u, v);
            return;
        }
        // Reserve only the two inward half-blocks flanking G-01. The buried approach needs no lots.
        if (bz == -696 && (bx == -56 && u > 0 || bx == 72 && u < 0)) return;
        long plan = TokyoLift.plan(seed, bx, bz);
        // Rotate entire blocks, not individual chunk slices. Preserve the alleys between the four lots.
        stairFacing = v > 0 ? 2 : 3;
        if ((plan & 1) != 0) {
            stairFacing = u > 0 ? 0 : 1;
            int t = u;
            u = v;
            v = -t;
        }
        if (abs(u) <= 3 || abs(v) <= 3) {
            put(80, Blocks.stone, 0);
            return;
        }
        int lot = (u > 0 ? 1 : 0) + (v > 0 ? 2 : 0);
        int kind = (lot + (int) (plan >>> 2)) & 3;
        int style = TokyoLift.style(plan, lot);
        int s = abs(u) - 28, t = abs(v) - 28;
        if (lift != null && lift.lot == lot) {
            shutter(s, t);
            int edge = TokyoLift.inset(abs(s), abs(t));
            if (lift.exposed > 0 && edge >= 0) {
                // Keep the shutter as a solid floor; the split is visual, not a transit trigger.
                for (int h = 1; h <= lift.exposed; h++) {
                    if (h == lift.exposed || (lift.exposed - h) % 5 == 0) put(80 + h, Blocks.stonebrick, 0);
                    else if (edge == 0) {
                        if (lift.state == TokyoLift.State.JAMMED && h <= 2)
                            put(80 + h, Blocks.stained_hardened_clay, ((s + t) & 4) == 0 ? 1 : 15);
                        else if ((abs(s) == 13 ? t : s) % 6 == 0) put(80 + h, Blocks.quartz_block, 0);
                        else put(80 + h, Blocks.stained_glass, lift.glass());
                    }
                }
            }
            if ((lift.state == TokyoLift.State.BROKEN || lift.state == TokyoLift.State.FALLEN) && abs(s) <= 14
                && abs(t) <= 14
                && abs(s + t / 2) <= (lift.state == TokyoLift.State.FALLEN ? 4 : 1)) {
                put(81, grit < 128 ? Blocks.cobblestone : Blocks.iron_bars, 0);
            }
            // Red centreline and twin lights distinguish a retracted building from a service cover.
            if (s == 0 && abs(t) <= 17) {
                if (abs(t) == 16) put(TokyoLift.STREET, Blocks.glowstone, 0);
                else put(TokyoLift.STREET, Blocks.stained_hardened_clay, 14);
            }
            return;
        }
        // Retain the core landmarks and paired lift lots, then specialise the remaining footprints.
        if (zone == Zone.HOUSING) kind = kind == 0 || kind == 1 ? 2 : 3;
        if (zone == Zone.CENTRE && kind == 3 && (style & 1) == 0) kind = 0;
        if (zone == Zone.OLD) {
            int shop = abs(s) - 11;
            int edge = min(8 - abs(shop), 16 - abs(t));
            if (edge >= 0) tower(shop, t, edge, 10 + 5 * (style % 3), style, Room.SHOP);
            return;
        }
        if (zone == Zone.INDUSTRY && (style & 3) < 2) {
            plant(s, t, style);
            return;
        }
        if (zone == Zone.INDUSTRY || zone == Zone.MILITARY && kind != 2 || zone == Zone.RAIL && kind >= 2) {
            shed(s, t, style);
            return;
        }
        if (zone == Zone.CIVIC || zone == Zone.RESEARCH) {
            int edge = min(21 - abs(s), 15 - abs(t));
            int h = 20 + 5 * (style % (zone == Zone.CIVIC ? 4 : 8));
            if (edge >= 0) {
                tower(s, t, edge, h, zone == Zone.CIVIC ? 4 : 6, Room.OFFICE);
                if (zone == Zone.RESEARCH && damage < 15) {
                    int r = s * s + t * t;
                    if (r <= 81) put(81 + h + (int) Math.sqrt(81 - r), Blocks.quartz_block, 0);
                    if (r == 0) {
                        for (int y = 91 + h; y < 105 + h; y++) put(y, Blocks.iron_bars, 0);
                        put(105 + h, Blocks.glowstone, 0);
                    }
                }
            } else if (zone == Zone.CIVIC && t == 19 && s % 5 == 0 && abs(s) <= 20 && s != 0) {
                for (int y = 81; y <= 90; y++) put(y, Blocks.quartz_block, 2);
            }
            if (zone == Zone.CIVIC && t >= 16 && t <= 20 && abs(s) <= 21) put(91, Blocks.quartz_block, 0);
            return;
        }
        switch (kind) {
            case 0 -> {
                if ((style & 3) == 0) parking(s, t);
                else if (max(abs(s), abs(t)) <= 22) {
                    int height = TokyoLift.towerHeight(style);
                    int inset = min(17 - abs(s), 19 - abs(t));
                    int cut = 32 - abs(s) - abs(t);
                    if (min(inset, cut) >= 0) tower(s, t, min(inset, cut), height, style, Room.TOWER);
                    else tower(s, t, 22 - max(abs(s), abs(t)), 15, 3, Room.ARCADE);
                }
            }
            case 1 -> {
                // L-shaped office around a recessed forecourt.
                int edge = min(min(20 - abs(s), 20 - abs(t)), max(-s - 1, -t - 1));
                if (edge >= 0) tower(s, t, edge, 35 + 5 * (style % 9), style, Room.OFFICE);
            }
            case 2 -> {
                int edge = min(21 - abs(s), 9 - abs(t));
                if (edge >= 0) tower(s, t, edge, 25 + 5 * (style % 8), style, Room.FLAT);
                else if (t >= 13 && t <= 21 && abs(s) <= 19) {
                    int shop = abs(s) - 11;
                    if (abs(shop) <= 8) tower(shop, t - 17, min(8 - abs(shop), 4 - abs(t - 17)), 15, 1, Room.SHOP);
                } else if (t <= -14 && t >= -19 && abs(s) <= 20) {
                    put(80, s % 4 == 0 ? Blocks.quartz_block : Blocks.stone, 0);
                }
            }
            default -> {
                if ((style & 3) == 0) shutter(s, t);
                else if ((style & 1) == 0) parking(s, t);
                else if (abs(t) <= 15 && abs(s) >= 4 && abs(s) <= 19) {
                    tower(
                        abs(s) - 11,
                        t,
                        min(min(abs(s) - 4, 19 - abs(s)), 15 - abs(t)),
                        15 + 5 * (style % 4),
                        style,
                        Room.FLAT);
                }
            }
        }
    }

    private void plant(int s, int t, int style) {
        if (max(abs(s), abs(t)) > 21) return;
        if ((style & 1) == 0) {
            int dx = abs(s) - 10, dz = abs(t) - 10, r = dx * dx + dz * dz;
            if (r <= 64) {
                int top = 92 + ((style >> 2) & 3) * 3;
                for (int y = 81; y <= top; y++) {
                    if (y == top || r >= 49) {
                        if (y == top - 3) put(y, Blocks.stained_hardened_clay, 9);
                        else put(y, Blocks.iron_block, 0);
                    }
                }
                if (r >= 49) put(top + 1, Blocks.iron_bars, 0);
                if (r <= 2) put(top + 1, Blocks.stonebrick, 0);
            } else if (s == 0 || t == 0) {
                put(88, Blocks.iron_block, 0);
                if ((s + t) % 10 == 0) for (int y = 81; y < 88; y++) put(y, Blocks.iron_bars, 0);
            }
            return;
        }
        int r = s * s + t * t;
        if (r > 400) return;
        int height = 40 + (style % 5) * 6;
        for (int h = 1; h <= height; h++) {
            int waist = h * 40 / height - 28;
            int radius = 12 + waist * waist / 100;
            if (r > radius * radius || r <= (radius - 2) * (radius - 2)) continue;
            if (h < 6 && (s + t) % 3 != 0) continue;
            if (h >= height - 2) put(80 + h, Blocks.stained_hardened_clay, 14);
            else put(80 + h, Blocks.stonebrick, 0);
        }
    }

    private void shed(int s, int t, int style) {
        int a = abs(s), b = abs(t);
        if (a > 21 || b > 21) return;
        boolean depot = zone == Zone.RAIL;
        boolean factory = zone == Zone.INDUSTRY;
        int stripe = factory ? 1 : depot ? 9 : 14;
        int roof = 94 + (21 - a) / 3;
        boolean rib = t % 7 == 0;
        if (a == 21 || b == 21 && min(abs(s - 9), abs(s + 9)) > 3) {
            for (int y = 81; y < roof; y++) {
                if (y == 90) put(y, Blocks.stained_hardened_clay, stripe);
                else if (y > 90 && !rib && zone != Zone.MILITARY) put(y, Blocks.stained_glass, 9);
                else put(y, rib ? Blocks.iron_block : Blocks.stonebrick, 0);
            }
        }
        if (damage < 52 || grit > damage) put(roof, rib ? Blocks.quartz_block : Blocks.iron_block, 0);
        if (depot && abs(a - 9) == 2) {
            put(80, Blocks.planks, 0);
            put(81, Blocks.rail, (stairFacing <= 1) ? 1 : 0);
        }
        if (rib && a < 21) put(92, a == 5 ? Blocks.glowstone : Blocks.iron_block, 0);
        if (factory) {
            int r = (s + 12) * (s + 12) + (t + 12) * (t + 12);
            if (r <= 12) {
                int top = 124 + style % 32;
                for (int y = 81; y <= top; y++) {
                    if (r < 5) put(y, null, 0);
                    else if (y > 110 && (y / 5 & 1) == 0) put(y, Blocks.stained_hardened_clay, 14);
                    else put(y, Blocks.quartz_block, 0);
                }
                if (r == 9) put(top + 1, Blocks.glowstone, 0);
            }
        }
    }

    private void avenue(int y, int d, int width, int along, int other, int crossing) {
        int lane = width - d;
        boolean clear = other > crossing;
        boolean stripes = other <= crossing + 4 && d < width - 1 && d % 2 == 0;
        boolean paint = clear && (stripes || lane == 2 || d == 4 && (along & 7) < 4);
        if (damage > 20 && grit < damage * 2) put(y, Blocks.stonebrick, 2);
        else if (clear && d == 0 && width == 12) put(y, Blocks.stained_hardened_clay, 1);
        else put(y, paint ? Blocks.quartz_block : lane < 2 && clear ? Blocks.stonebrick : Blocks.stone, 0);
        // Blast gates straddle the arterial roads. Leave the centre open for evacuation.
        if (width == 12 && abs(abs(along - 8) - 1584) <= 2) {
            if (d >= 9) {
                for (int h = 1; h <= 16; h++) put(y + h, Blocks.iron_block, 0);
                put(y + 3, Blocks.stained_hardened_clay, 14);
                put(y + 12, Blocks.glowstone, 0);
            } else {
                int bottom = along > 0 ? 6 : 11;
                for (int h = bottom; h <= 15; h++) put(y + h, Blocks.stonebrick, 0);
                put(y + bottom, Blocks.stained_hardened_clay, (d & 2) == 0 ? 1 : 15);
            }
        }
        if (lane == 0 && other > crossing + 5 && (along & 31) == 0) {
            int pole = damage > 45 ? 2 : 7;
            for (int h = 1; h <= pole; h++) put(y + h, Blocks.iron_bars, 0);
            if (pole == 7) put(y + 8, Blocks.glowstone, 0);
        }
    }

    private void gardens(int p, int q) {
        int r = p + q;
        if (r < 39) {
            put(79, r % 10 == 0 ? Blocks.glowstone : Blocks.stained_hardened_clay, 9);
            put(80, Blocks.water, 0);
        } else if (r <= 41 || r == 46) put(80, Blocks.quartz_block, 0);
        else if (min(p, q) > 4 && r > 48 && max(p, q) < 49) {
            put(80, Blocks.grass, 0);
            int tx = p / 14 * 14 + 7, tz = q / 14 * 14 + 7;
            if (tx + tz < 56 || max(tx, tz) > 42) return;
            int tree = max(abs(p - tx), abs(q - tz));
            if (tree == 0) for (int y = 81; y <= 85; y++) put(y, Blocks.log, 0);
            if (tree <= 3) {
                for (int y = 86; y <= 89 - tree; y++) put(y, Blocks.leaves, 5);
            }
        }
    }

    // Sealed surface only. No excavation or access to another dimension.
    private void shutter(int s, int t) {
        int radius = max(abs(s), abs(t));
        if (radius > 20) return;
        if (damage > 45 && grit < damage) put(80, Blocks.cobblestone, 0);
        else if (radius >= 18) put(80, Blocks.stained_hardened_clay, ((s + t) & 7) < 4 ? 1 : 7);
        else if (s == 0 || t % 6 == 0) put(80, Blocks.stone, 0);
        else put(80, Blocks.iron_block, 0);
        if (abs(s) == 20 && abs(t) == 20 && damage < 50) {
            put(81, Blocks.stained_hardened_clay, 14);
            put(82, Blocks.glowstone, 0);
        }
    }

    private void parking(int s, int t) {
        int a = abs(s), b = abs(t);
        if (max(a, b) > 20) return;
        boolean stripe = b >= 5 && (s % 4 == 0 || b == 12 || b == 13);
        put(80, stripe && grit >= damage ? Blocks.quartz_block : Blocks.stone, 0);
        if (damage > 40 && grit < damage) put(81, Blocks.cobblestone, 0);
    }

    private void landmark(int u, int v) {
        int podium = min(45 - abs(u), 37 - abs(v));
        if (podium < 0) return;
        tower(u, v, podium, 15, 3, Room.LOBBY);
        int s = abs(u) - 24, t = v + 10;
        int edge = min(min(15 - abs(s), 21 - abs(t)), 31 - abs(s) - abs(t));
        if (edge >= 0) {
            // Continue on the podium roof, retaining the shared lobby below.
            floors(s, t, edge, 95, u < 0 ? 140 : 110, 6, Room.TOWER);
        }
        // East-facing ceramic signs on the paired towers; read right to left along world Z.
        if ((u == 40 || u == -8) && t >= -16 && t < 16) {
            int top = u < 0 ? 231 : 201;
            for (int row = 0; row < 29; row++) {
                boolean red = NervHeadquarters.emblemAt(15 - t, row);
                put(top - row, red ? Blocks.stained_hardened_clay : Blocks.quartz_block, red ? 14 : 0);
            }
        }
        if (abs(u) <= 9 && abs(t) <= 4) {
            for (int y = 150; y <= 155; y++) {
                if (y == 150 || y == 155) put(y, Blocks.quartz_block, 0);
                else if (abs(t) == 4) put(y, Blocks.stained_glass, 9);
                else put(y, null, 0);
            }
        } else if (abs(u) <= 12 && abs(v - 23) <= 12) {
            pad(u, v - 23, 95);
        }
    }

    private void tower(int s, int t, int edge, int height, int style, Room room) {
        put(80, Blocks.quartz_block, 0);
        floors(s, t, edge, 80, height, style, room);
    }

    private void floors(int s, int t, int edge, int floor, int height, int style, Room room) {
        boolean high = room == Room.TOWER;
        int limit = min(height, max(1, 2 * (90 - damage) + grit % 4));
        boolean rib = (abs(s) + abs(t) + style) % (high ? 7 : 5) == 0;
        boolean door = edge == 0 && (abs(s) <= 1 || abs(t) <= 1);
        int glass = switch (style & 3) {
            case 0 -> 7;
            case 1 -> 11;
            case 2 -> 9;
            default -> 15;
        };
        for (int h = 1; h <= limit; h++) {
            int y = floor + h;
            if (h % 5 == 0) {
                if (edge == 0 && h % 30 == 0) put(y, Blocks.stained_hardened_clay, 14);
                else put(y, edge <= 1 || h == height ? Blocks.quartz_block : Blocks.stonebrick, 0);
            } else if (edge == 0 && !(door && h <= 3)) {
                if (rib) put(y, high ? Blocks.iron_block : Blocks.quartz_block, 0);
                else if (damage < 12 || (grit + h * 13) % 128 > damage) put(y, Blocks.stained_glass, glass);
            } else if (edge == 3 && s % 8 == 0 && abs(t) > 3) put(y, Blocks.stonebrick, 0);
        }
        if (edge > 0) interior(room, floor, height, limit, s, t, edge);
        if (limit < height) {
            if (grit < 100 && limit >= 5) put(floor + limit / 5 * 5 + 1, Blocks.cobblestone, 0);
            return;
        }
        int roof = floor + height;
        if (edge == 0) put(roof + 1, Blocks.stone_slab, 7);
        else if (high && abs(s) <= 11 && abs(t) <= 11) {
            if (style % 3 == 1) pad(s, t, roof);
            else if (abs(s) <= 8 && abs(t) <= 9) {
                int cap = floor == 95 ? 8 : 4;
                for (int h = 1; h <= cap; h++) {
                    if (h == cap || abs(s) == 8 || abs(t) == 9) {
                        if (h == cap || s % 4 == 0) put(roof + h, Blocks.iron_block, 0);
                        else put(roof + h, Blocks.stained_glass, 7);
                    }
                }
                if (abs(s) == 5 && t == 0) {
                    for (int h = 1; h <= 4; h++) put(roof + cap + h, Blocks.iron_bars, 0);
                    put(roof + cap + 5, Blocks.glowstone, 0);
                }
            }
        } else if (edge >= 2 && edge <= 4 && abs(s) < 5 && t < 0 && height > 15) {
            put(roof + 1, Blocks.iron_block, 0);
            put(roof + 2, Blocks.iron_bars, 0);
            if (s == 0 && edge == 3) {
                for (int y = 3; y <= 8; y++) put(roof + y, Blocks.iron_bars, 0);
                put(roof + 9, Blocks.glowstone, 0);
            }
        }
    }

    /** Five-block storeys. The two stair runs share landings at t = +/-3, including across chunk seams. */
    private void interior(Room room, int floor, int height, int limit, int s, int t, int edge) {
        boolean stairs = room != Room.ARCADE && (s == -6 || s == -5) && abs(t) <= 3;
        boolean lobby = room == Room.LOBBY;
        boolean shop = room == Room.SHOP;
        // One candidate per footprint, not per storey. Keep salvage away from the open impact core.
        boolean spot = lobby ? s == 4 && t == 6 : shop ? s == 4 && t == -2 : s == -4 && t == -5;
        boolean cache = spot && damage < 20 && (lobby || (salvage & 3) == 0);
        int cacheLevel = lobby || shop ? 0 : (int) ((salvage >>> 4) % 3);
        for (int h = 0; h + 5 <= limit; h += 5) {
            int y = floor + h, level = h / 5;
            if (lobby && level == 0) {
                // Inlaid guide strips lead from the four doors to the reception islands.
                int lane = min(abs(s), abs(t));
                if (lane == 2) put(y, Blocks.stained_hardened_clay, 14);
                else if (lane < 2) put(y, Blocks.stonebrick, 0);
                else if (abs(s) <= 11 && t >= 3 && t <= 9) put(y, Blocks.stained_hardened_clay, 7);
                else if (abs(s) % 9 == 0 || abs(t) % 8 == 0) put(y, Blocks.stone, 0);
            }
            if (stairs) {
                boolean reverse = (level & 1) != 0;
                if (abs(t) < 3 && s == (reverse ? -5 : -6) && (h + 5 < limit || lobby)) {
                    int step = 3 + (reverse ? -t : t);
                    put(y + 5, null, 0);
                    put(y + step, Blocks.stone_stairs, stairFacing ^ (reverse ? 1 : 0));
                }
                continue;
            }
            if (room != Room.ARCADE && (s == -7 || s == -4) && abs(t) <= 2) {
                put(y + 1, Blocks.stained_hardened_clay, 7);
                put(y + 2, Blocks.stained_glass, 9);
                if (t == 0) put(y + 3, Blocks.glowstone, 0);
                continue;
            }
            if (edge == 3 && s % 8 == 0 && abs(t) > 3) continue; // load-bearing column
            if (cache && level == cacheLevel) {
                // ChunkProviderRoss123b installs the tile and fills RossCityLoot exactly once at generation.
                put(y + 1, Blocks.chest, 0);
                continue;
            }
            int wear = (grit + 37 * level) & 255;
            if (edge >= 2 && (s & 7) == 0 && (t & 7) == 0 && wear > 45 + damage) {
                put(y + 4, Blocks.glowstone, 0);
            }
            if (abs(s) <= 1 || abs(t) <= 1) {
                if (abs(s) == 1 && h > 0 && wear > 24 + damage) put(y, Blocks.stained_hardened_clay, 14);
                continue;
            }
            if (wear < 12 + damage) {
                if (wear < 3 && edge == 1) put(y + 1, Blocks.web, 0);
                continue;
            }
            int a = abs(s), b = abs(t);
            if (lobby && level == 0) {
                // Red reception islands flank the public aisle. Back wall: stopped departure board.
                if (a >= 3 && a <= 10 && t == 4) {
                    put(y + 1, Blocks.stained_hardened_clay, 14);
                    put(y + 2, Blocks.stone_slab, 7);
                } else if (a >= 3 && a <= 10 && t == 8) {
                    put(y + 1, Blocks.quartz_block, 0);
                    put(y + 2, Blocks.stained_hardened_clay, 15);
                    put(y + 3, a % 4 == 0 ? Blocks.glowstone : Blocks.stained_glass, 9);
                } else if (a % 9 >= 3 && a % 9 <= 6 && b % 8 == 3) put(y + 1, Blocks.wooden_slab, 5);
            } else if (shop || room == Room.ARCADE) {
                if (edge == 1 && a > 2) {
                    put(y + 1, Blocks.planks, 1);
                    if (wear > 110) put(y + 2, wear > 247 ? Blocks.bookshelf : Blocks.hardened_clay, 0);
                } else if (s >= 2 && s <= 5 && t == 2) put(y + 1, Blocks.stone_slab, 10);
            } else if (room == Room.FLAT) {
                if (edge == 1 && a % 7 <= 2) {
                    put(y + 1, Blocks.planks, 5);
                    if (wear > 125) put(y + 2, wear > 245 ? Blocks.bookshelf : Blocks.planks, 0);
                } else if (a % 8 >= 3 && a % 8 <= 5 && b % 6 == 3) {
                    put(y + 1, Blocks.wool, level % 2 == 0 ? 9 : 7);
                } else if (a % 8 == 4 && b % 6 == 5) put(y + 1, Blocks.wooden_slab, 1);
            } else if (a % 8 >= 3 && a % 8 <= 6) {
                if (b % 7 == 4) {
                    put(y + 1, Blocks.planks, 2);
                    if (a % 8 == 4 && wear > 70) put(y + 2, Blocks.stained_hardened_clay, 15);
                } else if (b % 7 == 3 && a % 8 == 4) put(y + 1, Blocks.wooden_slab, 5);
                else if (edge == 1 && wear > 248) put(y + 1, Blocks.bookshelf, 0);
            }
        }
    }

    private void pad(int s, int t, int roof) {
        int r = s * s + t * t;
        boolean h = abs(s) == 3 && abs(t) <= 5 || t == 0 && abs(s) <= 3;
        put(roof, h || r >= 72 && r <= 94 ? Blocks.quartz_block : Blocks.stained_hardened_clay, 7);
    }
}
