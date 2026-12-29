package com.newmaa.othtech.common.machine.gui;

import static com.newmaa.othtech.utils.OTHChatFormatting.*;
import static com.newmaa.othtech.utils.OTHLocalization.format;
import static com.newmaa.othtech.utils.OTHLocalization.text;

import java.text.NumberFormat;

import com.cleanroommc.modularui.api.IPanelHandler;
import com.cleanroommc.modularui.api.drawable.IDrawable;
import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.api.widget.IWidget;
import com.cleanroommc.modularui.api.widget.Interactable;
import com.cleanroommc.modularui.drawable.UITexture;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.utils.Alignment;
import com.cleanroommc.modularui.value.IntValue;
import com.cleanroommc.modularui.value.sync.BooleanSyncValue;
import com.cleanroommc.modularui.value.sync.IntSyncValue;
import com.cleanroommc.modularui.value.sync.LongSyncValue;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.widgets.ButtonWidget;
import com.cleanroommc.modularui.widgets.ItemDisplayWidget;
import com.cleanroommc.modularui.widgets.ListWidget;
import com.cleanroommc.modularui.widgets.layout.Flow;
import com.cleanroommc.modularui.widgets.textfield.TextFieldWidget;
import com.newmaa.othtech.common.OTHItemList;
import com.newmaa.othtech.common.machine.OTEHyperologyGodMachine;
import com.newmaa.othtech.common.machine.OTEHyperologyPart;
import com.newmaa.othtech.common.machine.OTESupercriticalFieldEmitter;
import com.newmaa.othtech.common.machine.machineclass.hyperology.BeamSettings;
import com.newmaa.othtech.common.machine.machineclass.hyperology.HyperologyLedger;
import com.newmaa.othtech.common.machine.machineclass.hyperology.StarPart;
import com.newmaa.othtech.recipe.RecipesHyperologyStar;
import com.newmaa.othtech.recipe.hyperology.HyperologyCollision;

import gregtech.api.modularui2.GTGuiTextures;
import gtPlusPlus.core.material.Particle;

public final class HyperologyStarGui extends OTHMultiMachineGui<OTEHyperologyPart<?>> {

    private static final String PANEL = "hyperologyStar", KEY = "ote.gui.hgm.";
    private static final String IGNITION = "starIgnition", EFFECTS = "starEffects";
    private static final int CHARGE = 8 + StarPart.STATUS_WORDS;
    private static final StarPart[] PARTS = StarPart.values();
    // Match ModularUI's integer fields, including full precision for long balances.
    private final NumberFormat integer = NumberFormat.getIntegerInstance();
    private final StarPart part;
    private final IntSyncValue[] options;
    private final LongSyncValue[] readings;
    private final IntValue[] draft = { new IntValue(0), new IntValue(1) };

    public HyperologyStarGui(OTEHyperologyPart<?> machine) {
        super(machine);
        part = machine.part;
        options = new IntSyncValue[part == StarPart.BEAM ? BeamSettings.RESERVES + 3 : 3];
        readings = new LongSyncValue[part == StarPart.CORE ? CHARGE + 2 * HyperologyLedger.MODULE_ACCOUNTS
            : part == StarPart.BEAM ? 15 : 7];
        for (int i = 0; i < readings.length; i++) {
            int index = i;
            readings[i] = new LongSyncValue(() -> machine.metric(index));
        }
        for (int i = 0; i < options.length; i++) {
            int index = i;
            options[i] = new IntSyncValue(() -> machine.option(index), v -> machine.configure(index, v)).allowC2S();
        }
    }

    @Override
    protected void registerSyncValues(PanelSyncManager sync) {
        super.registerSyncValues(sync);
        if (multiblock instanceof OTEHyperologyGodMachine core) {
            OTHWirelessModeButton.register(
                sync,
                IGNITION,
                core::isIgnitionEnabled,
                core::setIgnitionEnabled,
                baseMetaTileEntity::isServerSide);
            OTHWirelessModeButton.register(
                sync,
                EFFECTS,
                core::isEffectsEnabled,
                core::setEffectsEnabled,
                baseMetaTileEntity::isServerSide);
        } else if (multiblock instanceof OTESupercriticalFieldEmitter emitter) {
            OTHWirelessModeButton.register(
                sync,
                IGNITION,
                emitter::isIgnitionEnabled,
                emitter::setIgnitionEnabled,
                baseMetaTileEntity::isServerSide);
        }
        for (int i = 0; i < readings.length; i++) sync.syncValue("starMetric" + i, readings[i]);
        for (int i = 0; i < options.length; i++) sync.syncValue("starOption" + i, options[i]);
    }

    private String grouped(long value) {
        return integer.format(value);
    }

    private String reading(int index) {
        return grouped(read(index));
    }

    private long read(int i) {
        return readings[i].getLongValue();
    }

    private int status(int socket) {
        return StarPart.socketStatus(read(8 + socket / StarPart.SOCKETS_PER_WORD), socket);
    }

    private static OTHItemList controller(StarPart type) {
        return switch (type) {
            case CORE -> OTHItemList.HyperologyGodMachine;
            case SPLIT -> OTHItemList.AtomicSplitter;
            case BUILD -> OTHItemList.AtomicConstructor;
            case REACT -> OTHItemList.FinalHyperologyReactor;
            case EMIT -> OTHItemList.SupercriticalFieldEmitter;
            case POLYMERIZE -> OTHItemList.LogPolymerization;
            case OBSERVE -> OTHItemList.LogObservation;
            case BEAM -> OTHItemList.BeamlineBackflow;
            case COLLIDE -> OTHItemList.ParticleCollider;
        };
    }

    private String connection(StarPart type) {
        if (type == StarPart.CORE) return read(6) == 0 ? RED + text(KEY + "idle") : GREEN + text(KEY + "linked");
        if ((read(0) & (1 << (type.ordinal() - 1))) != 0) return GREEN + text(KEY + "linked");
        for (int i = 0; i < StarPart.SOCKETS; i++)
            if ((status(i) & StarPart.TYPE_MASK) == type.ordinal()) return YELLOW + text(KEY + "idle");
        return GRAY + text(KEY + "absent");
    }

    @Override
    protected ListWidget<IWidget, ?> createTerminalTextWidget(PanelSyncManager sync, ModularPanel parent) {
        var list = super.createTerminalTextWidget(sync, parent);
        for (StarPart type : PARTS) {
            if ((part == StarPart.CORE) == (type == StarPart.CORE)) continue;
            list.child(
                Flow.row()
                    .coverChildren()
                    .marginTop(2)
                    .child(
                        new ItemDisplayWidget().background(IDrawable.EMPTY)
                            .disableHoverBackground()
                            .size(14)
                            .marginRight(3)
                            .item(controller(type).get(1)))
                    .child(
                        IKey.dynamic(() -> AQUA + text(KEY + "short." + type.key))
                            .alignment(Alignment.CenterLeft)
                            .asWidget()
                            .width(74)
                            .height(14)
                            .tooltipBuilder(t -> t.addLine(IKey.lang("ote.tn." + type.key))))
                    .child(
                        IKey.dynamic(() -> connection(type))
                            .alignment(Alignment.CenterLeft)
                            .asWidget()
                            .width(46)
                            .height(14)));
        }
        return list;
    }

    private String island(int dock) {
        int selected = 0;
        for (int i = 0; i < StarPart.SIDES_PER_DOCK; i++) {
            int value = status(dock * StarPart.SIDES_PER_DOCK + i);
            if (value == 0) continue;
            if (value < StarPart.OFFLINE) return GREEN + value;
            if (selected == 0) selected = value & StarPart.TYPE_MASK;
        }
        return selected == 0 ? GRAY + "-" : RED + selected;
    }

    private String socketLine(int dock, int side) {
        int value = status(dock * StarPart.SIDES_PER_DOCK + side);
        String label = text(KEY + "side." + side) + "  ";
        if (value == 0) return label + GRAY + text(KEY + "absent");
        return label + (value < StarPart.OFFLINE ? GREEN : YELLOW)
            + text("ote.tn." + PARTS[value & StarPart.TYPE_MASK].key)
            + "  "
            + text(KEY + (value < StarPart.OFFLINE ? "linked" : "idle"));
    }

    @Override
    protected Flow createRightPanelGapRow(ModularPanel parent, PanelSyncManager sync) {
        IPanelHandler settings = sync
            .syncedPanel(PANEL, true, (manager, handler) -> panel(parent, handler::closePanel));
        Flow row = super.createRightPanelGapRow(parent, sync).child(
            new ButtonWidget<>().size(18)
                .overlay(UITexture.fullImage("123technology", "gui/hyperology/star"))
                .tooltipBuilder(t -> t.addLine(IKey.lang("ote.tn." + part.key)))
                .onMousePressed(button -> {
                    for (int i = 0; i < 2; i++) draft[i].setIntValue(options[i].getIntValue());
                    if (settings.isPanelOpen()) settings.closePanel();
                    else settings.openPanel();
                    return true;
                }));
        if (part == StarPart.CORE || part == StarPart.EMIT) row.child(ignitionButton(sync));
        if (part == StarPart.CORE) row.child(
            OTHWirelessModeButton
                .createModeButton(
                    sync,
                    EFFECTS,
                    () -> true,
                    GTGuiTextures.OVERLAY_BUTTON_LMA_ANIMATION_OFF,
                    GTGuiTextures.OVERLAY_BUTTON_LMA_ANIMATION_ON,
                    (t, enabled) -> t.addLine(IKey.lang(KEY + (enabled ? "effects.on" : "effects.off")))
                        .addLine(IKey.lang(KEY + "effects.hint")))
                .size(18));
        return row;
    }

    private ButtonWidget<?> ignitionButton(PanelSyncManager sync) {
        BooleanSyncValue state = sync.findSyncHandler(IGNITION, BooleanSyncValue.class);
        BooleanSyncValue request = sync.findSyncHandler(IGNITION + "Request", BooleanSyncValue.class);
        UITexture icon = UITexture.fullImage("123technology", "gui/hyperology/star_sb");
        return new ButtonWidget<>().size(18)
            .overlay((context, x, y, w, h, theme) -> {
                boolean enabled = state.getBoolValue();
                float u = enabled ? .5f : 0, v = HyperologyFieldIcon.frameStart(enabled);
                icon.drawSubArea(x, y, w, h, u, v, u + .5f, v + HyperologyFieldIcon.FRAME_HEIGHT, theme);
            })
            .onMousePressed(button -> {
                if (button != 0) return false;
                request.setBoolValue(!state.getBoolValue(), false, true);
                return true;
            })
            .tooltipAutoUpdate(true)
            .tooltipBuilder(
                t -> t.addLine(IKey.lang(KEY + (state.getBoolValue() ? "ignition.on" : "ignition.off")))
                    .addLine(IKey.lang(KEY + (part == StarPart.CORE ? "ignition.core" : "ignition.emitter")))
                    .addLine(IKey.lang(KEY + "ignition.both"))
                    .addLine(IKey.lang(KEY + "ignition.restart")));
    }

    private ModularPanel panel(ModularPanel parent, Runnable close) {
        int width = part == StarPart.BEAM ? 266 : 300;
        ModularPanel panel = new ModularPanel(PANEL).relative(parent)
            .horizontalCenter()
            .top(0)
            .size(width, part == StarPart.CORE ? 204 : part == StarPart.BEAM ? 222 : 188)
            .background(GTGuiTextures.BACKGROUND_POPUP_STANDARD)
            .child(
                IKey.lang("ote.tn." + part.key)
                    .asWidget()
                    .pos(9, 8))
            .child(
                new ButtonWidget<>().size(14)
                    .pos(width - 22, 6)
                    .overlay(IKey.str("×"))
                    .onMousePressed(button -> {
                        close.run();
                        return true;
                    }));
        switch (part) {
            case CORE -> dashboard(panel);
            case EMIT -> fields(panel);
            case BEAM -> beamPanel(panel);
            case COLLIDE -> colliderPanel(panel);
            default -> processor(panel);
        }
        return panel;
    }

    private String progress(int paid, int goal) {
        return read(goal) == 0 ? "-" : (int) (100.0 * read(paid) / read(goal)) + "%";
    }

    private void dashboard(ModularPanel panel) {
        panel.child(
            UITexture.fullImage("123technology", "gui/hyperology/star")
                .asWidget()
                .size(102, 102)
                .pos(10, 30));
        for (int i = 0; i < StarPart.DOCKS; i++) {
            int k = i;
            double angle = i * Math.PI / 4;
            int x = 58 + (int) Math.round(43 * Math.sin(angle));
            int y = 77 - (int) Math.round(43 * Math.cos(angle));
            panel.child(
                IKey.dynamic(() -> island(k))
                    .asWidget()
                    .size(14, 14)
                    .pos(x - 4, y - 3)
                    .tooltipBuilder(t -> {
                        for (int side = 0; side < StarPart.SIDES_PER_DOCK; side++) {
                            int direction = side;
                            t.addLine(IKey.dynamic(() -> socketLine(k, direction)));
                        }
                    }));
        }
        StarPart[] rows = { StarPart.SPLIT, StarPart.BUILD, StarPart.REACT, StarPart.EMIT, StarPart.POLYMERIZE,
            StarPart.OBSERVE, StarPart.BEAM, StarPart.COLLIDE, StarPart.EMIT };
        for (int i = 0; i < rows.length; i++) {
            StarPart module = rows[i];
            boolean negative = i == rows.length - 1;
            int account = negative ? HyperologyLedger.NEGATIVE : module.channel();
            String label = module.ordinal() + (module == StarPart.EMIT ? negative ? " Bn" : " Bs" : "");
            panel.child(
                IKey.dynamic(
                    () -> ((read(0) & (1 << (module.ordinal() - 1))) == 0 ? DARK_RED : DARK_GREEN) + label
                        + "  "
                        + RESET
                        + progress(account + CHARGE, account + CHARGE + HyperologyLedger.MODULE_ACCOUNTS))
                    .asWidget()
                    .tooltipBuilder(t -> t.addLine(IKey.lang("ote.tn." + module.key)))
                    .pos(10 + (i % 4) * 70, 150 + (i / 4) * 14));
        }
        panel.child(
            IKey.lang(KEY + "charge")
                .asWidget()
                .pos(10, 136));
        Particle[] particles = { Particle.PROTON, Particle.NEUTRON, Particle.ELECTRON };
        String[] labels = { "p+", "n", "e-", "Bs", "Bn", "EU/t", "EU" };
        for (int i = 0; i < labels.length; i++) {
            int k = i;
            if (k < particles.length) {
                var stack = Particle.getBaseParticle(particles[k]);
                if (stack != null) panel.child(
                    new ItemDisplayWidget().background(IDrawable.EMPTY)
                        .disableHoverBackground()
                        .size(14)
                        .item(stack)
                        .pos(115, 22 + 15 * k));
            }
            panel.child(
                IKey.str(labels[k])
                    .asWidget()
                    .pos(k < particles.length ? 132 : 125, 25 + 15 * k))
                .child(
                    IKey.dynamic(() -> reading(k + 1))
                        .asWidget()
                        .pos(151, 25 + 15 * k));
        }
    }

    private void number(ModularPanel panel, int index, int y, int min, int max) {
        TextFieldWidget input = new TextFieldWidget().value(draft[index])
            .numbersInt(min, max)
            .setMaxLength(8)
            .setTextAlignment(Alignment.Center)
            .size(105, 16)
            .pos(118, y);
        panel.child(input)
            .child(
                new ButtonWidget<>().size(61, 16)
                    .pos(229, y)
                    .overlay(IKey.lang(KEY + "set"))
                    .onMousePressed(b -> {
                        try {
                            int value = Integer.parseInt(input.getText());
                            if (value >= min && value <= max) options[index].setIntValue(value, false, true);
                        } catch (NumberFormatException ignored) {}
                        return true;
                    }));
    }

    private void beamNumber(ModularPanel panel, int index, int x, int y, int width) {
        panel.child(
            new TextFieldWidget().value(options[index])
                .numbersInt(index < BeamSettings.RESERVES ? 1 : 0, BeamSettings.maximum(index))
                .setMaxLength(8)
                .setTextAlignment(Alignment.Center)
                .size(width, 15)
                .pos(x, y));
    }

    private String laneHint(int lane) {
        int base = lane * BeamSettings.COLUMNS;
        int tier = BeamSettings.tier(
            options[base].getIntValue(),
            options[base + 1].getIntValue(),
            options[base + 2].getIntValue(),
            options[base + 3].getIntValue());
        return text("ote.gui.hbbm.state." + read(7 + lane))
            + (tier == 0 ? "" : " / " + grouped(HyperologyLedger.field(tier)) + " Bs");
    }

    private void beamPanel(ModularPanel panel) {
        String[] kinds = { "-", "p+", "n", "e-" };
        panel.child(
            IKey.lang("ote.gui.hbbm.rate")
                .asWidget()
                .pos(69, 24))
            .child(
                IKey.str("MeV")
                    .asWidget()
                    .pos(145, 24))
            .child(
                IKey.lang("ote.gui.hbbm.focus")
                    .asWidget()
                    .pos(210, 24));
        for (int i = 0; i < HyperologyLedger.LANES; i++) {
            int lane = i, base = BeamSettings.COLUMNS * i, y = 36 + 16 * i;
            panel.child(
                IKey.dynamic(() -> (read(7 + lane) == 8 ? DARK_GREEN : DARK_GRAY) + (lane + 1))
                    .asWidget()
                    .pos(9, y + 3));
            panel.child(
                new ButtonWidget<>().size(29, 15)
                    .pos(19, y)
                    .overlay(IKey.dynamic(() -> kinds[options[base].getIntValue()]))
                    .tooltipAutoUpdate(true)
                    .tooltipBuilder(
                        t -> t.addLine(IKey.dynamic(() -> laneHint(lane)))
                            .addLine(IKey.lang(KEY + "cycle")))
                    .onMousePressed(b -> {
                        options[base].setIntValue(
                            Math.floorMod(options[base].getIntValue() + (b == 1 ? -1 : 1), 4),
                            false,
                            true);
                        return true;
                    }));
            beamNumber(panel, base + 1, 51, y, 72);
            beamNumber(panel, base + 2, 126, y, 72);
            beamNumber(panel, base + 3, 201, y, 54);
        }
        panel.child(
            IKey.lang("ote.gui.hbbm.reserve")
                .asWidget()
                .pos(10, 168));
        for (int i = 0; i < 3; i++) {
            panel.child(
                IKey.str(kinds[i + 1])
                    .asWidget()
                    .pos(10 + i * 83, 184));
            beamNumber(panel, BeamSettings.RESERVES + i, 24 + i * 83, 181, 65);
        }
        panel.child(
            IKey.dynamic(
                () -> read(6) == 0 ? DARK_RED + text(KEY + "offline")
                    : reading(2) + " Bs   " + text(KEY + "charge") + " " + progress(0, 1))
                .asWidget()
                .pos(10, 202));
    }

    private HyperologyCollision selected() {
        return HyperologyCollision.ALL[options[0].getIntValue()];
    }

    private String product(HyperologyCollision recipe) {
        if (recipe == HyperologyCollision.PLASMA)
            return text("ote.gui.hpcm.plasma") + " " + grouped(recipe.amount) + " L";
        String first = text("particle." + recipe.first.getName()) + " x" + grouped(recipe.amount);
        return recipe.second == null ? first
            : first + " + " + text("particle." + recipe.second.getName()) + " x" + grouped(recipe.secondAmount);
    }

    private void colliderPanel(ModularPanel panel) {
        panel.child(
            new ButtonWidget<>().size(280, 18)
                .pos(10, 25)
                .overlay(IKey.dynamic(() -> product(selected())))
                .tooltipBuilder(t -> t.addLine(IKey.lang(KEY + "cycle")))
                .onMousePressed(b -> {
                    options[0].setIntValue(
                        Math.floorMod(options[0].getIntValue() + (b == 1 ? -1 : 1), HyperologyCollision.ALL.length),
                        false,
                        true);
                    return true;
                }));
        panel.child(
            IKey.dynamic(() -> format("ote.gui.hpcm.input", grouped(selected().gev), grouped(selected().rate)))
                .asWidget()
                .pos(10, 49))
            .child(
                IKey.dynamic(
                    () -> format("otht.nei.hgm.field", grouped(HyperologyCollision.BS), grouped(selected().bn)))
                    .asWidget()
                    .pos(10, 65))
            .child(
                IKey.dynamic(() -> grouped(selected().eu) + " EU / " + grouped(HyperologyCollision.TICKS) + " t")
                    .asWidget()
                    .pos(10, 81))
            .child(
                IKey.dynamic(() -> format(KEY + "paid", reading(0), reading(1)))
                    .asWidget()
                    .scale(.9f)
                    .pos(10, 97))
            .child(
                IKey.dynamic(
                    () -> read(6) == 0 ? DARK_RED + text(KEY + "offline") : text("ote.gui.hpcm.state." + read(2)))
                    .asWidget()
                    .pos(10, 113))
            .child(
                IKey.dynamic(() -> read(4) < 0 ? "" : product(HyperologyCollision.ALL[(int) read(4)]))
                    .asWidget()
                    .pos(10, 129))
            .child(
                IKey.dynamic(() -> read(4) < 0 ? "" : reading(3) + " / " + grouped(HyperologyCollision.TICKS) + " t")
                    .asWidget()
                    .pos(10, 145))
            .child(
                IKey.lang("ote.gui.hpcm.pulse")
                    .asWidget()
                    .pos(10, 162));
    }

    private void fields(ModularPanel panel) {
        for (int i = 0; i < 2; i++) {
            int k = i, y = 25 + i * 70;
            String unit = k == 0 ? "Bs" : "Bn";
            panel.child(
                IKey.dynamic(() -> reading(k) + " " + unit)
                    .asWidget()
                    .pos(10, y + 4));
            number(panel, k, y, 0, HyperologyLedger.MAX_FIELD);
            panel.child(
                IKey.dynamic(() -> reading(k + 2) + " / " + reading(k + 4) + " EU")
                    .asWidget()
                    .pos(10, y + 21));
            panel.child(IKey.dynamic(() -> {
                var p = new HyperologyLedger.Pole(draft[k].getIntValue());
                return format(KEY + "fuels", grouped(p.boron), grouped(p.sulfur), grouped(p.excited));
            })
                .asWidget()
                .scale(.9f)
                .pos(10, y + 34));
            panel.child(
                IKey.dynamic(() -> grouped(new HyperologyLedger.Pole(draft[k].getIntValue()).maintenance) + " EU/t")
                    .asWidget()
                    .pos(10, y + 47));
        }
        panel.child(
            IKey.lang("ote.gui.xlafg.warning")
                .asWidget()
                .pos(10, 165));
    }

    private String target() {
        int mode = options[0].getIntValue();
        if (part.logModule()) {
            int manual = part == StarPart.OBSERVE ? 1 : 0;
            return text(KEY + "mode." + (mode == 1 ? 2 : manual));
        }
        var list = RecipesHyperologyStar.processes(part);
        if (mode < 0 || mode >= list.size()) return "-";
        var p = list.get(mode);
        String name = p.recipe.mOutputs.length > 0 ? p.recipe.mOutputs[0].getDisplayName()
            : p.recipe.mFluidOutputs.length > 0 ? p.recipe.mFluidOutputs[0].getLocalizedName() : p.key;
        return (mode + 1) + "/" + list.size() + "  " + name + " / " + grouped(p.bs) + " Bs";
    }

    private void processor(ModularPanel panel) {
        panel
            .child(
                IKey.dynamic(() -> read(6) == 0 ? DARK_RED + text(KEY + "offline") : DARK_GREEN + text(KEY + "online"))
                    .asWidget()
                    .pos(10, 26))
            .child(
                IKey.dynamic(() -> format(KEY + "paid", reading(0), reading(1)))
                    .asWidget()
                    .scale(.9f)
                    .pos(10, 41))
            .child(
                IKey.dynamic(() -> format(KEY + "run", reading(2), reading(3), reading(4)))
                    .asWidget()
                    .pos(10, 56));
        if (part == StarPart.BUILD || part.logModule()) {
            panel.child(
                new ButtonWidget<>().size(280, 18)
                    .pos(10, 75)
                    .overlay(IKey.dynamic(this::target))
                    .tooltipBuilder(t -> {
                        t.addLine(IKey.lang(KEY + "cycle"));
                        if (part == StarPart.BUILD) t.addLine(IKey.lang("ote.gui.haco.jump"));
                    })
                    .onMousePressed(b -> {
                        int size = part.logModule() ? 2
                            : RecipesHyperologyStar.processes(part)
                                .size();
                        int step = part == StarPart.BUILD && Interactable.hasShiftDown() ? 10 : 1;
                        if (size > 0) options[0].setIntValue(
                            Math.floorMod(options[0].getIntValue() + (b == 1 ? -step : step), size),
                            false,
                            true);
                        return true;
                    }));
        }
        if (part.logModule()) panel.child(
            IKey.dynamic(() -> format(KEY + "buffer", reading(5), grouped(HyperologyLedger.LOG_BATCH)))
                .asWidget()
                .pos(10, 109));
        else {
            panel.child(
                IKey.lang(KEY + "parallel")
                    .asWidget()
                    .pos(10, 109));
            number(panel, 1, 105, 1, part == StarPart.REACT ? 4096 : part == StarPart.SPLIT ? 256 : 65536);
        }
        panel.child(
            new ButtonWidget<>().size(280, 18)
                .pos(10, 152)
                .overlay(IKey.lang(KEY + "cancel"))
                .onMousePressed(b -> {
                    options[2].setIntValue(1, false, true);
                    options[2].setIntValue(0, false, false);
                    return true;
                }));
    }
}
