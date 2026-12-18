package com.newmaa.othtech.common.dimensions.structure.ross123b;

import java.util.Arrays;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;

import com.newmaa.othtech.common.blocks.fluids.RossFluids;
import com.newmaa.othtech.common.dimensions.RegisterDimensions;
import com.newmaa.othtech.common.dimensions.dogma.CentralDogmaPassage;
import com.newmaa.othtech.common.dimensions.dogma.CentralDogmaTransit;
import com.newmaa.othtech.common.dimensions.geofront.NervMachineSite;

import cpw.mods.fml.common.registry.GameRegistry;
import gregtech.api.GregTechAPI;

/** Chunk-local construction of the GeoFront pyramid. Coordinates below refer to blocks, not player feet. */
public final class NervHeadquarters {

    public static final int FLOOR_Y = RossTerrain.HQ_FLOOR;
    public static final int MACHINE_Y = FLOOR_Y + 1;
    public static final int TOP_Y = RossTerrain.HQ_TOP;
    private static final int HALF = RossTerrain.HQ_HALF;

    // Redstone pixels from nervvvv.schematic, north elevation as seen from the approach (east on the left).
    private static final String[] EMBLEM = { "......................##........", "...............############.....",
        "..............############......", ".............############.......", ".......##....###############....",
        "........#....#################..", ".........#...##################.", "..........#..##################.",
        "...........#####################", "............####################", "###...##################........",
        "..##...#...#.#############......", "..###..#...#..##############....", "..#.#..#...#...##############...",
        "..#.##.#...##################...", "..#..###...#.....############...", "..#...##...#......###########...",
        "..#....#...#....#..###########..", "####..###.#######...##########..", ".....................#########..",
        ".............#####...#########..", ".............#...##..#########..", ".............#...##...#.#######.",
        ".............#..##....#..######.", ".............####......#.#####..", ".............#..##.....#.#.###..",
        ".............#...##....##...##..", ".............#....##....#....##.", "..............................#." };

    private final Block[] blocks;
    private final byte[] metadata;
    private final Block laboratory = chiselBlock("laboratoryblock", Blocks.quartz_block);
    private final Block factory = chiselBlock("factoryblock", Blocks.stonebrick);
    private final int factoryMeta = factory == Blocks.stonebrick ? 0 : 6;
    private final Block casing;
    private int column;

    private NervHeadquarters(Block[] blocks, byte[] metadata, boolean standalone) {
        casing = standalone || GregTechAPI.sBlockCasings2 == null ? Blocks.iron_block : GregTechAPI.sBlockCasings2;
        this.blocks = blocks;
        this.metadata = metadata;
    }

    public static boolean intersects(int chunkX, int chunkZ) {
        int limit = HALF / 16;
        return chunkX >= -limit && chunkX < limit && chunkZ >= -limit && chunkZ < limit;
    }

    public static void stamp(Block[] blocks, byte[] metadata, int chunkX, int chunkZ, long seed) {
        if (!intersects(chunkX, chunkZ)) return;
        stampShell(blocks, metadata, chunkX, chunkZ, HALF);
    }

    // The independent world uses fixed service pads, never the old city's lot generator.
    static void stampGeoFront(Block[] blocks, byte[] metadata, int chunkX, int chunkZ) {
        int limit = RossTerrain.NEW_HQ_HALF / 16;
        if (chunkX < -limit || chunkX >= limit || chunkZ < -limit || chunkZ >= limit) return;
        stampShell(blocks, metadata, chunkX, chunkZ, RossTerrain.NEW_HQ_HALF);
        for (NervMachineSite site : NervMachineSite.inChunk(RegisterDimensions.GEOFRONT_ID, chunkX, chunkZ)) {
            int p = ((site.x & 15) << 12) | ((site.z & 15) << 8) | site.y;
            if (blocks[p] != null) continue;
            blocks[p] = Blocks.stained_hardened_clay;
            metadata[p] = NervMachineSite.PAD_META;
        }
    }

    private static void stampShell(Block[] blocks, byte[] metadata, int chunkX, int chunkZ, int half) {
        NervHeadquarters hq = new NervHeadquarters(blocks, metadata, half != HALF);
        for (int i = 0; i < 256; i++) {
            hq.column = i * 256;
            int x = (chunkX << 4) + (i >> 4);
            int z = (chunkZ << 4) + (i & 15);
            hq.build(x, z, half);
        }
        // Owns the entire overlap, including the open eastern mouth and the marker blocks.
        CentralDogmaPassage.stamp(blocks, metadata, chunkX, chunkZ, false);
    }

    private void build(int x, int z, int half) {
        // Reflect around the half-block centre: the base is [-half,half-1] and the tip is [-1,0].
        int u = x < 0 ? -x - 1 : x;
        int v = z < 0 ? -z - 1 : z;
        int top = FLOOR_Y + half - 1 - Math.max(u, v);
        boolean standalone = half != HALF;
        int ax = Math.abs(x), az = Math.abs(z);
        int radius = Math.max(ax, az);
        // Never erase the suspended city, vault ceiling or surface above this particular slope.
        fill(FLOOR_Y + 1, top, null, 0);
        put(FLOOR_Y, Blocks.stonebrick, 0);
        if (top >= FLOOR_Y + 2) put(top - 1, Blocks.stonebrick, 0);
        if (radius <= 94) {
            deck(x, z, ax, az, radius);
            if (radius <= 48) atrium(x, z, ax, az, radius);
            if (ax >= 46 && ax <= 90) wings(x, z, ax, az);
            if (z >= 52 && z <= 88 && ax <= 39) archive(x, z, ax);
            if (x <= -48 && x >= -87 && z >= 47 && z <= 80) reservoir(x, z);
        }
        if (standalone && radius >= 95 && radius <= 165) concourse(x, z, ax, az, radius);
        if (z <= -89 && ax <= 9 && (!standalone || z <= -165 || z >= -94)) northGate(x, z, ax, top);
        // The slit glazing beside the entrance looks into a lit recess, not the service void.
        if (standalone && ax == 8 && z <= -165) {
            fill(17, Math.min(top - 2, 24), factory, factoryMeta);
            if (top >= 23 && z % 4 == 0) put(21, Blocks.glowstone, 0);
        }
        if (z >= -88 && z <= -41 && ax <= 36) lobby(x, z, ax);
        if (radius <= 70) galleries(x, z, ax, radius);
        if (standalone && radius <= 94) encloseCore(x, z, ax, az, radius);
        if (standalone && ax >= 43 && ax <= 84 && z >= -59 && z <= -20) serviceBench(x, z, ax);
        if (ax >= 23 && ax <= 31 && z >= -34 && z <= -19) stairs(ax, z);
        if (ax >= 12 && ax <= 20 && z >= -33 && z <= -25) lift(x, ax, z);
        if (radius <= 34) office(x, z, ax, radius, top);
        if (radius <= 14 && (ax == 5 || az == 5) && (radius == 5 || ax == az || x == 0 || z == 0)) {
            fill(110, top - 2, factory, factoryMeta);
        }
        if (Math.abs(z - CentralDogmaTransit.Z) <= 5) {
            if (x > CentralDogmaTransit.EAST && x <= -32) descent(x, z);
            if (x == CentralDogmaTransit.WEST - 1)
                fill(CentralDogmaTransit.TOP - 1, CentralDogmaTransit.TOP + 6, Blocks.stonebrick, 0);
        }
        // Finish the slope last so the gate lining and interior supports cannot show through the white skin.
        if (z < 0 && ax <= 6 && top < 25) return;
        // Rotate the artwork only. The bridge and entrance still meet the north slope.
        boolean emblem = standalone ? x >= 0 && u >= v && emblemPixel(z, top - FLOOR_Y, half)
            : z < 0 && v >= u && emblemPixel(x, top - FLOOR_Y, half);
        put(top, emblem ? Blocks.redstone_block : Blocks.quartz_block, 0);
    }

    private static boolean emblemPixel(int x, int rise, int half) {
        // Sample block centres against the original 99-wide, 50-high shell, not its old 4x enlargement.
        int row = 37 - (2 * rise + 1) * 50 / (2 * half);
        int col = 64 - (2 * (x + half) + 1) * 99 / (4 * half);
        return emblemAt(col, row);
    }

    static boolean emblemAt(int col, int row) {
        return row >= 0 && row < EMBLEM.length
            && col >= 0
            && col < EMBLEM[row].length()
            && EMBLEM[row].charAt(col) == '#';
    }

    // Two enclosed circulation decks. Each side uses the same radial and tangential coordinates;
    // the square corners get their own rooms rather than diagonal seams between rotated modules.
    private void concourse(int x, int z, int ax, int az, int r) {
        int t = Math.min(ax, az);
        boolean north = z < 0 && az > ax;
        boolean stairs = north && ax >= 12 && ax <= 20 && z >= -140 && z <= -129;
        boolean lobby = north && ax < 38 && r >= 104 && r <= 130;
        int side = north ? 0 : ax > az ? (x > 0 ? 1 : 3) : 2;
        for (int level = 0; level < 2; level++) {
            int floor = 16 + level * 12;
            int roof = level == 0 ? 28 : 38;
            int color = level == 0 ? (side == 1 ? 4 : side == 3 ? 13 : 11) : (side == 2 ? 14 : 9);
            int offset = Math.min(Math.abs(r - 99), Math.abs(r - 137));
            boolean marking = offset == 3 || t == 6 || t == 99 || t == 137;
            boolean light = (offset == 2 || t == 4 || t == 97 || t == 135) && (x + z) % 8 != 0;
            put(floor, marking ? Blocks.stained_hardened_clay : Blocks.stonebrick, marking ? color : 0);
            if (level == 1) put(roof, laboratory, 0);
            if (r == 165 || r == 95 && level == 1) {
                boolean gate = level == 0 && north && ax <= 6;
                fill(gate ? 25 : floor + 1, roof - 1, laboratory, 0);
                if (!gate) {
                    put(floor + 3, Blocks.stained_hardened_clay, color);
                    if (t % 8 == 0) fill(floor + 4, floor + 6, Blocks.glowstone, 0);
                }
                continue;
            }
            // Independent suspended ceilings allow the deck above to use different floor finishes.
            put(
                roof - 1,
                light ? Blocks.glowstone : t % 8 == 0 ? factory : laboratory,
                !light && t % 8 == 0 ? factoryMeta : 0);
            // Recessed transoms and paired low lights break up long runs without blocking headroom.
            if ((offset <= 4 && t % 12 == 0 || t <= 9 && r % 12 == 0) && !stairs) {
                put(roof - 2, offset == 3 || t == 5 ? Blocks.glowstone : factory, 0);
            }
            if ((offset == 3 || t == 6) && (x + z) % 8 == 0) put(floor, Blocks.glowstone, 0);
            if (north && t <= 3 && r >= 96 && (r + t) % 16 == 0) {
                put(floor, t == 0 ? Blocks.glowstone : Blocks.quartz_block, 0);
            }
            if (r >= 104 && r <= 130 && !lobby) {
                if (t >= 104) corner(ax, az, 104, 130, floor, roof - 1, color);
                else if (t >= 10 && t <= 94) {
                    suite(t - 10, 28, r - 104, 26, floor, roof - 1, color, side + level * 2 + (t - 10) / 28);
                }
            } else if (r >= 143) {
                if (t >= 143) corner(ax, az, 143, 165, floor, roof - 1, color);
                else if (t >= 10 && t <= 130) {
                    suite(t - 10, 24, r - 143, 22, floor, roof - 1, color, side + level * 2 + 1 + (t - 10) / 24);
                }
            }
            if (north && ax == 38 && r >= 104 && r <= 130) partition(floor, roof - 1, color, false);
            if (lobby && ax == 28 && (r == 108 || r == 126)) {
                fill(floor + 1, roof - 1, Blocks.quartz_block, 2);
                put(floor + 3, Blocks.stained_hardened_clay, 14);
                put(floor + 7, Blocks.glowstone, 0);
            }
            if (lobby && ax >= 24 && ax <= 31 && r >= 114 && r <= 120) {
                if (r == 114 || ax == 31 || r == 120 && ax >= 28) {
                    put(floor + 1, factory, factoryMeta);
                    put(floor + 2, Blocks.stone_slab, 0);
                    if (r == 114 && ax % 3 == 0) put(floor + 3, Blocks.stained_glass, 9);
                }
                if (r == 117 && ax == 27) put(floor + 1, Blocks.stone_brick_stairs, 2);
            }
        }
        if (stairs) {
            int h = z + 141;
            boolean rail = ax == 12 || ax == 20;
            fill(17, 29, null, 0);
            put(16 + h, rail ? Blocks.quartz_block : Blocks.stone_brick_stairs, rail ? 0 : 2);
            if (rail) {
                fill(17 + h, 29, Blocks.stained_glass, 8);
                put(29, h % 4 == 0 ? Blocks.glowstone : Blocks.iron_bars, 0);
            }
        }
        if (north && z == -141 && ax >= 12 && ax <= 20) put(29, Blocks.iron_bars, 0);
    }

    // Keep the atrium, stair landings and security bridge clear. Seal the
    // unused wedge outside the occupied floors with vertical walls, never with the sloping skin.
    private void encloseCore(int x, int z, int ax, int az, int r) {
        boolean hall = z <= -41 && z >= -88 && ax <= 36;
        boolean ramp = x >= 41 && x <= 48 && z >= -43 && z <= 9;
        if (r >= 41 && !hall && !ramp) {
            boolean lamp = (ax == 43 || az == 45 || ax == 93 || az == 92 || ax % 12 == 6 && az % 12 == 6);
            put(27, lamp ? Blocks.glowstone : laboratory, 0);
        }
        if (r == 71 && !hall) fill(28, 86, laboratory, 0);
        if (r == 71 && hall) fill(39, 86, laboratory, 0);
        if (hall && ax == 36 && z <= -72) fill(27, 37, laboratory, 0);
        if (z == -88 && ax <= 7) fill(25, 37, laboratory, 0);
        if (r == 40 && ax >= 6 && az >= 6) {
            for (int y = 46; y <= 76; y += 10) {
                if (z == -40 && ax >= 23 && ax <= 31 || ax == 40 && az >= 24 && az <= 28) {
                    put(y + 1, null, 0);
                    fill(y + 6, y + 9, laboratory, 0);
                    put(y + 5, Blocks.glowstone, 0);
                } else partition(y, y + 10, y == 76 ? 14 : 9, (x + z) % 6 != 0);
            }
        } else if (r == 40) put(77, null, 0);
        if (r <= 70 && r > 34) put(86, laboratory, 0);
        if (r < 41 || r > 70) return;
        int t = Math.min(ax, az);
        for (int y = 36; y <= 76; y += 10) {
            if (y == 36 && hall && z < -52) continue;
            if (y == 36 && hall && z <= -41) {
                // Extend the overhead lobby window band; keep two full blocks over the balcony.
                put(38, null, 0);
                put(39, z == -46 ? Blocks.glowstone : laboratory, 0);
            }
            if (r >= 44 || y == 76) {
                put(y, r == 46 ? Blocks.stained_hardened_clay : Blocks.stonebrick, r == 46 ? 9 : 0);
                put(y + 1, null, 0);
            }
            if (y == 36 && r == 44 && !(ax == 44 && z <= -23 && z >= -31)) {
                put(y + 1, Blocks.iron_bars, 0);
            }
            if (y == 36 && r >= 45 && (z == -52 && ax <= 36 || ax == 37 && z < -52)) {
                put(y + 1, Blocks.iron_bars, 0);
            }
            int color = y == 36 ? 13 : y == 46 ? 4 : y == 56 ? 11 : y == 66 ? 9 : 14;
            if (r >= 45) put(y + 9, r == 47 || t == 3 ? Blocks.glowstone : laboratory, 0);
            if (r < 50 || y == 36 && z < 0 && az > ax && ax < 50) continue;
            if (t >= 50) corner(ax, az, 50, 70, y, y + 9, color);
            else if (t >= 6 && t <= 46) {
                int use = y == 36 ? 1 : y == 46 ? 2 : y == 56 ? 0 : y == 66 ? 3 : 4;
                suite(t - 6, 20, r - 50, 20, y, y + 9, color, use);
            }
        }
    }

    private void partition(int floor, int ceiling, int color, boolean glass) {
        fill(floor + 1, ceiling - 1, laboratory, 0);
        put(floor + 1, factory, factoryMeta);
        put(floor + 5, Blocks.stained_hardened_clay, color);
        if (glass) fill(floor + 2, floor + 4, Blocks.stained_glass, 8);
    }

    private void corner(int ax, int az, int first, int last, int floor, int ceiling, int color) {
        int width = last - first;
        suite(ax - first, width, az - first, width, floor, ceiling, color, 3);
    }

    // Each bay faces a circulation loop. Shared end walls have no windows into another department.
    private void suite(int along, int width, int depth, int length, int floor, int ceiling, int color, int use) {
        int u = along % width;
        int a = Math.abs(u - width / 2);
        int b = Math.abs(depth - length / 2);
        if (u == 0 || depth == length || depth == 0 && a > 2) {
            partition(floor, ceiling, color, depth == 0 && a >= 5 && u >= 2 && u <= width - 2);
            if (depth == 0 && a == 3) fill(floor + 1, floor + 5, Blocks.iron_block, 0);
            return;
        }
        if (depth == 0) {
            fill(floor + 6, ceiling - 1, laboratory, 0);
            put(floor + 5, Blocks.glowstone, 0);
            // Colour-coded header; green recovery rooms have a white cross above the opening.
            boolean recovery = use % 6 == 1;
            fill(floor + 6, floor + 8, Blocks.stained_hardened_clay, recovery ? 13 : color);
            if (recovery && a == 0) fill(floor + 6, floor + 8, Blocks.quartz_block, 0);
            if (recovery && a == 1) put(floor + 7, Blocks.quartz_block, 0);
            put(floor, Blocks.stained_hardened_clay, color);
            return;
        }
        boolean lamp = (a == 4 && depth >= 3 && depth <= length - 3) || (depth == 2 && a < 3);
        put(ceiling, lamp ? Blocks.glowstone : laboratory, 0);
        put(floor, depth == 1 || u == 1 || u == width - 1 ? Blocks.stonebrick : laboratory, 0);
        int y = floor + 1;
        switch (use % 6) {
            case 0: // Briefing room, two long rows of seats and a wall display.
                if (a <= 2 && b <= 5) {
                    if (a == 2 && b == 5) put(y, factory, factoryMeta);
                    put(y + 1, Blocks.stone_slab, 0);
                }
                if (a == 4 && b <= 5 && b % 2 == 0) put(y, Blocks.quartz_block, 0);
                if (depth == length - 1 && a <= 6) {
                    fill(y + 1, y + 5, Blocks.stained_hardened_clay, 15);
                    if (a < 6) fill(y + 2, y + 4, Blocks.stained_glass, 9);
                }
                break;
            case 1: // Recovery bays, pillows, drip stands and privacy dividers.
                if (a >= 4 && a <= 7 && b % 6 <= 1 && b <= 7) {
                    put(y, a == 7 ? Blocks.quartz_block : Blocks.stained_hardened_clay, a == 7 ? 0 : 9);
                    if (a == 7 && b % 6 == 0) {
                        fill(y + 1, y + 3, Blocks.iron_bars, 0);
                        put(y + 4, Blocks.glowstone, 0);
                    }
                }
                if (a >= 5 && b == 3) fill(y, y + 3, Blocks.stained_glass, 3);
                break;
            case 2: // Wet lab with instrument benches and glass specimen columns.
                if (a >= 3 && a <= 6 && b <= 6) {
                    put(y, Blocks.iron_block, 0);
                    if (a == 5 && b % 4 == 0) {
                        fill(y + 1, y + 3, Blocks.stained_glass, 1);
                        put(y + 4, Blocks.glowstone, 0);
                    }
                }
                break;
            case 3: // Compact archive stacks with a central passage.
                if (a >= 3 && a <= 8 && b <= 7 && b % 4 == 0) fill(y, y + 3, Blocks.bookshelf, 0);
                break;
            case 4: // Service cabinets and caged bus bars.
                if (a >= 4 && a <= 7 && b <= 6 && b % 4 != 3) {
                    fill(y, y + 3, a == 4 ? Blocks.iron_bars : casing, 0);
                    put(y + 4, b % 4 == 0 ? Blocks.glowstone : factory, 0);
                }
                break;
            default: // Staff mess: paired benches with a service counter at the rear.
                if (a >= 3 && a <= 7 && b <= 6 && b % 6 <= 1) put(y, Blocks.stone_slab, 0);
                if (a >= 3 && a <= 7 && b == 3) put(y, Blocks.planks, 0);
                if (depth == length - 2 && a <= 6) put(y, Blocks.iron_block, 0);
        }
    }

    private void deck(int x, int z, int ax, int az, int radius) {
        boolean axis = ax <= 5 || az <= 5;
        boolean lane = ax == 5 || az == 5 || radius == 44 || radius == 91;
        if (lane && (x + z) % 8 == 0 || ax % 12 == 6 && az % 12 == 6) {
            put(FLOOR_Y, Blocks.glowstone, 0);
        } else if (lane) {
            put(FLOOR_Y, Blocks.stained_hardened_clay, 14);
        } else if (axis || radius <= 39) {
            put(FLOOR_Y, laboratory, 0);
        } else if (x % 8 == 0 || z % 8 == 0) {
            put(FLOOR_Y, factory, factoryMeta);
        }
        // Four segmented structural rings follow the slope; the central well stays open above the office.
        if (radius >= 32 && radius <= 80 && radius % 16 == 0) {
            int beam = TOP_Y - radius - 3;
            put(beam, (x + z) % 16 == 0 ? Blocks.glowstone : factory, (x + z) % 16 == 0 ? 0 : factoryMeta);
            if (ax == az) fill(FLOOR_Y + 1, beam - 1, Blocks.stonebrick, 0);
        }
    }

    private void northGate(int x, int z, int ax, int top) {
        // The cut starts at the north base itself. No canopy projects above the pyramid silhouette.
        if (ax <= 6) {
            fill(FLOOR_Y + 1, Math.min(top, 24), null, 0);
            put(FLOOR_Y, ax == 6 ? Blocks.stained_hardened_clay : Blocks.stonebrick, ax == 6 ? 14 : 0);
            if (top >= 25) put(25, z % 8 == 0 ? Blocks.glowstone : Blocks.stonebrick, 0);
            if (x == CentralDogmaTransit.SAFE_X && z == CentralDogmaTransit.SAFE_Z) put(FLOOR_Y, Blocks.lapis_block, 0);
        } else if (ax == 7 && z < -50) {
            fill(17, Math.min(25, top), factory, factoryMeta);
            if (top >= 23 && z % 8 != 0) fill(19, 22, Blocks.stained_glass, 8);
            if (top >= 21 && z % 8 == 0) put(21, Blocks.glowstone, 0);
        }
    }

    // Keep a straight evacuation lane through the two checkpoint islands and the stopped walkways.
    private void lobby(int x, int z, int ax) {
        int lane = Math.abs(ax - 17);
        boolean strip = lane == 3 || ax == 5;
        put(
            16,
            strip ? Blocks.stained_hardened_clay : lane < 3 ? factory : laboratory,
            strip ? 11 : lane < 3 ? factoryMeta : 0);
        if (x == CentralDogmaTransit.SAFE_X && z == CentralDogmaTransit.SAFE_Z) put(16, Blocks.lapis_block, 0);
        if (ax == 36 || z == -88 && ax > 7) {
            if (ax == 36 && (z >= -78 && z <= -72 || z >= -49 && z <= -44)) return;
            fill(17, 37, laboratory, 0);
            if (z % 6 != 0 && ax == 36) fill(20, 32, Blocks.stained_glass, 8);
            if (ax == 36 && z % 6 == 0) fill(21, 34, Blocks.glowstone, 0);
        }
        if (z >= -82 && z <= -78 && ax >= 7 && ax <= 12) {
            put(17, factory, factoryMeta);
            if (z == -82 || ax == 12) put(18, Blocks.quartz_block, 0);
            if (z == -82 && ax == 9) put(19, Blocks.stained_glass, 9);
        }
        if (z >= -73 && z <= -59 && lane == 3) put(17, Blocks.iron_bars, 0);
        if (ax == 27 && (z == -80 || z == -56 || z == -44)) fill(17, 37, factory, factoryMeta);
        if (z <= -53) {
            boolean lamp = (ax == 5 || lane == 3) && z % 12 != 0;
            put(38, lamp ? Blocks.glowstone : z % 8 == 0 ? Blocks.iron_block : laboratory, 0);
        }
    }

    // Lofted rings leave the atrium below and a light well in the middle.
    private void galleries(int x, int z, int ax, int radius) {
        if (z >= -58 && z <= -52 && ax <= 35 || ax >= 32 && ax <= 35 && z > -52 && z <= -33) {
            put(26, Blocks.stonebrick, 0);
            // Two doorways under the Y=29 transfer balcony.
            if (z == -40 && (ax == 33 || ax == 34)) fill(27, 28, null, 0);
            boolean railing = z == -58 || z == -52 && ax < 32 || ax == 32 && z > -52 && z < -34 || ax == 35;
            if (railing) put(27, Blocks.iron_bars, 0);
        }
        for (int y = 26; y <= 76; y += 10) {
            int outer = Math.min(70, 116 - y);
            if (radius > outer) break;
            if (y == 26 && !(ax >= 22 && ax <= 35 && z >= -33 && z <= -16)) continue;
            if (y == 36 && radius < 44 && !(ax >= 22 && z <= -16)) continue;
            if (y == 46 && radius < 23 || y >= 56 && radius < 18) continue;
            if (y == 36 && z < -52 && ax <= 36) continue;
            int inner = y == 46 ? 23 : 18;
            boolean light = (radius == outer - 3 || radius == inner + 2) && (x + z) % 4 != 0;
            int color = y == 36 ? 13 : y == 46 ? 4 : y == 76 ? 14 : 11;
            put(
                y,
                light ? Blocks.glowstone : radius == outer - 4 ? Blocks.stained_hardened_clay : Blocks.stonebrick,
                radius == outer - 4 ? color : 0);
            boolean edge = y == 26 ? ax == 22 || ax == 35 && z > -33 || z == -16
                : y == 36
                    ? radius == 44 && !(ax >= 22 && z <= -16) || ax == 22 && z <= -16 && z >= -44
                        || z == -16 && ax <= 44
                        || z == -52 && ax <= 37
                        || ax == 37 && z < -52
                    : radius == inner;
            if (radius == outer || edge) {
                put(y + 1, Blocks.iron_bars, 0);
            }
        }
    }

    // Seven 10-block flights; a full three-block landing at each turn. No teleports or moving blocks.
    private void stairs(int ax, int z) {
        fill(17, 90, null, 0);
        if (z > -32 && z < -21 && (ax == 23 || ax == 31)) {
            fill(17, 90, Blocks.stained_glass, 8);
            return;
        }
        boolean north = z <= -32;
        boolean landing = north || z >= -21;
        for (int level = 0; level <= 7; level++) {
            int floor = 16 + level * 10;
            boolean forward = level % 2 == 0;
            if (landing) {
                if (north != forward && level > 0) {
                    put(floor, Blocks.quartz_block, 0);
                    if (z == -32 || z == -21) put(floor + 1, Blocks.iron_bars, 0);
                } else if (north == forward) {
                    put(floor, Blocks.quartz_block, 0);
                    if (z == -34 || level < 7 && z == -19) {
                        put(floor + 1, Blocks.iron_bars, 0);
                        if (ax == 27) put(floor + 2, Blocks.glowstone, 0);
                    }
                    if ((z == -32 || z == -21) && (ax == 27 || level == 7 && ax > 27)) {
                        put(floor + 1, Blocks.iron_bars, 0);
                    }
                }
                if (level == 3 && ax == 23 && !north) put(floor + 1, Blocks.iron_bars, 0);
                if (level == 1 && z == -34) put(floor + 1, Blocks.iron_bars, 0);
            } else if (level < 7) {
                int step = floor + (forward ? z + 32 : -21 - z);
                if (ax == 27) {
                    put(step, Blocks.stonebrick, 0);
                    put(step + 1, Blocks.iron_bars, 0);
                } else if (forward ? ax < 27 : ax > 27) {
                    put(step, Blocks.stone_brick_stairs, forward ? 2 : 3);
                }
            }
        }
    }

    private void lift(int x, int ax, int z) {
        int side = Math.abs(ax - 16);
        int depth = Math.abs(z + 29);
        int car = x < 0 ? 16 : 86;
        fill(17, 91, null, 0);
        put(16, Blocks.iron_block, 0);
        put(92, factory, factoryMeta);
        if (side == 4 || depth == 4) {
            boolean frame = side == 4 && depth == 4;
            fill(17, 91, frame ? Blocks.iron_block : Blocks.stained_glass, frame ? 0 : 7);
            for (int y = 16; y <= 86; y += 10) {
                put(y, Blocks.iron_block, 0);
                if (z == -25 && side <= 1) {
                    if (y == car) fill(y + 1, y + 4, null, 0);
                    else fill(y + 1, y + 4, factory, factoryMeta);
                    put(y + 5, Blocks.glowstone, 0);
                }
            }
        } else {
            put(car, laboratory, 0);
            put(car + 5, side == 0 ? Blocks.glowstone : laboratory, 0);
            if (depth == 0 && side == 1) fill(car + 6, 91, Blocks.iron_bars, 0);
        }
    }

    // Ten sephiroth and their 22 links, rasterised once for the flat centre of the ceiling.
    private static final byte[][] TREE = tree();

    private static byte[][] tree() {
        byte[][] map = new byte[33][33];
        int[][] nodes = { { 0, -14 }, { -9, -10 }, { 9, -10 }, { -9, -3 }, { 9, -3 }, { 0, 0 }, { -9, 5 }, { 9, 5 },
            { 0, 8 }, { 0, 14 } };
        String[] links = { "125", "235", "45", "456", "57", "678", "789", "89", "9" };
        for (int i = 0; i < links.length; i++) {
            for (char digit : links[i].toCharArray()) {
                int[] a = nodes[i], b = nodes[digit - '0'];
                for (int t = 0; t <= 32; t++) {
                    int x = a[0] + Math.round((b[0] - a[0]) * t / 32f);
                    int z = a[1] + Math.round((b[1] - a[1]) * t / 32f);
                    map[x + 16][z + 16] = 1;
                }
            }
        }
        for (int[] node : nodes) {
            for (int x = -2; x <= 2; x++) {
                for (int z = -2; z <= 2; z++) {
                    int r = x * x + z * z;
                    if (r <= 4) map[node[0] + x + 16][node[1] + z + 16] = (byte) (r == 0 ? 2 : r == 1 ? 0 : 1);
                }
            }
        }
        return map;
    }

    private static boolean track(int x, int z, int r) {
        return Math.abs(x * x + z * z - r * r) <= r;
    }

    private void office(int x, int z, int ax, int radius, int top) {
        int ceiling = Math.min(109, top - 2);
        boolean shaft = ax >= 12 && ax <= 20 && z >= -33 && z <= -25;
        boolean flight = ax >= 23 && ax <= 31 && z >= -34 && z <= -19;
        if (flight && z == -34) fill(87, ceiling, Blocks.stained_hardened_clay, 11);
        if (!shaft && !flight) {
            fill(87, ceiling - 1, null, 0);
            boolean trace = track(x + 12, z - 2, 17) || track(x - 11, z + 7, 16)
                || track(x - 5, z - 3, 8)
                || track(x + 2, z + 12, 5)
                || track(x - 11, z + 7, 12)
                || x * 2 == z + 3;
            if (radius == 32 && (x + z) % 8 == 0) put(86, Blocks.glowstone, 0);
            else put(86, Blocks.stained_hardened_clay, trace ? 9 : 15);
            if (radius == 34) fill(87, ceiling, Blocks.stained_hardened_clay, 11);
        }
        int mark = radius <= 16 ? TREE[x + 16][z + 16] : 0;
        put(
            ceiling,
            mark == 2 ? Blocks.glowstone : mark == 1 ? Blocks.quartz_block : Blocks.stained_hardened_clay,
            mark == 0 ? 11 : 0);
        if (ax <= 8 && z >= 13 && z <= 15) {
            if (ax == 7 || z == 15) put(87, factory, factoryMeta);
            put(88, Blocks.stone_slab, 8);
            if (z == 14 && ax == 3) put(89, Blocks.stained_glass, 9);
        }
        if (ax == 3 && z == 17) put(87, Blocks.stone_brick_stairs, 2);
    }

    private void atrium(int x, int z, int ax, int az, int radius) {
        // The purple inlay turns west at the B1 ramp. Leave the central crossing clear.
        if (x == 0 && z >= -40 && z <= CentralDogmaTransit.Z || z == CentralDogmaTransit.Z && x < 0 && x > -32) {
            put(FLOOR_Y, Blocks.stained_hardened_clay, 10);
        }
        if (ax == 12 && (az >= 7 && az <= 13 || az >= 21 && az <= 27)) {
            put(17, Blocks.stone_brick_stairs, x < 0 ? 1 : 0);
        }
        // A glazed perimeter with four doors, high ring balcony and a suspended security office.
        if (radius == 40 && ax > 6 && az > 6) wall(x, z, 29);
        if (radius >= 34 && radius <= 40) {
            put(29, (x + z) % 12 == 0 ? Blocks.glowstone : Blocks.stonebrick, 0);
            if ((radius == 34 || radius == 40) && !(x > 0 && z >= -4 && z <= 8)) put(30, Blocks.iron_bars, 0);
        }
        if ((ax == 18 && az == 18) || (ax == 18 && z == 0) || (ax == 10 && z == -18)) {
            fill(17, 36, Blocks.stonebrick, 0);
        }
        if (radius <= 21) {
            put(37, radius >= 19 ? Blocks.stonebrick : laboratory, 0);
            if (radius == 21 && !(x == 21 && az <= 3)) {
                fill(38, 46, Blocks.stonebrick, 0);
                if ((x + z) % 7 != 0) fill(39, 44, Blocks.stained_glass, 8);
            }
            put(47, ax % 12 == 6 && az % 12 == 6 ? Blocks.glowstone : laboratory, 0);
            if (x == 10 && az <= 6) {
                put(38, factory, factoryMeta);
                put(39, Blocks.stone_slab, 0);
            }
            if (x == 8 && az == 3) put(38, Blocks.stone_brick_stairs, 1);
            if (x == -19 && az <= 14 && az % 6 != 0) fill(38, 40, Blocks.bookshelf, 0);
        }
        // Open floor under the second flight. Keep the main east-west route under its top landing.
        if (x >= 44 && x <= 48 && z >= -43 && z <= 4) {
            int y = Math.min(29, 16 + (z + 43) / 3);
            put(y, Blocks.stonebrick, 0);
            if (x == 48 || x == 44 && z < -4) put(y + 1, Blocks.iron_bars, 0);
        }
        // Bypass the office flight to reach the balcony without ducking under its steps.
        if (x >= 41 && x <= 48 && z >= 5 && z <= 9) {
            put(29, Blocks.stonebrick, 0);
            if (x == 48 || z == 9) put(30, Blocks.iron_bars, 0);
        }
        if (x >= 22 && x <= 43 && az <= 4) {
            int y = Math.min(37, 29 + (44 - x) / 3);
            put(y, x % 6 == 0 ? Blocks.glowstone : Blocks.stonebrick, 0);
            if (az == 4) put(y + 1, Blocks.iron_bars, 0);
        }
    }

    private void wings(int x, int z, int ax, int az) {
        boolean workshop = z >= -66 && z <= -14;
        boolean transferHall = x > 0 && z >= 14 && z <= 64;
        if (!workshop && !transferHall) return;
        // Leave the west side of the east wing free for the gallery stairs.
        if (ax < 50 && workshop) return;
        int inner = workshop ? 50 : 46;
        boolean door = (ax >= 60 && ax <= 68 && az == 14) || (ax == inner && az >= 17 && az <= 22);
        if (!door && (ax == inner || ax == 90 || az == 14 || az == (workshop ? 66 : 64))) wall(x, z, 26);
        if (ax % 10 == 0 && az % 10 == 0) put(26, Blocks.glowstone, 0);
        else put(26, factory, factoryMeta);
        if (transferHall) {
            // Ground-level freight lobby only. Full-height EVA bays belong below the pyramid.
            int lane = Math.abs(x - 64);
            if (lane <= 4 || z >= 17 && z <= 22) {
                boolean stripe = lane == 4 && (z < 17 || z > 22) || lane > 4 && (z == 17 || z == 22);
                put(FLOOR_Y, stripe ? Blocks.stained_hardened_clay : Blocks.stonebrick, stripe ? 4 : 0);
            }
            if (lane == 3 && z % 8 < 6) put(26, Blocks.glowstone, 0);
            if (lane >= 9 && lane <= 14 && z >= 29 && z <= 57) {
                boolean post = (lane == 9 || lane == 14) && (z - 29) % 7 == 0;
                if (post) fill(17, 24, Blocks.iron_bars, 0);
                else if (lane == 9 || lane == 14) {
                    for (int y = 17; y <= 23; y += 3) put(y, Blocks.stone_slab, 0);
                }
            }
        } else if ((ax == 57 || ax == 73 || ax == 85) && az >= 25 && az <= 59 && az % 12 >= 6) {
            fill(17, 19, casing, 0);
            put(20, az % 12 == 6 ? Blocks.glowstone : Blocks.iron_bars, 0);
        }
    }

    private void serviceBench(int x, int z, int ax) {
        // Yellow aisle along the inner wall with a branch to each row of controls.
        if (z == -20 && ax <= 55 || ax == 55 || ax > 55 && (z - 1) % 12 == 0) {
            put(FLOOR_Y, Blocks.stained_hardened_clay, 4);
        }
        int offset = ax - 59;
        if (offset < 2 || offset > 7) return;

        // The overhead bus breaks off before reaching the rear wiring space.
        if (z == -37 && offset != 4) {
            put(21, Blocks.stained_hardened_clay, offset == 3 || offset == 5 ? 4 : 15);
            if (offset == 2 || offset == 7) fill(22, 25, Blocks.iron_bars, 0);
        }
        if (z != -36) return;
        put(MACHINE_Y, Blocks.stone_slab, 8);
        if (x < 0) {
            // Press frame, removable dies and a short stack of damaged plate.
            if (offset == 2 || offset == 5) fill(17, 20, Blocks.iron_bars, 0);
            if (offset == 3 || offset == 4) {
                put(18, Blocks.stone_slab, 0);
                put(20, factory, factoryMeta);
            }
            if (offset == 7) put(18, Blocks.stone_slab, 5);
        } else {
            // A horizontal wire reel and a disconnected terminal strip.
            if (offset <= 5) put(18, Blocks.stained_hardened_clay, offset == 3 || offset == 4 ? 1 : 7);
            else put(18, Blocks.iron_bars, 0);
        }
    }

    private void archive(int x, int z, int ax) {
        if ((ax == 39 || z == 88 || z == 52) && !(z == 52 && ax <= 6)) wall(x, z, 26);
        put(26, ax % 12 == 0 && z % 8 == 0 ? Blocks.glowstone : laboratory, 0);
        if (ax >= 10 && ax <= 34 && z >= 59 && z <= 80 && z % 6 <= 1 && ax % 12 < 9) {
            fill(17, 20, Blocks.bookshelf, 0);
        }
        if (ax >= 9 && ax <= 18 && z == 84) put(17, casing, 0);
    }

    private void reservoir(int x, int z) {
        // An enclosed LCL sample tank behind the observation windows, isolated from the western tunnel.
        boolean rim = x == -48 || x == -87 || z == 47 || z == 80;
        put(26, (x + z) % 13 == 0 ? Blocks.glowstone : Blocks.stonebrick, 0);
        if (rim) {
            fill(17, 25, Blocks.stonebrick, 0);
            if ((x + z) % 8 != 0) fill(18, 24, Blocks.stained_glass, 8);
        } else if (RossFluids.BlockLCL != null) {
            fill(17, 21, RossFluids.BlockLCL, 0);
        }
    }

    private void wall(int x, int z, int roof) {
        fill(17, roof - 1, factory, factoryMeta);
        if ((x + z) % 8 != 0) fill(19, 23, Blocks.stained_glass, 8);
        else put(22, Blocks.glowstone, 0);
    }

    private void descent(int x, int z) {
        int floor = FLOOR_Y - (-32 - x) / 3;
        if (Math.abs(z - CentralDogmaTransit.Z) == 5) {
            fill(floor, floor + 7, factory, factoryMeta);
            put(floor + 4, x % 3 == 0 ? Blocks.glowstone : Blocks.stained_hardened_clay, x % 3 == 0 ? 0 : 14);
        } else {
            if (z == CentralDogmaTransit.Z) put(floor, Blocks.stained_hardened_clay, 10);
            else put(floor, Blocks.stonebrick, 0);
            fill(floor + 1, floor + 6, null, 0);
            put(floor + 7, Blocks.stonebrick, 0);
        }
    }

    private static Block chiselBlock(String name, Block fallback) {
        Block block = GameRegistry.findBlock("chisel", name);
        return block == null || block == Blocks.air ? fallback : block;
    }

    private void fill(int from, int to, Block block, int meta) {
        if (to < from) return;
        Arrays.fill(blocks, column + from, column + to + 1, block);
        Arrays.fill(metadata, column + from, column + to + 1, (byte) meta);
    }

    private void put(int y, Block block, int meta) {
        blocks[column + y] = block;
        metadata[column + y] = (byte) meta;
    }
}
