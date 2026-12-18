package com.newmaa.othtech.common.dimensions.dogma;

import net.minecraft.world.chunk.IChunkProvider;

import com.newmaa.othtech.common.dimensions.WorldProviderUnderground;

public final class WorldProviderCentralDogma extends WorldProviderUnderground {

    @Override
    public IChunkProvider createChunkGenerator() {
        return new ChunkProviderCentralDogma(worldObj);
    }

    @Override
    public String getDimensionName() {
        return "Central Dogma";
    }

    @Override
    public String getSaveFolder() {
        return "OTH-CentralDogma";
    }
}
