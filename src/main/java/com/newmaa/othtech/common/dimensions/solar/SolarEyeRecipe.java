package com.newmaa.othtech.common.dimensions.solar;

import java.util.ArrayList;
import java.util.Map;

import net.minecraftforge.fluids.FluidStack;

import org.apache.commons.lang3.tuple.Pair;

import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.common.materials.OTHMaterials;

import gregtech.api.enums.Materials;
import gregtech.api.interfaces.IOreMaterial;
import gtneioreplugin.plugin.block.BlockDimensionDisplay;
import gtneioreplugin.plugin.block.ModBlocks;
import tectech.recipe.EyeOfHarmonyRecipe;
import tectech.util.FluidStackLong;

/** Use the curated solar mining weights, independently of the islands' GT vein frequencies. */
public final class SolarEyeRecipe extends EyeOfHarmonyRecipe {

    public static final String KEY = "Sc";

    private SolarEyeRecipe(BlockDimensionDisplay trigger, EyeOfHarmonyRecipe template) {
        // DD is displayed as T10 but uses TecTech's internal tier 9 and the full catalyst plasma list.
        super(
            minerals(template.getSumOfItems()),
            trigger,
            template.getRecipeEnergyEfficiency(),
            template.getHydrogenRequirement(),
            template.getHeliumRequirement(),
            template.getRecipeTimeInTicks() / 20,
            template.getRocketTier(),
            template.getBaseRecipeSuccessChance());
    }

    public static void register(Map<String, EyeOfHarmonyRecipe> recipes) {
        if (recipes.get(KEY) instanceof SolarEyeRecipe) return;
        EyeOfHarmonyRecipe deepDark = recipes.get("DD");
        if (deepDark == null || !(ModBlocks.getBlock(KEY) instanceof BlockDimensionDisplay trigger)
            || OTHMaterials.StellarRock == null
            || OTHMaterials.StellarRock.getDust(1) == null) {
            OTHTechnology.LOG.error("Solar Core Eye of Harmony recipe missing DD, Sc or stellar rock dust");
            return;
        }
        SolarEyeRecipe recipe = new SolarEyeRecipe(trigger, deepDark);
        if (recipe.getSumOfItems() != deepDark.getSumOfItems()) {
            OTHTechnology.LOG.error(
                "Incomplete Solar Core Eye of Harmony dust table: {} of {} items",
                recipe.getSumOfItems(),
                deepDark.getSumOfItems());
            return;
        }
        recipes.put(KEY, recipe);
    }

    private static ArrayList<Pair<IOreMaterial, Long>> minerals(long total) {
        ArrayList<Pair<IOreMaterial, Long>> result = new ArrayList<>();
        // Round cumulative weights so the 1-in-10,000 crystal and the total yield both survive.
        long cumulative = 0;
        long assigned = 0;
        for (var entry : SolarOres.deposits()
            .entrySet()) {
            cumulative += entry.getValue();
            long next = total * cumulative / 10000L;
            result.add(Pair.of(entry.getKey(), next - assigned));
            assigned = next;
        }
        return result;
    }

    @Override
    public ArrayList<FluidStackLong> getOutputFluids() {
        ArrayList<FluidStackLong> output = super.getOutputFluids();
        // TecTech copies the long wrapper but shares its FluidStack. Replace both, in place:
        // NEI reads the int amount, and the controller uses the long plus the original slot order.
        for (int i = 0; i < output.size(); i++) {
            FluidStackLong stack = output.get(i);
            if (stack.fluidStack.getFluid() == Materials.RawStarMatter.mFluid) {
                long amount = stack.amount + stack.amount / 2;
                output.set(i, new FluidStackLong(new FluidStack(stack.fluidStack, Math.toIntExact(amount)), amount));
                break;
            }
        }
        return output;
    }
}
