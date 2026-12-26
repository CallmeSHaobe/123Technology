package com.newmaa.othtech.common.recipemap.recipeMapFrontends;

import java.util.Arrays;
import java.util.List;

import com.gtnewhorizons.modularui.api.ModularUITextures;
import com.gtnewhorizons.modularui.api.drawable.IDrawable;
import com.gtnewhorizons.modularui.api.drawable.UITexture;
import com.gtnewhorizons.modularui.api.drawable.shapes.Rectangle;
import com.gtnewhorizons.modularui.api.forge.IItemHandlerModifiable;
import com.gtnewhorizons.modularui.api.math.Pos2d;
import com.gtnewhorizons.modularui.api.math.Size;
import com.gtnewhorizons.modularui.api.screen.ModularWindow;
import com.gtnewhorizons.modularui.common.widget.DrawableWidget;
import com.gtnewhorizons.modularui.common.widget.SlotWidget;
import com.newmaa.othtech.common.machine.gui.HyperologyFieldIcon;

import gregtech.api.gui.modularui.GTUITextures;
import gregtech.api.recipe.BasicUIPropertiesBuilder;
import gregtech.api.recipe.NEIRecipePropertiesBuilder;
import gregtech.api.recipe.RecipeMapFrontend;
import gregtech.nei.GTNEIDefaultHandler.NEITemplateContext;

public final class LargeHyperologyFrontend extends RecipeMapFrontend {

    private static final Size SIZE = new Size(170, 108);
    private static final List<Pos2d> FLUID_IN = Arrays.asList(new Pos2d(29, 13), new Pos2d(29, 33));
    private static final List<Pos2d> ITEM_IN = Arrays
        .asList(new Pos2d(123, 13), new Pos2d(123, 33), new Pos2d(143, 13), new Pos2d(143, 33));
    private static final List<Pos2d> ITEM_OUT = Arrays.asList(new Pos2d(66, 65), new Pos2d(86, 65));
    private static final List<Pos2d> FLUID_OUT = Arrays.asList(new Pos2d(66, 85), new Pos2d(86, 85));

    public LargeHyperologyFrontend(BasicUIPropertiesBuilder ui, NEIRecipePropertiesBuilder nei) {
        super(ui.logoPos(new Pos2d(146, 83)), nei.recipeBackgroundSize(SIZE));
    }

    @Override
    public ModularWindow.Builder createNEITemplate(NEITemplateContext ctx) {
        ModularWindow.Builder builder = ModularWindow.builder(SIZE)
            .setBackground(GTUITextures.BACKGROUND_NEI_SINGLE_RECIPE);
        UITexture icon = UITexture.fullImage("123technology", HyperologyFieldIcon.TEXTURE);
        builder.widget(new DrawableWidget().setDrawable((x, y, width, height, partialTicks) -> {
            float v = HyperologyFieldIcon.frameStart(true);
            icon.drawSubArea(x, y, width, height, 0, v, 1, v + HyperologyFieldIcon.FRAME_HEIGHT);
        })
            .setSize(56, 56)
            .setPos(ctx.windowOffset.add(57, 4)));
        addSlots(builder, ctx, ctx.fluidInputsInventory, FLUID_IN, ModularUITextures.FLUID_SLOT, false);
        addSlots(builder, ctx, ctx.itemInputsInventory, ITEM_IN, ModularUITextures.ITEM_SLOT, false);
        addSlots(builder, ctx, ctx.itemOutputsInventory, ITEM_OUT, ModularUITextures.ITEM_SLOT, true);
        addSlots(builder, ctx, ctx.fluidOutputsInventory, FLUID_OUT, ModularUITextures.FLUID_SLOT, true);
        addGregTechLogo(builder, ctx.windowOffset);
        return builder;
    }

    private static void addSlots(ModularWindow.Builder builder, NEITemplateContext ctx,
        IItemHandlerModifiable inventory, List<Pos2d> positions, IDrawable slot, boolean output) {
        IDrawable frame = new Rectangle().setColor(output ? 0xFF129988 : 0xFFF5F7FA);
        for (int i = 0; i < positions.size(); i++) {
            int index = i;
            IDrawable background = (x, y, width, height, partialTicks) -> {
                // Keep NEI's phantom slots, but only show the outer column for larger recipes.
                if (inventory == ctx.itemInputsInventory && index >= 2) {
                    var current = ctx.recipeSupplier.get();
                    if (current == null || current.mRecipe.mInputs.length <= 2) return;
                }
                frame.draw(x - 1, y - 1, width + 2, height + 2, partialTicks);
                slot.draw(x, y, width, height, partialTicks);
            };
            builder.widget(
                SlotWidget.phantom(inventory, index)
                    .setBackground(background)
                    .setPos(
                        positions.get(index)
                            .add(ctx.windowOffset))
                    .setSize(18, 18));
        }
    }

    @Override
    public List<Pos2d> getItemInputPositions(int count) {
        return ITEM_IN.subList(0, count);
    }

    @Override
    public List<Pos2d> getFluidInputPositions(int count) {
        return FLUID_IN.subList(0, count);
    }

    @Override
    public List<Pos2d> getItemOutputPositions(int count) {
        return ITEM_OUT.subList(0, count);
    }

    @Override
    public List<Pos2d> getFluidOutputPositions(int count) {
        return FLUID_OUT.subList(0, count);
    }
}
