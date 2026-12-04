package com.newmaa.othtech.recipe;

import com.newmaa.othtech.common.OTHItemList;
import com.newmaa.othtech.common.blocks.antimonia.AntimoniaBlocks;
import com.newmaa.othtech.common.materials.BWLiquids;
import com.newmaa.othtech.common.materials.OTHMaterials;
import com.newmaa.othtech.utils.RecipeStacks;

import gregtech.api.enums.GTValues;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.TierEU;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTRecipeBuilder;

public class RecipesAntimonia implements IRecipePool {

    public void loadRecipes() {
        GTRecipeBuilder.builder()
            .itemInputs(OTHItemList.AntimoniaPlanetDust.get(48))
            .itemOutputs(
                GTOreDictUnificator.get(OrePrefixes.dust, Materials.Antimony, 27),
                GTOreDictUnificator.get(OrePrefixes.dust, Materials.Niobium, 18),
                GTOreDictUnificator.get(OrePrefixes.dust, Materials.Sulfur, 6),
                GTOreDictUnificator.get(OrePrefixes.dust, Materials.Boron, 4),
                GTOreDictUnificator.get(OrePrefixes.dust, Materials.Carbon, 16),
                GTOreDictUnificator.get(OrePrefixes.dust, Materials.Bismuth, 4))
            .fluidOutputs(
                BWLiquids.HCl10.getFluidOrGas(10000),
                BWLiquids.HCl100.getFluidOrGas(1000),
                BWLiquids.HCl1000.getFluidOrGas(100),
                BWLiquids.HCl10000.getFluidOrGas(10),
                BWLiquids.HCl100000.getFluidOrGas(1))
            .outputChances(9980, 8800, 4400, 3200, 4200, 5000)
            .eut(250250)
            .duration(123 * 20)
            .addTo(RecipeMaps.centrifugeRecipes);
        GTRecipeBuilder.builder()
            .itemInputs(OTHItemList.AntimoniaPlanetDust.get(48))
            .itemOutputs(
                GTOreDictUnificator.get(OrePrefixes.dust, Materials.Antimony, 27),
                GTOreDictUnificator.get(OrePrefixes.dust, Materials.Niobium, 18),
                GTOreDictUnificator.get(OrePrefixes.dust, Materials.Sulfur, 6),
                GTOreDictUnificator.get(OrePrefixes.dust, Materials.Boron, 4),
                GTOreDictUnificator.get(OrePrefixes.dust, Materials.Carbon, 16),
                GTOreDictUnificator.get(OrePrefixes.dust, Materials.Bismuth, 4))
            .fluidOutputs(
                BWLiquids.HCl10.getFluidOrGas(10000),
                BWLiquids.HCl100.getFluidOrGas(1000),
                BWLiquids.HCl1000.getFluidOrGas(100),
                BWLiquids.HCl10000.getFluidOrGas(10),
                BWLiquids.HCl100000.getFluidOrGas(1))
            .outputChances(9980, 8800, 4400, 3200, 4200, 5000)
            .eut(250250)
            .duration(123 * 20)
            .addTo(RecipeMaps.centrifugeNonCellRecipes);
        GTValues.RA.stdBuilder()
            .itemInputsUnsafe(RecipeStacks.exact(1, AntimoniaBlocks.antimoniaBlockDirt, 0))
            .itemOutputs(
                OTHItemList.AntimoniaPlanetDust.get(1),
                GTOreDictUnificator.get(OrePrefixes.dust, Materials.Antimony, 3))
            .outputChances(10000, 3333)
            .eut(250)
            .duration(100)
            .addTo(RecipeMaps.maceratorRecipes);
        GTValues.RA.stdBuilder()
            .itemInputsUnsafe(RecipeStacks.exact(1, AntimoniaBlocks.antimoniaBlockGrass, 0))
            .itemOutputs(
                OTHItemList.AntimoniaPlanetDust.get(1),
                GTOreDictUnificator.get(OrePrefixes.dust, Materials.Antimony, 3))
            .outputChances(10000, 3333)
            .eut(250)
            .duration(100)
            .addTo(RecipeMaps.maceratorRecipes);
        GTValues.RA.stdBuilder()
            .itemInputsUnsafe(RecipeStacks.exact(1, AntimoniaBlocks.antimoniaBlockStone, 0))
            .itemOutputs(
                OTHItemList.AntimoniaPlanetDust.get(1),
                GTOreDictUnificator.get(OrePrefixes.dust, Materials.Antimony, 3))
            .outputChances(10000, 3333)
            .eut(250)
            .duration(100)
            .addTo(RecipeMaps.maceratorRecipes);
        GTValues.RA.stdBuilder()
            .itemInputsUnsafe(RecipeStacks.exact(1, AntimoniaBlocks.antimoniaBlockSand, 0))
            .itemOutputs(
                OTHItemList.AntimoniaPlanetDust.get(1),
                GTOreDictUnificator.get(OrePrefixes.dust, Materials.Antimony, 3))
            .outputChances(10000, 3333)
            .eut(250)
            .duration(100)
            .addTo(RecipeMaps.maceratorRecipes);
        // distillation
        GTRecipeBuilder.builder()
            .fluidInputs(Materials.HydrochloricAcid.getFluid(1000))
            .fluidOutputs(OTHMaterials.HCl10.getFluid(100))
            .eut(TierEU.RECIPE_HV)
            .duration(3 * GTRecipeBuilder.SECONDS)
            .addTo(RecipeMaps.distillationTowerRecipes);
        GTRecipeBuilder.builder()
            .fluidInputs(OTHMaterials.HCl10.getFluid(1000))
            .fluidOutputs(OTHMaterials.HCl100.getFluid(100))
            .eut(TierEU.RECIPE_EV)
            .duration(6 * GTRecipeBuilder.SECONDS)
            .addTo(RecipeMaps.distillationTowerRecipes);
        GTRecipeBuilder.builder()
            .fluidInputs(OTHMaterials.HCl100.getFluid(1000))
            .fluidOutputs(OTHMaterials.HCl1000.getFluid(100))
            .eut(TierEU.RECIPE_IV)
            .duration(12 * GTRecipeBuilder.SECONDS)
            .addTo(RecipeMaps.distillationTowerRecipes);
        GTRecipeBuilder.builder()
            .fluidInputs(OTHMaterials.HCl1000.getFluid(1000))
            .fluidOutputs(OTHMaterials.HCl10000.getFluid(100))
            .eut(TierEU.RECIPE_LuV)
            .duration(15 * GTRecipeBuilder.SECONDS)
            .addTo(RecipeMaps.distillationTowerRecipes);
        GTRecipeBuilder.builder()
            .fluidInputs(OTHMaterials.HCl10000.getFluid(1000))
            .fluidOutputs(OTHMaterials.HCl100000.getFluid(100))
            .eut(TierEU.RECIPE_ZPM)
            .duration(18 * GTRecipeBuilder.SECONDS)
            .addTo(RecipeMaps.distillationTowerRecipes);
    }
}
