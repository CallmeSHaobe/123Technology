package com.newmaa.othtech.common.dimensions.solar;

import java.util.BitSet;
import java.util.List;
import java.util.Random;

import net.minecraft.world.ChunkPosition;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.biome.WorldChunkManagerHell;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.common.config.Configuration;

import com.newmaa.othtech.common.dimensions.corona.CoronaSites;

final class WorldChunkManagerSolarCore extends WorldChunkManagerHell {

    static final class Region extends BiomeGenBase {

        final int index;

        Region(int id, int index, String name, int color, int celsius) {
            super(id);
            this.index = index;
            setBiomeName(name);
            setColor(color);
            setDisableRain();
            // InGameInfoXML displays getFloatTemperature() * 100 as degrees Fahrenheit.
            // Vanilla applies its altitude adjustment after this base value is set.
            setTemperatureRainfall((float) ((celsius * 1.8D + 32D) / 100D), 0F);
            topBlock = SolarCoreLoader.ROCK;
            fillerBlock = SolarCoreLoader.ROCK;
            spawnableCaveCreatureList.clear();
            spawnableCreatureList.clear();
            spawnableWaterCreatureList.clear();
            spawnableMonsterList.clear();
            spawnableMonsterList.add(new SpawnListEntry(EntitySolarWisp.class, 8, 1, 2));
            BiomeDictionary.registerBiomeType(this, BiomeDictionary.Type.HOT, BiomeDictionary.Type.DRY);
        }
    }

    private static final Region[] REGIONS = new Region[6];
    private final long seed;

    static void register(Configuration config) {
        String[] names = { "Stellar Stillness", "Convection Front", "Magnetic Storm Sea", "Heavy Element Drift",
            "Solar Crystal Grove", "Fusion Pole" };
        int[] colors = { 0x492020, 0xD45026, 0x8B384B, 0xBC7745, 0xFFD06A, 0xFFF0B0 };
        int[] celsius = { 12_000_000, 14_000_000, 14_500_000, 13_000_000, 12_500_000, 15_000_000 };
        BiomeGenBase[] biomes = BiomeGenBase.getBiomeGenArray();
        int[] ids = new int[REGIONS.length];
        BitSet unavailable = new BitSet(biomes.length);
        unavailable.set(0);
        unavailable.set(255);
        for (int i = 0; i < biomes.length; i++) {
            if (biomes[i] != null) unavailable.set(i);
        }
        // Reserve every saved ID first, even if someone removed just one key from the config.
        for (int i = 0; i < REGIONS.length; i++) {
            if (!config.hasKey("biomes", names[i])) continue;
            int id = config.get("biomes", names[i], -1, "Keep fixed for existing saves.")
                .getInt();
            if (id < 1 || id >= biomes.length || unavailable.get(id)) {
                throw new IllegalStateException(
                    "Solar biome ID unavailable: " + names[i]
                        + " / "
                        + id
                        + ". Resolve the conflict before loading the save (123technology-solarcore.cfg).");
            }
            ids[i] = id;
            unavailable.set(id);
        }
        for (int i = 0; i < REGIONS.length; i++) {
            if (ids[i] != 0) continue;
            int preferred = Math.min(12330 + i, biomes.length - 1);
            int id = unavailable.previousClearBit(preferred);
            if (id < 0) id = unavailable.nextClearBit(preferred);
            if (id >= biomes.length) throw new IllegalStateException("No free Solar Core biome ID for " + names[i]);
            config.get("biomes", names[i], id, "Keep fixed for existing saves.");
            ids[i] = id;
            unavailable.set(id);
        }
        for (int i = 0; i < REGIONS.length; i++) {
            REGIONS[i] = new Region(ids[i], i, names[i], colors[i], celsius[i]);
        }
    }

    WorldChunkManagerSolarCore(long seed) {
        super(REGIONS[0], 0F);
        this.seed = seed;
    }

    static long mix(long seed, int x, int z) {
        long hash = seed ^ (x * 0x9E3779B97F4A7C15L) ^ (z * 0xC2B2AE3D27D4EB4FL);
        hash = (hash ^ (hash >>> 30)) * 0xBF58476D1CE4E5B9L;
        hash = (hash ^ (hash >>> 27)) * 0x94D049BB133111EBL;
        return hash ^ (hash >>> 31);
    }

    // A jittered 512-block cellular mosaic. Avoid inspecting or loading adjacent chunks.
    static Region at(long seed, int x, int z) {
        return REGIONS[regionIndex(seed, x, z)];
    }

    static int regionIndex(long seed, int x, int z) {
        if (CoronaSites.reserved(x, z)) return 0;
        int best = Integer.MAX_VALUE;
        int pick = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                int cx = (x >> 9) + dx;
                int cz = (z >> 9) + dz;
                long bits = mix(seed, cx, cz);
                int u = (cx << 9) + 128 + ((int) bits & 255) - x;
                int v = (cz << 9) + 128 + ((int) (bits >>> 8) & 255) - z;
                int distance = u * u + v * v;
                if (distance < best) {
                    best = distance;
                    pick = (int) ((bits >>> 16) % 100);
                }
            }
        }
        return pick < 35 ? 0 : pick < 55 ? 1 : pick < 70 ? 2 : pick < 85 ? 3 : pick < 95 ? 4 : 5;
    }

    @Override
    public BiomeGenBase getBiomeGenAt(int x, int z) {
        return at(seed, x, z);
    }

    @Override
    public BiomeGenBase[] getBiomesForGeneration(BiomeGenBase[] out, int x, int z, int width, int length) {
        return fill(out, x, z, width, length, 4);
    }

    @Override
    public BiomeGenBase[] loadBlockGeneratorData(BiomeGenBase[] out, int x, int z, int width, int length) {
        return fill(out, x, z, width, length, 1);
    }

    @Override
    public BiomeGenBase[] getBiomeGenAt(BiomeGenBase[] out, int x, int z, int width, int length, boolean cache) {
        return fill(out, x, z, width, length, 1);
    }

    private BiomeGenBase[] fill(BiomeGenBase[] out, int x, int z, int width, int length, int scale) {
        if (out == null || out.length < width * length) out = new BiomeGenBase[width * length];
        for (int i = 0; i < width * length; i++) {
            out[i] = at(seed, (x + i % width) * scale, (z + i / width) * scale);
        }
        return out;
    }

    @Override
    public boolean areBiomesViable(int x, int z, int radius, List allowed) {
        for (int u = x - radius; u <= x + radius; u += 4) {
            for (int v = z - radius; v <= z + radius; v += 4) {
                if (!allowed.contains(at(seed, u, v))) return false;
            }
        }
        return true;
    }

    @Override
    public ChunkPosition findBiomePosition(int x, int z, int radius, List allowed, Random rng) {
        int seen = 0;
        ChunkPosition result = null;
        for (int u = x - radius; u <= x + radius; u += 4) {
            for (int v = z - radius; v <= z + radius; v += 4) {
                if (allowed.contains(at(seed, u, v)) && rng.nextInt(++seen) == 0) result = new ChunkPosition(u, 0, v);
            }
        }
        return result;
    }
}
