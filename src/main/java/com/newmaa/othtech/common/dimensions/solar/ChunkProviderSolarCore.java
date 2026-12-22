package com.newmaa.othtech.common.dimensions.solar;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.util.IProgressUpdate;
import net.minecraft.world.ChunkPosition;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase.SpawnListEntry;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraftforge.common.MinecraftForge;

import com.falsepattern.endlessids.mixin.helpers.ChunkBiomeHook;
import com.gtnewhorizon.gtnhlib.util.data.ImmutableBlockMeta;

import gregtech.api.events.VeinGenerateEvent;
import gregtech.common.WorldgenGTOreLayer;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;

/** Keep the original 128-block ore cells independent of the smaller, non-ore formations. */
public final class ChunkProviderSolarCore implements IChunkProvider {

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
        byte[] metadata = new byte[blocks.length];
        Int2ObjectOpenHashMap<ImmutableBlockMeta> ores = new Int2ObjectOpenHashMap<>();
        for (int gx = (startX - 34) >> 7; gx <= (startX + 49) >> 7; gx++) {
            for (int gz = (startZ - 34) >> 7; gz <= (startZ + 49) >> 7; gz++) {
                SolarOreIsland island = SolarOreIsland.at(seed, gx, gz);
                if (island == null || !island.intersects(startX, startZ)) continue;
                WorldgenGTOreLayer vein = SolarOreVeins.at(island.kind);
                island.draw(
                    blocks,
                    metadata,
                    ores,
                    startX,
                    startZ,
                    vein.mDensity,
                    vein.mEnabled ? layer -> SolarOres.natural(SolarOreVeins.ore(vein, layer)) : null);
            }
        }
        SolarTerrain.draw(blocks, metadata, seed, startX, startZ);
        Chunk chunk = new Chunk(world, blocks, metadata, chunkX, chunkZ);
        // The constructor takes byte metadata. Restore the full GT material ID and natural flag
        // directly in this chunk before lighting, without populating or even reading its neighbours.
        for (var entry : ores.int2ObjectEntrySet()) {
            int index = entry.getIntKey();
            ImmutableBlockMeta ore = entry.getValue();
            if (blocks[index] != ore.getBlock()) continue;
            int y = index & 255;
            chunk.getBlockStorageArray()[y >> 4]
                .setExtBlockMetadata(index >> 12, y & 15, (index >> 8) & 15, ore.getBlockMeta());
        }
        if (chunk instanceof ChunkBiomeHook hook) {
            hook.setBiomeShortArray(biomes);
        }
        chunk.generateSkylightMap();
        return chunk;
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
    public void populate(IChunkProvider provider, int x, int z) {
        // Emit a real GT event only for the island centre. The centre is always inside its 8x8 chunk cell.
        SolarOreIsland island = SolarOreIsland.at(seed, x >> 3, z >> 3);
        if (island == null || !island.centeredIn(x, z)) return;
        WorldgenGTOreLayer vein = SolarOreVeins.at(island.kind);
        if (vein.mEnabled) {
            MinecraftForge.EVENT_BUS.post(
                new VeinGenerateEvent(
                    world,
                    x,
                    z,
                    SolarOreVeins.prospectingChunk(x),
                    SolarOreVeins.prospectingChunk(z),
                    vein,
                    WorldgenGTOreLayer.ORE_PLACED));
        }
    }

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
