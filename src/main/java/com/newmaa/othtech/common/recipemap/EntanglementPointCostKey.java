package com.newmaa.othtech.common.recipemap;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatNumber;
import static net.minecraft.util.StatCollector.translateToLocalFormatted;

import javax.annotation.Nullable;

import gregtech.api.recipe.RecipeMetadataKey;
import gregtech.nei.RecipeDisplayInfo;

/** Dimension entanglement points spent for one execution of a resolver recipe. */
public final class EntanglementPointCostKey extends RecipeMetadataKey<Long> {

    public static final EntanglementPointCostKey INSTANCE = new EntanglementPointCostKey();

    private EntanglementPointCostKey() {
        super(Long.class, "othtech_entanglement_point_cost");
    }

    @Override
    public void drawInfo(RecipeDisplayInfo recipeInfo, @Nullable Object value) {
        long cost = cast(value, 0L);
        if (cost > 0L) {
            recipeInfo
                .drawText(translateToLocalFormatted("oth.recipe.entanglement_resolver.point_cost", formatNumber(cost)));
        }
    }
}
