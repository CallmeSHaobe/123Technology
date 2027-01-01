package com.newmaa.othtech;

import static com.newmaa.othtech.CommonProxy.RocketRenderBlock;
import static com.newmaa.othtech.common.OTHItemList.SpaceElevatorModulePumpT4;
import static com.newmaa.othtech.common.blocks.antimonia.AntimoniaBlocks.*;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fluids.FluidRegistry;

import org.apache.commons.lang3.tuple.Pair;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.newmaa.othtech.common.ItemAndBlockHandler;
import com.newmaa.othtech.common.OTHItemList;
import com.newmaa.othtech.common.OreDictionaryLoader;
import com.newmaa.othtech.common.beeyonds.OTHBeeyonds;
import com.newmaa.othtech.common.blocks.BlockEva00EntryPlug;
import com.newmaa.othtech.common.blocks.BlockWireChamberTest;
import com.newmaa.othtech.common.blocks.LegacyMetaBlocks;
import com.newmaa.othtech.common.blocks.antimonia.AntimoniaBlocks;
import com.newmaa.othtech.common.blocks.deepseiko.DeepSeikoBlocks;
import com.newmaa.othtech.common.blocks.fluids.AntimoniaFluids;
import com.newmaa.othtech.common.blocks.fluids.BlackSunFluids;
import com.newmaa.othtech.common.blocks.fluids.LiquidSmog;
import com.newmaa.othtech.common.blocks.fluids.RossFluids;
import com.newmaa.othtech.common.blocks.hyperology.HyperologyCasings;
import com.newmaa.othtech.common.blocks.misc.BlockMiscCasings;
import com.newmaa.othtech.common.blocks.nailong.NailongCasings;
import com.newmaa.othtech.common.blocks.solar.SolarMachineBlockLoader;
import com.newmaa.othtech.common.blocks.te.OTEEva00EntryPlug;
import com.newmaa.othtech.common.blocks.te.OTERocketRender;
import com.newmaa.othtech.common.blocks.te.WireChamberTestTile;
import com.newmaa.othtech.common.compat.thaumcraft.EssentiaGeneratorCompat;
import com.newmaa.othtech.common.compat.thaumcraft.ThaumcraftResearchCompat;
import com.newmaa.othtech.common.creativetab.CreativeTabsLoader;
import com.newmaa.othtech.common.dialogue.AyanamiDialogue;
import com.newmaa.othtech.common.dimensions.OTHDimensionIntegration;
import com.newmaa.othtech.common.dimensions.RegisterDimensions;
import com.newmaa.othtech.common.dimensions.antimonia.AntimoniaUndergroundFluids;
import com.newmaa.othtech.common.dimensions.gtoregen.VisualProspectingOreVeinBridge;
import com.newmaa.othtech.common.dimensions.ross123b.Ross123bUndergroundFluids;
import com.newmaa.othtech.common.item.ItemLoader;
import com.newmaa.othtech.common.machine.MachineLoader;
import com.newmaa.othtech.common.machine.icecream.IceServiceCover;
import com.newmaa.othtech.common.machine.machineclass.OTHCreativeBuild;
import com.newmaa.othtech.common.machine.machineclass.OTHMobHandlerLoader;
import com.newmaa.othtech.common.machine.mint.MintDieMigration;
import com.newmaa.othtech.common.materials.MaterialsLoader;
import com.newmaa.othtech.common.materials.OTHMaterials;
import com.newmaa.othtech.common.music.registry.MusicLibrary;
import com.newmaa.othtech.common.recipemap.NEIRecipeMaps;
import com.newmaa.othtech.event.EventPlayerDied;
import com.newmaa.othtech.event.EventWorldLoad;
import com.newmaa.othtech.quest.QuestLoader;
import com.newmaa.othtech.recipe.RecipeLoader;
import com.newmaa.othtech.recipe.RecipesBee;
import com.newmaa.othtech.recipe.RecipesDeepSeiko;
import com.newmaa.othtech.recipe.RecipesMCATransformer;

import codechicken.nei.api.API;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLLoadCompleteEvent;
import cpw.mods.fml.common.event.FMLMissingMappingsEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerAboutToStartEvent;
import cpw.mods.fml.common.event.FMLServerStartedEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;
import cpw.mods.fml.common.event.FMLServerStoppingEvent;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.common.registry.GameRegistry.Type;
import gregtech.api.GregTechAPI;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.util.GTOreDictUnificator;
import gtnhintergalactic.recipe.SpacePumpingRecipes;

@Mod(
    modid = OTHTechnology.MODID,
    version = OTHTechnology.VERSION,
    name = OTHTechnology.modName,
    dependencies = "required-after:IC2;" + "required-after:structurelib;"
        + "required-after:ForbiddenMagic;"
        + "required-after:ThaumicTinkerer;"
        + "required-after:BloodArsenal;"
        + "required-after:Avaritia;"
        + "required-after:eternalsingularity;"
        + "required-after:modularui;"
        + "required-after:modularui2;"
        + "required-after:GalacticraftCore;"
        + "required-after:bartworks;"
        + "required-after:miscutils;"
        + "required-after:dreamcraft;"
        + "required-after:gregtech;"
        + "required-after:Thaumcraft;"
        + "before:TwistSpaceTechnology;"
        + "after:cropsnh;"
        + "after:etfuturum;"
        + "required-after:GalaxySpace;",
    acceptedMinecraftVersions = "1.7.10")
public class OTHTechnology {

    public static final String MODID = "123technology";
    private static final String LEGACY_MODID = "123Technology";

    public static final String modName = Tags.MODNAME;

    public static final String VERSION = "3.0.0";

    public static final String Arthur = "Laodengs";

    public static final String modDescription = "123";
    public static final Logger LOG = LogManager.getLogger(MODID);
    public static final MusicLibrary MUSIC = new MusicLibrary(message -> LOG.warn(message));
    public static final boolean isInDevMode = false;

    @Mod.Instance(MODID)
    public static OTHTechnology instance;

    @SidedProxy(clientSide = "com.newmaa.othtech.ClientProxy", serverSide = "com.newmaa.othtech.CommonProxy")
    public static CommonProxy proxy;

    public OTHTechnology() {
        MinecraftForge.EVENT_BUS.register(new EventPlayerDied());
        MinecraftForge.EVENT_BUS.register(new EventWorldLoad());
        OTHMaterials.install();
    }

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        MUSIC.initialize(
            event.getModConfigurationDirectory()
                .toPath());
        OTHDimensionIntegration.registerNEIDimension();
        OTHDimensionIntegration.scheduleOreVeinRegistration();
        if (GregTechAPI.sGTCompleteLoad != null) {
            GregTechAPI.sGTCompleteLoad.add(RecipesMCATransformer::load);
            GregTechAPI.sGTCompleteLoad.add(RecipesDeepSeiko::loadCondensateRecipes);
            GregTechAPI.sGTCompleteLoad.add(RecipesDeepSeiko::loadAssemblyLineRecipes);
        } else {
            RecipesMCATransformer.load();
            RecipesDeepSeiko.loadCondensateRecipes();
            RecipesDeepSeiko.loadAssemblyLineRecipes();
        }

        new CreativeTabsLoader(event);
        GameRegistry.registerBlock(new BlockWireChamberTest(), BlockWireChamberTest.NAME);
        GameRegistry.registerTileEntity(WireChamberTestTile.class, MODID + ":" + BlockWireChamberTest.NAME);
        cpw.mods.fml.common.registry.GameRegistry
            .registerBlock(BlockEva00EntryPlug.INSTANCE, BlockEva00EntryPlug.REGISTRY_NAME);
        cpw.mods.fml.common.registry.GameRegistry
            .registerTileEntity(OTEEva00EntryPlug.class, OTEEva00EntryPlug.REGISTRY_NAME);
        EssentiaGeneratorCompat.registerParts();
        new ItemLoader(event);
        new OreDictionaryLoader(event);
        OTHMobHandlerLoader.init();
        GameRegistry.registerTileEntity(OTERocketRender.class, "RocketRender");
        GameRegistry.registerBlock(RocketRenderBlock, RocketRenderBlock.getUnlocalizedName());
        proxy.preInit(event);
        MaterialsLoader.load();
        ItemAndBlockHandler.INSTANCE.run();
        AntimoniaBlocks.initialize();
        AntimoniaFluids.initialize();
        RossFluids.initialize();
        DeepSeikoBlocks.initialize();
        HyperologyCasings.initialize();
        BlockMiscCasings.initialize();
        NailongCasings.initialize();
        SolarMachineBlockLoader.initialize();
        IceServiceCover.register();
        // Preserve the old numeric ID even for chunks and inventories first read after a later restart.
        LegacyMetaBlocks.register(
            "microcosmControl",
            BlockMiscCasings.INSTANCE,
            BlockMiscCasings.MICROCOSM_CONTROL,
            "microcosm/control/0");
        com.newmaa.othtech.common.item.itemMisc.ItemBlackSunComponent.init();
        BlackSunFluids.initialize();
        LiquidSmog.initialize();
        com.newmaa.othtech.common.dimensions.solar.SolarCoreLoader.preInit(event);
        com.newmaa.othtech.common.dimensions.corona.CoronaLoader.preInit();
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        cpw.mods.fml.common.network.NetworkRegistry.INSTANCE
            .registerGuiHandler(this, new com.newmaa.othtech.common.container.AyanamiHandGuiHandler());
        MinecraftForge.EVENT_BUS.register(new EventPlayerDied());
        proxy.init(event);
        if (OTHMaterials.ManifestedPsionics != null) {
            ItemStack psionicIngot = GTOreDictUnificator.get(OrePrefixes.ingot, OTHMaterials.ManifestedPsionics, 1);
            if (psionicIngot != null) OTHItemList.ManifestedPsionics.set(psionicIngot);
        }
        MachineLoader.loadMachines();
        OTHCreativeBuild.register();
        new RegisterDimensions().init();
        com.newmaa.othtech.common.dimensions.solar.SolarCoreLoader.init();
        AntimoniaUndergroundFluids.register();
        Ross123bUndergroundFluids.register();
        NEIRecipeMaps.IMCSender();
        API.hideItem(new ItemStack(DeepSeikoBlocks.dsHolo));
        API.hideItem(new ItemStack(AntimoniaFluids.BlockAquaRegia));
        API.hideItem(new ItemStack(RossFluids.BlockLCL));
        API.hideItem(new ItemStack(RossFluids.BlockRawLCL));
        API.hideItem(new ItemStack(RocketRenderBlock));
        LegacyMetaBlocks.hideItems();
    }

    @Mod.EventHandler
    public void remapLegacyRegistrations(FMLMissingMappingsEvent event) {
        String legacyPrefix = LEGACY_MODID + ":";
        for (FMLMissingMappingsEvent.MissingMapping mapping : event.getAll()) {
            if (MintDieMigration.missing(mapping)) continue;
            // The crown and its ItemBlock keep damage 0. LegacyMetaBlocks handles the control block at damage 1.
            if ((MODID + ":divineAntimonyCrownCasing").equals(mapping.name)
                || (LEGACY_MODID + ":divineAntimonyCrownCasing").equals(mapping.name)) {
                if (mapping.type == Type.BLOCK) mapping.remap(BlockMiscCasings.INSTANCE);
                else if (mapping.type == Type.ITEM) mapping.remap(Item.getItemFromBlock(BlockMiscCasings.INSTANCE));
                continue;
            }
            if ((MODID + ":antimoniaStoneBlock").equals(mapping.name)
                || (LEGACY_MODID + ":antimoniaStoneBlock").equals(mapping.name)) {
                if (mapping.type == Type.BLOCK) {
                    mapping.remap(AntimoniaBlocks.blockAntimonias);
                } else if (mapping.type == Type.ITEM) {
                    mapping.remap(Item.getItemFromBlock(AntimoniaBlocks.blockAntimonias));
                }
                continue;
            }
            if ((MODID + ":blockCasingsHypero").equals(mapping.name)
                || (LEGACY_MODID + ":blockCasingsHypero").equals(mapping.name)) {
                if (mapping.type == Type.BLOCK) {
                    mapping.remap(HyperologyCasings.hyperologyCasings);
                } else if (mapping.type == Type.ITEM) {
                    mapping.remap(Item.getItemFromBlock(HyperologyCasings.hyperologyCasings));
                }
                continue;
            }
            if (mapping.type == Type.ITEM
                && (mapping.name.startsWith(MODID + ":") || mapping.name.startsWith(legacyPrefix))) {
                // Retired records have no replacement, under either spelling of the mod ID.
                switch (mapping.name.substring(mapping.name.indexOf(':') + 1)) {
                    case "runningHorse":
                    case "EVAA":
                    case "EVAB":
                    case "EVAC":
                    case "NGGU":
                        mapping.ignore();
                        continue;
                }
            }
            if ((MODID + ":speaking_stone_vanilla").equals(mapping.name)) {
                // The temporary comparison block is intentionally removed; do not block world loading for it.
                mapping.ignore();
                continue;
            }
            if ((MODID + ":ayanami_clone_pod").equals(mapping.name)
                || (LEGACY_MODID + ":ayanami_clone_pod").equals(mapping.name)) {
                // Removed content: discard legacy blocks/items rather than remapping them to live wrecks.
                mapping.ignore();
                continue;
            }
            if (!mapping.name.startsWith(legacyPrefix)) continue;

            String path = mapping.name.substring(legacyPrefix.length());
            if (mapping.type == Type.BLOCK) {
                Block target = GameRegistry.findBlock(MODID, path);
                if (target != null) {
                    mapping.remap(target);
                } else {
                    LOG.warn("No replacement block for legacy mapping {}", mapping.name);
                }
            } else if (mapping.type == Type.ITEM) {
                Item target = GameRegistry.findItem(MODID, path);
                if (target != null) {
                    mapping.remap(target);
                } else {
                    LOG.warn("No replacement item for legacy mapping {}", mapping.name);
                }
            }
        }
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        proxy.postInit(event);
        com.newmaa.othtech.common.dimensions.solar.SolarCoreLoader.postInit();
        // I Love Isa Mill
        LOG.info("The Isa Mill is invincible!");
        /**
         * By czqwq
         *
         */
        LOG.info("We can never repay NewMaa's kindness!");

        MachineLoader.loadMachinePostInit();
        ThaumcraftResearchCompat.register();
        SpacePumpingRecipes.RECIPES.put(Pair.of(2, 3), FluidRegistry.getFluidStack("cryotheum", 1792000));
        SpacePumpingRecipes.RECIPES.put(Pair.of(2, 4), FluidRegistry.getFluidStack("pyrotheum", 1792000));
        SpacePumpingRecipes.RECIPES.put(Pair.of(2, 5), FluidRegistry.getFluidStack("liquiddna", 1792000));
        SpacePumpingRecipes.RECIPES.put(Pair.of(2, 6), FluidRegistry.getFluidStack("chlorine", 1230000));
        SpacePumpingRecipes.RECIPES.put(Pair.of(2, 2), OTHMaterials.RawLCL.getFluid(1230000));
        API.addRecipeCatalyst(
            SpaceElevatorModulePumpT4.getInternalStack_unsafe(),
            "gtnhintergalactic.nei.SpacePumpModuleRecipeHandler");

    }

    @Mod.EventHandler
    public void completeInit(FMLLoadCompleteEvent event) {
        com.newmaa.othtech.common.dimensions.solar.SolarCoreLoader.loadComplete();
        safeStep("RecipeLoader.loadRecipes", RecipeLoader::loadRecipes);
        safeStep("RecipesDeepSeiko.loadCondensateRecipes", RecipesDeepSeiko::loadCondensateRecipes);
        safeStep("RecipesDeepSeiko.loadAssemblyLineRecipes", RecipesDeepSeiko::loadAssemblyLineRecipes);
        safeStep("EssentiaGeneratorResearch", EssentiaGeneratorCompat::registerResearch);
        safeStep("OTHBeeyonds", OTHBeeyonds::new);
        new RecipesBee().loadRecipes();
        LOG.info("completeInit: finished.");
    }

    private static void safeStep(String name, Runnable step) {
        try {
            step.run();
        } catch (Throwable t) {
            LOG.error("completeInit step '" + name + "' failed; skipped so world loading is not blocked", t);
        }
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        proxy.serverStarting(event);
        com.newmaa.othtech.network.music.BroadcastNetwork.start();
        AyanamiDialogue.start(event.getServer());
    }

    @Mod.EventHandler
    public void serverStopping(FMLServerStoppingEvent event) {
        com.newmaa.othtech.network.music.BroadcastNetwork.stop();
        AyanamiDialogue.stop();
    }

    @Mod.EventHandler
    public void serverAboutToStart(FMLServerAboutToStartEvent event) {
        VisualProspectingOreVeinBridge.ensureRegistered();
    }

    @Mod.EventHandler
    public void onServerStarted(FMLServerStartedEvent event) {}

    @Mod.EventHandler
    public void earlyGame(FMLPreInitializationEvent event) {
        Config.synchronizeConfiguration(event.getSuggestedConfigurationFile());
        if (gregtech.api.enums.Mods.BetterQuesting.isModLoaded() && Config.enableQuestInjection) {
            QuestLoader.registry();
        }
    }

    @Mod.EventHandler
    public void onLoadComplete(FMLLoadCompleteEvent event) {
        proxy.onLoadComplete(event);

    }

}
