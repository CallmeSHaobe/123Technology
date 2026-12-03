package com.newmaa.othtech.recipe;

import com.newmaa.othtech.common.OTHItemList;
import com.newmaa.othtech.common.recipemap.EntanglementPointCostKey;
import com.newmaa.othtech.common.recipemap.Recipemaps;

import gregtech.api.enums.GTValues;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.TierEU;
import gregtech.api.util.GTOreDictUnificator;

public final class RecipesEntanglement implements IRecipePool {

    @Override
    public void loadRecipes() {
        // No standalone exotic substrate is registered yet; the UEV wire is the physical carrier for now.
        GTValues.RA.stdBuilder()
            .itemInputs(GTOreDictUnificator.get(OrePrefixes.wireGt01, Materials.SuperconductorUEV, 1))
            .itemOutputs(OTHItemList.ExoticEntanglementResolverArray.get(1))
            .metadata(EntanglementPointCostKey.INSTANCE, 1L)
            .duration(5 * 20)
            .eut(TierEU.UHV)
            .addTo(Recipemaps.ExoticEntanglementResolver);
    }
}
