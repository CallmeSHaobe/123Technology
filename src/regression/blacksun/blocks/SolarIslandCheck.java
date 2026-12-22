package com.newmaa.othtech.common.dimensions.solar;

import java.util.Arrays;
import java.util.Locale;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;

import com.gtnewhorizon.gtnhlib.util.data.BlockMeta;
import com.gtnewhorizon.gtnhlib.util.data.ImmutableBlockMeta;
import com.newmaa.othtech.common.dimensions.corona.CoronaSites;
import com.newmaa.othtech.common.dimensions.gtoregen.AntimoniaGTOreVeinReg;
import com.newmaa.othtech.common.dimensions.gtoregen.SolarProspectingCheck;

import gregtech.api.enums.Materials;
import gregtech.api.interfaces.IOreMaterial;
import gregtech.common.WorldgenGTOreLayer;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;

/** Register the production GT layers in the isolated test JVM. Only the material and block identities stand in. */
public final class SolarIslandCheck {

    private static final long[] SEEDS = { 0, 123, -7777777, 20261222, 8192, Long.MIN_VALUE + 31 };
    private static final String[] MIXES = { "ordinary", "heavy", "grove" };
    private static final Materials SUN = Materials.Copper, GEM = Materials.Iron, FM = Materials.Gold;
    private static final Block ORE = new Block(Material.rock) {};
    private static final ImmutableBlockMeta SOLARON = new BlockMeta(ORE, 16001);
    private static final ImmutableBlockMeta CRYSTAL = new BlockMeta(ORE, 16002);
    private static final ImmutableBlockMeta FERMIUM = new BlockMeta(ORE, 16003);

    private final Block[] blocks = new Block[65536];
    private final byte[] metadata = new byte[65536];
    private final Int2ObjectOpenHashMap<ImmutableBlockMeta> ores = new Int2ObjectOpenHashMap<>();
    // Rock, Solaron, crystal and Fermium, counted after mapping the actual GT slots.
    private final long[][] counts = new long[6][4];
    private final int[] seams = new int[6];
    private int maskedColumns;
    private int small;
    private int islands;

    private SolarIslandCheck() {}

    private static void registerVeins() {
        int layers = WorldgenGTOreLayer.sList.size();
        int builders = AntimoniaGTOreVeinReg.getBuilders().size();
        SolarOreVeins.register(SUN, GEM, FM);
        WorldgenGTOreLayer[] first = { SolarOreVeins.at(0), SolarOreVeins.at(3), SolarOreVeins.at(4) };
        SolarOreVeins.register(SUN, GEM, FM);
        try {
            SolarOreVeins.register(GEM, SUN, FM);
            throw new AssertionError("GT accepted conflicting solar layers");
        } catch (IllegalStateException expected) {
            check(expected.getMessage().contains("otht.vein.solar.solaron"), "unexpected GT conflict");
        }
        check(WorldgenGTOreLayer.sList.size() == layers + 3, "missing or repeated GT layer");
        check(AntimoniaGTOreVeinReg.getBuilders().size() == builders + 3, "missing or repeated NEI builder");
        String[] names = { "solaron", "fermium", "crystal" };
        for (int biome = 0; biome < 6; biome++) {
            int mix = biome == 3 ? 1 : biome == 4 ? 2 : 0;
            WorldgenGTOreLayer vein = SolarOreVeins.at(biome);
            check(vein != null && vein == first[mix] && WorldgenGTOreLayer.sList.contains(vein), "GT layer identity");
            check(("otht.vein.solar." + names[mix]).equals(vein.getName()), "GT biome " + biome);
            check(vein.mEnabled && vein.mDensity == 7 && vein.canGenerateIn("solarcore")
                && !vein.canGenerateIn("Overworld"), "GT layer settings " + vein.getName());
            IOreMaterial main = biome == 4 ? GEM : SUN;
            check(SolarOreVeins.ore(vein, SolarVeinShape.PRIMARY) == main
                && SolarOreVeins.ore(vein, SolarVeinShape.SECONDARY) == main
                && SolarOreVeins.ore(vein, SolarVeinShape.BETWEEN) == (biome == 3 ? FM : SUN)
                && SolarOreVeins.ore(vein, SolarVeinShape.SPORADIC) == GEM, "GT layer materials " + vein.getName());
        }
        System.out.println("PASS three GT layers, repeated registration, conflict rejection, biome and material slots");
    }

    private static ImmutableBlockMeta marker(IOreMaterial material) {
        if (material == SUN) return SOLARON;
        if (material == GEM) return CRYSTAL;
        if (material == FM) return FERMIUM;
        throw new AssertionError("Unexpected GT material " + material);
    }

    private void draw(SolarOreIsland island, int x, int z) {
        WorldgenGTOreLayer vein = SolarOreVeins.at(island.kind);
        island.draw(blocks, metadata, ores, x, z, vein.mDensity, layer -> marker(SolarOreVeins.ore(vein, layer)));
    }

    private void clear() {
        Arrays.fill(blocks, null);
        Arrays.fill(metadata, (byte) 0);
        ores.clear();
    }

    private static int index(int x, int y, int z) {
        return ((x & 15) << 12) | ((z & 15) << 8) | y;
    }

    private void sample(long seed, SolarOreIsland island) {
        check(!CoronaSites.reserved(island.cx, island.cz), "reserved centre");
        int category = island.kind == 3 ? 2 : island.kind == 4 ? 4 : 0;
        int group = category + (island.cy > 128 ? 1 : 0);
        long[] row = counts[group];
        int r = island.radius;
        int centers = 0;
        islands++;
        if (r <= 3) small++;
        for (int x = (island.cx - r) & ~15; x <= island.cx + r; x += 16) {
            for (int z = (island.cz - r) & ~15; z <= island.cz + r; z += 16) {
                clear();
                check(island.intersects(x, z), "missing edge chunk");
                draw(island, x, z);
                if (island.centeredIn(x >> 4, z >> 4)) {
                    centers++;
                    int i = index(island.cx, island.cy, island.cz);
                    check(blocks[i] == ORE && ores.get(i) == (island.kind == 4 ? CRYSTAL : SOLARON), "centre");
                }
                for (int u = Math.max(x, island.cx - r); u <= Math.min(x + 15, island.cx + r); u++) {
                    for (int v = Math.max(z, island.cz - r); v <= Math.min(z + 15, island.cz + r); v++) {
                        int base = index(u, 0, v);
                        boolean reserved = CoronaSites.reserved(u, v);
                        if (reserved) maskedColumns++;
                        for (int y = Math.max(0, island.cy - r); y <= Math.min(255, island.cy + r); y++) {
                            int i = base + y;
                            if (blocks[i] == null) continue;
                            check(!reserved, "island inside reserved landing");
                            if (blocks[i] == SolarCoreLoader.ROCK) {
                                row[0]++;
                            } else if (blocks[i] == ORE) {
                                row[ores.get(i).getBlockMeta() - 16000]++;
                                check(metadata[i] == 0, "GT metadata truncated to byte");
                            }
                        }
                    }
                }
            }
        }
        check(centers == 1, "duplicate centre");
        if (r >= 12 && seams[group] < 4 && (island.cx & 15) < 3 && (island.cz & 15) < 3) {
            compareSeams(seed, island);
            seams[group]++;
        }
    }

    private static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError(what);
    }

    // Draw a 16x16 window straddling four chunks, then reconstruct its cells in reverse chunk order.
    private void compareSeams(long seed, SolarOreIsland island) {
        int minX = island.cx - 8;
        int minZ = island.cz - 8;
        clear();
        draw(island, minX, minZ);
        Block[] expected = blocks.clone();
        byte[] states = metadata.clone();
        Int2ObjectOpenHashMap<ImmutableBlockMeta> layers = ores.clone();
        for (int x = (minX + 15) & ~15; x >= (minX & ~15); x -= 16) {
            for (int z = (minZ + 15) & ~15; z >= (minZ & ~15); z -= 16) {
                clear();
                SolarOreIsland part = SolarOreIsland.at(seed, island.cx >> 7, island.cz >> 7);
                check(part != null && part.intersects(x, z), "island prediction changed");
                draw(part, x, z);
                for (int u = Math.max(x, minX); u <= Math.min(x, minX) + 15; u++) {
                    for (int v = Math.max(z, minZ); v <= Math.min(z, minZ) + 15; v++) {
                        int base = index(u, 0, v);
                        for (int i = base; i < base + 256; i++) {
                            check(blocks[i] == expected[i] && metadata[i] == states[i], "terrain seam");
                            check(ores.get(i) == layers.get(i), "ore seam");
                        }
                    }
                }
            }
        }
        clear();
        island.draw(blocks, metadata, ores, minX, minZ, SolarOreVeins.at(island.kind).mDensity, null);
        check(ores.isEmpty(), "disabled GT vein");
    }

    private void scenery() {
        int kinds = 0;
        for (long seed : SEEDS) {
            for (int center : new int[] { -4096, 4096 }) {
                for (int x = -512; x <= 512; x += 16) {
                    check(CoronaSites.reserved(center + x, center), "landing radius");
                    check(WorldChunkManagerSolarCore.regionIndex(seed, center + x, center) == 0, "landing biome");
                }
                check(!CoronaSites.reserved(center + 513, center), "landing edge");
            }
            // Sample scenery across all six regions independently of the ore islands.
            for (int x = -1024; x < 1024; x += 128) {
                for (int z = -1024; z < 1024; z += 128) {
                    int kind = WorldChunkManagerSolarCore.regionIndex(seed, x, z);
                    clear();
                    SolarTerrain.draw(blocks, metadata, seed, x, z);
                    for (int i = 0; i < blocks.length; i++) {
                        Block block = blocks[i];
                        if (block == null) continue;
                        if (block == SolarCoreLoader.ROCK) {
                            check(metadata[i] == 0 || metadata[i] == SolarCoreLoader.HOT_ROCK_META, "scenery mother rock");
                            kinds |= 1 << kind;
                        } else {
                            check(block == SolarCoreLoader.FLORA || block == Blocks.stained_glass, "ore in scenery");
                        }
                    }
                }
            }
        }
        check(kinds == 63, "missing scenery biome");
    }

    private void measure() {
        for (long seed : SEEDS) {
            for (int gx = -40; gx < 40; gx++) {
                for (int gz = -40; gz < 40; gz++) {
                    SolarOreIsland island = SolarOreIsland.at(seed, gx, gz);
                    if (island == null) continue;
                    check((island.cx >> 7) == gx && (island.cz >> 7) == gz, "centre outside generation cell");
                    sample(seed, island);
                }
            }
        }
        check(small > 5000 && islands > 12000 && maskedColumns > 0, "insufficient samples");
        System.out.printf(Locale.ROOT, "Solar Core %d seeds, %d islands, %d tiny, %d reserved columns%n",
            SEEDS.length, islands, small, maskedColumns);
        for (int i = 0; i < counts.length; i++) {
            long[] row = counts[i];
            long total = row[0] + row[1] + row[2] + row[3];
            check(total > 900000 && seams[i] >= 2, "insufficient volume or seam coverage");
            double pct = 100.0 / total;
            double solar = row[1] * pct;
            double crystal = row[2] * pct;
            double fm = row[3] * pct;
            double expectedSolar = i < 2 ? 7.0 : i < 4 ? 11.8 : 2.4;
            double expectedCrystal = i < 4 ? .6 : 5.2;
            System.out.printf(Locale.ROOT, "%s %s blocks=%d Solaron=%.4f%% crystal=%.4f%% Fermium=%.4f%% seams=%d%n",
                MIXES[i / 2], i % 2 == 0 ? "lower" : "upper", total, solar, crystal, fm, seams[i]);
            // Absolute percentage-point tolerances per layer, weighted by actual solid volume.
            check(Math.abs(solar - expectedSolar) < .20, "Solaron ratio");
            check(Math.abs(crystal - expectedCrystal) < (i < 4 ? .06 : .20), "crystal ratio");
            check(Math.abs(fm - (i / 2 == 1 ? 1.8 : 0)) < .12, "Fermium ratio");
        }
    }

    public static void run() {
        registerVeins();
        SolarProspectingCheck.run();
        System.out.println("PASS incomplete prospecting indexes, repair and repeated registration");
        SolarIslandCheck test = new SolarIslandCheck();
        test.measure();
        test.scenery();
        System.out.println("PASS ore ratios, centres, seams, disabled veins, landings and scenery");
    }
}
