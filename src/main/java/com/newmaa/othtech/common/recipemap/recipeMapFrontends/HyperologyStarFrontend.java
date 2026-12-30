package com.newmaa.othtech.common.recipemap.recipeMapFrontends;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatNumber;
import static com.newmaa.othtech.common.recipemap.recipeMapFrontends.StarRecipeLayout.*;
import static com.newmaa.othtech.utils.OTHLocalization.format;

import java.util.EnumMap;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;

import org.lwjgl.opengl.GL11;

import com.gtnewhorizons.modularui.api.ModularUITextures;
import com.gtnewhorizons.modularui.api.drawable.IDrawable;
import com.gtnewhorizons.modularui.api.drawable.ItemDrawable;
import com.gtnewhorizons.modularui.api.drawable.UITexture;
import com.gtnewhorizons.modularui.api.forge.IItemHandlerModifiable;
import com.gtnewhorizons.modularui.api.math.Pos2d;
import com.gtnewhorizons.modularui.api.math.Size;
import com.gtnewhorizons.modularui.api.screen.ModularWindow;
import com.gtnewhorizons.modularui.common.widget.DrawableWidget;
import com.gtnewhorizons.modularui.common.widget.SlotWidget;
import com.newmaa.othtech.common.machine.machineclass.hyperology.StarPart;
import com.newmaa.othtech.recipe.RecipesHyperologyStar;
import com.newmaa.othtech.recipe.RecipesHyperologyStar.Process;
import com.newmaa.othtech.recipe.hyperology.HyperologyCollision;

import codechicken.nei.PositionedStack;
import gregtech.api.gui.modularui.GTUITextures;
import gregtech.api.recipe.BasicUIPropertiesBuilder;
import gregtech.api.recipe.NEIRecipePropertiesBuilder;
import gregtech.api.recipe.RecipeMapFrontend;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.nei.GTNEIDefaultHandler.CachedDefaultRecipe;
import gregtech.nei.GTNEIDefaultHandler.FixedPositionedStack;
import gregtech.nei.GTNEIDefaultHandler.NEITemplateContext;
import gregtech.nei.RecipeDisplayInfo;
import gtPlusPlus.core.material.Particle;

public final class HyperologyStarFrontend extends RecipeMapFrontend {

    private static final Size SIZE = new Size(170, 84);
    private final StarPart part;
    private Pos2d origin;

    public HyperologyStarFrontend(BasicUIPropertiesBuilder ui, NEIRecipePropertiesBuilder nei, StarPart part) {
        super(ui, nei.recipeBackgroundSize(SIZE));
        this.part = part;
    }

    @Override
    public ModularWindow.Builder createNEITemplate(NEITemplateContext ctx) {
        origin = ctx.windowOffset.add(neiProperties.recipeBackgroundOffset);
        ModularWindow.Builder window = ModularWindow.builder(SIZE)
            .setBackground(GTUITextures.BACKGROUND_NEI_SINGLE_RECIPE);
        // Keep GT's real stack lists, chances, catalysts, search and fluid tooltips. Only move their display copies.
        slots(window, ctx.itemInputsInventory);
        slots(window, ctx.fluidInputsInventory);
        slots(window, ctx.itemOutputsInventory);
        slots(window, ctx.fluidOutputsInventory);
        Panel panel = new Panel(part);
        window.widget(new DrawableWidget().setDrawable((x, y, w, h, ticks) -> {
            CachedDefaultRecipe current = ctx.recipeSupplier.get();
            if (current != null) panel.draw(current, origin);
        })
            .setSize(SIZE)
            .setPos(origin));
        return window;
    }

    private static void slots(ModularWindow.Builder window, IItemHandlerModifiable inventory) {
        for (int i = 0; i < inventory.getSlots(); i++) {
            window.widget(
                SlotWidget.phantom(inventory, i)
                    .setBackground(IDrawable.EMPTY)
                    .setSize(18, 18));
        }
    }

    @Override
    public void prepareRecipe(CachedDefaultRecipe cached) {
        if (part == StarPart.COLLIDE) return;
        GTRecipe r = cached.mRecipe;
        Process p = RecipesHyperologyStar.details(r);
        StarRecipeLayout layout = layout(part, cached, p);
        int items = r.mInputs.length;
        for (int i = 0; i < cached.mInputs.size(); i++) {
            position(cached.mInputs.get(i), layout.input(i, items, r.mFluidInputs.length));
        }
        for (int i = 0; i < cached.mOutputs.size(); i++) {
            position(cached.mOutputs.get(i), layout.output(i, cached.mOutputs.size()));
        }
    }

    private void position(PositionedStack stack, Pos2d center) {
        stack.relx = origin.x + center.x - 8;
        stack.rely = origin.y + center.y - 8;
    }

    private static StarRecipeLayout layout(StarPart part, CachedDefaultRecipe cached, Process p) {
        return StarRecipeLayout.select(
            part,
            p == null ? 0 : p.pairs,
            p == null ? 0 : p.neutrons,
            cached.mInputs.size(),
            cached.mOutputs.size());
    }

    @Override
    public void drawDescription(RecipeDisplayInfo info) {
        Process p = RecipesHyperologyStar.details(info.recipe);
        int ticks = info.calculator.getDuration();
        // Keep the six description rows within the NEI page when observation also lists RP.
        boolean compact = p != null && p.amps > 1 && (p.rp > 0 || p.experiment != null);
        if (p != null && p.amps > 1) {
            // GT's default calculator only sees the int voltage in this NEI-only recipe.
            ticks = p.recipe.mDuration;
            info.drawText(format("GT5U.nei.display.total", formatNumber(Math.multiplyExact(p.euPerTick, ticks))), 9);
            info.drawText(format("GT5U.nei.display.usage", formatNumber(p.euPerTick), ""), 9);
            info.drawText(
                format(
                    "GT5U.nei.display.voltage",
                    formatNumber(p.recipe.mEUt),
                    GTUtility.getTierNameWithParentheses(p.recipe.mEUt)),
                9);
            info.drawText(format("GT5U.nei.display.amperage", formatNumber(p.amps)), compact ? 0 : 9);
        } else {
            drawEnergyInfo(info);
        }
        String duration = ticks >= 20 ? format("GT5U.nei.display.duration.seconds", formatNumber(ticks / 20.0))
            : format("GT5U.nei.display.duration.ticks", formatNumber(ticks));
        if (compact) info.drawText(duration, 83, 9);
        else info.drawText(duration);
        drawSpecialInfo(info);
    }

    // Client-only resources are created with the NEI window, never during server map registration.
    private static final class Panel {

        private final StarPart part;
        private final EnumMap<StarRecipeLayout, UITexture> backgrounds = new EnumMap<>(StarRecipeLayout.class);
        private final UITexture face, glow;
        private final ItemDrawable proton = new ItemDrawable(Particle.getBaseParticle(Particle.PROTON));
        private final ItemDrawable neutron = new ItemDrawable(Particle.getBaseParticle(Particle.NEUTRON));
        private final ItemDrawable electron = new ItemDrawable(Particle.getBaseParticle(Particle.ELECTRON));

        Panel(StarPart part) {
            this.part = part;
            String path = "blocks/hyperology/controller/" + part.key + "_on";
            face = UITexture.fullImage("123technology", path);
            glow = UITexture.fullImage("123technology", path + "_glow");
        }

        void draw(CachedDefaultRecipe cached, Pos2d origin) {
            Process p = RecipesHyperologyStar.details(cached.mRecipe);
            if (part == StarPart.COLLIDE) {
                if (p != null) drawExperiment(p.experiment);
                return;
            }
            StarRecipeLayout l = layout(part, cached, p);
            backgrounds.computeIfAbsent(l, key -> UITexture.fullImage("123technology", key.texture))
                .draw(0, 0, SIZE.width, SIZE.height, 0);
            frames(l, cached.mInputs, origin, false);
            frames(l, cached.mOutputs, origin, true);
            int size = l == OBSERVE ? 40 : 32;
            GL11.glColor4f(1, 1, 1, 1);
            GL11.glEnable(GL11.GL_BLEND);
            face.drawSubArea(l.x - size / 2, l.y - size / 2, size, size, 0, 0, 1, 1f / 16);
            glow.drawSubArea(l.x - size / 2, l.y - size / 2, size, size, 0, 0, 1, 1f / 16);
            if (p != null && (p.pairs != 0 || p.neutrons != 0)) {
                if (l == SPLIT || l == BUILD) {
                    String symbol = p.key.replace('_', '-');
                    label(l == SPLIT ? 18 : 151, 16, 34, symbol, l.ink, .5f);
                }
                boolean reaction = part == StarPart.REACT;
                int left = l == SPLIT ? 87 : l == BUILD ? 5 : reaction ? 3 : 72;
                int right = l == BUILD ? 79 : reaction ? 94 : 162;
                int y = reaction ? 39 : 18;
                int step = reaction ? 17 : 21;
                balance(proton, left, right, y, p.pairs);
                balance(neutron, left, right, y + step, p.neutrons);
                balance(electron, left, right, y + 2 * step, p.pairs);
            }
            GL11.glColor4f(1, 1, 1, 1);
        }

        private void drawExperiment(HyperologyCollision mode) {
            Gui.drawRect(0, 0, SIZE.width, SIZE.height, 0xFF000000);
            Gui.drawRect(22, 31, 148, 33, 0xFF61D8E9);
            GL11.glColor4f(1, 1, 1, 1);
            particle(proton, 16, 32);
            particle(proton, 154, 32);
            GL11.glEnable(GL11.GL_BLEND);
            face.drawSubArea(69, 16, 32, 32, 0, 0, 1, 1f / 16);
            glow.drawSubArea(69, 16, 32, 32, 0, 0, 1, 1f / 16);
            String energy = formatNumber(mode.gev) + " GeV";
            String count = "x" + formatNumber(mode.rate);
            label(46, 17, 44, energy, 0xB6F3FF, .5f);
            label(124, 17, 44, energy, 0xB6F3FF, .5f);
            label(46, 39, 44, count, 0xFFFFFF, .5f);
            label(124, 39, 44, count, 0xFFFFFF, .5f);
            label(85, 60, 156, "+" + formatNumber(mode.rp) + " RP", 0x77FFC1, .5f);
            GL11.glColor4f(1, 1, 1, 1);
        }

        private static void frames(StarRecipeLayout layout, List<PositionedStack> stacks, Pos2d origin,
            boolean output) {
            for (PositionedStack stack : stacks) {
                int x = stack.relx - origin.x + 8;
                int y = stack.rely - origin.y + 8;
                if (layout == REACTION && y != layout.y) {
                    int top = Math.min(layout.y, y);
                    int bottom = Math.max(layout.y, y);
                    Gui.drawRect(x - 1, top, x + 2, bottom, 0xFF4E5563);
                    Gui.drawRect(x, top, x + 1, bottom, 0xFF000000 | layout.accent);
                }
                if (output) {
                    Gui.drawRect(x - 11, y - 11, x + 11, y + 11, 0xFF000000 | layout.ink);
                    Gui.drawRect(x - 10, y - 10, x + 10, y + 10, 0xFF000000 | layout.accent);
                }
                boolean fluid = stack instanceof FixedPositionedStack fixed && fixed.isFluid();
                GL11.glColor4f(1, 1, 1, 1);
                (fluid ? ModularUITextures.FLUID_SLOT : ModularUITextures.ITEM_SLOT).draw(x - 9, y - 9, 18, 18, 0);
            }
        }

        private static void balance(ItemDrawable icon, int left, int right, int y, long value) {
            particle(icon, left + 11, y);
            String amount = (value > 0 ? "+" : "") + formatNumber(value);
            label(right, y - 4, right - left - 20, amount, value == 0 ? 0x555555 : value > 0 ? 0x006241 : 0x883B09, 1);
        }

        private static void particle(ItemDrawable icon, int x, int y) {
            GL11.glPushMatrix();
            GL11.glTranslatef(x - 7, y - 7, 0);
            GL11.glColor4f(1, 1, 1, 1);
            icon.draw(0, 0, 14, 14, 0);
            GL11.glPopMatrix();
        }

        private static void label(int x, int y, int maxWidth, String text, int color, float align) {
            var font = Minecraft.getMinecraft().fontRenderer;
            int width = font.getStringWidth(text);
            if (width <= 0) return;
            float scale = Math.min(1f, (float) maxWidth / width);
            GL11.glPushMatrix();
            GL11.glTranslatef(x - align * width * scale, y + (1 - scale) * 4, 0);
            GL11.glScalef(scale, scale, 1);
            font.drawString(text, 0, 0, color);
            GL11.glPopMatrix();
        }
    }
}
