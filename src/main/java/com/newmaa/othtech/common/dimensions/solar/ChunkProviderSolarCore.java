package com.newmaa.othtech.common.dimensions.solar;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.util.IProgressUpdate;
import net.minecraft.world.ChunkPosition;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase.SpawnListEntry;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;

import com.falsepattern.endlessids.mixin.helpers.ChunkBiomeHook;
import com.newmaa.othtech.common.dimensions.corona.CoronaSites;

/** Keep the original 128-block ore cells independent of the smaller, non-ore formations. */
public final class ChunkProviderSolarCore implements IChunkProvider {

    private static final int[] OCCURRENCE = { 17, 46, 26, 64, 60, 7 };
    private final World world;
    private final long seed;

    public ChunkProviderSolarCore(World world) {
        this.world = world;
        seed = world.getSeed();
    }

    @Override
    public Chunk provideChunk(int chunkX, int chunkZ) {
        Block[] blocks = new Block[65536];
        int startX = chunkX << 4;
        int startZ = chunkZ << 4;
        short[] biomes = new short[256];
        for (int i = 0; i < 256; i++) {
            biomes[i] = (short) WorldChunkManagerSolarCore.at(seed, startX + (i & 15), startZ + (i >> 4)).biomeID;
        }
        for (int gx = (startX - 34) >> 7; gx <= (startX + 49) >> 7; gx++) {
            for (int gz = (startZ - 34) >> 7; gz <= (startZ + 49) >> 7; gz++) {
                draw(blocks, startX, startZ, gx, gz);
            }
        }
        byte[] metadata = new byte[65536];
        SolarTerrain.draw(blocks, metadata, seed, startX, startZ);
        Chunk chunk = new Chunk(world, blocks, metadata, chunkX, chunkZ);
        if (chunk instanceof ChunkBiomeHook hook) {
            hook.setBiomeShortArray(biomes);
        }
        chunk.generateSkylightMap();
        return chunk;
    }

    private void draw(Block[] blocks, int startX, int startZ, int gx, int gz) {
        long salt = WorldChunkManagerSolarCore.mix(seed ^ 0x27A4F9DBL, gx, gz);
        Random random = new Random(salt);
        int cx = (gx << 7) + 16 + random.nextInt(96);
        int cz = (gz << 7) + 16 + random.nextInt(96);
        int kind = WorldChunkManagerSolarCore.at(seed, cx, cz).index;
        if (random.nextInt(100) >= OCCURRENCE[kind] || CoronaSites.reserved(cx, cz)) return;
        int size = random.nextInt(100);
        int radius = size < 42 ? 1 + random.nextInt(3)
            : size < 80 ? 4 + random.nextInt(5) : size < 96 ? 10 + random.nextInt(9) : 20 + random.nextInt(13);
        if (cx + radius < startX || cz + radius < startZ || cx - radius >= startX + 16 || cz - radius >= startZ + 16)
            return;
        int cy = random.nextBoolean() ? 27 + random.nextInt(14) : 200 + random.nextInt(25);
        double aspect = 0.56 + random.nextDouble() * 0.44;
        double height = Math.max(1.4, radius * (0.26 + random.nextDouble() * 0.28));
        for (int x = Math.max(cx - radius, startX); x <= Math.min(cx + radius, startX + 15); x++) {
            for (int z = Math.max(cz - radius, startZ); z <= Math.min(cz + radius, startZ + 15); z++) {
                if (CoronaSites.reserved(x, z)) continue;
                double u = (double) (x - cx) / radius;
                double v = (z - cz) / (radius * aspect);
                double edge = 0.86 - u * u - v * v + 0.10 * Math.sin(u * 7 + v * 3) + 0.12 * Math.cos(v * 6 - u * 4);
                if (edge <= 0) continue;
                Random column = new Random(WorldChunkManagerSolarCore.mix(salt, x, z));
                int middle = cy + (int) (height * 0.20 * Math.sin(4 * u - 3 * v));
                double thickness = height * Math.sqrt(edge);
                int top = middle + (int) (thickness * (0.66 + 0.31 * column.nextDouble()));
                int bottom = middle - (int) (thickness * (0.62 + 0.35 * column.nextDouble()));
                int base = ((x & 15) << 12) | ((z & 15) << 8);
                for (int y = bottom; y <= top; y++) {
                    int pick = column.nextInt(1000);
                    blocks[base + y] = pick < (kind == 4 ? 52 : 6) ? SolarCoreLoader.CRYSTAL_ORE
                        : pick < (kind == 3 ? 124 : 76) ? SolarCoreLoader.SOLAR_ORE
                            : kind == 3 && pick < 142 ? SolarOres.fermium
                                : pick < (kind == 1 ? 660 : 198) ? SolarCoreLoader.HOT_ROCK : SolarCoreLoader.ROCK;
                }
                int decor = column.nextInt(10000);
                if (decor < (kind == 4 ? 95 : 8)) blocks[base + top + 1] = SolarCoreLoader.LARGE_CLUSTER;
                else if (decor < (kind == 4 ? 120 : 10)) blocks[base + top] = SolarCoreLoader.MOTHER_ROCK;
                else if (decor < 610) {
                    int flora = kind == 2 ? 3 : kind == 4 ? 4 : column.nextInt(2);
                    blocks[base + top + 1] = SolarCoreLoader.FLORA[flora];
                }
                if (column.nextInt(55) == 0) {
                    int length = 1 + column.nextInt(4);
                    for (int i = 1; i <= length; i++) blocks[base + bottom - i] = SolarCoreLoader.FLORA[2];
                }
            }
        }
    }

    @Override
    public List<SpawnListEntry> getPossibleCreatures(EnumCreatureType type, int x, int y, int z) {
        if (type == EnumCreatureType.monster && !EntitySolarWisp.nearCrystal(world, x, y, z)) return new ArrayList<>();
        return WorldChunkManagerSolarCore.at(seed, x, z)
            .getSpawnableList(type);
    }

    @Override
    public boolean chunkExists(int x, int z) {
        return true;
    }

    @Override
    public Chunk loadChunk(int x, int z) {
        return provideChunk(x, z);
    }

    @Override
    public void populate(IChunkProvider provider, int x, int z) {}

    @Override
    public boolean saveChunks(boolean all, IProgressUpdate progress) {
        return true;
    }

    @Override
    public boolean unloadQueuedChunks() {
        return false;
    }

    @Override
    public boolean canSave() {
        return true;
    }

    @Override
    public String makeString() {
        return "SolarCore";
    }

    @Override
    public int getLoadedChunkCount() {
        return 0;
    }

    @Override
    public void recreateStructures(int x, int z) {}

    @Override
    public ChunkPosition func_147416_a(World level, String name, int x, int y, int z) {
        return null;
    }

    @Override
    public void saveExtraData() {}
}
