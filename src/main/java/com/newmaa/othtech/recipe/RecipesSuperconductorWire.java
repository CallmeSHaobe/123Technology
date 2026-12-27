package com.newmaa.othtech.recipe;

import static com.newmaa.othtech.common.recipemap.Recipemaps.FAST_SUPERCONDUCTOR;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.item.ItemStack;

import com.newmaa.othtech.OTHTechnology;

import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.api.util.GTUtility.ItemId;

public final class RecipesSuperconductorWire implements IRecipePool {

    @Override
    public void loadRecipes() {
        Map<ItemId, ItemId> bases = new HashMap<>();
        addWire(bases, Materials.SuperconductorMV, Materials.SuperconductorMVBase);
        addWire(bases, Materials.SuperconductorHV, Materials.SuperconductorHVBase);
        addWire(bases, Materials.SuperconductorEV, Materials.SuperconductorEVBase);
        addWire(bases, Materials.SuperconductorIV, Materials.SuperconductorIVBase);
        addWire(bases, Materials.SuperconductorLuV, Materials.SuperconductorLuVBase);
        addWire(bases, Materials.SuperconductorZPM, Materials.SuperconductorZPMBase);
        addWire(bases, Materials.SuperconductorUV, Materials.SuperconductorUVBase);
        addWire(bases, Materials.SuperconductorUHV, Materials.SuperconductorUHVBase);
        addWire(bases, Materials.SuperconductorUEV, Materials.SuperconductorUEVBase);
        addWire(bases, Materials.SuperconductorUIV, Materials.SuperconductorUIVBase);
        addWire(bases, Materials.SuperconductorUMV, Materials.SuperconductorUMVBase);

        // GT and the Core Mod both register their coolant variants in the assembler.
        int copied = 0;
        for (GTRecipe recipe : RecipeMaps.assemblerRecipes.getAllRecipes()) {
            if (!recipe.mEnabled || recipe.mFakeRecipe || recipe.mOutputs.length == 0) continue;
            ItemStack output = recipe.mOutputs[0];
            if (output == null) continue;
            ItemId base = bases.get(ItemId.createWithoutNBT(output));
            if (base == null) continue;
            if (recipe.mOutputs.length != 1 || output.stackSize <= 0 || !matchesInputs(recipe, base)) {
                OTHTechnology.LOG.warn("[WireChamber] Skipping incompatible assembler recipe for {}", output);
                continue;
            }
            GTRecipe copy = recipe.copy();
            copy.setRecipeCategory(FAST_SUPERCONDUCTOR.getDefaultRecipeCategory());
            if (FAST_SUPERCONDUCTOR.add(copy) != null) copied++;
        }
        OTHTechnology.LOG.info("[WireChamber] Copied {} finished 1x superconductor recipes", copied);
    }

    private static void addWire(Map<ItemId, ItemId> bases, Materials product, Materials material) {
        ItemStack wire = GTOreDictUnificator.get(OrePrefixes.wireGt01, product, 1);
        ItemStack base = GTOreDictUnificator.get(OrePrefixes.wireGt01, material, 1);
        if (wire == null || base == null) {
            OTHTechnology.LOG.warn("[WireChamber] Missing wireGt01 for {} or {}", product, material);
            return;
        }
        bases.put(ItemId.createWithoutNBT(wire), ItemId.createWithoutNBT(base));
    }

    private static boolean matchesInputs(GTRecipe recipe, ItemId base) {
        // Keep the original quantities and coolant, but require the four slots used by the chamber.
        if (recipe.mInputs.length != 4 || recipe.mFluidInputs.length != 1 || recipe.mFluidOutputs.length != 0)
            return false;
        var coolant = recipe.mFluidInputs[0];
        if (coolant == null || coolant.getFluid() == null || coolant.amount <= 0) return false;

        boolean hasCircuit = false;
        boolean hasBase = false;
        for (ItemStack input : recipe.mInputs) {
            if (input == null || input.getItem() == null) return false;
            if (GTUtility.isAnyIntegratedCircuit(input)) {
                if (hasCircuit || input.getItemDamage() != 9 || input.stackSize != 0) return false;
                hasCircuit = true;
            } else {
                if (input.stackSize <= 0) return false;
                if (base.equals(ItemId.createWithoutNBT(input))) hasBase = true;
            }
        }
        return hasCircuit && hasBase;
    }
}
