package com.newmaa.othtech.common.dimensions.structure.ross123b;

import static java.lang.Math.abs;
import static java.lang.Math.max;
import static java.lang.Math.min;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;

import com.newmaa.othtech.common.dimensions.structure.ross123b.RossCity.Stamper;
import com.newmaa.othtech.common.dimensions.structure.ross123b.TokyoDistrict.Zone;

/** TT-04. Whole-block public sites are selected after the military and lift reservations. */
final class TokyoCivic {

    enum Kind {
        SCHOOL,
        HOSPITAL,
        MALL,
        HALL,
        STADIUM,
        BROADCAST,
        FIRE,
        POLICE,
        FUEL,
        MARKET
    }

    final Kind kind;
    final int x, z, id;

    private TokyoCivic(Kind kind, int x, int z, int id) {
        this.kind = kind;
        this.x = x;
        this.z = z;
        this.id = id;
    }

    // Publish the finished plan, never the chunk writer. No world or chunk references are cached.
    private static volatile Plan last;

    private static final class Plan {

        final long seed;
        final TokyoCivic[] sites = new TokyoCivic[1024];

        Plan(long seed) {
            this.seed = seed;
            List<Integer> free = new ArrayList<>();
            for (int i = 0; i < sites.length; i++) {
                int x = (i / 32 - 16) * 128 + 72, z = (i % 32 - 16) * 128 + 72;
                if (!RossTerrain.downtown(x, z) || max(abs(x), abs(z)) < 264
                    || max(abs(x), abs(z)) > 1900
                    || abs(x) < 110 && z < 0
                    || TokyoFort.at(x, z, null) != null
                    || TokyoLift.at(seed, x, z) != null) continue;
                free.add(i);
            }
            free.sort(Comparator.comparingLong(i -> RossTerrain.mix(seed, i / 32, i % 32, 6042)));
            place(free, Kind.SCHOOL, 4, Zone.HOUSING);
            place(free, Kind.HALL, 1, Zone.CIVIC);
            place(free, Kind.BROADCAST, 1, Zone.RESEARCH);
            place(free, Kind.STADIUM, 2, Zone.CIVIC, Zone.HOUSING);
            place(free, Kind.HOSPITAL, 5, Zone.HOUSING, Zone.CIVIC, Zone.OLD);
            place(free, Kind.MALL, 6, Zone.CENTRE, Zone.RAIL, Zone.OLD);
            place(free, Kind.FIRE, 6);
            place(free, Kind.POLICE, 6);
            place(free, Kind.FUEL, 14, Zone.RAIL, Zone.INDUSTRY, Zone.MILITARY, Zone.OLD);
            place(free, Kind.MARKET, 32, Zone.HOUSING, Zone.CENTRE, Zone.CIVIC, Zone.OLD, Zone.RAIL);
        }

        private void place(List<Integer> free, Kind kind, int count, Zone... zones) {
            int id = 0;
            for (int i : free) {
                if (sites[i] != null) continue;
                int x = (i / 32 - 16) * 128 + 72, z = (i % 32 - 16) * 128 + 72;
                Zone zone = Zone.at(x, z);
                boolean eligible = zones.length == 0;
                for (Zone target : zones) if (zone == target) eligible = true;
                if (!eligible) continue;
                sites[i] = new TokyoCivic(kind, x, z, ++id);
                if (id == count) return;
            }
        }
    }

    static TokyoCivic at(long seed, int x, int z) {
        if (!RossTerrain.downtown(x, z)) return null;
        Plan plan = last;
        if (plan == null || plan.seed != seed) {
            plan = new Plan(seed);
            last = plan;
        }
        return plan.sites[((x >> 7) + 16) * 32 + (z >> 7) + 16];
    }

    static boolean nearSite(long seed, int x, int z) {
        for (int i = (x - 88) >> 7; i <= (x + 88) >> 7; i++) {
            for (int j = (z - 88) >> 7; j <= (z + 88) >> 7; j++) {
                TokyoCivic site = at(seed, i << 7, j << 7);
                if (site != null && max(abs(x - site.x), abs(z - site.z)) <= 88) return true;
            }
        }
        return false;
    }

    void stamp(Stamper out) {
        Column c = new Column(out);
        for (int i = 0; i < 256; i++) {
            c.u = out.chunkX * 16 + i / 16 - x;
            c.v = out.chunkZ * 16 + i % 16 - z;
            if (max(abs(c.u), abs(c.v)) > 49) continue;
            c.base = (i << 8) + 80;
            c.wear = (int) RossTerrain.mix(out.seed, x + c.u, z + c.v, 6050) & 255;
            c.column();
        }
    }

    private final class Column {

        final Stamper out;
        int u, v, base, wear;

        Column(Stamper out) {
            this.out = out;
        }

        void put(int h, Block block, int meta) {
            out.blocks[base + h] = block;
            out.metadata[base + h] = (byte) meta;
        }

        void set(int h, Block block) {
            put(h, block, 0);
        }

        void paint(int h, int color) {
            put(h, Blocks.stained_hardened_clay, color);
        }

        void fill(int from, int to, Block block) {
            for (int h = from; h <= to; h++) set(h, block);
        }

        void column() {
            set(0, abs(u) <= 3 ? Blocks.quartz_block : Blocks.stonebrick);
            if (abs(u) >= 45 && abs(u) <= 48 && abs(v) <= 44 && kind != Kind.SCHOOL && kind != Kind.STADIUM) {
                int along = Math.floorMod(v + 8, 16) - 8;
                if (abs(along) <= 2) {
                    set(0, Blocks.grass);
                    if (abs(u) == 46 && along == 0) fill(1, 6, Blocks.log);
                    if (along == 0 && abs(u) != 46) put(4, Blocks.log, 4);
                    if (abs(u) == 46 && along != 0) put(5, Blocks.log, 8);
                } else if (abs(u) == 45 && abs(along) <= 6) set(1, Blocks.wooden_slab);
            }
            switch (kind) {
                case SCHOOL -> campus();
                case HOSPITAL -> hospital();
                case MALL -> mall();
                case STADIUM -> stadium();
                case BROADCAST -> broadcast();
                case HALL, POLICE, FIRE -> services();
                case MARKET, FUEL -> retail();
            }
        }

        // Six-block storeys with alternating flights and common landings on both ends.
        void shell(int s, int t, int w, int depth, int floors, int stripe) {
            int a = abs(s), b = abs(t);
            boolean edge = a == w || b == depth;
            for (int level = 0; level < floors; level++) {
                int y = level * 6;
                set(y, edge ? Blocks.quartz_block : Blocks.stonebrick);
                if (edge) {
                    if (level == 0 && a <= 3) continue;
                    boolean pier = a == w && b == depth || (a == w ? b : a) % 6 == 0;
                    paint(y + 1, stripe);
                    for (int h = 2; h <= 4; h++) {
                        if (pier) set(y + h, Blocks.quartz_block);
                        else if ((wear + level * 29) % 256 > 10) put(y + h, Blocks.stained_glass, 9);
                        else if (h == 2) set(y + h, Blocks.iron_bars);
                    }
                    set(y + 5, Blocks.quartz_block);
                } else if (s % 7 == 0 && t % 6 == 0 && wear > 40) set(y + 5, Blocks.glowstone);
            }
            set(floors * 6, Blocks.quartz_block);
            if (edge) set(floors * 6 + 1, Blocks.stone_slab);
            if (a >= w - 7 && a <= w - 4 && b <= 5) {
                fill(floors * 6 + 1, floors * 6 + 2, Blocks.iron_block);
                if (b % 4 != 2) set(floors * 6 + 3, Blocks.iron_bars);
            }
        }

        void fireEscape(int east, int offset, int height) {
            if (u != east + 1 || abs(offset) > 2) return;
            if (offset == 0) {
                for (int y = 1; y <= height; y++) put(y, Blocks.ladder, 5);
            } else if (abs(offset) == 2) fill(1, height + 1, Blocks.iron_bars);
            else for (int y = 6; y <= height; y += 6) set(y, Blocks.iron_block);
        }

        void stairs(int s, int t, int floors) {
            if (abs(s) > 2 || t < -2 || t > 3) return;
            for (int n = 0; n < floors; n++) {
                boolean back = (n & 1) != 0;
                if (back ? s <= 0 : s >= 0) continue;
                int y = n * 6;
                fill(y + 1, y + 6, null);
                put(y + (back ? 4 - t : 3 + t), Blocks.stone_brick_stairs, back ? 3 : 2);
            }
        }

        void campus() {
            int a = abs(u), t = v + 33;
            fireEscape(44, t, 24);
            if (max(a, abs(v)) == 49 && a > 4) {
                fill(1, 2, Blocks.iron_bars);
                if (a == 5 || (u + v) % 24 == 0) {
                    fill(1, 3, Blocks.stonebrick);
                    set(4, Blocks.glowstone);
                }
            }
            if (a <= 44 && abs(t) <= 12) {
                shell(u, t, 44, 12, 4, 9);
                for (int n = 0; n < 4; n++) {
                    int y = n * 6;
                    if (a >= 7 && a < 44 && t > -12 && t <= 6) {
                        int desk = (a - 7) % 12;
                        if (desk == 0 || t == 6 && desk > 2) {
                            fill(y + 1, y + 4, Blocks.quartz_block);
                            if (t == 6) put(y + 3, Blocks.stained_glass, 7);
                        } else if (t == -10 && desk >= 2 && desk <= 10) {
                            paint(y + 2, 13);
                            paint(y + 3, 13);
                            if (desk == 5) set(y + 1, Blocks.planks);
                        } else if (desk % 3 == 2 && t >= -7 && t <= 4 && wear > 12) {
                            if ((t + 7) % 3 == 0) set(y + 1, Blocks.planks);
                            if ((t + 7) % 3 == 1) set(y + 1, Blocks.wooden_slab);
                        }
                    }
                }
                stairs(u, t, 4);
                if (a <= 5 && t >= 7) {
                    fill(25, 32, Blocks.quartz_block);
                    if (t == 12) {
                        for (int h = 25; h <= 31; h++) {
                            int d = u * u + (h - 28) * (h - 28);
                            if (d >= 8 && d <= 12 || u == 0 && h >= 28 || h == 28 && u >= -2 && u <= 0) paint(h, 15);
                        }
                    }
                }
            }
            if (id == 1 && v == -20 && a >= 10 && a <= 18) {
                for (int h = 10; h <= 18; h++) {
                    boolean numeral = (a == 12 || a == 16) && h >= 12 && h <= 16
                        || a >= 11 && a <= 17 && (h == 12 || h == 16);
                    if (numeral) set(h, Blocks.quartz_block);
                    else paint(h, 9);
                }
            }
            if (u <= -10 && u >= -44 && v >= -13 && v <= 17) {
                int s = u + 27, b = abs(v - 2);
                set(0, abs(s) == 12 || b == 10 || s == 0 ? Blocks.quartz_block : Blocks.planks);
                int h = 13 + (17 - abs(s)) / 3;
                if (abs(s) == 17 || b == 15) {
                    fill(1, h, Blocks.stonebrick);
                    if (s % 5 != 0 && v % 5 != 0) for (int i = 6; i <= 10; i++) put(i, Blocks.stained_glass, 9);
                    if (abs(s) < 3 && v > 0) fill(1, 4, null);
                }
                if (abs(s) == 13 && abs(v - 2) <= 2) {
                    set(5, Blocks.quartz_block);
                    set(6, Blocks.quartz_block);
                }
                set(h, v % 6 == 0 ? Blocks.iron_block : Blocks.quartz_block);
            }
            if (u < -9 && u >= -44 && v >= 23 && v <= 42) {
                boolean rim = u == -44 || u == -10 || v == 23 || v == 42;
                set(-2, v % 4 == 0 ? Blocks.stonebrick : Blocks.quartz_block);
                fill(-1, 0, rim ? Blocks.quartz_block : Blocks.water);
            }
            if (u >= 8 && u <= 45 && v >= -14 && v <= 43) field(u - 26, v - 14, 14, 23);
        }

        void field(int s, int t, int w, int depth) {
            int r = s * s + max(0, abs(t) - depth + w) * max(0, abs(t) - depth + w);
            if (r >= w * w && r < (w + 4) * (w + 4)) {
                if (r < (w + 1) * (w + 1)) set(0, Blocks.quartz_block);
                else paint(0, 14);
            } else set(0, t == 0 || abs(s) == w - 4 && abs(t) < depth - 7 ? Blocks.quartz_block : Blocks.grass);
            if (abs(t) == depth - 7 && abs(s) <= 4) {
                if (abs(s) == 4) fill(1, 3, Blocks.iron_bars);
                set(4, Blocks.quartz_block);
            }
        }

        void hospital() {
            int a = abs(u), t = v + 16, b = abs(t);
            fireEscape(39, t, 42);
            if (a <= 39 && b <= 20) {
                shell(u, t, 39, 20, 7, 0);
                for (int n = 0; n < 7; n++) {
                    int y = n * 6;
                    if (a < 8 || a >= 39 || b >= 20) continue;
                    int bay = (a - 8) % 10;
                    if (n == 0) {
                        if (a <= 18 && t == 10) {
                            set(1, Blocks.quartz_block);
                            if (a % 3 == 0) paint(2, 9);
                        } else if (a >= 21 && b % 4 == 2 && b < 16) set(1, Blocks.wooden_slab);
                    } else if (b >= 4) {
                        if (bay == 0 || b == 4 && bay > 2) {
                            fill(y + 1, y + 5, Blocks.quartz_block);
                            if (b == 4) put(y + 3, Blocks.stained_glass, 9);
                        } else if (n == 1 && b >= 9 && b <= 12 && abs(bay - 5) <= 1) {
                            set(y + 1, Blocks.iron_block);
                            set(y + 4, Blocks.glowstone);
                        } else if (n > 1 && (bay == 3 || bay == 7) && b >= 12 && b <= 16) {
                            put(y + 1, Blocks.wool, b == 16 ? 0 : 9);
                            if (b == 16) set(y + 2, Blocks.iron_bars);
                        }
                    }
                }
                stairs(u, t, 7);
                int pad = abs(u + 18);
                if (pad <= 10 && b <= 10) {
                    int r = pad * pad + t * t;
                    if (r >= 81 && r <= 100 || pad <= 3 && b <= 5 && (pad == 3 || t == 0)) paint(42, 14);
                    if (pad == 10 && b == 10) set(43, Blocks.glowstone);
                }
                if (u >= 13 && u <= 26 && b <= 6) {
                    if (u == 13 || u == 26 || b == 6) fill(43, 46, Blocks.stonebrick);
                    if (b <= 3 && u >= 16 && u < 23) fill(43, 50, Blocks.iron_block);
                    if (b == 0 && u == 19) {
                        fill(51, 59, Blocks.iron_bars);
                        set(60, Blocks.glowstone);
                    }
                }
            }
            if (v == 5 && a <= 6) for (int h = 21; h <= 33; h++) {
                if (a <= 1 || abs(h - 27) <= 1) paint(h, 14);
                else set(h, Blocks.quartz_block);
            }
            if (a <= 16 && v >= 5 && v <= 18) {
                set(7, Blocks.quartz_block);
                if (a == 15 && v == 17) fill(1, 6, Blocks.iron_block);
                if (v == 18) paint(6, 14);
            }
            if (v >= 21 && v <= 42 && a >= 10 && a <= 42) {
                set(0, a % 6 == 0 && v <= 34 ? Blocks.quartz_block : Blocks.stone);
                if (a >= 19 && a <= 21) TokyoStreet.vehicle(out, x + u, z + v, a - 20, v - 28, 3);
            }
        }

        void mall() {
            int a = abs(u), t = v + 5, b = abs(t);
            fireEscape(43, t, 24);
            if (a > 43 || b > 35) return;
            shell(u, t, 43, 35, 4, 1);
            if (a <= 17 && b <= 15) {
                fill(1, 23, null);
                put(24, u % 6 == 0 || t % 6 == 0 ? Blocks.iron_block : Blocks.stained_glass, 0);
                if (a <= 6 && b <= 6) {
                    set(0, Blocks.quartz_block);
                    set(1, max(a, b) == 6 ? Blocks.iron_block : Blocks.water);
                    if (a <= 1 && b <= 1) fill(1, 3, Blocks.glowstone);
                }
            }
            for (int h = 0; h < 24; h += 6) {
                if (h > 0 && (a == 18 && b <= 16 || b == 16 && a <= 18)) set(h + 1, Blocks.iron_bars);
                if (a >= 42 || b >= 34 || a <= 4 || b <= 4) continue;
                if (a >= 30 && b <= 22 || b >= 24) {
                    int d = b >= 24 ? b - 24 : a - 30;
                    int bay = (b >= 24 ? a : b) % 12;
                    if (bay == 0) fill(h + 1, h + 5, Blocks.stonebrick);
                    else if (d == 0) {
                        paint(h + 4, ((a + b) / 12 + h) % 2 == 0 ? 14 : 9);
                        if (bay < 4 || bay > 8) for (int i = 1; i <= 3; i++) put(h + i, Blocks.stained_glass, 9);
                    } else if (d % 4 == 0 && bay >= 3 && bay <= 9) {
                        set(h + 1, Blocks.planks);
                        if (wear > 90) set(h + 2, Blocks.bookshelf);
                    }
                }
            }
            if (a >= 21 && a <= 25) stairs(a - 23, t, 4);
            if (t == 35 && a <= 17) {
                for (int h = 8; h <= 11; h++) paint(h, h == 9 && u % 3 != 0 ? 4 : 14);
                set(6, Blocks.glowstone);
            }
        }

        void stadium() {
            int a = abs(u), b = abs(v);
            int r = (int) Math.sqrt(u * u + max(0, b - 12) * max(0, b - 12));
            if (r <= 26) field(u, v, 22, 34);
            if (r >= 28 && r <= 37 && min(a, b) > 4) {
                fill(1, r - 28, Blocks.stonebrick);
                paint(r - 27, (r / 3) % 2 == 0 ? 14 : 9);
            }
            if (a >= 27 && a <= 42 && b < 21) {
                if (a == 40 && v % 10 == 0) fill(1, 16, Blocks.iron_block);
                set(17, Blocks.quartz_block);
            }
            if (abs(a - 32) <= 4 && b == 32) {
                if (a == 32) fill(1, 31, Blocks.iron_bars);
                fill(32, 34, Blocks.glowstone);
            }
        }

        void broadcast() {
            int r = max(abs(u), abs(v));
            if (r > 28) return;
            if (r <= 24) shell(u, v, 24, 24, 2, 14);
            if (r <= 24) stairs(u, v, 2);
            for (int h = 13; h <= 163; h++) {
                int width = max(1, 21 - h / 6);
                if (h >= 84 && h <= 96 && r <= 14) {
                    if (h == 84 || h == 96) set(h, Blocks.quartz_block);
                    else if (r == 14) put(h, Blocks.stained_glass, 9);
                } else if (r == width && (min(abs(u), abs(v)) >= width - 1 || h % 6 == 0 || abs(u + v + h) % 8 == 0)) {
                    if ((h / 12) % 2 == 0) paint(h, 14);
                    else set(h, Blocks.quartz_block);
                }
            }
            if (r == 0) {
                fill(13, 164, Blocks.iron_block);
                set(165, Blocks.glowstone);
            }
            if (v == 0 && u == -7) fill(13, 84, Blocks.iron_block);
            if (v == 0 && u == -6) for (int h = 13; h <= 84; h++) put(h, Blocks.ladder, 5);
        }

        void services() {
            int a = abs(u), t = v + 18;
            boolean hall = kind == Kind.HALL, fire = kind == Kind.FIRE;
            int floors = hall ? 6 : fire ? 2 : 4;
            if (a <= 40 && abs(t) <= 19) {
                shell(u, t, 40, 19, floors, hall ? 0 : fire ? 14 : 11);
                stairs(u, t, floors);
                if (a > 7 && a < 40 && abs(t) < 19) {
                    for (int n = 0; n < floors; n++) {
                        int h = n * 6;
                        if (kind == Kind.POLICE && n == 0 && t < -4) {
                            if (a % 7 == 0 || t == -5 && a % 7 != 3) fill(1, 5, Blocks.iron_bars);
                            else if (t == -16) set(1, Blocks.wooden_slab);
                        } else if (a % 6 == 0 && t % 5 == 0) {
                            set(h + 1, Blocks.planks);
                            set(h + 2, Blocks.wooden_slab);
                        } else if (t == -18 && a % 6 != 0) fill(h + 1, h + 3, Blocks.bookshelf);
                    }
                }
            }
            if (hall && v >= 2 && v <= 14 && a <= 32) {
                if (v == 12 && u % 6 == 0 && a > 3) fill(1, 12, Blocks.quartz_block);
                set(13, Blocks.quartz_block);
                if (v == 14) paint(12, 11);
            }
            if (fire && v >= 9 && v <= 33 && a >= 6 && a <= 40) {
                int bay = (a - 6) % 11;
                if (bay == 0 || v == 9 || a == 40) fill(1, 8, Blocks.stonebrick);
                else if (a < 39) TokyoStreet.vehicle(out, x + u, z + v, bay - 5, v - 26, 4);
                paint(9, 14);
            }
            if (v >= 19 && v <= 38 && a >= 9 && a <= 40 && !fire) {
                set(0, a % 7 == 0 ? Blocks.quartz_block : Blocks.stone);
                if (a < 25) TokyoStreet.vehicle(out, x + u, z + v, a - 17, v - 28, hall ? 0 : 5);
            }
        }

        void retail() {
            int a = abs(u), t = v + 19;
            boolean fuel = kind == Kind.FUEL;
            if (a <= 26 && abs(t) <= 16) {
                shell(u, t, 26, 16, 1, 9);
                if (a >= 6 && a < 23 && abs(t) <= 10 && t % 5 == 0) {
                    set(1, Blocks.planks);
                    if (wear > 55) set(2, Blocks.bookshelf);
                }
                if (a >= 5 && a <= 23 && t == -15) {
                    fill(1, 3, Blocks.iron_block);
                    put(2, Blocks.stained_glass, 9);
                }
                if (a >= 5 && a <= 12 && t == 13) {
                    set(1, Blocks.quartz_block);
                    if (a == 6) paint(2, 15);
                }
            }
            if (a <= 27 && v >= -3 && v <= 1) {
                paint(6, 9);
                paint(7, 1);
                if (v == 1 && u % 5 == 0) set(5, Blocks.glowstone);
            }
            if (v >= 6 && v <= 39 && a <= 42) {
                set(0, a > 24 && a % 6 == 0 ? Blocks.quartz_block : Blocks.stone);
                if (fuel && a <= 22 && v >= 9 && v <= 33) {
                    if (a == 11 && (v == 14 || v == 28)) fill(1, 7, Blocks.iron_block);
                    if (a >= 9 && a <= 13 && v == 21) {
                        fill(1, 3, Blocks.quartz_block);
                        paint(2, 14);
                    }
                    set(8, Blocks.quartz_block);
                    paint(9, 14);
                } else if (!fuel && a >= 10 && a <= 20 && v >= 12 && v <= 30) {
                    if (a == 10 || a == 20 || v == 12) fill(1, 4, Blocks.stonebrick);
                    if (a == 11 || a == 19) set(1, Blocks.wooden_slab);
                    if (v == 13 && a % 3 == 0) fill(1, 3, Blocks.bookshelf);
                    paint(5, (u & 2) == 0 ? 14 : 4);
                }
                if (a > 24) TokyoStreet.vehicle(out, x + u, z + v, a - 33, v - 21, u < 0 ? 0 : 2);
            }
        }
    }
}
