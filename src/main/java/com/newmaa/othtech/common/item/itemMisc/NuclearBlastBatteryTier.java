package com.newmaa.othtech.common.item.itemMisc;

import static gregtech.api.util.GTRecipeBuilder.INGOTS;
import static gregtech.api.util.GTRecipeBuilder.SECONDS;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.common.OTHItemList;
import com.newmaa.othtech.common.machine.machineclass.NuclearBlastCalculator;
import com.newmaa.othtech.utils.RecipeStacks;
import com.newmaa.othtech.utils.Utils;

import gregtech.api.casing.Casings;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.VoltageIndex;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTOreDictUnificator;

/** Metadata is part of the saved stack and must stay independent of declaration order. */
public enum NuclearBlastBatteryTier {

    EV(23702, VoltageIndex.EV, OTHItemList.NuclearBlastBatteryEV, ItemList.BatteryHull_EV_Full),
    IV(23703, VoltageIndex.IV, OTHItemList.NuclearBlastBatteryIV, ItemList.BatteryHull_IV_Full),
    LuV(23704, VoltageIndex.LuV, OTHItemList.NuclearBlastBatteryLuV, ItemList.BatteryHull_LuV_Full),
    ZPM(23705, VoltageIndex.ZPM, OTHItemList.NuclearBlastBatteryZPM, ItemList.BatteryHull_ZPM_Full),
    UV(23706, VoltageIndex.UV, OTHItemList.NuclearBlastBatteryUV, ItemList.BatteryHull_UV_Full),
    UHV(23707, VoltageIndex.UHV, OTHItemList.NuclearBlastBatteryUHV, ItemList.BatteryHull_UHV_Full);

    private static final NuclearBlastBatteryTier[] TIERS = values();

    final int meta;
    final int voltageTier;
    final long capacityEU;
    final OTHItemList item;
    final ItemList iconSource;

    NuclearBlastBatteryTier(int meta, int voltageTier, OTHItemList item, ItemList iconSource) {
        this.meta = meta;
        this.voltageTier = voltageTier;
        this.capacityEU = NuclearBlastCalculator.capacityEU(voltageTier);
        this.item = item;
        this.iconSource = iconSource;
    }

    static NuclearBlastBatteryTier fromMeta(int meta) {
        for (NuclearBlastBatteryTier tier : TIERS) {
            if (tier.meta == meta) return tier;
        }
        return null;
    }

    ItemStack stack(Item battery) {
        return new ItemStack(battery, 1, meta);
    }

    public static void registerRecipes() {
        EV.registerRecipe(Materials.EV);
        IV.registerRecipe(Materials.IV);
        LuV.registerRecipe(Materials.LuV);
        ZPM.registerRecipe(Materials.ZPM);
        UV.registerRecipe(Materials.UV);
        UHV.registerRecipe(Materials.UHV);
    }

    private void registerRecipe(Materials circuitTier) {
        ItemStack battery = iconSource.hasBeenSet() ? RecipeStacks.exact(1, iconSource) : null;
        ItemStack output = RecipeStacks.exact(1, item);
        ItemStack glass = RecipeStacks.casing(2, Casings.ReinforcedGlass);
        ItemStack lead = GTOreDictUnificator.get(OrePrefixes.plate, Materials.Lead, 2);
        Object circuit = OrePrefixes.circuit.get(circuitTier);
        FluidStack solder = Materials.SolderingAlloy.getMolten(INGOTS);
        if (Utils.hasNullItem(battery, output, glass, lead, circuit) || solder == null
            || GTOreDictUnificator.getOres(circuit)
                .isEmpty()) {
            OTHTechnology.LOG
                .error("Cannot register {} nuclear battery: missing assembler ingredients or output.", this);
            return;
        }
        // Only convert a fresh GT battery. Consuming a charged one would silently discard its stored EU.
        GTValues.RA.stdBuilder()
            .itemInputs(battery, new Object[] { circuit, 1 }, glass, lead)
            .nbtSensitive()
            .fluidInputs(solder)
            .itemOutputs(output)
            .duration(20 * SECONDS)
            .eut(GTValues.VP[voltageTier])
            .addTo(RecipeMaps.assemblerRecipes);
    }
}
