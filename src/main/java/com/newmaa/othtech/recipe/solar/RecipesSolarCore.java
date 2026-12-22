package com.newmaa.othtech.recipe.solar;

import static gregtech.api.util.GTRecipeBuilder.SECONDS;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.common.dimensions.solar.SolarCoreLoader;
import com.newmaa.othtech.common.materials.OTHMaterials;

import gregtech.api.enums.GTValues;
import gregtech.api.enums.Materials;
import gregtech.api.enums.TierEU;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipeBuilder;

public final class RecipesSolarCore {

    // flora order: bloom, moss, vine and branch. A lotus yields the same total split four ways.
    private static final String[] PLASMAS = { "plasma.celestialtungsten", "plasma.runite", "plasma.astraltitanium",
        "plasma.advancednitinol" };

    private RecipesSolarCore() {}

    public static void load(Block flora) {
        FluidStack[] split = new FluidStack[PLASMAS.length];
        boolean complete = true;
        for (int i = 0; i < PLASMAS.length; i++) {
            Fluid plasma = FluidRegistry.getFluid(PLASMAS[i]);
            if (plasma == null) {
                OTHTechnology.LOG.warn("Skipping solar extraction and lotus centrifuging: missing {}", PLASMAS[i]);
                complete = false;
                continue;
            }
            split[i] = new FluidStack(plasma, 36);
            ItemStack plant = blockItem(flora, i);
            if (valid(plant)) {
                recipe(plant).fluidOutputs(new FluidStack(plasma, 144))
                    .addTo(RecipeMaps.fluidExtractionRecipes);
            } else {
                OTHTechnology.LOG.warn("Skipping {} extraction: missing solar plant item", PLASMAS[i]);
            }
        }
        if (complete) {
            ItemStack lotus = blockItem(flora, 4);
            if (valid(lotus)) {
                recipe(lotus).fluidOutputs(split)
                    .addTo(RecipeMaps.centrifugeNonCellRecipes);
            } else {
                OTHTechnology.LOG.warn("Skipping lotus centrifuging: missing solar lotus item");
            }
        }
        loadRock();
    }

    private static void loadRock() {
        Materials rock = OTHMaterials.StellarRock;
        ItemStack dust = rock == null ? null : rock.getDust(1);
        if (!valid(dust)) {
            OTHTechnology.LOG.warn("Skipping stellar rock processing: missing stellar rock dust");
            return;
        }
        for (int meta : new int[] { 0, SolarCoreLoader.HOT_ROCK_META }) {
            ItemStack input = blockItem(SolarCoreLoader.ROCK, meta);
            if (valid(input)) {
                recipe(input).itemOutputs(dust.copy())
                    .addTo(RecipeMaps.maceratorRecipes);
            } else {
                OTHTechnology.LOG.warn("Skipping stellar rock maceration: missing rock item for meta {}", meta);
            }
        }
        ItemStack neutronium = Materials.Neutronium.getDustTiny(1);
        ItemStack cosmic = Materials.CosmicNeutronium.getDustTiny(1);
        if (!valid(neutronium) || !valid(cosmic)) {
            OTHTechnology.LOG.warn("Skipping stellar rock centrifuging: missing tiny neutronium dust output");
            return;
        }
        // GT++ has already copied the standard centrifuge table by the time this mod reaches loadComplete.
        ItemStack input = dust.copy();
        input.stackSize = 9;
        recipe(input).itemOutputs(neutronium, cosmic)
            .addTo(RecipeMaps.centrifugeRecipes, RecipeMaps.centrifugeNonCellRecipes);
    }

    private static ItemStack blockItem(Block block, int meta) {
        return block == null ? null : new ItemStack(block, 1, meta);
    }

    private static boolean valid(ItemStack stack) {
        return stack != null && stack.getItem() != null && stack.stackSize == 1;
    }

    private static GTRecipeBuilder recipe(ItemStack input) {
        return GTValues.RA.stdBuilder()
            .itemInputs(input)
            .duration(5 * SECONDS)
            .eut(TierEU.RECIPE_UMV);
    }
}
