package com.newmaa.othtech.recipe;

import static com.newmaa.othtech.common.OTHItemList.*;
import static com.newmaa.othtech.common.recipemap.Recipemaps.HYPEROLOGY_REACTOR;
import static com.newmaa.othtech.common.recipemap.Recipemaps.LARGE_HYPEROLOGY_REACTOR;
import static com.newmaa.othtech.utils.Utils.setStackSize;
import static gregtech.api.enums.OrePrefixes.circuit;
import static gregtech.api.enums.OrePrefixes.gem;
import static gregtech.api.enums.OrePrefixes.ingot;
import static gregtech.api.enums.OrePrefixes.wrapCircuit;
import static gregtech.api.enums.TierEU.RECIPE_EV;
import static gregtech.api.enums.TierEU.RECIPE_HV;
import static gregtech.api.enums.TierEU.RECIPE_IV;
import static gregtech.api.enums.TierEU.RECIPE_LuV;
import static gregtech.api.enums.TierEU.RECIPE_MV;
import static gregtech.api.enums.TierEU.RECIPE_UHV;
import static gregtech.api.enums.TierEU.RECIPE_ZPM;
import static gregtech.api.util.GTRecipeBuilder.SECONDS;

import java.util.Arrays;
import java.util.List;

import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraftforge.fluids.FluidStack;

import com.newmaa.othtech.common.OTHItemList;
import com.newmaa.othtech.common.machine.single.HyperologyTier;
import com.newmaa.othtech.common.materials.BWMaterials;
import com.newmaa.othtech.common.materials.OTHMaterials;
import com.newmaa.othtech.common.recipemap.Recipemaps;

import bartworks.system.material.WerkstoffLoader;
import gregtech.api.enums.CondensateType;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.NaniteTier;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.TierEU;
import gregtech.api.interfaces.IRecipeMap;
import gregtech.api.metatileentity.implementations.MTEBasicMachineWithRecipe.X;
import gregtech.api.objects.ItemData;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTRecipeBuilder;
import gregtech.api.util.GTRecipeConstants;
import gregtech.api.util.GTUtility;
import gtPlusPlus.core.fluids.GTPPFluids;
import gtPlusPlus.core.material.MaterialMisc;
import gtPlusPlus.core.material.MaterialsAlloy;
import gtnhlanth.common.register.LanthItemList;
import tectech.recipe.TTRecipeAdder;
import tectech.recipe.TecTechRecipeMaps;

public final class RecipesHyperology implements IRecipePool {

    // Only the small reactor displays ignition fuel in its recipe. The large one uses dedicated buses.
    private static final IRecipeMap SMALL_REACTOR = builder -> {
        GTRecipeBuilder small = builder.copy();
        ItemStack[] reagents = small.getItemInputsBasic();
        ItemStack[] inputs = new ItemStack[2 + reagents.length];
        inputs[0] = Materials.Sulfur.getDust(1);
        inputs[1] = Materials.Boron.getDust(1);
        System.arraycopy(reagents, 0, inputs, 2, reagents.length);
        return small.itemInputs(inputs)
            .addTo(HYPEROLOGY_REACTOR);
    };

    private static final IRecipeMap BOTH_REACTORS = builder -> builder.addTo(SMALL_REACTOR, LARGE_HYPEROLOGY_REACTOR);

    @Override
    public void loadRecipes() {
        registerPolymethaneProcessing();
        registerReactors();
        registerMaterialsRecipes();
        registerAntimonyDiamondRecipes();
        registerAntimonyAllotropes();
        registerCasingsRecipes();
        registerFieldGeneratorRecipes();
        RecipesHyperologyStar.register();
        registerStarControllers();
        for (HyperologyTier tier : HyperologyTier.values()) {
            Materials cable = switch (tier) {
                case MV -> Materials.Copper;
                case HV -> Materials.Gold;
                case EV -> Materials.Aluminium;
                case IV -> Materials.Tungsten;
                case LuV -> Materials.VanadiumGallium;
                case ZPM -> Materials.YttriumBariumCuprate;
            };
            GTModHandler.addMachineCraftingRecipe(
                tier.item.get(1),
                new Object[] { "CPC", "SHS", "MWM", 'C', X.CIRCUIT, 'P', X.PUMP, 'S',
                    OrePrefixes.dust.get(Materials.Antimony), 'H', X.HULL, 'M', X.MOTOR, 'W',
                    OrePrefixes.cableGt01.get(cable) },
                tier.voltageTier);
        }

        GTRecipeBuilder.builder()
            .itemInputs(
                OTHItemList.HyperologyIV.get(1),
                ItemList.Robot_Arm_IV.get(4),
                BWMaterials.AntimonousAntimonide.get(OrePrefixes.dust, 4),
                new Object[] { OrePrefixes.circuit.get(Materials.IV), 16 })
            .fluidInputs(Materials.Ozone.getGas(16000))
            .itemOutputs(OTHItemList.LargeHyperologyReactor.get(1))
            .duration(51 * GTRecipeBuilder.SECONDS)
            .eut(RECIPE_IV)
            .addTo(RecipeMaps.assemblerRecipes);
    }

    // ===================== Star controllers =====================
    private static void registerStarControllers() {
        researchLines();
        condensateAssembly();
        isaForgeControllers();
    }

    private static void researchLines() {
        research(
            ProbabilityInterferenceHatch,
            AntimonyFieldReceiverHatch,
            TierEU.RECIPE_UHV,
            1024,
            240,
            4,
            8,
            new ItemStack[] { ItemList.Casing_MAX.get(1), AntimonyFieldTransmitterHatch.get(1),
                AntimonyFieldReceiverHatch.get(1), RodinCoilUHV.get(4), HyperologyParticlePipe.get(8),
                AntimonyFieldCollimator.get(4), IndustrialFieldConcentrator.get(2), ItemList.Field_Generator_UHV.get(2),
                ItemList.Sensor_UHV.get(4), ItemList.Emitter_UHV.get(4), ItemList.UHV_Coil.get(4),
                ItemList.QuantumStar.get(2), BWMaterials.AntimonyDiamond.get(gem, 16), ItemList.Tool_DataOrb.get(2) },
            BWMaterials.NiobiumTitaniumMagnesiumAlloy.getMolten(9_216),
            Materials.SuperCoolant.getFluid(32_000));
        // GT's neutronium UHV casing is Casing_MAX. Four positions per island share one control channel.
        research(
            HyperologyGodMachine,
            DivineAntimonyCrownCasing,
            TierEU.RECIPE_UHV,
            4096,
            1200,
            48,
            64,
            new ItemStack[] { ItemList.Casing_MAX.get(1), DivineAntimonyCrownCasing.get(64),
                BWMaterials.CrownAntimony.get(gem, 51), RodinCoilUHV.get(64), AntimonyFieldReceiverHatch.get(8),
                HyperologyParticlePipe.get(64), ItemList.Sensor_UHV.get(32), ItemList.Emitter_UHV.get(32),
                ItemList.Field_Generator_UHV.get(16), ItemList.ScannerUHV.get(8), ItemList.Tool_DataOrb.get(8),
                ItemList.Circuit_Chip_Ram.get(64), ItemList.QuantumStar.get(32),
                GTOreDictUnificator.get(OrePrefixes.wireGt04, Materials.SuperconductorUHV, 64) },
            BWMaterials.ElectricGold.getMolten(36_864),
            Materials.Neutronium.getMolten(73_728));

        // Separate the input, then rebuild it on a parallel bank of matter fabricators and replicators.
        research(
            AtomicSplitter,
            HyperologyElectronGenerator,
            TierEU.RECIPE_UHV,
            2048,
            600,
            16,
            32,
            new ItemStack[] { ItemList.Casing_MAX.get(1), HyperologyElectronGenerator.get(32),
                AntimonyFieldCollimator.get(32), RodinCoilUHV.get(32), HyperologyParticlePipe.get(32),
                ItemList.CentrifugeUHV.get(16), ItemList.ElectromagneticSeparatorUHV.get(16),
                ItemList.Electric_Motor_UHV.get(32), ItemList.Electric_Piston_UHV.get(16), ItemList.Emitter_UHV.get(16),
                ItemList.UHV_Coil.get(32), BWMaterials.AntimonyDiamond.get(gem, 64),
                ItemList.Field_Generator_UHV.get(8), ItemList.Sensor_UHV.get(16) },
            BWMaterials.NiobiumTitaniumMagnesiumAlloy.getMolten(36_864),
            Materials.SuperCoolant.getFluid(128_000));
        research(
            AtomicConstructor,
            IndustrialFieldConcentrator,
            TierEU.RECIPE_UHV,
            2048,
            600,
            24,
            48,
            new ItemStack[] { ItemList.Casing_MAX.get(1), IndustrialFieldConcentrator.get(32),
                HyperologyExcitationCasing.get(32), RodinCoilUHV.get(32), HyperologyParticlePipe.get(32),
                ItemList.MassFabricatorUHV.get(16), ItemList.ReplicatorUHV.get(16), ItemList.Robot_Arm_UHV.get(32),
                ItemList.Sensor_UHV.get(16), ItemList.Conveyor_Module_UHV.get(16), ItemList.Electric_Pump_UHV.get(16),
                BWMaterials.ElectricGold.get(ingot, 64), ItemList.Field_Generator_UHV.get(8),
                ItemList.Emitter_UHV.get(16) },
            BWMaterials.GadoliniumBerylliumAlloy.getMolten(36_864),
            OTHMaterials.Polymethane.getMolten(73_728));

        // Eight beam lanes, each with its own output hatch and two stabilization stages.
        research(
            BeamlineBackflow,
            HyperologyParticlePipe,
            TierEU.RECIPE_UHV,
            2048,
            900,
            32,
            64,
            new ItemStack[] { ItemList.Casing_MAX.get(1), HyperologyParticlePipe.get(64),
                AntimonyFieldCollimator.get(32), RodinCoilUHV.get(32), HyperologyElectronGenerator.get(16),
                GTUtility.copyAmount(8, LanthItemList.LUV_BEAMLINE_OUTPUT_HATCH),
                GTUtility.copyAmount(64, LanthItemList.BEAMLINE_PIPE), ItemList.BeamStabilizer.get(16),
                ItemList.BeamMirror.get(32), ItemList.Emitter_UHV.get(32), ItemList.Sensor_UHV.get(16),
                ItemList.PolarizerUHV.get(16), ItemList.UHV_Coil.get(64), ItemList.Field_Generator_UHV.get(8) },
            BWMaterials.PlutoniumAntimonyAlloy.getMolten(36_864),
            Materials.SuperCoolant.getFluid(256_000));

        // Three reactor banks, four containment pairs per bank. Tower 7 can supply the beam crafter.
        research(
            FinalHyperologyReactor,
            LargeHyperologyReactor,
            TierEU.RECIPE_UIV,
            8192,
            1800,
            48,
            64,
            new ItemStack[] { ItemList.Casing_UIV.get(1), LargeHyperologyReactor.get(24), CriticalRestraint.get(48),
                RodinCoilUIV.get(48), IndustrialFieldConcentrator.get(24), HyperologyExcitationCasing.get(48),
                ItemList.StableBaryonContainmentUnit.get(12), ItemList.StableLeptonContainmentUnit.get(12),
                ItemList.Electric_Pump_UIV.get(16), ItemList.Circuit_Chip_APIC.get(48),
                BWMaterials.AntimonyDiamond.get(gem, 48), ItemList.Field_Generator_UIV.get(12),
                ItemList.Sensor_UIV.get(24), ItemList.Emitter_UIV.get(24) },
            OTHMaterials.HCl100000.getFluid(48_000),
            BWMaterials.ElectricGold.getMolten(110_592));

        // Four extra-large generators per pole. Each already incorporates eight large reactors.
        research(
            SupercriticalFieldEmitter,
            ExtraLargeAntimonyFieldGenerator,
            TierEU.RECIPE_UIV,
            8192,
            1800,
            32,
            64,
            new ItemStack[] { ItemList.Casing_UIV.get(1), ExtraLargeAntimonyFieldGenerator.get(8),
                CriticalRestraint.get(64), RodinCoilUIV.get(64), AntimonyFieldTransmitterHatch.get(16),
                AntimonyFieldReceiverHatch.get(16), AntimonyFieldCollimator.get(64),
                ItemList.Field_Generator_UIV.get(16), ItemList.UIV_Coil.get(64), ItemList.Circuit_Chip_APIC.get(64),
                ItemList.Gravistar.get(32), ItemList.Emitter_UIV.get(32), ItemList.Sensor_UIV.get(16),
                GTOreDictUnificator.get(OrePrefixes.wireGt04, Materials.SuperconductorUIV, 64) },
            Materials.DimensionallyShiftedSuperfluid.getFluid(128_000),
            Materials.Boron.getMolten(294_912));
    }

    private static void research(OTHItemList target, OTHItemList sample, long eut, int rate, int seconds,
        int nextCircuits, int sameCircuits, ItemStack[] parts, FluidStack first, FluidStack second) {
        boolean uiv = eut == TierEU.RECIPE_UIV;
        // The last two buses accept any matching circuit, one tier ahead and at assembly tier.
        Object[] inputs = Arrays.copyOf(parts, parts.length + 2, Object[].class);
        inputs[parts.length] = new Object[] { circuit.get(uiv ? Materials.UMV : Materials.UEV), nextCircuits };
        inputs[parts.length + 1] = new Object[] { circuit.get(uiv ? Materials.UIV : Materials.UHV), sameCircuits };
        FluidStack[] fluids = { BWMaterials.ExcitedAntimony.getFluidOrGas(uiv ? 256_000 : 64_000),
            uiv ? MaterialMisc.MUTATED_LIVING_SOLDER.getFluidStack(73_728)
                : MaterialsAlloy.INDALLOY_140.getFluidStack(36_864),
            first, second };
        validate(target, parts, fluids);
        int voltage = Math.toIntExact(eut);
        if (!TTRecipeAdder.addResearchableAssemblylineRecipeLong(
            sample.get(1),
            2L * seconds * rate,
            rate,
            voltage,
            uiv ? 16 : target == HyperologyGodMachine ? 8 : 4,
            inputs,
            fluids,
            target.get(1),
            seconds * SECONDS,
            voltage)) throw new IllegalStateException("Rejected research station recipe for " + target);
    }

    private static void condensateAssembly() {
        // Circuit wraps hold 16 circuits each and consume one nanite step per stack.
        // Both detector arms can be built with proton and neutron beams before the first collision.
        bec(
            ParticleCollider,
            TierEU.RECIPE_UMV,
            7200,
            new ItemStack[] { ItemList.Casing_UMV.get(1), CriticalRestraint.get(64), RodinCoilUIV.get(64),
                HyperologyParticlePipe.get(64), GTUtility.copyAmount(2, LanthItemList.LUV_BEAMLINE_INPUT_HATCH),
                GTUtility.copyAmount(2, LanthItemList.LUV_BEAMLINE_OUTPUT_HATCH), ItemList.UMV_Coil.get(64),
                ItemList.Sensor_UMV.get(32), ItemList.Emitter_UMV.get(32), ItemList.MetaMaterial_Shielding1.get(64),
                ItemList.MetaMaterial_Waveguide1.get(32), ItemList.MetaMaterial_SensorArray1.get(16),
                ItemList.StableBaryonContainmentUnit.get(32), ItemList.Field_Generator_UMV.get(32),
                GTOreDictUnificator.get(wrapCircuit, Materials.UXV, 8),
                GTOreDictUnificator.get(wrapCircuit, Materials.UMV, 16) },
            new NaniteTier[] { NaniteTier.Transcendent, NaniteTier.Gold, NaniteTier.Transcendent, NaniteTier.Gold,
                NaniteTier.Silver, NaniteTier.Silver, NaniteTier.SixPhasedCopper, NaniteTier.Transcendent,
                NaniteTier.Transcendent, NaniteTier.Gold, NaniteTier.Gold, NaniteTier.SixPhasedCopper,
                NaniteTier.Transcendent, NaniteTier.SixPhasedCopper, NaniteTier.SixPhasedCopper,
                NaniteTier.Transcendent },
            CondensateType.TranscendentMetal.getEntangled(147_456),
            CondensateType.Hypogen.getEntangled(73_728),
            CondensateType.Infinity.getEntangled(147_456),
            CondensateType.DimensionallyShiftedSuperfluid.getEntangled(256_000));
    }

    private static void isaForgeControllers() {
        // Entangled condensates cannot leave the BEC network. Feed their source fluids to the forge directly.
        // Four banks of pumps and presses. The precursor comes from tower 3, before log0 is available.
        forgeLogController(
            LogPolymerization,
            new ItemStack[] { ItemList.Casing_UXV.get(1), RodinCoilUXV.get(64), CriticalRestraint.get(64),
                HyperologyExcitationCasing.get(64), LogPrecursor.get(64), BWMaterials.ElectricGold.get(ingot, 64),
                ItemList.Electric_Pump_UXV.get(64), ItemList.Electric_Piston_UXV.get(64),
                ItemList.Robot_Arm_UXV.get(32), ItemList.MetaMaterial_EnergyConduit3.get(32),
                ItemList.MetaMaterial_Shielding3.get(32), ItemList.MetaMaterial_FieldManipulator4.get(16),
                LagrangeStabilizer.get(16), ItemList.Field_Generator_UXV.get(16),
                GTOreDictUnificator.get(wrapCircuit, Materials.MAX, 8),
                GTOreDictUnificator.get(wrapCircuit, Materials.UXV, 24) },
            Materials.QuarkGluonPlasma.getFluid(128_000),
            Materials.MHDCSM.getMolten(294_912),
            Materials.Universium.getMolten(147_456),
            Materials.BoundlessCosmicSolder.getFluid(256_000));

        // Black Sun optics focus the signal onto the sensor arrays.
        forgeLogController(
            LogObservation,
            new ItemStack[] { ItemList.Casing_UXV.get(1), ObservationCasing.get(64), RodinCoilUXV.get(64),
                AntimonyFieldCollimator.get(64), ItemList.Gravitational_Lens.get(16), ItemList.Sensor_UXV.get(64),
                ItemList.Emitter_UXV.get(32), ItemList.MetaMaterial_SensorArray4.get(32),
                ItemList.MetaMaterial_Waveguide3.get(32), ItemList.MetaMaterial_WaveFocus4.get(16),
                ItemList.EnergisedTesseract.get(32), SolarCrystalLightGuide.get(64), GravitationalLensMatrix.get(32),
                ItemList.Field_Generator_UXV.get(16), GTOreDictUnificator.get(wrapCircuit, Materials.MAX, 12),
                GTOreDictUnificator.get(wrapCircuit, Materials.UXV, 16) },
            Materials.SpaceTime.getMolten(294_912),
            Materials.Time.getMolten(147_456),
            Materials.Space.getMolten(147_456),
            Materials.Eternity.getMolten(73_728));
    }

    private static void forgeLogController(OTHItemList target, ItemStack[] inputs, FluidStack... fluids) {
        validate(target, inputs, fluids);
        if (GTValues.RA.stdBuilder()
            .itemInputsUnsafe(inputs)
            .fluidInputs(fluids)
            .itemOutputs(target.get(1))
            .duration(4 * GTRecipeBuilder.HOURS)
            .eut(TierEU.RECIPE_UXV)
            .addTo(Recipemaps.MegaIsaForge)
            .isEmpty()) throw new IllegalStateException("Rejected Mega ISA Forge recipe for " + target);
    }

    private static void bec(OTHItemList target, long eut, int seconds, ItemStack[] inputs, NaniteTier[] tiers,
        FluidStack... condensates) {
        validate(target, inputs, condensates);
        if (tiers.length != inputs.length) throw new IllegalArgumentException("Invalid nanite steps for " + target);
        if (GTValues.RA.stdBuilder()
            .itemInputsUnsafe(inputs)
            .fluidInputs(condensates)
            .itemOutputs(target.get(1))
            .metadata(GTRecipeConstants.NANITE_TIERS, tiers)
            .duration(seconds * SECONDS)
            .eut(eut)
            .addTo(TecTechRecipeMaps.condensateAssemblingRecipes)
            .isEmpty()) throw new IllegalStateException("Rejected BEC recipe for " + target);
    }

    private static void validate(OTHItemList target, ItemStack[] parts, FluidStack[] fluids) {
        for (int i = 0; i < parts.length; i++) {
            if (GTUtility.isStackInvalid(parts[i]) || parts[i].stackSize <= 0)
                throw new IllegalStateException("Missing item " + i + " for " + target);
        }
        for (int i = 0; i < fluids.length; i++) {
            if (fluids[i] == null || fluids[i].getFluid() == null || fluids[i].amount <= 0)
                throw new IllegalStateException("Missing fluid " + i + " for " + target);
        }
    }

    // ===================== Field generators =====================
    private static void registerFieldGeneratorRecipes() {
        GTRecipeBuilder.builder()
            .itemInputs(
                OTHItemList.LargeHyperologyReactor.get(8),
                OTHItemList.HyperologyZPM.get(8),
                OTHItemList.GadoliniumBerylliumCasing.get(16),
                OTHItemList.RodinCoilZPM.get(16),
                ItemList.Field_Generator_ZPM.get(8),
                new Object[] { OrePrefixes.circuit.get(Materials.ZPM), 51 })
            .fluidInputs(BWMaterials.ExcitedAntimony.getFluidOrGas(5100))
            .itemOutputs(OTHItemList.ExtraLargeAntimonyFieldGenerator.get(1))
            .duration(510 * GTRecipeBuilder.SECONDS)
            .eut(RECIPE_ZPM)
            .addTo(RecipeMaps.assemblerRecipes);

        GTRecipeBuilder.builder()
            .itemInputs(
                ItemList.Hatch_Output_ZPM.get(1),
                OTHItemList.GadoliniumBerylliumCasing.get(1),
                OTHItemList.AntimonyFieldCollimator.get(4),
                ItemList.Emitter_ZPM.get(2),
                new Object[] { OrePrefixes.circuit.get(Materials.ZPM), 4 })
            .fluidInputs(BWMaterials.ExcitedAntimony.getFluidOrGas(510))
            .itemOutputs(OTHItemList.AntimonyFieldTransmitterHatch.get(1))
            .duration(51 * GTRecipeBuilder.SECONDS)
            .eut(RECIPE_ZPM)
            .addTo(RecipeMaps.assemblerRecipes);

        GTRecipeBuilder.builder()
            .itemInputs(
                ItemList.Hatch_Input_ZPM.get(1),
                OTHItemList.GadoliniumBerylliumCasing.get(1),
                OTHItemList.IndustrialFieldConcentrator.get(1),
                ItemList.Sensor_ZPM.get(2),
                new Object[] { OrePrefixes.circuit.get(Materials.ZPM), 4 })
            .fluidInputs(BWMaterials.ExcitedAntimony.getFluidOrGas(510))
            .itemOutputs(OTHItemList.AntimonyFieldReceiverHatch.get(1))
            .duration(51 * GTRecipeBuilder.SECONDS)
            .eut(RECIPE_ZPM)
            .addTo(RecipeMaps.assemblerRecipes);
    }

    void registerReactors() {
        reaction(HyperologyTier.MV, 5, Materials.Antimony.getDust(2), GTUtility.getIntegratedCircuit(1))
            .itemOutputs(BWMaterials.AntimonousAntimonide.get(OrePrefixes.dust, 1))
            .addTo(BOTH_REACTORS);
        reaction(HyperologyTier.HV, 8, kagamineleniumCatalyst(), GTUtility.getIntegratedCircuit(2))
            .fluidInputs(Materials.Methane.getGas(144 * 16))
            .itemOutputs(OTHMaterials.Polymethane.getIngots(12))
            .addTo(BOTH_REACTORS);
        reaction(HyperologyTier.EV, 8, kagamineleniumCatalyst(), GTUtility.getIntegratedCircuit(1))
            .fluidInputs(Materials.Methane.getGas(144 * 16))
            .fluidOutputs(OTHMaterials.Polymethane.getMolten(144 * 16))
            .addTo(LARGE_HYPEROLOGY_REACTOR);
        reaction(HyperologyTier.HV, 10, BWMaterials.AntimonousAntimonide.get(OrePrefixes.dust, 5))
            .itemOutputs(BWMaterials.DiantimonyTriantimonide.get(OrePrefixes.dust, 2))
            .addTo(BOTH_REACTORS);
        // Co + Fe + Fe = CoFFee. The other letter rearrangement is Cu + Al = Au + Cl.
        reaction(HyperologyTier.MV, 5, Materials.Cobalt.getDust(1), Materials.Iron.getDust(2))
            .itemOutputs(Materials.Coffee.getDust(3))
            .addTo(BOTH_REACTORS);
        reaction(HyperologyTier.EV, 8, Materials.Copper.getDust(2), Materials.Aluminium.getDust(2))
            .itemOutputs(Materials.Gold.getDust(2))
            .fluidOutputs(Materials.Chlorine.getGas(2000))
            .addTo(BOTH_REACTORS);
        reaction(
            HyperologyTier.IV,
            15,
            BWMaterials.DiantimonyTriantimonide.get(OrePrefixes.dust, 1),
            OTHMaterials.Polymethane.getPlates(1)).fluidInputs(Materials.CarbonDioxide.getGas(3000))
                .itemOutputs(new ItemStack(Items.diamond, 3))
                .fluidOutputs(Materials.Ozone.getGas(2000))
                .addTo(BOTH_REACTORS);
        reaction(
            HyperologyTier.MV,
            10,
            GTOreDictUnificator.get(OrePrefixes.dust, Materials.Antimony, 1),
            GTUtility.getIntegratedCircuit(2)).fluidInputs(Materials.Nitrogen.getGas(4000))
                .itemOutputs(new ItemStack(Items.egg, 3))
                .addTo(BOTH_REACTORS);
        reaction(HyperologyTier.EV, 20, GTUtility.getIntegratedCircuit(1))
            .fluidInputs(Materials.Oxygen.getGas(1000), Materials.Hydrogen.getGas(1000))
            .fluidOutputs(new FluidStack(GTPPFluids.HydrogenPeroxide, 1000))
            .addTo(BOTH_REACTORS);
        reaction(HyperologyTier.MV, 5).itemOutputs(GTOreDictUnificator.get(OrePrefixes.dust, Materials.Aluminium, 2))
            .fluidInputs(Materials.SaltWater.getFluid(2000))
            .fluidOutputs(Materials.Nitrogen.getGas(1000), new FluidStack(GTPPFluids.Formaldehyde, 2000))
            .addTo(BOTH_REACTORS);
        reaction(
            HyperologyTier.HV,
            10,
            GTOreDictUnificator.get(OrePrefixes.dust, Materials.Sulfur, 64),
            GTOreDictUnificator.get(OrePrefixes.dust, Materials.Carbon, 32))
                .fluidOutputs(new FluidStack(GTPPFluids.CarbonDisulfide, 32000))
                .addTo(LARGE_HYPEROLOGY_REACTOR);
        concentrate(HyperologyTier.HV, 1, Materials.HydrochloricAcid, OTHMaterials.HCl10);
        concentrate(HyperologyTier.EV, 2, OTHMaterials.HCl10, OTHMaterials.HCl100);
        concentrate(HyperologyTier.IV, 4, OTHMaterials.HCl100, OTHMaterials.HCl1000);
        concentrate(HyperologyTier.LuV, 5, OTHMaterials.HCl1000, OTHMaterials.HCl10000);
        concentrate(HyperologyTier.ZPM, 6, OTHMaterials.HCl10000, OTHMaterials.HCl100000);
        GTRecipeBuilder.builder()
            .specialValue(500)
            .itemInputs(OTHItemList.dustIrOsSmM.get(1))
            .itemOutputs(OTHItemList.ingotDogM.get(1))
            .duration(100)
            .eut(114514)
            .addTo(LARGE_HYPEROLOGY_REACTOR);
    }

    void registerMaterialsRecipes() {
        GTRecipeBuilder.builder()
            .itemInputsUnsafe(setStackSize(Materials.Antimony.getDust(1), 250))
            .itemOutputs(setStackSize(BWMaterials.PlutoniumAntimonyAlloy.get(OrePrefixes.ingotHot, 1), 251))
            .fluidInputs(Materials.Plutonium.getMolten(144))
            .duration(50 * GTRecipeBuilder.SECONDS)
            .eut(RECIPE_EV)
            .addTo(RecipeMaps.vacuumFreezerRecipes);
        GTRecipeBuilder.builder()
            .itemInputsUnsafe(setStackSize(BWMaterials.PlutoniumAntimonyAlloy.get(OrePrefixes.ingotHot, 1), 1))
            .itemOutputs(setStackSize(BWMaterials.PlutoniumAntimonyAlloy.get(OrePrefixes.ingot, 1), 1))
            .fluidInputs(Materials.Water.getFluid(1230))
            .specialValue(-114514)
            .duration(123 * GTRecipeBuilder.SECONDS)
            .eut(RECIPE_MV)
            .addTo(RecipeMaps.blastFurnaceRecipes);
        GTRecipeBuilder.builder()
            .itemInputs(
                GTUtility.getIntegratedCircuit(17),
                Materials.Niobium.getDust(1),
                Materials.Titanium.getDust(1),
                Materials.Magnesium.getDust(1))
            .itemOutputs(BWMaterials.NiobiumTitaniumMagnesiumAlloy.get(OrePrefixes.dust, 3))
            .eut(RECIPE_EV)
            .duration(3 * 20)
            .addTo(RecipeMaps.mixerRecipes);
        GTRecipeBuilder.builder()
            .itemInputs(
                GTUtility.getIntegratedCircuit(17),
                Materials.Niobium.getDust(1),
                Materials.Titanium.getDust(1),
                Materials.Magnesium.getDust(1))
            .itemOutputs(BWMaterials.NiobiumTitaniumMagnesiumAlloy.get(OrePrefixes.dust, 3))
            .eut(RECIPE_EV)
            .duration(3 * 20)
            .addTo(RecipeMaps.mixerNonCellRecipes);
        GTRecipeBuilder.builder()
            .itemInputs(Materials.Gadolinium.getDust(1), Materials.Beryllium.getDust(1))
            .itemOutputs(BWMaterials.GadoliniumBerylliumAlloy.get(OrePrefixes.dust, 2))
            .eut(RECIPE_IV)
            .duration(3 * GTRecipeBuilder.SECONDS)
            .addTo(RecipeMaps.mixerRecipes, RecipeMaps.mixerNonCellRecipes);
    }

    private static void registerAntimonyDiamondRecipes() {
        var salt = BWMaterials.AnhydrousAntimonySuperchloride;
        var amorphous = BWMaterials.AmorphousAntimony;
        var excited = BWMaterials.ExcitedAntimony;
        var diamond = BWMaterials.AntimonyDiamond;

        // The two field-free steps recycle the hydrogen and return enough acid for the next batch.
        GTRecipeBuilder.builder()
            .itemInputs(Materials.Antimony.getDust(10), GTUtility.getIntegratedCircuit(10))
            .fluidInputs(OTHMaterials.HCl10.getFluid(3000))
            .itemOutputs(salt.get(OrePrefixes.dust, 1))
            .fluidOutputs(Materials.Hydrogen.getGas(15000))
            .duration(20 * GTRecipeBuilder.SECONDS)
            .eut(RECIPE_HV)
            .addTo(RecipeMaps.multiblockChemicalReactorRecipes);
        GTRecipeBuilder.builder()
            .itemInputs(salt.get(OrePrefixes.dust, 1))
            .fluidInputs(Materials.Hydrogen.getGas(15000))
            .itemOutputs(amorphous.get(OrePrefixes.dust, 10))
            .fluidOutputs(Materials.HydrochloricAcid.getFluid(30000))
            .duration(30 * GTRecipeBuilder.SECONDS)
            .eut(RECIPE_EV)
            .addTo(RecipeMaps.multiblockChemicalReactorRecipes);

        // The first large reactor needs gems, so the IV single block must support excitation.
        reaction(
            HyperologyTier.IV,
            30,
            amorphous.get(OrePrefixes.dust, 10),
            BWMaterials.DiantimonyTriantimonide.get(OrePrefixes.dust, 1)).fluidInputs(Materials.Argon.getGas(4000))
                .fluidOutputs(excited.getFluidOrGas(1440))
                .addTo(BOTH_REACTORS);
        GTRecipeBuilder.builder()
            .fluidInputs(excited.getFluidOrGas(1440))
            .itemOutputs(diamond.get(OrePrefixes.gem, 10))
            .duration(40 * GTRecipeBuilder.SECONDS)
            .eut(RECIPE_IV)
            .addTo(RecipeMaps.vacuumFreezerRecipes);

        // Direct crystallization needs a stronger field than the normal LuV tier.
        reaction(HyperologyTier.LuV, 20, amorphous.get(OrePrefixes.dust, 64), kagamineleniumCatalyst())
            .specialValue(250)
            .fluidInputs(Materials.LiquidNitrogen.getFluid(8000))
            .itemOutputs(diamond.get(OrePrefixes.gem, 64))
            .fluidOutputs(Materials.Nitrogen.getGas(8000))
            .addTo(LARGE_HYPEROLOGY_REACTOR);
    }

    // Both allotropes must be available before the star is built. The eight towers supply the field.
    private static void registerAntimonyAllotropes() {
        GTRecipeBuilder.builder()
            .itemInputs(BWMaterials.AmorphousAntimony.get(OrePrefixes.dust, 64), GTUtility.getIntegratedCircuit(8))
            .fluidInputs(Materials.Fluorine.getGas(8000), OTHMaterials.HCl10.getFluid(51))
            .itemOutputs(BWMaterials.CrownAntimony.get(OrePrefixes.gem, 8))
            .specialValue(5100)
            .duration(510)
            .eut(RECIPE_UHV)
            .addTo(LARGE_HYPEROLOGY_REACTOR);

        // One Sb8 ring yields eight Sb atoms. The inverse Joule effect liquefies the helium coolant.
        GTRecipeBuilder.builder()
            .itemInputs(BWMaterials.CrownAntimony.get(OrePrefixes.gem, 1), GTUtility.getIntegratedCircuit(7))
            .fluidInputs(Materials.Helium.getGas(1000))
            .itemOutputs(BWMaterials.ElectricGold.get(OrePrefixes.ingot, 8))
            .fluidOutputs(WerkstoffLoader.LiquidHelium.getFluidOrGas(1000))
            .specialValue(5100)
            .duration(7 * GTRecipeBuilder.SECONDS)
            .eut(RECIPE_UHV)
            .addTo(LARGE_HYPEROLOGY_REACTOR);
    }

    void registerCasingsRecipes() {
        var puSb = BWMaterials.PlutoniumAntimonyAlloy;
        var nbTiMg = BWMaterials.NiobiumTitaniumMagnesiumAlloy;
        Materials polymer = OTHMaterials.Polymethane;

        GTRecipeBuilder.builder()
            .itemInputs(
                puSb.get(OrePrefixes.plate, 6),
                GTOreDictUnificator.get(OrePrefixes.frameGt, Materials.TungstenSteel, 1),
                polymer.getPlates(2))
            .fluidInputs(Materials.SolderingAlloy.getMolten(144))
            .itemOutputs(OTHItemList.PlutoniumAntimonyCasing.get(4))
            .duration(10 * GTRecipeBuilder.SECONDS)
            .eut(RECIPE_EV)
            .addTo(RecipeMaps.assemblerRecipes);

        GTRecipeBuilder.builder()
            .itemInputs(
                BWMaterials.GadoliniumBerylliumAlloy.get(OrePrefixes.plate, 6),
                GTOreDictUnificator.get(OrePrefixes.frameGt, Materials.TungstenSteel, 1),
                polymer.getPlates(2))
            .fluidInputs(Materials.SolderingAlloy.getMolten(144))
            .itemOutputs(OTHItemList.GadoliniumBerylliumCasing.get(4))
            .duration(10 * GTRecipeBuilder.SECONDS)
            .eut(RECIPE_IV)
            .addTo(RecipeMaps.assemblerRecipes);

        GTRecipeBuilder.builder()
            .itemInputs(
                puSb.get(OrePrefixes.plate, 4),
                GTOreDictUnificator.get(OrePrefixes.pipeMedium, Materials.Titanium, 4),
                GTOreDictUnificator.get(OrePrefixes.frameGt, Materials.TungstenSteel, 1))
            .fluidInputs(polymer.getMolten(288))
            .itemOutputs(OTHItemList.PlutoniumAntimonyPipeCasing.get(8))
            .duration(8 * GTRecipeBuilder.SECONDS)
            .eut(RECIPE_EV)
            .addTo(RecipeMaps.assemblerRecipes);

        GTRecipeBuilder.builder()
            .itemInputs(
                GTOreDictUnificator.get(OrePrefixes.foil, OTHMaterials.Kagaminelenium, 16),
                puSb.get(OrePrefixes.plate, 4),
                GTOreDictUnificator.get(OrePrefixes.wireGt04, Materials.NiobiumTitanium, 4),
                polymer.getPlates(4),
                BWMaterials.DiantimonyTriantimonide.get(OrePrefixes.dust, 2))
            .fluidInputs(polymer.getMolten(576))
            .itemOutputs(OTHItemList.RodinCoilIV.get(2))
            .duration(15 * GTRecipeBuilder.SECONDS)
            .eut(RECIPE_IV)
            .addTo(RecipeMaps.assemblerRecipes);

        GTRecipeBuilder.builder()
            .itemInputs(
                nbTiMg.get(OrePrefixes.plate, 6),
                GTOreDictUnificator.get(OrePrefixes.wireGt04, Materials.NiobiumTitanium, 4),
                ItemList.Emitter_EV.get(2),
                new Object[] { OrePrefixes.circuit.get(Materials.EV), 2 },
                BWMaterials.AntimonousAntimonide.get(OrePrefixes.dust, 8))
            .fluidInputs(polymer.getMolten(288))
            .itemOutputs(OTHItemList.HyperologyExcitationCasing.get(2))
            .duration(15 * GTRecipeBuilder.SECONDS)
            .eut(RECIPE_IV)
            .addTo(RecipeMaps.assemblerRecipes);

        GTRecipeBuilder.builder()
            .itemInputs(
                OTHItemList.PlutoniumAntimonyCasing.get(1),
                ItemList.Emitter_IV.get(2),
                new Object[] { OrePrefixes.circuit.get(Materials.IV), 2 },
                nbTiMg.get(OrePrefixes.plate, 4),
                GTOreDictUnificator.get(OrePrefixes.foil, OTHMaterials.Kagaminelenium, 16))
            .fluidInputs(polymer.getMolten(576))
            .itemOutputs(OTHItemList.HyperologyElectronGenerator.get(1))
            .duration(30 * GTRecipeBuilder.SECONDS)
            .eut(RECIPE_IV)
            .addTo(RecipeMaps.assemblerRecipes);

        GTRecipeBuilder.builder()
            .itemInputs(
                puSb.get(OrePrefixes.plateDouble, 4),
                OTHItemList.HyperologyElectronGenerator.get(1),
                new ItemStack(Items.iron_helmet, 1),
                BWMaterials.AntimonyDiamond.get(OrePrefixes.gem, 4),
                BWMaterials.DiantimonyTriantimonide.get(OrePrefixes.dust, 8))
            .fluidInputs(nbTiMg.getMolten(576))
            .itemOutputs(OTHItemList.IndustrialFieldConcentrator.get(1))
            .duration(30 * GTRecipeBuilder.SECONDS)
            .eut(RECIPE_IV)
            .addTo(RecipeMaps.assemblerRecipes);

        GTRecipeBuilder.builder()
            .itemInputs(
                OTHItemList.PlutoniumAntimonyCasing.get(2),
                BWMaterials.AntimonyDiamond.get(OrePrefixes.gem, 2),
                ItemList.Sensor_EV.get(2),
                nbTiMg.get(OrePrefixes.plate, 4),
                new Object[] { OrePrefixes.circuit.get(Materials.EV), 2 })
            .fluidInputs(polymer.getMolten(288))
            .itemOutputs(OTHItemList.AntimonyFieldCollimator.get(2))
            .duration(20 * GTRecipeBuilder.SECONDS)
            .eut(RECIPE_IV)
            .addTo(RecipeMaps.assemblerRecipes);

        GTRecipeBuilder.builder()
            .itemInputs(
                OTHItemList.RodinCoilIV.get(2),
                nbTiMg.get(OrePrefixes.plateDouble, 4),
                GTOreDictUnificator.get(OrePrefixes.foil, OTHMaterials.Kagaminelenium, 32),
                ItemList.Emitter_LuV.get(1),
                new Object[] { OrePrefixes.circuit.get(Materials.LuV), 2 })
            .fluidInputs(polymer.getMolten(1152))
            .itemOutputs(OTHItemList.RodinCoilLuV.get(2))
            .duration(20 * GTRecipeBuilder.SECONDS)
            .eut(RECIPE_LuV)
            .addTo(RecipeMaps.assemblerRecipes);

        GTRecipeBuilder.builder()
            .itemInputs(
                OTHItemList.RodinCoilLuV.get(2),
                BWMaterials.AntimonyDiamond.get(OrePrefixes.gem, 8),
                GTOreDictUnificator.get(OrePrefixes.foil, OTHMaterials.Kagaminelenium, 64),
                ItemList.Emitter_ZPM.get(1),
                new Object[] { OrePrefixes.circuit.get(Materials.ZPM), 2 })
            .fluidInputs(nbTiMg.getMolten(1152))
            .itemOutputs(OTHItemList.RodinCoilZPM.get(2))
            .duration(30 * GTRecipeBuilder.SECONDS)
            .eut(RECIPE_ZPM)
            .addTo(RecipeMaps.assemblerRecipes);
    }

    private static void registerPolymethaneProcessing() {
        Materials polymer = OTHMaterials.Polymethane;
        // These three heads normally have only a crafting recipe. Keep GT's material costs.
        // Four plates are also a subset of the wrench inputs, so require a selector for the blade.
        assembleHead(polymer, OrePrefixes.toolHeadBuzzSaw, polymer.getPlates(4), GTUtility.getIntegratedCircuit(4));
        assembleHead(
            polymer,
            OrePrefixes.toolHeadChainsaw,
            polymer.getPlates(2),
            Materials.Steel.getPlates(4),
            GTOreDictUnificator.get(OrePrefixes.ring, Materials.Steel, 2));
        assembleHead(
            polymer,
            OrePrefixes.toolHeadWrench,
            polymer.getPlates(4),
            GTOreDictUnificator.get(OrePrefixes.ring, Materials.Steel, 1),
            GTOreDictUnificator.get(OrePrefixes.screw, Materials.Steel, 2));

        // GT marks many hand recipes NOT_REMOVABLE. Filter their outputs after GT's load-complete pass.
        List<?> crafting = CraftingManager.getInstance()
            .getRecipeList();
        crafting.removeIf(entry -> entry instanceof IRecipe recipe && isPart(recipe.getRecipeOutput(), polymer));
    }

    private static boolean isPart(ItemStack output, Materials material) {
        if (output == null) return false;
        ItemData data = GTOreDictUnificator.getAssociation(output);
        if (data == null || data.mMaterial == null || data.mMaterial.mMaterial != material) return false;
        OrePrefixes prefix = data.mPrefix;
        return prefix != null && prefix != OrePrefixes.dust
            && prefix != OrePrefixes.dustSmall
            && prefix != OrePrefixes.dustTiny
            && prefix != OrePrefixes.ingot
            && prefix != OrePrefixes.nugget;
    }

    private static void assembleHead(Materials material, OrePrefixes head, ItemStack... inputs) {
        GTValues.RA.stdBuilder()
            .itemInputs(inputs)
            .itemOutputs(GTOreDictUnificator.get(head, material, 1))
            .duration(10 * GTRecipeBuilder.SECONDS)
            .eut(material.getProcessingMaterialTierEU())
            .addTo(RecipeMaps.assemblerRecipes);
    }

    private static ItemStack kagamineleniumCatalyst() {
        // getDust(0) rejects the lookup. Only the recipe stack should have zero size.
        return GTUtility.copyAmount(0, OTHMaterials.Kagaminelenium.getDust(1));
    }

    private static GTRecipeBuilder reaction(HyperologyTier tier, int seconds, ItemStack... reagents) {
        if (reagents.length > 2) throw new IllegalArgumentException("Only two reagent slots");
        return GTValues.RA.stdBuilder()
            .itemInputs(reagents)
            .specialValue(tier.field)
            .eut(GTValues.VP[tier.voltageTier])
            .duration(seconds * GTRecipeBuilder.SECONDS);
    }

    private static void concentrate(HyperologyTier tier, int seconds, Materials from, Materials to) {
        GTRecipeBuilder recipe = reaction(tier, seconds).fluidInputs(from.getFluid(1000))
            .fluidOutputs(to.getFluid(100));
        recipe.addTo(SMALL_REACTOR);
        // Only the large reactor and its star copy can also crystallize Sb8 from a stocked HCl10 tank.
        if (from == OTHMaterials.HCl10) recipe.itemInputs(GTUtility.getIntegratedCircuit(10));
        recipe.addTo(LARGE_HYPEROLOGY_REACTOR);
    }
}
