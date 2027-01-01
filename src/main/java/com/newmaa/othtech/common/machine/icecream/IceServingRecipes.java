package com.newmaa.othtech.common.machine.icecream;

import static com.newmaa.othtech.common.machine.OTEIceCreamMachine.EU_PER_CUP;
import static com.newmaa.othtech.utils.OTHChatFormatting.*;
import static com.newmaa.othtech.utils.OTHLocalization.format;
import static com.newmaa.othtech.utils.OTHLocalization.text;

import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import net.minecraft.item.ItemStack;

import com.newmaa.othtech.common.OTHItemList;
import com.newmaa.othtech.common.recipemap.recipeMapFrontends.OTH_GeneralFrontend;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.recipe.BasicUIPropertiesBuilder;
import gregtech.api.recipe.NEIRecipePropertiesBuilder;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMapBackend;
import gregtech.api.recipe.RecipeMapBuilder;
import gregtech.nei.GTNEIDefaultHandler.CachedDefaultRecipe;
import gregtech.nei.GTNEIDefaultHandler.FixedPositionedStack;

/** Price per cup before vouchers. The till alone rolls the flavor and settles a real order. */
public final class IceServingRecipes {

    public static final String KEY = "otht.recipe.ice_cream_servings";
    public static final RecipeMap<RecipeMapBackend> MAP = RecipeMapBuilder.of(KEY)
        .maxIO(1, 1, 0, 0)
        .minInputs(1, 0)
        .progressBarPos(43, 8)
        .frontend(ServingFrontend::new)
        .neiSpecialInfoFormatter(
            info -> info.recipe.mSpecialValue == 1
                ? Collections.singletonList(format("ote.icm.nei.contract", text("ote.icm.node.7")))
                : Collections.emptyList())
        .neiRecipeComparator(Comparator.comparingInt(recipe -> -recipe.mSpecialValue))
        .neiHandlerInfo(
            builder -> builder.setDisplayStack(OTHItemList.IceCreamMachine.get(1))
                .setMultipleWidgetsAllowed(false))
        .build();

    private IceServingRecipes() {}

    /** Real sales and NEI must resolve the same item, including the metadata boundary after Witchy Wildberry. */
    public static ItemStack serving(int index) {
        int code = IceOrder.flavorCode(index);
        if (index < IceOrder.GT_FLAVORS) return new ItemStack(ItemList.Ice_Cream_Acid.getItem(), 1, code);
        return new ItemStack(OTHItemList.IceDessert.getItem(), 1, index - IceOrder.GT_FLAVORS);
    }

    private static final class ServingFrontend extends OTH_GeneralFrontend {

        private ServingFrontend(BasicUIPropertiesBuilder ui, NEIRecipePropertiesBuilder nei) {
            super(ui, nei);
        }

        @Override
        @SideOnly(Side.CLIENT)
        protected List<String> handleNEIItemInputTooltip(List<String> tooltip, FixedPositionedStack stack) {
            tooltip.add(GRAY + text("ote.icm.nei.prepay"));
            tooltip.add(RED + text("ote.icm.nei.repair"));
            return tooltip;
        }

        @Override
        @SideOnly(Side.CLIENT)
        protected List<String> handleNEIItemOutputTooltip(List<String> tooltip, FixedPositionedStack stack) {
            tooltip.add(GRAY + text("ote.icm.nei.collect"));
            return tooltip;
        }

        /** One rotating result slot lets R on any flavor find the shop without implying a choice of flavor. */
        @Override
        @SideOnly(Side.CLIENT)
        public void prepareRecipe(CachedDefaultRecipe recipe) {
            ItemStack[] flavors = new ItemStack[IceOrder.FLAVORS];
            for (int i = 0; i < flavors.length; i++) flavors[i] = serving(i);
            int x = recipe.mOutputs.get(0).relx;
            int y = recipe.mOutputs.get(0).rely;
            recipe.mOutputs.set(0, new FixedPositionedStack(recipe, flavors, true, x, y, false));
        }
    }

    public static void register() {
        for (int price = 2; price >= 1; price--) {
            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Credit_Greg_Gold.get(price))
                .itemOutputs(ItemList.Ice_Cream_Acid.get(1))
                .specialValue(price)
                .duration(IceOrder.DURATION)
                .eut(EU_PER_CUP)
                .fake()
                .disabled()
                .ignoreCollision()
                .addTo(MAP);
        }
    }
}
