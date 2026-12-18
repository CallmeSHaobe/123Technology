package com.newmaa.othtech.recipe.solar;

import static com.newmaa.othtech.common.OTHItemList.SolarCrystal;
import static com.newmaa.othtech.common.OTHItemList.SolarCrystalChipped;
import static com.newmaa.othtech.common.OTHItemList.SolarCrystalExquisite;
import static com.newmaa.othtech.common.OTHItemList.SolarCrystalFlawed;
import static com.newmaa.othtech.common.OTHItemList.SolarCrystalFlawless;
import static com.newmaa.othtech.common.OTHItemList.SolarCrystalMote;
import static gregtech.api.util.GTRecipeBuilder.SECONDS;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.common.OTHItemList;
import com.newmaa.othtech.common.dimensions.solar.SolarCoreLoader;
import com.newmaa.othtech.common.materials.OTHMaterials;

import bartworks.API.recipe.BartWorksRecipeMaps;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.TierEU;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTUtility;

/** Keep the five grades off the automatic GT gem, laser and implosion recipe paths. */
public final class RecipesSolarCrystal {

    private RecipesSolarCrystal() {}

    public static void load() {
        Materials crystal = OTHMaterials.SolarCoreCrystal;
        if (crystal == null) {
            OTHTechnology.LOG.error("Skipping solar crystal processing: missing SolarCoreCrystal");
            return;
        }
        RecipesSolarOre.prepare(SolarCoreLoader.CRYSTAL_ORE, crystal);
        ItemStack dust = crystal.getDust(1);
        if (GTUtility.isStackValid(dust) && dust.stackSize == 1) {
            sift(GTOreDictUnificator.get(OrePrefixes.crushedPurified, crystal, 1), dust);
            // GT gem masses are 1/4, 1/2, 1, 2 and 4 dusts. Batch the smaller grades into whole dusts.
            grind(SolarCrystalChipped, 4, dust, 1);
            grind(SolarCrystalFlawed, 2, dust, 1);
            grind(SolarCrystal, 1, dust, 1);
            grind(SolarCrystalFlawless, 1, dust, 2);
            grind(SolarCrystalExquisite, 1, dust, 4);
        } else {
            OTHTechnology.LOG.error("Skipping solar crystal sifting and grinding: missing dustSolarCoreCrystal");
        }

        compressMotes();
        upgrade(SolarCrystalChipped, SolarCrystalFlawed, 16, Materials.DTR.getFluid(1024), TierEU.RECIPE_UIV, 10);
        upgrade(SolarCrystalFlawed, SolarCrystal, 16, Materials.Protomatter.getFluid(1024), TierEU.RECIPE_UMV, 20);
        upgrade(SolarCrystal, SolarCrystalFlawless, 8, Materials.SpaceTime.getMolten(4096), TierEU.RECIPE_UMV, 30);
        upgrade(
            SolarCrystalFlawless,
            SolarCrystalExquisite,
            4,
            Materials.PrimordialMatter.getFluid(4096),
            TierEU.RECIPE_UXV,
            60);
    }

    private static void sift(ItemStack purified, ItemStack dust) {
        if (!GTUtility.isStackValid(purified) || purified.stackSize != 1) {
            OTHTechnology.LOG.error("Skipping solar crystal sifting: missing crushedPurifiedSolarCoreCrystal");
            return;
        }
        GTValues.RA.stdBuilder()
            .itemInputs(purified)
            .itemOutputs(
                SolarCrystalExquisite.get(1),
                SolarCrystalFlawless.get(1),
                SolarCrystal.get(1),
                SolarCrystalFlawed.get(1),
                SolarCrystalChipped.get(1),
                dust)
            .outputChances(100, 400, 1500, 2000, 4000, 5000)
            .duration(40 * SECONDS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(RecipeMaps.sifterRecipes);
    }

    private static void grind(OTHItemList grade, int count, ItemStack dust, int dustCount) {
        GTValues.RA.stdBuilder()
            .itemInputs(grade.get(count))
            .itemOutputs(GTUtility.copyAmount(dustCount, dust))
            .duration(20 * SECONDS)
            .eut(2)
            .addTo(RecipeMaps.maceratorRecipes);
    }

    private static void compressMotes() {
        ItemStack catalyst = SolarCoreLoader.MOTHER_ROCK == null ? null : new ItemStack(SolarCoreLoader.MOTHER_ROCK, 0);
        if (!GTUtility.isStackValid(catalyst)) {
            OTHTechnology.LOG.error("Skipping solar crystal mote compression: missing mother rock");
            return;
        }
        // Capture the actual recipe stored by GT so only its single-recipe lock uses long totals.
        var added = GTValues.RA.stdBuilder()
            .itemInputsUnsafe(SolarCrystalMote.get(16_777_216), catalyst)
            .itemOutputs(SolarCrystalChipped.get(1))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_UIV)
            .addTo(RecipeMaps.neutroniumCompressorRecipes);
        if (added.size() == 1) {
            SolarMoteLock.bind(
                added.iterator()
                    .next());
        } else {
            OTHTechnology.LOG.error("Expected one solar crystal mote compression recipe, registered {}", added.size());
        }
    }

    private static void upgrade(OTHItemList from, OTHItemList to, int count, FluidStack fluid, long eut, int seconds) {
        if (fluid == null || fluid.getFluid() == null || fluid.amount <= 0) {
            OTHTechnology.LOG.error("Skipping solar crystal upgrade {} -> {}: missing process fluid", from, to);
            return;
        }
        // The ordinary implosion map also emits a one-tick electric copy. Use the fluid-capable map directly.
        GTValues.RA.stdBuilder()
            .itemInputs(from.get(64))
            .fluidInputs(fluid)
            .itemOutputs(to.get(count))
            .duration(seconds * SECONDS)
            .eut(eut)
            .addTo(BartWorksRecipeMaps.electricImplosionCompressorRecipes);
    }
}
