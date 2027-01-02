package com.newmaa.othtech.recipe;

import static gregtech.api.recipe.RecipeMaps.assemblerRecipes;
import static gregtech.api.recipe.RecipeMaps.formingPressRecipes;

import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;

import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.common.OTHItemList;
import com.newmaa.othtech.common.machine.mint.MintItems;
import com.newmaa.othtech.common.machine.mint.MintMath;
import com.newmaa.othtech.common.machine.mint.MintRecipes;
import com.newmaa.othtech.utils.RecipeStacks;

import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTUtility;

/** Preparation recipes available before building the mint. */
public final class RecipesMint implements IRecipePool {

    @Override
    public void loadRecipes() {
        registerDies();
        // Six item slots on the LV assembler. Only the first step starts with a vanilla sheet of paper.
        registerFiling(new ItemStack(Items.paper), MintItems.application(), 1, 13, 2, 14, 4);
        registerFiling(MintItems.application(), MintItems.verified(), 11, 9, 3, 10, 12);
        registerFiling(MintItems.verified(), MintItems.license(), 5, 6, 8);
        registerController();
        MintRecipes.register();
    }

    private static void registerDies() {
        for (int id = 1; id < MintMath.GT_GOLD; id++) {
            for (int value : MintMath.denominations()) {
                ItemStack plate = RecipeStacks.exact(1, ItemList.Shape_Empty);
                ItemStack coin = MintItems.coin(id, value, false, 1);
                ItemStack die = MintItems.die(id);
                if (GTUtility.isStackInvalid(plate) || GTUtility.isStackInvalid(coin)
                    || GTUtility.isStackInvalid(die)) {
                    OTHTechnology.LOG.error("Missing mint die ingredient or output for coin {} at value {}", id, value);
                    continue;
                }
                // Both inputs are consumed. Only untagged native coins qualify for opening a die.
                if (GTValues.RA.stdBuilder()
                    .itemInputs(plate, coin)
                    .itemOutputs(die)
                    .nbtSensitive()
                    .duration(100)
                    .eut(15)
                    .addTo(formingPressRecipes)
                    .isEmpty()) {
                    OTHTechnology.LOG.error("Could not register mint die recipe for coin {} at value {}", id, value);
                }
            }
        }
    }

    private static void registerFiling(ItemStack document, ItemStack output, int... families) {
        ItemStack[] inputs = new ItemStack[families.length + 1];
        inputs[0] = document;
        for (int i = 0; i < families.length; i++) {
            inputs[i + 1] = MintItems.coin(families[i], 1, false, 1);
            if (GTUtility.isStackInvalid(inputs[i + 1])) {
                OTHTechnology.LOG.error("Skipping mint filing {}: missing coin {}", output, families[i]);
                return;
            }
        }
        // Use exact stacks: an ore-dictionary match could accept a marked coin.
        if (GTValues.RA.stdBuilder()
            .itemInputs(inputs)
            .itemOutputs(output)
            .nbtSensitive()
            .duration(200)
            .eut(24)
            .addTo(assemblerRecipes)
            .isEmpty()) {
            OTHTechnology.LOG.error("Could not register mint filing {}", output);
        }
    }

    private static void registerController() {
        ItemStack controller = RecipeStacks.exact(1, OTHItemList.CounterfeitMint);
        ItemStack plates = GTOreDictUnificator.get(OrePrefixes.plate, Materials.Steel, 4);
        ItemStack gearbox = RecipeStacks.exact(1, ItemList.Casing_Gearbox_Bronze);
        ItemStack press = RecipeStacks.exact(1, ItemList.Machine_LV_Press);
        ItemStack hull = RecipeStacks.exact(1, ItemList.Hull_LV);
        if (GTUtility.isStackInvalid(controller) || GTUtility.isStackInvalid(plates)
            || GTUtility.isStackInvalid(gearbox)
            || GTUtility.isStackInvalid(press)
            || GTUtility.isStackInvalid(hull)) {
            OTHTechnology.LOG.error(
                "Skipping mint assembly: controller={}, plates={}, gearbox={}, press={}, hull={}",
                controller,
                plates,
                gearbox,
                press,
                hull);
            return;
        }
        if (GTValues.RA.stdBuilder()
            .itemInputs(
                MintItems.license(),
                plates,
                new Object[] { OrePrefixes.circuit.get(Materials.LV), 2 },
                gearbox,
                press,
                hull)
            .itemOutputs(controller)
            .duration(400)
            .eut(24)
            .addTo(assemblerRecipes)
            .isEmpty()) {
            OTHTechnology.LOG.error("Could not register mint controller assembly");
        }
    }
}
