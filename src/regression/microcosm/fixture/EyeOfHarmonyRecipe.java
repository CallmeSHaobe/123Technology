package tectech.recipe;

import java.util.ArrayList;

import net.minecraft.item.ItemStack;

import tectech.util.FluidStackLong;
import tectech.util.ItemStackLong;

/** Fixed T9 inputs and synthetic EU values. Never initializes the in-game ore and plasma tables. */
public final class EyeOfHarmonyRecipe {

    public long getHeliumRequirement() { return 10_000_000_000L; }
    public long getHydrogenRequirement() { return getHeliumRequirement(); }
    public long getRecipeTimeInTicks() { return 7_437_960L; }
    public long getSpacetimeCasingTierRequired() { return 8; }
    public long getRocketTier() { return 8; }
    public double getBaseRecipeSuccessChance() { return 0.55; }
    public long getEUOutput() { return 1_500_000_000_000_000_000L; }
    public long getEUStartCost() { return 1_000_000_000_000_000_000L; }
    public ItemStack getRecipeTriggerItem() { return new ItemStack(net.minecraft.init.Items.feather); }
    public ArrayList<ItemStackLong> getOutputItems() {
        ArrayList<ItemStackLong> items = new ArrayList<>();
        items.add(new ItemStackLong(getRecipeTriggerItem(), 7));
        return items;
    }
    public ArrayList<FluidStackLong> getOutputFluids() {
        ArrayList<FluidStackLong> fluids = new ArrayList<>();
        fluids.add(new FluidStackLong(gregtech.api.enums.Materials.RawStarMatter.getFluid(1), 10_000_000_000L));
        return fluids;
    }
}
