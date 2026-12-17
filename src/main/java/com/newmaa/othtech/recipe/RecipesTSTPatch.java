package com.newmaa.othtech.recipe;

import static gregtech.api.enums.TierEU.RECIPE_UHV;
import static gregtech.api.enums.TierEU.RECIPE_UMV;
import static gregtech.api.util.GTOreDictUnificator.get;
import static gregtech.api.util.GTRecipeBuilder.HOURS;
import static gregtech.api.util.GTRecipeBuilder.SECONDS;
import static gregtech.api.util.GTRecipeConstants.AssemblyLine;
import static gregtech.api.util.GTRecipeConstants.RESEARCH_ITEM;
import static gregtech.api.util.GTRecipeConstants.SCANNING;
import static gtPlusPlus.core.material.MaterialsElements.STANDALONE.CELESTIAL_TUNGSTEN;
import static gtPlusPlus.core.material.MaterialsElements.STANDALONE.HYPOGEN;

import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.dreammaster.item.NHItemList;
import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.common.OTHItemList;

import goodgenerator.items.GGMaterial;
import goodgenerator.util.ItemRefer;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTUtility;
import gregtech.api.util.recipe.Scanning;
import gtPlusPlus.core.material.MaterialsAlloy;
import gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList;
import tectech.thing.CustomItemList;

/**
 * No-TST casing recipes adapted from Nxer and contributors, Twist Space Technology 0.8.0,
 * GTCMMachineRecipes and DSPRecipePool (GPL-3.0-only). See docs/tst-compatibility.md.
 */
public final class RecipesTSTPatch implements IRecipePool {

    @Override
    public void loadRecipes() {
        // TT:12 does not require mutated living solder.
        GTValues.RA.stdBuilder()
            .itemInputs(
                CustomItemList.eM_Containment.get(1),
                OTHItemList.dustIrOsSmM.get(1),
                get(OrePrefixes.plateDense, Materials.TranscendentMetal, 16),
                HYPOGEN.getFoil(64),
                CELESTIAL_TUNGSTEN.getScrew(64),
                CELESTIAL_TUNGSTEN.getRing(64),
                ItemList.Field_Generator_UIV.get(1))
            .fluidInputs(GGMaterial.preciousMetalAlloy.getMolten(144 * 64))
            .itemOutputs(CustomItemList.eM_Ultimate_Containment.get(1))
            .eut(RECIPE_UMV)
            .duration(300 * SECONDS)
            .addTo(RecipeMaps.assemblerRecipes);

        Fluid solder = FluidRegistry.getFluid("molten.mutatedlivingsolder");
        if (solder == null) {
            OTHTechnology.LOG.error("Skipping TT casings 6, 9 and 10: missing molten.mutatedlivingsolder");
            return;
        }

        GTValues.RA.stdBuilder()
            .itemInputs(
                GTUtility.getIntegratedCircuit(10),
                CustomItemList.eM_Hollow.get(4),
                ItemList.Field_Generator_UHV.get(8),
                ItemList.Field_Generator_UV.get(16),
                ItemList.Field_Generator_ZPM.get(64),
                ItemRefer.Advanced_Radiation_Protection_Plate.get(16),
                CustomItemList.eM_Power.get(4),
                new Object[] { OrePrefixes.circuit.get(Materials.UHV), 6 },
                get(OrePrefixes.wireGt04, Materials.SuperconductorUHV, 2))
            .fluidInputs(new FluidStack(solder, 144 * 32))
            .itemOutputs(CustomItemList.eM_Containment_Field.get(4))
            .eut(RECIPE_UHV)
            .duration(60 * SECONDS)
            .addTo(RecipeMaps.assemblerRecipes);

        // Preserve all 16 assembly line slots, including repeated plates and lenses.
        GTValues.RA.stdBuilder()
            .metadata(RESEARCH_ITEM, CustomItemList.eM_Coil.get(1))
            .metadata(SCANNING, new Scanning(2 * HOURS, 30))
            .itemInputs(
                CustomItemList.eM_Hollow.get(4),
                OTHItemList.LeekBox.get(8),
                CustomItemList.eM_Coil.get(8),
                NHItemList.HighEnergyFlowCircuit.get(4),
                ItemList.Field_Generator_UEV.get(24),
                ItemList.Casing_Assembler.get(24),
                ItemList.Casing_Gearbox_TungstenSteel.get(24),
                new Object[] { OrePrefixes.circuit.get(Materials.UIV), 24 },
                get(OrePrefixes.plateDense, Materials.CosmicNeutronium, 64),
                GregtechItemList.Laser_Lens_Special.get(2),
                GregtechItemList.Laser_Lens_Special.get(2),
                get(OrePrefixes.plateDense, Materials.CosmicNeutronium, 64),
                get(OrePrefixes.plateDense, Materials.CosmicNeutronium, 64),
                get(OrePrefixes.plateDense, Materials.Neutronium, 64),
                get(OrePrefixes.plateDense, Materials.Neutronium, 64),
                get(OrePrefixes.plateDense, Materials.CosmicNeutronium, 64))
            .fluidInputs(
                new FluidStack(solder, 1024 * 144),
                Materials.UUMatter.getFluid(64_000),
                Materials.Osmiridium.getMolten(144 * 256),
                Materials.SuperconductorUEVBase.getMolten(32 * 144))
            .itemOutputs(CustomItemList.eM_Spacetime.get(1))
            .eut(RECIPE_UHV)
            .duration(512 * SECONDS)
            .addTo(AssemblyLine);

        GTValues.RA.stdBuilder()
            .metadata(RESEARCH_ITEM, ItemList.Machine_Multi_PlasmaForge.get(1))
            .metadata(SCANNING, new Scanning(24 * HOURS, 30))
            .itemInputs(
                get(OrePrefixes.frameGt, Materials.SpaceTime, 16),
                CustomItemList.eM_Ultimate_Containment.get(4),
                ItemList.Casing_Dim_Bridge.get(4),
                ItemList.Casing_Dim_Injector.get(4),
                OTHItemList.dustIrOsSmM.get(4),
                ItemList.Field_Generator_UMV.get(3),
                ItemList.Emitter_UMV.get(6),
                new Object[] { OrePrefixes.circuit.get(Materials.UMV), 1 },
                OTHItemList.LeekBox.get(24),
                OTHItemList.dustLookNEIM.get(32),
                get(OrePrefixes.ring, Materials.TranscendentMetal, 16),
                get(OrePrefixes.stickLong, Materials.TranscendentMetal, 16),
                get(OrePrefixes.plateDense, Materials.TranscendentMetal, 8))
            .fluidInputs(
                new FluidStack(solder, 144 * 128),
                MaterialsAlloy.PIKYONIUM.getFluidStack(144 * 64),
                Materials.UUMatter.getFluid(64_000),
                Materials.ExcitedDTEC.getFluid(16_000))
            .itemOutputs(CustomItemList.eM_Teleportation.get(1))
            .eut(RECIPE_UMV)
            .duration(120 * SECONDS)
            .addTo(AssemblyLine);
    }
}
