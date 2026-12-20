package com.newmaa.othtech.recipe;

import static com.google.common.math.LongMath.pow;
import static com.newmaa.othtech.common.recipemap.Recipemaps.DeepSeikoAL;
import static com.newmaa.othtech.common.recipemap.Recipemaps.DeepSeikoBEC;
import static com.newmaa.othtech.utils.Utils.hasNullItem;
import static com.newmaa.othtech.utils.Utils.setStackSize;
import static gregtech.api.enums.ItemList.DysonSwarmModule;
import static gregtech.api.enums.Mods.GoodGenerator;
import static gregtech.api.enums.Mods.GraviSuite;
import static gregtech.api.enums.Mods.GregTech;
import static gregtech.api.enums.Mods.KekzTech;
import static gregtech.api.enums.Mods.PamsHarvestCraft;
import static gregtech.api.enums.Mods.SuperSolarPanels;
import static gregtech.api.enums.TierEU.RECIPE_LuV;
import static gregtech.api.enums.TierEU.RECIPE_UHV;
import static gregtech.api.enums.TierEU.RECIPE_UMV;
import static gregtech.api.enums.TierEU.RECIPE_UV;
import static gregtech.api.enums.TierEU.RECIPE_UXV;
import static gregtech.api.enums.TierEU.RECIPE_ZPM;
import static gregtech.api.util.GTModHandler.getModItem;
import static gregtech.api.util.GTRecipeBuilder.INGOTS;
import static gregtech.api.util.GTRecipeBuilder.MINUTES;
import static gregtech.api.util.GTRecipeBuilder.SECONDS;
import static gregtech.api.util.GTRecipeConstants.COMPRESSION_TIER;
import static gregtech.api.util.GTRecipeConstants.NANITE_TIERS;
import static gtPlusPlus.core.material.MaterialMisc.MUTATED_LIVING_SOLDER;
import static tectech.thing.CustomItemList.EOH_Reinforced_Spatial_Casing;
import static tectech.thing.CustomItemList.SpacetimeCompressionFieldGeneratorTier0;
import static tectech.thing.CustomItemList.SpacetimeCompressionFieldGeneratorTier1;
import static tectech.thing.CustomItemList.SpacetimeCompressionFieldGeneratorTier2;
import static tectech.thing.CustomItemList.SpacetimeCompressionFieldGeneratorTier3;
import static tectech.thing.CustomItemList.SpacetimeCompressionFieldGeneratorTier4;
import static tectech.thing.CustomItemList.SpacetimeCompressionFieldGeneratorTier5;
import static tectech.thing.CustomItemList.SpacetimeCompressionFieldGeneratorTier6;
import static tectech.thing.CustomItemList.SpacetimeCompressionFieldGeneratorTier7;
import static tectech.thing.CustomItemList.SpacetimeCompressionFieldGeneratorTier8;
import static tectech.thing.CustomItemList.TimeAccelerationFieldGeneratorTier0;
import static tectech.thing.CustomItemList.TimeAccelerationFieldGeneratorTier1;
import static tectech.thing.CustomItemList.TimeAccelerationFieldGeneratorTier2;
import static tectech.thing.CustomItemList.TimeAccelerationFieldGeneratorTier3;
import static tectech.thing.CustomItemList.TimeAccelerationFieldGeneratorTier4;
import static tectech.thing.CustomItemList.TimeAccelerationFieldGeneratorTier5;
import static tectech.thing.CustomItemList.TimeAccelerationFieldGeneratorTier6;
import static tectech.thing.CustomItemList.TimeAccelerationFieldGeneratorTier7;
import static tectech.thing.CustomItemList.TimeAccelerationFieldGeneratorTier8;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.oredict.OreDictionary;

import org.apache.commons.lang3.ArrayUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.dreammaster.block.BlockList;
import com.dreammaster.item.NHItemList;
import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.common.OTHItemList;
import com.newmaa.othtech.common.blocks.deepseiko.DeepSeikoBlocks;
import com.newmaa.othtech.common.blocks.deepseiko.DeepSeikoCasingMeta;
import com.newmaa.othtech.common.item.ItemLoader;
import com.newmaa.othtech.common.machine.OTEDeepSeiko;
import com.newmaa.othtech.common.recipemap.Recipemaps;
import com.newmaa.othtech.utils.ExternalRecipeItems;
import com.newmaa.othtech.utils.ModsEnum;
import com.newmaa.othtech.utils.RecipeBuilder;
import com.newmaa.othtech.utils.RecipeFluids;
import com.newmaa.othtech.utils.RecipeStacks;

import bartworks.common.loaders.ItemRegistry;
import bartworks.system.material.WerkstoffLoader;
import cpw.mods.fml.common.registry.GameRegistry;
import fox.spiteful.avaritia.items.LudicrousItems;
import goodgenerator.items.GGMaterial;
import goodgenerator.util.ItemRefer;
import gregtech.api.GregTechAPI;
import gregtech.api.casing.Casings;
import gregtech.api.enums.CondensateType;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.MetaTileEntityIDs;
import gregtech.api.enums.NaniteTier;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.TierEU;
import gregtech.api.objects.GTItemStack;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTRecipeBuilder;
import gregtech.api.util.GTRecipeConstants;
import gregtech.api.util.GTUtility;
import gregtech.common.items.MetaGeneratedItem01;
import gregtech.common.items.MetaGeneratedItem02;
import gregtech.common.items.MetaGeneratedItem03;
import gtPlusPlus.core.block.ModBlocks;
import gtPlusPlus.core.material.MaterialMisc;
import gtPlusPlus.core.material.MaterialsAlloy;
import gtPlusPlus.core.material.MaterialsElements;
import gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList;
import gtnhlanth.common.register.LanthItemList;
import gtnhlanth.common.register.WerkstoffMaterialPool;
import ic2.core.init.InternalName;
import tectech.recipe.TTRecipeAdder;
import tectech.recipe.TecTechRecipeMaps;
import tectech.thing.casing.TTCasingsContainer;
import tectech.thing.item.ItemAstralArrayFabricator;
import wanion.avaritiaddons.block.chest.infinity.BlockInfinityChest;

public class RecipesDeepSeiko implements IRecipePool {

    private static final Logger AL_LOG = LogManager.getLogger("123Technology/DeepSeikoAL");
    private static final Logger BEC_LOG = LogManager.getLogger("123Technology/DeepSeikoBEC");

    // ===================== [Recipe Registration] =====================

    @Override
    public void loadRecipes() {
        addRiceRecipe();
        addCasingRecipes();
        addRiceSingularityRecipe();
        addSpacetimeCoolingCore();
        addDeepSeikoBecRecipe();
        addDsCasingAssemblyLineRecipe();
        addAssemblyCasingAssemblyLineRecipe();
        addExoticCasingRecipes();
        addFinCasingRecipes();
        addCondensateAdapterBecRecipe();
        addComputeCenterBecRecipes();
        addUpgradeRecipes();
    }

    // ===================== [Rice and Cooling Components] =====================

    private void addRiceRecipe() {
        if (!PamsHarvestCraft.isModLoaded()) return;
        ItemStack rice = getModItem(PamsHarvestCraft.ID, "riceItem", 1, 0);
        if (hasNullItem(rice)) {
            OTHTechnology.LOG.warn("Pam's rice not found, white rice recipe skipped");
            return;
        }
        GTModHandler.addCraftingRecipe(
            OTHItemList.WhiteRice.get(2),
            new Object[] { "RRR", " B ", 'R', rice.copy(), 'B', new ItemStack(Items.bowl, 1) });
    }

    private void addRiceSingularityRecipe() {
        GTValues.RA.stdBuilder()
            .itemInputs(OTHItemList.WhiteRice.get(1234))
            .itemOutputs(OTHItemList.RiceSingularity.get(1))
            .metadata(COMPRESSION_TIER, 2)
            .duration(1234 * 20)
            .eut(RECIPE_UMV)
            .addTo(RecipeMaps.neutroniumCompressorRecipes);
    }

    private void addSpacetimeCoolingCore() {
        Item hardIce = GameRegistry.findItem("BiomesOPlenty", "hardIce");
        if (hardIce == null) hardIce = GameRegistry.findItem("BiomesOPlenty", "hard_ice");
        ItemStack[] inputs = new ItemStack[] { new ItemStack(Blocks.ice, 64), new ItemStack(Blocks.packed_ice, 64),
            hardIce == null ? null : new ItemStack(hardIce, 64), getModItem("etfuturum", "blue_ice", 64, 0),
            getModItem(GraviSuite.ID, "itemSimpleItem", 64, 2), RecipeStacks.casing(64, Casings.InfinityCooledCasing),
            ItemList.StableAdhesive.get(32), ItemList.EnergisedTesseract.get(16),
            GTOreDictUnificator.get("plateSuperdenseCallistoIce", 64),
            getModItem("universalsingularities", "universal.vanilla.singularity", 64, 3) };

        if (Arrays.stream(inputs)
            .anyMatch(Objects::isNull)) {
            OTHTechnology.LOG.warn("Spacetime Cooling Core recipe skipped: missing item inputs");
            return;
        }

        FluidStack water = Materials.Water.getFluid(123321);
        FluidStack coolant = FluidRegistry.getFluidStack(RecipeFluids.ic2FluidName(InternalName.fluidCoolant), 123321);
        FluidStack superCoolant = Materials.SuperCoolant.getFluid(123321);
        FluidStack spacetime = Materials.SpaceTime.getMolten(1017);
        if (water == null || coolant == null || superCoolant == null || spacetime == null) {
            OTHTechnology.LOG.warn("Spacetime Cooling Core recipe skipped: missing fluid inputs");
            return;
        }

        ItemStack researchItem = RecipeStacks.casing(1, Casings.HypercoolerCasing);
        boolean ok = TTRecipeAdder.addResearchableAssemblylineRecipe(
            researchItem,
            123_321_000,
            8192,
            2_000_000_000,
            4,
            inputs,
            new FluidStack[] { water, coolant, superCoolant, spacetime },
            OTHItemList.SpacetimeCoolingCore.get(1),
            6000,
            500_000_000);
        if (!ok) OTHTechnology.LOG.warn(
            "Failed to register Spacetime Cooling Core recipe (addResearchableAssemblylineRecipe returned false)");
    }

    // ===================== [Casings and Machine Components] =====================

    private void addCasingRecipes() {
        ItemStack[][] casings = {
            { stack(DeepSeikoCasingMeta.BLUBBER_FILLER, 4), stack(DeepSeikoCasingMeta.BLUBBER_CASING, 4),
                GTOreDictUnificator.get(OrePrefixes.plate, Materials.Lead, 8) },
            { stack(DeepSeikoCasingMeta.TAIL_FIN_FRAME, 4), stack(DeepSeikoCasingMeta.BLUBBER_CASING, 4),
                GTOreDictUnificator.get(OrePrefixes.frameGt, Materials.Titanium, 4) }, };
        for (ItemStack[] recipe : casings) {
            if (hasNullItem((Object[]) recipe)) continue;
            GTValues.RA.stdBuilder()
                .itemInputs(tail(recipe))
                .fluidInputs(
                    new FluidStack(
                        FluidRegistry.getFluid(
                            RecipeFluids.registryName(Materials.Polytetrafluoroethylene.mStandardMoltenFluid)),
                        288))
                .itemOutputs(recipe[0])
                .duration(100)
                .eut(TierEU.RECIPE_IV)
                .addTo(RecipeMaps.assemblerRecipes);
        }
    }

    private void addDsCasingAssemblyLineRecipe() {
        ItemStack[] inputs = new ItemStack[] {
            new ItemStack(GregTechAPI.sBlockMachines, 64, MetaTileEntityIDs.HULL_UIV.ID),
            RecipeStacks.exact(64, ItemList.Electric_Motor_UIV), RecipeStacks.exact(48, ItemList.Sensor_UIV),
            RecipeStacks.exact(32, ItemList.Field_Generator_UIV),
            RecipeStacks
                .generated(64, MetaGeneratedItem03.INSTANCE, OrePrefixes.plateSuperdense, Materials.ProtoHalkonite),
            RecipeStacks.generated(64, MetaGeneratedItem02.INSTANCE, OrePrefixes.gearGt, Materials.Hexanite),
            RecipeStacks.generated(64, MetaGeneratedItem02.INSTANCE, OrePrefixes.itemCasing, Materials.Hexanite),
            RecipeStacks.casing(32, Casings.EternalCoilBlock), RecipeStacks.casing(8, Casings.HypercoolerCasing),
            (GregTechAPI.sPreloadStarted && gregtech.api.enums.Mods.BartWorks.isModLoaded()
                ? RecipeStacks.exact(32, ItemRegistry.bw_realglas2, 4)
                : null),
            RecipeStacks.exact(48, GregTechAPI.sBlockFrames, Materials.SpaceTime.getId()),
            RecipeStacks.exact(32, GregTechAPI.sBlockFrames, Materials.ProtoHalkonite.getId()),
            RecipeStacks.exact(64, GregTechAPI.sBlockSheetmetalGT, Materials.EnrichedHolmium.getId()) };
        if (hasNullItem((Object[]) inputs)) {
            OTHTechnology.LOG.warn("[DeepSeiko] Blubber Casing assembly line recipe skipped: missing item inputs");
            return;
        }

        FluidStack spacetime = moltenOrFluid(Materials.SpaceTime, 1000);
        FluidStack solder = MaterialMisc.MUTATED_LIVING_SOLDER.getFluidStack(12_300);
        FluidStack superconductor = moltenOrFluid(Materials.SuperconductorUIVBase, 5000);
        FluidStack shiftedSuperfluid = Materials.DimensionallyShiftedSuperfluid.getFluid(100_000);
        if (hasNullItem((Object[]) new FluidStack[] { spacetime, solder, superconductor, shiftedSuperfluid })) {
            OTHTechnology.LOG.warn("[DeepSeiko] Blubber Casing assembly line recipe skipped: missing fluid inputs");
            return;
        }

        ItemStack research = OTHItemList.RiceSingularity.get(1);
        if (hasNullItem((Object) research)) {
            OTHTechnology.LOG
                .warn("[DeepSeiko] Blubber Casing assembly line recipe skipped: Rice Singularity not found");
            return;
        }
        try {
            boolean ok = TTRecipeAdder.addResearchableAssemblylineRecipe(
                research,
                16_777_216,
                2048,
                201_234_576,
                1,
                inputs,
                new FluidStack[] { spacetime, solder, superconductor, shiftedSuperfluid },
                new ItemStack(DeepSeikoBlocks.dsCasing, 64, DeepSeikoCasingMeta.BLUBBER_CASING),
                20 * 300,
                (int) RECIPE_UMV);
            if (ok) {
                OTHTechnology.LOG.info(
                    "[DeepSeiko] Registered Blubber Casing Research Station/assembly line recipe (16777216/2048 → 8192 s of research, 6000 ticks of assembly)");
            } else {
                OTHTechnology.LOG.warn(
                    "[DeepSeiko] Failed to register Blubber Casing Research Station/assembly line recipe (TTRecipeAdder returned false)");
            }
        } catch (Throwable t) {
            OTHTechnology.LOG
                .error("[DeepSeiko] Exception registering Blubber Casing Research Station/assembly line recipe", t);
        }
    }

    private void addAssemblyCasingAssemblyLineRecipe() {
        ItemStack[] inputs = new ItemStack[] {
            (GregTechAPI.sPreloadStarted && gregtech.api.enums.Mods.GoodGenerator.isModLoaded()
                ? RecipeStacks.exact(1, ItemRefer.Compassline_Casing_UIV.get(1))
                : null),
            RecipeStacks.exact(4, ItemList.Robot_Arm_UIV),
            RecipeStacks.generated(8, MetaGeneratedItem02.INSTANCE, OrePrefixes.rotor, Materials.SpaceTime),
            RecipeStacks.generated(16, MetaGeneratedItem02.INSTANCE, OrePrefixes.spring, Materials.SpaceTime),
            new ItemStack(GregTechAPI.sBlockMachines, 16, MetaTileEntityIDs.GT4_Multi_Crafter.ID),
            RecipeStacks.exact(1, ItemList.Hatch_CraftingInput_Bus_Slave),
            (GregTechAPI.sPreloadStarted && gregtech.api.enums.Mods.GTNHIntergalactic.isModLoaded()
                ? RecipeStacks.exact(8, GregTechAPI.sBlockCasingsDyson, 4)
                : null),
            RecipeStacks.exact(64, ItemList.Circuit_Chip_APIC),
            RecipeStacks.generated(2, MetaGeneratedItem03.INSTANCE, OrePrefixes.plateSuperdense, Materials.Mellion),
            RecipeStacks
                .generated(4, MetaGeneratedItem03.INSTANCE, OrePrefixes.plateSuperdense, Materials.ProtoHalkonite),
            RecipeStacks.exact(2, GregTechAPI.sBlockSheetmetalGT, Materials.SpaceTime.getId()),
            new ItemStack(DeepSeikoBlocks.dsCasing, 1, DeepSeikoCasingMeta.BLUBBER_CASING) };
        if (hasNullItem((Object[]) inputs)) {
            OTHTechnology.LOG
                .warn("[DeepSeiko] Assembly Chamber Casing assembly line recipe skipped: missing item inputs");
            return;
        }
        FluidStack solder = mutatedLivingSolder(12_000);
        FluidStack spacetime = moltenOrFluid(Materials.SpaceTime, 24_000);
        FluidStack hypogen = fluidByNames(
            30_000,
            RecipeFluids.gtppMoltenName(MaterialsElements.STANDALONE.HYPOGEN),
            "hypogen",
            "liquid_hypogen");
        FluidStack superconductor = moltenOrFluid(Materials.SuperconductorUIVBase, 6000);
        if (hasNullItem((Object[]) new FluidStack[] { solder, spacetime, hypogen, superconductor })) {
            OTHTechnology.LOG
                .warn("[DeepSeiko] Assembly Chamber Casing assembly line recipe skipped: missing fluid inputs");
            return;
        }
        ItemStack research = OTHItemList.SpacetimeCoolingCore.get(1);
        if (hasNullItem((Object) research)) {
            OTHTechnology.LOG.warn(
                "[DeepSeiko] Assembly Chamber Casing assembly line recipe skipped: Spacetime Cooling Core not found");
            return;
        }
        try {
            boolean ok = TTRecipeAdder.addResearchableAssemblylineRecipe(
                research,
                32_777_216,
                4096,
                Integer.MAX_VALUE,
                1,
                inputs,
                new FluidStack[] { solder, spacetime, hypogen, superconductor },
                new ItemStack(DeepSeikoBlocks.dsCasing, 12, DeepSeikoCasingMeta.ASSEMBLY_CASING),
                20 * 300,
                (int) RECIPE_UMV);
            if (ok) {
                OTHTechnology.LOG.info(
                    "[DeepSeiko] Registered Assembly Chamber Casing Research Station/assembly line recipe (32777216/4096 → 8000 s)");
            } else {
                OTHTechnology.LOG.warn(
                    "[DeepSeiko] Failed to register Assembly Chamber Casing Research Station/assembly line recipe (TTRecipeAdder returned false)");
            }
        } catch (Throwable t) {
            OTHTechnology.LOG.error(
                "[DeepSeiko] Exception registering Assembly Chamber Casing Research Station/assembly line recipe",
                t);
        }
    }

    private void addExoticCasingRecipes() {
        ItemStack blubber = new ItemStack(DeepSeikoBlocks.dsCasing, 8, DeepSeikoCasingMeta.BLUBBER_CASING);

        ItemStack[] darkInputs = new ItemStack[] { blubber,
            RecipeStacks.exact(64, GregTechAPI.sBlockSheetmetalGT, Materials.Shadow.getId()),
            RecipeStacks.exact(32, GregTechAPI.sBlockMetal9, 4), exoticCircuit(8),
            new ItemStack(GregTechAPI.sBlockMachines, 2, 2086) };
        if (!hasNullItem((Object[]) darkInputs)) {
            try {
                GTValues.RA.stdBuilder()
                    .itemInputs(darkInputs)
                    .fluidInputs(mutatedLivingSolder(16_000))
                    .itemOutputs(new ItemStack(DeepSeikoBlocks.dsCasing, 8, DeepSeikoCasingMeta.BLUBBER_DARK))
                    .duration(20 * 300)
                    .eut(TierEU.RECIPE_UIV)
                    .addTo(RecipeMaps.assemblerRecipes);
            } catch (Throwable t) {
                OTHTechnology.LOG.error("[DeepSeiko] Failed to register Blubber Casing (Dark) recipe", t);
            }
        } else {
            OTHTechnology.LOG.warn("[DeepSeiko] Blubber Casing (Dark) recipe skipped: missing item inputs");
        }

        ItemStack[] lightInputs = new ItemStack[] { blubber, GTUtility.getIntegratedCircuit(5),
            RecipeStacks.exact(16, GregTechAPI.sBlockFrames, Materials.Hexanite.getId()),
            RecipeStacks.exact(8, LudicrousItems.resource, 8), exoticCircuit(8),
            RecipeStacks.exact(64, GregTechAPI.sBlockSheetmetalGT, Materials.Tantalum.getId()) };
        if (!hasNullItem((Object[]) lightInputs)) {
            try {
                GTValues.RA.stdBuilder()
                    .itemInputs(lightInputs)
                    .fluidInputs(mutatedLivingSolder(16_000))
                    .itemOutputs(new ItemStack(DeepSeikoBlocks.dsCasing, 8, DeepSeikoCasingMeta.BLUBBER_LIGHT))
                    .duration(20 * 300)
                    .eut(TierEU.RECIPE_UIV)
                    .addTo(RecipeMaps.assemblerRecipes);
            } catch (Throwable t) {
                OTHTechnology.LOG.error("[DeepSeiko] Failed to register Blubber Casing (Light Blue) recipe", t);
            }
        } else {
            OTHTechnology.LOG.warn("[DeepSeiko] Blubber Casing (Light Blue) recipe skipped: missing item inputs");
        }

        ItemStack[] grilleInputs = new ItemStack[] { GTUtility.getIntegratedCircuit(7),
            RecipeStacks.exact(64, BlockList.NeutroniumBars.block, 0),
            RecipeStacks.exact(4, ItemList.Electric_Pump_UIV), new ItemStack(GregTechAPI.sBlockMachines, 8, 5306),
            RecipeStacks.exact(4, ItemList.FluidRegulator_UIV),
            RecipeStacks.generated(32, MetaGeneratedItem01.INSTANCE, OrePrefixes.plateDense, Materials.ProtoHalkonite),
            RecipeStacks.exact(16, ItemList.PseudoStar),
            RecipeStacks.generated(16, MetaGeneratedItem03.INSTANCE, OrePrefixes.nanite, Materials.TranscendentMetal) };
        if (!hasNullItem((Object[]) grilleInputs)) {
            try {
                GTValues.RA.stdBuilder()
                    .itemInputs(grilleInputs)
                    .itemOutputs(new ItemStack(DeepSeikoBlocks.dsCasing, 8, DeepSeikoCasingMeta.BALEEN_GRILLE))
                    .duration(20 * 120)
                    .eut(TierEU.RECIPE_UIV)
                    .addTo(RecipeMaps.assemblerRecipes);
                OTHTechnology.LOG.info(
                    "[DeepSeiko] Registered Baleen Grille recipe in the Assembler because the original Macerator has only one input slot");
            } catch (Throwable t) {
                OTHTechnology.LOG.error("[DeepSeiko] Failed to register Baleen Grille recipe", t);
            }
        } else {
            OTHTechnology.LOG.warn("[DeepSeiko] Baleen Grille recipe skipped: missing item inputs");
        }
    }

    private void addFinCasingRecipes() {
        int[] circuits = { 2, 3, 4 };
        int[] metas = { DeepSeikoCasingMeta.FIN_TIME, DeepSeikoCasingMeta.FIN_SPACE, DeepSeikoCasingMeta.FIN_STAB };
        String[] names = { "Left Fin (time)", "Right Fin (space)", "Top Fin (stability)" };
        for (int i = 0; i < metas.length; ++i) {
            ItemStack casing = new ItemStack(DeepSeikoBlocks.dsCasing, 1, DeepSeikoCasingMeta.BLUBBER_CASING);
            ItemStack rice = OTHItemList.WhiteRice.get(1);
            ItemStack output = new ItemStack(DeepSeikoBlocks.dsCasing, 1, metas[i]);
            if (hasNullItem(casing, rice, output)) {
                OTHTechnology.LOG.warn("[DeepSeiko] {} recipe skipped: missing item inputs", names[i]);
                continue;
            }
            try {
                GTValues.RA.stdBuilder()
                    .itemInputs(casing, rice, GTUtility.getIntegratedCircuit(circuits[i]))
                    .itemOutputs(output)
                    .duration(20 * 30)
                    .eut(RECIPE_UMV)
                    .addTo(RecipeMaps.assemblerRecipes);
            } catch (Throwable t) {
                OTHTechnology.LOG.error("[DeepSeiko] Failed to register {} recipe", names[i], t);
            }
        }
        OTHTechnology.LOG.info(
            "[DeepSeiko] Registered all three fin recipes (programmed circuits: Left Fin 2 / Right Fin 3 / Top Fin 4)");
    }

    // ===================== [Condensate Assembly Recipes] =====================

    private void addDeepSeikoBecRecipe() {
        ItemStack exoticCircuit = GTOreDictUnificator.get("circuitExotic", 48);
        if (exoticCircuit == null) {
            exoticCircuit = ItemList.Circuit_ExoticMainframe.get(48);
            OTHTechnology.LOG.warn(
                "[DeepSeiko] Ore Dictionary entry circuitExotic not found. Falling back to Circuit_ExoticMainframe ×48");
        }
        ItemStack[] inputs = new ItemStack[] { OTHItemList.RiceSingularity.get(8),
            OTHItemList.SpacetimeCoolingCore.get(16), exoticCircuit,
            RecipeStacks.casing(32, Casings.InfinityCooledCasing),
            new ItemStack(GregTechAPI.sBlockMachines, 64, MetaTileEntityIDs.ASSEMBLING_LINE_CONTROLLER.ID),
            new ItemStack(GregTechAPI.sBlockMachines, 64, MetaTileEntityIDs.AdvancedAssline.ID),
            new ItemStack(GregTechAPI.sBlockMachines, 64, MetaTileEntityIDs.CircuitAssemblyLine.ID),
            new ItemStack(GregTechAPI.sBlockMachines, 64, MetaTileEntityIDs.ComponentAssemblyLine.ID),
            RecipeStacks.exact(32, ItemList.Gravitational_Lens),
            new ItemStack(GregTechAPI.sBlockMachines, 16, MetaTileEntityIDs.UncertaintyResolution.ID),
            RecipeStacks.exact(48, ItemList.Field_Generator_UIV),
            GTModHandler.getModItem("OpenComputers", "item", 32, 44),
            GTModHandler.getModItem("OpenComputers", "item", 32, 10),
            GTModHandler.getModItem("computronics", "computronics.ocSpecialParts", 8) };
        if (hasNullItem((Object[]) inputs)) {
            OTHTechnology.LOG.warn(
                "[DeepSeiko] DeepSeiko the Big Fat Fish controller condensate recipe skipped: missing item inputs (check OpenComputers/computronics/gt.metaitem)");
            return;
        }
        final int condAmount = 123_264;
        FluidStack[] fluids = new FluidStack[] { entangled(CondensateType.Time, condAmount),
            entangled(CondensateType.Space, condAmount), entangled(CondensateType.Infinity, condAmount),
            entangled(CondensateType.TranscendentMetal, condAmount) };
        if (hasNullItem((Object[]) fluids)) {
            OTHTechnology.LOG.warn(
                "[DeepSeiko] DeepSeiko the Big Fat Fish controller condensate recipe skipped: missing condensate fluids");
            return;
        }
        NaniteTier[] nanites = new NaniteTier[] { NaniteTier.Gold, NaniteTier.Gold, NaniteTier.Gold, NaniteTier.Gold,
            NaniteTier.Carbon, NaniteTier.Carbon, NaniteTier.Silver, NaniteTier.Silver, NaniteTier.Transcendent,
            NaniteTier.Transcendent, NaniteTier.Transcendent, NaniteTier.Carbon, NaniteTier.Carbon,
            NaniteTier.Transcendent };
        try {
            GTValues.RA.stdBuilder()
                .itemInputs(inputs)
                .fluidInputs(fluids)
                .itemOutputs(OTHItemList.DeepSeiko.get(1))
                .metadata(NANITE_TIERS, nanites)
                .duration(20 * 300_000)
                .eut(RECIPE_UMV)
                .addTo(TecTechRecipeMaps.condensateAssemblingRecipes);
            OTHTechnology.LOG.info(
                "[DeepSeiko] Registered DeepSeiko the Big Fat Fish controller condensate (BEC) recipe (14 item inputs, 4 condensates, 6000000 ticks, condensate amount {})",
                condAmount);
        } catch (Throwable t) {
            OTHTechnology.LOG.error(
                "[DeepSeiko] Failed to register DeepSeiko the Big Fat Fish controller condensate (BEC) recipe",
                t);
        }
    }

    private void addCondensateAdapterBecRecipe() {
        ItemStack[] inputs = new ItemStack[] { OTHItemList.DeepSeiko.get(1),
            new ItemStack(DeepSeikoBlocks.dsCasing, 16, DeepSeikoCasingMeta.BLUBBER_CASING),
            new ItemStack(DeepSeikoBlocks.dsCasing, 16, DeepSeikoCasingMeta.BLUBBER_LIGHT),
            new ItemStack(DeepSeikoBlocks.dsCasing, 16, DeepSeikoCasingMeta.BLUBBER_DARK),
            new ItemStack(DeepSeikoBlocks.dsCasing, 32, DeepSeikoCasingMeta.BALEEN_GRILLE),
            RecipeStacks.exact(64, ItemList.MetaMaterial_Shielding1),
            RecipeStacks.exact(64, ItemList.MetaMaterial_Waveguide1),
            RecipeStacks.exact(64, ItemList.MetaMaterial_EnergyConduit1),
            RecipeStacks.exact(32, ItemList.MetaMaterial_ElectrograviticValve1), exoticCircuit(64),
            RecipeStacks.exact(16, GregTechAPI.sBlockFrames, Materials.SpaceTime.getId()),
            (GregTechAPI.sPreloadStarted && gregtech.api.enums.Mods.GTPlusPlus.isModLoaded()
                ? RecipeStacks.exact(16, ModBlocks.blockCasings5Misc, 10)
                : null),
            ExternalRecipeItems.aeItem(1, ExternalRecipeItems.AeItem.SINGULARITY_CELL),
            ExternalRecipeItems.aeFluidItem(1, ExternalRecipeItems.AeFluidItem.SINGULARITY_CELL),
            RecipeStacks.exact(16, NHItemList.PikoCircuitHeavenly.item, 0),
            RecipeStacks.exact(64, ItemLoader.itemWhiteRice, 0) };
        if (hasNullItem((Object[]) inputs)) {
            OTHTechnology.LOG.warn("[DeepSeiko] Condensate Adapter recipe skipped: missing item inputs");
            return;
        }
        FluidStack time = entangled(CondensateType.Time, 1_008_000);
        FluidStack space = entangled(CondensateType.Space, 1_008_000);
        FluidStack spacetime = entangled(CondensateType.SpaceTime, 3_024_000);
        FluidStack hypogen = entangled(CondensateType.Hypogen, 1_481_328);
        if (hasNullItem((Object[]) new FluidStack[] { time, space, spacetime, hypogen })) {
            OTHTechnology.LOG.warn("[DeepSeiko] Condensate Adapter recipe skipped: missing condensate fluids");
            return;
        }
        NaniteTier[] nanites = new NaniteTier[] { NaniteTier.SixPhasedCopper, NaniteTier.Carbon, NaniteTier.Silver,
            NaniteTier.Gold, NaniteTier.Transcendent, NaniteTier.Gold, NaniteTier.Gold, NaniteTier.Gold,
            NaniteTier.Gold, NaniteTier.Carbon, NaniteTier.Transcendent, NaniteTier.Carbon, NaniteTier.Transcendent,
            NaniteTier.Transcendent, NaniteTier.Carbon, NaniteTier.Carbon };
        try {
            GTValues.RA.stdBuilder()
                .itemInputs(inputs)
                .fluidInputs(time, space, spacetime, hypogen)
                .itemOutputs(new ItemStack(DeepSeikoBlocks.dsCasing, 4, DeepSeikoCasingMeta.CONDENSATE_ADAPTER))
                .metadata(NANITE_TIERS, nanites)
                .duration(20 * 999_999)
                .eut(RECIPE_UMV)
                .addTo(TecTechRecipeMaps.condensateAssemblingRecipes);
            OTHTechnology.LOG
                .info("[DeepSeiko] Registered Condensate Adapter condensate recipe (16 item inputs, 4 condensates)");
        } catch (Throwable t) {
            OTHTechnology.LOG.error("[DeepSeiko] Failed to register Condensate Adapter condensate recipe", t);
        }
    }

    private void addComputeCenterBecRecipes() {
        ItemStack[] d99Inputs = new ItemStack[] { cosmicCircuit(4),
            RecipeStacks.exact(8, NHItemList.QuantumCircuitHeavenly.item, 0),
            RecipeStacks.exact(1, ItemList.Transdimensional_Alignment_Matrix),
            RecipeStacks.generated(64, MetaGeneratedItem01.INSTANCE, OrePrefixes.ring, Materials.WhiteDwarfMatter),
            RecipeStacks.generated(48, MetaGeneratedItem01.INSTANCE, OrePrefixes.ring, Materials.BlackDwarfMatter),
            RecipeStacks.generated(32, MetaGeneratedItem01.INSTANCE, OrePrefixes.ring, Materials.Universium),
            OTHItemList.SpacetimeCoolingCore.get(16) };
        if (hasNullItem((Object[]) d99Inputs)) {
            OTHTechnology.LOG.warn("[DeepSeiko] D99 Compute Center recipe skipped: missing item inputs");
        } else {
            try {
                GTValues.RA.stdBuilder()
                    .itemInputs(d99Inputs)
                    .fluidInputs(
                        entangled(CondensateType.QuarkGluonPlasma, 7200),
                        entangled(CondensateType.BoundlessCosmicSolder, 15000),
                        entangled(CondensateType.Universium, 3600))
                    .itemOutputs(computeCenter(8, 0))
                    .metadata(
                        NANITE_TIERS,
                        new NaniteTier[] { NaniteTier.Gold, NaniteTier.Transcendent, NaniteTier.SixPhasedCopper,
                            NaniteTier.WhiteDwarf, NaniteTier.BlackDwarf, NaniteTier.Universium,
                            NaniteTier.Universium })
                    .duration(20 * 999_999)
                    .eut(TierEU.RECIPE_UXV)
                    .addTo(TecTechRecipeMaps.condensateAssemblingRecipes);
                OTHTechnology.LOG
                    .info("[DeepSeiko] Registered D99 Compute Center condensate recipe (7 item inputs, 3 condensates)");
            } catch (Throwable t) {
                OTHTechnology.LOG.error("[DeepSeiko] Failed to register D99 Compute Center recipe", t);
            }
        }

        ItemStack[] d199Inputs = new ItemStack[] { RecipeStacks.exact(8, NHItemList.PlanckCircuit.item, 0),
            RecipeStacks.exact(16, ItemList.CalabiYauManifold), OTHItemList.beeMagM.get(32),
            RecipeStacks.exact(2, ItemList.Sensor_UXV), RecipeStacks.exact(2, ItemList.Emitter_UXV),
            RecipeStacks.exact(1, ItemList.Field_Generator_UXV), computeCenter(8, 0),
            OTHItemList.SpacetimeCoolingCore.get(32) };
        if (hasNullItem((Object[]) d199Inputs)) {
            OTHTechnology.LOG.warn("[DeepSeiko] D199 Compute Center recipe skipped: missing item inputs");
        } else {
            try {
                GTValues.RA.stdBuilder()
                    .itemInputs(d199Inputs)
                    .fluidInputs(
                        entangled(CondensateType.BoundlessCosmicSolder, 720_000),
                        entangled(CondensateType.MagMatter, 144_000),
                        entangled(CondensateType.Eternity, 2_880_000))
                    .itemOutputs(computeCenter(8, 1))
                    .metadata(
                        NANITE_TIERS,
                        new NaniteTier[] { NaniteTier.Transcendent, NaniteTier.SixPhasedCopper, NaniteTier.WhiteDwarf,
                            NaniteTier.BlackDwarf, NaniteTier.Universium, NaniteTier.Eternity, NaniteTier.Eternity,
                            NaniteTier.Eternity })
                    .duration(20 * 2_999_999)
                    .eut(TierEU.RECIPE_UXV)
                    .addTo(TecTechRecipeMaps.condensateAssemblingRecipes);
                OTHTechnology.LOG.info(
                    "[DeepSeiko] Registered D199 Compute Center condensate recipe (8 item inputs, 3 condensates)");
            } catch (Throwable t) {
                OTHTechnology.LOG.error("[DeepSeiko] Failed to register D199 Compute Center recipe", t);
            }
        }

        ItemStack[] d999Inputs = new ItemStack[] { RecipeStacks.exact(64, NHItemList.PlanckCircuit.item, 0),
            (GregTechAPI.sPreloadStarted && gregtech.api.enums.Mods.TecTech.isModLoaded()
                ? RecipeStacks.exact(32, TTCasingsContainer.GodforgeCasings, 7)
                : null),
            RecipeStacks.generated(16, MetaGeneratedItem02.INSTANCE, OrePrefixes.gemExquisite, Materials.Amalgatite),
            ExternalRecipeItems.aeItem(1, ExternalRecipeItems.AeItem.UNIVERSE_CELL),
            ExternalRecipeItems.aeFluidItem(1, ExternalRecipeItems.AeFluidItem.UNIVERSE_CELL),
            RecipeStacks.generated(64, MetaGeneratedItem03.INSTANCE, OrePrefixes.nanite, Materials.MagMatter),
            RecipeStacks.generated(32, MetaGeneratedItem03.INSTANCE, OrePrefixes.plateSuperdense, Materials.Eternity),
            computeCenter(16, 1),
            (GregTechAPI.sPreloadStarted && gregtech.api.enums.Mods.GoodGenerator.isModLoaded()
                ? RecipeStacks.exact(12, ItemRefer.Compassline_Casing_UXV.get(1))
                : null),
            ExternalRecipeItems.aeItem(8, ExternalRecipeItems.AeItem.SINGULARITY_CRAFTING_STORAGE),
            (GregTechAPI.sPreloadStarted && gregtech.api.enums.Mods.TecTech.isModLoaded()
                ? RecipeStacks.exact(64, TTCasingsContainer.SpacetimeCompressionFieldGenerators, 8)
                : null),
            (GregTechAPI.sPreloadStarted && gregtech.api.enums.Mods.TecTech.isModLoaded()
                ? RecipeStacks.exact(64, TTCasingsContainer.TimeAccelerationFieldGenerator, 8)
                : null),
            (GregTechAPI.sPreloadStarted && gregtech.api.enums.Mods.TecTech.isModLoaded()
                ? RecipeStacks.exact(64, TTCasingsContainer.StabilisationFieldGenerators, 8)
                : null),
            (GregTechAPI.sPreloadStarted && gregtech.api.enums.Mods.TecTech.isModLoaded()
                ? RecipeStacks.exact(1, ItemAstralArrayFabricator.INSTANCE, 0)
                : null),
            RecipeStacks.generated(64, MetaGeneratedItem03.INSTANCE, OrePrefixes.plateSuperdense, Materials.MHDCSM),
            RecipeStacks.exact(16, ItemList.Emitter_UXV) };
        if (hasNullItem((Object[]) d999Inputs)) {
            OTHTechnology.LOG.warn("[DeepSeiko] D999 Compute Center recipe skipped: missing item inputs");
        } else {
            try {
                GTValues.RA.stdBuilder()
                    .itemInputs(d999Inputs)
                    .fluidInputs(
                        entangled(CondensateType.MHDCSM, 1_008_000),
                        entangled(CondensateType.MagMatter, 1_008_000),
                        entangled(CondensateType.Universium, 1_008_000),
                        entangled(CondensateType.Eternity, 1_008_000))
                    .itemOutputs(computeCenter(8, 2))
                    .metadata(
                        NANITE_TIERS,
                        new NaniteTier[] { NaniteTier.SixPhasedCopper, NaniteTier.WhiteDwarf, NaniteTier.BlackDwarf,
                            NaniteTier.Universium, NaniteTier.Universium, NaniteTier.Eternity, NaniteTier.Eternity,
                            NaniteTier.Eternity, NaniteTier.MagMatter, NaniteTier.MagMatter, NaniteTier.Eternity,
                            NaniteTier.Universium, NaniteTier.BlackDwarf, NaniteTier.WhiteDwarf, NaniteTier.Eternity,
                            NaniteTier.MagMatter })
                    .duration(20 * 9_999_999)
                    .eut(TierEU.RECIPE_MAX)
                    .addTo(TecTechRecipeMaps.condensateAssemblingRecipes);
                OTHTechnology.LOG.info(
                    "[DeepSeiko] Registered D999 Compute Center condensate recipe (16 item inputs, 4 condensates)");
            } catch (Throwable t) {
                OTHTechnology.LOG.error("[DeepSeiko] Failed to register D999 Compute Center recipe", t);
            }
        }
    }

    // ===================== [Upgrade Display Recipes] =====================

    private void addUpgradeRecipes() {
        ItemStack[] req = OTEDeepSeiko.getUpgradeRequirements();
        ItemStack bec = req[0], ultCasing = req[2], ultMagmatter = req[3], ultStargate = req[4];
        int added = 0;

        if (!hasNullItem((Object) bec)) {
            added += addUpgradeRecipeSafely(
                "BEC unlock",
                bec,
                StatCollector.translateToLocal("oth.recipe.deepSeiko.unlockCondensate"),
                StatCollector.translateToLocal("oth.recipe.deepSeiko.condensateRequirement"));
        }

        ItemStack[] tierRefs = OTEDeepSeiko.getNaniteRefsByTier();
        int variants = 0;
        for (int tier = 1; tier <= tierRefs.length; tier++) {
            ItemStack ref = tierRefs[tier - 1];
            if (hasNullItem((Object) ref)) continue;
            ItemStack sixtyFour = ref.copy();
            sixtyFour.stackSize = OTEDeepSeiko.NANITE_PER_TIER;
            variants += addUpgradeRecipeSafely(
                "Nanite T" + (tier - 1) + " to T" + tier,
                sixtyFour,
                StatCollector.translateToLocalFormatted("oth.recipe.deepSeiko.naniteUpgrade", tier - 1, tier),
                StatCollector.translateToLocalFormatted(
                    "oth.recipe.deepSeiko.naniteRequirement",
                    OTEDeepSeiko.NANITE_PER_TIER,
                    tier));
        }
        if (variants == 0) {
            OTHTechnology.LOG
                .warn("[DeepSeiko] Skipped swarm upgrade NEI recipes because no nanites were available at any tier");
        }
        added += variants;

        if (!hasNullItem(ultCasing, ultMagmatter, ultStargate)) {
            try {
                GTValues.RA.stdBuilder()
                    .itemInputsUnsafe(ultCasing, ultMagmatter, ultStargate)
                    .duration(1)
                    .eut(1)
                    .fake()
                    .setNEIDesc(
                        StatCollector.translateToLocal("oth.recipe.deepSeiko.ultimateUpgrade"),
                        StatCollector.translateToLocalFormatted(
                            "oth.recipe.deepSeiko.ultimateRequirement",
                            OTEDeepSeiko.getUltCasingCount(),
                            OTEDeepSeiko.getUltMagmatterCount(),
                            OTEDeepSeiko.getUltStargateCount()))
                    .addTo(Recipemaps.DeepSeikoUpgrade);
                added++;
            } catch (Throwable t) {
                OTHTechnology.LOG.error(
                    "[DeepSeiko] Skipped Ultimate upgrade NEI recipe after a generation error (machine functionality is unaffected)",
                    t);
            }
        }

        OTHTechnology.LOG.info("[DeepSeiko] Added {} Machine Upgrade NEI recipes", added);
    }

    private int addUpgradeRecipeSafely(String label, ItemStack input, String... neiDesc) {
        try {
            GTValues.RA.stdBuilder()
                .itemInputsUnsafe(input)
                .duration(1)
                .eut(1)
                .fake()
                .setNEIDesc(neiDesc)
                .addTo(Recipemaps.DeepSeikoUpgrade);
            return 1;
        } catch (Throwable t) {
            OTHTechnology.LOG
                .error("[DeepSeiko] Failed to generate Machine Upgrade NEI recipe (" + label + "), skipped", t);
            return 0;
        }
    }

    // ===================== [Recipe Helpers] =====================

    private static FluidStack fluidByNames(int amount, String... names) {
        for (String name : names) {
            FluidStack stack = FluidRegistry.getFluidStack(name, amount);
            if (stack != null) return stack;
        }
        return null;
    }

    private static FluidStack moltenOrFluid(Materials material, int amount) {
        FluidStack molten = material.getMolten(amount);
        return molten != null ? molten : material.getFluid(amount);
    }

    private static ItemStack exoticCircuit(int amount) {
        ItemStack stack = GTOreDictUnificator.get("circuitExotic", amount);
        if (stack == null) {
            stack = ItemList.Circuit_ExoticMainframe.get(amount);
            OTHTechnology.LOG.warn(
                "[DeepSeiko] Ore Dictionary entry circuitExotic not found. Falling back to Circuit_ExoticMainframe ×{}",
                amount);
        }
        return stack;
    }

    private static FluidStack mutatedLivingSolder(int amount) {
        return MaterialMisc.MUTATED_LIVING_SOLDER.getFluidStack(amount);
    }

    private static ItemStack cosmicCircuit(int amount) {
        ItemStack stack = GTOreDictUnificator.get("circuitCosmic", amount);
        if (stack == null) {
            stack = ItemList.Circuit_CosmicMainframe.get(amount);
            OTHTechnology.LOG.warn(
                "[DeepSeiko] Ore Dictionary entry circuitCosmic not found. Falling back to Circuit_CosmicMainframe ×{}",
                amount);
        }
        return stack;
    }

    private static FluidStack entangled(CondensateType type, int wanted) {
        int step = Math.max(1, type.getUnit() / 2);
        int down = (wanted / step) * step;
        int up = down + step;
        int amount = (wanted - down <= up - wanted) ? down : up;
        if (amount < step) amount = step;
        if (amount != wanted) {
            OTHTechnology.LOG.warn(
                "[DeepSeiko] Condensate {} amount {} is not a multiple of step size {}. Adjusted to {}",
                type.name(),
                wanted,
                step,
                amount);
        }
        return type.getEntangled(amount);
    }

    private static ItemStack computeCenter(int amount, int meta) {
        ItemStack base = OTHItemList.ComputeCenter.get(amount);
        if (base == null) return null;
        ItemStack copy = base.copy();
        copy.setItemDamage(meta);
        return copy;
    }

    private static ItemStack stack(int casingMeta, int amount) {
        return new ItemStack(DeepSeikoBlocks.dsCasing, amount, casingMeta);
    }

    private static ItemStack[] tail(ItemStack[] all) {
        ItemStack[] rest = new ItemStack[all.length - 1];
        System.arraycopy(all, 1, rest, 0, rest.length);
        return rest;
    }

    // ===================== [Assembly Line Import] =====================

    public static void loadAssemblyLineRecipes() {
        DeepSeikoAL.getBackend()
            .clearRecipes();
        Fluid solderUEV = FluidRegistry.getFluid(RecipeFluids.gtppMoltenName(MaterialMisc.MUTATED_LIVING_SOLDER));
        if (solderUEV == null) solderUEV = FluidRegistry.getFluid("molten.solderingalloy");

        // Only deliberate replacements (e.g. circuit-selected variants) supersede the original assembly line.
        loadAssemblyLineReplacements(solderUEV);
        Set<GTItemStack> replacedOutputs = new HashSet<>();
        for (GTRecipe recipe : DeepSeikoAL.getAllRecipes()) {
            Arrays.stream(filled(recipe.mOutputs, GTValues.emptyItemStackArray))
                .map(GTItemStack::new)
                .forEach(replacedOutputs::add);
        }
        int copied = copyVisualAssemblyLine(replacedOutputs);
        loadAdditionalAssemblyLineRecipes(solderUEV);
        AL_LOG.info(
            "DeepSeikoAL recipe pool filled with {} visual and {} special assembly line recipes",
            copied,
            DeepSeikoAL.getAllRecipes()
                .size() - copied);
    }

    private static Map<GTItemStack, Integer> assemblyLineSelectors() {
        Map<GTItemStack, Integer> selectors = new HashMap<>();
        // These two frame parts have identical inputs once research is removed.
        selectors.put(new GTItemStack(NHItemList.FramePartOrigin.get(1)), 1);
        selectors.put(new GTItemStack(NHItemList.FramePartPolychrome.get(1)), 2);

        // Each LSC capacitor also supplies every ingredient for its corresponding energy storage item.
        if (KekzTech.isModLoaded()) {
            for (ItemList storage : new ItemList[] { ItemList.Energy_LapotronicOrb2, ItemList.Energy_Module,
                ItemList.Energy_Cluster, ItemList.ZPM3, ItemList.ZPM4, ItemList.ZPM5, ItemList.ZPM6 }) {
                selectors.put(new GTItemStack(storage.get(1)), 1);
            }
            for (int meta : new int[] { 2, 3, 4, 5, 8, 9, 10 }) {
                selectors
                    .put(new GTItemStack(new ItemStack(kekztech.common.Blocks.lscLapotronicEnergyUnit, 1, meta)), 2);
            }
        }
        return selectors;
    }

    private static int copyVisualAssemblyLine(Set<GTItemStack> replacedOutputs) {
        int copied = 0;
        Map<GTItemStack, Integer> selectors = assemblyLineSelectors();
        Map<String, Set<GTItemStack>> oreGroups = new HashMap<>();
        for (GTRecipe recipe : RecipeMaps.assemblylineVisualRecipes.getAllRecipes()) {
            if (recipe == null || recipe.mHidden) continue;
            try {
                ItemStack[] outputs = filled(recipe.mOutputs, GTValues.emptyItemStackArray);
                if (outputs.length == 0 || Arrays.stream(outputs)
                    .map(GTItemStack::new)
                    .anyMatch(replacedOutputs::contains)) continue;
                GTRecipeBuilder builder = GTValues.RA.stdBuilder()
                    .fluidInputs(filled(recipe.mFluidInputs, GTValues.emptyFluidStackArray))
                    .itemOutputs(outputs)
                    .duration(recipe.mDuration)
                    .eut(recipe.mEUt);
                ItemStack[] inputs = filled(recipe.mInputs, GTValues.emptyItemStackArray);
                Object[] imported = importAlternativeInputs(recipe, inputs, oreGroups);
                Integer selector = selectors.get(new GTItemStack(outputs[0]));
                if (selector != null) {
                    // Prepend after resolving source slots so the alternative matcher also requires the circuit.
                    ItemStack circuit = GTUtility.getIntegratedCircuit(selector);
                    if (imported == null) inputs = ArrayUtils.add(inputs, 0, circuit);
                    else imported = ArrayUtils.add(imported, 0, circuit);
                }
                if (imported == null) builder.itemInputsUnsafe(inputs);
                else builder.itemInputs(imported);
                if (imported != null && Arrays.stream(imported)
                    .anyMatch(ItemStack[].class::isInstance)) {
                    // The ordinary map cannot consume each explicit alternative at its own count.
                    var display = builder.buildWithAlt();
                    if (display.isPresent()) {
                        DeepSeikoAL.getBackend()
                            .addAlternatives(display.get());
                        copied++;
                    }
                } else {
                    copied += builder.addTo(DeepSeikoAL)
                        .size();
                }
            } catch (Throwable t) {
                AL_LOG.warn("Failed to copy an AL visual recipe into DeepSeikoAL", t);
            }
        }
        return copied;
    }

    private static Object[] importAlternativeInputs(GTRecipe recipe, ItemStack[] inputs,
        Map<String, Set<GTItemStack>> oreGroups) {
        if (!(recipe instanceof GTRecipe.GTRecipe_WithAlt withAlt) || recipe.mInputs == null) return null;
        Object[] imported = null;
        int target = 0;
        for (int i = 0; i < recipe.mInputs.length; i++) {
            ItemStack input = recipe.mInputs[i];
            if (input == null) continue;
            ItemStack[] choices = withAlt.mOreDictAlt != null && i < withAlt.mOreDictAlt.length ? withAlt.mOreDictAlt[i]
                : null;
            if (choices != null && choices.length != 0) {
                choices = Arrays.stream(choices)
                    .filter(GTUtility::isStackValid)
                    .toArray(ItemStack[]::new);
            }
            int oreId = withAlt.mOreDictIds != null && i < withAlt.mOreDictIds.length ? withAlt.mOreDictIds[i] : -1;
            Object ingredient = input;
            if (choices != null && choices.length > 1) {
                // TecTech visual recipes do not carry ore IDs. Infer one only if it preserves the entire slot.
                String oreName = completeOreGroup(input, choices, oreId, oreGroups);
                ingredient = oreName != null ? new Object[] { oreName, input.stackSize } : choices;
            } else if (oreId >= 0) {
                ingredient = new Object[] { OreDictionary.getOreName(oreId), input.stackSize };
            } else if (choices != null && choices.length == 1) {
                ingredient = choices[0];
            }
            if (ingredient != input) {
                if (imported == null) imported = Arrays.copyOf(inputs, inputs.length, Object[].class);
                imported[target] = ingredient;
            }
            target++;
        }
        return imported;
    }

    private static String completeOreGroup(ItemStack input, ItemStack[] choices, int oreId,
        Map<String, Set<GTItemStack>> oreGroups) {
        Set<GTItemStack> candidates = new HashSet<>();
        for (ItemStack choice : choices) {
            if (choice.stackSize != input.stackSize) return null;
            candidates.add(new GTItemStack(choice));
        }
        if (!candidates.contains(new GTItemStack(input)) || candidates.size() < 2) return null;
        int[] ids = oreId >= 0 ? new int[] { oreId } : OreDictionary.getOreIDs(input);
        for (int id : ids) {
            String name = OreDictionary.getOreName(id);
            Set<GTItemStack> group = oreGroups.computeIfAbsent(name, key -> {
                Set<GTItemStack> members = new HashSet<>();
                GTOreDictUnificator.getOres(key)
                    .forEach(stack -> members.add(new GTItemStack(stack)));
                return members;
            });
            if (candidates.equals(group)) return name;
        }
        return null;
    }

    private static <T> T[] filled(T[] array, T[] empty) {
        if (array == null) return empty;
        return Arrays.stream(array)
            .filter(Objects::nonNull)
            .toArray(
                len -> (T[]) java.lang.reflect.Array.newInstance(
                    array.getClass()
                        .getComponentType(),
                    len));
    }

    // ===================== [TST Special Assembly Line Recipes] =====================

    /*
     * Recipe definitions from Twist Space Technology by Nxer and contributors.
     * Source:
     * https://github.com/Nxer/Twist-Space-Technology-Mod/blob/0.8.0/src/main/java/com/Nxer/TwistSpaceTechnology/recipe/
     * machineRecipe/expanded/AssemblyLineWithoutResearchRecipePool.java
     * SPDX-License-Identifier: GPL-3.0-only
     * Adapted for 123 Technology by redirecting registration to the DeepSeikoAL recipe map.
     */
    private static void loadAssemblyLineReplacements(Fluid solderUEV) {
        final RecipeMap<?> MASL = Recipemaps.DeepSeikoAL;
        final Fluid ic2coolant = FluidRegistry.getFluid(RecipeFluids.ic2FluidName(InternalName.fluidCoolant));

        {
            RecipeBuilder.builder()
                .fluidInputs(
                    Materials.SolderingAlloy.getMolten(8000),
                    Materials.Gold.getMolten(2000),
                    Materials.Argon.getGas(1000))
                .itemInputs(
                    GTUtility.getIntegratedCircuit(1),
                    GTOreDictUnificator.get(OrePrefixes.frameGt, Materials.Aluminium, 1),
                    GTOreDictUnificator.get(OrePrefixes.circuit, Materials.IV, 4),
                    ItemList.Robot_Arm_LuV.get(4),
                    ItemList.Conveyor_Module_LuV.get(2),
                    GTOreDictUnificator.get(OrePrefixes.wireFine, Materials.Gold, 32),
                    GTOreDictUnificator.get(OrePrefixes.wireGt01, Materials.Tungsten, 2))
                .itemOutputs(new ItemStack(LanthItemList.FOCUS_MANIPULATION_CASING))
                .duration(60 * GTRecipeBuilder.SECONDS)
                .eut(TierEU.RECIPE_LuV)
                .addTo(MASL);

            RecipeBuilder.builder()
                .fluidInputs(
                    Materials.SolderingAlloy.getMolten(8000),
                    Materials.Gold.getMolten(2000),
                    Materials.Argon.getGas(1000))
                .itemInputs(
                    GTUtility.getIntegratedCircuit(2),
                    GTOreDictUnificator.get(OrePrefixes.frameGt, Materials.Aluminium, 1),
                    GTOreDictUnificator.get(OrePrefixes.circuit, Materials.IV, 4),
                    ItemList.Robot_Arm_LuV.get(4),
                    GTOreDictUnificator.get(OrePrefixes.wireFine, Materials.Gold, 16),
                    GTOreDictUnificator.get(OrePrefixes.wireGt01, Materials.Tungsten, 2))
                .itemOutputs(new ItemStack(LanthItemList.TARGET_RECEPTACLE_CASING))
                .duration(60 * GTRecipeBuilder.SECONDS)
                .eut(TierEU.RECIPE_LuV)
                .addTo(MASL);

            RecipeBuilder.builder()
                .fluidInputs(
                    Materials.SolderingAlloy.getMolten(64 * INGOTS),
                    Materials.Argon.getGas(1_000),
                    Materials.Helium.getGas(2_000))
                .itemInputs(
                    GTUtility.getIntegratedCircuit(1),
                    ItemList.Hull_LuV.get(1),
                    GTOreDictUnificator.get(OrePrefixes.circuit, Materials.LuV, 2),
                    new ItemStack(LanthItemList.CAPILLARY_EXCHANGE, 2),
                    ItemList.Electric_Pump_LuV.get(1),
                    LanthItemList.BEAMLINE_PIPE,
                    WerkstoffMaterialPool.MuMetal.get(OrePrefixes.plate, 4))
                .itemOutputs(LanthItemList.LUV_BEAMLINE_INPUT_HATCH)
                .duration(2 * GTRecipeBuilder.MINUTES)
                .eut(TierEU.RECIPE_LuV)
                .addTo(MASL);

        }

        {

            RecipeBuilder.builder()
                .itemInputs(
                    GTUtility.getIntegratedCircuit(10),
                    GTOreDictUnificator.get(OrePrefixes.frameGt, Materials.Tritanium, 2),
                    ItemList.Circuit_Wetwaresupercomputer.get(2),
                    ItemList.Circuit_Parts_InductorASMD.get(16),
                    ItemList.Circuit_Parts_CapacitorASMD.get(16),
                    ItemList.Circuit_Parts_ResistorASMD.get(16),
                    ItemList.Circuit_Parts_TransistorASMD.get(16),
                    ItemList.Circuit_Parts_DiodeASMD.get(16),
                    ItemList.Circuit_Chip_Ram.get(48),
                    GTOreDictUnificator.get(OrePrefixes.wireGt01, Materials.SuperconductorUV, 32),
                    GTOreDictUnificator.get(OrePrefixes.foil, Materials.RubberSilicone, 64))
                .fluidInputs(
                    MaterialsAlloy.INDALLOY_140.getFluidStack(144 * 20),
                    new FluidStack(ic2coolant, 10000),
                    Materials.Radon.getGas(2500))
                .itemOutputs(ItemList.Circuit_Wetwaremainframe.get(1))
                .eut(300000)
                .duration(20 * 100)
                .addTo(MASL);
            RecipeBuilder.builder()
                .itemInputs(
                    GTUtility.getIntegratedCircuit(10),
                    GTOreDictUnificator.get(OrePrefixes.frameGt, Materials.Tritanium, 2),
                    ItemList.Circuit_Wetwaresupercomputer.get(2),
                    ItemList.Circuit_Parts_InductorASMD.get(16),
                    ItemList.Circuit_Parts_CapacitorASMD.get(16),
                    ItemList.Circuit_Parts_ResistorASMD.get(16),
                    ItemList.Circuit_Parts_TransistorASMD.get(16),
                    ItemList.Circuit_Parts_DiodeASMD.get(16),
                    ItemList.Circuit_Chip_Ram.get(48),
                    GTOreDictUnificator.get(OrePrefixes.wireGt01, Materials.SuperconductorUV, 32),
                    GTOreDictUnificator.get(OrePrefixes.foil, Materials.StyreneButadieneRubber, 64))
                .fluidInputs(
                    MaterialsAlloy.INDALLOY_140.getFluidStack(144 * 20),
                    new FluidStack(ic2coolant, 10000),
                    Materials.Radon.getGas(2500))
                .itemOutputs(ItemList.Circuit_Wetwaremainframe.get(1))
                .eut(300000)
                .duration(20 * 100)
                .addTo(MASL);
            RecipeBuilder.builder()
                .itemInputs(
                    GTUtility.getIntegratedCircuit(10),
                    GTOreDictUnificator.get(OrePrefixes.frameGt, Materials.Tritanium, 2),
                    ItemList.Circuit_Wetwaresupercomputer.get(2),
                    ItemList.Circuit_Parts_InductorASMD.get(16),
                    ItemList.Circuit_Parts_CapacitorASMD.get(16),
                    ItemList.Circuit_Parts_ResistorASMD.get(16),
                    ItemList.Circuit_Parts_TransistorASMD.get(16),
                    ItemList.Circuit_Parts_DiodeASMD.get(16),
                    ItemList.Circuit_Chip_Ram.get(48),
                    GTOreDictUnificator.get(OrePrefixes.wireGt01, Materials.SuperconductorUHV, 16),
                    GTOreDictUnificator.get(OrePrefixes.foil, Materials.RubberSilicone, 64))
                .fluidInputs(
                    MaterialsAlloy.INDALLOY_140.getFluidStack(144 * 20),
                    new FluidStack(ic2coolant, 10000),
                    Materials.Radon.getGas(2500))
                .itemOutputs(ItemList.Circuit_Wetwaremainframe.get(1))
                .eut(300000)
                .duration(20 * 100)
                .addTo(MASL);
            RecipeBuilder.builder()
                .itemInputs(
                    GTUtility.getIntegratedCircuit(10),
                    GTOreDictUnificator.get(OrePrefixes.frameGt, Materials.Tritanium, 2),
                    ItemList.Circuit_Wetwaresupercomputer.get(2),
                    ItemList.Circuit_Parts_InductorASMD.get(16),
                    ItemList.Circuit_Parts_CapacitorASMD.get(16),
                    ItemList.Circuit_Parts_ResistorASMD.get(16),
                    ItemList.Circuit_Parts_TransistorASMD.get(16),
                    ItemList.Circuit_Parts_DiodeASMD.get(16),
                    ItemList.Circuit_Chip_Ram.get(48),
                    GTOreDictUnificator.get(OrePrefixes.wireGt01, Materials.SuperconductorUHV, 16),
                    GTOreDictUnificator.get(OrePrefixes.foil, Materials.StyreneButadieneRubber, 64))
                .fluidInputs(
                    MaterialsAlloy.INDALLOY_140.getFluidStack(144 * 20),
                    new FluidStack(ic2coolant, 10000),
                    Materials.Radon.getGas(2500))
                .itemOutputs(ItemList.Circuit_Wetwaremainframe.get(1))
                .eut(300000)
                .duration(20 * 100)
                .addTo(MASL);
            RecipeBuilder.builder()
                .itemInputs(
                    GTUtility.getIntegratedCircuit(10),
                    GTOreDictUnificator.get(OrePrefixes.frameGt, Materials.Tritanium, 2),
                    ItemList.Circuit_Wetwaresupercomputer.get(2),
                    ItemList.Circuit_Parts_InductorXSMD.get(4),
                    ItemList.Circuit_Parts_CapacitorXSMD.get(4),
                    ItemList.Circuit_Parts_ResistorXSMD.get(4),
                    ItemList.Circuit_Parts_TransistorXSMD.get(4),
                    ItemList.Circuit_Parts_DiodeXSMD.get(4),
                    ItemList.Circuit_Chip_Ram.get(48),
                    GTOreDictUnificator.get(OrePrefixes.wireGt01, Materials.SuperconductorUHV, 16),
                    GTOreDictUnificator.get(OrePrefixes.foil, Materials.RubberSilicone, 64))
                .fluidInputs(
                    MaterialsAlloy.INDALLOY_140.getFluidStack(144 * 20),
                    new FluidStack(ic2coolant, 10000),
                    Materials.Radon.getGas(2500))
                .itemOutputs(ItemList.Circuit_Wetwaremainframe.get(1))
                .eut(300000)
                .duration(20 * 100)
                .addTo(MASL);
            RecipeBuilder.builder()
                .itemInputs(
                    GTUtility.getIntegratedCircuit(10),
                    GTOreDictUnificator.get(OrePrefixes.frameGt, Materials.Tritanium, 2),
                    ItemList.Circuit_Wetwaresupercomputer.get(2),
                    ItemList.Circuit_Parts_InductorXSMD.get(4),
                    ItemList.Circuit_Parts_CapacitorXSMD.get(4),
                    ItemList.Circuit_Parts_ResistorXSMD.get(4),
                    ItemList.Circuit_Parts_TransistorXSMD.get(4),
                    ItemList.Circuit_Parts_DiodeXSMD.get(4),
                    ItemList.Circuit_Chip_Ram.get(48),
                    GTOreDictUnificator.get(OrePrefixes.wireGt01, Materials.SuperconductorUHV, 16),
                    GTOreDictUnificator.get(OrePrefixes.foil, Materials.StyreneButadieneRubber, 64))
                .fluidInputs(
                    MaterialsAlloy.INDALLOY_140.getFluidStack(144 * 20),
                    new FluidStack(ic2coolant, 10000),
                    Materials.Radon.getGas(2500))
                .itemOutputs(ItemList.Circuit_Wetwaremainframe.get(1))
                .eut(300000)
                .duration(20 * 100)
                .addTo(MASL);
            RecipeBuilder.builder()
                .itemInputs(
                    GTUtility.getIntegratedCircuit(10),
                    GTOreDictUnificator.get(OrePrefixes.frameGt, Materials.Tritanium, 2),
                    ItemList.Circuit_Wetwaresupercomputer.get(2),
                    ItemList.Circuit_Parts_InductorASMD.get(16),
                    ItemList.Circuit_Parts_CapacitorASMD.get(16),
                    ItemList.Circuit_Parts_ResistorASMD.get(16),
                    ItemList.Circuit_Parts_TransistorASMD.get(16),
                    ItemList.Circuit_Parts_DiodeASMD.get(16),
                    ItemList.Circuit_Chip_Ram.get(48),
                    GTOreDictUnificator.get(OrePrefixes.wireGt01, Materials.SuperconductorUEV, 8),
                    GTOreDictUnificator.get(OrePrefixes.foil, Materials.RubberSilicone, 64))
                .fluidInputs(
                    MaterialsAlloy.INDALLOY_140.getFluidStack(144 * 20),
                    new FluidStack(ic2coolant, 10000),
                    Materials.Radon.getGas(2500))
                .itemOutputs(ItemList.Circuit_Wetwaremainframe.get(1))
                .eut(300000)
                .duration(20 * 100)
                .addTo(MASL);
            RecipeBuilder.builder()
                .itemInputs(
                    GTUtility.getIntegratedCircuit(10),
                    GTOreDictUnificator.get(OrePrefixes.frameGt, Materials.Tritanium, 2),
                    ItemList.Circuit_Wetwaresupercomputer.get(2),
                    ItemList.Circuit_Parts_InductorASMD.get(16),
                    ItemList.Circuit_Parts_CapacitorASMD.get(16),
                    ItemList.Circuit_Parts_ResistorASMD.get(16),
                    ItemList.Circuit_Parts_TransistorASMD.get(16),
                    ItemList.Circuit_Parts_DiodeASMD.get(16),
                    ItemList.Circuit_Chip_Ram.get(48),
                    GTOreDictUnificator.get(OrePrefixes.wireGt01, Materials.SuperconductorUEV, 8),
                    GTOreDictUnificator.get(OrePrefixes.foil, Materials.StyreneButadieneRubber, 64))
                .fluidInputs(
                    MaterialsAlloy.INDALLOY_140.getFluidStack(144 * 20),
                    new FluidStack(ic2coolant, 10000),
                    Materials.Radon.getGas(2500))
                .itemOutputs(ItemList.Circuit_Wetwaremainframe.get(1))
                .eut(300000)
                .duration(20 * 100)
                .addTo(MASL);
            RecipeBuilder.builder()
                .itemInputs(
                    GTUtility.getIntegratedCircuit(10),
                    GTOreDictUnificator.get(OrePrefixes.frameGt, Materials.Tritanium, 2),
                    ItemList.Circuit_Wetwaresupercomputer.get(2),
                    ItemList.Circuit_Parts_InductorXSMD.get(4),
                    ItemList.Circuit_Parts_CapacitorXSMD.get(4),
                    ItemList.Circuit_Parts_ResistorXSMD.get(4),
                    ItemList.Circuit_Parts_TransistorXSMD.get(4),
                    ItemList.Circuit_Parts_DiodeXSMD.get(4),
                    ItemList.Circuit_Chip_Ram.get(48),
                    GTOreDictUnificator.get(OrePrefixes.wireGt01, Materials.SuperconductorUEV, 8),
                    GTOreDictUnificator.get(OrePrefixes.foil, Materials.RubberSilicone, 64))
                .fluidInputs(
                    MaterialsAlloy.INDALLOY_140.getFluidStack(144 * 20),
                    new FluidStack(ic2coolant, 10000),
                    Materials.Radon.getGas(2500))
                .itemOutputs(ItemList.Circuit_Wetwaremainframe.get(1))
                .eut(300000)
                .duration(20 * 100)
                .addTo(MASL);
            RecipeBuilder.builder()
                .itemInputs(
                    GTUtility.getIntegratedCircuit(10),
                    GTOreDictUnificator.get(OrePrefixes.frameGt, Materials.Tritanium, 2),
                    ItemList.Circuit_Wetwaresupercomputer.get(2),
                    ItemList.Circuit_Parts_InductorXSMD.get(4),
                    ItemList.Circuit_Parts_CapacitorXSMD.get(4),
                    ItemList.Circuit_Parts_ResistorXSMD.get(4),
                    ItemList.Circuit_Parts_TransistorXSMD.get(4),
                    ItemList.Circuit_Parts_DiodeXSMD.get(4),
                    ItemList.Circuit_Chip_Ram.get(48),
                    GTOreDictUnificator.get(OrePrefixes.wireGt01, Materials.SuperconductorUEV, 8),
                    GTOreDictUnificator.get(OrePrefixes.foil, Materials.StyreneButadieneRubber, 64))
                .fluidInputs(
                    MaterialsAlloy.INDALLOY_140.getFluidStack(144 * 20),
                    new FluidStack(ic2coolant, 10000),
                    Materials.Radon.getGas(2500))
                .itemOutputs(ItemList.Circuit_Wetwaremainframe.get(1))
                .eut(300000)
                .duration(20 * 100)
                .addTo(MASL);

            RecipeBuilder.builder()
                .itemInputs(
                    GTUtility.getIntegratedCircuit(10),
                    ItemList.Circuit_Board_Bio_Ultra.get(2),
                    ItemList.Circuit_Biowarecomputer.get(2),
                    ItemList.Circuit_Parts_TransistorASMD.get(16),
                    ItemList.Circuit_Parts_ResistorASMD.get(16),
                    ItemList.Circuit_Parts_CapacitorASMD.get(16),
                    ItemList.Circuit_Parts_DiodeASMD.get(16),
                    ItemList.Circuit_Chip_NOR.get(32),
                    ItemList.Circuit_Chip_Ram.get(64),
                    GTOreDictUnificator.get(OrePrefixes.wireFine, Materials.NiobiumTitanium, 32),
                    GTOreDictUnificator.get(OrePrefixes.foil, Materials.RubberSilicone, 64))
                .fluidInputs(
                    MUTATED_LIVING_SOLDER.getFluidStack(144 * 10),
                    Materials.BioMediumSterilized.getFluid(144 * 10),
                    Materials.SuperCoolant.getFluid(10000))
                .itemOutputs(ItemList.Circuit_Biowaresupercomputer.get(1))
                .eut(491520)
                .duration(20 * 200)
                .addTo(MASL);
            RecipeBuilder.builder()
                .itemInputs(
                    GTUtility.getIntegratedCircuit(10),
                    ItemList.Circuit_Board_Bio_Ultra.get(2),
                    ItemList.Circuit_Biowarecomputer.get(2),
                    ItemList.Circuit_Parts_TransistorASMD.get(16),
                    ItemList.Circuit_Parts_ResistorASMD.get(16),
                    ItemList.Circuit_Parts_CapacitorASMD.get(16),
                    ItemList.Circuit_Parts_DiodeASMD.get(16),
                    ItemList.Circuit_Chip_NOR.get(32),
                    ItemList.Circuit_Chip_Ram.get(64),
                    GTOreDictUnificator.get(OrePrefixes.wireFine, Materials.NiobiumTitanium, 32),
                    GTOreDictUnificator.get(OrePrefixes.foil, Materials.StyreneButadieneRubber, 64))
                .fluidInputs(
                    MUTATED_LIVING_SOLDER.getFluidStack(144 * 10),
                    Materials.BioMediumSterilized.getFluid(144 * 10),
                    Materials.SuperCoolant.getFluid(10000))
                .itemOutputs(ItemList.Circuit_Biowaresupercomputer.get(1))
                .eut(491520)
                .duration(20 * 200)
                .addTo(MASL);
            RecipeBuilder.builder()
                .itemInputs(
                    GTUtility.getIntegratedCircuit(10),
                    ItemList.Circuit_Board_Bio_Ultra.get(2),
                    ItemList.Circuit_Biowarecomputer.get(2),
                    ItemList.Circuit_Parts_TransistorXSMD.get(4),
                    ItemList.Circuit_Parts_ResistorXSMD.get(4),
                    ItemList.Circuit_Parts_CapacitorXSMD.get(4),
                    ItemList.Circuit_Parts_DiodeXSMD.get(4),
                    ItemList.Circuit_Chip_NOR.get(32),
                    ItemList.Circuit_Chip_Ram.get(64),
                    GTOreDictUnificator.get(OrePrefixes.wireFine, Materials.NiobiumTitanium, 32),
                    GTOreDictUnificator.get(OrePrefixes.foil, Materials.RubberSilicone, 64))
                .fluidInputs(
                    MUTATED_LIVING_SOLDER.getFluidStack(144 * 10),
                    Materials.BioMediumSterilized.getFluid(144 * 10),
                    Materials.SuperCoolant.getFluid(10000))
                .itemOutputs(ItemList.Circuit_Biowaresupercomputer.get(1))
                .eut(491520)
                .duration(20 * 200)
                .addTo(MASL);
            RecipeBuilder.builder()
                .itemInputs(
                    GTUtility.getIntegratedCircuit(10),
                    ItemList.Circuit_Board_Bio_Ultra.get(2),
                    ItemList.Circuit_Biowarecomputer.get(2),
                    ItemList.Circuit_Parts_TransistorXSMD.get(4),
                    ItemList.Circuit_Parts_ResistorXSMD.get(4),
                    ItemList.Circuit_Parts_CapacitorXSMD.get(4),
                    ItemList.Circuit_Parts_DiodeXSMD.get(4),
                    ItemList.Circuit_Chip_NOR.get(32),
                    ItemList.Circuit_Chip_Ram.get(64),
                    GTOreDictUnificator.get(OrePrefixes.wireFine, Materials.NiobiumTitanium, 32),
                    GTOreDictUnificator.get(OrePrefixes.foil, Materials.StyreneButadieneRubber, 64))
                .fluidInputs(
                    MUTATED_LIVING_SOLDER.getFluidStack(144 * 10),
                    Materials.BioMediumSterilized.getFluid(144 * 10),
                    Materials.SuperCoolant.getFluid(10000))
                .itemOutputs(ItemList.Circuit_Biowaresupercomputer.get(1))
                .eut(491520)
                .duration(20 * 200)
                .addTo(MASL);

            RecipeBuilder.builder()
                .itemInputs(
                    GTUtility.getIntegratedCircuit(10),
                    GTOreDictUnificator.get(OrePrefixes.frameGt, Materials.Tritanium, 4),
                    ItemList.Circuit_Biowaresupercomputer.get(2),
                    ItemList.Circuit_Parts_InductorASMD.get(24),
                    ItemList.Circuit_Parts_TransistorASMD.get(24),
                    ItemList.Circuit_Parts_ResistorASMD.get(24),
                    ItemList.Circuit_Parts_CapacitorASMD.get(24),
                    ItemList.Circuit_Parts_DiodeASMD.get(24),
                    ItemList.Circuit_Chip_Ram.get(64),
                    GTOreDictUnificator.get(OrePrefixes.wireGt01, Materials.SuperconductorUHV, 64),
                    GTOreDictUnificator.get(OrePrefixes.foil, Materials.RubberSilicone, 64),
                    GTOreDictUnificator.get(OrePrefixes.foil, Materials.Polybenzimidazole, 64))
                .fluidInputs(
                    MUTATED_LIVING_SOLDER.getFluidStack(144 * 20),
                    Materials.BioMediumSterilized.getFluid(144 * 20),
                    Materials.SuperCoolant.getFluid(20000))
                .itemOutputs(ItemList.Circuit_Biomainframe.get(1))
                .eut(1966080)
                .duration(20 * 300)
                .addTo(MASL);
            RecipeBuilder.builder()
                .itemInputs(
                    GTUtility.getIntegratedCircuit(10),
                    GTOreDictUnificator.get(OrePrefixes.frameGt, Materials.Tritanium, 4),
                    ItemList.Circuit_Biowaresupercomputer.get(2),
                    ItemList.Circuit_Parts_InductorASMD.get(24),
                    ItemList.Circuit_Parts_TransistorASMD.get(24),
                    ItemList.Circuit_Parts_ResistorASMD.get(24),
                    ItemList.Circuit_Parts_CapacitorASMD.get(24),
                    ItemList.Circuit_Parts_DiodeASMD.get(24),
                    ItemList.Circuit_Chip_Ram.get(64),
                    GTOreDictUnificator.get(OrePrefixes.wireGt01, Materials.SuperconductorUHV, 64),
                    GTOreDictUnificator.get(OrePrefixes.foil, Materials.StyreneButadieneRubber, 64),
                    GTOreDictUnificator.get(OrePrefixes.foil, Materials.Polybenzimidazole, 64))
                .fluidInputs(
                    MUTATED_LIVING_SOLDER.getFluidStack(144 * 20),
                    Materials.BioMediumSterilized.getFluid(144 * 20),
                    Materials.SuperCoolant.getFluid(20000))
                .itemOutputs(ItemList.Circuit_Biomainframe.get(1))
                .eut(1966080)
                .duration(20 * 300)
                .addTo(MASL);
            RecipeBuilder.builder()
                .itemInputs(
                    GTUtility.getIntegratedCircuit(10),
                    GTOreDictUnificator.get(OrePrefixes.frameGt, Materials.Tritanium, 4),
                    ItemList.Circuit_Biowaresupercomputer.get(2),
                    ItemList.Circuit_Parts_InductorXSMD.get(6),
                    ItemList.Circuit_Parts_TransistorXSMD.get(6),
                    ItemList.Circuit_Parts_ResistorXSMD.get(6),
                    ItemList.Circuit_Parts_CapacitorXSMD.get(6),
                    ItemList.Circuit_Parts_DiodeXSMD.get(6),
                    ItemList.Circuit_Chip_Ram.get(64),
                    GTOreDictUnificator.get(OrePrefixes.wireGt01, Materials.SuperconductorUHV, 64),
                    GTOreDictUnificator.get(OrePrefixes.foil, Materials.RubberSilicone, 64),
                    GTOreDictUnificator.get(OrePrefixes.foil, Materials.Polybenzimidazole, 64))
                .fluidInputs(
                    MUTATED_LIVING_SOLDER.getFluidStack(144 * 20),
                    Materials.BioMediumSterilized.getFluid(144 * 20),
                    Materials.SuperCoolant.getFluid(20000))
                .itemOutputs(ItemList.Circuit_Biomainframe.get(1))
                .eut(1966080)
                .duration(20 * 300)
                .addTo(MASL);
            RecipeBuilder.builder()
                .itemInputs(
                    GTUtility.getIntegratedCircuit(10),
                    GTOreDictUnificator.get(OrePrefixes.frameGt, Materials.Tritanium, 4),
                    ItemList.Circuit_Biowaresupercomputer.get(2),
                    ItemList.Circuit_Parts_InductorXSMD.get(6),
                    ItemList.Circuit_Parts_TransistorXSMD.get(6),
                    ItemList.Circuit_Parts_ResistorXSMD.get(6),
                    ItemList.Circuit_Parts_CapacitorXSMD.get(6),
                    ItemList.Circuit_Parts_DiodeXSMD.get(6),
                    ItemList.Circuit_Chip_Ram.get(64),
                    GTOreDictUnificator.get(OrePrefixes.wireGt01, Materials.SuperconductorUHV, 64),
                    GTOreDictUnificator.get(OrePrefixes.foil, Materials.StyreneButadieneRubber, 64),
                    GTOreDictUnificator.get(OrePrefixes.foil, Materials.Polybenzimidazole, 64))
                .fluidInputs(
                    MUTATED_LIVING_SOLDER.getFluidStack(144 * 20),
                    Materials.BioMediumSterilized.getFluid(144 * 20),
                    Materials.SuperCoolant.getFluid(20000))
                .itemOutputs(ItemList.Circuit_Biomainframe.get(1))
                .eut(1966080)
                .duration(20 * 300)
                .addTo(MASL);
            RecipeBuilder.builder()
                .itemInputs(
                    GTUtility.getIntegratedCircuit(10),
                    GTOreDictUnificator.get(OrePrefixes.frameGt, Materials.Tritanium, 4),
                    ItemList.Circuit_Biowaresupercomputer.get(2),
                    ItemList.Circuit_Parts_InductorASMD.get(24),
                    ItemList.Circuit_Parts_TransistorASMD.get(24),
                    ItemList.Circuit_Parts_ResistorASMD.get(24),
                    ItemList.Circuit_Parts_CapacitorASMD.get(24),
                    ItemList.Circuit_Parts_DiodeASMD.get(24),
                    ItemList.Circuit_Chip_Ram.get(64),
                    GTOreDictUnificator.get(OrePrefixes.wireGt01, Materials.SuperconductorUEV, 32),
                    GTOreDictUnificator.get(OrePrefixes.foil, Materials.RubberSilicone, 64),
                    GTOreDictUnificator.get(OrePrefixes.foil, Materials.Polybenzimidazole, 64))
                .fluidInputs(
                    MUTATED_LIVING_SOLDER.getFluidStack(144 * 20),
                    Materials.BioMediumSterilized.getFluid(144 * 20),
                    Materials.SuperCoolant.getFluid(20000))
                .itemOutputs(ItemList.Circuit_Biomainframe.get(1))
                .eut(1966080)
                .duration(20 * 300)
                .addTo(MASL);
            RecipeBuilder.builder()
                .itemInputs(
                    GTUtility.getIntegratedCircuit(10),
                    GTOreDictUnificator.get(OrePrefixes.frameGt, Materials.Tritanium, 4),
                    ItemList.Circuit_Biowaresupercomputer.get(2),
                    ItemList.Circuit_Parts_InductorASMD.get(24),
                    ItemList.Circuit_Parts_TransistorASMD.get(24),
                    ItemList.Circuit_Parts_ResistorASMD.get(24),
                    ItemList.Circuit_Parts_CapacitorASMD.get(24),
                    ItemList.Circuit_Parts_DiodeASMD.get(24),
                    ItemList.Circuit_Chip_Ram.get(64),
                    GTOreDictUnificator.get(OrePrefixes.wireGt01, Materials.SuperconductorUEV, 32),
                    GTOreDictUnificator.get(OrePrefixes.foil, Materials.StyreneButadieneRubber, 64),
                    GTOreDictUnificator.get(OrePrefixes.foil, Materials.Polybenzimidazole, 64))
                .fluidInputs(
                    MUTATED_LIVING_SOLDER.getFluidStack(144 * 20),
                    Materials.BioMediumSterilized.getFluid(144 * 20),
                    Materials.SuperCoolant.getFluid(20000))
                .itemOutputs(ItemList.Circuit_Biomainframe.get(1))
                .eut(1966080)
                .duration(20 * 300)
                .addTo(MASL);
            RecipeBuilder.builder()
                .itemInputs(
                    GTUtility.getIntegratedCircuit(10),
                    GTOreDictUnificator.get(OrePrefixes.frameGt, Materials.Tritanium, 4),
                    ItemList.Circuit_Biowaresupercomputer.get(2),
                    ItemList.Circuit_Parts_InductorXSMD.get(6),
                    ItemList.Circuit_Parts_TransistorXSMD.get(6),
                    ItemList.Circuit_Parts_ResistorXSMD.get(6),
                    ItemList.Circuit_Parts_CapacitorXSMD.get(6),
                    ItemList.Circuit_Parts_DiodeXSMD.get(6),
                    ItemList.Circuit_Chip_Ram.get(64),
                    GTOreDictUnificator.get(OrePrefixes.wireGt01, Materials.SuperconductorUEV, 32),
                    GTOreDictUnificator.get(OrePrefixes.foil, Materials.RubberSilicone, 64),
                    GTOreDictUnificator.get(OrePrefixes.foil, Materials.Polybenzimidazole, 64))
                .fluidInputs(
                    MUTATED_LIVING_SOLDER.getFluidStack(144 * 20),
                    Materials.BioMediumSterilized.getFluid(144 * 20),
                    Materials.SuperCoolant.getFluid(20000))
                .itemOutputs(ItemList.Circuit_Biomainframe.get(1))
                .eut(1966080)
                .duration(20 * 300)
                .addTo(MASL);
            RecipeBuilder.builder()
                .itemInputs(
                    GTUtility.getIntegratedCircuit(10),
                    GTOreDictUnificator.get(OrePrefixes.frameGt, Materials.Tritanium, 4),
                    ItemList.Circuit_Biowaresupercomputer.get(2),
                    ItemList.Circuit_Parts_InductorXSMD.get(6),
                    ItemList.Circuit_Parts_TransistorXSMD.get(6),
                    ItemList.Circuit_Parts_ResistorXSMD.get(6),
                    ItemList.Circuit_Parts_CapacitorXSMD.get(6),
                    ItemList.Circuit_Parts_DiodeXSMD.get(6),
                    ItemList.Circuit_Chip_Ram.get(64),
                    GTOreDictUnificator.get(OrePrefixes.wireGt01, Materials.SuperconductorUEV, 32),
                    GTOreDictUnificator.get(OrePrefixes.foil, Materials.StyreneButadieneRubber, 64),
                    GTOreDictUnificator.get(OrePrefixes.foil, Materials.Polybenzimidazole, 64))
                .fluidInputs(
                    MUTATED_LIVING_SOLDER.getFluidStack(144 * 20),
                    Materials.BioMediumSterilized.getFluid(144 * 20),
                    Materials.SuperCoolant.getFluid(20000))
                .itemOutputs(ItemList.Circuit_Biomainframe.get(1))
                .eut(1966080)
                .duration(20 * 300)
                .addTo(MASL);
            RecipeBuilder.builder()
                .itemInputs(
                    GTUtility.getIntegratedCircuit(10),
                    GTOreDictUnificator.get(OrePrefixes.frameGt, Materials.Tritanium, 4),
                    ItemList.Circuit_Biowaresupercomputer.get(2),
                    ItemList.Circuit_Parts_InductorASMD.get(24),
                    ItemList.Circuit_Parts_TransistorASMD.get(24),
                    ItemList.Circuit_Parts_ResistorASMD.get(24),
                    ItemList.Circuit_Parts_CapacitorASMD.get(24),
                    ItemList.Circuit_Parts_DiodeASMD.get(24),
                    ItemList.Circuit_Chip_Ram.get(64),
                    GTOreDictUnificator.get(OrePrefixes.wireGt01, Materials.SuperconductorUIV, 16),
                    GTOreDictUnificator.get(OrePrefixes.foil, Materials.RubberSilicone, 64),
                    GTOreDictUnificator.get(OrePrefixes.foil, Materials.Polybenzimidazole, 64))
                .fluidInputs(
                    MUTATED_LIVING_SOLDER.getFluidStack(144 * 20),
                    Materials.BioMediumSterilized.getFluid(144 * 20),
                    Materials.SuperCoolant.getFluid(20000))
                .itemOutputs(ItemList.Circuit_Biomainframe.get(1))
                .eut(1966080)
                .duration(20 * 300)
                .addTo(MASL);
            RecipeBuilder.builder()
                .itemInputs(
                    GTUtility.getIntegratedCircuit(10),
                    GTOreDictUnificator.get(OrePrefixes.frameGt, Materials.Tritanium, 4),
                    ItemList.Circuit_Biowaresupercomputer.get(2),
                    ItemList.Circuit_Parts_InductorASMD.get(24),
                    ItemList.Circuit_Parts_TransistorASMD.get(24),
                    ItemList.Circuit_Parts_ResistorASMD.get(24),
                    ItemList.Circuit_Parts_CapacitorASMD.get(24),
                    ItemList.Circuit_Parts_DiodeASMD.get(24),
                    ItemList.Circuit_Chip_Ram.get(64),
                    GTOreDictUnificator.get(OrePrefixes.wireGt01, Materials.SuperconductorUIV, 16),
                    GTOreDictUnificator.get(OrePrefixes.foil, Materials.StyreneButadieneRubber, 64),
                    GTOreDictUnificator.get(OrePrefixes.foil, Materials.Polybenzimidazole, 64))
                .fluidInputs(
                    MUTATED_LIVING_SOLDER.getFluidStack(144 * 20),
                    Materials.BioMediumSterilized.getFluid(144 * 20),
                    Materials.SuperCoolant.getFluid(20000))
                .itemOutputs(ItemList.Circuit_Biomainframe.get(1))
                .eut(1966080)
                .duration(20 * 300)
                .addTo(MASL);
            RecipeBuilder.builder()
                .itemInputs(
                    GTUtility.getIntegratedCircuit(10),
                    GTOreDictUnificator.get(OrePrefixes.frameGt, Materials.Tritanium, 4),
                    ItemList.Circuit_Biowaresupercomputer.get(2),
                    ItemList.Circuit_Parts_InductorXSMD.get(6),
                    ItemList.Circuit_Parts_TransistorXSMD.get(6),
                    ItemList.Circuit_Parts_ResistorXSMD.get(6),
                    ItemList.Circuit_Parts_CapacitorXSMD.get(6),
                    ItemList.Circuit_Parts_DiodeXSMD.get(6),
                    ItemList.Circuit_Chip_Ram.get(64),
                    GTOreDictUnificator.get(OrePrefixes.wireGt01, Materials.SuperconductorUIV, 16),
                    GTOreDictUnificator.get(OrePrefixes.foil, Materials.RubberSilicone, 64),
                    GTOreDictUnificator.get(OrePrefixes.foil, Materials.Polybenzimidazole, 64))
                .fluidInputs(
                    MUTATED_LIVING_SOLDER.getFluidStack(144 * 20),
                    Materials.BioMediumSterilized.getFluid(144 * 20),
                    Materials.SuperCoolant.getFluid(20000))
                .itemOutputs(ItemList.Circuit_Biomainframe.get(1))
                .eut(1966080)
                .duration(20 * 300)
                .addTo(MASL);
            RecipeBuilder.builder()
                .itemInputs(
                    GTUtility.getIntegratedCircuit(10),
                    GTOreDictUnificator.get(OrePrefixes.frameGt, Materials.Tritanium, 4),
                    ItemList.Circuit_Biowaresupercomputer.get(2),
                    ItemList.Circuit_Parts_InductorXSMD.get(6),
                    ItemList.Circuit_Parts_TransistorXSMD.get(6),
                    ItemList.Circuit_Parts_ResistorXSMD.get(6),
                    ItemList.Circuit_Parts_CapacitorXSMD.get(6),
                    ItemList.Circuit_Parts_DiodeXSMD.get(6),
                    ItemList.Circuit_Chip_Ram.get(64),
                    GTOreDictUnificator.get(OrePrefixes.wireGt01, Materials.SuperconductorUIV, 16),
                    GTOreDictUnificator.get(OrePrefixes.foil, Materials.StyreneButadieneRubber, 64),
                    GTOreDictUnificator.get(OrePrefixes.foil, Materials.Polybenzimidazole, 64))
                .fluidInputs(
                    MUTATED_LIVING_SOLDER.getFluidStack(144 * 20),
                    Materials.BioMediumSterilized.getFluid(144 * 20),
                    Materials.SuperCoolant.getFluid(20000))
                .itemOutputs(ItemList.Circuit_Biomainframe.get(1))
                .eut(1966080)
                .duration(20 * 300)
                .addTo(MASL);

        }

        loadCasingAndHatchReplacements(solderUEV, ic2coolant);
    }

    // Add new production routes here so the original inputs remain usable alongside them.
    private static void loadAdditionalAssemblyLineRecipes(Fluid solderUEV) {
        final RecipeMap<?> MASL = Recipemaps.DeepSeikoAL;
        {
            boolean tst = ModsEnum.TwistSpaceTechnology.isModLoaded();
            ItemStack sails = tst ? getModItem(ModsEnum.TwistSpaceTechnology.ID, "MetaItem01", 16, 9)
                : OTHItemList.dustLookNEIM.get(16);
            ItemStack frames = tst ? getModItem(ModsEnum.TwistSpaceTechnology.ID, "MetaItem01", 4, 17)
                : OTHItemList.dustIrOsSmM.get(4);
            if (hasNullItem(sails, frames)) {
                AL_LOG.warn("Skipping Dyson swarm modules: missing solar sails or frame material");
            } else {
                RecipeBuilder.builder()
                    .itemInputs(
                        sails,
                        frames,
                        GTOreDictUnificator.get(OrePrefixes.circuit, Materials.UIV, 24),
                        ItemList.Circuit_Wafer_QPIC.get(32),
                        ItemList.Emitter_UMV.get(4),
                        ItemList.Sensor_UMV.get(4))
                    .fluidInputs(new FluidStack(solderUEV, 144 * 256))
                    .itemOutputs(setStackSize(DysonSwarmModule.get(1), 16384))
                    .eut(100000000)
                    .duration(20 * 50)
                    .addTo(MASL);
            }
        }

        {
            RecipeBuilder.builder()
                .itemInputs(
                    GTUtility.getIntegratedCircuit(24),
                    Materials.Neutronium.getNanite(1),
                    GTUtility.copyAmountUnsafe(4096, Materials.Lanthanum.getPlates(1)),
                    GTUtility.copyAmountUnsafe(6144, Materials.NaquadahAlloy.getPlates(1)),
                    ItemList.StableBosonContainmentUnit.get(1))
                .fluidInputs(
                    new FluidStack(solderUEV, 144 * 1024),
                    Materials.Lead.getMolten(144 * 16 * 1024),
                    Materials.SpaceTime.getMolten(144 * 8),
                    Materials.UUMatter.getFluid(1000 * 16))
                .itemOutputs(GTUtility.copyAmountUnsafe(2048, ItemRefer.Advanced_Radiation_Protection_Plate.get(1)))
                .eut(RECIPE_UXV)
                .duration(20 * 10)
                .addTo(MASL);
        }

        {

            RecipeBuilder.builder()
                .itemInputs(
                    GTOreDictUnificator.get(OrePrefixes.plateDense, Materials.Neutronium, 64),
                    GTUtility.copyAmountUnsafe(6144, ItemList.Circuit_Parts_Crystal_Chip_Master.get(1)),
                    GTOreDictUnificator.get(OrePrefixes.circuit, Materials.UEV, 16),
                    ItemList.Field_Generator_UEV.get(8),

                    ItemList.Circuit_Wafer_PPIC.get(64),
                    NHItemList.HighEnergyFlowCircuit.get(64),
                    GTOreDictUnificator.get(OrePrefixes.wireGt01, Materials.SuperconductorUEV, 64))
                .fluidInputs(
                    new FluidStack(solderUEV, 144 * 64),
                    MaterialsElements.STANDALONE.HYPOGEN.getFluidStack(144 * 64),
                    Materials.UUMatter.getFluid(1000 * 64))
                .itemOutputs(ItemList.ZPM3.get(1))
                .eut(32_000_000)
                .duration(20 * 128)
                .addTo(MASL);

            RecipeBuilder.builder()
                .itemInputs(
                    GTOreDictUnificator.get(OrePrefixes.plateDense, Materials.Infinity, 64),
                    GTUtility.copyAmountUnsafe(48912, ItemList.Circuit_Parts_Crystal_Chip_Master.get(1)),
                    GTOreDictUnificator.get(OrePrefixes.circuit, Materials.UIV, 16),
                    ItemList.Field_Generator_UIV.get(8),

                    ItemList.Circuit_Wafer_QPIC.get(64),
                    NHItemList.HighEnergyFlowCircuit.get(64),
                    GTOreDictUnificator.get(OrePrefixes.wireGt01, Materials.SuperconductorUIV, 64))
                .fluidInputs(
                    new FluidStack(solderUEV, 144 * 128),
                    Materials.SpaceTime.getMolten(144 * 128),
                    Materials.UUMatter.getFluid(1000 * 128))
                .itemOutputs(ItemList.ZPM4.get(1))
                .eut(128_000_000)
                .duration(20 * 256)
                .addTo(MASL);

            RecipeBuilder.builder()
                .itemInputs(
                    MaterialsElements.STANDALONE.HYPOGEN.getPlateDense(64),
                    GTUtility.copyAmountUnsafe(391296, ItemList.Circuit_Parts_Crystal_Chip_Master.get(1)),
                    GTOreDictUnificator.get(OrePrefixes.circuit, Materials.UMV, 16),
                    ItemList.Field_Generator_UMV.get(8),

                    GTUtility.copyAmountUnsafe(2048, ItemList.Circuit_Wafer_QPIC.get(1)),
                    NHItemList.HighEnergyFlowCircuit.get(64),
                    GTOreDictUnificator.get(OrePrefixes.wireGt01, Materials.SuperconductorUMV, 64))
                .fluidInputs(
                    new FluidStack(solderUEV, 144 * 256),
                    Materials.Eternity.getMolten(144 * 256),
                    Materials.UUMatter.getFluid(1000 * 256))
                .itemOutputs(ItemList.ZPM5.get(1))
                .eut(512_000_000)
                .duration(20 * 512)
                .addTo(MASL);

            RecipeBuilder.builder()
                .itemInputs(
                    MaterialsElements.STANDALONE.DRAGON_METAL.getBlock(64),
                    GTUtility.copyAmountUnsafe(3130368, ItemList.Circuit_Parts_Crystal_Chip_Master.get(1)),
                    GTOreDictUnificator.get(OrePrefixes.circuit, Materials.UXV, 16),
                    ItemList.Field_Generator_UXV.get(2),

                    ItemList.EnergisedTesseract.get(64),
                    NHItemList.HighEnergyFlowCircuit.get(64),
                    GTOreDictUnificator.get(OrePrefixes.wireGt16, Materials.SuperconductorUMV, 64))
                .fluidInputs(
                    new FluidStack(solderUEV, 144 * 512),
                    Materials.MHDCSM.getMolten(144 * 128),
                    Materials.UUMatter.getFluid(1000 * 512))
                .itemOutputs(ItemList.ZPM6.get(1))
                .eut(2_048_000_000)
                .duration(20 * 1024)
                .addTo(MASL);
        }
    }

    private static void loadCasingAndHatchReplacements(Fluid solderUEV, Fluid ic2coolant) {
        final RecipeMap<?> MASL = Recipemaps.DeepSeikoAL;
        final Fluid solderIndalloy = MaterialsAlloy.INDALLOY_140.getFluid();

        RecipeBuilder.builder()
            .itemInputs(
                GTUtility.getIntegratedCircuit(10),
                ItemRefer.Radiation_Protection_Plate.get(2),
                Materials.ElectrumFlux.getPlates(4),
                Materials.Trinium.getPlates(4),
                Materials.NaquadahAlloy.getPlates(4),
                Materials.Osmiridium.getPlates(4),
                Materials.VibrantAlloy.getPlates(4),
                ItemList.Radiation_Proof_Prismatic_Naquadah_Composite_Sheet.get(4))
            .fluidInputs(MaterialsAlloy.INDALLOY_140.getFluidStack(8 * INGOTS))
            .itemOutputs(ItemRefer.Advanced_Radiation_Protection_Plate.get(1))
            .eut(RECIPE_ZPM / 2)
            .duration(50 * SECONDS)
            .addTo(MASL);

        {

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.getIntegratedCircuit(2),
                    GTOreDictUnificator.get(OrePrefixes.plate, Materials.Osmiridium, 4),
                    GTOreDictUnificator.get(OrePrefixes.plateDense, Materials.Ledox, 1),
                    GTOreDictUnificator.get(OrePrefixes.plateDense, Materials.CallistoIce, 1),
                    ItemList.Reactor_Coolant_Sp_6.get(1L),
                    MaterialsAlloy.LAURENIUM.getScrew(12),
                    new Object[] { OrePrefixes.circuit.get(Materials.IV), 2L },
                    GTOreDictUnificator.get(OrePrefixes.wireGt01, Materials.SuperconductorUHV, 2),
                    ItemList.Super_Chest_IV.get(1),
                    ItemList.Super_Tank_IV.get(1),
                    NHItemList.PicoWafer.get(1))
                .fluidInputs(
                    WerkstoffLoader.Oganesson.getFluidOrGas(1000),
                    new FluidStack(solderUEV, 576),
                    Materials.NaquadahEnriched.getMolten(288L))
                .itemOutputs(ItemList.Casing_Dim_Injector.get(1))
                .eut(32_000_000)
                .duration(20 * 20)
                .addTo(MASL);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.getIntegratedCircuit(1),
                    GTOreDictUnificator.get(OrePrefixes.plate, Materials.Osmiridium, 6),
                    MaterialsAlloy.LAURENIUM.getScrew(12),
                    ItemList.Reactor_Coolant_Sp_6.get(1L),
                    GTOreDictUnificator.get(OrePrefixes.wireGt01, Materials.SuperconductorUHV, 1))
                .fluidInputs(
                    WerkstoffLoader.Oganesson.getFluidOrGas(500),
                    new FluidStack(solderUEV, 288),
                    Materials.NaquadahEnriched.getMolten(144L))
                .itemOutputs(ItemList.Casing_Dim_Trans.get(1))
                .eut(32_000_000)
                .duration(20 * 20)
                .addTo(MASL);
        }

        {

            GTValues.RA.stdBuilder()
                .itemInputs(
                    ItemList.Hull_LuV.get(1),
                    GTOreDictUnificator.get(OrePrefixes.wireGt01, Materials.SuperconductorLuV, 2),
                    ItemList.Circuit_Chip_UHPIC.get(2),
                    new Object[] { OrePrefixes.circuit.get(Materials.LuV), 2 },
                    ItemList.LuV_Coil.get(2),
                    ItemList.Electric_Pump_LuV.get(1))
                .itemOutputs(ItemList.Hatch_Energy_LuV.get(1))
                .fluidInputs(new FluidStack(ic2coolant, 2000), new FluidStack(solderIndalloy, 720))
                .duration(20 * 20)
                .eut(RECIPE_LuV)
                .addTo(MASL);
            GTValues.RA.stdBuilder()
                .itemInputs(
                    ItemList.Hull_ZPM.get(1),
                    GTOreDictUnificator.get(OrePrefixes.wireGt02, Materials.SuperconductorZPM, 2),
                    ItemList.Circuit_Chip_NPIC.get(2),
                    new Object[] { OrePrefixes.circuit.get(Materials.ZPM), 2 },
                    ItemList.ZPM_Coil.get(2),
                    ItemList.Electric_Pump_ZPM.get(1))
                .itemOutputs(ItemList.Hatch_Energy_ZPM.get(1))
                .fluidInputs(new FluidStack(ic2coolant, 4000), new FluidStack(solderIndalloy, 1440))
                .duration(30 * 20)
                .eut(RECIPE_ZPM)
                .addTo(MASL);
            GTValues.RA.stdBuilder()
                .itemInputs(
                    ItemList.Hull_UV.get(1),
                    GTOreDictUnificator.get(OrePrefixes.wireGt02, Materials.SuperconductorUV, 2),
                    ItemList.Circuit_Chip_PPIC.get(2),
                    new Object[] { OrePrefixes.circuit.get(Materials.SuperconductorUHV), 2 },
                    ItemList.UV_Coil.get(2),
                    ItemList.Electric_Pump_UV.get(1))
                .itemOutputs(ItemList.Hatch_Energy_UV.get(1))
                .fluidInputs(new FluidStack(ic2coolant, 8000), new FluidStack(solderIndalloy, 2880))
                .duration(40 * 20)
                .eut(RECIPE_UV)
                .addTo(MASL);
            GTValues.RA.stdBuilder()
                .itemInputs(
                    ItemList.Hull_MAX.get(1L),
                    GTOreDictUnificator.get(OrePrefixes.wireGt04, Materials.SuperconductorUHV, 2L),
                    ItemList.Circuit_Chip_QPIC.get(2L),
                    new Object[] { OrePrefixes.circuit.get(Materials.UHV), 2L },
                    ItemList.UHV_Coil.get(2L),
                    ItemList.Electric_Pump_UHV.get(1L))
                .itemOutputs(ItemList.Hatch_Energy_UHV.get(1))
                .fluidInputs(new FluidStack(ic2coolant, 16000), new FluidStack(solderIndalloy, 40 * 144))
                .duration(50 * 20)
                .eut(RECIPE_UHV)
                .addTo(MASL);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    ItemList.Hull_LuV.get(1),
                    GTOreDictUnificator.get(OrePrefixes.spring, Materials.SuperconductorLuVBase, 2),
                    ItemList.Circuit_Chip_UHPIC.get(2),
                    new Object[] { OrePrefixes.circuit.get(Materials.LuV), 2 },
                    ItemList.LuV_Coil.get(2),
                    ItemList.Electric_Pump_LuV.get(1))
                .itemOutputs(ItemList.Hatch_Dynamo_LuV.get(1))
                .fluidInputs(new FluidStack(ic2coolant, 2000), new FluidStack(solderIndalloy, 720))
                .duration(20 * 20)
                .eut(RECIPE_LuV)
                .addTo(MASL);
            GTValues.RA.stdBuilder()
                .itemInputs(
                    ItemList.Hull_ZPM.get(1),
                    GTOreDictUnificator.get(OrePrefixes.spring, Materials.SuperconductorZPMBase, 4),
                    ItemList.Circuit_Chip_NPIC.get(2),
                    new Object[] { OrePrefixes.circuit.get(Materials.ZPM), 2 },
                    ItemList.ZPM_Coil.get(2),
                    ItemList.Electric_Pump_ZPM.get(1))
                .itemOutputs(ItemList.Hatch_Dynamo_ZPM.get(1))
                .fluidInputs(new FluidStack(ic2coolant, 4000), new FluidStack(solderIndalloy, 1440))
                .duration(30 * 20)
                .eut(RECIPE_ZPM)
                .addTo(MASL);
            GTValues.RA.stdBuilder()
                .itemInputs(
                    ItemList.Hull_UV.get(1),
                    GTOreDictUnificator.get(OrePrefixes.spring, Materials.SuperconductorUVBase, 4),
                    ItemList.Circuit_Chip_PPIC.get(2),
                    new Object[] { OrePrefixes.circuit.get(Materials.SuperconductorUHV), 2 },
                    ItemList.UV_Coil.get(2),
                    ItemList.Electric_Pump_UV.get(1))
                .itemOutputs(ItemList.Hatch_Dynamo_UV.get(1))
                .fluidInputs(new FluidStack(ic2coolant, 8000), new FluidStack(solderIndalloy, 2880))
                .duration(40 * 20)
                .eut(RECIPE_UV)
                .addTo(MASL);
            GTValues.RA.stdBuilder()
                .itemInputs(
                    ItemList.Hull_MAX.get(1L),
                    GTOreDictUnificator.get(OrePrefixes.spring, Materials.SuperconductorUHVBase, 8L),
                    ItemList.Circuit_Chip_QPIC.get(2L),
                    new Object[] { OrePrefixes.circuit.get(Materials.UHV), 2L },
                    ItemList.UHV_Coil.get(2L),
                    ItemList.Electric_Pump_UHV.get(1L))
                .itemOutputs(ItemList.Hatch_Dynamo_UHV.get(1))
                .fluidInputs(new FluidStack(ic2coolant, 16000), new FluidStack(solderIndalloy, 40 * 144))
                .duration(50 * 20)
                .eut(RECIPE_UHV)
                .addTo(MASL);

        }

        {

            GTValues.RA.stdBuilder()
                .itemInputsUnsafe(
                    GTUtility.getIntegratedCircuit(1),
                    ItemList.Hull_UXV.get(1),
                    GTUtility.copyAmountUnsafe(128, GTOreDictUnificator.get(OrePrefixes.lens, Materials.Diamond, 1)),
                    GTUtility.copyAmountUnsafe(128, ItemList.Sensor_UXV.get(1)),
                    GTUtility.copyAmountUnsafe(128, ItemList.Electric_Pump_UXV.get(1)),
                    GTOreDictUnificator.get(OrePrefixes.wireGt16, Materials.BlackPlutonium, 32))
                .itemOutputs(tectech.thing.CustomItemList.eM_energyTunnel8_UXV.get(1))
                .fluidInputs(new FluidStack(solderUEV, 1_296 * 64 * 4))
                .duration(106 * MINUTES + 40 * SECONDS)
                .eut(RECIPE_UXV)
                .addTo(MASL);

            GTValues.RA.stdBuilder()
                .itemInputsUnsafe(
                    GTUtility.getIntegratedCircuit(1),
                    ItemList.Hull_UXV.get(1),
                    GTUtility.copyAmountUnsafe(128, GTOreDictUnificator.get(OrePrefixes.lens, Materials.Diamond, 1)),
                    GTUtility.copyAmountUnsafe(128, ItemList.Emitter_UXV.get(1)),
                    GTUtility.copyAmountUnsafe(128, ItemList.Electric_Pump_UXV.get(1)),
                    GTOreDictUnificator.get(OrePrefixes.wireGt16, Materials.BlackPlutonium, 32))
                .itemOutputs(tectech.thing.CustomItemList.eM_dynamoTunnel8_UXV.get(1))
                .fluidInputs(new FluidStack(solderUEV, 1_296 * 64 * 4))
                .duration(106 * MINUTES + 40 * SECONDS)
                .eut(RECIPE_UXV)
                .addTo(MASL);

            GTValues.RA.stdBuilder()
                .itemInputsUnsafe(
                    GTUtility.getIntegratedCircuit(2),
                    ItemList.Hull_UXV.get(1),
                    GTUtility.copyAmountUnsafe(256, GTOreDictUnificator.get(OrePrefixes.lens, Materials.Diamond, 1)),
                    GTUtility.copyAmountUnsafe(256, ItemList.Sensor_UXV.get(1)),
                    GTUtility.copyAmountUnsafe(256, ItemList.Electric_Pump_UXV.get(1)),
                    GTOreDictUnificator.get(OrePrefixes.wireGt16, Materials.BlackPlutonium, 64))
                .itemOutputs(tectech.thing.CustomItemList.eM_energyTunnel9_UXV.get(1))
                .fluidInputs(new FluidStack(solderUEV, 1_296 * 128 * 4))
                .duration(213 * MINUTES + 20 * SECONDS)
                .eut(RECIPE_UXV)
                .addTo(MASL);

            GTValues.RA.stdBuilder()
                .itemInputsUnsafe(
                    GTUtility.getIntegratedCircuit(2),
                    ItemList.Hull_UXV.get(1),
                    GTUtility.copyAmountUnsafe(256, GTOreDictUnificator.get(OrePrefixes.lens, Materials.Diamond, 1)),
                    GTUtility.copyAmountUnsafe(256, ItemList.Emitter_UXV.get(1)),
                    GTUtility.copyAmountUnsafe(256, ItemList.Electric_Pump_UXV.get(1)),
                    GTOreDictUnificator.get(OrePrefixes.wireGt16, Materials.BlackPlutonium, 64))
                .itemOutputs(tectech.thing.CustomItemList.eM_dynamoTunnel9_UXV.get(1))
                .fluidInputs(new FluidStack(solderUEV, 1_296 * 128 * 4))
                .duration(213 * MINUTES + 20 * SECONDS)
                .eut(RECIPE_UXV)
                .addTo(MASL);

        }

        ItemStack ME_Singularity = ExternalRecipeItems.aeItem(1, ExternalRecipeItems.AeItem.SINGULARITY_CELL);
        if (ME_Singularity == null) {
            AL_LOG.warn("Skipping spatial field tiers 0-8: missing AE2 singularity cell");
        } else {
            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.getIntegratedCircuit(1),

                    EOH_Reinforced_Spatial_Casing.get(1),
                    ItemRefer.YOTTank_Cell_T7.get(1),
                    ItemList.Quantum_Tank_IV.get(4),
                    new ItemStack(BlockInfinityChest.instance, 1),

                    GregtechItemList.CosmicFabricManipulator.get(1),
                    GTUtility.copyAmountUnsafe(1, ME_Singularity),
                    GGMaterial.shirabon.get(OrePrefixes.bolt, 2),
                    GTOreDictUnificator.get(OrePrefixes.circuit, Materials.UXV, 1))
                .fluidInputs(
                    MUTATED_LIVING_SOLDER.getFluidStack(144 * 20),
                    Materials.Space.getMolten(144 * 10),
                    Materials.SpaceTime.getMolten(144 * 10))
                .itemOutputs(SpacetimeCompressionFieldGeneratorTier0.get(1))
                .eut(RECIPE_UMV)
                .duration(20 * 4000)
                .addTo(MASL);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.getIntegratedCircuit(2),

                    EOH_Reinforced_Spatial_Casing.get(1),
                    ItemRefer.YOTTank_Cell_T7.get(2),
                    ItemList.Quantum_Tank_IV.get(4 * 2),
                    new ItemStack(BlockInfinityChest.instance, 2),

                    GregtechItemList.CosmicFabricManipulator.get(2),
                    GTUtility.copyAmountUnsafe(2, ME_Singularity),
                    GTOreDictUnificator.get(OrePrefixes.bolt, Materials.WhiteDwarfMatter, 2),
                    GTOreDictUnificator.get(OrePrefixes.circuit, Materials.UXV, 1))
                .fluidInputs(
                    MUTATED_LIVING_SOLDER.getFluidStack(144 * 40),
                    Materials.Space.getMolten(144 * 20),
                    Materials.SpaceTime.getMolten(144 * 10))
                .itemOutputs(SpacetimeCompressionFieldGeneratorTier1.get(1))
                .eut(RECIPE_UMV)
                .duration(20 * 4000 * 2)
                .addTo(MASL);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.getIntegratedCircuit(3),

                    EOH_Reinforced_Spatial_Casing.get(1),
                    ItemRefer.YOTTank_Cell_T7.get(3),
                    ItemList.Quantum_Tank_IV.get(4 * 3),
                    new ItemStack(BlockInfinityChest.instance, 3),

                    GregtechItemList.CosmicFabricManipulator.get(3),
                    GTUtility.copyAmountUnsafe(3, ME_Singularity),
                    GTOreDictUnificator.get(OrePrefixes.bolt, Materials.WhiteDwarfMatter, 8),
                    GTOreDictUnificator.get(OrePrefixes.circuit, Materials.UXV, 1))
                .fluidInputs(
                    MUTATED_LIVING_SOLDER.getFluidStack(144 * 80),
                    Materials.Space.getMolten(144 * 30),
                    Materials.SpaceTime.getMolten(144 * 10))
                .itemOutputs(SpacetimeCompressionFieldGeneratorTier2.get(1))
                .eut(RECIPE_UMV)
                .duration(20 * 4000 * 3)
                .addTo(MASL);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.getIntegratedCircuit(4),

                    EOH_Reinforced_Spatial_Casing.get(1),
                    ItemRefer.YOTTank_Cell_T8.get(1),
                    ItemList.Quantum_Tank_IV.get(4 * 4),
                    new ItemStack(BlockInfinityChest.instance, 4),

                    GregtechItemList.InfinityInfusedManipulator.get(1),
                    GTUtility.copyAmountUnsafe(4, ME_Singularity),
                    GTOreDictUnificator.get(OrePrefixes.bolt, Materials.WhiteDwarfMatter, 32),
                    GTOreDictUnificator.get(OrePrefixes.circuit, Materials.UXV, 2))
                .fluidInputs(
                    MUTATED_LIVING_SOLDER.getFluidStack(144 * 160),
                    Materials.Space.getMolten(144 * 40),
                    Materials.SpaceTime.getMolten(144 * 10))
                .itemOutputs(SpacetimeCompressionFieldGeneratorTier3.get(1))
                .eut(RECIPE_UMV)
                .duration(20 * 4000 * 4)
                .addTo(MASL);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.getIntegratedCircuit(5),

                    EOH_Reinforced_Spatial_Casing.get(1),
                    ItemRefer.YOTTank_Cell_T8.get(2),
                    ItemList.Quantum_Tank_IV.get(4 * 5),
                    new ItemStack(BlockInfinityChest.instance, 5),

                    GregtechItemList.InfinityInfusedManipulator.get(2),
                    GTUtility.copyAmountUnsafe(5, ME_Singularity),
                    GTOreDictUnificator.get(OrePrefixes.bolt, Materials.BlackDwarfMatter, 2),
                    GTOreDictUnificator.get(OrePrefixes.circuit, Materials.UXV, 2))
                .fluidInputs(
                    MUTATED_LIVING_SOLDER.getFluidStack(144 * 320),
                    Materials.Space.getMolten(144 * 50),
                    Materials.SpaceTime.getMolten(144 * 10))
                .itemOutputs(SpacetimeCompressionFieldGeneratorTier4.get(1))
                .eut(RECIPE_UMV)
                .duration(20 * 4000 * 5)
                .addTo(MASL);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.getIntegratedCircuit(6),

                    EOH_Reinforced_Spatial_Casing.get(1),
                    ItemRefer.YOTTank_Cell_T8.get(3),
                    ItemList.Quantum_Tank_IV.get(4 * 6),
                    new ItemStack(BlockInfinityChest.instance, 6),

                    GregtechItemList.InfinityInfusedManipulator.get(3),
                    GTUtility.copyAmountUnsafe(6, ME_Singularity),
                    GTOreDictUnificator.get(OrePrefixes.bolt, Materials.BlackDwarfMatter, 8),
                    GTOreDictUnificator.get(OrePrefixes.circuit, Materials.UXV, 2))
                .fluidInputs(
                    MUTATED_LIVING_SOLDER.getFluidStack(144 * 640),
                    Materials.Space.getMolten(144 * 60),
                    Materials.SpaceTime.getMolten(144 * 10))
                .itemOutputs(SpacetimeCompressionFieldGeneratorTier5.get(1))
                .eut(RECIPE_UMV)
                .duration(20 * 4000 * 6)
                .addTo(MASL);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.getIntegratedCircuit(7),

                    EOH_Reinforced_Spatial_Casing.get(1),
                    ItemRefer.YOTTank_Cell_T9.get(1),
                    ItemList.Quantum_Tank_IV.get(4 * 7),
                    new ItemStack(BlockInfinityChest.instance, 7),

                    GregtechItemList.SpaceTimeContinuumRipper.get(1),
                    GTUtility.copyAmountUnsafe(7, ME_Singularity),
                    GTOreDictUnificator.get(OrePrefixes.bolt, Materials.BlackDwarfMatter, 32),
                    GTOreDictUnificator.get(OrePrefixes.circuit, Materials.UXV, 3))
                .fluidInputs(
                    MUTATED_LIVING_SOLDER.getFluidStack(144 * 1280),
                    Materials.Space.getMolten(144 * 70),
                    Materials.SpaceTime.getMolten(144 * 10))
                .itemOutputs(SpacetimeCompressionFieldGeneratorTier6.get(1))
                .eut(RECIPE_UMV)
                .duration(20 * 4000 * 7)
                .addTo(MASL);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.getIntegratedCircuit(8),

                    EOH_Reinforced_Spatial_Casing.get(1),
                    ItemRefer.YOTTank_Cell_T9.get(2),
                    ItemList.Quantum_Tank_IV.get(4 * 8),
                    new ItemStack(BlockInfinityChest.instance, 8),

                    GregtechItemList.SpaceTimeContinuumRipper.get(2),
                    GTUtility.copyAmountUnsafe(8, ME_Singularity),
                    GTOreDictUnificator.get(OrePrefixes.bolt, Materials.MHDCSM, 2),
                    GTOreDictUnificator.get(OrePrefixes.circuit, Materials.UXV, 3))
                .fluidInputs(
                    MUTATED_LIVING_SOLDER.getFluidStack(144 * 2560),
                    Materials.Space.getMolten(144 * 80),
                    Materials.SpaceTime.getMolten(144 * 10))
                .itemOutputs(SpacetimeCompressionFieldGeneratorTier7.get(1))
                .eut(RECIPE_UMV)
                .duration(20 * 4000 * 8)
                .addTo(MASL);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.getIntegratedCircuit(9),

                    EOH_Reinforced_Spatial_Casing.get(1),
                    ItemRefer.YOTTank_Cell_T9.get(3),
                    ItemList.Quantum_Tank_IV.get(4 * 9),
                    new ItemStack(BlockInfinityChest.instance, 9),

                    GregtechItemList.SpaceTimeContinuumRipper.get(3),
                    GTUtility.copyAmountUnsafe(9, ME_Singularity),
                    GTOreDictUnificator.get(OrePrefixes.bolt, Materials.MHDCSM, 8),
                    GTOreDictUnificator.get(OrePrefixes.circuit, Materials.UXV, 3))
                .fluidInputs(
                    MUTATED_LIVING_SOLDER.getFluidStack(144 * 5120),
                    Materials.Space.getMolten(144 * 90),
                    Materials.SpaceTime.getMolten(144 * 10))
                .itemOutputs(SpacetimeCompressionFieldGeneratorTier8.get(1))
                .eut(RECIPE_UMV)
                .duration(20 * 4000 * 9)
                .addTo(MASL);
        }

        {
            final ItemStack[] plateList = new ItemStack[] { GTOreDictUnificator.get("boltShirabon", 2),
                GTOreDictUnificator.get(OrePrefixes.bolt, Materials.WhiteDwarfMatter, 2),
                GTOreDictUnificator.get(OrePrefixes.bolt, Materials.WhiteDwarfMatter, 8),
                GTOreDictUnificator.get(OrePrefixes.bolt, Materials.WhiteDwarfMatter, 32),
                GTOreDictUnificator.get(OrePrefixes.bolt, Materials.BlackDwarfMatter, 2),
                GTOreDictUnificator.get(OrePrefixes.bolt, Materials.BlackDwarfMatter, 8),
                GTOreDictUnificator.get(OrePrefixes.bolt, Materials.BlackDwarfMatter, 32),
                GTOreDictUnificator.get(OrePrefixes.bolt, Materials.MHDCSM, 2),
                GTOreDictUnificator.get(OrePrefixes.bolt, Materials.MHDCSM, 8) };

            final ItemStack[] boltList = new ItemStack[] { GTOreDictUnificator.get("boltShirabon", 2),
                GTOreDictUnificator.get(OrePrefixes.bolt, Materials.WhiteDwarfMatter, 2),
                GTOreDictUnificator.get(OrePrefixes.bolt, Materials.WhiteDwarfMatter, 8),
                GTOreDictUnificator.get(OrePrefixes.bolt, Materials.WhiteDwarfMatter, 32),
                GTOreDictUnificator.get(OrePrefixes.bolt, Materials.BlackDwarfMatter, 2),
                GTOreDictUnificator.get(OrePrefixes.bolt, Materials.BlackDwarfMatter, 8),
                GTOreDictUnificator.get(OrePrefixes.bolt, Materials.BlackDwarfMatter, 32),
                GTOreDictUnificator.get(OrePrefixes.bolt, Materials.MHDCSM, 2),
                GTOreDictUnificator.get(OrePrefixes.bolt, Materials.MHDCSM, 8) };

            {
                final ItemStack baseCasing = tectech.thing.CustomItemList.EOH_Reinforced_Temporal_Casing.get(1);

                final ItemStack[] fusionReactors = new ItemStack[] { ItemList.FusionComputer_ZPMV.get(1),
                    ItemList.FusionComputer_ZPMV.get(2), ItemList.FusionComputer_ZPMV.get(3),
                    ItemList.FusionComputer_UV.get(1), ItemList.FusionComputer_UV.get(2),
                    ItemList.FusionComputer_UV.get(3), getModItem(GregTech.ID, "gt.blockmachines", 1, 965),
                    getModItem(GregTech.ID, "gt.blockmachines", 2, 965),
                    getModItem(GregTech.ID, "gt.blockmachines", 3, 965) };

                final ItemStack[] fusionCoils = new ItemStack[] {
                    getModItem(GoodGenerator.ID, "compactFusionCoil", 1, 1),
                    getModItem(GoodGenerator.ID, "compactFusionCoil", 2, 1),
                    getModItem(GoodGenerator.ID, "compactFusionCoil", 3, 1),
                    getModItem(GoodGenerator.ID, "compactFusionCoil", 1, 2),
                    getModItem(GoodGenerator.ID, "compactFusionCoil", 2, 2),
                    getModItem(GoodGenerator.ID, "compactFusionCoil", 3, 2),
                    getModItem(GoodGenerator.ID, "compactFusionCoil", 1, 3),
                    getModItem(GoodGenerator.ID, "compactFusionCoil", 2, 3),
                    getModItem(GoodGenerator.ID, "compactFusionCoil", 3, 3) };

                final ItemStack[] researchStuff = new ItemStack[] { baseCasing,
                    TimeAccelerationFieldGeneratorTier0.get(1), TimeAccelerationFieldGeneratorTier1.get(1),
                    TimeAccelerationFieldGeneratorTier2.get(1), TimeAccelerationFieldGeneratorTier3.get(1),
                    TimeAccelerationFieldGeneratorTier4.get(1), TimeAccelerationFieldGeneratorTier5.get(1),
                    TimeAccelerationFieldGeneratorTier6.get(1), TimeAccelerationFieldGeneratorTier7.get(1),
                    TimeAccelerationFieldGeneratorTier8.get(1) };

                final ItemStack[] spectralComponents = new ItemStack[] {
                    getModItem(SuperSolarPanels.ID, "redcomponent", 64),
                    getModItem(SuperSolarPanels.ID, "greencomponent", 64),
                    getModItem(SuperSolarPanels.ID, "bluecomponent", 64) };

                for (int absoluteTier = 0; absoluteTier < 9; absoluteTier++) {
                    if (hasNullItem(fusionReactors[absoluteTier], fusionCoils[absoluteTier], spectralComponents)) {
                        AL_LOG.warn(
                            "Skipping time field tier {}: missing reactor, coil or spectral component",
                            absoluteTier);
                        continue;
                    }
                    GTValues.RA.stdBuilder()
                        .itemInputs(
                            GTUtility.getIntegratedCircuit(absoluteTier + 1),

                            baseCasing,
                            fusionReactors[absoluteTier],
                            fusionCoils[absoluteTier],
                            ItemList.Machine_UV_SolarPanel.get(absoluteTier + 1),

                            new Object[] { OrePrefixes.circuit.get(Materials.UXV), absoluteTier + 1 },
                            spectralComponents[absoluteTier % spectralComponents.length],
                            spectralComponents[(absoluteTier + 1) % spectralComponents.length],
                            spectralComponents[(absoluteTier + 2) % spectralComponents.length],

                            plateList[absoluteTier],
                            ItemList.DysonSwarmDeploymentUnitCasing.get((absoluteTier + 1) * 4),
                            ItemList.DysonSwarmReceiverDish.get((absoluteTier + 1) * 4),
                            ItemList.AcceleratorUV.get((absoluteTier + 1) * 4),

                            ItemList.Energy_Module.get(absoluteTier + 1),
                            GTOreDictUnificator
                                .get(OrePrefixes.wireGt01, Materials.SuperconductorUMV, (absoluteTier + 1) * 4)

                        )
                        .fluidInputs(
                            MUTATED_LIVING_SOLDER.getFluidStack((int) (2_880 * pow(2, absoluteTier))),
                            Materials.Time.getMolten(1_440 * (absoluteTier + 1)),
                            Materials.SpaceTime.getMolten(144 * 10))
                        .itemOutputs(researchStuff[absoluteTier + 1])
                        .eut(RECIPE_UMV)
                        .duration((absoluteTier + 1) * 4_000 * 20)
                        .addTo(MASL);
                }

            }

            {
                final ItemStack baseCasing = tectech.thing.CustomItemList.EOH_Infinite_Energy_Casing.get(1);

                int baseCompPerSec = 16_384;

                final ItemStack[] researchStuff = new ItemStack[] { baseCasing,
                    tectech.thing.CustomItemList.StabilisationFieldGeneratorTier0.get(1),
                    tectech.thing.CustomItemList.StabilisationFieldGeneratorTier1.get(1),
                    tectech.thing.CustomItemList.StabilisationFieldGeneratorTier2.get(1),
                    tectech.thing.CustomItemList.StabilisationFieldGeneratorTier3.get(1),
                    tectech.thing.CustomItemList.StabilisationFieldGeneratorTier4.get(1),
                    tectech.thing.CustomItemList.StabilisationFieldGeneratorTier5.get(1),
                    tectech.thing.CustomItemList.StabilisationFieldGeneratorTier6.get(1),
                    tectech.thing.CustomItemList.StabilisationFieldGeneratorTier7.get(1),
                    tectech.thing.CustomItemList.StabilisationFieldGeneratorTier8.get(1) };

                final ItemStack[] timeCasings = new ItemStack[] {
                    tectech.thing.CustomItemList.TimeAccelerationFieldGeneratorTier0.get(1),
                    tectech.thing.CustomItemList.TimeAccelerationFieldGeneratorTier1.get(1),
                    tectech.thing.CustomItemList.TimeAccelerationFieldGeneratorTier2.get(1),
                    tectech.thing.CustomItemList.TimeAccelerationFieldGeneratorTier3.get(1),
                    tectech.thing.CustomItemList.TimeAccelerationFieldGeneratorTier4.get(1),
                    tectech.thing.CustomItemList.TimeAccelerationFieldGeneratorTier5.get(1),
                    tectech.thing.CustomItemList.TimeAccelerationFieldGeneratorTier6.get(1),
                    tectech.thing.CustomItemList.TimeAccelerationFieldGeneratorTier7.get(1),
                    tectech.thing.CustomItemList.TimeAccelerationFieldGeneratorTier8.get(1) };

                final ItemStack[] spatialCasings = new ItemStack[] {
                    tectech.thing.CustomItemList.SpacetimeCompressionFieldGeneratorTier0.get(1),
                    tectech.thing.CustomItemList.SpacetimeCompressionFieldGeneratorTier1.get(1),
                    tectech.thing.CustomItemList.SpacetimeCompressionFieldGeneratorTier2.get(1),
                    tectech.thing.CustomItemList.SpacetimeCompressionFieldGeneratorTier3.get(1),
                    tectech.thing.CustomItemList.SpacetimeCompressionFieldGeneratorTier4.get(1),
                    tectech.thing.CustomItemList.SpacetimeCompressionFieldGeneratorTier5.get(1),
                    tectech.thing.CustomItemList.SpacetimeCompressionFieldGeneratorTier6.get(1),
                    tectech.thing.CustomItemList.SpacetimeCompressionFieldGeneratorTier7.get(1),
                    tectech.thing.CustomItemList.SpacetimeCompressionFieldGeneratorTier8.get(1) };

                Item gravityEngine = GameRegistry.findItem(GraviSuite.ID, "itemSimpleItem");
                if (gravityEngine == null) {
                    AL_LOG.warn("Skipping DeepSeiko stabilization field recipes: missing GraviSuite:itemSimpleItem:3");
                    return;
                }
                ItemStack engines = new ItemStack(gravityEngine, 64, 3);
                for (int absoluteTier = 0; absoluteTier < 9; absoluteTier++) {
                    GTValues.RA.stdBuilder()
                        .itemInputs(
                            timeCasings[absoluteTier],
                            spatialCasings[absoluteTier],
                            baseCasing,
                            ItemList.DysonSwarmModule.get(4 * (absoluteTier + 1)),

                            GTOreDictUnificator
                                .get(OrePrefixes.frameGt, Materials.SuperconductorUMVBase, 4 * (absoluteTier + 1)),
                            GTOreDictUnificator
                                .get(OrePrefixes.frameGt, Materials.SuperconductorUIVBase, 4 * (absoluteTier + 1)),
                            GTOreDictUnificator
                                .get(OrePrefixes.frameGt, Materials.SuperconductorUEVBase, 4 * (absoluteTier + 1)),
                            GTOreDictUnificator
                                .get(OrePrefixes.frameGt, Materials.SuperconductorUHVBase, 4 * (absoluteTier + 1)),

                            engines.copy(),
                            engines.copy(),
                            engines.copy(),
                            engines.copy(),

                            boltList[absoluteTier],
                            GTOreDictUnificator.get(OrePrefixes.circuit, Materials.UXV, 2 * (absoluteTier + 1)),
                            GTOreDictUnificator.get(OrePrefixes.gearGt, Materials.SpaceTime, absoluteTier + 1),
                            GTOreDictUnificator.get(OrePrefixes.gearGtSmall, Materials.SpaceTime, absoluteTier + 1))
                        .fluidInputs(
                            MUTATED_LIVING_SOLDER.getFluidStack((int) (2_880 * pow(2, absoluteTier))),
                            Materials.Time.getMolten(1_440 * (absoluteTier + 1)),
                            Materials.Space.getMolten(1_440 * (absoluteTier + 1)),
                            Materials.SpaceTime.getMolten(144 * 10))
                        .itemOutputs(researchStuff[absoluteTier + 1])
                        .eut(RECIPE_UMV)
                        .duration((absoluteTier + 1) * 4_000 * 20)
                        .addTo(MASL);
                }

            }

        }

    }

    // ===================== [Condensate Recipe Import] =====================

    public static void loadCondensateRecipes() {
        DeepSeikoBEC.getBackend()
            .clearRecipes();
        int copied = copyBecRecipes();
        if (copied == 0) {
            BEC_LOG.warn("BEC recipe pool is empty, DeepSeikoBEC will have no recipes");
        }
        BEC_LOG.info("DeepSeikoBEC recipe pool filled with {} recipes", copied);
    }

    private static int copyBecRecipes() {
        int copied = 0;
        boolean sampleLogged = false;
        Map<Fluid, Fluid> sources = condensateSources();
        for (GTRecipe recipe : TecTechRecipeMaps.condensateAssemblingRecipes.getAllRecipes()) {
            if (!usable(recipe)) continue;
            try {
                GTRecipe copy = recipe.copy();
                // Recipe copies drop metadata; preserve the nanite requirement in mSpecialValue.
                NaniteTier[] tiers = recipe.getMetadata(GTRecipeConstants.NANITE_TIERS);
                int maxTier = 0;
                if (tiers != null) {
                    for (NaniteTier tier : tiers) {
                        if (tier != null) maxTier = Math.max(maxTier, tier.getTier());
                    }
                }
                copy.mSpecialValue = maxTier;
                // TecTech stores the actual fluid inputs in recipe metadata.
                FluidStack[] entangled = recipe.getMetadata(GTRecipeConstants.CONDENSATE_INPUT);
                if (entangled == null || entangled.length == 0) entangled = recipe.mFluidInputs;
                copy.mFluidInputs = toOrdinaryFluids(entangled, sources);
                if (recipe.mAltFluidInputs != null) {
                    copy.mAltFluidInputs = Arrays.stream(recipe.mAltFluidInputs)
                        .map(slot -> toOrdinaryFluids(slot, sources))
                        .toArray(FluidStack[][]::new);
                }
                if (!sampleLogged) {
                    sampleLogged = true;
                    BEC_LOG.info(
                        "DeepSeikoBEC sample conversion: {} -> {}",
                        describeFluids(entangled),
                        describeFluids(copy.mFluidInputs));
                }
                if (DeepSeikoBEC.add(copy) != null) {
                    copied++;
                }
            } catch (Throwable t) {
                BEC_LOG.warn("Failed to copy a BEC recipe into DeepSeikoBEC", t);
            }
        }
        return copied;
    }

    private static boolean usable(GTRecipe recipe) {
        return recipe != null && recipe.mEnabled && !recipe.mFakeRecipe && !recipe.mHidden;
    }

    private static String describeFluids(FluidStack[] fluids) {
        if (fluids == null || fluids.length == 0) return "(none)";
        StringBuilder sb = new StringBuilder();
        for (FluidStack fs : fluids) {
            if (sb.length() > 0) sb.append('+');
            if (fs == null || fs.getFluid() == null) sb.append("null");
            else sb.append(
                fs.getFluid()
                    .getName())
                .append('x')
                .append(fs.amount);
        }
        return sb.toString();
    }

    // The generator stores its output by fluid identity. Hidden recipes still run.
    private static Map<Fluid, Fluid> condensateSources() {
        Map<Fluid, Fluid> sources = new HashMap<>();
        for (GTRecipe recipe : TecTechRecipeMaps.condensateGeneratorRecipes.getAllRecipes()) {
            if (recipe == null || !recipe.mEnabled || recipe.mFakeRecipe) continue;
            FluidStack output = singleFluid(recipe.mFluidOutputs);
            FluidStack source = singleFluid(recipe.mFluidInputs);
            if (output == null || source == null) continue;
            FluidStack[][] alternatives = recipe.mAltFluidInputs;
            if (alternatives == null || alternatives.length == 0 || alternatives[0] == null) {
                recordCondensateSource(sources, output.getFluid(), source);
            } else {
                for (FluidStack candidate : alternatives[0]) {
                    recordCondensateSource(sources, output.getFluid(), candidate);
                }
            }
        }
        return sources;
    }

    private static void recordCondensateSource(Map<Fluid, Fluid> sources, Fluid output, FluidStack candidate) {
        if (candidate == null || candidate.getFluid() == null || candidate.amount <= 0) return;
        Fluid source = candidate.getFluid();
        if (!sources.containsKey(output)) {
            sources.put(output, source);
        } else if (sources.get(output) != null && sources.get(output) != source) {
            BEC_LOG.warn("DeepSeikoBEC: conflicting generator inputs for {}, left as-is", output.getName());
            sources.put(output, null);
        }
    }

    private static FluidStack[] toOrdinaryFluids(FluidStack[] fluids, Map<Fluid, Fluid> sources) {
        if (fluids == null) return null;
        FluidStack[] result = new FluidStack[fluids.length];
        for (int i = 0; i < fluids.length; i++) {
            FluidStack input = fluids[i];
            if (input == null || input.getFluid() == null) continue;
            Fluid fluid = input.getFluid();
            Fluid source = sources.get(fluid);
            if (source == null && !sources.containsKey(fluid)
                && fluid.getName()
                    .startsWith("entangled_")) {
                BEC_LOG.warn("DeepSeikoBEC: no generator source for {}, left as-is", fluid.getName());
            }
            // Preserve the assembler quantity, independent of the generator batch size.
            result[i] = source == null ? input.copy() : new FluidStack(source, input.amount);
        }
        return result;
    }

    private static FluidStack singleFluid(FluidStack[] stacks) {
        if (stacks == null || stacks.length != 1) return null;
        FluidStack stack = stacks[0];
        return stack != null && stack.getFluid() != null && stack.amount > 0 ? stack : null;
    }
}
