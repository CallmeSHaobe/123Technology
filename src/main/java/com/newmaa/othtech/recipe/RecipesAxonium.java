package com.newmaa.othtech.recipe;

import static gregtech.api.util.GTRecipeConstants.ADDITIVE_AMOUNT;
import static gregtech.api.util.GTRecipeConstants.BlastFurnaceWithGas;
import static gregtech.api.util.GTRecipeConstants.COIL_HEAT;
import static gregtech.api.util.GTRecipeConstants.FOG_PLASMA_MULTISTEP;
import static gregtech.api.util.GTRecipeConstants.FOG_PLASMA_TIER;
import static gregtech.api.util.GTRecipeConstants.FUSION_THRESHOLD;
import static gregtech.api.util.GTRecipeConstants.NANO_FORGE_TIER;

import net.minecraftforge.fluids.FluidStack;

import com.newmaa.othtech.common.OTHItemList;
import com.newmaa.othtech.common.materials.OTHMaterials;

import goodgenerator.items.GGMaterial;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.TierEU;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.BlastFurnaceGasStat;
import gregtech.api.util.GTRecipeBuilder;
import gregtech.api.util.GTUtility;
import gtPlusPlus.core.material.MaterialsElements;
import tectech.recipe.TecTechRecipeMaps;

final class RecipesAxonium implements IRecipePool {

    @Override
    public void loadRecipes() {
        Materials alloy = OTHMaterials.OTHAxonisAlloy;
        Materials axonium = OTHMaterials.OTHAxonium;
        GTValues.RA.stdBuilder()
            .itemInputs(
                GTUtility.getIntegratedCircuit(6),
                MaterialsElements.STANDALONE.DRAGON_METAL.getDust(5),
                MaterialsElements.STANDALONE.HYPOGEN.getDust(3),
                Materials.Creon.getDust(2),
                Materials.Ichorium.getDust(1),
                Materials.Terbium.getDust(1),
                GGMaterial.shirabon.get(OrePrefixes.dust, 1))
            .fluidOutputs(alloy.getMolten(1728))
            .eut(TierEU.RECIPE_UMV)
            .duration(720 * 20)
            .addTo(RecipeMaps.alloyBlastSmelterRecipes);

        // MaterialFix uses ticks for the gas-assisted dust recipe, seconds for the smelter.
        GTValues.RA.stdBuilder()
            .itemInputs(alloy.getDust(1), GTUtility.getIntegratedCircuit(11))
            .itemOutputs(alloy.getIngots(1))
            .eut(TierEU.RECIPE_UMV)
            .duration((int) Math.ceil(720 / BlastFurnaceGasStat.Helium.recipeTimeMultiplier))
            .metadata(COIL_HEAT, 13200)
            .metadata(ADDITIVE_AMOUNT, 1000)
            .addTo(BlastFurnaceWithGas);

        GTValues.RA.stdBuilder()
            .fluidInputs(alloy.getMolten(144), Materials.Protomatter.getFluid(1000))
            .fluidOutputs(axonium.getMolten(144))
            .eut(TierEU.RECIPE_UEV)
            .duration(64)
            .metadata(FUSION_THRESHOLD, 6_000_000_000L)
            .addTo(RecipeMaps.fusionRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(axonium.getDust(1))
            .fluidOutputs(axonium.getMolten(144))
            .eut(TierEU.RECIPE_UHV)
            .duration(240)
            .addTo(RecipeMaps.fluidExtractionRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(GTUtility.getIntegratedCircuit(20))
            .fluidInputs(
                new FluidStack(MaterialsElements.STANDALONE.DRAGON_METAL.getPlasma(), 5000),
                new FluidStack(MaterialsElements.STANDALONE.HYPOGEN.getPlasma(), 3000),
                Materials.Creon.getPlasma(2000),
                Materials.Ichorium.getPlasma(1000),
                Materials.Terbium.getPlasma(1000),
                GGMaterial.shirabon.getMolten(1000),
                Materials.PrimordialMatter.getFluid(1000))
            .fluidOutputs(axonium.getPlasma(120000))
            .eut(TierEU.RECIPE_MAX)
            .duration(45 * 20)
            .addTo(RecipeMaps.transcendentPlasmaMixerRecipes);

        godforge(
            GTValues.RA.stdBuilder()
                .itemInputs(axonium.getDust(1)));
        godforge(
            GTValues.RA.stdBuilder()
                .fluidInputs(axonium.getMolten(144)));

        GTValues.RA.stdBuilder()
            .itemInputs(
                OTHItemList.YellowPeach.get(0),
                OTHItemList.dustSnAsM.get(0),
                axonium.getBlocks(8),
                OTHItemList.LeekBox.get(1),
                OTHItemList.dustIrOsSmM.get(4),
                OTHItemList.dustLookNEIM.get(16))
            .fluidInputs(
                Materials.UUMatter.getFluid(2_000_000),
                Materials.PhononMedium.getFluid(4000),
                Materials.Infinity.getPlasma(8000))
            .itemOutputs(axonium.getNanite(2))
            .metadata(NANO_FORGE_TIER, 3)
            .eut(TierEU.RECIPE_MAX)
            .duration(750 * 20)
            .addTo(RecipeMaps.nanoForgeRecipes);
    }

    private static void godforge(GTRecipeBuilder recipe) {
        recipe.fluidOutputs(OTHMaterials.OTHAxonium.getPlasma(144))
            .duration(25 * 20)
            .eut(TierEU.RECIPE_MAX)
            .metadata(FOG_PLASMA_MULTISTEP, false)
            .metadata(FOG_PLASMA_TIER, 2)
            .addTo(TecTechRecipeMaps.godforgePlasmaRecipes);
    }
}
