package com.newmaa.othtech.common.recipemap.recipeMapFrontends;

import static com.newmaa.othtech.common.machine.single.OTESmallHyperologyReactor.LANG;

import java.util.Arrays;
import java.util.List;

import com.gtnewhorizons.modularui.api.drawable.UITexture;
import com.gtnewhorizons.modularui.api.math.Pos2d;
import com.gtnewhorizons.modularui.api.math.Size;
import com.gtnewhorizons.modularui.api.screen.ModularWindow;
import com.gtnewhorizons.modularui.common.widget.DrawableWidget;
import com.newmaa.othtech.common.machine.gui.HyperologyFieldIcon;
import com.newmaa.othtech.common.machine.single.HyperologyTier;

import gregtech.api.recipe.BasicUIPropertiesBuilder;
import gregtech.api.recipe.NEIRecipePropertiesBuilder;
import gregtech.api.recipe.RecipeMapFrontend;
import gregtech.nei.GTNEIDefaultHandler;
import gregtech.nei.RecipeDisplayInfo;

public final class HyperologyFrontend extends RecipeMapFrontend {

    private static final List<Pos2d> INPUTS = Arrays
        .asList(new Pos2d(20, 5), new Pos2d(20, 27), new Pos2d(43, 52), new Pos2d(63, 52));
    private static final List<Pos2d> OUTPUTS = Arrays.asList(new Pos2d(120, 14), new Pos2d(140, 14));

    public HyperologyFrontend(BasicUIPropertiesBuilder ui, NEIRecipePropertiesBuilder nei) {
        super(ui.logoPos(new Pos2d(148, 72)), nei.recipeBackgroundSize(new Size(170, 96)));
    }

    @Override
    public void addProgressBar(ModularWindow.Builder builder, GTNEIDefaultHandler.NEITemplateContext ctx) {
        // Keep the wiring and item frame, skipping the old fluid frame baked into the lower right.
        UITexture diagram = UITexture.fullImage("123technology", "gui/hyperology/diagram");
        builder.widget(
            new DrawableWidget().setDrawable(diagram.getSubArea(0, 0, 1, 51f / 76))
                .setSize(170, 51)
                .setPos(ctx.windowOffset));
        builder.widget(
            new DrawableWidget().setDrawable(diagram.getSubArea(0, 51f / 76, 83f / 170, 1))
                .setSize(83, 25)
                .setPos(ctx.windowOffset.add(0, 51)));
        UITexture icon = UITexture.fullImage("123technology", HyperologyFieldIcon.TEXTURE);
        builder.widget(new DrawableWidget().setDrawable((x, y, width, height, partialTicks) -> {
            float v = HyperologyFieldIcon.frameStart(true);
            icon.drawSubArea(x, y, width, height, 0, v, 1, v + HyperologyFieldIcon.FRAME_HEIGHT);
        })
            .setSize(HyperologyFieldIcon.SIZE, HyperologyFieldIcon.SIZE)
            .setPos(ctx.windowOffset.add(69, 5)));
        super.addProgressBar(builder, ctx);
    }

    @Override
    public List<Pos2d> getItemInputPositions(int count) {
        return INPUTS.subList(0, count);
    }

    @Override
    public List<Pos2d> getItemOutputPositions(int count) {
        return OUTPUTS.subList(0, count);
    }

    @Override
    public List<Pos2d> getFluidInputPositions(int count) {
        return Arrays.asList(new Pos2d(43, 72), new Pos2d(63, 72))
            .subList(0, count);
    }

    @Override
    public List<Pos2d> getFluidOutputPositions(int count) {
        return Arrays.asList(new Pos2d(120, 34), new Pos2d(140, 34))
            .subList(0, count);
    }

    @Override
    public void drawDescription(RecipeDisplayInfo info) {
        HyperologyTier min = HyperologyTier.minimum(info.recipe.mSpecialValue, info.recipe.mEUt);
        long power = info.calculator.getConsumption();
        int ticks = info.calculator.getDuration();
        info.drawText(LANG.format("minimum", min.romanLevel(), min.name()));
        info.drawText(LANG.format("required", info.recipe.mSpecialValue));
        info.drawText(LANG.format("power", power));
        info.drawText(LANG.format("duration", ticks / 20.0));
        info.drawText(LANG.text("ignition"));
    }
}
