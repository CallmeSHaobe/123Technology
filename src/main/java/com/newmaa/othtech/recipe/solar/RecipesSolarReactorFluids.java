package com.newmaa.othtech.recipe.solar;

import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.newmaa.othtech.OTHTechnology;

import gregtech.api.enums.GTValues;
import gregtech.api.enums.Materials;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipeConstants;
import gtPlusPlus.core.material.MaterialsElements;

/** The mixer charges ten times the registered EU/t. All volumes here are for one five-second batch. */
public final class RecipesSolarReactorFluids {

    private RecipesSolarReactorFluids() {}

    public static void load() {
        Fluid molten = FluidRegistry.getFluid("oth.blacksun.solaron");
        Fluid excited = FluidRegistry.getFluid("oth.blacksun.excited");
        Fluid degenerate = FluidRegistry.getFluid("oth.blacksun.degenerate");
        Fluid tungsten = MaterialsElements.STANDALONE.CELESTIAL_TUNGSTEN.getPlasma();
        if (molten == null || excited == null || tungsten == null) {
            OTHTechnology.LOG
                .warn("Skipping Black Sun fuels: missing molten or excited Solaron or celestial tungsten plasma");
            return;
        }
        GTValues.RA.stdBuilder()
            .circuit(6)
            .fluidInputs(new FluidStack(molten, 576), new FluidStack(tungsten, 5000))
            .fluidOutputs(new FluidStack(excited, 1000))
            .duration(100)
            .eut(1_000_000_000)
            .metadata(GTRecipeConstants.EU_MULTIPLIER, 10)
            .addTo(RecipeMaps.transcendentPlasmaMixerRecipes);

        Fluid titanium = MaterialsElements.STANDALONE.ASTRAL_TITANIUM.getPlasma();
        Fluid runite = MaterialsElements.STANDALONE.RUNITE.getPlasma();
        Fluid nitinol = MaterialsElements.STANDALONE.ADVANCED_NITINOL.getPlasma();
        Fluid raw = Materials.RawStarMatter.mFluid;
        if (degenerate == null || titanium == null || runite == null || nitinol == null || raw == null) {
            OTHTechnology.LOG.warn("Skipping degenerate stellar matter: missing output, plasma or raw star matter");
            return;
        }
        GTValues.RA.stdBuilder()
            .circuit(7)
            .fluidInputs(
                new FluidStack(excited, 1000),
                new FluidStack(molten, 1728),
                new FluidStack(titanium, 2000),
                new FluidStack(runite, 1000),
                new FluidStack(nitinol, 1000),
                new FluidStack(raw, 1000))
            .fluidOutputs(new FluidStack(degenerate, 1000))
            .duration(100)
            .eut(2_000_000_000)
            .metadata(GTRecipeConstants.EU_MULTIPLIER, 10)
            .addTo(RecipeMaps.transcendentPlasmaMixerRecipes);
    }
}
