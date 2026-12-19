package com.newmaa.othtech.common.machine.machineclass;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import net.minecraft.item.ItemStack;

import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.common.tileentities.machines.IDualInputHatch;
import gregtech.common.tileentities.machines.IDualInputInventory;
import gtnhintergalactic.tile.multi.elevatormodules.TileEntityModuleBase;

/** The GT input views are valid only during the recipe check and its extraction hooks. */
public final class EntanglementModuleInputs {

    private EntanglementModuleInputs() {}

    public static CheckRecipeResult tryInputs(TileEntityModuleBase module,
        Function<ItemStack[], CheckRecipeResult> tryRecipe) {
        CheckRecipeResult failure = CheckRecipeResultRegistry.NO_RECIPE;
        // As in GT's recipe logic, each crafting inventory is a separate job, with its hatch's shared inputs.
        for (IDualInputHatch hatch : module.mDualInputHatches) {
            for (var inventories = hatch.inventories(); inventories.hasNext();) {
                IDualInputInventory inventory = inventories.next();
                if (inventory.isEmpty()) continue;
                List<ItemStack> items = new ArrayList<>();
                append(items, hatch.getSharedItems());
                append(items, inventory.getItemInputs());
                CheckRecipeResult result = tryBatch(items, tryRecipe);
                if (result.wasSuccessful()) return result;
                if (result != CheckRecipeResultRegistry.NO_RECIPE) failure = result;
            }
        }

        // GT exposes the live ordinary stacks and the ME stocking bus's extraction snapshots, deduplicated by item.
        CheckRecipeResult result = tryBatch(module.getStoredInputs(), tryRecipe);
        return result == CheckRecipeResultRegistry.NO_RECIPE ? failure : result;
    }

    private static void append(List<ItemStack> items, ItemStack[] stacks) {
        if (stacks == null) return;
        for (ItemStack stack : stacks) items.add(stack);
    }

    private static CheckRecipeResult tryBatch(List<ItemStack> items,
        Function<ItemStack[], CheckRecipeResult> tryRecipe) {
        Map<ItemStack, ItemStack> copies = new IdentityHashMap<>();
        List<ItemStack> input = new ArrayList<>();
        for (ItemStack stack : items) {
            if (stack == null || stack.stackSize <= 0 || copies.containsKey(stack)) continue;
            ItemStack copy = stack.copy();
            copies.put(stack, copy);
            input.add(copy);
        }
        if (input.isEmpty()) return CheckRecipeResultRegistry.NO_RECIPE;
        CheckRecipeResult result = tryRecipe.apply(input.toArray(new ItemStack[0]));
        if (result.wasSuccessful()) copies.forEach((original, remaining) -> original.stackSize = remaining.stackSize);
        return result;
    }
}
