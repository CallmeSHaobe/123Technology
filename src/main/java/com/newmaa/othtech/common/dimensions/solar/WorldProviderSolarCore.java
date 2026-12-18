package com.newmaa.othtech.common.dimensions.solar;

import java.util.Arrays;

import net.minecraft.util.Vec3;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraftforge.client.IRenderHandler;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public final class WorldProviderSolarCore extends WorldProvider {

    @Override
    protected void registerWorldChunkManager() {
        worldChunkMgr = new WorldChunkManagerSolarCore(worldObj.getSeed());
        hasNoSky = false;
        isHellWorld = true;
    }

    @Override
    public String getDimensionName() {
        return SolarCoreLoader.DIMENSION_NAME;
    }

    @Override
    public IChunkProvider createChunkGenerator() {
        return new ChunkProviderSolarCore(worldObj);
    }

    @Override
    public float calculateCelestialAngle(long time, float partialTicks) {
        return 0F;
    }

    @Override
    public boolean canRespawnHere() {
        return false;
    }

    @Override
    public boolean canCoordinateBeSpawn(int x, int z) {
        return false;
    }

    @Override
    public void calculateInitialWeather() {}

    @Override
    public void updateWeather() {}

    @Override
    public void resetRainAndThunder() {}

    @Override
    public boolean canDoRainSnowIce(Chunk chunk) {
        return false;
    }

    @Override
    public boolean canDoLightning(Chunk chunk) {
        return false;
    }

    @SideOnly(Side.CLIENT)
    void illuminate() {
        // The vanilla renderer samples this provider's table for sky and block light. Directional
        // face shading and ambient occlusion still apply. Never touch the server's brightness table.
        Arrays.fill(lightBrightnessTable, 1F);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean getWorldHasVoidParticles() {
        return false;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public double getVoidFogYFactor() {
        return 1D;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public Vec3 getFogColor(float angle, float partialTicks) {
        return Vec3.createVectorHelper(0.30D, 0.054D, 0.027D);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IRenderHandler getSkyRenderer() {
        return SolarCoreClientHandler.SKY;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IRenderHandler getCloudRenderer() {
        return SolarCoreClientHandler.NO_CLOUDS;
    }
}
