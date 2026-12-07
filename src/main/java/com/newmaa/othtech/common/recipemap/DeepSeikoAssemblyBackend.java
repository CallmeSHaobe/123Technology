package com.newmaa.othtech.common.recipemap;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import gregtech.api.enums.GTValues;
import gregtech.api.recipe.RecipeMapBackendPropertiesBuilder;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;

/** Resolves explicit assembly-line alternatives lazily, outside GT's Cartesian-product recipe trie. */
public class DeepSeikoAssemblyBackend extends OTH_RecipeMapBackend {

    private final Map<Fluid, List<GTRecipe.GTRecipe_WithAlt>> alternativesByFluid = new HashMap<>();

    public DeepSeikoAssemblyBackend(RecipeMapBackendPropertiesBuilder properties) {
        super(properties);
    }

    public void addAlternatives(GTRecipe.GTRecipe_WithAlt display) {
        // Fake recipes remain visible in NEI and populate the hatch's meaningful-input filters.
        display.mFakeRecipe = true;
        compileRecipe(display);
        Fluid anchor = display.mFluidInputs.length == 0 ? null : display.mFluidInputs[0].getFluid();
        alternativesByFluid.computeIfAbsent(anchor, key -> new ArrayList<>())
            .add(display);
    }

    @Override
    public void clearRecipes() {
        super.clearRecipes();
        alternativesByFluid.clear();
    }

    @Override
    public void removeRecipes(Collection<? extends GTRecipe> recipesToRemove) {
        super.removeRecipes(recipesToRemove);
        alternativesByFluid.values()
            .forEach(recipes -> recipes.removeAll(recipesToRemove));
    }

    @Override
    protected Stream<GTRecipe> lookupCandidateStream(ItemStack[] items, FluidStack[] fluids) {
        return Stream.concat(
            super.lookupCandidateStream(items, fluids),
            Stream.concat(
                Stream.of((Fluid) null),
                Arrays.stream(fluids)
                    .filter(Objects::nonNull)
                    .map(FluidStack::getFluid)
                    .filter(Objects::nonNull)
                    .distinct())
                .flatMap(
                    fluid -> alternativesByFluid.getOrDefault(fluid, Collections.emptyList())
                        .stream())
                .filter(recipe -> recipe.mEnabled)
                .map(recipe -> resolve(recipe, items))
                .filter(Objects::nonNull));
    }

    private static GTRecipe resolve(GTRecipe.GTRecipe_WithAlt recipe, ItemStack[] supplied) {
        ItemStack[] chosen = selectInputs(recipe, supplied);
        if (chosen == null) return null;
        // Use the normal GT matcher/parallel helper for the resolved bill of materials, including recipe locking.
        return GTValues.RA.stdBuilder()
            .itemInputsUnsafe(chosen)
            .itemOutputs(recipe.mOutputs)
            .fluidInputs(recipe.mFluidInputs)
            .duration(recipe.mDuration)
            .eut(recipe.mEUt)
            .noBuffer()
            .build()
            .orElse(null);
    }

    static ItemStack[] selectInputs(GTRecipe.GTRecipe_WithAlt recipe, ItemStack[] supplied) {
        int[] stock = Arrays.stream(supplied)
            .mapToInt(stack -> stack == null ? 0 : Math.max(0, stack.stackSize))
            .toArray();
        List<List<AssemblyItemAllocation.Choice<ItemStack>>> slots = new ArrayList<>(recipe.mInputs.length);
        for (ItemStack[] alternatives : recipe.mOreDictAlt) {
            List<AssemblyItemAllocation.Choice<ItemStack>> choices = new ArrayList<>();
            for (ItemStack option : alternatives) {
                int[] matches = new int[supplied.length];
                int matchCount = 0;
                long available = 0;
                for (int j = 0; j < supplied.length; j++) {
                    if (stock[j] > 0 && GTUtility.areStacksEqual(supplied[j], option, true)) {
                        available += stock[j];
                        matches[matchCount++] = j;
                    }
                }
                if (matchCount > 0 && available >= option.stackSize) {
                    choices.add(
                        new AssemblyItemAllocation.Choice<>(
                            option,
                            option.stackSize,
                            Arrays.copyOf(matches, matchCount)));
                }
            }
            if (choices.isEmpty()) return null;
            slots.add(choices);
        }
        List<ItemStack> chosen = AssemblyItemAllocation.select(slots, stock);
        return chosen == null ? null : chosen.toArray(new ItemStack[0]);
    }
}
