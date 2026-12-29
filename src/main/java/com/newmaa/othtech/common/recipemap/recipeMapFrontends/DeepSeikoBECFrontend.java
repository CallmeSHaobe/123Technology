package com.newmaa.othtech.common.recipemap.recipeMapFrontends;

import static com.newmaa.othtech.utils.OTHChatFormatting.*;

import net.minecraft.util.StatCollector;

import gregtech.api.recipe.BasicUIPropertiesBuilder;
import gregtech.api.recipe.NEIRecipePropertiesBuilder;
import gregtech.nei.RecipeDisplayInfo;
import tectech.recipe.BECAssemblyFrontend;

public class DeepSeikoBECFrontend extends BECAssemblyFrontend {

    public DeepSeikoBECFrontend(BasicUIPropertiesBuilder uiPropertiesBuilder,
        NEIRecipePropertiesBuilder neiPropertiesBuilder) {
        super(uiPropertiesBuilder, neiPropertiesBuilder);
    }

    @Override
    protected void drawSpecialInfo(RecipeDisplayInfo recipeInfo) {
        super.drawSpecialInfo(recipeInfo);
        int tier = recipeInfo.recipe.mSpecialValue;
        if (tier > 0) {
            // 两行显示（长句在 NEI 信息区末尾会被裁掉）
            recipeInfo.drawText(AQUA + StatCollector.translateToLocal("ote.ds.nei.nanite.line1"));
            recipeInfo.drawText(AQUA + StatCollector.translateToLocalFormatted("ote.ds.nei.nanite.line2", tier));
        }
    }
}
