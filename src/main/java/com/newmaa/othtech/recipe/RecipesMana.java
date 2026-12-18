package com.newmaa.othtech.recipe;

import net.minecraft.item.ItemStack;

import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.common.OTHItemList;
import com.newmaa.othtech.common.materials.AbstractSanctumContent;
import com.newmaa.othtech.common.materials.OTHMaterials;

import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.TierEU;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.GTOreDictUnificator;
import magicbees.item.types.CombType;
import magicbees.main.Config;
import vazkii.botania.api.BotaniaAPI;
import vazkii.botania.common.item.ModItems;

public final class RecipesMana implements IRecipePool {

    @Override
    public void loadRecipes() {
        if (OTHMaterials.OTHLiquidMana == null || OTHMaterials.OTHLiquidMana.mFluid == null) {
            OTHTechnology.LOG.error("Skipping OTH mana recipes: OTHLiquidMana is missing");
            return;
        }
        // Same component costs as TST 0.8.0, with the rune above the hatch instead of below it.
        GTModHandler.addCraftingRecipe(
            OTHItemList.ManaHatch.get(1),
            new Object[] { "ARA", "AHA", "ASA", 'A', OrePrefixes.plate.get(Materials.ElvenElementium), 'R',
                new ItemStack(ModItems.rune, 1, 0), 'H', ItemList.Hatch_Input_HV.get(1), 'S',
                new ItemStack(ModItems.spark) });

        registerManaCells();
        ItemStack comb = Config.combs == null ? null : Config.combs.getStackForType(CombType.OTHERWORLDLY);
        if (comb == null) {
            OTHTechnology.LOG.error("Skipping OTH mana extraction: missing Otherworldly comb");
            return;
        }
        GTValues.RA.stdBuilder()
            .itemInputs(comb)
            .fluidOutputs(AbstractSanctumContent.getManaStack(10))
            .eut(TierEU.RECIPE_LV)
            .duration(30 * 20)
            .addTo(RecipeMaps.fluidExtractionRecipes);
    }

    private static void registerManaCells() {
        ItemStack cell = GTOreDictUnificator.get(OrePrefixes.cell, OTHMaterials.OTHLiquidMana, 1);
        ItemStack empty = ItemList.Cell_Empty.get(1);
        if (cell != null && empty != null) {
            BotaniaAPI.registerManaInfusionRecipe(cell, empty, 10_000);
            BotaniaAPI.registerManaInfusionRecipe(empty, cell, -10_000);
        } else {
            OTHTechnology.LOG.error("Skipping mana infusion: missing empty or OTH mana cell");
        }
    }
}
