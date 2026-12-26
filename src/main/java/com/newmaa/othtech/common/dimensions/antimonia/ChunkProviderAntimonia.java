package com.newmaa.othtech.common.dimensions.antimonia;

import java.util.List;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.BlockFalling;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.MapGenCaves;
import net.minecraft.world.gen.MapGenRavine;
import net.minecraft.world.gen.structure.MapGenMineshaft;

import com.google.common.collect.Lists;
import com.newmaa.othtech.Config;
import com.newmaa.othtech.common.blocks.antimonia.AntimoniaBlocks;
import com.newmaa.othtech.common.blocks.fluids.AntimoniaFluids;
import com.newmaa.othtech.common.dimensions.antimonia.farlands.AntimoniaFarLands;
import com.newmaa.othtech.common.dimensions.biome.BiomeDecOreAntimonia;
import com.newmaa.othtech.common.dimensions.biome.BiomeGenBaseAntimonia;
import com.newmaa.othtech.common.dimensions.structure.antimonia.MapGenCityAntimonia;
import com.newmaa.othtech.common.dimensions.structure.antimonia.graveyard.MapGenGraveyard;

import galaxyspace.core.dimension.ChunkProviderSpaceLakes;
import micdoodle8.mods.galacticraft.api.prefab.core.BlockMetaPair;
import micdoodle8.mods.galacticraft.api.prefab.world.gen.BiomeDecoratorSpace;
import micdoodle8.mods.galacticraft.api.prefab.world.gen.MapGenBaseMeta;

public class ChunkProviderAntimonia extends ChunkProviderSpaceLakes {

    private final World worldObj;
    private final Random rand;
    private final boolean mapFeaturesEnabled;
    private AntimoniaFarLands farLands;

    public ChunkProviderAntimonia(World world, long seed, boolean mapFeaturesEnabled) {
        super(world, seed, mapFeaturesEnabled);
        this.worldObj = world;
        this.rand = new Random(seed);
        this.mapFeaturesEnabled = mapFeaturesEnabled;
    }

    private final MapGenCaves caveGenerator = new MapGenCaves();

    private final MapGenRavine ravineGenerator = new MapGenRavine();

    protected List<MapGenBaseMeta> getWorldGenerators() {
        return Lists.newArrayList();
    }

    protected BiomeDecoratorSpace getBiomeGenerator() {
        return new BiomeDecOreAntimonia();
    }

    protected BiomeGenBase[] getBiomesForGeneration() {
        return new BiomeGenBase[] { BiomeGenBaseAntimonia.antimonia };
    }

    public void onChunkProvider(int cX, int cZ, Block[] blocks, byte[] metadata) {
        this.ravineGenerator.func_151539_a(this, this.worldObj, cX, cZ, blocks);
        this.caveGenerator.func_151539_a(this, this.worldObj, cX, cZ, blocks);
    }

    @Override
    public Chunk provideChunk(int chunkX, int chunkZ) {
        Chunk chunk = super.provideChunk(chunkX, chunkZ);

        if (this.mapFeaturesEnabled) {
            this.MapGenMineshaft.func_151539_a(this, this.worldObj, chunkX, chunkZ, null);
            this.villageGeneratorA.func_151539_a(this, this.worldObj, chunkX, chunkZ, null);
            this.graveyardGenerator.func_151539_a(this, this.worldObj, chunkX, chunkZ, null);
        }

        return chunk;
    }

    @Override
    public void generateTerrain(int chunkX, int chunkZ, Block[] blocks, byte[] metadata) {
        super.generateTerrain(chunkX, chunkZ, blocks, metadata);

        int boundary = Config.farLandsBoundary;
        int minX = chunkX * 16;
        int minZ = chunkZ * 16;
        if (!AntimoniaFarLands.intersects(Config.enableAntimoniaFarLands, minX, minZ, boundary)) return;

        if (farLands == null) farLands = new AntimoniaFarLands(worldObj.getSeed());
        BlockMetaPair rock = getStoneBlock();
        BlockMetaPair sea = getWaterBlock();
        farLands.fill(
            minX,
            minZ,
            boundary,
            blocks,
            metadata,
            rock.getBlock(),
            rock.getMetadata(),
            sea.getBlock(),
            sea.getMetadata(),
            canGenerateWaterBlock() ? getWaterLevel() : 0);
    }

    protected BiomeGenBase.SpawnListEntry[] getCreatures() {
        return new BiomeGenBase.SpawnListEntry[0];
    }

    public double getHeightModifier() {
        return 25;
    }

    public int getWaterLevel() {
        return 64;
    }

    private final MapGenMineshaft MapGenMineshaft = new MapGenMineshaft();
    private final MapGenCityAntimonia villageGeneratorA = new MapGenCityAntimonia();
    private final MapGenGraveyard graveyardGenerator = new MapGenGraveyard();

    @Override
    public void onPopulate(IChunkProvider arg0, int arg1, int arg2) {
        BlockFalling.fallInstantly = true;
        this.rand.setSeed(this.worldObj.getSeed());
        final long var7 = this.rand.nextLong() / 2L * 2L + 1L;
        final long var9 = this.rand.nextLong() / 2L * 2L + 1L;
        this.rand.setSeed(arg1 * var7 + arg2 * var9 ^ this.worldObj.getSeed());
        this.MapGenMineshaft.generateStructuresInChunk(this.worldObj, this.rand, arg1, arg2);
        this.villageGeneratorA.generateStructuresInChunk(this.worldObj, this.rand, arg1, arg2);
        this.graveyardGenerator.generateStructuresInChunk(this.worldObj, this.rand, arg1, arg2);
        BlockFalling.fallInstantly = false;
    }

    @Override
    protected BiomeGenBase.SpawnListEntry[] getMonsters() {
        return new BiomeGenBase.SpawnListEntry[0];
    }

    @Override
    public void recreateStructures(int par1, int par2) {
        this.MapGenMineshaft.func_151539_a(this, this.worldObj, par1, par2, null);
        this.villageGeneratorA.func_151539_a(this, this.worldObj, par1, par2, null);
        this.graveyardGenerator.func_151539_a(this, this.worldObj, par1, par2, null);
    }

    @Override
    public boolean chunkExists(int x, int z) {
        return true;
    }

    protected BiomeGenBase.SpawnListEntry[] getWaterCreatures() {
        return new BiomeGenBase.SpawnListEntry[0];
    }

    public boolean canGenerateWaterBlock() {
        return true;
    }

    public boolean canGenerateIceBlock() {
        return false;
    }

    protected BlockMetaPair getWaterBlock() {
        return new BlockMetaPair(AntimoniaFluids.BlockAquaRegia, (byte) 0);
    }

    protected BlockMetaPair getGrassBlock() {
        return new BlockMetaPair(AntimoniaBlocks.blockAntimonias, AntimoniaBlocks.GRASS);
    }

    protected BlockMetaPair getDirtBlock() {
        return new BlockMetaPair(AntimoniaBlocks.blockAntimonias, AntimoniaBlocks.DIRT);
    }

    protected BlockMetaPair getStoneBlock() {
        return new BlockMetaPair(AntimoniaBlocks.blockAntimonias, AntimoniaBlocks.STONE);
    }

    protected boolean enableBiomeGenBaseBlock() {
        return false;
    }

    public String makeString() {
        return "AntimoniaLevelSource";
    }
}
