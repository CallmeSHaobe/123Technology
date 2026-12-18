package com.newmaa.othtech.recipe.solar;

import static gregtech.api.util.GTRecipeBuilder.INGOTS;
import static gregtech.api.util.GTRecipeBuilder.SECONDS;
import static gregtech.api.util.GTRecipeConstants.COIL_HEAT;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.common.dimensions.solar.SolarCoreLoader;
import com.newmaa.othtech.common.materials.OTHMaterials;

import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTUtility;

public final class RecipesSolaron {

    private RecipesSolaron() {}

    public static void load() {
        Materials solaron = OTHMaterials.Solaron;
        RecipesSolarOre.prepare(SolarCoreLoader.SOLAR_ORE, solaron);
        if (solaron == null) return;

        ItemStack purified = GTOreDictUnificator.get(OrePrefixes.crushedPurified, solaron, 1);
        ItemStack dust = solaron.getDust(1);
        if (!GTUtility.isStackValid(dust)) {
            OTHTechnology.LOG.warn("Skipping Solaron processing: missing Solaron dust");
            return;
        }
        if (GTUtility.isStackValid(purified)) {
            GTValues.RA.stdBuilder()
                .itemInputs(purified)
                .itemOutputs(dust.copy())
                .duration(20 * SECONDS)
                .eut(2)
                .addTo(RecipeMaps.maceratorRecipes);
        } else {
            OTHTechnology.LOG.warn("Skipping Solaron milling: missing purified ore");
        }

        // All fresh dust, including the Eye's output, passes through the same UMV heat gate.
        int eut = solaron.getProcessingMaterialTierEU();
        FluidStack molten = solaron.getMolten(INGOTS);
        if (!GTUtility.isStackValid(molten) || eut <= 0 || solaron.mBlastFurnaceTemp <= 0) {
            OTHTechnology.LOG
                .warn("Skipping Solaron metallurgy: missing molten Solaron, material tier or furnace heat");
            return;
        }
        GTValues.RA.stdBuilder()
            .itemInputs(dust)
            .circuit(1)
            .fluidOutputs(molten.copy())
            .duration(60 * SECONDS)
            .eut(eut)
            .metadata(COIL_HEAT, (int) solaron.mBlastFurnaceTemp)
            .addTo(RecipeMaps.blastFurnaceRecipes);

        ItemStack ingot = solaron.getIngots(1);
        ItemStack plate = solaron.getPlates(1);
        castAndRemelt(ItemList.Shape_Mold_Ingot, ingot, molten, eut);
        castAndRemelt(ItemList.Shape_Mold_Plate, plate, molten, eut);
        if (GTUtility.isStackValid(ingot) && GTUtility.isStackValid(plate)) {
            GTValues.RA.stdBuilder()
                .itemInputs(ingot.copy())
                .circuit(1)
                .itemOutputs(plate.copy())
                .duration(Math.max(1, solaron.getMass()))
                .eut(eut)
                .addTo(RecipeMaps.benderRecipes);
        }

        // NO_RECIPES keeps GT's automatic shaping routes off. All three parts use refined metal.
        long formingTicks = Math.max(1, 2L * solaron.getMass());
        ItemStack doublePlate = GTOreDictUnificator.get(OrePrefixes.plateDouble, solaron, 1);
        if (GTUtility.isStackValid(plate) && GTUtility.isStackValid(doublePlate)) {
            GTValues.RA.stdBuilder()
                .itemInputs(GTUtility.copyAmount(2, plate))
                .circuit(2)
                .itemOutputs(doublePlate)
                .duration(formingTicks)
                .eut(eut)
                .addTo(RecipeMaps.benderRecipes);
        } else {
            OTHTechnology.LOG.warn("Skipping Solaron double plate bending: missing plate or double plate");
        }

        ItemStack longRod = GTOreDictUnificator.get(OrePrefixes.stickLong, solaron, 1);
        cast(ItemList.Shape_Mold_Rod_Long, longRod, molten, 15 * SECONDS, eut);

        ItemStack bolts = GTOreDictUnificator.get(OrePrefixes.bolt, solaron, 8);
        ItemStack die = ItemList.Shape_Extruder_Bolt.hasBeenSet() ? ItemList.Shape_Extruder_Bolt.get(0) : null;
        if (GTUtility.isStackValid(ingot) && GTUtility.isStackValid(die) && GTUtility.isStackValid(bolts)) {
            GTValues.RA.stdBuilder()
                .itemInputs(ingot, die)
                .itemOutputs(bolts)
                .duration(formingTicks)
                .eut(eut)
                .addTo(RecipeMaps.extruderRecipes);
        } else {
            OTHTechnology.LOG.warn("Skipping Solaron bolt extrusion: missing ingot, bolt die or bolts");
        }
    }

    private static void castAndRemelt(ItemList mold, ItemStack product, FluidStack molten, int eut) {
        if (!GTUtility.isStackValid(product)) {
            OTHTechnology.LOG.warn("Skipping Solaron casting and remelting: missing product for {}", mold);
            return;
        }
        cast(mold, product, molten, 32, eut);

        // Only finished metal can return to the melt in the extractor.
        GTValues.RA.stdBuilder()
            .itemInputs(product.copy())
            .fluidOutputs(molten.copy())
            .duration(32)
            .eut(eut)
            .addTo(RecipeMaps.fluidExtractionRecipes);
    }

    private static void cast(ItemList mold, ItemStack product, FluidStack molten, int duration, int eut) {
        ItemStack shape = mold.hasBeenSet() ? mold.get(0) : null;
        if (!GTUtility.isStackValid(shape) || !GTUtility.isStackValid(product)) {
            OTHTechnology.LOG.warn("Skipping Solaron casting: missing {} or its product", mold);
            return;
        }
        GTValues.RA.stdBuilder()
            .itemInputs(shape)
            .fluidInputs(molten.copy())
            .itemOutputs(product.copy())
            .duration(duration)
            .eut(eut)
            .addTo(RecipeMaps.fluidSolidifierRecipes);
    }
}
