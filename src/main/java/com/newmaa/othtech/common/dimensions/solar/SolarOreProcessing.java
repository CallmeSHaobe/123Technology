package com.newmaa.othtech.common.dimensions.solar;

import static gregtech.api.util.GTRecipeBuilder.SECONDS;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

import com.newmaa.othtech.OTHTechnology;

import gregtech.api.enums.GTValues;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.TierEU;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTUtility;

/** Explicit GT milling and washing for the two solar ores excluded from automatic ore processing. */
final class SolarOreProcessing {

    private SolarOreProcessing() {}

    static void prepare(Block ore, Materials material) {
        if (material == null) {
            OTHTechnology.LOG.warn("Skipping ore preparation for {}: missing material", ore);
            return;
        }
        ItemStack crushed = GTOreDictUnificator.get(OrePrefixes.crushed, material, 1);
        ItemStack purified = GTOreDictUnificator.get(OrePrefixes.crushedPurified, material, 1);
        if (!GTUtility.isStackValid(crushed) || !GTUtility.isStackValid(purified)) {
            OTHTechnology.LOG.warn("Skipping {} ore preparation: missing crushed or purified ore", material);
            return;
        }

        // Both silk-touched blocks and raw drops give two portions. Extra dust would bypass crystal sifting.
        crush(ore == null ? null : new ItemStack(ore), crushed, material, "ore block");
        crush(GTOreDictUnificator.get(OrePrefixes.rawOre, material, 1), crushed, material, "raw ore");

        FluidStack water = Materials.Water.getFluid(1000);
        if (GTUtility.isStackValid(water)) {
            wash(crushed, purified, water, 25 * SECONDS);
        } else {
            OTHTechnology.LOG.warn("Skipping {} ore washing: missing water", material);
        }

        // Both integrated ore factories query the distilled-water route. GT's helper can fall back to water.
        FluidStack distilled = GTModHandler.getDistilledWater(200);
        if (GTUtility.isStackValid(distilled) && !distilled.isFluidEqual(water)) {
            wash(crushed, purified, distilled, 15 * SECONDS);
        } else {
            OTHTechnology.LOG.warn("Skipping {} distilled ore washing: missing distilled water", material);
        }
    }

    private static void crush(ItemStack input, ItemStack crushed, Materials material, String form) {
        if (!GTUtility.isStackValid(input)) {
            OTHTechnology.LOG.warn("Skipping {} milling: missing {}", material, form);
            return;
        }
        GTValues.RA.stdBuilder()
            .itemInputs(input)
            .itemOutputs(GTUtility.copyAmount(2, crushed))
            .duration(20 * SECONDS)
            .eut(2)
            .addTo(RecipeMaps.maceratorRecipes);
    }

    private static void wash(ItemStack crushed, ItemStack purified, FluidStack water, int duration) {
        GTValues.RA.stdBuilder()
            .itemInputs(crushed.copy())
            .fluidInputs(water)
            .itemOutputs(purified.copy())
            .duration(duration)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(RecipeMaps.oreWasherRecipes);
    }
}
