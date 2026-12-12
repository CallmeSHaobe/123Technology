package com.newmaa.othtech.recipe;

import static com.newmaa.othtech.recipe.RecipesCircuit.getAstralArray;

import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.newmaa.othtech.common.OTHItemList;
import com.newmaa.othtech.common.recipemap.Recipemaps;
import com.newmaa.othtech.utils.RecipeFluids;
import com.newmaa.othtech.utils.RecipeStacks;

import fox.spiteful.avaritia.items.LudicrousItems;
import gregtech.api.GregTechAPI;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.Mods;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.TierEU;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTUtility;
import gtPlusPlus.core.material.MaterialsAlloy;
import gtPlusPlus.core.material.MaterialsElements;
import gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList;
import gtPlusPlus.xmod.gregtech.common.items.MetaGeneratedItemIDs;
import tectech.thing.casing.TTCasingsContainer;

public class RecipesBBPF implements IRecipePool {

    @Override
    public void loadRecipes() {
        final RecipeMap<?> bbpf = Recipemaps.BBPF;
        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Robot_Arm_UXV.get(0), Materials.Gold.getDust(64))
            .fluidOutputs(
                new FluidStack(
                    FluidRegistry.getFluid(RecipeFluids.registryName(Materials.Sunnarium.mStandardMoltenFluid)),
                    144 * 64))
            .duration(100)
            .eut(123123123)
            .addTo(bbpf);
        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Robot_Arm_UXV.get(0),
                GTOreDictUnificator.get(OrePrefixes.dust, Materials.Glowstone, 64))
            .fluidOutputs(
                new FluidStack(
                    FluidRegistry.getFluid(RecipeFluids.registryName(Materials.Sunnarium.mStandardMoltenFluid)),
                    288 * 64))

            .duration(50)
            .eut(123123123)
            .addTo(bbpf);
        GTValues.RA.stdBuilder()
            .itemInputs(
                (GregTechAPI.sPreloadStarted && Mods.TecTech.isModLoaded()
                    ? RecipeStacks.exact(0, TTCasingsContainer.SpacetimeCompressionFieldGenerators, 2)
                    : null),
                ItemList.Field_Generator_UMV.get(1))
            .fluidInputs(
                new FluidStack(
                    FluidRegistry.getFluid(RecipeFluids.registryName(Materials.Neutronium.mStandardMoltenFluid)),
                    5760))
            .fluidOutputs(
                new FluidStack(
                    FluidRegistry.getFluid(RecipeFluids.registryName(Materials.WhiteDwarfMatter.mStandardMoltenFluid)),
                    3600))
            .duration(4000)
            .eut(2000000000)
            .addTo(bbpf);
        GTValues.RA.stdBuilder()
            .itemInputs(
                (GregTechAPI.sPreloadStarted && Mods.TecTech.isModLoaded()
                    ? RecipeStacks.exact(0, TTCasingsContainer.SpacetimeCompressionFieldGenerators, 5)
                    : null),
                ItemList.Field_Generator_UMV.get(2))
            .fluidInputs(
                new FluidStack(
                    FluidRegistry.getFluid(RecipeFluids.registryName(Materials.CosmicNeutronium.mStandardMoltenFluid)),
                    5760))
            .fluidOutputs(
                new FluidStack(
                    FluidRegistry.getFluid(RecipeFluids.registryName(Materials.BlackDwarfMatter.mStandardMoltenFluid)),
                    3600))
            .duration(8000)
            .eut(2000000000)
            .addTo(bbpf);
        GTValues.RA.stdBuilder()
            .fluidInputs(Materials.ExcitedDTSC.getFluid(11116 / 4), Materials.Glass.getMolten(294912 * 2))
            .fluidOutputs(
                Materials.DTR.getFluid(11116 * 4),
                FluidRegistry.getFluidStack(
                    RecipeFluids.gtppMoltenName(MaterialsElements.STANDALONE.CHRONOMATIC_GLASS),
                    294912 * 2))
            .eut(TierEU.MAX)
            .duration(20 * 20)
            .addTo(bbpf);
        GTValues.RA.stdBuilder()
            .fluidInputs(Materials.ExcitedDTEC.getFluid(123))
            .itemInputs(new ItemStack(Items.stick, 1))
            .fluidOutputs(Materials.DTR.getFluid(1200))
            .eut(TierEU.MAX)
            .duration(2 * 20)
            .addTo(bbpf);
        GTValues.RA.stdBuilder()
            .itemInputs(
                (GregTechAPI.sPreloadStarted && Mods.TecTech.isModLoaded()
                    ? RecipeStacks.exact(0, TTCasingsContainer.SpacetimeCompressionFieldGenerators, 8)
                    : null),
                getAstralArray(0))
            .fluidInputs(
                new FluidStack(
                    FluidRegistry.getFluid(RecipeFluids.registryName(Materials.SpaceTime.mStandardMoltenFluid)),
                    16 * 144),
                new FluidStack(FluidRegistry.getFluid(RecipeFluids.registryName(Materials.RawStarMatter.mFluid)), 10))
            .fluidOutputs(
                new FluidStack(
                    FluidRegistry.getFluid(RecipeFluids.registryName(Materials.Infinity.mStandardMoltenFluid)),
                    576),
                new FluidStack(
                    FluidRegistry.getFluid(RecipeFluids.gtppMoltenName(MaterialsElements.STANDALONE.HYPOGEN)),
                    288))

            .duration(400 * 20)
            .eut(2000000000)
            .addTo(bbpf);
        GTValues.RA.stdBuilder()
            .itemInputs(
                GTUtility.getIntegratedCircuit(8),
                OTHItemList.beeISAM.get(0),
                RecipeStacks.exact(64, LudicrousItems.resource, 5))
            .fluidInputs(
                new FluidStack(
                    FluidRegistry.getFluidID(RecipeFluids.registryName(Materials.ExcitedDTSC.mFluid)),
                    181968))
            .fluidOutputs(
                new FluidStack(
                    FluidRegistry.getFluidID(RecipeFluids.registryName(Materials.Infinity.mStandardMoltenFluid)),
                    2359296))

            .eut(Integer.MAX_VALUE)
            .duration(200 * 20)
            .addTo(bbpf);
        GTValues.RA.stdBuilder()
            .itemInputs(
                GTUtility.getIntegratedCircuit(8),
                OTHItemList.beeISAM.get(0),
                (GregTechAPI.sPreloadStarted && Mods.GTPlusPlus.isModLoaded()
                    && GregtechItemList.Compressed_Fusion_Reactor.hasBeenSet()
                        ? RecipeStacks.exact(
                            0,
                            GregtechItemList.Compressed_Fusion_Reactor.getItem(),
                            32000 + MetaGeneratedItemIDs.Compressed_Fusion_Reactor.ID)
                        : null))
            .fluidInputs(
                new FluidStack(
                    FluidRegistry.getFluidID(RecipeFluids.registryName(Materials.Neutronium.mStandardMoltenFluid)),
                    115200),
                new FluidStack(FluidRegistry.getFluidID(RecipeFluids.gtppMoltenName(MaterialsAlloy.QUANTUM)), 57600),
                new FluidStack(
                    FluidRegistry.getFluidID(RecipeFluids.registryName(Materials.Infinity.mStandardMoltenFluid)),
                    14400),
                new FluidStack(
                    FluidRegistry.getFluidID(RecipeFluids.registryName(Materials.ExcitedDTSC.mFluid)),
                    10000))
            .fluidOutputs(
                new FluidStack(
                    FluidRegistry.getFluidID(RecipeFluids.gtppMoltenName(MaterialsElements.STANDALONE.HYPOGEN)),
                    230400))

            .eut(Integer.MAX_VALUE)
            .duration(400 * 20)
            .addTo(bbpf);

    }
}
