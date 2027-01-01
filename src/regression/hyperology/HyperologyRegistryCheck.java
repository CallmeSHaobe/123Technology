package com.newmaa.othtech.regression;

import static com.newmaa.othtech.common.OTHItemList.*;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.FluidStack;

import com.dreammaster.item.NHItemList;
import com.gtnewhorizon.structurelib.structure.IStructureElement;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;
import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.common.OTHItemList;
import com.newmaa.othtech.common.blocks.antimonia.AntimoniaBlocks;
import com.newmaa.othtech.common.blocks.fluids.BlackSunFluids;
import com.newmaa.othtech.common.blocks.misc.BlockMiscCasings;
import com.newmaa.othtech.common.machine.OTEHyperologyPart;
import com.newmaa.othtech.common.machine.OTEMicrocosmCabinet;
import com.newmaa.othtech.common.machine.hatch.OTEProbabilityInterferenceHatch;
import com.newmaa.othtech.common.machine.machineclass.hyperology.HyperologyLedger;
import com.newmaa.othtech.common.machine.machineclass.hyperology.RPPort;
import com.newmaa.othtech.common.machine.machineclass.hyperology.StarPart;
import com.newmaa.othtech.common.materials.BWMaterials;
import com.newmaa.othtech.common.materials.OTHMaterials;
import com.newmaa.othtech.common.recipemap.Recipemaps;
import com.newmaa.othtech.common.recipemap.recipeMapFrontends.HyperologyStarFrontend;
import com.newmaa.othtech.common.recipemap.recipeMapFrontends.StarRecipeLayout;
import com.newmaa.othtech.recipe.RecipesHyperologyStar;
import com.newmaa.othtech.recipe.RecipesHyperologyStar.Process;
import com.newmaa.othtech.recipe.hyperology.HyperologyCollision;
import com.newmaa.othtech.recipe.hyperology.HyperologyElement;

import bartworks.system.material.WerkstoffLoader;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.event.FMLServerStartedEvent;
import cpw.mods.fml.common.registry.GameRegistry;
import gregtech.api.GregTechAPI;
import gregtech.api.casing.Casings;
import gregtech.api.enums.CondensateType;
import gregtech.api.enums.Element;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.NaniteTier;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.TierEU;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.AssemblyLineUtils;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTRecipeConstants;
import gregtech.api.util.GTUtility;
import gregtech.common.tileentities.machines.multi.purification.MTEPurificationUnitBase;
import gtPlusPlus.core.material.MaterialsAlloy;
import gtPlusPlus.core.material.Particle;
import gtPlusPlus.xmod.gregtech.common.tileentities.machines.multi.production.MTEQuantumForceTransformer;
import gtnhlanth.common.beamline.BeamInformation;
import tectech.recipe.TecTechRecipeMaps;
import tectech.recipe.TecTechRecipeMaps.TTResearchStationALRecipe;
import tectech.thing.metaTileEntity.multi.MTEEyeOfHarmony;

/** Opt-in test mod. Inspect real, post-load registries without creating blocks in a save. */
@Mod(
    modid = "othstarcheck",
    name = "Hyperology registry checks",
    version = "1",
    dependencies = "after:*",
    acceptableRemoteVersions = "*")
public final class HyperologyRegistryCheck {

    @Mod.EventHandler
    public void check(FMLServerStartedEvent event) {
        checkController(StarPart.CORE, 23631);
        checkController(StarPart.SPLIT, 23632);
        checkController(StarPart.BUILD, 23633);
        checkController(StarPart.REACT, 23628);
        checkController(StarPart.EMIT, 23629);
        checkController(StarPart.OBSERVE, 23630);
        checkController(StarPart.POLYMERIZE, 23634);
        checkController(StarPart.BEAM, 23635);
        checkController(StarPart.COLLIDE, 23636);
        checkRP();
        OTHItemList[] assembled = { RodinCoilIV, RodinCoilLuV, RodinCoilZPM, PlutoniumAntimonyCasing,
            PlutoniumAntimonyPipeCasing, HyperologyExcitationCasing, IndustrialFieldConcentrator,
            HyperologyElectronGenerator, AntimonyFieldCollimator, GadoliniumBerylliumCasing, RodinCoilUHV, RodinCoilUIV,
            RodinCoilUXV, HyperologyParticlePipe, CriticalRestraint, ObservationCasing, LargeHyperologyReactor,
            ExtraLargeAntimonyFieldGenerator, AntimonyFieldTransmitterHatch, AntimonyFieldReceiverHatch,
            DivineAntimonyCrownCasing };
        for (OTHItemList part : assembled) checkUniqueOutput(RecipeMaps.assemblerRecipes, part.get(1));
        checkControllerRecipes();
        checkRouting();
        checkOutput(RecipeMaps.assemblerRecipes, Casings.NeutroniumStabilizationCasing.toStack(1));
        checkOutput(RecipeMaps.assemblerRecipes, Casings.LaserContainmentCasing.toStack(1));
        checkOutput(RecipeMaps.assemblerRecipes, ItemList.Casing_AdvancedRadiationProof.get(1));
        checkOutput(RecipeMaps.chemicalBathRecipes, Casings.NeutroniumCasing.toStack(1));
        checkOutput(RecipeMaps.polarizerRecipes, Casings.ActiveNeutroniumCasing.toStack(1));
        checkOutput(RecipeMaps.compressorRecipes, new ItemStack(Blocks.glowstone));
        checkOutput(RecipeMaps.fluidSolidifierRecipes, new ItemStack(Blocks.glowstone));
        checkAllotropes();
        checkLegacyStack("microcosmControl", MicrocosmControl.get(1));
        checkLegacyStack("antimoniaGrassBlock", new ItemStack(AntimoniaBlocks.blockAntimonias, 1, 1));
        checkLegacyStack("antimoniaDirtBlock", new ItemStack(AntimoniaBlocks.blockAntimonias, 1, 2));
        checkLegacyStack("antimoniaSandBlock", new ItemStack(AntimoniaBlocks.blockAntimonias, 1, 3));
        int atoms = Loader.isModLoaded("TwistSpaceTechnology") ? 114 : 113;
        checkProcesses(StarPart.SPLIT, atoms);
        checkProcesses(StarPart.BUILD, atoms + 2);
        checkParticles();
        checkCollisions();
        checkProcesses(
            StarPart.REACT,
            26 + (int) Recipemaps.LARGE_HYPEROLOGY_REACTOR.getAllRecipes()
                .stream()
                .filter(r -> r.mEnabled && !r.mFakeRecipe)
                .count());
        checkProcesses(StarPart.POLYMERIZE, 1);
        checkProcesses(StarPart.OBSERVE, 1);
        OTHTechnology.LOG.info(
            "Hyperology star checks passed, TST={}, 9 controllers, RP hatch and 7 hosts, 17 Hyperology casings, 3 GT casings and glowstone",
            Loader.isModLoaded("TwistSpaceTechnology"));
    }

    private static void checkRP() {
        require(
            GregTechAPI.METATILEENTITIES[23637] instanceof OTEProbabilityInterferenceHatch
                && ProbabilityInterferenceHatch.get(1)
                    .getItemDamage() == 23637,
            "RP hatch id");
        int hosts = 0;
        for (Object machine : GregTechAPI.METATILEENTITIES) {
            boolean qft = machine instanceof MTEQuantumForceTransformer;
            require(qft == (machine instanceof RPPort.Quantum), "RP quantum output hook");
            boolean allowed = machine instanceof MTEEyeOfHarmony || qft;
            boolean canFail = false;
            if (machine instanceof MTEPurificationUnitBase<?>) {
                int tier = ((MTEPurificationUnitBase<?>) machine).getWaterTier();
                allowed = tier == 1 || tier == 2 || tier == 3 || tier == 5 || tier == 6;
                canFail = tier == 5 || tier == 6;
            }
            if (allowed != (machine instanceof RPPort.Host))
                throw new AssertionError("RP host mismatch " + machine.getClass());
            require(canFail == (machine instanceof RPPort.CycleFailure), "RP cycle failure guard");
            if (allowed) {
                require(((RPPort.Host) machine).oth$rpPort() != null, "RP port not initialized");
                require(((RPPort.Host) machine).oth$currentChance() == -1, "idle RP host reports a roll");
                hosts++;
            }
        }
        require(hosts == 7, "RP hosts " + hosts);
        checkResearch(
            ProbabilityInterferenceHatch,
            AntimonyFieldReceiverHatch,
            TierEU.RECIPE_UHV,
            1024,
            4,
            240,
            4,
            8,
            AntimonyFieldTransmitterHatch.get(1),
            AntimonyFieldReceiverHatch.get(1),
            RodinCoilUHV.get(4),
            HyperologyParticlePipe.get(8),
            AntimonyFieldCollimator.get(4),
            IndustrialFieldConcentrator.get(2),
            ItemList.Field_Generator_UHV.get(2),
            ItemList.Sensor_UHV.get(4),
            ItemList.Emitter_UHV.get(4),
            ItemList.UHV_Coil.get(4),
            ItemList.QuantumStar.get(2),
            BWMaterials.AntimonyDiamond.get(OrePrefixes.gem, 16),
            ItemList.Tool_DataOrb.get(2));
    }

    private static void checkControllerRecipes() {
        checkResearch(
            HyperologyGodMachine,
            DivineAntimonyCrownCasing,
            TierEU.RECIPE_UHV,
            4096,
            8,
            1200,
            48,
            64,
            AntimonyFieldReceiverHatch.get(8),
            BWMaterials.CrownAntimony.get(OrePrefixes.gem, 51),
            ItemList.Field_Generator_UHV.get(16),
            ItemList.ScannerUHV.get(8));
        checkResearch(
            AtomicSplitter,
            HyperologyElectronGenerator,
            TierEU.RECIPE_UHV,
            2048,
            4,
            600,
            16,
            32,
            ItemList.CentrifugeUHV.get(16),
            ItemList.ElectromagneticSeparatorUHV.get(16),
            HyperologyElectronGenerator.get(32));
        checkResearch(
            AtomicConstructor,
            IndustrialFieldConcentrator,
            TierEU.RECIPE_UHV,
            2048,
            4,
            600,
            24,
            48,
            IndustrialFieldConcentrator.get(32),
            ItemList.MassFabricatorUHV.get(16),
            ItemList.ReplicatorUHV.get(16));
        checkResearch(
            BeamlineBackflow,
            HyperologyParticlePipe,
            TierEU.RECIPE_UHV,
            2048,
            4,
            900,
            32,
            64,
            ItemList.PolarizerUHV.get(16),
            ItemList.BeamStabilizer.get(16),
            ItemList.BeamMirror.get(32));
        checkResearch(
            FinalHyperologyReactor,
            LargeHyperologyReactor,
            TierEU.RECIPE_UIV,
            8192,
            16,
            1800,
            48,
            64,
            LargeHyperologyReactor.get(24),
            ItemList.StableBaryonContainmentUnit.get(12),
            ItemList.StableLeptonContainmentUnit.get(12),
            ItemList.Electric_Pump_UIV.get(16));
        checkResearch(
            SupercriticalFieldEmitter,
            ExtraLargeAntimonyFieldGenerator,
            TierEU.RECIPE_UIV,
            8192,
            16,
            1800,
            32,
            64,
            ExtraLargeAntimonyFieldGenerator.get(8),
            AntimonyFieldTransmitterHatch.get(16),
            ItemList.Field_Generator_UIV.get(16),
            ItemList.UIV_Coil.get(64));
        checkBEC(
            ParticleCollider,
            TierEU.RECIPE_UMV,
            5,
            7200,
            ItemList.UMV_Coil.get(64),
            ItemList.StableBaryonContainmentUnit.get(32),
            ItemList.Field_Generator_UMV.get(32),
            circuitWrap(Materials.UXV, 8),
            circuitWrap(Materials.UMV, 16));
        checkIsaForge(
            LogPolymerization,
            new FluidStack[] { Materials.QuarkGluonPlasma.getFluid(128_000), Materials.MHDCSM.getMolten(294_912),
                Materials.Universium.getMolten(147_456), Materials.BoundlessCosmicSolder.getFluid(256_000) },
            LogPrecursor.get(64),
            ItemList.Electric_Pump_UXV.get(64),
            ItemList.Electric_Piston_UXV.get(64),
            LagrangeStabilizer.get(16),
            ItemList.Field_Generator_UXV.get(16),
            circuitWrap(Materials.MAX, 8),
            circuitWrap(Materials.UXV, 24));
        checkIsaForge(
            LogObservation,
            new FluidStack[] { Materials.SpaceTime.getMolten(294_912), Materials.Time.getMolten(147_456),
                Materials.Space.getMolten(147_456), Materials.Eternity.getMolten(73_728) },
            ItemList.Gravitational_Lens.get(16),
            ItemList.MetaMaterial_SensorArray4.get(32),
            ItemList.Sensor_UXV.get(64),
            SolarCrystalLightGuide.get(64),
            GravitationalLensMatrix.get(32),
            ItemList.Field_Generator_UXV.get(16),
            circuitWrap(Materials.MAX, 12),
            circuitWrap(Materials.UXV, 16));

        checkOutput(RecipeMaps.assemblerRecipes, SolarCrystalLightGuide.get(1));
        for (OTHItemList part : new OTHItemList[] { LagrangeStabilizer, GravitationalLensMatrix }) {
            require(
                GTRecipe.RecipeAssemblyLine.sAssemblylineRecipes.stream()
                    .anyMatch(line -> GTUtility.areStacksEqual(part.get(1), line.mOutput) && line.mEUt <= TierEU.UMV),
                part + " missing upstream Black Sun recipe");
        }
        for (ItemList machine : new ItemList[] { ItemList.ScannerUHV, ItemList.CentrifugeUHV,
            ItemList.ElectromagneticSeparatorUHV, ItemList.MassFabricatorUHV, ItemList.ReplicatorUHV,
            ItemList.PolarizerUHV }) {
            require(hasCraftingRecipe(machine.get(1)), machine + " missing crafting recipe");
        }
        for (ItemList item : new ItemList[] { ItemList.Casing_MAX, ItemList.Casing_UIV, ItemList.Casing_UMV,
            ItemList.Casing_UXV, ItemList.BeamMirror, ItemList.BeamStabilizer, ItemList.StableEmptyContainmentUnit,
            ItemList.UHV_Coil, ItemList.UIV_Coil, ItemList.UMV_Coil }) {
            checkOutput(RecipeMaps.assemblerRecipes, item.get(1));
        }
        checkOutput(RecipeMaps.beamcrafterRecipes, ItemList.StableBaryonContainmentUnit.get(1));
        checkOutput(RecipeMaps.beamcrafterRecipes, ItemList.StableLeptonContainmentUnit.get(1));
    }

    private static boolean hasCraftingRecipe(ItemStack expected) {
        for (Object entry : CraftingManager.getInstance()
            .getRecipeList()) {
            if (entry instanceof IRecipe && GTUtility.areStacksEqual(((IRecipe) entry).getRecipeOutput(), expected))
                return true;
        }
        return false;
    }

    private static ItemStack circuitWrap(Materials tier, int count) {
        ItemStack wrap = GTOreDictUnificator.get(OrePrefixes.wrapCircuit, tier, 1);
        GTRecipe packing = checkOutput(RecipeMaps.assemblerRecipes, wrap);
        require(
            Arrays.stream(packing.mInputs)
                .anyMatch(item -> isCircuit(item, tier, 16)),
            tier + " circuit packaging");
        // The base pack's circuits must work without the optional TST cosmic mainframe.
        ItemStack nativeCircuit = (tier == Materials.MAX ? NHItemList.PlanckCircuit
            : tier == Materials.UXV ? NHItemList.QuantumCircuit : NHItemList.PikoCircuit).get(16);
        require(
            RecipeMaps.assemblerRecipes.findRecipeQuery()
                .items(nativeCircuit, GTUtility.getIntegratedCircuit(16))
                .fluids(Materials.SolderingAlloy.getMolten(72))
                .findAll()
                .anyMatch(r -> contains(r.mOutputs, wrap)),
            tier + " native circuit wrap input");
        return GTUtility.copyAmount(count, wrap);
    }

    private static boolean isCircuit(ItemStack item, Materials tier, int count) {
        return item != null && item.stackSize == count
            && GTOreDictUnificator.getOres(OrePrefixes.circuit.get(tier))
                .stream()
                .anyMatch(ore -> GTUtility.areStacksEqual(ore, item));
    }

    private static void checkControllerParts(OTHItemList target, ItemStack[] parts, ItemStack... required) {
        for (ItemStack expected : required) {
            int amount = Arrays.stream(parts)
                .filter(s -> GTUtility.areStacksEqual(s, expected))
                .mapToInt(s -> s.stackSize)
                .sum();
            require(amount == expected.stackSize, target + " expected " + expected + ", got " + amount);
        }
        for (ItemStack part : parts) {
            require(part.stackSize > 0 && part.stackSize <= 64, target + " invalid stack " + part);
            if (part.stackSize == 51) require(
                target == HyperologyGodMachine
                    && GTUtility.areStacksEqual(part, BWMaterials.CrownAntimony.get(OrePrefixes.gem, 1)),
                target + " unexpected 51-stack");
            require(!GTUtility.areStacksEqual(part, target.get(1)), target + " needs itself");
        }
    }

    private enum Route {
        RESEARCH,
        BEC,
        ISA_FORGE
    }

    private static void checkRoute(OTHItemList target, Route route) {
        ItemStack output = target.get(1);
        require(
            RecipeMaps.assemblerRecipes.getAllRecipes()
                .stream()
                .noneMatch(r -> contains(r.mOutputs, output)),
            target + " still has an assembler shortcut");
        require(
            GTRecipe.RecipeAssemblyLine.sAssemblylineRecipes.stream()
                .filter(r -> GTUtility.areStacksEqual(output, r.mOutput))
                .count() == (route == Route.RESEARCH ? 1 : 0)
                && TecTechRecipeMaps.condensateAssemblingRecipes.getAllRecipes()
                    .stream()
                    .filter(r -> contains(r.mOutputs, output))
                    .count() == (route == Route.BEC ? 1 : 0)
                && Recipemaps.MegaIsaForge.getAllRecipes()
                    .stream()
                    .filter(r -> contains(r.mOutputs, output))
                    .count() == (route == Route.ISA_FORGE ? 1 : 0),
            target + " assembly route");
        if (route == Route.ISA_FORGE) {
            for (RecipeMap<?> map : new RecipeMap<?>[] { Recipemaps.DeepSeikoAL, Recipemaps.DeepSeikoBEC }) {
                require(
                    map.getAllRecipes()
                        .stream()
                        .noneMatch(r -> contains(r.mOutputs, output)),
                    target + " unexpected import in " + map.unlocalizedName);
            }
        } else {
            checkOutput(route == Route.BEC ? Recipemaps.DeepSeikoBEC : Recipemaps.DeepSeikoAL, output);
        }
    }

    private static void checkResearch(OTHItemList target, OTHItemList sample, long eut, int rate, int amps, int seconds,
        int nextCircuits, int sameCircuits, ItemStack... required) {
        checkRoute(target, Route.RESEARCH);
        ItemStack input = sample.get(1);
        ItemStack output = target.get(1);
        TTResearchStationALRecipe[] matches = TecTechRecipeMaps.researchableALRecipeList.stream()
            .filter(r -> GTUtility.areStacksEqual(input, r.mResearchItem, true))
            .toArray(TTResearchStationALRecipe[]::new);
        require(matches.length == 1, target + " research sample matches " + matches.length + " recipes");
        TTResearchStationALRecipe research = matches[0];
        GTRecipe.RecipeAssemblyLine line = GTRecipe.RecipeAssemblyLine.sAssemblylineRecipes.stream()
            .filter(r -> GTUtility.areStacksEqual(output, r.mOutput))
            .findFirst()
            .orElseThrow(() -> new AssertionError(target + " missing assembly line"));
        ItemStack stick = ItemList.Tool_DataStick.get(1);
        require(
            AssemblyLineUtils.setAssemblyLineRecipeOnDataStick(stick, research)
                && AssemblyLineUtils.findALRecipeFromDataStick(stick)
                    .contains(line)
                && GTUtility.areStacksEqual(research.mOutput, output)
                && research.mComputationRequiredPerSec == rate
                && research.mAmperage == amps
                && research.mComputation == 2L * rate * seconds
                && research.mEUt == eut
                && line.mEUt == eut
                && line.mDuration == seconds * 20
                && line.getPersistentHash() == research.getPersistentHash(),
            target + " research data stick");
        int n = line.mInputs.length;
        boolean uiv = eut == TierEU.RECIPE_UIV;
        require(
            n == 16 && Arrays.stream(line.mInputs)
                .allMatch(s -> s != null && s.stackSize > 0)
                && line.mOreDictAlt[n - 2].length > 0
                && line.mOreDictAlt[n - 1].length > 0
                && isCircuit(line.mInputs[n - 2], uiv ? Materials.UMV : Materials.UEV, nextCircuits)
                && isCircuit(line.mInputs[n - 1], uiv ? Materials.UIV : Materials.UHV, sameCircuits)
                && GTUtility.areStacksEqual(line.mInputs[0], (uiv ? ItemList.Casing_UIV : ItemList.Casing_MAX).get(1))
                && line.mFluidInputs.length == 4
                && Arrays.stream(line.mFluidInputs)
                    .allMatch(f -> f != null && f.amount > 0),
            target + " assembly inputs");
        if (target == ProbabilityInterferenceHatch) {
            FluidStack[] expected = { BWMaterials.ExcitedAntimony.getFluidOrGas(64_000),
                MaterialsAlloy.INDALLOY_140.getFluidStack(36_864),
                BWMaterials.NiobiumTitaniumMagnesiumAlloy.getMolten(9_216), Materials.SuperCoolant.getFluid(32_000) };
            for (int i = 0; i < expected.length; ++i) {
                require(expected[i].isFluidStackIdentical(line.mFluidInputs[i]), "RP hatch fluid " + i);
            }
        }
        require(
            TecTechRecipeMaps.researchStationFakeRecipes.getAllRecipes()
                .stream()
                .anyMatch(r -> contains(r.mInputs, input) && contains(r.mOutputs, output))
                && RecipeMaps.assemblylineVisualRecipes.getAllRecipes()
                    .stream()
                    .anyMatch(r -> contains(r.mOutputs, output)),
            target + " NEI research and assembly");
        checkControllerParts(target, line.mInputs, required);
        if (target != FinalHyperologyReactor)
            require(!contains(line.mInputs, LargeHyperologyReactor.get(1)), target + " should not consume a reactor");
        if (target != SupercriticalFieldEmitter) require(
            !contains(line.mInputs, ExtraLargeAntimonyFieldGenerator.get(1)),
            target + " should not consume a generator");
    }

    private static void checkIsaForge(OTHItemList target, FluidStack[] fluids, ItemStack... required) {
        checkRoute(target, Route.ISA_FORGE);
        GTRecipe recipe = checkOutput(Recipemaps.MegaIsaForge, target.get(1));
        checkUniqueInputs(Recipemaps.MegaIsaForge, recipe);
        require(
            recipe.mEUt == TierEU.RECIPE_UXV && recipe.mDuration == 14_400 * 20
                && recipe.mInputs.length == 16
                && GTUtility.areStacksEqual(recipe.mInputs[0], ItemList.Casing_UXV.get(1))
                && recipe.mOutputs.length == 1
                && recipe.mOutputs[0].stackSize == 1
                && recipe.mFluidInputs.length == 4
                && recipe.getMetadata(GTRecipeConstants.NANITE_TIERS) == null
                && recipe.getMetadata(GTRecipeConstants.CONDENSATE_INPUT) == null,
            target + " Mega ISA Forge recipe");
        checkControllerParts(target, recipe.mInputs, required);
        for (int i = 0; i < fluids.length; i++) {
            require(recipe.mFluidInputs[i].isFluidStackIdentical(fluids[i]), target + " source fluid " + i);
        }
        require(recipe.maxParallelCalculatedByInputs(1, fluids, stockedItems(recipe)) == 1, target + " forge batch");
    }

    private static void checkBEC(OTHItemList target, long eut, int maxTier, int seconds, ItemStack... required) {
        checkRoute(target, Route.BEC);
        GTRecipe recipe = checkOutput(TecTechRecipeMaps.condensateAssemblingRecipes, target.get(1));
        checkUniqueInputs(TecTechRecipeMaps.condensateAssemblingRecipes, recipe);
        NaniteTier[] steps = recipe.getMetadata(GTRecipeConstants.NANITE_TIERS);
        FluidStack[] fluids = recipe.getMetadata(GTRecipeConstants.CONDENSATE_INPUT);
        require(
            recipe.mEUt == eut && recipe.mDuration == seconds * 20
                && recipe.mInputs.length == 16
                && steps.length == recipe.mInputs.length
                && Arrays.stream(steps)
                    .mapToInt(NaniteTier::getTier)
                    .max()
                    .orElse(0) == maxTier
                && fluids.length == 4,
            target + " BEC inputs");
        checkControllerParts(target, recipe.mInputs, required);
        require(GTUtility.areStacksEqual(recipe.mInputs[0], ItemList.Casing_UMV.get(1)), target + " casing tier");
        for (FluidStack fluid : fluids) {
            require(
                !fluid.isFluidEqual(CondensateType.QuarkGluonPlasma.getEntangled(1000)),
                "collider cannot require its own plasma");
            require(
                TecTechRecipeMaps.condensateGeneratorRecipes.getAllRecipes()
                    .stream()
                    .anyMatch(
                        r -> r.mEnabled && r.mEUt <= eut
                            && Arrays.stream(r.mFluidOutputs)
                                .anyMatch(
                                    f -> f.isFluidEqual(fluid) && fluid.amount > 0 && fluid.amount % f.amount == 0)),
                target + " condensate source for "
                    + fluid.getFluid()
                        .getName());
        }
    }

    private static ItemStack[] stockedItems(GTRecipe recipe) {
        ItemStack[] items = Arrays.stream(recipe.mInputs)
            .map(ItemStack::copy)
            .toArray(ItemStack[]::new);
        for (ItemStack item : items) if (item.stackSize == 0) item.stackSize = 1;
        return items;
    }

    // Ignore amounts to catch subsets even when a single batch would not fill the competing recipe.
    private static void checkUniqueInputs(RecipeMap<?> map, GTRecipe target) {
        GTRecipe[] matches = map.findRecipeQuery()
            .items(stockedItems(target))
            .fluids(target.mFluidInputs)
            .dontCheckStackSizes(true)
            .findAll()
            .toArray(GTRecipe[]::new);
        if (matches.length == 1 && matches[0] == target) return;
        String[] fluids = Arrays.stream(target.mFluidOutputs)
            .map(
                f -> f.getFluid()
                    .getName())
            .toArray(String[]::new);
        throw new AssertionError(
            map.unlocalizedName + " found "
                + matches.length
                + " matches for "
                + Arrays.toString(target.mOutputs)
                + " "
                + Arrays.toString(fluids));
    }

    private static void checkUniqueOutput(RecipeMap<?> map, ItemStack expected) {
        checkUniqueInputs(map, checkOutput(map, expected));
    }

    private static void checkRouting() {
        for (RecipeMap<?> map : new RecipeMap<?>[] { Recipemaps.HYPEROLOGY_REACTOR,
            Recipemaps.LARGE_HYPEROLOGY_REACTOR }) {
            for (GTRecipe target : map.getAllRecipes()) {
                if (target.mEnabled && !target.mFakeRecipe) checkUniqueInputs(map, target);
            }
        }
        for (OrePrefixes tool : new OrePrefixes[] { OrePrefixes.toolHeadBuzzSaw, OrePrefixes.toolHeadChainsaw,
            OrePrefixes.toolHeadWrench })
            checkUniqueOutput(RecipeMaps.assemblerRecipes, GTOreDictUnificator.get(tool, OTHMaterials.Polymethane, 1));
        for (RecipeMap<?> map : new RecipeMap<?>[] { RecipeMaps.mixerRecipes, RecipeMaps.mixerNonCellRecipes }) {
            checkUniqueOutput(map, BWMaterials.GadoliniumBerylliumAlloy.get(OrePrefixes.dust, 2));
            checkUniqueOutput(map, BWMaterials.NiobiumTitaniumMagnesiumAlloy.get(OrePrefixes.dust, 3));
        }
        checkUniqueOutput(
            RecipeMaps.multiblockChemicalReactorRecipes,
            BWMaterials.AnhydrousAntimonySuperchloride.get(OrePrefixes.dust, 1));
        checkUniqueOutput(
            RecipeMaps.multiblockChemicalReactorRecipes,
            BWMaterials.AmorphousAntimony.get(OrePrefixes.dust, 10));
        checkUniqueOutput(RecipeMaps.vacuumFreezerRecipes, BWMaterials.AntimonyDiamond.get(OrePrefixes.gem, 10));
        checkUniqueOutput(
            RecipeMaps.vacuumFreezerRecipes,
            BWMaterials.PlutoniumAntimonyAlloy.get(OrePrefixes.ingotHot, 251));
        checkUniqueOutput(RecipeMaps.blastFurnaceRecipes, BWMaterials.PlutoniumAntimonyAlloy.get(OrePrefixes.ingot, 1));
    }

    private static void checkAcidRouting(GTRecipe crystal) {
        RecipeMap<?> large = Recipemaps.LARGE_HYPEROLOGY_REACTOR;
        FluidStack acid = OTHMaterials.HCl10.getFluid(1000);
        GTRecipe small = Recipemaps.HYPEROLOGY_REACTOR.findRecipeQuery()
            .items(Materials.Sulfur.getDust(1), Materials.Boron.getDust(1))
            .fluids(acid)
            .find();
        ItemStack selector = GTUtility.copyAmount(1, GTUtility.getIntegratedCircuit(10));
        GTRecipe concentrate = large.findRecipeQuery()
            .items(selector)
            .fluids(acid)
            .find();
        for (GTRecipe recipe : new GTRecipe[] { small, concentrate }) {
            require(
                recipe != null && recipe.mFluidOutputs[0].isFluidStackIdentical(OTHMaterials.HCl100.getFluid(100))
                    && recipe.mDuration == 40
                    && recipe.mSpecialValue == 10,
                "HCl10 concentration");
        }
        require(
            concentrate.isRecipeInputEqual(true, new FluidStack[] { acid.copy() }, selector) && selector.stackSize == 1,
            "concentration consumes circuit");
        require(
            large.findRecipeQuery()
                .cachedRecipe(concentrate)
                .fluids(acid)
                .find() == null,
            "early acid delivery started concentration");
        ItemStack[] items = stockedItems(crystal);
        require(
            large.findRecipeQuery()
                .cachedRecipe(concentrate)
                .items(items)
                .fluids(acid)
                .find() == null,
            "missing fluorine started concentration");
        for (int liters : new int[] { 51, 999, 1000, 64000 }) {
            FluidStack[] fluids = { Materials.Fluorine.getGas(8000), OTHMaterials.HCl10.getFluid(liters) };
            require(
                large.findRecipeQuery()
                    .cachedRecipe(concentrate)
                    .items(items)
                    .fluids(fluids)
                    .find() == crystal,
                "cached concentration stole " + liters + " L from Sb8");
        }
    }

    private static void checkCollisions() {
        require(HyperologyCollision.ALL.length == 17, "collision recipe count");
        require(
            HyperologyCollision.LOG_EXPERIMENTS == 8
                && HyperologyCollision.RANDOMNESS_UXV.rp * 8 == RecipesHyperologyStar.processes(StarPart.OBSERVE)
                    .get(0).rp,
            "eight UXV experiments fund one observation");
        require(
            RecipesHyperologyStar.map(StarPart.COLLIDE)
                .getAllRecipes()
                .size() == 2,
            "experiment NEI count");
        for (Process p : RecipesHyperologyStar.processes(StarPart.COLLIDE)) {
            HyperologyCollision mode = p.experiment;
            boolean high = mode == HyperologyCollision.RANDOMNESS_UXV;
            require(
                mode.rp == (high ? 52_480_000L : 3_280_000L) && mode.rp == mode.trials * 25_625L
                    && mode.bs == (high ? 51_000_000 : 5_100_000)
                    && mode.bn == mode.bs
                    && mode.rate == (high ? 510_000 : 51_000)
                    && mode.gev == (high ? 5100 : 510)
                    && mode.eu == (high ? 40_265_318_400L : 10_066_329_600L)
                    && p.recipe.mFakeRecipe
                    && p.euPerTick * p.recipe.mDuration == mode.eu
                    && p.bs == mode.bs
                    && p.bn == mode.bn
                    && RecipesHyperologyStar.describe(p.recipe)
                        .size() == 2,
                "experiment price and NEI " + mode);
        }
        for (HyperologyCollision mode : HyperologyCollision.ALL) {
            float energy = mode.gev * 1000000f;
            int proton = gtnhlanth.common.beamline.Particle.PROTON.getId();
            int electron = gtnhlanth.common.beamline.Particle.ELECTRON.getId();
            require(
                mode.accepts(new BeamInformation(energy, mode.rate, proton, 100))
                    && !mode.accepts(new BeamInformation(energy, mode.rate - 1, proton, 100))
                    && !mode.accepts(new BeamInformation(energy, mode.rate, proton, 99))
                    && !mode.accepts(new BeamInformation(energy - 1000, mode.rate, proton, 100))
                    && !mode.accepts(new BeamInformation(energy, mode.rate, electron, 100)),
                mode.name());
            require(
                mode.eu > 0 && (mode.amount > 0) != (mode.rp > 0)
                    && (mode.second == null) == (mode.secondAmount == 0)
                    && HyperologyCollision.saved(mode.name()) == mode,
                "collision data " + mode);
        }
        require(gregtech.api.enums.Materials.QuarkGluonPlasma.getFluid(1000) != null, "plasma fluid");
    }

    private static void checkController(StarPart part, int id) {
        OTEHyperologyPart<?> controller = (OTEHyperologyPart<?>) GregTechAPI.METATILEENTITIES[id];
        require(
            controller != null && controller.part == part
                && controller.getStructureDefinition()
                    .getStructureFor("main").length > 0,
            part.name());
        StructureDefinition<?> definition = (StructureDefinition<?>) controller.getStructureDefinition();
        IStructureElement.BlocksToPlace trim = definition.getElements()
            .get('J')
            .getBlocksToPlace(null, null, 0, 0, 0, null, null);
        require(
            trim != null && trim.getPredicate()
                .test(DivineAntimonyCrownCasing.get(1))
                && !trim.getPredicate().test(MicrocosmControl.get(1))
                && !trim.getPredicate()
                    .test(Casings.LaserContainmentCasing.toStack(1)),
            part + " crown casing placement");
    }

    private static GTRecipe checkOutput(RecipeMap<?> map, ItemStack expected) {
        return map.getAllRecipes()
            .stream()
            .filter(r -> r.mEnabled && !r.mFakeRecipe && contains(r.mOutputs, expected))
            .findFirst()
            .orElseThrow(() -> new AssertionError("No route in " + map.unlocalizedName + " for " + expected));
    }

    private static boolean contains(ItemStack[] stacks, ItemStack item) {
        return Arrays.stream(stacks)
            .anyMatch(stack -> GTUtility.areStacksEqual(item, stack) && stack.stackSize >= item.stackSize);
    }

    private static void checkAllotropes() {
        ItemStack crown = BWMaterials.CrownAntimony.get(OrePrefixes.gem, 8);
        ItemStack gold = BWMaterials.ElectricGold.get(OrePrefixes.ingot, 8);
        require(crown.getItemDamage() == 12349 && gold.getItemDamage() == 12350, "BW allotrope IDs");
        require(
            BWMaterials.ElectricGold.getMolten(144) != null
                && BWMaterials.ElectricGold.get(OrePrefixes.plate, 1) != null,
            "Electric Gold forms");
        ItemStack annihilator = LagrangeAnnihilator.get(1);
        require(
            GTRecipe.RecipeAssemblyLine.sAssemblylineRecipes.stream()
                .anyMatch(r -> annihilator.isItemEqual(r.mOutput)),
            "Nullity source in assembly line");
        GTRecipe crystal = checkOutput(Recipemaps.LARGE_HYPEROLOGY_REACTOR, crown);
        checkAcidRouting(crystal);
        GTRecipe metal = checkOutput(Recipemaps.LARGE_HYPEROLOGY_REACTOR, gold);
        for (GTRecipe recipe : new GTRecipe[] { crystal, metal }) {
            require(recipe.mEUt == TierEU.RECIPE_UHV && recipe.mSpecialValue == 5100, "pre-star field gate");
        }
        require(
            contains(crystal.mInputs, BWMaterials.AmorphousAntimony.get(OrePrefixes.dust, 64))
                && contains(crystal.mInputs, GTUtility.getIntegratedCircuit(8))
                && crystal.mFluidInputs[0].isFluidStackIdentical(Materials.Fluorine.getGas(8000))
                && crystal.mFluidInputs[1].isFluidStackIdentical(OTHMaterials.HCl10.getFluid(51)),
            "Sb8 source");
        require(
            contains(metal.mInputs, BWMaterials.CrownAntimony.get(OrePrefixes.gem, 1))
                && contains(metal.mInputs, GTUtility.getIntegratedCircuit(7))
                && metal.mFluidInputs[0].isFluidStackIdentical(Materials.Helium.getGas(1000))
                && metal.mFluidOutputs[0].isFluidStackIdentical(WerkstoffLoader.LiquidHelium.getFluidOrGas(1000)),
            "Electric Gold cooling");
        checkMiscCasings(crown);
        checkLogProduction();
    }

    private static void checkLegacyStack(String name, ItemStack expected) {
        Block legacy = GameRegistry.findBlock(OTHTechnology.MODID, name);
        require(legacy != null, "missing legacy mapping " + name);
        ItemStack old = new ItemStack(legacy, 37, 0).setStackDisplayName("legacy");
        ItemStack restored = ItemStack.loadItemStackFromNBT(old.writeToNBT(new NBTTagCompound()));
        require(
            expected.isItemEqual(restored) && restored.stackSize == old.stackSize
                && ItemStack.areItemStackTagsEqual(old, restored),
            "legacy stack conversion " + name);
    }

    private static void checkMiscCasings(ItemStack crown) {
        require(
            GameRegistry.findBlock(OTHTechnology.MODID, "miscCasings") == BlockMiscCasings.INSTANCE,
            "misc casing registry name");
        ItemStack casing = new ItemStack(BlockMiscCasings.INSTANCE, 32, 0);
        ItemStack control = new ItemStack(BlockMiscCasings.INSTANCE, 16, 1);
        require(
            control.isItemEqual(MicrocosmControl.get(1)) && "tile.microcosmControl".equals(control.getUnlocalizedName())
                && !control.isItemEqual(casing),
            "microcosm control identity");
        OTEMicrocosmCabinet cabinet = (OTEMicrocosmCabinet) GregTechAPI.METATILEENTITIES[23625];
        StructureDefinition<?> definition = (StructureDefinition<?>) cabinet.getStructureDefinition();
        IStructureElement.BlocksToPlace frame = definition.getElements()
            .get('@').getBlocksToPlace(null, null, 0, 0, 0, null, null);
        require(frame != null && frame.getPredicate().test(control) && !frame.getPredicate().test(casing),
            "microcosm control placement");
        require(
            GTRecipe.RecipeAssemblyLine.sAssemblylineRecipes.stream()
                .filter(r -> control.isItemEqual(r.mOutput) && r.mOutput.stackSize == 16)
                .count() == 1,
            "microcosm control assembly line");
        for (int meta = 0; meta <= 1; meta++) {
            require(
                GregTechAPI.isMachineBlock(BlockMiscCasings.INSTANCE, meta)
                    && casing.getItem().getMetadata(meta) == meta
                    && BlockMiscCasings.INSTANCE.damageDropped(meta) == meta,
                "misc casing metadata " + meta);
        }
        require(
            casing.isItemEqual(DivineAntimonyCrownCasing.get(1))
                && "tile.divineAntimonyCrownCasing".equals(casing.getUnlocalizedName()),
            "crown casing identity");
        GTRecipe trim = checkOutput(RecipeMaps.assemblerRecipes, casing);
        require(
            trim.mEUt == TierEU.RECIPE_UHV && trim.mDuration == 100
                && contains(trim.mInputs, Casings.LaserContainmentCasing.toStack(32))
                && contains(trim.mInputs, crown)
                && contains(trim.mInputs, GadoliniumBerylliumCasing.get(4))
                && trim.mFluidInputs[0].isFluidStackIdentical(BWMaterials.ExcitedAntimony.getFluidOrGas(510)),
            "UHV crown casing assembly");
    }

    private static void checkLogProduction() {
        Process synthesis = RecipesHyperologyStar.processes(StarPart.POLYMERIZE)
            .get(0);
        Process observation = RecipesHyperologyStar.processes(StarPart.OBSERVE)
            .get(0);
        GTRecipe polymerize = synthesis.recipe;
        GTRecipe observe = observation.recipe;
        require(
            synthesis.amps == 16 && synthesis.euPerTick == 8053063680L
                && polymerize.mDuration == 200
                && synthesis.bn == 51000000
                && synthesis.bs == 0
                && observation.amps == 64
                && observation.euPerTick == 32212254720L
                && observe.mDuration == 100
                && observation.bs == 51000000
                && observation.bn == 0,
            "log0 power and field gates");
        require(
            RecipesHyperologyStar.map(StarPart.POLYMERIZE) != RecipesHyperologyStar.map(StarPart.OBSERVE)
                && polymerize.mFluidOutputs[0].isFluidStackIdentical(OTHMaterials.DeGunmu.getFluid(9216))
                && observe.mFluidInputs[0].isFluidStackIdentical(polymerize.mFluidOutputs[0])
                && observe.mFluidInputs[1].isFluidStackIdentical(Materials.SpaceTime.getMolten(2304))
                && observe.mFluidInputs[2].isFluidStackIdentical(Materials.Eternity.getMolten(1152))
                && observe.mFluidOutputs[0].isFluidStackIdentical(OTHMaterials.Gunmu.getMolten(9216)),
            "log0 handoff");
        require(
            polymerize.mInputs.length == 4 && polymerize.mFluidInputs.length == 4
                && observe.mFluidInputs.length == 3
                && contains(polymerize.mInputs, LogPrecursor.get(4))
                && contains(polymerize.mInputs, BWMaterials.ElectricGold.get(OrePrefixes.ingot, 64))
                && polymerize.mFluidInputs[0].isFluidStackIdentical(OTHMaterials.Polymethane.getMolten(147456))
                && polymerize.mFluidInputs[1].isFluidStackIdentical(BWMaterials.ExcitedAntimony.getFluidOrGas(51000))
                && polymerize.mFluidInputs[2].isFluidStackIdentical(new FluidStack(BlackSunFluids.voidFluid(), 73728))
                && polymerize.mFluidInputs[3]
                    .isFluidStackIdentical(Materials.QuarkGluonPlasma.getFluid(HyperologyCollision.PLASMA.amount)),
            "log0 feedstocks and collider handoff");
        for (GTRecipe recipe : new GTRecipe[] { polymerize, observe }) {
            ItemStack[] items = stockedItems(recipe);
            FluidStack[] fluids = Arrays.stream(recipe.mFluidInputs)
                .map(FluidStack::copy)
                .toArray(FluidStack[]::new);
            for (ItemStack item : items) {
                item.stackSize--;
                require(recipe.maxParallelCalculatedByInputs(1, fluids, items) < 1, "log0 short item");
                item.stackSize++;
            }
            for (FluidStack fluid : fluids) {
                fluid.amount--;
                require(recipe.maxParallelCalculatedByInputs(1, fluids, items) < 1, "log0 short fluid");
                fluid.amount++;
            }
        }
    }

    private static void checkParticles() {
        ItemStack[] icons = { Particle.getBaseParticle(Particle.PROTON), Particle.getBaseParticle(Particle.NEUTRON),
            Particle.getBaseParticle(Particle.ELECTRON) };
        for (int i = 0; i < icons.length; i++) {
            require(icons[i] != null && icons[i].getItem() != null, "missing particle icon " + i);
            for (int k = 0; k < i; k++)
                require(!GTUtility.areStacksEqual(icons[i], icons[k]), "duplicate particle icons");
        }
        List<Process> split = RecipesHyperologyStar.processes(StarPart.SPLIT);
        List<Process> build = RecipesHyperologyStar.processes(StarPart.BUILD);
        Set<String> keys = new HashSet<>();
        Set<Integer> numbers = new HashSet<>();
        int liquids = 0;
        for (int i = 0; i < split.size(); i++) {
            Process source = split.get(i), target = build.get(i);
            String key = source.key;
            HyperologyElement.valueOf(key);
            int separator = key.indexOf('_');
            Element element = Element.valueOf(separator < 0 ? key : key.substring(0, separator));
            int z = (int) element.getProtons();
            numbers.add(z);
            require(keys.add(key) && z >= 1 && z <= 118, "invalid target " + key);
            require(
                key.equals(target.key) && source.pairs == z * HyperologyLedger.UNIT
                    && source.neutrons >= 0
                    && source.neutrons % HyperologyLedger.UNIT == 0
                    && source.pairs == -target.pairs
                    && source.neutrons == -target.neutrons
                    && source.recipe.mDuration == 20
                    && source.recipe.mEUt > 0
                    && source.bs == 5100
                    && target.recipe.mDuration == 40
                    && target.bs == HyperologyLedger.field(target.tier),
                key + " particle round trip");
            if (separator > 0) require(
                source.pairs + source.neutrons == Long.parseLong(key.substring(separator + 1)) * HyperologyLedger.UNIT,
                key + " isotope");
            if (key.equals("Fe")) require(
                source.neutrons == 30000000L && source.recipe.mEUt == 402712126
                    && GTUtility.areStacksEqual(source.recipe.mInputs[0], Materials.Iron.getDust(1)),
                "iron-56");
            if (key.equals("Nb")) require(source.neutrons == 52000000L, "niobium-93");
            if (key.equals("Pu")) require(source.neutrons == 145000000L, "plutonium-239");
            GTRecipe in = source.recipe, out = target.recipe;
            require(
                in.mInputs.length + in.mFluidInputs.length == 1 && out.mOutputs.length + out.mFluidOutputs.length == 1,
                key + " single form");
            if (in.mInputs.length == 1) {
                require(
                    in.mInputs[0].stackSize == 1 && out.mOutputs[0].stackSize == 1
                        && GTUtility.areStacksEqual(in.mInputs[0], out.mOutputs[0]),
                    key + " dust");
            } else {
                liquids++;
                require(
                    in.mFluidInputs[0].amount == 1000 && out.mFluidOutputs[0].amount == 1000
                        && in.mFluidInputs[0].isFluidEqual(out.mFluidOutputs[0]),
                    key + " fluid");
            }
        }
        Set<Integer> missing = new HashSet<>(
            Arrays.asList(85, 89, 97, 99, 101, 102, 103, 104, 106, 107, 108, 109, 110, 111, 112, 113, 115, 116, 117));
        if (!Loader.isModLoaded("TwistSpaceTechnology")) missing.add(105);
        for (int z = 1; z <= 118; z++) require(numbers.contains(z) != missing.contains(z), "element coverage Z=" + z);
        require(liquids == 17, "fluid coverage " + liquids);
        for (String key : "D T He_3 Li_7 Ra_226 Th_232 Th_234 Pa_233 U_232 U_233 U_235 Np_238 Np_239 Pu_238 Pu_241"
            .split(" ")) require(keys.contains(key), "missing " + key);
        for (int i = 0; i < 2; i++) {
            Process conversion = build.get(split.size() + i);
            require(
                conversion.pairs == (i == 0 ? -1 : 1) * HyperologyLedger.UNIT
                    && conversion.neutrons == -conversion.pairs,
                "particle conversion");
        }
        require(
            RecipesHyperologyStar.processes(StarPart.REACT)
                .get(0).pairs == -5100000000L,
            "infinity price");
    }

    private static void checkProcesses(StarPart part, int expected) {
        RecipeMap<?> pool = RecipesHyperologyStar.map(part);
        require(pool.getFrontend() instanceof HyperologyStarFrontend, part + " NEI frontend");
        require(
            pool.getAllRecipes()
                .size() == expected,
            part + " NEI recipe count");
        for (GTRecipe entry : pool.getAllRecipes()) {
            Process p = RecipesHyperologyStar.details(entry);
            require(p != null && p.recipe == entry, part + " NEI process identity");
            int inputs = entry.mInputs.length + entry.mFluidInputs.length;
            int outputs = entry.mOutputs.length + entry.mFluidOutputs.length;
            StarRecipeLayout layout = StarRecipeLayout.select(part, p.pairs, p.neutrons, inputs, outputs);
            if (part == StarPart.REACT && (p.pairs != 0 || p.neutrons != 0))
                require((inputs == 3 || inputs == 5) && outputs == 1, p.key + " particle slots");
            if (part == StarPart.BUILD && outputs == 0) {
                require(
                    layout == (p.pairs < 0 ? StarRecipeLayout.COMBINE : StarRecipeLayout.DECAY),
                    "NEI conversion direction");
            }
        }
        List<Process> processes = RecipesHyperologyStar.processes(part);
        require(processes.size() == expected, part + " registered " + processes.size() + " of " + expected);
        for (Process p : processes) {
            GTRecipe r = p.recipe;
            if (!part.logModule()) require(p.amps == 1 && p.euPerTick == r.mEUt, p.key + " single amp");
            require(p.rp == (part == StarPart.OBSERVE ? 419_840_000 : 0), p.key + " RP cost");
            require(
                r.mFakeRecipe && RecipesHyperologyStar.describe(r)
                    .size() == (p.bs > 0 ? 1 : 0) + (p.bn > 0 ? 1 : 0) + (p.rp > 0 ? 1 : 0),
                p.key + " unsafe map or missing field requirement");
            ItemStack[] items = stockedItems(r);
            // The constructor selects by GUI. Other modules take the first affordable match.
            if (part != StarPart.BUILD) {
                for (Process other : processes) {
                    if (other != p && other.recipe.isRecipeInputEqual(false, true, r.mFluidInputs, items))
                        throw new AssertionError(part + " " + other.key + " can consume inputs for " + p.key);
                }
            }
            FluidStack[] fluids = Arrays.stream(r.mFluidInputs)
                .map(FluidStack::copy)
                .toArray(FluidStack[]::new);
            require(r.maxParallelCalculatedByInputs(1, fluids, items) == 1, p.key + " input matching");
            r.consumeInput(1, fluids, items);
            for (int i = 0; i < items.length; i++)
                require(items[i].stackSize == (r.mInputs[i].stackSize == 0 ? 1 : 0), p.key + " item consumption");
            for (FluidStack fluid : fluids) require(fluid.amount == 0, p.key + " fluid consumption");
        }
    }

    private static void require(boolean valid, String message) {
        if (!valid) throw new AssertionError(message);
    }
}
