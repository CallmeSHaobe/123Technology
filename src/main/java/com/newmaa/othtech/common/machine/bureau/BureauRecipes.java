package com.newmaa.othtech.common.machine.bureau;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatNumber;
import static com.newmaa.othtech.common.machine.OTEEnvironmentalBureau.CIRCUIT;
import static com.newmaa.othtech.common.machine.OTEEnvironmentalBureau.POWER;
import static com.newmaa.othtech.utils.OTHChatFormatting.*;
import static com.newmaa.othtech.utils.OTHLocalization.format;
import static com.newmaa.othtech.utils.OTHLocalization.text;

import java.util.Comparator;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

import com.newmaa.othtech.common.OTHItemList;
import com.newmaa.othtech.common.blocks.fluids.LiquidSmog;
import com.newmaa.othtech.common.recipemap.recipeMapFrontends.OTH_GeneralFrontend;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.GregTechAPI;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.Materials;
import gregtech.api.recipe.BasicUIPropertiesBuilder;
import gregtech.api.recipe.NEIRecipePropertiesBuilder;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMapBackend;
import gregtech.api.recipe.RecipeMapBuilder;
import gregtech.api.util.GTUtility;
import gregtech.nei.GTNEIDefaultHandler.FixedPositionedStack;
import gregtech.nei.RecipeDisplayInfo;

/** One daily preview per casing tier and one settlement. All entries are display-only. */
public final class BureauRecipes {

    public static final String KEY = "otht.recipe.environmental_bureau";
    public static final RecipeMap<RecipeMapBackend> MAP = RecipeMapBuilder.of(KEY)
        .maxIO(2, 2, 0, 2)
        .minInputs(1, 0)
        .dontUseProgressBar()
        .frontend(BureauFrontend::new)
        .neiRecipeComparator(Comparator.comparingInt(recipe -> recipe.mSpecialValue))
        .neiHandlerInfo(
            builder -> builder.setDisplayStack(OTHItemList.EnvironmentalBureau.get(1))
                .setMultipleWidgetsAllowed(false))
        .build();

    private BureauRecipes() {}

    private static final class BureauFrontend extends OTH_GeneralFrontend {

        private BureauFrontend(BasicUIPropertiesBuilder ui, NEIRecipePropertiesBuilder nei) {
            super(ui, nei);
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void drawDescription(RecipeDisplayInfo info) {
            info.drawText(format("GT5U.nei.display.usage", POWER, GTUtility.getTierNameWithParentheses(POWER)));
            // The inspection deadline is not a fixed processing time. Only daily previews show a rate.
            int tier = info.recipe.mSpecialValue;
            if (!BureauDistrict.validTier(tier)) return;
            info.drawText(format("ote.eb.nei.row", BureauNoticeText.office(tier), BureauDistrict.span(tier)));
            info.drawText(format("ote.eb.nei.budget", formatNumber(BureauDistrict.budget(tier))));
            info.drawText(format("ote.eb.nei.threshold", formatNumber(BureauDistrict.capacity(tier))));
        }

        @Override
        @SideOnly(Side.CLIENT)
        protected List<String> handleNEIItemInputTooltip(List<String> tooltip, FixedPositionedStack stack) {
            if (stack.recipe.mRecipe.mSpecialValue == CIRCUIT) {
                tooltip.add(RED + text("ote.eb.nei.raid"));
                tooltip.add(YELLOW + text("ote.eb.nei.lock"));
            } else {
                tooltip.add(AQUA + text("ote.eb.nei.tiers"));
                tooltip.add(GRAY + text("ote.eb.nei.spread"));
            }
            return tooltip;
        }

        @Override
        @SideOnly(Side.CLIENT)
        protected List<String> handleNEIItemOutputTooltip(List<String> tooltip, FixedPositionedStack stack) {
            if (stack.recipe.mRecipe.mSpecialValue == CIRCUIT) {
                tooltip.add(GRAY + text("ote.eb.nei.storage"));
            } else {
                tooltip.add(GRAY + text("ote.eb.nei.rate"));
                tooltip.add(GRAY + text("ote.eb.nei.reuse"));
            }
            return tooltip;
        }
    }

    public static void register() {
        for (int tier = BureauDistrict.MIN_TIER; tier <= BureauDistrict.MAX_TIER; tier++) {
            GTValues.RA.stdBuilder()
                .itemInputs(OTHItemList.EnvironmentalBureau.get(0), new ItemStack(GregTechAPI.sBlockCasings1, 0, tier))
                .fluidOutputs(new FluidStack(LiquidSmog.INSTANCE, BureauDistrict.budget(tier)))
                .specialValue(tier)
                .eut(POWER)
                .duration(BureauCycle.SECOND)
                .fake()
                .disabled()
                .ignoreCollision()
                .addTo(MAP);
        }

        GTValues.RA.stdBuilder()
            .itemInputs(OTHItemList.EnvironmentalBureau.get(0), GTUtility.getIntegratedCircuit(CIRCUIT))
            .itemOutputs(
                Materials.Gold.getIngots(BureauOutputs.INGOTS),
                Materials.Silver.getIngots(BureauOutputs.INGOTS))
            .fluidOutputs(
                Materials.Hydrogen.getGas(BureauOutputs.LITRES),
                Materials.Chlorine.getGas(BureauOutputs.LITRES))
            .specialValue(CIRCUIT)
            .eut(POWER)
            .duration(BureauCycle.DEADLINE)
            .fake()
            .disabled()
            .ignoreCollision()
            .addTo(MAP);
    }
}
