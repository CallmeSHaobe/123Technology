package com.newmaa.othtech.recipe;

import static com.newmaa.othtech.recipe.RecipesCircuit.getAstralArray;
import static gregtech.api.util.GTRecipeBuilder.SECONDS;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.dreammaster.item.NHItemList;
import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.common.OTHItemList;
import com.newmaa.othtech.common.blocks.deepseiko.DeepSeikoBlocks;
import com.newmaa.othtech.common.blocks.deepseiko.DeepSeikoCasingMeta;
import com.newmaa.othtech.common.materials.OTHEntangled;
import com.newmaa.othtech.utils.ExternalRecipeItems;
import com.newmaa.othtech.utils.RecipeStacks;

import gregtech.api.enums.CondensateType;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.Mods;
import gregtech.api.enums.NaniteTier;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.TierEU;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTRecipeConstants;
import gregtech.api.util.GTUtility;
import gregtech.api.util.recipe.Scanning;
import tectech.recipe.TecTechRecipeMaps;
import tectech.thing.CustomItemList;

public final class RecipesMicrocosmCabinet implements IRecipePool {

    private static final int COMPONENT_TICKS = 10_000 * SECONDS;

    @Override
    public void loadRecipes() {
        assemble(
            OTHItemList.MicrocosmInputHatch,
            FluidRegistry.getFluidStack("oth.blacksun.polar", 640_000),
            RecipeStacks.exact(64, ItemList.Hatch_Input_ME),
            getAstralArray(8),
            ExternalRecipeItems.aeFluidItem(1, ExternalRecipeItems.AeFluidItem.UNIVERSE_CELL),
            OTHItemList.EventHorizonConfluenceValve.get(64));
        assemble(
            OTHItemList.MicrocosmCellBus,
            FluidRegistry.getFluidStack("oth.blacksun.void", 640_000),
            OTHItemList.LagrangeStabilizer.get(64),
            getAstralArray(8),
            ExternalRecipeItems.aeItem(1, ExternalRecipeItems.AeItem.UNIVERSE_CELL),
            OTHItemList.GravitationalLensMatrix.get(64));
        controlBlock();
        controller();
    }

    private static void assemble(OTHItemList target, FluidStack fluid, ItemStack... inputs) {
        var output = target.get(1);
        if (!valid(target, output, inputs, fluid)) return;
        GTValues.RA.stdBuilder()
            .itemInputs(inputs)
            .fluidInputs(fluid)
            .itemOutputs(output)
            .duration(COMPONENT_TICKS)
            .eut(TierEU.RECIPE_UXV)
            .addTo(RecipeMaps.assemblerRecipes);
    }

    private static void controlBlock() {
        var bus = OTHItemList.MicrocosmCellBus.get(1);
        ItemStack[] inputs = { OTHItemList.MicrocosmInputHatch.get(1), bus,
            CustomItemList.Machine_Multi_EyeOfHarmony.get(4), OTHItemList.machineSingularityM.get(64),
            OTHItemList.PhaseConjugateCore.get(128), OTHItemList.PolarizationCoreUXV.get(1_024),
            OTHItemList.SpacetimePotentialGlass.get(16), getAstralArray(16), OTHItemList.glassSingularityM.get(64),
            OTHItemList.DeepSeiko.get(2), GTOreDictUnificator.get(OrePrefixes.frameGt, Materials.MagMatter, 64),
            GTUtility.copyAmountUnsafe(128, ItemList.LoadbearingDistributionCasing.get(1)),
            OTHItemList.SpacetimeCoolingCore.get(64), OTHItemList.HyperologyElectronGenerator.get(64),
            OTHItemList.SubspaceShieldCasing.get(16), OTHItemList.SolarPhaseSeparator.get(64) };
        FluidStack[] fluids = { FluidRegistry.getFluidStack("oth.blacksun.polar", 1_024_000),
            FluidRegistry.getFluidStack("oth.blacksun.superstable", 1_024_000),
            FluidRegistry.getFluidStack("oth.blacksun.void", 1_024_000), Materials.Universium.getMolten(14_400_000) };
        var output = OTHItemList.MicrocosmControl.get(16);
        if (!valid(OTHItemList.MicrocosmControl, output, inputs, fluids)) return;
        GTValues.RA.stdBuilder()
            .metadata(GTRecipeConstants.RESEARCH_ITEM, bus.copy())
            .metadata(GTRecipeConstants.SCANNING, new Scanning(120 * SECONDS, TierEU.UMV))
            .itemInputsUnsafe(inputs)
            .fluidInputs(fluids)
            .itemOutputs(output)
            .duration(COMPONENT_TICKS)
            .eut(TierEU.RECIPE_UXV)
            .addTo(GTRecipeConstants.AssemblyLine);
    }

    private static void controller() {
        // GT's normal copyAmount caps stacks at 64. Keep one stack per nanite step.
        ItemStack[] inputs = { GTUtility.copyAmountUnsafe(999, CustomItemList.Machine_Multi_EyeOfHarmony.get(1)),
            GTUtility.copyAmountUnsafe(1_024, GTModHandler.getModItem(Mods.SGCraft.ID, "sgCoreCrystal", 1)),
            GTUtility.copyAmountUnsafe(1_024, GTModHandler.getModItem(Mods.SGCraft.ID, "sgControllerCrystal", 1)),
            GTModHandler.getModItem(Mods.SGCraft.ID, "stargateRing", 64, 0),
            GTModHandler.getModItem(Mods.SGCraft.ID, "stargateRing", 64, 1),
            GTModHandler.getModItem(Mods.SGCraft.ID, "stargateBase", 64),
            GTModHandler.getModItem(Mods.SGCraft.ID, "stargateController", 4),
            GTUtility.copyAmountUnsafe(1_024, NHItemList.StargateShieldingFoil.get(1)), OTHItemList.FISH.get(64),
            GTUtility.copyAmountUnsafe(1_024, NHItemList.GatePlatePolychrome.get(1)), OTHItemList.resTransM.get(64),
            OTHItemList.transTransM.get(64),
            RecipeStacks.exact(64, DeepSeikoBlocks.dsCasing, DeepSeikoCasingMeta.CONDENSATE_ADAPTER),
            OTHItemList.ingotDogM.get(1_024), RecipeStacks.exact(64, OTHItemList.ComputeCenter.getItem(), 2),
            OTHItemList.induTransM.get(64) };
        NaniteTier[] tiers = { NaniteTier.MagMatter, NaniteTier.MagMatter, NaniteTier.Eternity, NaniteTier.Universium,
            NaniteTier.Universium, NaniteTier.Eternity, NaniteTier.MagMatter, NaniteTier.Eternity, NaniteTier.MagMatter,
            NaniteTier.MagMatter, NaniteTier.Eternity, NaniteTier.Universium, NaniteTier.Eternity,
            NaniteTier.BlackDwarf, NaniteTier.MagMatter, NaniteTier.Eternity };
        FluidStack[] condensates = { OTHEntangled.Void.getEntangled(14_400_000),
            OTHEntangled.Stars.getEntangled(14_400_000), CondensateType.MHDCSM.getEntangled(14_400_000),
            CondensateType.Eternity.getEntangled(14_400_000) };
        var output = OTHItemList.MicrocosmCabinet.get(1);
        if (!valid(OTHItemList.MicrocosmCabinet, output, inputs, condensates)) return;
        GTValues.RA.stdBuilder()
            .itemInputsUnsafe(inputs)
            .fluidInputs(condensates)
            .itemOutputs(output)
            .metadata(GTRecipeConstants.NANITE_TIERS, tiers)
            .duration(9_999_999 * SECONDS)
            .eut(TierEU.RECIPE_MAX)
            .addTo(TecTechRecipeMaps.condensateAssemblingRecipes);
    }

    private static boolean valid(OTHItemList target, ItemStack output, ItemStack[] inputs, FluidStack... fluids) {
        if (output == null || output.getItem() == null) {
            OTHTechnology.LOG.error("Skipping {}: missing output", target);
            return false;
        }
        for (int i = 0; i < inputs.length; i++) {
            if (inputs[i] == null || inputs[i].getItem() == null || inputs[i].stackSize <= 0) {
                OTHTechnology.LOG.error("Skipping {}: missing item input {}", target, i + 1);
                return false;
            }
        }
        for (int i = 0; i < fluids.length; i++) {
            if (fluids[i] == null || fluids[i].getFluid() == null || fluids[i].amount <= 0) {
                OTHTechnology.LOG.error("Skipping {}: missing fluid input {}", target, i + 1);
                return false;
            }
        }
        return true;
    }
}
