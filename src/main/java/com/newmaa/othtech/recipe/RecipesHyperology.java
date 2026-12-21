package com.newmaa.othtech.recipe;

import static com.newmaa.othtech.common.recipemap.Recipemaps.HYPEROLOGY_REACTOR;

import java.util.List;

import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraftforge.fluids.FluidStack;

import com.newmaa.othtech.common.machine.single.HyperologyTier;
import com.newmaa.othtech.common.materials.OTHMaterials;

import gregtech.api.enums.GTValues;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.metatileentity.implementations.MTEBasicMachineWithRecipe.X;
import gregtech.api.objects.ItemData;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTRecipeBuilder;
import gregtech.api.util.GTUtility;
import gtPlusPlus.core.fluids.GTPPFluids;

public final class RecipesHyperology implements IRecipePool {

    @Override
    public void loadRecipes() {
        registerPolymethaneProcessing();

        for (HyperologyTier tier : HyperologyTier.values()) {
            Materials cable = switch (tier) {
                case MV -> Materials.Copper;
                case HV -> Materials.Gold;
                case EV -> Materials.Aluminium;
                case IV -> Materials.Tungsten;
                case LuV -> Materials.VanadiumGallium;
                case ZPM -> Materials.YttriumBariumCuprate;
            };
            GTModHandler.addMachineCraftingRecipe(
                tier.item.get(1),
                new Object[] { "CPC", "SHS", "MWM", 'C', X.CIRCUIT, 'P', X.PUMP, 'S',
                    OrePrefixes.dust.get(Materials.Antimony), 'H', X.HULL, 'M', X.MOTOR, 'W',
                    OrePrefixes.cableGt01.get(cable) },
                tier.voltageTier);
        }

        reaction(HyperologyTier.MV, 5, Materials.Antimony.getDust(2), GTUtility.getIntegratedCircuit(1))
            .itemOutputs(OTHMaterials.AntimonousAntimonide.getDust(1))
            .addTo(HYPEROLOGY_REACTOR);
        reaction(HyperologyTier.HV, 8).fluidInputs(Materials.Methane.getGas(144 * 16))
            .itemOutputs(OTHMaterials.Polymethane.getIngots(12))
            .addTo(HYPEROLOGY_REACTOR);
        reaction(HyperologyTier.EV, 10, OTHMaterials.AntimonousAntimonide.getDust(5))
            .itemOutputs(OTHMaterials.DiantimonyTriantimonide.getDust(2))
            .addTo(HYPEROLOGY_REACTOR);
        // Co + Fe + Fe = CoFFee. The other letter rearrangement is Cu + Al = Au + Cl.
        reaction(HyperologyTier.IV, 5, Materials.Cobalt.getDust(1), Materials.Iron.getDust(2))
            .itemOutputs(Materials.Coffee.getDust(3))
            .addTo(HYPEROLOGY_REACTOR);
        reaction(HyperologyTier.LuV, 8, Materials.Copper.getDust(2), Materials.Aluminium.getDust(2))
            .itemOutputs(Materials.Gold.getDust(2))
            .fluidOutputs(Materials.Chlorine.getGas(2000))
            .addTo(HYPEROLOGY_REACTOR);
        reaction(
            HyperologyTier.ZPM,
            15,
            OTHMaterials.DiantimonyTriantimonide.getDust(1),
            OTHMaterials.Polymethane.getPlates(1)).fluidInputs(Materials.CarbonDioxide.getGas(3000))
                .itemOutputs(new ItemStack(Items.diamond, 3))
                .fluidOutputs(Materials.Ozone.getGas(2000))
                .addTo(HYPEROLOGY_REACTOR);
        reaction(
            HyperologyTier.MV,
            10,
            GTOreDictUnificator.get(OrePrefixes.dust, Materials.Antimony, 1),
            GTUtility.getIntegratedCircuit(2)).fluidInputs(Materials.Nitrogen.getGas(4000))
                .itemOutputs(new ItemStack(Items.egg, 3))
                .addTo(HYPEROLOGY_REACTOR);
        reaction(HyperologyTier.EV, 20, GTUtility.getIntegratedCircuit(1))
            .fluidInputs(Materials.Oxygen.getGas(1000), Materials.Hydrogen.getGas(1000))
            .fluidOutputs(new FluidStack(GTPPFluids.HydrogenPeroxide, 1000))
            .addTo(HYPEROLOGY_REACTOR);
        reaction(HyperologyTier.MV, 5).itemOutputs(GTOreDictUnificator.get(OrePrefixes.dust, Materials.Aluminium, 2))
            .fluidInputs(Materials.SaltWater.getFluid(2000))
            .fluidOutputs(Materials.Nitrogen.getGas(1000), new FluidStack(GTPPFluids.Formaldehyde, 2000))
            .addTo(HYPEROLOGY_REACTOR);
        reaction(
            HyperologyTier.HV,
            10,
            GTOreDictUnificator.get(OrePrefixes.dust, Materials.Sulfur, 64),
            GTOreDictUnificator.get(OrePrefixes.dust, Materials.Carbon, 32))
                .fluidOutputs(new FluidStack(GTPPFluids.CarbonDisulfide, 32000))
                .addTo(HYPEROLOGY_REACTOR);
        concentrate(HyperologyTier.HV, 1, Materials.HydrochloricAcid, OTHMaterials.HCl10);
        concentrate(HyperologyTier.EV, 2, OTHMaterials.HCl10, OTHMaterials.HCl100);
        concentrate(HyperologyTier.IV, 4, OTHMaterials.HCl100, OTHMaterials.HCl1000);
        concentrate(HyperologyTier.LuV, 5, OTHMaterials.HCl1000, OTHMaterials.HCl10000);
        concentrate(HyperologyTier.ZPM, 6, OTHMaterials.HCl10000, OTHMaterials.HCl100000);
    }

    private static void registerPolymethaneProcessing() {
        Materials polymer = OTHMaterials.Polymethane;
        // These three heads normally have only a crafting recipe. Keep GT's material costs.
        // Four plates are also a subset of the wrench inputs, so require a selector for the blade.
        assembleHead(polymer, OrePrefixes.toolHeadBuzzSaw, polymer.getPlates(4), GTUtility.getIntegratedCircuit(4));
        assembleHead(
            polymer,
            OrePrefixes.toolHeadChainsaw,
            polymer.getPlates(2),
            Materials.Steel.getPlates(4),
            GTOreDictUnificator.get(OrePrefixes.ring, Materials.Steel, 2));
        assembleHead(
            polymer,
            OrePrefixes.toolHeadWrench,
            polymer.getPlates(4),
            GTOreDictUnificator.get(OrePrefixes.ring, Materials.Steel, 1),
            GTOreDictUnificator.get(OrePrefixes.screw, Materials.Steel, 2));

        // GT marks many hand recipes NOT_REMOVABLE. Filter their outputs after GT's load-complete pass.
        List<?> crafting = CraftingManager.getInstance()
            .getRecipeList();
        crafting.removeIf(entry -> entry instanceof IRecipe recipe && isPart(recipe.getRecipeOutput(), polymer));
    }

    private static boolean isPart(ItemStack output, Materials material) {
        if (output == null) return false;
        ItemData data = GTOreDictUnificator.getAssociation(output);
        if (data == null || data.mMaterial == null || data.mMaterial.mMaterial != material) return false;
        OrePrefixes prefix = data.mPrefix;
        return prefix != null && prefix != OrePrefixes.dust
            && prefix != OrePrefixes.dustSmall
            && prefix != OrePrefixes.dustTiny
            && prefix != OrePrefixes.ingot
            && prefix != OrePrefixes.nugget;
    }

    private static void assembleHead(Materials material, OrePrefixes head, ItemStack... inputs) {
        GTValues.RA.stdBuilder()
            .itemInputs(inputs)
            .itemOutputs(GTOreDictUnificator.get(head, material, 1))
            .duration(10 * GTRecipeBuilder.SECONDS)
            .eut(material.getProcessingMaterialTierEU())
            .addTo(RecipeMaps.assemblerRecipes);
    }

    /** The first two inputs show the minimum fuel for ignition, including for liquid reactions. */
    private static GTRecipeBuilder reaction(HyperologyTier tier, int seconds, ItemStack... reagents) {
        if (reagents.length > 2) throw new IllegalArgumentException("Only two reagent slots");
        ItemStack[] inputs = new ItemStack[2 + reagents.length];
        inputs[0] = Materials.Sulfur.getDust(1);
        inputs[1] = Materials.Boron.getDust(1);
        System.arraycopy(reagents, 0, inputs, 2, reagents.length);
        return GTValues.RA.stdBuilder()
            .itemInputs(inputs)
            .specialValue(tier.field)
            .eut(GTValues.VP[tier.voltageTier])
            .duration(seconds * GTRecipeBuilder.SECONDS);
    }

    private static void concentrate(HyperologyTier tier, int seconds, Materials from, Materials to) {
        reaction(tier, seconds).fluidInputs(from.getFluid(1000))
            .fluidOutputs(to.getFluid(100))
            .addTo(HYPEROLOGY_REACTOR);
    }
}
