package com.newmaa.othtech.common.dimensions;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.util.IProgressUpdate;
import net.minecraft.world.ChunkPosition;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;

import com.falsepattern.endlessids.mixin.helpers.ChunkBiomeHook;
import com.newmaa.othtech.common.dimensions.geofront.NervMachines;

public abstract class ChunkProviderUnderground implements IChunkProvider {

    protected final World world;

    protected ChunkProviderUnderground(World world) {
        this.world = world;
    }

    protected abstract void generate(Block[] blocks, byte[] metadata, int x, int z);

    @Override
    public Chunk provideChunk(int x, int z) {
        Block[] blocks = new Block[16 * 16 * 256];
        byte[] metadata = new byte[blocks.length];
        generate(blocks, metadata, x, z);
        Chunk chunk = new Chunk(world, blocks, metadata, x, z);
        if (chunk instanceof ChunkBiomeHook hook) {
            short[] ids = new short[256];
            Arrays.fill(ids, (short) WorldProviderUnderground.BIOME.biomeID);
            hook.setBiomeShortArray(ids);
        } else {
            Arrays.fill(chunk.getBiomeArray(), (byte) WorldProviderUnderground.BIOME.biomeID);
        }
        chunk.generateSkylightMap();
        // GT light queries look up tiles through World, where this chunk is not available yet.
        NervMachines.install(world, chunk);
        return chunk;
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
        return world.provider.getDimensionName();
    }

    @Override
    public List<BiomeGenBase.SpawnListEntry> getPossibleCreatures(EnumCreatureType type, int x, int y, int z) {
        return Collections.emptyList();
    }

    @Override
    public ChunkPosition func_147416_a(World world, String name, int x, int y, int z) {
        return null;
    }

    @Override
    public int getLoadedChunkCount() {
        return 0;
    }

    @Override
    public void recreateStructures(int x, int z) {}

    @Override
    public void saveExtraData() {}
}
