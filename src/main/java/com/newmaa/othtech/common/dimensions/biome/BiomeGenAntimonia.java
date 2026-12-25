package com.newmaa.othtech.common.dimensions.biome;

import net.minecraftforge.common.BiomeDictionary;

import com.newmaa.othtech.common.blocks.antimonia.AntimoniaBlocks;

public class BiomeGenAntimonia extends BiomeGenBaseAntimonia {

    public BiomeGenAntimonia(int var1) {
        super(var1);
        this.enableRain = false;
        this.enableSnow = true;
        this.topBlock = AntimoniaBlocks.blockAntimonias;
        this.topMeta = AntimoniaBlocks.GRASS;
        this.fillerBlock = AntimoniaBlocks.blockAntimonias;
        this.fillerMeta = AntimoniaBlocks.DIRT;
        this.stoneBlock = AntimoniaBlocks.blockAntimonias;
        this.stoneMeta = AntimoniaBlocks.STONE;
        this.spawnableCaveCreatureList.clear();
        this.spawnableCreatureList.clear();
        this.spawnableMonsterList.clear();
        this.spawnableWaterCreatureList.clear();
        this.temperature = 116F;
        BiomeDictionary.registerBiomeType(
            this,
            BiomeDictionary.Type.COLD,
            BiomeDictionary.Type.DRY,
            BiomeDictionary.Type.DEAD,
            BiomeDictionary.Type.SPOOKY);
    }
}
