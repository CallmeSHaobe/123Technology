package com.newmaa.othtech.common.machine.gui;

import static com.newmaa.othtech.common.machine.gui.HyperologyStarGui.DISPLAY;
import static com.newmaa.othtech.common.machine.gui.HyperologyStarGui.THEME;
import static com.newmaa.othtech.recipe.hyperology.HyperologyCollision.ALL;
import static gtnhlanth.common.beamline.Particle.*;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;

import com.cleanroommc.modularui.api.drawable.IDrawable;
import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.drawable.DynamicDrawable;
import com.cleanroommc.modularui.drawable.FluidDrawable;
import com.cleanroommc.modularui.drawable.GuiTextures;
import com.cleanroommc.modularui.drawable.ItemDrawable;
import com.cleanroommc.modularui.drawable.Rectangle;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.utils.Alignment;
import com.cleanroommc.modularui.value.IntValue;
import com.cleanroommc.modularui.widget.Widget;
import com.cleanroommc.modularui.widgets.ButtonWidget;
import com.cleanroommc.modularui.widgets.ToggleButton;
import com.newmaa.othtech.common.OTHItemList;
import com.newmaa.othtech.common.machine.machineclass.hyperology.HyperologyLedger;
import com.newmaa.othtech.common.machine.machineclass.hyperology.StarPart;
import com.newmaa.othtech.recipe.RecipesHyperologyStar;
import com.newmaa.othtech.recipe.RecipesHyperologyStar.Process;
import com.newmaa.othtech.recipe.hyperology.HyperologyCollision;
import com.newmaa.othtech.recipe.hyperology.HyperologyElement;

import gregtech.api.enums.Materials;
import gtnhlanth.common.beamline.Particle;

/** Client-side draft. Only the play button sends an order to the module. */
final class HyperologyTargetPanel extends ModularPanel {

    private static final IDrawable SELECTED = new Rectangle().color(0xFF245E58);
    private final IntValue choice;
    private final IntFunction<String> label;
    private final IDrawable[] icons;

    static int count(StarPart part) {
        return switch (part) {
            case BUILD -> RecipesHyperologyStar.processes(part)
                .size();
            case COLLIDE -> ALL.length + 1;
            default -> 0;
        };
    }

    HyperologyTargetPanel(StarPart part, IntValue choice, IntFunction<String> label,
        IntFunction<HyperologyCollision> collision, IntConsumer start) {
        super("hyperologyTarget");
        this.choice = choice;
        this.label = label;
        icons = new IDrawable[count(part)];
        int footer = part == StarPart.BUILD ? 194 : 158;
        size(304, footer + 28).themeOverride(THEME);
        child(
            IKey.lang("ote.tn." + part.key)
                .asWidget()
                .pos(9, 8));
        child(
            ButtonWidget.panelCloseButton()
                .size(14)
                .right(8)
                .top(6));
        if (part == StarPart.BUILD) atoms();
        else collisions(collision);

        child(
            new Widget<>().background(DISPLAY)
                .pos(8, footer)
                .size(262, 20));
        child(
            new DynamicDrawable(() -> valid() ? icons[choice.getIntValue()] : null).asWidget()
                .pos(11, footer + 2)
                .size(32, 16));
        child(
            IKey.dynamic(() -> valid() ? label.apply(choice.getIntValue()) : "-")
                .asWidget()
                .scale(.85f)
                .size(221, 18)
                .pos(46, footer + 1));
        child(
            new ButtonWidget<>().size(24, 20)
                .pos(272, footer)
                .overlay(GuiTextures.PLAY)
                .setEnabledIf(w -> valid())
                .onMousePressed(button -> {
                    if (button != 0 || !valid()) return false;
                    start.accept(choice.getIntValue());
                    closeIfOpen();
                    return true;
                }));
    }

    @Override
    public boolean disablePanelsBelow() {
        return true;
    }

    private boolean valid() {
        int i = choice.getIntValue();
        return i >= 0 && i < icons.length;
    }

    private void cell(int i, int x, int y, int w, int h, IDrawable face) {
        child(
            new ToggleButton().valueWrapped(choice, i)
                .pos(x, y)
                .size(w, h)
                .overlay(false, face)
                .overlay(true, SELECTED, face)
                .tooltipBuilder(t -> t.addLine(IKey.dynamic(() -> label.apply(i)))));
    }

    private static IDrawable pair(IDrawable first, IDrawable second) {
        return (context, x, y, w, h, theme) -> {
            int left = x + w / 2 - (second == null ? 8 : 16);
            int top = y + h / 2 - 8;
            first.draw(context, left, top, 16, 16, theme);
            if (second != null) second.draw(context, left + 16, top, 16, 16, theme);
        };
    }

    // ===================== Atomic constructor =====================
    private void atoms() {
        List<Process> targets = RecipesHyperologyStar.processes(StarPart.BUILD);
        int isotope = 0;
        for (int i = 0; i < targets.size(); i++) {
            Process p = targets.get(i);
            var r = p.recipe;
            if (r.mOutputs.length == 0 && r.mFluidOutputs.length == 0) {
                boolean neutron = p.neutrons > 0;
                icons[i] = neutron ? pair(NEUTRON.getTexture(), null)
                    : pair(PROTON.getTexture(), ELECTRON.getTexture());
                cell(i, neutron ? 44 : 122, 24, 74, 20, conversion(neutron));
                continue;
            }
            icons[i] = pair(
                r.mOutputs.length > 0 ? new ItemDrawable(r.mOutputs[0]) : new FluidDrawable(r.mFluidOutputs[0]),
                null);
            if (p.key.contains("_") || p.key.equals("D") || p.key.equals("T")) {
                cell(i, 9 + isotope++ * 19, 174, 19, 16, isotope(p.key));
                continue;
            }
            // Use nuclear charge, not the recipe index. Missing materials leave holes in their own period.
            int z = HyperologyElement.valueOf(p.key).protons;
            int row = period(z);
            int col = column(z, row);
            cell(i, 8 + 16 * col, 22 + 16 * row + (row >= 7 ? 4 : 0), 16, 16, IKey.str(p.key));
        }
        child(
            new Widget<>().background(DISPLAY)
                .pos(44, 46)
                .size(152, 20));
        Particle[] particles = { PROTON, NEUTRON, ELECTRON };
        for (int j = 0; j < particles.length; j++) {
            boolean neutron = j == 1;
            child(
                particles[j].getTexture()
                    .asWidget()
                    .pos(47 + j * 49, 48)
                    .size(16));
            child(IKey.dynamic(() -> {
                if (!valid()) return "-";
                Process p = targets.get(choice.getIntValue());
                long n = (neutron ? p.neutrons : p.pairs) / HyperologyLedger.UNIT;
                return (n > 0 ? "+" : "") + n;
            })
                .asWidget()
                .pos(64 + j * 49, 52));
        }
    }

    private static IDrawable isotope(String key) {
        int split = key.indexOf('_');
        if (split < 0) return IKey.str(key);
        IKey symbol = IKey.str(key.substring(0, split))
            .scale(.75f);
        IKey mass = IKey.str(key.substring(split + 1))
            .scale(.75f);
        return (context, x, y, w, h, theme) -> {
            symbol.draw(context, x, y + 1, w, 7, theme);
            mass.draw(context, x, y + 8, w, 7, theme);
        };
    }

    private static int period(int z) {
        if (z >= 57 && z <= 71) return 7;
        if (z >= 89 && z <= 103) return 8;
        return z <= 2 ? 0 : z <= 10 ? 1 : z <= 18 ? 2 : z <= 36 ? 3 : z <= 54 ? 4 : z <= 86 ? 5 : 6;
    }

    private static int column(int z, int row) {
        return switch (row) {
            case 0 -> z == 1 ? 0 : 17;
            case 1 -> z <= 4 ? z - 3 : z + 7;
            case 2 -> z <= 12 ? z - 11 : z - 1;
            case 3 -> z - 19;
            case 4 -> z - 37;
            case 5 -> z <= 56 ? z - 55 : z - 69;
            case 6 -> z <= 88 ? z - 87 : z - 101;
            case 7 -> z - 55;
            default -> z - 87;
        };
    }

    private static IDrawable conversion(boolean neutron) {
        IDrawable pair = pair(PROTON.getTexture(), ELECTRON.getTexture());
        IDrawable single = pair(NEUTRON.getTexture(), null);
        return (context, x, y, w, h, theme) -> {
            (neutron ? pair : single).draw(context, x, y, 32, h, theme);
            GuiTextures.MOVE_RIGHT.draw(context, x + 33, y + 2, 8, 16, theme);
            (neutron ? single : pair).draw(context, x + 42, y, 32, h, theme);
        };
    }

    // ===================== Particle collider =====================
    private void collisions(IntFunction<HyperologyCollision> collision) {
        var beams = new TreeMap<Integer, List<HyperologyCollision>>();
        IDrawable rp = new ItemDrawable(OTHItemList.dustIrOsSmM.get(1));
        int trial = 0;
        for (HyperologyCollision mode : ALL) {
            int i = mode.ordinal();
            if (mode.rp > 0) {
                icons[i] = pair(rp, null);
                IKey tier = IKey.str(mode == HyperologyCollision.RANDOMNESS_UXV ? "UXV" : "UMV");
                cell(i, 8 + 96 * trial++, 102, 96, 24, (context, x, y, w, h, theme) -> {
                    rp.draw(context, x + 28, y + 4, 16, 16, theme);
                    tier.draw(context, x + 48, y, 20, h, theme);
                });
            } else {
                icons[i] = mode == HyperologyCollision.PLASMA
                    ? pair(new FluidDrawable(Materials.QuarkGluonPlasma.getFluid(mode.amount)), null)
                    : pair(mode.first.getTexture(), mode.second == null ? null : mode.second.getTexture());
                beams.computeIfAbsent(mode.gev, key -> new ArrayList<>())
                    .add(mode);
            }
        }
        icons[ALL.length] = pair(GuiTextures.REFRESH, new ItemDrawable(OTHItemList.LogPrecursor.get(1)));
        cell(ALL.length, 200, 102, 96, 24, icons[ALL.length]);
        int y = 22;
        for (var entry : beams.entrySet()) {
            child(
                IKey.str(entry.getKey() + " GeV")
                    .asWidget()
                    .pos(9, y + 8));
            int x = 56, width = 240 / entry.getValue()
                .size();
            for (var mode : entry.getValue()) {
                cell(mode.ordinal(), x, y, width, 24, icons[mode.ordinal()]);
                x += width;
            }
            y += 26;
        }
        child(
            new Widget<>().background(new Rectangle().color(0xFF000000))
                .pos(8, 130)
                .size(288, 24));
        for (int x : new int[] { 12, 276 }) child(
            PROTON.getTexture()
                .asWidget()
                .size(16)
                .pos(x, 134));
        NumberFormat integer = NumberFormat.getIntegerInstance();
        child(IKey.dynamic(() -> {
            var mode = collision.apply(choice.getIntValue());
            return integer.format(mode.gev) + " GeV × " + integer.format(mode.rate);
        })
            .asWidget()
            .color(0xFFB6F3FF)
            .textAlign(Alignment.Center)
            .size(244, 10)
            .pos(30, 132));
        child(IKey.dynamic(() -> {
            var mode = collision.apply(choice.getIntValue());
            return integer.format(mode.bs) + " Bs   " + integer.format(mode.bn) + " Bn";
        })
            .asWidget()
            .color(0xFF9DEDC7)
            .textAlign(Alignment.Center)
            .size(244, 10)
            .pos(30, 142));
    }
}
