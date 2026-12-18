package com.newmaa.othtech.common.dimensions.structure.ross123b;

import static java.lang.Math.abs;
import static java.lang.Math.max;
import static java.lang.Math.min;

import java.util.Arrays;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;

import com.newmaa.othtech.common.dimensions.structure.ross123b.RossCity.Stamper;

/** TT-06. The crater, fault and wreck are cut into the finished surface, before the railway. */
final class TokyoImpact {

    private static final int X = -1084, Z = 904;
    // Lean along Z, with both arms running above the avenue, never over a lift parcel.
    private static final RossCity.Cross SPIRE = new RossCity.Cross(X + 3, Z + 8, 40, 210, false, -1, 1);
    private final Stamper out;
    private final RossCity.Terrain terrain;
    private int x, z, u, v, base, grit;

    private TokyoImpact(Stamper out, RossCity.Terrain terrain) {
        this.out = out;
        this.terrain = terrain;
    }

    static int distance(int x, int z) {
        return abs(x - X + z - Z);
    }

    static boolean nearScar(int x, int z) {
        int dx = x - X, dz = z - Z;
        return abs(dx) <= 230 && abs(dz) <= 230 || dx >= 0 && dx <= 396 && abs(dz) <= 68
            || dx >= -540 && dx <= 410 && distance(x, z) <= 174;
    }

    static void stamp(Stamper out, RossCity.Terrain terrain) {
        int cx = out.chunkX << 4, cz = out.chunkZ << 4;
        if (!nearScar(cx + 8, cz + 8)) return;
        TokyoLift lift = TokyoLift.at(out.seed, cx, cz);
        TokyoFort.Site fort = TokyoFort.at(cx, cz, lift);
        TokyoCivic civic = TokyoCivic.at(out.seed, cx, cz);
        TokyoImpact impact = new TokyoImpact(out, terrain);
        for (int i = 0; i < 256; i++) {
            int x = cx + i / 16, z = cz + i % 16;
            if (lift != null && lift.radius(x, z) <= 22) {
                if (lift.radius(x, z) == 22 && Math.hypot(x - X, z - Z) < 185) {
                    impact.retainingWall(x, z, i << 8);
                }
                continue;
            }
            if (fort != null && fort.owns(x, z) || civic != null && max(abs(x - civic.x), abs(z - civic.z)) <= 51)
                continue;
            impact.column(x, z, i << 8);
        }
        if (SPIRE.intersects(cx, cz)) SPIRE.stamp(out);
    }

    private void put(int y, Block block, int data) {
        out.blocks[base + y] = block;
        out.metadata[base + y] = (byte) data;
    }

    private void retainingWall(int x, int z, int base) {
        this.base = base;
        for (int y = 40; y < 80; y++) {
            if (y == 77) put(y, Blocks.stained_hardened_clay, ((x + z) & 4) == 0 ? 1 : 15);
            else if ((x + z) % 8 == 0 || y % 8 == 0) put(y, Blocks.iron_block, 0);
            else put(y, Blocks.stonebrick, 2);
        }
    }

    private void clearAbove(int y) {
        Arrays.fill(out.blocks, base + y + 1, base + 256, null);
        Arrays.fill(out.metadata, base + y + 1, base + 256, (byte) 0);
    }

    private void column(int x, int z, int base) {
        this.x = x;
        this.z = z;
        this.base = base;
        u = x - X;
        v = z - Z;
        grit = (int) RossTerrain.mix(out.seed, x, z, 6180) & 255;
        if (u >= 185 && u <= 336 && abs(v) <= 8) {
            checkpoint();
            return;
        }
        // Follow the original diagonal loss of floors. Keep the viaduct foundations and both abutments.
        if (abs(max(abs(x - 8), abs(z - 8)) - TokyoRail.OUTER) <= 9) return;
        int along = (v - u) / 2;
        int across = u + v;
        if (abs(across) > 92 && max(abs(u), abs(v)) > 200 || along < -352 || along > 468) return;
        double wave = RossTerrain.octave(out.seed, x, z, 38, 6181) - .5;
        double chips = RossTerrain.octave(out.seed, x, z, 9, 6182) - .5;
        double radius = Math.sqrt(u * u + v * v) + wave * 22 + chips * 9;
        int depth = (int) min(40, (170 - radius) * .32);
        int cut = (int) (35 - abs(across + wave * 35) + chips * 12);
        int taper = min(468 - along, 352 + along);
        depth = max(depth, min(taper / 2, cut / 2));
        if (u >= -8 && u <= 184 && abs(v) <= 12) {
            int drop = (184 - u) / 12;
            excavate(max(drop, depth));
            wreck(80 - drop);
            return;
        }
        if (footprint(along, across)) return;
        if (depth > 0) {
            excavate(depth);
            if (radius < 160) drowned();
        } else if (radius < 181 || cut >= -12 && taper > 0) {
            clearAbove(80);
            put(80, Blocks.stonebrick, 2);
            int pile = (int) (4 * wave + 3 * chips) + grit % 3;
            for (int i = 1; i <= pile; i++) put(80 + i, Blocks.cobblestone, 0);
            if (pile > 0 && grit < 24) put(81 + pile, Blocks.iron_bars, 0);
        }
    }

    private void excavate(int depth) {
        int floor = 80 - depth;
        clearAbove(floor);
        if (grit < 54) put(floor, Blocks.cobblestone, 0);
        else if (depth < 7 || (depth & 7) <= 1) put(floor, Blocks.stonebrick, 2);
        else put(floor, terrain.stone, terrain.stoneMeta);
        for (int y = floor + 1; y <= terrain.seaLevel; y++) put(y, terrain.water, terrain.waterMeta);
    }

    // Broken floor plates still follow the old street grid. Leave the central pool open.
    private void drowned() {
        int dx = Math.floorMod(x - 8, 128) - 64, dz = Math.floorMod(z - 8, 128) - 64;
        int a = abs(dx) - 28, b = abs(dz) - 28;
        if (abs(a) > 15 || abs(b) > 12) return;
        int cx = x - Integer.signum(dx) * a, cz = z - Integer.signum(dz) * b;
        int r2 = (cx - X) * (cx - X) + (cz - Z) * (cz - Z);
        if (r2 < 70 * 70 || r2 > 130 * 130) return;
        int height = 76 + (int) (RossTerrain.mix(out.seed, cx, cz, 6183) & 15) - abs(a + b / 2) + grit % 4;
        boolean frame = abs(a) == 15 || abs(b) == 12;
        boolean pillar = a % 5 == 0 && b % 6 == 0;
        for (int y = 48; y <= height; y++) {
            if (y % 5 == 0) put(y, frame ? Blocks.quartz_block : Blocks.stonebrick, 0);
            else if (pillar) put(y, Blocks.iron_block, 0);
            else if (frame && grit < 78 && height - y > 4) put(y, Blocks.stained_glass, 9);
        }
        if (pillar) put(height + 1, Blocks.iron_bars, 0);
    }

    // Alternating heel, narrowed instep and split forefoot in the shoulders of the fracture.
    private boolean footprint(int along, int across) {
        int step = Math.floorDiv(along + 30, 60);
        if (abs(step) < 4 || step > 7 || step < -5) return false;
        int t = along - step * 60, side = (step & 1) == 0 ? 1 : -1;
        int w = across * side - 64;
        if (abs(t) > 20 || abs(w) > 24) return false;
        int heel = (t + 11) * (t + 11) * 4 + w * w;
        int sole = (t - 7) * (t - 7) * 4 + (w - 3) * (w - 3);
        boolean tread = heel <= 196 || sole <= 361 || abs(t + 3) <= 6 && abs(w - 3) <= 9;
        if (!tread || t >= 13 && (abs(w + 4) <= 1 || abs(w - 8) <= 1)) return false;
        int depth = heel < 120 || sole < 230 ? 5 : 3;
        excavate(depth);
        put(80 - depth, Blocks.stained_hardened_clay, 15);
        return true;
    }

    // A tower on its side. Old storeys are now transverse walls with a breach along the lift core.
    private void wreck(int deck) {
        int t = 184 - u, side = abs(v);
        if (u < -2 || u < 24 && side > 10) return;
        if (side <= 2 && t % 12 == 0 && t > 0) put(deck + 1, Blocks.stone_brick_stairs, 0);
        if (u < 24) {
            put(deck, side == 10 ? Blocks.quartz_block : Blocks.stonebrick, 0);
            if (side == 10 || u == -2) put(deck + 1, Blocks.iron_bars, 0);
            if (u == 10 && side == 10) put(deck + 2, Blocks.glowstone, 0);
            return;
        }
        if (t < 30 || u < 30 && (side == 9 || side == 0)) {
            for (int y = 40; y < deck; y++) put(y, Blocks.stonebrick, 2);
        }
        // Opposite banks of the lift core have folded in different directions at the two breaks.
        int roll = (t < 52 ? -v : t < 123 ? v : -v) / 3;
        int slant = t < 52 ? 0 : t < 123 ? 3 : -2;
        boolean rib = t % 6 == 0;
        boolean shear = abs(t - 52 - v / 2) <= 4 || abs(t - 123 + v) <= 6 || u < 34;
        put(deck, side <= 1 ? Blocks.iron_block : Blocks.stonebrick, 0);
        if (side == 2 && t % 6 == 1) put(deck, Blocks.glowstone, 0);
        int roof = 20 + roll + slant;
        int top = shear ? 3 + grit % 7 : roof;
        for (int h = 1; h <= top; h++) {
            int y = deck + h;
            if (side <= 2 && h <= 5 || side <= 3 && h > 14 && t % 18 <= 5) continue;
            int floor = t + (h - 8) / 4;
            if (side == 12 || h == roof) {
                if (floor % 6 == 0) {
                    if (floor % 30 == 0) put(y, Blocks.stained_hardened_clay, 14);
                    else put(y, Blocks.quartz_block, 0);
                } else if (side == 12 && h % 6 == 1 || h == roof && v % 6 == 0) put(y, Blocks.iron_block, 0);
                else if (!shear && (grit + h * 11) % 256 > 78) put(y, Blocks.stained_glass, 9);
            } else if (floor % 6 == 0 && (h >= 8 || side >= 5 && side <= 9)) {
                put(y, h == 8 ? Blocks.iron_block : Blocks.stonebrick, 0);
            } else if (side == 4 && h <= 2) {
                put(y, h == 2 ? Blocks.iron_bars : Blocks.stonebrick, 0);
            } else if (side >= 5 && h == 1 && grit < 55) put(y, Blocks.cobblestone, 0);
        }
        if (shear && side >= 9 && (rib || side == 11)) {
            for (int h = 1; h <= 5 + grit % 6; h++) put(deck + top + h, Blocks.iron_bars, 0);
        }
    }

    private void checkpoint() {
        int p = u - 200, d = abs(v);
        clearAbove(80);
        put(80, d == 6 || d == 0 && (p & 7) < 4 ? Blocks.quartz_block : Blocks.stone, 0);
        if (abs(p) <= 2) {
            if (d >= 7) for (int h = 81; h <= 89; h++) put(h, Blocks.iron_block, 0);
            put(89, Blocks.stonebrick, 0);
            put(88, Blocks.stained_hardened_clay, (v & 2) == 0 ? 1 : 15);
            if (d == 4) put(87, Blocks.glowstone, 0);
            if (d >= 2 && p == 0) {
                put(81, Blocks.stonebrick, 0);
                put(82, Blocks.stained_hardened_clay, (v & 2) == 0 ? 14 : 0);
            }
        }
        if (p < 3 || d < 2 || d > 6) return;
        int slot = (p - 3) / 19;
        int model = (int) Math.floorMod(RossTerrain.mix(out.seed, slot, Integer.signum(v), 6184), 7L);
        if (slot == 0) model = v < 0 ? 5 : 3;
        if (slot == 2 && v > 0) model = 1;
        int lateral = d - 4 + (slot % 3 - 1) * Integer.signum(v);
        TokyoStreet.vehicle(out, x, z, lateral, 9 - (p - 3) % 19, model);
    }
}
