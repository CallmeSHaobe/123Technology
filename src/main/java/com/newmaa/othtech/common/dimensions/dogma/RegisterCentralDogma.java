package com.newmaa.othtech.common.dimensions.dogma;

import java.io.File;

import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.config.Configuration;

import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.common.ModConfigDirectory;
import com.newmaa.othtech.common.dimensions.RegisterDimensions;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;

public final class RegisterCentralDogma {

    static final int ROSS = RegisterDimensions.ID_DIM + 1;
    public static final int ID = 12323;
    private static boolean initialized;

    private RegisterCentralDogma() {}

    public static void register() {
        if (initialized) return;
        // Forge 1.7.10 registerProviderType checks the provider registry and refuses to overwrite entries.
        if (DimensionManager.isDimensionRegistered(ID)
            || !DimensionManager.registerProviderType(ID, WorldProviderCentralDogma.class, false)) {
            OTHTechnology.LOG.error(
                "Central Dogma: dimension or provider 12323 in use. Entry disabled. Resolve the conflict before loading a dependent save!");
        } else {
            DimensionManager.registerDimension(ID, ID);
        }
        // North access is independent of whether the deeper dimension could be claimed.
        initialized = true;
        boolean north = false, splitDogma = false;
        try {
            File legacy = new File(
                Loader.instance()
                    .getConfigDir(),
                "123technology-central-dogma.cfg");
            Configuration config = new Configuration(ModConfigDirectory.configFile(legacy));
            config.load();
            boolean requestedNorth = config.getBoolean(
                "enableNorthEntry",
                "passage",
                true,
                "Allow Ross to GeoFront descent. Restart required. Returns stay open.");
            boolean requestedDogma = config.getBoolean(
                "enableSplitDogmaEntry",
                "passage",
                true,
                "Allow GeoFront to Dogma descent. Restart required. Returns stay open.");
            if (config.hasChanged()) config.save();
            north = requestedNorth;
            splitDogma = requestedDogma;
        } catch (RuntimeException failure) {
            OTHTechnology.LOG.error("Central Dogma: invalid configuration, allowing returns only", failure);
        }
        FMLCommonHandler.instance()
            .bus()
            .register(new CentralDogmaTravelHandler(north, splitDogma));
    }
}
