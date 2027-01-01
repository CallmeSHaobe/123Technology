package com.newmaa.othtech.recipe;

import net.minecraft.item.ItemStack;

import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.common.OTHItemList;
import com.newmaa.othtech.common.machine.icecream.IceMaterials;
import com.newmaa.othtech.common.machine.icecream.IceServiceCover;
import com.newmaa.othtech.common.machine.icecream.IceServingRecipes;
import com.newmaa.othtech.utils.RecipeStacks;

import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.GTUtility;

public final class RecipesIceCream implements IRecipePool {

    @Override
    public void loadRecipes() {
        ItemStack controller = RecipeStacks.exact(1, OTHItemList.IceCreamMachine);
        ItemStack pump = RecipeStacks.exact(1, ItemList.Electric_Pump_LV);
        ItemStack dispenser = RecipeStacks.exact(1, ItemList.Ice_Cream_Machine);
        ItemStack hull = RecipeStacks.exact(1, ItemList.Hull_LV);
        Object plate = OrePrefixes.plate.get(Materials.Steel);
        if (GTUtility.isStackInvalid(controller) || GTUtility.isStackInvalid(pump)
            || GTUtility.isStackInvalid(dispenser)
            || GTUtility.isStackInvalid(hull)) {
            OTHTechnology.LOG.error(
                "Skipping ice cream machine: controller={}, pump={}, dispenser={}, hull={}",
                controller,
                pump,
                dispenser,
                hull);
        } else if (!GTModHandler.addCraftingRecipe(
            controller,
            new Object[] { "PMP", "CIC", "PHP", 'P', plate, 'M', pump, 'C', OrePrefixes.circuit.get(Materials.LV), 'I',
                dispenser, 'H', hull })) {
                    OTHTechnology.LOG.error("Could not register the large ice cream machine workbench recipe");
                }
        if (!GTModHandler.addCraftingRecipe(
            new ItemStack(IceServiceCover.INSTANCE, 4),
            new Object[] { "PSP", "SGS", "PSP", 'P', plate, 'S', OrePrefixes.screw.get(Materials.Iron), 'G',
                OrePrefixes.gearGtSmall.get(Materials.Iron) })) {
            OTHTechnology.LOG.error("Could not register the ice cream machine service cover workbench recipe");
        }
        IceServingRecipes.register();
        IceMaterials.registerUpgrades();
    }
}
