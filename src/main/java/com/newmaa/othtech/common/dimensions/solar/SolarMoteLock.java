package com.newmaa.othtech.common.dimensions.solar;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;

import net.minecraft.item.ItemStack;

import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility.ItemId;

/** The 128th batch of 2^24 motes exceeds the signed int totals in GT's single-recipe lock. */
public final class SolarMoteLock {

    private static volatile GTRecipe compression;

    private SolarMoteLock() {}

    // GT reindexes the same object on reInit and resolves saved locks against the active recipe map.
    static void bind(GTRecipe recipe) {
        compression = recipe;
    }

    public static boolean matches(GTRecipe recipe) {
        return recipe != null && recipe == compression;
    }

    public static int check(GTRecipe recipe, Map<ItemId, Integer> costs, boolean consume, int limit,
        ItemStack[] items) {
        if (limit <= 0 || items == null || items.length == 0) return 0;
        // A lock may split the cost between several NBT variants. Keep GT's exact keys throughout.
        Map<ItemId, Long> amounts = new HashMap<>();
        var seen = new IdentityHashMap<ItemStack, Boolean>();
        for (ItemStack stack : items) {
            if (stack == null || stack.stackSize <= 0) continue;
            ItemId key = ItemId.createNoCopy(stack);
            if (!costs.containsKey(key)) continue;
            if (seen.put(stack, Boolean.TRUE) != null) return 0;
            amounts.merge(key, (long) stack.stackSize, Long::sum);
        }

        int parallel = limit;
        long motes = 0;
        boolean hasRock = false;
        for (var entry : costs.entrySet()) {
            ItemId key = entry.getKey();
            int cost = entry.getValue();
            long available = amounts.getOrDefault(key, 0L);
            if (available <= 0 || cost < 0) return 0;
            if (sameType(key, recipe.mInputs[1])) {
                if (cost != 0) return 0;
                hasRock = true;
            } else if (sameType(key, recipe.mInputs[0])) {
                motes += cost;
                if (cost > 0) parallel = (int) Math.min(parallel, available / cost);
            } else {
                return 0;
            }
        }
        if (!hasRock || motes != recipe.mInputs[0].stackSize || parallel <= 0) return 0;
        if (!consume) return parallel;

        // Reuse the totals as remaining costs, only after validating every ingredient.
        for (var entry : costs.entrySet()) amounts.put(entry.getKey(), (long) entry.getValue() * parallel);
        for (ItemStack stack : items) {
            if (stack == null || stack.stackSize <= 0) continue;
            ItemId key = ItemId.createNoCopy(stack);
            long due = amounts.getOrDefault(key, 0L);
            if (due <= 0) continue;
            int spent = (int) Math.min(stack.stackSize, due);
            stack.stackSize -= spent;
            amounts.put(key, due - spent);
        }
        return parallel;
    }

    private static boolean sameType(ItemId key, ItemStack stack) {
        return key.item() == stack.getItem() && key.metaData() == stack.getItemDamage();
    }
}
