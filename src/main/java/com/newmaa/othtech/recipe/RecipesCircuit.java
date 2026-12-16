package com.newmaa.othtech.recipe;

import static com.newmaa.othtech.utils.Utils.setStackSize;
import static gregtech.api.enums.TierEU.RECIPE_MV;
import static gregtech.api.enums.TierEU.RECIPE_UEV;
import static gregtech.api.enums.TierEU.RECIPE_UHV;
import static gregtech.api.enums.TierEU.RECIPE_UV;
import static gregtech.api.recipe.RecipeMaps.nanochipAssemblyMatrixRecipes;
import static gregtech.api.util.GTRecipeBuilder.HOURS;
import static gregtech.api.util.GTRecipeBuilder.SECONDS;
import static gregtech.api.util.GTRecipeConstants.AssemblyLine;
import static gregtech.api.util.GTRecipeConstants.PCB_NANITE_MATERIAL;
import static gregtech.api.util.GTRecipeConstants.RESEARCH_ITEM;
import static gregtech.api.util.GTRecipeConstants.SCANNING;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.common.OTHItemList;
import com.newmaa.othtech.common.item.OTHCircuitComponent;
import com.newmaa.othtech.common.materials.BWLiquids;
import com.newmaa.othtech.common.materials.OTHEntangled;
import com.newmaa.othtech.common.materials.OTHMaterials;
import com.newmaa.othtech.common.recipemap.EntanglementPointCostKey;
import com.newmaa.othtech.common.recipemap.Recipemaps;
import com.newmaa.othtech.common.world.EntanglementPoints;
import com.newmaa.othtech.utils.ModsEnum;
import com.newmaa.othtech.utils.RecipeFluids;
import com.newmaa.othtech.utils.RecipeStacks;

import appeng.api.AEApi;
import goodgenerator.items.GGMaterial;
import gregtech.api.enums.CondensateType;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.NaniteTier;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.TierEU;
import gregtech.api.enums.VoltageIndex;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.recipe.metadata.BoardProcessingModuleFluidKey;
import gregtech.api.recipe.metadata.NanochipAssemblyMatrixTierKey;
import gregtech.api.recipe.metadata.PCBFactoryTierKey;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTRecipeBuilder;
import gregtech.api.util.GTRecipeConstants;
import gregtech.api.util.GTUtility;
import gregtech.api.util.recipe.Scanning;
import gregtech.common.tileentities.machines.multi.nanochip.util.CircuitCalibration;
import gregtech.common.tileentities.machines.multi.nanochip.util.CircuitComponent;
import gtPlusPlus.core.material.MaterialMisc;
import gtPlusPlus.core.material.MaterialsAlloy;
import gtPlusPlus.core.material.MaterialsElements;
import gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList;
import gtnhintergalactic.recipe.IGRecipeMaps;
import gtnhlanth.common.register.WerkstoffMaterialPool;
import ic2.core.Ic2Items;
import li.cil.oc.OpenComputers;
import tectech.recipe.TTRecipeAdder;
import tectech.recipe.TecTechRecipeMaps;
import tectech.thing.CustomItemList;
import tectech.thing.item.ItemAstralArrayFabricator;

public class RecipesCircuit implements IRecipePool {

    public static ItemStack getAstralArray(int amount) {
        return new ItemStack(ItemAstralArrayFabricator.INSTANCE, amount);
    }

    @Override
    public void loadRecipes() {
        exoticRecipes();

        Fluid i140 = FluidRegistry.getFluid(RecipeFluids.gtppMoltenName(MaterialsAlloy.INDALLOY_140));
        Fluid bio = FluidRegistry.getFluid(RecipeFluids.gtppMoltenName(MaterialMisc.MUTATED_LIVING_SOLDER));

        final RecipeMap<?> ISA = Recipemaps.MegaIsaForge;
        final RecipeMap<?> MQFT = Recipemaps.QFTMega;
        final RecipeMap<?> Assem = RecipeMaps.assemblerRecipes;
        final int eut = 1000000000;
        // 690
        GTValues.RA.stdBuilder()
            .metadata(RESEARCH_ITEM, GTModHandler.getModItem(OpenComputers.ID(), "item", 1, 103))
            .metadata(SCANNING, new Scanning(HOURS * 2, RECIPE_MV))
            .itemOutputs(OTHItemList.NukeThrowable.get(1))
            .itemInputs(
                GTModHandler.getModItem(OpenComputers.ID(), "item", 1, 33),
                OTHItemList.AF.get(1),
                setStackSize(GTModHandler.getModItem(OpenComputers.ID(), "item", 1, 27), 3072),
                setStackSize(GTModHandler.getModItem(OpenComputers.ID(), "item", 1, 28), 256 + 64 + 16),
                GTModHandler.getModItem(OpenComputers.ID(), "item", 2, 90),
                setStackSize(ItemList.Circuit_Chip_Ram.get(1), 4096),
                setStackSize(ItemList.Circuit_Parts_ResistorASMD.get(1), 512),
                setStackSize(ItemList.Circuit_Parts_DiodeASMD.get(1), 512),
                setStackSize(ItemList.Circuit_Parts_TransistorASMD.get(1), 512),
                setStackSize(ItemList.Circuit_Parts_CapacitorASMD.get(1), 512),
                setStackSize(ItemList.Circuit_Parts_InductorASMD.get(1), 512),
                setStackSize(RecipeStacks.exact(1, Ic2Items.reactorVentDiamond.getItem(), 1), 48),
                GTOreDictUnificator.get(OrePrefixes.pipeTiny, Materials.Copper, 16),
                GTOreDictUnificator.get(OrePrefixes.wireGt01, Materials.SuperconductorLuV, 64))
            .fluidInputs(
                Materials.Copper.getMolten(9216),
                Materials.SolderingAlloy.getMolten(6144),
                Materials.SuperCoolant.getFluid(2000),
                Materials.Gold.getMolten(1440))
            .duration(150 * 20)
            .eut(RECIPE_UV)
            .addTo(AssemblyLine);

        GTValues.RA.stdBuilder()
            .metadata(NanochipAssemblyMatrixTierKey.INSTANCE, VoltageIndex.ZPM)
            .metadata(GTRecipeConstants.CIRCUIT_CALIBRATION_TYPE, CircuitCalibration.SPECIAL)
            .itemOutputs(OTHItemList.NukeThrowable.get(1))
            .itemInputs(
                CircuitComponent.ProcessedBasicMainframeCasing.getFakeStack(1),
                CircuitComponent.ProcessedWireElectrum.getFakeStack(160),
                OTHCircuitComponent.AF.getFakeStack(1),
                CircuitComponent.ProcessedBoardMultifiberglassElite.getFakeStack(4),
                setStackSize(CircuitComponent.Microprocessor.getFakeStack(1), 256),
                setStackSize(CircuitComponent.ProcessedChipNanoCPU.getFakeStack(1), 3072),
                setStackSize(CircuitComponent.ProcessedChipRAM.getFakeStack(1), 4096),
                setStackSize(CircuitComponent.ProcessedOpticalSMDResistor.getFakeStack(1), 240),
                setStackSize(CircuitComponent.ProcessedOpticalSMDDiode.getFakeStack(1), 240),
                setStackSize(CircuitComponent.ProcessedOpticalSMDTransistor.getFakeStack(1), 240),
                setStackSize(CircuitComponent.ProcessedOpticalSMDCapacitor.getFakeStack(1), 240),
                setStackSize(CircuitComponent.ProcessedOpticalSMDInductor.getFakeStack(1), 240),
                CircuitComponent.ProcessedSuperconductorZPM.getFakeStack(32))
            .fluidInputs(
                Materials.Iridium.getMolten(1440),
                Materials.SolderingAlloy.getMolten(6144),
                Materials.SuperCoolant.getFluid(2000),
                Materials.Gold.getMolten(1440))
            .duration(150 * 20)
            .eut(RECIPE_UEV)
            .addTo(nanochipAssemblyMatrixRecipes);

        // 超时空电路基板
        GTValues.RA.stdBuilder()
            .itemOutputs(OTHItemList.boardTransM.get(2))
            .itemInputs(
                GTOreDictUnificator.get(OrePrefixes.plateDense, Materials.SpaceTime, 16),
                GTOreDictUnificator.get(OrePrefixes.nanite, Materials.TranscendentMetal, 16),
                CustomItemList.SpacetimeCompressionFieldGeneratorTier0.get(2))
            .fluidInputs(Materials.ExcitedDTSC.getFluid(2000))
            .duration(40 * 20)
            .eut(eut)
            .addTo(MQFT);
        // 悖论消置器
        GTValues.RA.stdBuilder()
            .itemOutputs(OTHItemList.capTransM.get(4))
            .itemInputs(
                GTOreDictUnificator.get(OrePrefixes.plateDense, Materials.Infinity, 16),
                GTOreDictUnificator.get(OrePrefixes.circuit, Materials.UMV, 4),
                CustomItemList.StabilisationFieldGeneratorTier0.get(2))
            .fluidInputs(Materials.ExcitedDTSC.getFluid(2000))
            .duration(40 * 20)
            .eut(eut)
            .addTo(MQFT);
        // 超距遥感器
        GTValues.RA.stdBuilder()
            .itemOutputs(OTHItemList.transTransM.get(4))
            .itemInputs(
                GTOreDictUnificator.get(OrePrefixes.plateDense, Materials.Universium, 4),
                GTOreDictUnificator.get(OrePrefixes.circuit, Materials.MAX, 2),
                GTOreDictUnificator.get(OrePrefixes.nanite, Materials.TranscendentMetal, 64),
                CustomItemList.SpacetimeCompressionFieldGeneratorTier6.get(4),
                ItemList.Field_Generator_UXV.get(1),
                ItemList.Sensor_UXV.get(1))
            .fluidInputs(Materials.ExcitedDTSC.getFluid(4000))
            .duration(80 * 20)
            .eut(eut)
            .addTo(MQFT);
        // 超维卡西米尔发生器
        GTValues.RA.stdBuilder()
            .itemOutputs(OTHItemList.induTransM.get(4))
            .itemInputs(
                GTOreDictUnificator.get(OrePrefixes.plateDense, Materials.MagMatter, 4),
                GTOreDictUnificator.get(OrePrefixes.circuit, Materials.MAX, 2),
                OTHItemList.beeISAM.get(64),
                OTHItemList.leCasimirM.get(16),
                getAstralArray(1))
            .fluidInputs(Materials.ExcitedDTSC.getFluid(4000))
            .duration(80 * 20)
            .eut(eut)
            .addTo(MQFT);
        // 时空升变蜂巢
        GTValues.RA.stdBuilder()
            .itemOutputs(OTHItemList.resTransM.get(4))
            .itemInputs(
                GTOreDictUnificator.get(OrePrefixes.plateDense, Materials.SpaceTime, 16),
                GTOreDictUnificator.get(OrePrefixes.circuit, Materials.UXV, 4),
                GTOreDictUnificator.get(OrePrefixes.nanite, Materials.Glowstone, 64),
                GTOreDictUnificator.get(OrePrefixes.wireGt01, Materials.SuperconductorUMV, 64),
                GTOreDictUnificator.get(OrePrefixes.wireGt01, Materials.SuperconductorUMV, 64),
                ItemList.Field_Generator_UMV.get(1))
            .fluidInputs(Materials.ExcitedDTSC.getFluid(4000))
            .duration(80 * 20)
            .eut(eut)
            .addTo(MQFT);
        // 创世纪信息注入器
        GTValues.RA.stdBuilder()
            .itemOutputs(OTHItemList.dioTransM.get(4))
            .itemInputs(
                GTOreDictUnificator.get(OrePrefixes.circuit, Materials.MAX, 2),
                OTHItemList.beeISAM.get(16),
                CustomItemList.TimeAccelerationFieldGeneratorTier5.get(4),
                ItemList.Field_Generator_UXV.get(1),
                ItemList.Emitter_UXV.get(2))
            .fluidInputs(Materials.ExcitedDTSC.getFluid(4000))
            .duration(80 * 20)
            .eut(eut)
            .addTo(MQFT);
        // 微型卡西米尔发生器
        GTValues.RA.stdBuilder()
            .itemOutputs(OTHItemList.leCasimirM.get(16))
            .itemInputs(
                OTHItemList.finCasimirM.get(16),
                OTHItemList.beeISAM.get(16),
                GTOreDictUnificator.get(OrePrefixes.circuit, Materials.UIV, 32),
                GTOreDictUnificator.get(OrePrefixes.nanite, Materials.Eternity, 16))
            .fluidInputs(Materials.ExcitedDTSC.getFluid(4000), BWLiquids.Stars.getFluidOrGas(16 * 144))
            .duration(256 * 20)
            .eut(eut)
            .addTo(ISA);
        // 卡西米尔鳍片
        GTValues.RA.stdBuilder()
            .itemOutputs(OTHItemList.finCasimirM.get(16))
            .itemInputs(
                OTHItemList.boardCasimirM.get(8),
                OTHItemList.beeISAM.get(4),
                OTHItemList.beeMagM.get(4),
                OTHItemList.boardCasimirM.get(8),
                GTOreDictUnificator.get(OrePrefixes.foil, Materials.WhiteDwarfMatter, 32),
                GTOreDictUnificator.get(OrePrefixes.foil, Materials.TranscendentMetal, 48),
                GTOreDictUnificator.get(OrePrefixes.foil, Materials.TranscendentMetal, 48),
                GTOreDictUnificator.get(OrePrefixes.foil, Materials.MagMatter, 32),
                GTOreDictUnificator.get(OrePrefixes.stick, Materials.MagMatter, 4),
                CustomItemList.StabilisationFieldGeneratorTier5.get(2))
            .fluidInputs(Materials.ExcitedDTSC.getFluid(256 * 144), BWLiquids.Stars.getFluidOrGas(12 * 144))
            .duration(256 * 20)
            .eut(eut)
            .addTo(ISA);
        // 卡西米尔基板
        GTValues.RA.stdBuilder()
            .itemOutputs(OTHItemList.boardCasimirM.get(16))
            .itemInputs(
                GTOreDictUnificator.get(OrePrefixes.itemCasing, Materials.WhiteDwarfMatter, 64),
                GTOreDictUnificator.get(OrePrefixes.foil, Materials.WhiteDwarfMatter, 64))
            .fluidInputs(
                Materials.ExcitedDTSC.getFluid(64 * 144),
                BWLiquids.Stars.getFluidOrGas(8 * 144),
                Materials.MagMatter.getMolten(64 * 144),
                Materials.WhiteDwarfMatter.getMolten(64 * 144),
                Materials.Universium.getMolten(64 * 144),
                Materials.SpaceTime.getMolten(64 * 144))
            .duration(128 * 20)
            .eut(eut)
            .addTo(ISA);
        // 时空能源接收器
        GTValues.RA.stdBuilder()
            .itemOutputs(OTHItemList.energyHatchSpacetimeM.get(4))
            .itemInputs(
                ItemList.ZPM5.get(4),
                ItemList.Wireless_Hatch_Energy_UMV.get(16),
                ItemList.Wireless_Hatch_Energy_UMV.get(16),
                ItemList.Emitter_UMV.get(16))
            .fluidInputs(Materials.ExcitedDTSC.getFluid(16 * 144), BWLiquids.Stars.getFluidOrGas(4 * 144))
            .duration(512 * 20)
            .eut(eut)
            .addTo(ISA);
        // UIV
        GTValues.RA.stdBuilder()
            .itemOutputs(ItemList.Circuit_TranscendentProcessor.get(1))
            .itemInputs(
                OTHItemList.boardTransM.get(2),
                OTHItemList.energyHatchSpacetimeM.get(1),
                OTHItemList.capTransM.get(16),
                OTHItemList.resTransM.get(16),
                GTOreDictUnificator.get(OrePrefixes.wireGt01, Materials.SuperconductorUMV, 16))
            .fluidInputs(BWLiquids.Stars.getFluidOrGas(4 * 144))
            .duration(60 * 20)
            .eut(TierEU.MAX)
            .addTo(ISA);
        // UMV
        GTValues.RA.stdBuilder()
            .itemOutputs(ItemList.Circuit_TranscendentAssembly.get(1))
            .itemInputs(
                OTHItemList.boardTransM.get(4),
                OTHItemList.energyHatchSpacetimeM.get(4),
                OTHItemList.transTransM.get(4),
                OTHItemList.capTransM.get(32),
                OTHItemList.resTransM.get(32),
                GTOreDictUnificator.get(OrePrefixes.wireGt02, Materials.SuperconductorUMV, 8))
            .fluidInputs(BWLiquids.Stars.getFluidOrGas(8 * 144))
            .duration(120 * 20)
            .eut(TierEU.MAX)
            .addTo(ISA);
        // UXV
        GTValues.RA.stdBuilder()
            .itemOutputs(ItemList.Circuit_TranscendentComputer.get(1))
            .itemInputs(
                OTHItemList.boardTransM.get(8),
                OTHItemList.leCasimirM.get(4),
                OTHItemList.transTransM.get(32),
                OTHItemList.capTransM.get(64),
                OTHItemList.resTransM.get(64),
                GTOreDictUnificator.get(OrePrefixes.wireGt04, Materials.SuperconductorUMV, 4))
            .fluidInputs(BWLiquids.Stars.getFluidOrGas(16 * 144))
            .duration(240 * 20)
            .eut(TierEU.MAX)
            .addTo(ISA);
        GTValues.RA.stdBuilder()
            .itemOutputs(ItemList.Circuit_TranscendentComputer.get(1))
            .itemInputs(
                OTHItemList.boardTransM.get(8),
                OTHItemList.socInfM.get(4),
                GTOreDictUnificator.get(OrePrefixes.wireGt04, Materials.SuperconductorUMV, 1))
            .fluidInputs(BWLiquids.Stars.getFluidOrGas(8 * 144))
            .duration(120 * 20)
            .eut(TierEU.MAX)
            .addTo(ISA);
        // MAX
        GTValues.RA.stdBuilder()
            .itemOutputs(ItemList.Circuit_TranscendentMainframe.get(1))
            .itemInputs(
                GTOreDictUnificator.get(OrePrefixes.frameGt, Materials.WhiteDwarfMatter, 2),
                ItemList.Circuit_TranscendentComputer.get(2),
                OTHItemList.induTransM.get(16),
                OTHItemList.dioTransM.get(16),
                OTHItemList.transTransM.get(64),
                OTHItemList.capTransM.get(64),
                OTHItemList.resTransM.get(64),
                GTOreDictUnificator.get(OrePrefixes.wireGt08, Materials.SuperconductorUMV, 2))
            .fluidInputs(BWLiquids.Stars.getFluidOrGas(64 * 144))
            .duration(1200 * 20)
            .eut(TierEU.MAX)
            .addTo(ISA);
        // TransSoC
        GTValues.RA.stdBuilder()
            .itemOutputs(OTHItemList.socInfM.get(1))
            .itemInputs(
                ItemList.Field_Generator_MAX.get(0),
                GTUtility.getIntegratedCircuit(17),
                OTHItemList.capTransM.get(16),
                OTHItemList.energyHatchSpacetimeM.get(4),
                GTOreDictUnificator.get(OrePrefixes.foil, Materials.WhiteDwarfMatter, 64))
            .fluidInputs(BWLiquids.Stars.getFluidOrGas(10 * 144))
            .duration(64 * 20)
            .eut(TierEU.MAX)
            .addTo(ISA);
        // general soc
        GTValues.RA.stdBuilder()
            .itemOutputs(OTHItemList.socNorM.get(16))
            .itemInputs(
                ItemList.Field_Generator_UMV.get(0),
                GTUtility.getIntegratedCircuit(1),
                ItemList.Circuit_Silicon_Wafer7.get(1),
                WerkstoffMaterialPool.CeriumDopedLutetiumAluminiumGarnet.get(OrePrefixes.gemExquisite, 4))
            .fluidInputs(
                Materials.UUMatter.getFluid(1600),
                MaterialsElements.STANDALONE.HYPOGEN.getFluidStack(2000),
                Materials.BioMediumSterilized.getFluid(1600))
            .duration(200 * 20)
            .requiresCleanRoom()
            .requiresLowGravity()
            .eut(TierEU.UMV)
            .addTo(MQFT);
        // ULV–ZPM circuits from Universal SoC in the Nanochip Assembly Matrix.
        addUniversalSocRecipe(
            CircuitComponent.NandChip,
            4096,
            1,
            20,
            30,
            OTHCircuitComponent.PLASTIC_BOARD.getFakeStack(4),
            Materials.Lead.getMolten(72));
        addUniversalSocRecipe(
            CircuitComponent.Microprocessor,
            2048,
            1,
            80,
            120,
            OTHCircuitComponent.ADVANCED_PLASTIC_BOARD.getFakeStack(8),
            Materials.Tin.getMolten(144));
        addUniversalSocRecipe(
            CircuitComponent.IntegratedProcessor,
            1024,
            1,
            320,
            480,
            OTHCircuitComponent.ADVANCED_PLASTIC_BOARD.getFakeStack(16),
            Materials.SolderingAlloy.getMolten(576));
        addUniversalSocRecipe(
            CircuitComponent.NanoProcessor,
            512,
            1,
            1280,
            1920,
            OTHCircuitComponent.ADVANCED_PLASTIC_BOARD.getFakeStack(16),
            new FluidStack(i140, 2304));
        addUniversalSocRecipe(
            CircuitComponent.QuantumProcessor,
            256,
            2,
            5120,
            7680,
            OTHCircuitComponent.ADVANCED_BOARD.getFakeStack(32),
            new FluidStack(i140, 2304 * 4));
        addUniversalSocRecipe(
            CircuitComponent.CrystalProcessor,
            128,
            2,
            5120 * 4,
            7680 * 4,
            CircuitComponent.ProcessedBoardMultifiberglassElite.getFakeStack(32),
            new FluidStack(bio, 576));
        addUniversalSocRecipe(
            CircuitComponent.WetwareProcessor,
            64,
            4,
            5120 * 16,
            7680 * 16,
            CircuitComponent.ProcessedBoardWetwareLifesupport.getFakeStack(16),
            new FluidStack(bio, 576));
        addUniversalSocRecipe(
            CircuitComponent.BiowareProcessor,
            32,
            16,
            5120 * 64,
            7680 * 64,
            CircuitComponent.ProcessedBoardBioMutated.getFakeStack(8),
            new FluidStack(bio, 2304),
            new FluidStack(
                FluidRegistry.getFluidID(RecipeFluids.gtppMoltenName(MaterialsElements.STANDALONE.CHRONOMATIC_GLASS)),
                16 * 72));
    }

    private static void addUniversalSocRecipe(CircuitComponent output, int outputCount, int socCount, int duration,
        long eut, ItemStack board, FluidStack... fluids) {
        GTValues.RA.stdBuilder()
            .metadata(NanochipAssemblyMatrixTierKey.INSTANCE, VoltageIndex.ZPM)
            .metadata(GTRecipeConstants.CIRCUIT_CALIBRATION_TYPE, output.circuitType)
            .itemInputs(board, OTHCircuitComponent.UNIVERSAL_SOC.getFakeStack(socCount))
            .itemOutputs(output.getFakeStack(outputCount))
            .fluidInputs(fluids)
            .duration(duration)
            .eut(eut)
            .addTo(nanochipAssemblyMatrixRecipes);
    }

    void exoticRecipes() {
        // Board
        GTRecipeBuilder.builder()
            .itemOutputs(ItemList.Circuit_Board_Exotic.get(8))
            .itemInputs(
                GTOreDictUnificator.get(OrePrefixes.plate, Materials.RadoxPolymer, 1),
                GTOreDictUnificator.get(OrePrefixes.foil, Materials.SixPhasedCopper, 16),
                GTOreDictUnificator.get(OrePrefixes.foil, Materials.Shijima, 16),
                GTOreDictUnificator.get(OrePrefixes.foil, Materials.SuperconductorUEVBase, 16),
                GTUtility.getIntegratedCircuit(1))
            .fluidInputs(
                Materials.AquaRegia.getFluid(5000),
                Materials.DimensionallyShiftedSuperfluid.getFluid(1440),
                Materials.DTR.getFluid(144))
            .metadata(PCBFactoryTierKey.INSTANCE, 1)
            .eut(RECIPE_UV)
            .duration(2460)
            .addTo(RecipeMaps.pcbFactoryRecipes);
        GTRecipeBuilder.builder()
            .itemOutputs(ItemList.Circuit_Board_Exotic.get(10))
            .itemInputs(
                GTOreDictUnificator.get(OrePrefixes.plate, Materials.RadoxPolymer, 1),
                GTOreDictUnificator.get(OrePrefixes.foil, Materials.SixPhasedCopper, 16),
                GTOreDictUnificator.get(OrePrefixes.foil, Materials.Shijima, 16),
                GTOreDictUnificator.get(OrePrefixes.foil, Materials.SuperconductorUEVBase, 16),
                GTUtility.getIntegratedCircuit(2))
            .fluidInputs(
                Materials.AquaRegia.getFluid(5000),
                Materials.DimensionallyShiftedSuperfluid.getFluid(1440),
                Materials.DTR.getFluid(144))
            .metadata(PCB_NANITE_MATERIAL, Materials.Silver)
            .metadata(PCBFactoryTierKey.INSTANCE, 2)
            .eut(RECIPE_UHV)
            .duration(2400)
            .addTo(RecipeMaps.pcbFactoryRecipes);
        GTRecipeBuilder.builder()
            .itemOutputs(ItemList.Circuit_Board_Exotic.get(12))
            .itemInputs(
                GTOreDictUnificator.get(OrePrefixes.plate, Materials.RadoxPolymer, 1),
                GTOreDictUnificator.get(OrePrefixes.foil, Materials.SixPhasedCopper, 16),
                GTOreDictUnificator.get(OrePrefixes.foil, Materials.Shijima, 16),
                GTOreDictUnificator.get(OrePrefixes.foil, Materials.SuperconductorUEVBase, 16),
                GTUtility.getIntegratedCircuit(3))
            .fluidInputs(
                Materials.AquaRegia.getFluid(5000),
                Materials.DimensionallyShiftedSuperfluid.getFluid(1440),
                Materials.DTR.getFluid(144))
            .metadata(PCB_NANITE_MATERIAL, Materials.Gold)
            .metadata(PCBFactoryTierKey.INSTANCE, 3)
            .eut(RECIPE_UHV)
            .duration(2400)
            .addTo(RecipeMaps.pcbFactoryRecipes);
        GTRecipeBuilder.builder()
            .itemOutputs(ItemList.Circuit_Board_Exotic.get(24))
            .itemInputs(
                GTOreDictUnificator.get(OrePrefixes.plate, Materials.SpaceTime, 1),
                GTOreDictUnificator.get(OrePrefixes.foil, Materials.SixPhasedCopper, 12),
                GTOreDictUnificator.get(OrePrefixes.foil, Materials.Shijima, 12),
                GTOreDictUnificator.get(OrePrefixes.foil, Materials.SuperconductorUEVBase, 12),
                GTUtility.getIntegratedCircuit(3))
            .fluidInputs(
                OTHMaterials.HCl100000.getFluid(100),
                Materials.DimensionallyShiftedSuperfluid.getFluid(576),
                Materials.DTR.getFluid(144))
            .metadata(PCB_NANITE_MATERIAL, Materials.Gold)
            .metadata(PCBFactoryTierKey.INSTANCE, 3)
            .eut(RECIPE_UHV)
            .duration(20 * SECONDS)
            .addTo(RecipeMaps.pcbFactoryRecipes);

        // R03 — Orbital Assembly Module Mk II.
        ItemStack singularity = AEApi.instance()
            .definitions()
            .materials()
            .singularity()
            .maybeStack(1)
            .get();
        GTValues.RA.stdBuilder()
            .itemInputs(
                singularity.copy(),
                GregtechItemList.Laser_Lens_Special.get(8),
                ItemList.ComputationalMatrixNanochipCasing.get(1),
                ItemList.SuperconductorComposite.get(1),
                ItemList.Tesseract.get(4),
                GTOreDictUnificator.get(OrePrefixes.foil, Materials.Churitsu, 32),
                GTOreDictUnificator.get(OrePrefixes.foil, Materials.ProtoHalkonite, 32),
                GTOreDictUnificator.get(OrePrefixes.wireFine, Materials.Infinity, 64))
            .fluidInputs(
                MaterialsElements.STANDALONE.CELESTIAL_TUNGSTEN.getFluidStack(576),
                Materials.Neutronium.getMolten(1440),
                Materials.CosmicNeutronium.getMolten(1440),
                MaterialMisc.MUTATED_LIVING_SOLDER.getFluidStack(576))
            .itemOutputs(OTHItemList.ExoticEntanglementComputationArray.get(8))
            .metadata(IGRecipeMaps.MODULE_TIER, 2)
            .duration(20 * SECONDS)
            .eut(RECIPE_UEV)
            .addTo(IGRecipeMaps.spaceAssemblerRecipes);

        // R04 — BEC requires one minimum nanite tier per item input slot.
        NaniteTier t = NaniteTier.Transcendent;
        GTValues.RA.stdBuilder()
            .itemInputs(
                singularity.copy(),
                GregtechItemList.Laser_Lens_Special.get(16),
                ItemList.ComputationalMatrixNanochipCasing.get(1),
                ItemList.SuperconductorComposite.get(1),
                ItemList.EnergisedTesseract.get(4),
                GTOreDictUnificator.get(OrePrefixes.foil, Materials.Churitsu, 64),
                GTOreDictUnificator.get(OrePrefixes.foil, Materials.ProtoHalkonite, 64),
                GTOreDictUnificator.get(OrePrefixes.wireGt01, Materials.SuperconductorUEV, 64))
            .fluidInputs(
                CondensateType.CelestialTungsten.getEntangled(576),
                CondensateType.Neutronium.getEntangled(1440),
                CondensateType.CosmicNeutronium.getEntangled(1440),
                OTHEntangled.MutatedLivingSolder.getEntangled(576))
            .itemOutputs(OTHItemList.ExoticEntanglementComputationArray.get(20))
            .metadata(GTRecipeConstants.NANITE_TIERS, new NaniteTier[] { t, t, t, t, t, t, t, t })
            .duration(150 * SECONDS)
            .eut(RECIPE_UEV)
            .addTo(TecTechRecipeMaps.condensateAssemblingRecipes);
        final int researchComputationPerTick = 1024;
        final long researchComputation = 200L * researchComputationPerTick;
        final int researchVoltage = (int) RECIPE_UEV;
        final int researchAmperage = 1;
        // R05 — Exotic Circuit
        TTRecipeAdder.addResearchableAssemblylineRecipeLong(
            OTHItemList.ExoticEntanglementResolverArray.get(1),
            researchComputation,
            researchComputationPerTick,
            researchVoltage,
            researchAmperage,
            new Object[] { ItemList.Circuit_Board_Exotic.get(1), OTHItemList.ExoticEntanglementResolverArray.get(4),
                ItemList.Circuit_Parts_CapacitorXSMD.get(32), ItemList.Circuit_Parts_DiodeXSMD.get(32),
                GTOreDictUnificator.get(OrePrefixes.wireGt01, Materials.SuperconductorUEV, 8),
                GGMaterial.metastableOganesson.get(OrePrefixes.bolt, 48) },
            new FluidStack[] { Materials.DTEC.getFluid(50), Materials.Kevlar.getMolten(288) },
            ItemList.Circuit_ExoticProcessor.get(1),
            20 * SECONDS,
            (int) RECIPE_UEV);
        // Resolver
        GTValues.RA.stdBuilder()
            .itemInputs(
                GTOreDictUnificator.get(OrePrefixes.itemCasing, Materials.Infinity, 8),
                GTOreDictUnificator.get(OrePrefixes.wireGt02, Materials.SuperconductorUEV, 4),
                ItemList.Sensor_ZPM.get(1))
            .itemOutputs(OTHItemList.ExoticEntanglementResolverArray.get(1))
            .metadata(EntanglementPointCostKey.INSTANCE, 1L)
            .duration(5 * 20)
            .eut(TierEU.UHV)
            .addTo(Recipemaps.ExoticEntanglementResolver);

        // Preserve the 200-second research baseline at the minimum available computation.

        // R06 — Exotic Assembly.
        TTRecipeAdder.addResearchableAssemblylineRecipeLong(
            ItemList.Circuit_ExoticProcessor.get(1),
            researchComputation,
            researchComputationPerTick,
            researchVoltage,
            researchAmperage,
            new Object[] { ItemList.Circuit_Board_Exotic.get(1), ItemList.Circuit_ExoticProcessor.get(4),
                ItemList.Circuit_Parts_InductorXSMD.get(48), ItemList.Circuit_Parts_CapacitorXSMD.get(60),
                ItemList.Circuit_Parts_ResistorXSMD.get(60),
                GTOreDictUnificator.get(OrePrefixes.wireGt01, Materials.SuperconductorUIV, 1),
                GTOreDictUnificator.get(OrePrefixes.wireGt01, Materials.SuperconductorUEV, 3),
                GTOreDictUnificator.get(OrePrefixes.wireFine, Materials.Infinity, 24),
                GTOreDictUnificator.get(OrePrefixes.foil, Materials.Kevlar, 64) },
            new FluidStack[] { Materials.ExcitedDTEC.getFluid(100), Materials.SuperCoolant.getFluid(20000),
                GGMaterial.metastableOganesson.getMolten(100) },
            ItemList.Circuit_ExoticAssembly.get(1),
            50 * SECONDS,
            (int) RECIPE_UEV);

        // R07 — Exotic Computer.
        TTRecipeAdder.addResearchableAssemblylineRecipeLong(
            ItemList.Circuit_ExoticAssembly.get(1),
            researchComputation,
            researchComputationPerTick,
            researchVoltage,
            researchAmperage,
            new Object[] { ItemList.Circuit_Board_Exotic.get(2), ItemList.Circuit_ExoticAssembly.get(4),
                ItemList.Circuit_Parts_TransistorXSMD.get(60), ItemList.Circuit_Parts_CapacitorXSMD.get(60),
                ItemList.Circuit_Parts_ResistorXSMD.get(60), ItemList.Circuit_Parts_DiodeXSMD.get(60),
                GTOreDictUnificator.get(OrePrefixes.wireGt01, Materials.SuperconductorUIV, 1),
                GTOreDictUnificator.get(OrePrefixes.wireGt01, Materials.SuperconductorUEV, 3),
                GTOreDictUnificator.get(OrePrefixes.wireFine, Materials.Infinity, 32),
                GTOreDictUnificator.get(OrePrefixes.foil, Materials.Kevlar, 64) },
            new FluidStack[] { Materials.ExcitedDTEC.getFluid(150), Materials.SuperCoolant.getFluid(40000),
                GGMaterial.metastableOganesson.getMolten(400) },
            ItemList.Circuit_ExoticComputer.get(1),
            100 * SECONDS,
            (int) RECIPE_UEV);

        // R08 — Exotic Mainframe. The computer is both the research sample and a recipe input.
        TTRecipeAdder.addResearchableAssemblylineRecipeLong(
            ItemList.Circuit_ExoticComputer.get(1),
            researchComputation,
            researchComputationPerTick,
            researchVoltage,
            researchAmperage,
            new Object[] { MaterialsElements.STANDALONE.CELESTIAL_TUNGSTEN.getFrameBox(8),
                ItemList.Circuit_ExoticComputer.get(4), ItemList.Circuit_Parts_TransistorXSMD.get(64),
                ItemList.Circuit_Parts_CapacitorXSMD.get(64), ItemList.Circuit_Parts_ResistorXSMD.get(64),
                ItemList.Circuit_Parts_InductorXSMD.get(64), ItemList.Circuit_Parts_DiodeXSMD.get(64),
                GTOreDictUnificator.get(OrePrefixes.wireGt01, Materials.SuperconductorUIV, 4),
                GTOreDictUnificator.get(OrePrefixes.wireGt01, Materials.SuperconductorUEV, 12),
                ItemList.Circuit_Chip_APIC.get(8), GTOreDictUnificator.get(OrePrefixes.foil, Materials.Kevlar, 64),
                GTOreDictUnificator.get(OrePrefixes.foil, Materials.RadoxPolymer, 16),
                GTOreDictUnificator.get(OrePrefixes.bolt, Materials.TranscendentMetal, 64),
                MaterialsElements.STANDALONE.ASTRAL_TITANIUM.getBolt(64) },
            new FluidStack[] { Materials.ExcitedDTEC.getFluid(200), GGMaterial.preciousMetalAlloy.getMolten(1152),
                Materials.UUMatter.getFluid(8000), GGMaterial.metastableOganesson.getMolten(800) },
            ItemList.Circuit_ExoticMainframe.get(1),
            200 * SECONDS,
            (int) RECIPE_UEV);

        exoticNanochipRecipes();
    }

    // ===================== Aleph Exotic Circuits =====================

    private static void alephRecipes() {
        ItemStack[] matrix = { ItemList.ComputationalMatrixNanochipCasing.get(1),
            GTUtility.copyAmount(4, OTHCircuitComponent.SILICON_NEURON.realStack.get()),
            ItemList.MetaMaterial_EnergyConduit1.get(1), ItemList.MetaMaterial_ElectrograviticValve1.get(1),
            GregtechItemList.Laser_Lens_Special.get(8),
            GTOreDictUnificator.get(OrePrefixes.wireGt01, Materials.SuperconductorUMVBase, 4),
            GTOreDictUnificator.get(OrePrefixes.plate, Materials.Hexanite, 8),
            GGMaterial.shirabon.get(OrePrefixes.frameGt, 1) };
        FluidStack catalyst = Materials.ExcitedDTEC.getFluid(288);
        if (!hasAlephInputs("computation matrix", matrix, catalyst)) return;
        GTValues.RA.stdBuilder()
            .itemInputs(matrix)
            .fluidInputs(catalyst)
            .itemOutputs(OTHItemList.AlephExoticComputationMatrix.get(4))
            .metadata(IGRecipeMaps.MODULE_TIER, 2)
            .duration(150 * SECONDS)
            .eut(TierEU.RECIPE_UMV)
            .addTo(IGRecipeMaps.spaceAssemblerRecipes);

        // A matrix must be present even when the shared points came from ordinary satellites.
        ItemStack[] resolver = { MaterialsElements.STANDALONE.HYPOGEN.getPlate(4),
            GTOreDictUnificator.get(OrePrefixes.wireGt02, Materials.SuperconductorUEV, 4), ItemList.Sensor_UV.get(1),
            OTHItemList.AlephExoticComputationMatrix.get(0) };
        if (!hasAlephInputs("resolver core", resolver)) return;
        GTValues.RA.stdBuilder()
            .itemInputs(resolver)
            .itemOutputs(OTHItemList.AlephExoticResolverCore.get(1))
            .metadata(EntanglementPointCostKey.INSTANCE, EntanglementPoints.ALEPH_CORE_COST)
            .duration(5 * SECONDS)
            .eut(TierEU.UEV)
            .addTo(Recipemaps.ExoticEntanglementResolver);

        // NAC quantities are component counts, not the inputs used to preprocess them.
        alephCircuit(
            OTHCircuitComponent.EXOTIC_PROCESSOR,
            2,
            20 * SECONDS,
            new ItemStack[] { OTHCircuitComponent.PROCESSED_EXOTIC_BOARD.getFakeStack(1),
                OTHCircuitComponent.ALEPH_RESOLVER_CORE.getFakeStack(1),
                CircuitComponent.ProcessedSuperconductorUEV.getFakeStack(4),
                OTHCircuitComponent.METASTABLE_OGANESSON_BOLT.getFakeStack(4) },
            Materials.DTEC.getFluid(50),
            Materials.Kevlar.getMolten(288));
        alephCircuit(
            OTHCircuitComponent.EXOTIC_PROCESSOR,
            3,
            20 * SECONDS,
            new ItemStack[] { OTHCircuitComponent.PROCESSED_EXOTIC_BOARD.getFakeStack(1),
                OTHCircuitComponent.ALEPH_RESOLVER_CORE.getFakeStack(1),
                CircuitComponent.ProcessedSuperconductorUIV.getFakeStack(1),
                OTHCircuitComponent.METASTABLE_OGANESSON_BOLT.getFakeStack(2) },
            Materials.DTEC.getFluid(50),
            Materials.Kevlar.getMolten(288));
        alephCircuit(
            OTHCircuitComponent.EXOTIC_ASSEMBLY,
            1,
            50 * SECONDS,
            new ItemStack[] { OTHCircuitComponent.PROCESSED_EXOTIC_BOARD.getFakeStack(1),
                OTHCircuitComponent.ALEPH_RESOLVER_CORE.getFakeStack(1),
                CircuitComponent.ProcessedSuperconductorUIV.getFakeStack(1),
                CircuitComponent.ProcessedWireInfinity.getFakeStack(2),
                OTHCircuitComponent.KEVLAR_FOIL.getFakeStack(8) },
            Materials.ExcitedDTEC.getFluid(50),
            Materials.SuperCoolant.getFluid(10000),
            GGMaterial.metastableOganesson.getMolten(50),
            MaterialsElements.STANDALONE.HYPOGEN.getFluidStack(144));
        // Use a matrix for both upgrades so UHV and UEV batches can consume every core in shared inputs.
        alephCircuit(
            OTHCircuitComponent.EXOTIC_COMPUTER,
            1,
            100 * SECONDS,
            new ItemStack[] { OTHCircuitComponent.PROCESSED_EXOTIC_BOARD.getFakeStack(1),
                OTHCircuitComponent.EXOTIC_ASSEMBLY.getFakeStack(2),
                CircuitComponent.ProcessedSuperconductorUMV.getFakeStack(1),
                CircuitComponent.ProcessedWireInfinity.getFakeStack(2),
                OTHCircuitComponent.KEVLAR_FOIL.getFakeStack(12),
                OTHCircuitComponent.ALEPH_COMPUTATION_MATRIX.getFakeStack(0) },
            Materials.ExcitedDTEC.getFluid(75),
            Materials.SuperCoolant.getFluid(20000),
            GGMaterial.metastableOganesson.getMolten(160));
        alephCircuit(
            OTHCircuitComponent.EXOTIC_MAINFRAME,
            1,
            200 * SECONDS,
            new ItemStack[] { OTHCircuitComponent.EXOTIC_MAINFRAME_CASING.getFakeStack(1),
                OTHCircuitComponent.EXOTIC_COMPUTER.getFakeStack(2),
                CircuitComponent.ProcessedSuperconductorUMV.getFakeStack(2),
                CircuitComponent.ProcessedChipAttoPIC.getFakeStack(4), OTHCircuitComponent.KEVLAR_FOIL.getFakeStack(32),
                CircuitComponent.ProcessedFoilRadoxPolymer.getFakeStack(16),
                CircuitComponent.ProcessedBoltTranscendentMetal.getFakeStack(24),
                OTHCircuitComponent.ASTRAL_TITANIUM_BOLT.getFakeStack(16),
                OTHCircuitComponent.ALEPH_COMPUTATION_MATRIX.getFakeStack(0) },
            Materials.ExcitedDTEC.getFluid(150),
            GGMaterial.preciousMetalAlloy.getMolten(1152),
            Materials.UUMatter.getFluid(8000),
            GGMaterial.metastableOganesson.getMolten(480));
    }

    private static boolean hasAlephInputs(String recipe, ItemStack[] items, FluidStack... fluids) {
        for (int i = 0; i < items.length; i++) {
            ItemStack input = items[i];
            if (!GTUtility.isStackValid(input)
                || (input.stackSize == 0 && !input.isItemEqual(OTHItemList.AlephExoticComputationMatrix.get(1))
                    && !input.isItemEqual(OTHCircuitComponent.ALEPH_COMPUTATION_MATRIX.getFakeStack(1)))) {
                OTHTechnology.LOG.error("Skipping Aleph {}: missing item input {}", recipe, i + 1);
                return false;
            }
        }
        for (int i = 0; i < fluids.length; i++) {
            if (!GTUtility.isStackValid(fluids[i]) || fluids[i].amount <= 0) {
                OTHTechnology.LOG.error("Skipping Aleph {}: missing fluid input {}", recipe, i + 1);
                return false;
            }
        }
        return true;
    }

    private static void alephCircuit(OTHCircuitComponent output, int count, int duration, ItemStack[] inputs,
        FluidStack... fluids) {
        if (!hasAlephInputs(output.nacName, inputs, fluids)) return;
        exoticMatrixRecipe(output, duration, count).itemInputs(inputs)
            .fluidInputs(fluids)
            .addTo(nanochipAssemblyMatrixRecipes);
    }

    private static void exoticNanochipRecipes() {
        if (ModsEnum.TwistSpaceTechnology.isModLoaded()) alephRecipes();
        // Leave the three unassigned material slots empty (air).
        GTValues.RA.stdBuilder()
            .itemInputs(
                CircuitComponent.ProcessedFoilPolybenzimidazole.getFakeStack(4),
                CircuitComponent.ProcessedFrameboxCelestialTungsten.getFakeStack(2),
                CircuitComponent.ScrewSixPhasedCopper.getFakeStack(2),
                CircuitComponent.CasingUEVSuperconductor.getFakeStack(1))
            .itemOutputs(OTHCircuitComponent.EXOTIC_MAINFRAME_CASING.getFakeStack(1))
            .duration(20 * SECONDS)
            .eut(TierEU.RECIPE_UMV)
            .addTo(RecipeMaps.nanochipEncasementWrapper);

        GTValues.RA.stdBuilder()
            .hidden()
            .metadata(BoardProcessingModuleFluidKey.INSTANCE, OTHCircuitComponent.EXOTIC_BOARD_FLUID_MODE)
            .itemInputs(OTHCircuitComponent.EXOTIC_BOARD.getFakeStack(1))
            .itemOutputs(OTHCircuitComponent.PROCESSED_EXOTIC_BOARD.getFakeStack(1))
            .duration(30 * SECONDS)
            .eut(RECIPE_UEV)
            .addTo(RecipeMaps.nanochipBoardProcessorRecipes);
        GTValues.RA.stdBuilder()
            .fake()
            .itemInputs(OTHCircuitComponent.EXOTIC_BOARD.getFakeStack(1))
            .fluidInputs(GGMaterial.fluoroantimonicAcid.getFluidOrGas(0))
            .fluidOutputs(Materials.HydrofluoricAcid.getFluid(0))
            .itemOutputs(OTHCircuitComponent.PROCESSED_EXOTIC_BOARD.getFakeStack(1))
            .duration(30 * SECONDS)
            .eut(RECIPE_UEV)
            .addTo(RecipeMaps.nanochipBoardProcessorRecipes);

        exoticMatrixRecipe(OTHCircuitComponent.EXOTIC_PROCESSOR, 20 * SECONDS)
            .itemInputs(
                OTHCircuitComponent.PROCESSED_EXOTIC_BOARD.getFakeStack(1),
                OTHCircuitComponent.EXOTIC_RESOLVER_ARRAY.getFakeStack(4),
                CircuitComponent.ProcessedOpticalSMDCapacitor.getFakeStack(12),
                CircuitComponent.ProcessedOpticalSMDDiode.getFakeStack(12),
                CircuitComponent.ProcessedSuperconductorUEV.getFakeStack(8),
                OTHCircuitComponent.METASTABLE_OGANESSON_BOLT.getFakeStack(8))
            .fluidInputs(Materials.DTEC.getFluid(50), Materials.Kevlar.getMolten(288))
            .addTo(nanochipAssemblyMatrixRecipes);

        // As for Optical circuits, the Matrix needs two lower-tier circuits instead of four.
        exoticMatrixRecipe(OTHCircuitComponent.EXOTIC_ASSEMBLY, 50 * SECONDS)
            .itemInputs(
                OTHCircuitComponent.PROCESSED_EXOTIC_BOARD.getFakeStack(1),
                OTHCircuitComponent.EXOTIC_PROCESSOR.getFakeStack(2),
                CircuitComponent.ProcessedOpticalSMDInductor.getFakeStack(16),
                CircuitComponent.ProcessedOpticalSMDCapacitor.getFakeStack(20),
                CircuitComponent.ProcessedOpticalSMDResistor.getFakeStack(20),
                CircuitComponent.ProcessedSuperconductorUIV.getFakeStack(1),
                CircuitComponent.ProcessedSuperconductorUEV.getFakeStack(2),
                CircuitComponent.ProcessedWireInfinity.getFakeStack(3),
                OTHCircuitComponent.KEVLAR_FOIL.getFakeStack(16))
            .fluidInputs(
                Materials.ExcitedDTEC.getFluid(100),
                Materials.SuperCoolant.getFluid(20000),
                GGMaterial.metastableOganesson.getMolten(100))
            .addTo(nanochipAssemblyMatrixRecipes);

        exoticMatrixRecipe(OTHCircuitComponent.EXOTIC_COMPUTER, 100 * SECONDS)
            .itemInputs(
                OTHCircuitComponent.PROCESSED_EXOTIC_BOARD.getFakeStack(2),
                OTHCircuitComponent.EXOTIC_ASSEMBLY.getFakeStack(2),
                CircuitComponent.ProcessedOpticalSMDTransistor.getFakeStack(20),
                CircuitComponent.ProcessedOpticalSMDCapacitor.getFakeStack(20),
                CircuitComponent.ProcessedOpticalSMDResistor.getFakeStack(20),
                CircuitComponent.ProcessedOpticalSMDDiode.getFakeStack(20),
                CircuitComponent.ProcessedSuperconductorUIV.getFakeStack(1),
                CircuitComponent.ProcessedSuperconductorUEV.getFakeStack(2),
                CircuitComponent.ProcessedWireInfinity.getFakeStack(4),
                OTHCircuitComponent.KEVLAR_FOIL.getFakeStack(24))
            .fluidInputs(
                Materials.ExcitedDTEC.getFluid(150),
                Materials.SuperCoolant.getFluid(40000),
                GGMaterial.metastableOganesson.getMolten(400))
            .addTo(nanochipAssemblyMatrixRecipes);

        exoticMatrixRecipe(OTHCircuitComponent.EXOTIC_MAINFRAME, 200 * SECONDS)
            .itemInputs(
                OTHCircuitComponent.EXOTIC_MAINFRAME_CASING.getFakeStack(1),
                OTHCircuitComponent.EXOTIC_COMPUTER.getFakeStack(2),
                CircuitComponent.ProcessedOpticalSMDTransistor.getFakeStack(24),
                CircuitComponent.ProcessedOpticalSMDCapacitor.getFakeStack(24),
                CircuitComponent.ProcessedOpticalSMDResistor.getFakeStack(24),
                CircuitComponent.ProcessedOpticalSMDInductor.getFakeStack(24),
                CircuitComponent.ProcessedOpticalSMDDiode.getFakeStack(24),
                CircuitComponent.ProcessedSuperconductorUIV.getFakeStack(4),
                CircuitComponent.ProcessedSuperconductorUEV.getFakeStack(8),
                CircuitComponent.ProcessedChipAttoPIC.getFakeStack(6),
                OTHCircuitComponent.KEVLAR_FOIL.getFakeStack(32),
                CircuitComponent.ProcessedFoilRadoxPolymer.getFakeStack(16),
                CircuitComponent.ProcessedBoltTranscendentMetal.getFakeStack(32),
                OTHCircuitComponent.ASTRAL_TITANIUM_BOLT.getFakeStack(32))
            .fluidInputs(
                Materials.ExcitedDTEC.getFluid(200),
                GGMaterial.preciousMetalAlloy.getMolten(1152),
                Materials.UUMatter.getFluid(8000),
                GGMaterial.metastableOganesson.getMolten(800))
            .addTo(nanochipAssemblyMatrixRecipes);
    }

    private static GTRecipeBuilder exoticMatrixRecipe(OTHCircuitComponent output, int duration) {
        return exoticMatrixRecipe(output, duration, 1);
    }

    private static GTRecipeBuilder exoticMatrixRecipe(OTHCircuitComponent output, int duration, int count) {
        return GTValues.RA.stdBuilder()
            .metadata(NanochipAssemblyMatrixTierKey.INSTANCE, VoltageIndex.UEV)
            .metadata(GTRecipeConstants.CIRCUIT_CALIBRATION_TYPE, output.calibration())
            .itemOutputs(output.getFakeStack(count))
            .duration(duration)
            .eut(TierEU.RECIPE_UIV);
    }
}
