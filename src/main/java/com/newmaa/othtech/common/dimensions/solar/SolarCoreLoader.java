package com.newmaa.othtech.common.dimensions.solar;

import java.io.File;
import java.util.Collections;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.fluids.FluidStack;

import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.common.ModConfigDirectory;
import com.newmaa.othtech.common.creativetab.CreativeTabsLoader;
import com.newmaa.othtech.common.dimensions.RegisterDimensions;
import com.newmaa.othtech.common.dimensions.dogma.RegisterCentralDogma;
import com.newmaa.othtech.recipe.solar.RecipesSolarCore;
import com.newmaa.othtech.recipe.solar.RecipesSolarCrystal;
import com.newmaa.othtech.recipe.solar.RecipesSolarReactorFluids;
import com.newmaa.othtech.recipe.solar.RecipesSolaron;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.event.FMLInterModComms;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.registry.EntityRegistry;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.Materials;
import gregtech.api.enums.Mods;
import gregtech.api.enums.StoneType;
import gregtech.api.enums.TierEU;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.GTUtility;
import gtneioreplugin.plugin.block.ModBlocks;
import gtneioreplugin.util.DimensionHelper;

/** The core has a GalacticGreg definition for mining, but no Galacticraft rocket destination. */
public final class SolarCoreLoader {

    public static final String DIMENSION_NAME = "solarcore";
    private static final int NATURA_CLOUD_BIT = 0x02;
    private static final int LEGACY_DIMENSION = 12323;
    private static final int DEFAULT_DIMENSION = 12325;
    private static int dimension = DEFAULT_DIMENSION;
    private static boolean allowDyson;
    private static Configuration settings;
    public static Block ROCK, HOT_ROCK, BRICKS, PILLAR, STAIRS, SLAB, DOUBLE_SLAB;
    public static Block SOLAR_ORE, CRYSTAL_ORE, MOTHER_ROCK, LARGE_CLUSTER, FIELD_GENERATOR;
    static final Block[] BUDS = new Block[4];
    static final Block[] FLORA = new Block[5];

    private SolarCoreLoader() {}

    public static int id() {
        return dimension;
    }

    public static boolean isCore(World world) {
        return world != null && world.provider instanceof WorldProviderSolarCore
            && world.provider.dimensionId == dimension;
    }

    public static boolean blocksDyson(World world) {
        return !allowDyson && isCore(world);
    }

    public static void setGate(World world, int x, int y, int z, boolean active) {
        if (isCore(world) && !world.isRemote) SolarFieldSavedData.get(world)
            .set(x, y, z, true, active);
    }

    public static boolean protectedAt(World world, double x, double z) {
        return isCore(world) && !world.isRemote
            && SolarFieldSavedData.get(world)
                .covers(world, x, z);
    }

    public static void preInit(FMLPreInitializationEvent event) {
        File legacy = new File(event.getModConfigurationDirectory(), "123technology-solarcore.cfg");
        settings = new Configuration(ModConfigDirectory.configFile(legacy));
        settings.load();
        boolean configured = settings.hasKey("world", "DimensionID");
        var property = settings.get("world", "DimensionID", DEFAULT_DIMENSION, "Keep fixed for existing saves.");
        // Central Dogma now owns the old default. Only update the setting after registration succeeds.
        int requested = property.getInt();
        dimension = requested == LEGACY_DIMENSION ? DEFAULT_DIMENSION : requested;
        // Solar preInit runs before the fixed Galacticraft and underground IDs are registered.
        if (dimension == RegisterDimensions.ID_DIM || dimension == RegisterDimensions.ID_DIM + 1
            || dimension == RegisterCentralDogma.ID
            || dimension == RegisterDimensions.GEOFRONT_ID) {
            throw new IllegalStateException(
                "Solar Core DimensionID " + dimension
                    + " is reserved by Antimonia or Ross123b. "
                    + "Check 123technology-solarcore.cfg and migrate existing Solar Core saves before changing IDs.");
        }
        // A new installation may choose a vacant slot. Never silently redirect an existing DIM folder.
        while (DimensionManager.isDimensionRegistered(dimension)
            || !DimensionManager.registerProviderType(dimension, WorldProviderSolarCore.class, false)) {
            if (configured || dimension >= Short.MAX_VALUE) {
                throw new IllegalStateException(
                    "Solar Core dimension or provider " + dimension
                        + " already in use. Resolve the conflict before loading the save (123technology-solarcore.cfg).");
            }
            dimension++;
        }
        DimensionManager.registerDimension(dimension, dimension);
        if (requested != dimension) {
            property.set(dimension);
            OTHTechnology.LOG.warn(
                "Updating Solar Core DimensionID from {} to {} in 123technology-solarcore.cfg. Existing worlds are not migrated.",
                requested,
                dimension);
        }
        allowDyson = settings
            .get(
                "compat",
                "AllowTSTDysonSphereInSolarCore",
                false,
                "Allow ordinary TST Dyson launchers and receivers in the Solar Core. Does not multiply their output.")
            .getBoolean(false);
        DimensionHelper.register(
            DIMENSION_NAME,
            DIMENSION_NAME,
            "SolarCore",
            SolarEyeRecipe.KEY,
            "gtnop.tier.10",
            Collections.singletonList(StoneType.Stone));
        SolarCoreBlockLoader.registerBlocks();
        SolarOres.register();
        EntityRegistry.registerModEntity(EntitySolarWisp.class, "SolarWisp", 10, OTHTechnology.instance, 80, 3, true);
    }

    static Block register(String name, Block block) {
        String key = "solarworld/" + name;
        block.setBlockName("oth.solarworld." + name)
            .setLightLevel(1F)
            .setBlockTextureName(OTHTechnology.MODID + ":" + key)
            .setCreativeTab(CreativeTabsLoader.tabothtech);
        GameRegistry.registerBlock(block, "solarworld_" + name);
        return block;
    }

    public static void init() {
        SolarCoreBlockLoader.registerBuildingRecipes();
        disableNaturaClouds();
        SolarEnvironmentHandler environment = new SolarEnvironmentHandler();
        MinecraftForge.EVENT_BUS.register(environment);
        FMLCommonHandler.instance()
            .bus()
            .register(environment);
        if (FMLCommonHandler.instance()
            .getSide() == Side.CLIENT) SolarCoreClientHandler.init();
    }

    private static void disableNaturaClouds() {
        if (!Loader.isModLoaded("Natura")) return;
        // Keep isHellWorld for water and ice. Natura checks it for both ash and sulfur cloud blocks.
        // Its postInit consumes one mask per dimension, with Integer.MAX_VALUE as the default.
        NBTTagCompound overrides = new NBTTagCompound();
        overrides.setIntArray("dimensions", new int[] { id() });
        overrides.setIntArray("settings", new int[] { Integer.MAX_VALUE & ~NATURA_CLOUD_BIT });
        FMLInterModComms.sendRuntimeMessage(OTHTechnology.instance, "Natura", "set-worldgen-overrides", overrides);
    }

    public static void postInit() {
        WorldChunkManagerSolarCore.register(settings);
        // Publish ore intermediates before the integrated ore factories build their indexes.
        SolarOres.loadFermium();
        RecipesSolaron.load();
        RecipesSolarCrystal.load();
        if (settings.hasChanged()) settings.save();
        settings = null;
    }

    public static void loadComplete() {
        SolarOres.load();
        RecipesSolarCore.load(FLORA);
        RecipesSolarReactorFluids.load();
        loadDimensionBlock();
    }

    private static void loadDimensionBlock() {
        Block display = ModBlocks.getBlock(SolarEyeRecipe.KEY);
        if (display != null) display.setLightLevel(1F);
        ItemStack planet = GTModHandler.getModItem(Mods.Botania.ID, "tinyPlanetBlock", 1, 0);
        FluidStack spacetime = Materials.SpaceTime.getMolten(10000);
        if (display == null || planet == null || planet.getItem() == null || spacetime == null) {
            OTHTechnology.LOG
                .error("Missing Sc display, tinyPlanetBlock or molten spacetime for Solar Core assembler recipe");
            return;
        }
        GTValues.RA.stdBuilder()
            .itemInputs(
                planet,
                new ItemStack(ROCK, 64),
                new ItemStack(SOLAR_ORE, 64),
                new ItemStack(CRYSTAL_ORE, 64),
                GTUtility.getIntegratedCircuit(17))
            .fluidInputs(spacetime)
            .itemOutputs(new ItemStack(display))
            .duration(15 * 20)
            .eut(TierEU.RECIPE_UMV)
            .addTo(RecipeMaps.assemblerRecipes);
    }
}
