package com.newmaa.othtech.recipe;

import static com.newmaa.othtech.common.recipemap.Recipemaps.HYPEROLOGY_REACTOR;
import static com.newmaa.othtech.common.recipemap.Recipemaps.LARGE_HYPEROLOGY_REACTOR;
import static com.newmaa.othtech.utils.Utils.setStackSize;
import static gregtech.api.enums.TierEU.RECIPE_EV;
import static gregtech.api.enums.TierEU.RECIPE_HV;
import static gregtech.api.enums.TierEU.RECIPE_IV;
import static gregtech.api.enums.TierEU.RECIPE_LuV;
import static gregtech.api.enums.TierEU.RECIPE_MV;
import static gregtech.api.enums.TierEU.RECIPE_ZPM;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraftforge.fluids.FluidStack;

import com.newmaa.othtech.common.OTHItemList;
import com.newmaa.othtech.common.machine.single.HyperologyTier;
import com.newmaa.othtech.common.materials.BWMaterials;
import com.newmaa.othtech.common.materials.OTHMaterials;

import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.interfaces.IRecipeMap;
import gregtech.api.metatileentity.implementations.MTEBasicMachineWithRecipe.X;
import gregtech.api.objects.ItemData;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTRecipeBuilder;
import gregtech.api.util.GTUtility;
import gtPlusPlus.core.fluids.GTPPFluids;

public final class RecipesHyperology implements IRecipePool {

    // Only the small reactor displays ignition fuel in its recipe. The large one uses dedicated buses.
    private static final IRecipeMap BOTH_REACTORS = builder -> {
        GTRecipeBuilder small = builder.copy();
        ItemStack[] reagents = small.getItemInputsBasic();
        ItemStack[] inputs = new ItemStack[2 + reagents.length];
        inputs[0] = Materials.Sulfur.getDust(1);
        inputs[1] = Materials.Boron.getDust(1);
        System.arraycopy(reagents, 0, inputs, 2, reagents.length);
        List<GTRecipe> added = new ArrayList<>(
            small.itemInputs(inputs)
                .addTo(HYPEROLOGY_REACTOR));
        added.addAll(builder.addTo(LARGE_HYPEROLOGY_REACTOR));
        return added;
    };

    @Override
    public void loadRecipes() {
        registerPolymethaneProcessing();
        registerReactors();
        registerMaterialsRecipes();
        registerAntimonyDiamondRecipes();
        registerCasingsRecipes();
        registerFieldGeneratorRecipes();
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

        GTRecipeBuilder.builder()
            .itemInputs(
                OTHItemList.HyperologyIV.get(1),
                ItemList.Robot_Arm_IV.get(4),
                BWMaterials.AntimonousAntimonide.get(OrePrefixes.dust, 4),
                new Object[] { OrePrefixes.circuit.get(Materials.IV), 16 })
            .fluidInputs(Materials.Ozone.getGas(16000))
            .itemOutputs(OTHItemList.LargeHyperologyReactor.get(1))
            .duration(51 * GTRecipeBuilder.SECONDS)
            .eut(RECIPE_IV)
            .addTo(RecipeMaps.assemblerRecipes);
    }

    private static void registerFieldGeneratorRecipes() {
        GTRecipeBuilder.builder()
            .itemInputs(
                OTHItemList.LargeHyperologyReactor.get(8),
                OTHItemList.HyperologyZPM.get(8),
                OTHItemList.GadoliniumBerylliumCasing.get(16),
                OTHItemList.RodinCoilZPM.get(16),
                ItemList.Field_Generator_ZPM.get(8),
                new Object[] { OrePrefixes.circuit.get(Materials.ZPM), 51 })
            .fluidInputs(BWMaterials.ExcitedAntimony.getFluidOrGas(5100))
            .itemOutputs(OTHItemList.ExtraLargeAntimonyFieldGenerator.get(1))
            .duration(510 * GTRecipeBuilder.SECONDS)
            .eut(RECIPE_ZPM)
            .addTo(RecipeMaps.assemblerRecipes);

        GTRecipeBuilder.builder()
            .itemInputs(
                ItemList.Hatch_Output_ZPM.get(1),
                OTHItemList.GadoliniumBerylliumCasing.get(1),
                OTHItemList.AntimonyFieldCollimator.get(4),
                ItemList.Emitter_ZPM.get(2),
                new Object[] { OrePrefixes.circuit.get(Materials.ZPM), 4 })
            .fluidInputs(BWMaterials.ExcitedAntimony.getFluidOrGas(510))
            .itemOutputs(OTHItemList.AntimonyFieldTransmitterHatch.get(1))
            .duration(51 * GTRecipeBuilder.SECONDS)
            .eut(RECIPE_ZPM)
            .addTo(RecipeMaps.assemblerRecipes);

        GTRecipeBuilder.builder()
            .itemInputs(
                ItemList.Hatch_Input_ZPM.get(1),
                OTHItemList.GadoliniumBerylliumCasing.get(1),
                OTHItemList.IndustrialFieldConcentrator.get(1),
                ItemList.Sensor_ZPM.get(2),
                new Object[] { OrePrefixes.circuit.get(Materials.ZPM), 4 })
            .fluidInputs(BWMaterials.ExcitedAntimony.getFluidOrGas(510))
            .itemOutputs(OTHItemList.AntimonyFieldReceiverHatch.get(1))
            .duration(51 * GTRecipeBuilder.SECONDS)
            .eut(RECIPE_ZPM)
            .addTo(RecipeMaps.assemblerRecipes);
    }

    void registerReactors() {
        reaction(HyperologyTier.MV, 5, Materials.Antimony.getDust(2), GTUtility.getIntegratedCircuit(1))
            .itemOutputs(BWMaterials.AntimonousAntimonide.get(OrePrefixes.dust, 1))
            .addTo(BOTH_REACTORS);
        reaction(HyperologyTier.HV, 8, kagamineleniumCatalyst(), GTUtility.getIntegratedCircuit(2))
            .fluidInputs(Materials.Methane.getGas(144 * 16))
            .itemOutputs(OTHMaterials.Polymethane.getIngots(12))
            .addTo(BOTH_REACTORS);
        reaction(HyperologyTier.EV, 8, kagamineleniumCatalyst(), GTUtility.getIntegratedCircuit(1))
            .fluidInputs(Materials.Methane.getGas(144 * 16))
            .fluidOutputs(OTHMaterials.Polymethane.getMolten(144 * 16))
            .addTo(LARGE_HYPEROLOGY_REACTOR);
        reaction(HyperologyTier.HV, 10, BWMaterials.AntimonousAntimonide.get(OrePrefixes.dust, 5))
            .itemOutputs(BWMaterials.DiantimonyTriantimonide.get(OrePrefixes.dust, 2))
            .addTo(BOTH_REACTORS);
        // Co + Fe + Fe = CoFFee. The other letter rearrangement is Cu + Al = Au + Cl.
        reaction(HyperologyTier.MV, 5, Materials.Cobalt.getDust(1), Materials.Iron.getDust(2))
            .itemOutputs(Materials.Coffee.getDust(3))
            .addTo(BOTH_REACTORS);
        reaction(HyperologyTier.EV, 8, Materials.Copper.getDust(2), Materials.Aluminium.getDust(2))
            .itemOutputs(Materials.Gold.getDust(2))
            .fluidOutputs(Materials.Chlorine.getGas(2000))
            .addTo(BOTH_REACTORS);
        reaction(
            HyperologyTier.IV,
            15,
            BWMaterials.DiantimonyTriantimonide.get(OrePrefixes.dust, 1),
            OTHMaterials.Polymethane.getPlates(1)).fluidInputs(Materials.CarbonDioxide.getGas(3000))
                .itemOutputs(new ItemStack(Items.diamond, 3))
                .fluidOutputs(Materials.Ozone.getGas(2000))
                .addTo(BOTH_REACTORS);
        reaction(
            HyperologyTier.MV,
            10,
            GTOreDictUnificator.get(OrePrefixes.dust, Materials.Antimony, 1),
            GTUtility.getIntegratedCircuit(2)).fluidInputs(Materials.Nitrogen.getGas(4000))
                .itemOutputs(new ItemStack(Items.egg, 3))
                .addTo(BOTH_REACTORS);
        reaction(HyperologyTier.EV, 20, GTUtility.getIntegratedCircuit(1))
            .fluidInputs(Materials.Oxygen.getGas(1000), Materials.Hydrogen.getGas(1000))
            .fluidOutputs(new FluidStack(GTPPFluids.HydrogenPeroxide, 1000))
            .addTo(BOTH_REACTORS);
        reaction(HyperologyTier.MV, 5).itemOutputs(GTOreDictUnificator.get(OrePrefixes.dust, Materials.Aluminium, 2))
            .fluidInputs(Materials.SaltWater.getFluid(2000))
            .fluidOutputs(Materials.Nitrogen.getGas(1000), new FluidStack(GTPPFluids.Formaldehyde, 2000))
            .addTo(BOTH_REACTORS);
        reaction(
            HyperologyTier.HV,
            10,
            GTOreDictUnificator.get(OrePrefixes.dust, Materials.Sulfur, 64),
            GTOreDictUnificator.get(OrePrefixes.dust, Materials.Carbon, 32))
                .fluidOutputs(new FluidStack(GTPPFluids.CarbonDisulfide, 32000))
                .addTo(LARGE_HYPEROLOGY_REACTOR);
        concentrate(HyperologyTier.HV, 1, Materials.HydrochloricAcid, OTHMaterials.HCl10);
        concentrate(HyperologyTier.EV, 2, OTHMaterials.HCl10, OTHMaterials.HCl100);
        concentrate(HyperologyTier.IV, 4, OTHMaterials.HCl100, OTHMaterials.HCl1000);
        concentrate(HyperologyTier.LuV, 5, OTHMaterials.HCl1000, OTHMaterials.HCl10000);
        concentrate(HyperologyTier.ZPM, 6, OTHMaterials.HCl10000, OTHMaterials.HCl100000);
        GTRecipeBuilder.builder()
            .specialValue(500)
            .itemInputs(OTHItemList.dustIrOsSmM.get(1))
            .itemOutputs(OTHItemList.ingotDogM.get(1))
            .duration(100)
            .eut(114514)
            .addTo(LARGE_HYPEROLOGY_REACTOR);
    }

    void registerMaterialsRecipes() {
        GTRecipeBuilder.builder()
            .itemInputsUnsafe(setStackSize(Materials.Antimony.getDust(1), 250))
            .itemOutputs(setStackSize(BWMaterials.PlutoniumAntimonyAlloy.get(OrePrefixes.ingotHot, 1), 251))
            .fluidInputs(Materials.Plutonium.getMolten(144))
            .duration(50 * GTRecipeBuilder.SECONDS)
            .eut(RECIPE_EV)
            .addTo(RecipeMaps.vacuumFreezerRecipes);
        GTRecipeBuilder.builder()
            .itemInputsUnsafe(setStackSize(BWMaterials.PlutoniumAntimonyAlloy.get(OrePrefixes.ingotHot, 1), 1))
            .itemOutputs(setStackSize(BWMaterials.PlutoniumAntimonyAlloy.get(OrePrefixes.ingot, 1), 1))
            .fluidInputs(Materials.Water.getFluid(1230))
            .specialValue(-114514)
            .duration(123 * GTRecipeBuilder.SECONDS)
            .eut(RECIPE_MV)
            .addTo(RecipeMaps.blastFurnaceRecipes);
        GTRecipeBuilder.builder()
            .itemInputs(
                GTUtility.getIntegratedCircuit(17),
                Materials.Niobium.getDust(1),
                Materials.Titanium.getDust(1),
                Materials.Magnesium.getDust(1))
            .itemOutputs(BWMaterials.NiobiumTitaniumMagnesiumAlloy.get(OrePrefixes.dust, 3))
            .eut(RECIPE_EV)
            .duration(3 * 20)
            .addTo(RecipeMaps.mixerRecipes);
        GTRecipeBuilder.builder()
            .itemInputs(
                GTUtility.getIntegratedCircuit(17),
                Materials.Niobium.getDust(1),
                Materials.Titanium.getDust(1),
                Materials.Magnesium.getDust(1))
            .itemOutputs(BWMaterials.NiobiumTitaniumMagnesiumAlloy.get(OrePrefixes.dust, 3))
            .eut(RECIPE_EV)
            .duration(3 * 20)
            .addTo(RecipeMaps.mixerNonCellRecipes);
        GTRecipeBuilder.builder()
            .itemInputs(Materials.Gadolinium.getDust(1), Materials.Beryllium.getDust(1))
            .itemOutputs(BWMaterials.GadoliniumBerylliumAlloy.get(OrePrefixes.dust, 2))
            .eut(RECIPE_IV)
            .duration(3 * GTRecipeBuilder.SECONDS)
            .addTo(RecipeMaps.mixerRecipes, RecipeMaps.mixerNonCellRecipes);
    }

    private static void registerAntimonyDiamondRecipes() {
        var salt = BWMaterials.AnhydrousAntimonySuperchloride;
        var amorphous = BWMaterials.AmorphousAntimony;
        var excited = BWMaterials.ExcitedAntimony;
        var diamond = BWMaterials.AntimonyDiamond;

        // The two field-free steps recycle the hydrogen and return enough acid for the next batch.
        GTRecipeBuilder.builder()
            .itemInputs(Materials.Antimony.getDust(10), GTUtility.getIntegratedCircuit(10))
            .fluidInputs(OTHMaterials.HCl10.getFluid(3000))
            .itemOutputs(salt.get(OrePrefixes.dust, 1))
            .fluidOutputs(Materials.Hydrogen.getGas(15000))
            .duration(20 * GTRecipeBuilder.SECONDS)
            .eut(RECIPE_HV)
            .addTo(RecipeMaps.multiblockChemicalReactorRecipes);
        GTRecipeBuilder.builder()
            .itemInputs(salt.get(OrePrefixes.dust, 1))
            .fluidInputs(Materials.Hydrogen.getGas(15000))
            .itemOutputs(amorphous.get(OrePrefixes.dust, 10))
            .fluidOutputs(Materials.HydrochloricAcid.getFluid(30000))
            .duration(30 * GTRecipeBuilder.SECONDS)
            .eut(RECIPE_EV)
            .addTo(RecipeMaps.multiblockChemicalReactorRecipes);

        // The first large reactor needs gems, so the IV single block must support excitation.
        reaction(
            HyperologyTier.IV,
            30,
            amorphous.get(OrePrefixes.dust, 10),
            BWMaterials.DiantimonyTriantimonide.get(OrePrefixes.dust, 1)).fluidInputs(Materials.Argon.getGas(4000))
                .fluidOutputs(excited.getFluidOrGas(1440))
                .addTo(BOTH_REACTORS);
        GTRecipeBuilder.builder()
            .fluidInputs(excited.getFluidOrGas(1440))
            .itemOutputs(diamond.get(OrePrefixes.gem, 10))
            .duration(40 * GTRecipeBuilder.SECONDS)
            .eut(RECIPE_IV)
            .addTo(RecipeMaps.vacuumFreezerRecipes);

        // Direct crystallization needs a stronger field than the normal LuV tier.
        reaction(HyperologyTier.LuV, 20, amorphous.get(OrePrefixes.dust, 64), kagamineleniumCatalyst())
            .specialValue(250)
            .fluidInputs(Materials.LiquidNitrogen.getFluid(8000))
            .itemOutputs(diamond.get(OrePrefixes.gem, 64))
            .fluidOutputs(Materials.Nitrogen.getGas(8000))
            .addTo(LARGE_HYPEROLOGY_REACTOR);
    }

    void registerCasingsRecipes() {
        var puSb = BWMaterials.PlutoniumAntimonyAlloy;
        var nbTiMg = BWMaterials.NiobiumTitaniumMagnesiumAlloy;
        Materials polymer = OTHMaterials.Polymethane;

        GTRecipeBuilder.builder()
            .itemInputs(
                puSb.get(OrePrefixes.plate, 6),
                GTOreDictUnificator.get(OrePrefixes.frameGt, Materials.TungstenSteel, 1),
                polymer.getPlates(2))
            .fluidInputs(Materials.SolderingAlloy.getMolten(144))
            .itemOutputs(OTHItemList.PlutoniumAntimonyCasing.get(4))
            .duration(10 * GTRecipeBuilder.SECONDS)
            .eut(RECIPE_EV)
            .addTo(RecipeMaps.assemblerRecipes);

        GTRecipeBuilder.builder()
            .itemInputs(
                BWMaterials.GadoliniumBerylliumAlloy.get(OrePrefixes.plate, 6),
                GTOreDictUnificator.get(OrePrefixes.frameGt, Materials.TungstenSteel, 1),
                polymer.getPlates(2))
            .fluidInputs(Materials.SolderingAlloy.getMolten(144))
            .itemOutputs(OTHItemList.GadoliniumBerylliumCasing.get(4))
            .duration(10 * GTRecipeBuilder.SECONDS)
            .eut(RECIPE_IV)
            .addTo(RecipeMaps.assemblerRecipes);

        GTRecipeBuilder.builder()
            .itemInputs(
                puSb.get(OrePrefixes.plate, 4),
                GTOreDictUnificator.get(OrePrefixes.pipeMedium, Materials.Titanium, 4),
                GTOreDictUnificator.get(OrePrefixes.frameGt, Materials.TungstenSteel, 1))
            .fluidInputs(polymer.getMolten(288))
            .itemOutputs(OTHItemList.PlutoniumAntimonyPipeCasing.get(8))
            .duration(8 * GTRecipeBuilder.SECONDS)
            .eut(RECIPE_EV)
            .addTo(RecipeMaps.assemblerRecipes);

        GTRecipeBuilder.builder()
            .itemInputs(
                GTOreDictUnificator.get(OrePrefixes.foil, OTHMaterials.Kagaminelenium, 16),
                puSb.get(OrePrefixes.plate, 4),
                GTOreDictUnificator.get(OrePrefixes.wireGt04, Materials.NiobiumTitanium, 4),
                polymer.getPlates(4),
                BWMaterials.DiantimonyTriantimonide.get(OrePrefixes.dust, 2))
            .fluidInputs(polymer.getMolten(576))
            .itemOutputs(OTHItemList.RodinCoilIV.get(2))
            .duration(15 * GTRecipeBuilder.SECONDS)
            .eut(RECIPE_IV)
            .addTo(RecipeMaps.assemblerRecipes);

        GTRecipeBuilder.builder()
            .itemInputs(
                nbTiMg.get(OrePrefixes.plate, 6),
                GTOreDictUnificator.get(OrePrefixes.wireGt04, Materials.NiobiumTitanium, 4),
                ItemList.Emitter_EV.get(2),
                new Object[] { OrePrefixes.circuit.get(Materials.EV), 2 },
                BWMaterials.AntimonousAntimonide.get(OrePrefixes.dust, 8))
            .fluidInputs(polymer.getMolten(288))
            .itemOutputs(OTHItemList.HyperologyExcitationCasing.get(2))
            .duration(15 * GTRecipeBuilder.SECONDS)
            .eut(RECIPE_IV)
            .addTo(RecipeMaps.assemblerRecipes);

        GTRecipeBuilder.builder()
            .itemInputs(
                OTHItemList.PlutoniumAntimonyCasing.get(1),
                ItemList.Emitter_IV.get(2),
                new Object[] { OrePrefixes.circuit.get(Materials.IV), 2 },
                nbTiMg.get(OrePrefixes.plate, 4),
                GTOreDictUnificator.get(OrePrefixes.foil, OTHMaterials.Kagaminelenium, 16))
            .fluidInputs(polymer.getMolten(576))
            .itemOutputs(OTHItemList.HyperologyElectronGenerator.get(1))
            .duration(30 * GTRecipeBuilder.SECONDS)
            .eut(RECIPE_IV)
            .addTo(RecipeMaps.assemblerRecipes);

        GTRecipeBuilder.builder()
            .itemInputs(
                puSb.get(OrePrefixes.plateDouble, 4),
                OTHItemList.HyperologyElectronGenerator.get(1),
                new ItemStack(Items.iron_helmet, 1),
                BWMaterials.AntimonyDiamond.get(OrePrefixes.gem, 4),
                BWMaterials.DiantimonyTriantimonide.get(OrePrefixes.dust, 8))
            .fluidInputs(nbTiMg.getMolten(576))
            .itemOutputs(OTHItemList.IndustrialFieldConcentrator.get(1))
            .duration(30 * GTRecipeBuilder.SECONDS)
            .eut(RECIPE_IV)
            .addTo(RecipeMaps.assemblerRecipes);

        GTRecipeBuilder.builder()
            .itemInputs(
                OTHItemList.PlutoniumAntimonyCasing.get(2),
                BWMaterials.AntimonyDiamond.get(OrePrefixes.gem, 2),
                ItemList.Sensor_EV.get(2),
                nbTiMg.get(OrePrefixes.plate, 4),
                new Object[] { OrePrefixes.circuit.get(Materials.EV), 2 })
            .fluidInputs(polymer.getMolten(288))
            .itemOutputs(OTHItemList.AntimonyFieldCollimator.get(2))
            .duration(20 * GTRecipeBuilder.SECONDS)
            .eut(RECIPE_IV)
            .addTo(RecipeMaps.assemblerRecipes);

        GTRecipeBuilder.builder()
            .itemInputs(
                OTHItemList.RodinCoilIV.get(2),
                nbTiMg.get(OrePrefixes.plateDouble, 4),
                GTOreDictUnificator.get(OrePrefixes.foil, OTHMaterials.Kagaminelenium, 32),
                ItemList.Emitter_LuV.get(1),
                new Object[] { OrePrefixes.circuit.get(Materials.LuV), 2 })
            .fluidInputs(polymer.getMolten(1152))
            .itemOutputs(OTHItemList.RodinCoilLuV.get(2))
            .duration(20 * GTRecipeBuilder.SECONDS)
            .eut(RECIPE_LuV)
            .addTo(RecipeMaps.assemblerRecipes);

        GTRecipeBuilder.builder()
            .itemInputs(
                OTHItemList.RodinCoilLuV.get(2),
                BWMaterials.AntimonyDiamond.get(OrePrefixes.gem, 8),
                GTOreDictUnificator.get(OrePrefixes.foil, OTHMaterials.Kagaminelenium, 64),
                ItemList.Emitter_ZPM.get(1),
                new Object[] { OrePrefixes.circuit.get(Materials.ZPM), 2 })
            .fluidInputs(nbTiMg.getMolten(1152))
            .itemOutputs(OTHItemList.RodinCoilZPM.get(2))
            .duration(30 * GTRecipeBuilder.SECONDS)
            .eut(RECIPE_ZPM)
            .addTo(RecipeMaps.assemblerRecipes);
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

    private static ItemStack kagamineleniumCatalyst() {
        // getDust(0) rejects the lookup. Only the recipe stack should have zero size.
        return GTUtility.copyAmount(0, OTHMaterials.Kagaminelenium.getDust(1));
    }

    private static GTRecipeBuilder reaction(HyperologyTier tier, int seconds, ItemStack... reagents) {
        if (reagents.length > 2) throw new IllegalArgumentException("Only two reagent slots");
        return GTValues.RA.stdBuilder()
            .itemInputs(reagents)
            .specialValue(tier.field)
            .eut(GTValues.VP[tier.voltageTier])
            .duration(seconds * GTRecipeBuilder.SECONDS);
    }

    private static void concentrate(HyperologyTier tier, int seconds, Materials from, Materials to) {
        reaction(tier, seconds).fluidInputs(from.getFluid(1000))
            .fluidOutputs(to.getFluid(100))
            .addTo(BOTH_REACTORS);
    }
}
