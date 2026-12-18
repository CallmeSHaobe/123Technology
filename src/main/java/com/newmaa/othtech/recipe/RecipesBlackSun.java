package com.newmaa.othtech.recipe;

import static gregtech.api.util.GTRecipeBuilder.SECONDS;
import static gregtech.api.util.GTRecipeConstants.AssemblyLine;
import static gregtech.api.util.GTRecipeConstants.RESEARCH_ITEM;
import static gregtech.api.util.GTRecipeConstants.SCANNING;

import java.util.Collection;
import java.util.function.Supplier;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.common.OTHItemList;
import com.newmaa.othtech.common.dimensions.corona.CoronaLoader;
import com.newmaa.othtech.common.dimensions.solar.SolarCoreLoader;
import com.newmaa.othtech.common.materials.OTHMaterials;
import com.newmaa.othtech.utils.RecipeStacks;

import cpw.mods.fml.common.registry.GameRegistry;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.TierEU;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.api.util.recipe.Scanning;

/** Black Sun construction and singularity growth medium. Metal shaping is registered by RecipesSolaron. */
public final class RecipesBlackSun implements IRecipePool {

    @Override
    public void loadRecipes() {
        exploration();
        controllers();
        casings();
        fieldComponents();
        annihilatorUpgrades();
        condensate("普通", OTHItemList.SolarCrystal, 256);
        condensate("无瑕", OTHItemList.SolarCrystalFlawless, 64);
        condensate("传奇", OTHItemList.SolarCrystalExquisite, 4);
    }

    private static void exploration() {
        register(
            "01 异常恒星信号接收器",
            () -> GTValues.RA.stdBuilder()
                .itemInputs(
                    part(ItemList.Hull_UEV, 1),
                    part(ItemList.Cover_AdvancedRedstoneReceiver, 2),
                    part(ItemList.Sensor_UEV, 2),
                    part(ItemList.Emitter_UEV, 1),
                    part(ItemList.Tool_DataOrb, 1),
                    ore(OrePrefixes.circuit, Materials.UEV, 2),
                    ore(OrePrefixes.foil, Materials.TengamAttuned, 8),
                    ore(OrePrefixes.screw, Materials.TengamAttuned, 4))
                .fluidInputs(fluid("molten.mutatedlivingsolder", 288))
                .itemOutputs(checked(new ItemStack(CoronaLoader.LOCATOR)))
                .duration(20 * SECONDS)
                .eut(TierEU.UEV)
                .addTo(RecipeMaps.assemblerRecipes));

        register(
            "02 日冕之门",
            () -> GTValues.RA.stdBuilder()
                .metadata(RESEARCH_ITEM, part(ItemList.Cover_AdvancedRedstoneReceiver, 1))
                .metadata(SCANNING, new Scanning(120 * SECONDS, TierEU.UIV))
                .itemInputs(
                    external("gregtech", "gt.blockreinforced", 12, 1),
                    part(ItemList.Field_Generator_UIV, 4),
                    external("eternalsingularity", "eternal_singularity", 0, 4),
                    ore(OrePrefixes.frameGt, Materials.Infinity, 4),
                    part(ItemList.Sensor_UIV, 2),
                    part(ItemList.Emitter_UIV, 2),
                    circuit(Materials.UIV, 4),
                    part(ItemList.EnergisedTesseract, 2),
                    ore(OrePrefixes.foil, Materials.Infinity, 16),
                    ore(OrePrefixes.screw, Materials.Infinity, 32),
                    part(ItemList.Casing_Dim_Bridge, 2))
                .fluidInputs(
                    fluid("exciteddtec", 4_000),
                    fluid("dimensionallytranscendentresidue", 4_000),
                    fluid("molten.infinity", 1_152),
                    fluid("molten.hypogen", 576))
                .itemOutputs(checked(new ItemStack(CoronaLoader.GATE)))
                .duration(120 * SECONDS)
                .eut(TierEU.UMV)
                .addTo(AssemblyLine));

        register(
            "03 绝对领域发生器",
            () -> GTValues.RA.stdBuilder()
                .metadata(RESEARCH_ITEM, ore(OrePrefixes.plate, OTHMaterials.Solaron, 1))
                .metadata(SCANNING, new Scanning(120 * SECONDS, TierEU.UMV))
                .itemInputs(
                    part(ItemList.Hull_UMV, 1),
                    external("GoodGenerator", "magneticFluxCasing", 0, 8),
                    part(ItemList.Field_Generator_UMV, 4),
                    part(ItemList.Emitter_UMV, 4),
                    part(ItemList.Sensor_UMV, 2),
                    circuit(Materials.UMV, 4),
                    ore(OrePrefixes.plate, OTHMaterials.Solaron, 16),
                    part(OTHItemList.SolarCrystal, 4),
                    external("bartworks", "BW_TieredGlass", 8, 4),
                    part(ItemList.SuperconductorComposite, 32),
                    ore(OrePrefixes.screw, Materials.TengamAttuned, 32),
                    part(ItemList.Radiation_Proof_Prismatic_Naquadah_Composite_Sheet, 32),
                    part(ItemList.UMV_Coil, 4))
                .fluidInputs(
                    fluid("unformed hexanite", 2_304),
                    fluid("molten.tengampurified", 2_304),
                    fluid("molten.superconductoruivbase", 2_304),
                    fluid("oth.blacksun.solaron", 1_152))
                .itemOutputs(checked(new ItemStack(SolarCoreLoader.FIELD_GENERATOR)))
                .duration(90 * SECONDS)
                .eut(TierEU.UMV)
                .addTo(AssemblyLine));

    }

    private static void controllers() {
        register(
            "04 恒星深层物质虹吸阵列",
            () -> GTValues.RA.stdBuilder()
                .metadata(RESEARCH_ITEM, ore(OrePrefixes.ingot, OTHMaterials.Solaron, 1))
                .metadata(SCANNING, new Scanning(240 * SECONDS, TierEU.UMV))
                .itemInputs(
                    external("gregtech", "gt.blockmachines", 14011, 4),
                    part(ItemList.Hull_UMV, 1),
                    external("gtnhintergalactic", "gassiphoncasing", 0, 8),
                    part(ItemList.Electric_Pump_UMV, 8),
                    part(ItemList.Electric_Motor_UMV, 4),
                    part(ItemList.Robot_Arm_UMV, 2),
                    part(ItemList.Sensor_UMV, 4),
                    part(ItemList.Field_Generator_UMV, 2),
                    circuit(Materials.UMV, 4),
                    ore(OrePrefixes.plate, OTHMaterials.Solaron, 16),
                    part(OTHItemList.SolarCrystal, 4),
                    ore(OrePrefixes.rotor, Materials.StellarAlloy, 8),
                    part(ItemList.SuperconductorComposite, 32),
                    ore(OrePrefixes.screw, Materials.StellarAlloy, 32),
                    part(ItemList.Casing_Dim_Injector, 4),
                    part(ItemList.FluidRegulator_UMV, 4))
                .fluidInputs(
                    fluid("molten.celestialtungsten", 2_304),
                    fluid("molten.astraltitanium", 9_216),
                    fluid("superheavyradox", 8_000),
                    fluid("oth.blacksun.solaron", 2_304))
                .itemOutputs(part(OTHItemList.StellarSiphon, 1))
                .duration(180 * SECONDS)
                .eut(TierEU.UMV)
                .addTo(AssemblyLine));

        register(
            "05 超稳定反物质增殖阵列",
            () -> GTValues.RA.stdBuilder()
                .metadata(RESEARCH_ITEM, external("GoodGenerator", "protomatterActivationCoil", 0, 1))
                .metadata(SCANNING, new Scanning(240 * SECONDS, TierEU.UMV))
                .itemInputs(
                    part(ItemList.Hull_UMV, 1),
                    external("gregtech", "gt.blockmachines", 32029, 4),
                    external("GoodGenerator", "antimatterAnnihilationMatrix", 0, 4),
                    external("GoodGenerator", "protomatterActivationCoil", 0, 16),
                    part(OTHItemList.PhaseConjugateCasing, 8),
                    part(ItemList.Field_Generator_UMV, 4),
                    part(ItemList.Emitter_UMV, 4),
                    part(ItemList.Robot_Arm_UMV, 4),
                    part(ItemList.Electric_Pump_UMV, 4),
                    circuit(Materials.UMV, 8),
                    ore(OrePrefixes.plateDouble, OTHMaterials.Solaron, 8),
                    part(OTHItemList.SolarCrystalFlawless, 4),
                    part(ItemList.EnergisedTesseract, 4),
                    part(ItemList.SuperconductorComposite, 32),
                    ore(OrePrefixes.bolt, OTHMaterials.Solaron, 32),
                    part(ItemList.StableBaryonContainmentUnit, 4))
                .fluidInputs(
                    fluid("stablebaryonicmatter", 4_000),
                    fluid("protomatter", 8_000),
                    fluid("dimensionallytranscendentresidue", 16_000),
                    fluid("ic2uumatter", 16_000))
                .itemOutputs(part(OTHItemList.AntimatterBreeder, 1))
                .duration(180 * SECONDS)
                .eut(TierEU.UMV)
                .addTo(AssemblyLine));

        register(
            "06 奇点收束式拉格朗日湮灭核心",
            () -> GTValues.RA.stdBuilder()
                .metadata(RESEARCH_ITEM, part(OTHItemList.LagrangeStabilizer, 1))
                .metadata(SCANNING, new Scanning(300 * SECONDS, TierEU.UMV))
                .itemInputs(
                    part(ItemList.Hull_UMV, 1),
                    part(OTHItemList.LagrangeStabilizer, 3),
                    part(OTHItemList.GravitationalLensMatrix, 3),
                    external("GoodGenerator", "antimatterAnnihilationMatrix", 0, 3),
                    part(OTHItemList.SingularityContainmentCasing, 12),
                    part(ItemList.Field_Generator_UMV, 6),
                    part(ItemList.Emitter_UMV, 6),
                    part(ItemList.Sensor_UMV, 3),
                    circuit(Materials.UMV, 8),
                    ore(OrePrefixes.plateDouble, OTHMaterials.Solaron, 12),
                    part(OTHItemList.SolarCrystalFlawless, 6),
                    part(ItemList.EnergisedTesseract, 6),
                    part(ItemList.SuperconductorComposite, 48),
                    ore(OrePrefixes.screw, Materials.SpaceTime, 24),
                    external("miscutils", "MU-metaitem.01", 32110, 3),
                    part(ItemList.UMV_Coil, 6))
                .fluidInputs(
                    fluid("molten.spacetime", 4_608),
                    fluid("molten.cosmicneutronium", 4_608),
                    fluid("exciteddtec", 12_000),
                    fluid("molten.sixphasedcopper", 2_592))
                .itemOutputs(part(OTHItemList.LagrangeAnnihilator, 1))
                .duration(240 * SECONDS)
                .eut(TierEU.UMV)
                .addTo(AssemblyLine));

        register(
            "07 真空极化再生器",
            () -> GTValues.RA.stdBuilder()
                .metadata(RESEARCH_ITEM, part(OTHItemList.SolarCrystalWindow, 1))
                .metadata(SCANNING, new Scanning(240 * SECONDS, TierEU.UMV))
                .itemInputs(
                    part(ItemList.Hull_UMV, 1),
                    external("miscutils", "gtplusplus.blockcasings.6", 0, 6),
                    part(OTHItemList.PolarizationGrille, 12),
                    part(ItemList.CoherencePreservingPlasmaConduit, 3),
                    part(ItemList.Electric_Pump_UMV, 6),
                    part(ItemList.Electric_Motor_UMV, 6),
                    part(ItemList.Sensor_UMV, 3),
                    part(ItemList.Field_Generator_UMV, 3),
                    circuit(Materials.UMV, 6),
                    ore(OrePrefixes.plate, OTHMaterials.Solaron, 24),
                    part(OTHItemList.SolarCrystalFlawless, 3),
                    ore(OrePrefixes.rotor, Materials.Infinity, 6),
                    part(ItemList.SuperconductorComposite, 32),
                    ore(OrePrefixes.bolt, OTHMaterials.Solaron, 24),
                    ore(OrePrefixes.pipeNonuple, Materials.Infinity, 3),
                    part(ItemList.UIV_Coil, 6))
                .fluidInputs(
                    fluid("dimensionallyshiftedsuperfluid", 30_000),
                    fluid("liquidcrystalkevlar", 18_000),
                    fluid("molten.metastable oganesson", 3_456),
                    fluid("grade8purifiedwater", 24_000))
                .itemOutputs(part(OTHItemList.VacuumPolarizer, 1))
                .duration(180 * SECONDS)
                .eut(TierEU.UMV)
                .addTo(AssemblyLine));

    }

    private static void casings() {
        register(
            "08 日耀素磁轭外壳",
            () -> GTValues.RA.stdBuilder()
                .metadata(RESEARCH_ITEM, ore(OrePrefixes.plateDouble, OTHMaterials.Solaron, 1))
                .metadata(SCANNING, new Scanning(120 * SECONDS, TierEU.UIV))
                .itemInputs(
                    ore(OrePrefixes.frameGt, Materials.TengamAttuned, 1),
                    external("tectech", "gt.godforgecasing", 0, 1),
                    ore(OrePrefixes.plateDouble, OTHMaterials.Solaron, 6),
                    ore(OrePrefixes.stickLong, OTHMaterials.Solaron, 12),
                    ore(OrePrefixes.bolt, OTHMaterials.Solaron, 12),
                    ore(OrePrefixes.gearGtSmall, Materials.Hexanite, 4),
                    ore(OrePrefixes.screw, Materials.Hexanite, 12),
                    part(ItemList.Field_Generator_UIV, 1),
                    part(ItemList.Emitter_UIV, 2),
                    part(ItemList.EnergisedTesseract, 2),
                    part(ItemList.SuperconductorComposite, 16))
                .fluidInputs(
                    fluid("molten.mutatedlivingsolder", 1_440),
                    fluid("molten.cosmicneutronium", 1_152),
                    fluid("molten.infinity", 288),
                    fluid("molten.hypogen", 144))
                .itemOutputs(part(OTHItemList.SolaronFluxYoke, 1))
                .duration(5 * SECONDS)
                .eut(TierEU.UMV)
                .addTo(AssemblyLine));

        register(
            "09 日耀素导流管",
            () -> GTValues.RA.stdBuilder()
                .metadata(RESEARCH_ITEM, part(OTHItemList.SolaronFluxYoke, 1))
                .metadata(SCANNING, new Scanning(120 * SECONDS, TierEU.UMV))
                .itemInputs(
                    ore(OrePrefixes.frameGt, Materials.StellarAlloy, 1),
                    part(ItemList.Casing_Item_Pipe_Black_Plutonium, 4),
                    external("bartworks", "BW_ExtraGlass", 2, 1),
                    ore(OrePrefixes.plate, OTHMaterials.Solaron, 16),
                    external("miscutils", "itemFoilChromaticGlass", 0, 12),
                    ore(OrePrefixes.foil, Materials.SuperconductorUIVBase, 24),
                    part(ItemList.Electric_Pump_UMV, 4),
                    part(ItemList.Conveyor_Module_UMV, 4),
                    part(ItemList.CoherencePreservingPlasmaConduit, 4))
                .fluidInputs(
                    fluid("molten.hypogen", 288),
                    fluid("molten.creon", 576),
                    fluid("molten.mellion", 576),
                    fluid("molten.shirabon", 144))
                .itemOutputs(part(OTHItemList.SolaronFlowConduit, 1))
                .duration(100 * SECONDS)
                .eut(TierEU.UMV)
                .addTo(AssemblyLine));

        register(
            "10 日核相位分离器",
            () -> GTValues.RA.stdBuilder()
                .itemInputs(
                    part(OTHItemList.SolaronFluxYoke, 1),
                    part(ItemList.Electric_Motor_UMV, 4),
                    part(ItemList.Robot_Arm_UMV, 1),
                    part(ItemList.Sensor_UMV, 1),
                    part(OTHItemList.SolarCrystalFlawless, 1),
                    ore(OrePrefixes.circuit, Materials.UMV, 1),
                    ore(OrePrefixes.plate, OTHMaterials.Solaron, 6),
                    part(ItemList.MetaMaterial_Shielding2, 1),
                    part(ItemList.Field_Generator_UMV, 2))
                .fluidInputs(fluid("molten.shirabon", 144))
                .itemOutputs(part(OTHItemList.SolarPhaseSeparator, 1))
                .duration(50 * SECONDS)
                .eut(TierEU.UXV)
                .addTo(RecipeMaps.assemblerRecipes));

        register(
            "11 反物质增殖腔",
            () -> GTValues.RA.stdBuilder()
                .metadata(RESEARCH_ITEM, external("gregtech", "gt.blockmachines", 32029, 1))
                .metadata(SCANNING, new Scanning(180 * SECONDS, TierEU.UIV))
                .itemInputs(
                    external("gregtech", "gt.blockmachines", 32029, 1),
                    external("GoodGenerator", "protomatterActivationCoil", 0, 8),
                    external("GoodGenerator", "antimatterAnnihilationMatrix", 0, 1),
                    ore(OrePrefixes.bolt, OTHMaterials.Solaron, 8),
                    ore(OrePrefixes.plate, OTHMaterials.Solaron, 8),
                    part(ItemList.Robot_Arm_UMV, 1),
                    part(ItemList.Electric_Pump_UMV, 1),
                    ore(OrePrefixes.plateSuperdense, Materials.HellishMetal, 8),
                    ore(OrePrefixes.plateSuperdense, Materials.Kevlar, 8),
                    ore(OrePrefixes.plateSuperdense, Materials.StellarAlloy, 8))
                .fluidInputs(
                    fluid("ic2uumatter", 5_760),
                    fluid("molten.infinity", 576),
                    fluid("protomatter", 576),
                    fluid("molten.mutatedlivingsolder", 2_880))
                .itemOutputs(part(OTHItemList.AntimatterBreedingChamber, 4))
                .duration(10 * SECONDS)
                .eut(TierEU.UMV)
                .addTo(AssemblyLine));

        register(
            "12 相位共轭机械方块",
            () -> GTValues.RA.stdBuilder()
                .metadata(RESEARCH_ITEM, ore(OrePrefixes.stickLong, OTHMaterials.Solaron, 1))
                .metadata(SCANNING, new Scanning(90 * SECONDS, TierEU.UIV))
                .itemInputs(
                    external("GoodGenerator", "magneticFluxCasing", 0, 16),
                    ore(OrePrefixes.frameGt, Materials.TengamAttuned, 16),
                    ore(OrePrefixes.ring, Materials.TengamAttuned, 32),
                    ore(OrePrefixes.foil, Materials.TengamAttuned, 32),
                    ore(OrePrefixes.plate, OTHMaterials.Solaron, 32),
                    ore(OrePrefixes.stickLong, OTHMaterials.Solaron, 16),
                    ore(OrePrefixes.bolt, OTHMaterials.Solaron, 32),
                    ore(OrePrefixes.dust, OTHMaterials.SolarCoreCrystal, 16),
                    part(ItemList.Emitter_UIV, 2),
                    part(ItemList.Sensor_UIV, 2),
                    part(ItemList.SuperconductorComposite, 16),
                    ore(OrePrefixes.screw, Materials.TengamAttuned, 32),
                    part(ItemList.UIV_Coil, 2))
                .fluidInputs(
                    fluid("molten.superconductoruivbase", 2_880),
                    fluid("molten.tengampurified", 4_608),
                    fluid("molten.creon", 1_152),
                    fluid("molten.mellion", 1_152))
                .itemOutputs(part(OTHItemList.PhaseConjugateCasing, 4))
                .duration(20 * SECONDS)
                .eut(TierEU.UMV)
                .addTo(AssemblyLine));

        register(
            "13 日核凝晶导光板",
            () -> GTValues.RA.stdBuilder()
                .itemInputs(
                    external("gregtech", "gt.blockmachines", 15473, 4),
                    external("gregtech", "gt.blockmachines", 15470, 16),
                    external("dreamcraft", "RadoxPolymerLens", 0, 8),
                    part(ItemList.Circuit_Silicon_Wafer7, 4),
                    part(OTHItemList.SolarCrystal, 8),
                    part(OTHItemList.SolarCrystalFlawless, 4),
                    part(ItemList.Circuit_Parts_DiodeXSMD, 32),
                    part(ItemList.Emitter_UMV, 4),
                    part(ItemList.Sensor_UMV, 4))
                .fluidInputs(fluid("oth.blacksun.solaron", 2_304))
                .itemOutputs(part(OTHItemList.SolarCrystalLightGuide, 4))
                .duration(12 * SECONDS)
                .eut(TierEU.UMV)
                .addTo(RecipeMaps.assemblerRecipes));

        register(
            "14 奇点约束机械方块",
            () -> GTValues.RA.stdBuilder()
                .metadata(RESEARCH_ITEM, external("GoodGenerator", "gravityStabilizationCasing", 0, 1))
                .metadata(SCANNING, new Scanning(90 * SECONDS, TierEU.UIV))
                .itemInputs(
                    external("GoodGenerator", "gravityStabilizationCasing", 0, 16),
                    ore(OrePrefixes.frameGt, Materials.Infinity, 16),
                    ore(OrePrefixes.ring, Materials.Infinity, 32),
                    ore(OrePrefixes.foil, Materials.CosmicNeutronium, 32),
                    ore(OrePrefixes.plateDouble, OTHMaterials.Solaron, 16),
                    ore(OrePrefixes.bolt, OTHMaterials.Solaron, 32),
                    part(ItemList.SuperconductorComposite, 16),
                    part(ItemList.Field_Generator_UIV, 2),
                    part(ItemList.Emitter_UIV, 2),
                    ore(OrePrefixes.screw, Materials.Infinity, 32),
                    ore(OrePrefixes.plate, Materials.ProtoHalkonite, 8))
                .fluidInputs(
                    fluid("protohalkonitebase", 3_456),
                    fluid("molten.cosmicneutronium", 4_608),
                    fluid("molten.infinity", 2_304),
                    fluid("unformed hexanite", 1_152))
                .itemOutputs(part(OTHItemList.SingularityContainmentCasing, 4))
                .duration(20 * SECONDS)
                .eut(TierEU.UMV)
                .addTo(AssemblyLine));

    }

    private static void fieldComponents() {
        register(
            "15 引力透镜矩阵",
            () -> GTValues.RA.stdBuilder()
                .metadata(RESEARCH_ITEM, part(OTHItemList.SolarCrystalLightGuide, 1))
                .metadata(SCANNING, new Scanning(120 * SECONDS, TierEU.UMV))
                .itemInputs(
                    external("tectech", "tile.spatiallyTranscendentGravitationalLens", 0, 4),
                    part(OTHItemList.SolarCrystalLightGuide, 4),
                    ore(OrePrefixes.ring, Materials.TranscendentMetal, 8),
                    part(OTHItemList.SolarCrystalFlawless, 4),
                    external("miscutils", "itemFoilChromaticGlass", 0, 24),
                    ore(OrePrefixes.foil, Materials.TranscendentMetal, 16),
                    part(ItemList.Sensor_UMV, 2),
                    part(ItemList.Emitter_UMV, 2),
                    part(ItemList.Field_Generator_UMV, 1),
                    circuit(Materials.UMV, 1),
                    ore(OrePrefixes.screw, Materials.TranscendentMetal, 16),
                    external("dreamcraft", "RadoxPolymerLens", 0, 8))
                .fluidInputs(
                    fluid("grade8purifiedwater", 8_000),
                    fluid("molten.radoxpoly", 1_440),
                    fluid("molten.chromaticglass", 2_304),
                    fluid("molten.transcendentmetal", 2_304))
                .itemOutputs(part(OTHItemList.GravitationalLensMatrix, 4))
                .duration(40 * SECONDS)
                .eut(TierEU.UMV)
                .addTo(AssemblyLine));

        register(
            "16 拉格朗日稳定器",
            () -> GTValues.RA.stdBuilder()
                .metadata(RESEARCH_ITEM, part(OTHItemList.SingularityContainmentCasing, 1))
                .metadata(SCANNING, new Scanning(150 * SECONDS, TierEU.UMV))
                .itemInputs(
                    external("GoodGenerator", "gravityStabilizationCasing", 0, 2),
                    part(OTHItemList.SingularityContainmentCasing, 2),
                    part(ItemList.Electromagnet_Tengam, 2),
                    ore(OrePrefixes.ring, Materials.SpaceTime, 4),
                    part(ItemList.Field_Generator_UMV, 2),
                    part(ItemList.Sensor_UIV, 4),
                    part(ItemList.Emitter_UIV, 4),
                    circuit(Materials.UIV, 4),
                    ore(OrePrefixes.stickLong, OTHMaterials.Solaron, 8),
                    ore(OrePrefixes.bolt, OTHMaterials.Solaron, 16),
                    part(ItemList.EnergisedTesseract, 2),
                    part(ItemList.UMV_Coil, 2))
                .fluidInputs(
                    fluid("molten.sixphasedcopper", 1_728),
                    fluid("molten.spacetime", 576),
                    fluid("molten.tengampurified", 1_152),
                    fluid("plasma.creon", 5_000))
                .itemOutputs(part(OTHItemList.LagrangeStabilizer, 2))
                .duration(40 * SECONDS)
                .eut(TierEU.UMV)
                .addTo(AssemblyLine));

        register(
            "17 极化冷凝格栅",
            () -> GTValues.RA.stdBuilder()
                .metadata(RESEARCH_ITEM, part(ItemList.InfinityCooledCasing, 1))
                .metadata(SCANNING, new Scanning(90 * SECONDS, TierEU.UMV))
                .itemInputs(
                    part(ItemList.InfinityCooledCasing, 4),
                    part(ItemList.Radiator_Fluid_Solidifier, 8),
                    ore(OrePrefixes.plateSuperdense, Materials.CallistoIce, 8),
                    ore(OrePrefixes.pipeTiny, Materials.Infinity, 16),
                    part(ItemList.Electromagnet_Tengam, 2),
                    part(ItemList.Field_Generator_UMV, 2),
                    ore(OrePrefixes.foil, Materials.SuperconductorUIVBase, 32),
                    ore(OrePrefixes.foil, Materials.Infinity, 32),
                    ore(OrePrefixes.plate, OTHMaterials.Solaron, 8),
                    ore(OrePrefixes.bolt, OTHMaterials.Solaron, 16),
                    part(ItemList.Electric_Pump_UMV, 2),
                    part(ItemList.FluidRegulator_UIV, 2),
                    ore(OrePrefixes.ring, Materials.StellarAlloy, 4))
                .fluidInputs(
                    fluid("supercoolant", 8_000),
                    fluid("liquid helium", 4_000),
                    fluid("dimensionallyshiftedsuperfluid", 7_500),
                    fluid("molten.transcendentmetal", 576))
                .itemOutputs(part(OTHItemList.PolarizationGrille, 4))
                .duration(15 * SECONDS)
                .eut(TierEU.UMV)
                .addTo(AssemblyLine));

        register(
            "18 极化核心 UMV",
            () -> GTValues.RA.stdBuilder()
                .metadata(RESEARCH_ITEM, part(OTHItemList.PhaseConjugateCasing, 1))
                .metadata(SCANNING, new Scanning(180 * SECONDS, TierEU.UMV))
                .itemInputs(
                    part(ItemList.Hull_UMV, 1),
                    part(OTHItemList.PhaseConjugateCasing, 4),
                    part(OTHItemList.PolarizationGrille, 6),
                    part(ItemList.Field_Generator_UMV, 4),
                    part(ItemList.Sensor_UMV, 4),
                    part(ItemList.Emitter_UMV, 4),
                    part(ItemList.Electric_Pump_UMV, 4),
                    circuit(Materials.UMV, 4),
                    part(OTHItemList.SolarCrystalFlawless, 4),
                    ore(OrePrefixes.plateDouble, OTHMaterials.Solaron, 8),
                    part(ItemList.EnergisedTesseract, 4),
                    part(ItemList.SuperconductorComposite, 32),
                    ore(OrePrefixes.bolt, OTHMaterials.Solaron, 16),
                    part(ItemList.StableBosonContainmentUnit, 4),
                    external("bartworks", "gt.bwMetaGeneratedfoil", 10111, 32))
                .fluidInputs(
                    fluid("molten.metastable oganesson", 2_304),
                    fluid("stablebaryonicmatter", 8_000),
                    fluid("plasma.creon", 10_000),
                    fluid("molten.spacetime", 1_152))
                .itemOutputs(part(OTHItemList.PolarizationCoreUMV, 1))
                .duration(120 * SECONDS)
                .eut(TierEU.UMV)
                .addTo(AssemblyLine));

        register(
            "19 极化核心 UXV",
            () -> GTValues.RA.stdBuilder()
                .metadata(RESEARCH_ITEM, part(OTHItemList.PolarizationGrille, 1))
                .metadata(SCANNING, new Scanning(240 * SECONDS, TierEU.UXV))
                .itemInputs(
                    part(OTHItemList.PolarizationCoreUMV, 1),
                    part(OTHItemList.PolarizationGrille, 12),
                    part(ItemList.Field_Generator_UXV, 2),
                    part(ItemList.Sensor_UXV, 4),
                    part(ItemList.Emitter_UXV, 4),
                    part(ItemList.Electric_Pump_UXV, 4),
                    circuit(Materials.UXV, 4),
                    part(OTHItemList.SolarCrystalExquisite, 2),
                    ore(OrePrefixes.plateDouble, OTHMaterials.Solaron, 16),
                    part(ItemList.EnergisedTesseract, 8),
                    part(ItemList.SuperconductorComposite, 64),
                    ore(OrePrefixes.screw, Materials.SpaceTime, 32),
                    part(ItemList.Relativistic_Heat_Capacitor, 3),
                    part(ItemList.Thermal_Superconductor, 6))
                .fluidInputs(
                    fluid("phononmedium", 3_000),
                    fluid("oth.blacksun.polar", 32_000),
                    fluid("molten.spacetime", 4_608),
                    fluid("molten.shirabon", 1_152))
                .itemOutputs(part(OTHItemList.PolarizationCoreUXV, 1))
                .duration(240 * SECONDS)
                .eut(TierEU.UXV)
                .addTo(AssemblyLine));

        register(
            "20 日核凝晶观察窗",
            () -> GTValues.RA.stdBuilder()
                .itemInputs(external("bartworks", "BW_TieredGlass", 8, 4), part(OTHItemList.SolarCrystal, 4))
                .fluidInputs(fluid("oth.blacksun.solaron", 1_152))
                .itemOutputs(part(OTHItemList.SolarCrystalWindow, 4))
                .duration(10 * SECONDS)
                .eut(TierEU.UMV)
                .addTo(RecipeMaps.assemblerRecipes));

        register(
            "21 相位共轭核心",
            () -> GTValues.RA.stdBuilder()
                .metadata(RESEARCH_ITEM, part(OTHItemList.AntimatterBreedingChamber, 1))
                .metadata(SCANNING, new Scanning(240 * SECONDS, TierEU.UXV))
                .itemInputs(
                    part(OTHItemList.PhaseConjugateCasing, 16),
                    external("GoodGenerator", "protomatterActivationCoil", 0, 16),
                    external("GoodGenerator", "antimatterAnnihilationMatrix", 0, 4),
                    part(ItemList.Field_Generator_UXV, 4),
                    part(ItemList.Sensor_UXV, 4),
                    part(ItemList.Emitter_UXV, 4),
                    part(ItemList.Robot_Arm_UXV, 4),
                    circuit(Materials.UXV, 4),
                    part(OTHItemList.SolarCrystalExquisite, 4),
                    ore(OrePrefixes.plateDouble, OTHMaterials.Solaron, 16),
                    part(ItemList.EnergisedTesseract, 8),
                    part(ItemList.SuperconductorComposite, 64),
                    ore(OrePrefixes.bolt, OTHMaterials.Solaron, 32),
                    part(ItemList.StableLeptonContainmentUnit, 4),
                    part(ItemList.StableBaryonContainmentUnit, 4))
                .fluidInputs(
                    fluid("antimatter", 1_024),
                    fluid("protomatter", 32_000),
                    fluid("molten.superconductorumvbase", 4_608),
                    fluid("molten.shirabon", 1_152))
                .itemOutputs(part(OTHItemList.PhaseConjugateCore, 1))
                .duration(240 * SECONDS)
                .eut(TierEU.UXV)
                .addTo(AssemblyLine));

    }

    private static void annihilatorUpgrades() {
        register(
            "X1 拉格朗日锁相器",
            () -> GTValues.RA.stdBuilder()
                .metadata(RESEARCH_ITEM, part(OTHItemList.GravitationalLensMatrix, 1))
                .metadata(SCANNING, new Scanning(240 * SECONDS, TierEU.UXV))
                .itemInputs(
                    part(OTHItemList.LagrangeStabilizer, 1),
                    part(OTHItemList.SolarCrystalLightGuide, 2),
                    part(ItemList.Field_Generator_UXV, 2),
                    part(ItemList.Sensor_UXV, 2),
                    part(ItemList.Emitter_UXV, 2),
                    circuit(Materials.UXV, 2),
                    part(OTHItemList.SolarCrystalFlawless, 4),
                    ore(OrePrefixes.stickLong, OTHMaterials.Solaron, 8),
                    ore(OrePrefixes.ring, Materials.SpaceTime, 8),
                    part(ItemList.EnergisedTesseract, 4),
                    ore(OrePrefixes.screw, Materials.SpaceTime, 16),
                    part(ItemList.UMV_Coil, 2))
                .fluidInputs(
                    fluid("spatialfluid", 1_440),
                    fluid("temporalfluid", 1_440),
                    fluid("molten.sixphasedcopper", 1_728),
                    fluid("molten.superconductorumvbase", 4_608))
                .itemOutputs(part(OTHItemList.LagrangePhaseLocker, 1))
                .duration(120 * SECONDS)
                .eut(TierEU.UXV)
                .addTo(AssemblyLine));

        register(
            "X2 视界汇流阀",
            () -> GTValues.RA.stdBuilder()
                .metadata(RESEARCH_ITEM, part(OTHItemList.LagrangePhaseLocker, 1))
                .metadata(SCANNING, new Scanning(360 * SECONDS, TierEU.UXV))
                .itemInputs(
                    part(ItemList.CoherencePreservingPlasmaConduit, 1),
                    part(OTHItemList.GravitationalLensMatrix, 1),
                    part(ItemList.Electric_Pump_UXV, 4),
                    part(ItemList.Field_Generator_UXV, 2),
                    part(ItemList.Sensor_UXV, 2),
                    part(ItemList.Emitter_UXV, 2),
                    circuit(Materials.MAX, 2),
                    ore(OrePrefixes.plate, Materials.MHDCSM, 8),
                    part(OTHItemList.SolarCrystalExquisite, 2),
                    ore(OrePrefixes.plateDouble, OTHMaterials.Solaron, 12),
                    ore(OrePrefixes.ring, Materials.SpaceTime, 8),
                    ore(OrePrefixes.screw, Materials.SpaceTime, 24),
                    part(ItemList.StableBosonContainmentUnit, 2))
                .fluidInputs(
                    fluid("quarkgluonplasma", 4_000),
                    fluid("oth.blacksun.polar", 64_000),
                    fluid("molten.magmatter", 1_152),
                    fluid("molten.eternity", 1_152))
                .itemOutputs(part(OTHItemList.EventHorizonConfluenceValve, 1))
                .duration(240 * SECONDS)
                .eut(TierEU.RECIPE_MAX)
                .addTo(AssemblyLine));
    }

    private static void condensate(String grade, OTHItemList crystal, int count) {
        // Keep grades separate. RecipeStacks.exact caps the normal grade's 256 crystals at 64.
        register(
            "31 日核简并凝聚液 · " + grade,
            () -> GTValues.RA.stdBuilder()
                .itemInputsUnsafe(checked(crystal.get(count)), ore(OrePrefixes.dust, Materials.SpaceTime, 4))
                .fluidInputs(
                    fluid("molten.cosmicneutronium", 576),
                    fluid("molten.transcendentmetal", 288),
                    fluid("quarkgluonplasma", 1_000),
                    fluid("oth.blacksun.degenerate", 1_000))
                .fluidOutputs(fluid("oth.blacksun.condensate", 1_000))
                .duration(5 * SECONDS)
                .eut(TierEU.RECIPE_UMV)
                .addTo(RecipeMaps.mixerNonCellRecipes));
    }

    // Resolve each recipe separately: a missing component must never turn into a cheaper recipe.
    private static void register(String label, Supplier<Collection<GTRecipe>> registration) {
        try {
            if (registration.get()
                .isEmpty()) {
                OTHTechnology.LOG.error("GT rejected Black Sun recipe {}", label);
            }
        } catch (RuntimeException ex) {
            OTHTechnology.LOG.error("Failed to register Black Sun recipe " + label, ex);
        }
    }

    private static ItemStack checked(ItemStack stack) {
        if (!GTUtility.isStackValid(stack) || stack.stackSize <= 0) {
            throw new IllegalStateException("Missing Black Sun recipe component");
        }
        return stack;
    }

    private static ItemStack part(ItemList item, int amount) {
        return checked(RecipeStacks.exact(amount, item));
    }

    private static ItemStack part(OTHItemList item, int amount) {
        return checked(RecipeStacks.exact(amount, item));
    }

    private static ItemStack external(String mod, String name, int meta, int amount) {
        Item item = GameRegistry.findItem(mod, name);
        if (item == null) throw new IllegalStateException("Missing item " + mod + ":" + name);
        return new ItemStack(item, amount, meta);
    }

    private static ItemStack ore(OrePrefixes prefix, Materials material, int amount) {
        ItemStack stack = GTOreDictUnificator.get(prefix, material, amount);
        if (!GTUtility.isStackValid(stack)) throw new IllegalStateException("Missing " + prefix.get(material));
        return stack;
    }

    // Assembly line alternatives accept any circuit of the specified tier.
    private static Object[] circuit(Materials tier, int amount) {
        Object key = OrePrefixes.circuit.get(tier);
        if (GTOreDictUnificator.getOres(key)
            .isEmpty()) throw new IllegalStateException("Missing " + key);
        return new Object[] { key, amount };
    }

    private static FluidStack fluid(String name, int litres) {
        FluidStack stack = FluidRegistry.getFluidStack(name, litres);
        if (stack == null) throw new IllegalStateException("Missing fluid " + name);
        return stack;
    }
}
