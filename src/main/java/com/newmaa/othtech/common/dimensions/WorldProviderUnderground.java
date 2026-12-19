package com.newmaa.othtech.common.dimensions;

import net.minecraft.world.WorldProvider;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.biome.WorldChunkManagerHell;
import net.minecraft.world.chunk.Chunk;

import com.newmaa.othtech.common.dimensions.biome.BiomeGenBaseRoss123b;

/** Ordinary Forge world. Never registered as a GC destination. */
public abstract class WorldProviderUnderground extends WorldProvider {

    static final BiomeGenBase BIOME = BiomeGenBaseRoss123b.ross123b;

    @Override
    protected void registerWorldChunkManager() {
        worldChunkMgr = new WorldChunkManagerHell(BIOME, 0);
        hasNoSky = true;
    }

    @Override
    public int getActualHeight() {
        return 256;
    }

    @Override
    public boolean canRespawnHere() {
        return false;
    }

    @Override
    public boolean isSurfaceWorld() {
        return false;
    }

    @Override
    public void setAllowedSpawnTypes(boolean hostile, boolean peaceful) {
        super.setAllowedSpawnTypes(false, false);
    }

    @Override
    public void calculateInitialWeather() {}

    @Override
    public void updateWeather() {}

    @Override
    public boolean canDoLightning(Chunk chunk) {
        return false;
    }

    @Override
    public boolean canDoRainSnowIce(Chunk chunk) {
        return false;
    }
}
