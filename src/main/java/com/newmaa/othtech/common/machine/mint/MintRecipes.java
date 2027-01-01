package com.newmaa.othtech.common.machine.mint;

import static com.newmaa.othtech.common.machine.mint.MintMath.GT_GOLD;
import static com.newmaa.othtech.utils.OTHChatFormatting.GRAY;
import static com.newmaa.othtech.utils.OTHLocalization.format;
import static com.newmaa.othtech.utils.OTHLocalization.text;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

import com.gtnewhorizons.modularui.api.math.Pos2d;
import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.common.OTHItemList;
import com.newmaa.othtech.common.recipemap.recipeMapFrontends.OTH_GeneralFrontend;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.enums.Dyes;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.recipe.BasicUIPropertiesBuilder;
import gregtech.api.recipe.NEIRecipePropertiesBuilder;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMapBackend;
import gregtech.api.recipe.RecipeMapBuilder;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.nei.GTNEIDefaultHandler.FixedPositionedStack;

/** Display recipes only. The controller checks the installed die, mode, coin tags and mixed inputs at run time. */
public final class MintRecipes {

    public static final String KEY = "otht.recipe.counterfeit_mint";
    public static final RecipeMap<RecipeMapBackend> MAP = RecipeMapBuilder.of(KEY)
        .maxIO(12, 1, 0, 0)
        .minInputs(2, 0)
        .useSpecialSlot()
        .progressBarPos(91, 27)
        .unificateOutputNEI(false)
        .frontend(MintFrontend::new)
        .neiRecipeComparator(
            Comparator.comparingInt((GTRecipe recipe) -> recipe.mEUt)
                .thenComparingInt(recipe -> recipe.mSpecialValue)
                .thenComparingInt(recipe -> MintItems.value(recipe.mOutputs[0])))
        .neiHandlerInfo(
            builder -> builder.setDisplayStack(OTHItemList.CounterfeitMint.get(1))
                .setMultipleWidgetsAllowed(false))
        .build();

    private MintRecipes() {}

    /** The die sits below the arrow, separate from the twelve input bus slots needed by the space coin. */
    private static final class MintFrontend extends OTH_GeneralFrontend {

        private MintFrontend(BasicUIPropertiesBuilder ui, NEIRecipePropertiesBuilder nei) {
            super(ui, nei);
        }

        @Override
        @SideOnly(Side.CLIENT)
        protected List<String> handleNEIItemInputTooltip(List<String> tooltip, FixedPositionedStack stack) {
            GTRecipe recipe = stack.recipe.mRecipe;
            int die = MintItems.dieId(stack.item);
            if (die > 0) {
                tooltip.add(GRAY + format("ote.mint.nei.die", die));
            } else if (recipe.mSpecialValue == GT_GOLD) {
                tooltip.add(GRAY + text("ote.mint.nei.mold"));
            } else {
                boolean issue = MintItems.isBlank(recipe.mInputs[0]);
                tooltip.add(GRAY + text(issue ? "ote.mint.nei.colors" : "ote.mint.nei.example"));
            }
            return tooltip;
        }

        @Override
        public Pos2d getSpecialItemPosition() {
            return new Pos2d(92, 48);
        }

        @Override
        public List<Pos2d> getItemOutputPositions(int count) {
            return Collections.singletonList(new Pos2d(129, 27));
        }
    }

    public static void register() {
        for (int value : MintMath.denominations()) {
            // Rotate the two example stacks independently. Either slot accepts every family of the same value.
            ItemStack[] first = coins(value, 60, 1);
            ItemStack[] second = coins(value, 41, 9);
            for (int id = 1; id < GT_GOLD; id++) {
                preview(id, false, MintItems.coin(id, value, true, 100), first, second);
            }
        }
        preview(
            GT_GOLD,
            false,
            MintItems.gold(MintMath.GOLD_PER_RUN),
            GTOreDictUnificator.get(OrePrefixes.plate, Materials.Cupronickel, 1L),
            GTOreDictUnificator.get(OrePrefixes.foil, Materials.Gold, 1L));
        for (int id = 1; id < GT_GOLD; id++) {
            List<Object> inputs = new ArrayList<>();
            inputs.add(MintItems.blank(1));
            inputs.add(new ItemStack(Items.feather));
            inputs.add(new ItemStack(Items.bread, 64));
            for (int damage = 0; damage < Dyes.VALUES.length; damage++) {
                int count = MintMath.dye(id, damage);
                if (count > 0) inputs.add(dyeChoices(damage, count));
            }
            preview(id, true, MintItems.coin(id, 100, true, 1), inputs.toArray());
        }
    }

    private static ItemStack[] coins(int value, int count, int firstId) {
        List<ItemStack> choices = new ArrayList<>();
        for (int i = 0; i < GT_GOLD - 1; i++) {
            int id = 1 + (firstId - 1 + i) % (GT_GOLD - 1);
            ItemStack stack = MintItems.coin(id, value, false, count);
            if (stack != null) choices.add(stack);
        }
        return choices.toArray(new ItemStack[0]);
    }

    public static ItemStack dye(int damage, int count) {
        if (damage < 0 || damage >= Dyes.VALUES.length || count < 1) return null;
        return new ItemStack(Items.dye, count, damage);
    }

    public static boolean matchesDye(ItemStack stack, int damage) {
        if (damage < 0 || damage >= Dyes.VALUES.length || GTUtility.isStackInvalid(stack)) return false;
        if (stack.getItem() == Items.dye) return stack.getItemDamage() == damage;
        String name = Dyes.VALUES[damage].name();
        for (int oreId : OreDictionary.getOreIDs(stack)) {
            if (name.equals(OreDictionary.getOreName(oreId))) {
                return GTUtility.getFluidFromContainerOrFluidDisplay(stack) == null;
            }
        }
        return false;
    }

    private static ItemStack[] dyeChoices(int damage, int count) {
        List<ItemStack> choices = new ArrayList<>();
        choices.add(dye(damage, count));
        for (ItemStack candidate : OreDictionary.getOres(Dyes.VALUES[damage].name())) {
            if (!matchesDye(candidate, damage) || candidate.getItem() == Items.dye) continue;
            ItemStack copy = candidate.copy();
            copy.stackSize = count;
            choices.add(copy);
        }
        return choices.toArray(new ItemStack[0]);
    }

    private static void preview(int id, boolean issue, ItemStack output, Object... inputs) {
        ItemStack die = MintItems.die(id);
        if (GTUtility.isStackInvalid(die) || GTUtility.isStackInvalid(output)
            || Arrays.asList(inputs)
                .contains(null)) {
            OTHTechnology.LOG.error("Missing ingredient or output for mint preview, die {}", id);
            return;
        }
        die.stackSize = 0;
        GTValues.RA.stdBuilder()
            .itemInputs(inputs)
            .special(die)
            .specialValue(id)
            .itemOutputs(output)
            .duration(MintMath.baseTicks(id, issue))
            .eut(MintMath.baseEUt(id, issue))
            .fake()
            .disabled()
            .ignoreCollision()
            .addTo(MAP);
    }
}
