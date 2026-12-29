package com.newmaa.othtech.common.recipemap.formatter;

import static com.newmaa.othtech.utils.OTHChatFormatting.GREEN;
import static com.newmaa.othtech.utils.OTHLocalization.text;

import java.util.Collections;
import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

import gregtech.api.util.MethodsReturnNonnullByDefault;
import gregtech.nei.RecipeDisplayInfo;
import gregtech.nei.formatter.INEISpecialInfoFormatter;

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class MISASpecialValueFormatter implements INEISpecialInfoFormatter {

    public static final MISASpecialValueFormatter INSTANCE = new MISASpecialValueFormatter();

    @Override
    public List<String> format(RecipeDisplayInfo recipeInfo) {
        int levelIsa = recipeInfo.recipe.mSpecialValue;
        return Collections.singletonList(GREEN + text("otht.nei.isa." + levelIsa));

    }

}
