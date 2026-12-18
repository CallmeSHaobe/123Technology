package com.newmaa.othtech.common.dimensions.geofront;

import net.minecraft.util.Vec3;
import net.minecraft.world.chunk.IChunkProvider;

import com.newmaa.othtech.common.dimensions.WorldProviderUnderground;

public final class WorldProviderGeoFront extends WorldProviderUnderground {

    // A sealed vault has no sky light. Keep distant white structures readable between lamp arrays.
    @Override
    protected void generateLightBrightnessTable() {
        for (int i = 0; i < 16; i++) {
            float darkness = 1 - i / 15F;
            lightBrightnessTable[i] = 0.24F + 0.76F * (1 - darkness) / (1 + darkness * 2);
        }
    }

    @Override
    public Vec3 getFogColor(float angle, float partialTicks) {
        return Vec3.createVectorHelper(0.13, 0.17, 0.21);
    }

    @Override
    public double getVoidFogYFactor() {
        return 1;
    }

    @Override
    public boolean getWorldHasVoidParticles() {
        return false;
    }

    @Override
    public IChunkProvider createChunkGenerator() {
        return new ChunkProviderGeoFront(worldObj);
    }

    @Override
    public String getDimensionName() {
        return "GeoFront";
    }

    @Override
    public String getSaveFolder() {
        return "OTH-GeoFront";
    }
}
