package com.newmaa.othtech.recipe;

import static com.newmaa.othtech.common.recipemap.Recipemaps.MegaCAL;

import java.util.IdentityHashMap;
import java.util.Map;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import bartworks.API.recipe.BartWorksRecipeMaps;
import gregtech.api.util.GTRecipe;

public final class RecipesMCATransformer {

    private static final Logger LOG = LogManager.getLogger("123Technology/MegaCAL");
    // GTNL removes and re-adds recipes, including multiple variants with the same output.
    private static final Map<GTRecipe, GTRecipe> CAL_COPIES = new IdentityHashMap<>();

    private RecipesMCATransformer() {}

    public static void load() {
        Map<GTRecipe, GTRecipe> obsolete = new IdentityHashMap<>(CAL_COPIES);
        int copied = 0;
        for (GTRecipe recipe : BartWorksRecipeMaps.circuitAssemblyLineRecipes.getAllRecipes()) {
            if (!usable(recipe)) continue;
            obsolete.remove(recipe);
            if (CAL_COPIES.containsKey(recipe)) continue;
            try {
                GTRecipe copy = recipe.copy();
                copy.mSpecialItems = null;
                if (MegaCAL.add(copy) != null) {
                    CAL_COPIES.put(recipe, copy);
                    copied++;
                    logSample(copy);
                }
            } catch (Throwable t) {
                LOG.warn("Failed to copy a CAL recipe into MegaCAL", t);
            }
        }
        // Leave recipes registered directly in MegaCAL alone. Batch removal also rebuilds the GT lookup.
        if (!obsolete.isEmpty()) {
            MegaCAL.getBackend()
                .removeRecipes(obsolete.values());
            CAL_COPIES.keySet()
                .removeAll(obsolete.keySet());
        }
        if (CAL_COPIES.isEmpty()) LOG.warn("No usable CAL recipes were copied into MegaCAL");
        LOG.info("MegaCAL synced {} CAL recipes (added {}, removed {})", CAL_COPIES.size(), copied, obsolete.size());
    }

    private static boolean usable(GTRecipe recipe) {
        return recipe != null && recipe.mEnabled && !recipe.mFakeRecipe && !recipe.mHidden;
    }

    private static boolean sampleLogged = false;

    private static void logSample(GTRecipe recipe) {
        if (sampleLogged) return;
        sampleLogged = true;
        LOG.info(
            "MegaCAL sample: inputs={} outputs={} outputSize={} special={} duration={}",
            recipe.mInputs == null ? 0 : recipe.mInputs.length,
            recipe.mOutputs == null ? 0 : recipe.mOutputs.length,
            recipe.mOutputs != null && recipe.mOutputs.length > 0 ? recipe.mOutputs[0].stackSize : -1,
            recipe.mSpecialItems,
            recipe.mDuration);
    }
}
