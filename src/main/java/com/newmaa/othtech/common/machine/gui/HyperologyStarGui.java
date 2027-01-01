package com.newmaa.othtech.common.machine.gui;

import static com.newmaa.othtech.utils.OTHChatFormatting.*;
import static com.newmaa.othtech.utils.OTHLocalization.format;
import static com.newmaa.othtech.utils.OTHLocalization.text;

import java.math.BigDecimal;
import java.text.NumberFormat;

import com.cleanroommc.modularui.api.IPanelHandler;
import com.cleanroommc.modularui.api.drawable.IDrawable;
import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.api.widget.IWidget;
import com.cleanroommc.modularui.drawable.GuiTextures;
import com.cleanroommc.modularui.drawable.Rectangle;
import com.cleanroommc.modularui.drawable.UITexture;
import com.cleanroommc.modularui.factory.PosGuiData;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.utils.Alignment;
import com.cleanroommc.modularui.value.IntValue;
import com.cleanroommc.modularui.value.sync.BooleanSyncValue;
import com.cleanroommc.modularui.value.sync.IntSyncValue;
import com.cleanroommc.modularui.value.sync.LongSyncValue;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.value.sync.StringSyncValue;
import com.cleanroommc.modularui.widget.ParentWidget;
import com.cleanroommc.modularui.widget.Widget;
import com.cleanroommc.modularui.widgets.ButtonWidget;
import com.cleanroommc.modularui.widgets.ItemDisplayWidget;
import com.cleanroommc.modularui.widgets.ListWidget;
import com.cleanroommc.modularui.widgets.TextWidget;
import com.cleanroommc.modularui.widgets.layout.Flow;
import com.cleanroommc.modularui.widgets.textfield.TextFieldWidget;
import com.newmaa.othtech.common.OTHItemList;
import com.newmaa.othtech.common.machine.OTEHyperologyGodMachine;
import com.newmaa.othtech.common.machine.OTEHyperologyPart;
import com.newmaa.othtech.common.machine.OTESupercriticalFieldEmitter;
import com.newmaa.othtech.common.machine.machineclass.hyperology.BeamSettings;
import com.newmaa.othtech.common.machine.machineclass.hyperology.HyperologyLedger;
import com.newmaa.othtech.common.machine.machineclass.hyperology.ProbabilityInterference;
import com.newmaa.othtech.common.machine.machineclass.hyperology.StarPart;
import com.newmaa.othtech.common.world.RPData;
import com.newmaa.othtech.recipe.RecipesHyperologyStar;
import com.newmaa.othtech.recipe.hyperology.HyperologyCollision;

import gregtech.api.modularui2.GTGuiTextures;
import gregtech.common.gui.modularui.multiblock.base.MTEMultiBlockBaseGui;
import gtPlusPlus.core.material.Particle;

public final class HyperologyStarGui extends MTEMultiBlockBaseGui<OTEHyperologyPart<?>> {

    static final String THEME = "123technology:hyperology_star";
    private static final UITexture TERMINAL = UITexture.fullImage("123technology", "gui/hyperology/terminal");
    private static final UITexture MAKER = UITexture.builder()
        .location("123technology", "gui/hyperology/optical")
        .nonOpaque()
        .build();
    static final UITexture DISPLAY = UITexture.builder()
        .location("123technology", "gui/hyperology/display")
        .imageSize(8, 8)
        .adaptable(3)
        .build();
    private static final String LINKED = rgb(0x135731), IDLE = rgb(0x713C0E), ABSENT = rgb(0x405953);
    private static final String PANEL = "hyperologyStar", KEY = "ote.gui.hgm.";
    private static final String IGNITION = "starIgnition", EFFECTS = "starEffects";
    private static final String START = "starStartTarget";
    private static final int CHARGE = 8 + StarPart.STATUS_WORDS;
    private static final StarPart[] PARTS = StarPart.values();
    // Match ModularUI's integer fields, including full precision for long balances.
    private final NumberFormat integer = NumberFormat.getIntegerInstance();
    private final StarPart part;
    private final IntSyncValue[] options;
    private final LongSyncValue[] readings;
    private final StringSyncValue rpBalance;
    private final BooleanSyncValue unstable;
    private final IntValue[] draft = { new IntValue(0), new IntValue(1) };

    public HyperologyStarGui(OTEHyperologyPart<?> machine) {
        super(machine);
        part = machine.part;
        unstable = new BooleanSyncValue(machine::isFieldUnstable);
        options = new IntSyncValue[part == StarPart.BEAM ? BeamSettings.RESERVES + 3 : 3];
        readings = new LongSyncValue[part == StarPart.CORE ? CHARGE + 2 * HyperologyLedger.MODULE_ACCOUNTS
            : part == StarPart.BEAM ? 15 : part == StarPart.COLLIDE ? 8 : 7];
        rpBalance = part == StarPart.OBSERVE
            ? new StringSyncValue(
                () -> ProbabilityInterference.particles(RPData.balanceOf(machine.getBaseMetaTileEntity())))
            : null;
        for (int i = 0; i < readings.length; i++) {
            int index = i;
            readings[i] = new LongSyncValue(() -> machine.metric(index));
        }
        for (int i = 0; i < options.length; i++) {
            int index = i;
            options[i] = i == 0 && hasTargetPicker() ? new IntSyncValue(() -> machine.option(index))
                : new IntSyncValue(() -> machine.option(index), v -> machine.configure(index, v)).allowC2S();
        }
    }

    private boolean hasTargetPicker() {
        return part == StarPart.BUILD || part == StarPart.COLLIDE;
    }

    @Override
    protected void registerSyncValues(PanelSyncManager sync) {
        super.registerSyncValues(sync);
        if (hasTargetPicker()) {
            sync.registerServerSyncedAction(START, buf -> {
                if (buf.readableBytes() != Integer.BYTES || isPowerSwitchDisabled()) return;
                int index = buf.readInt();
                if (index < 0 || index >= HyperologyTargetPanel.count(part)) return;
                // Repeated starts must not release cached EU or restart the log0 cycle.
                if (multiblock.option(0) != index) multiblock.configure(0, index);
                if (multiblock.option(0) == index && !multiblock.isAllowedToWork()) multiblock.enableWorking();
            });
        }
        sync.syncValue("starUnstable", unstable);
        if (rpBalance != null) sync.syncValue("starRP", rpBalance);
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
        if (type == StarPart.CORE) return read(6) == 0 ? DARK_RED + text(KEY + "idle") : LINKED + text(KEY + "linked");
        if ((read(0) & (1 << (type.ordinal() - 1))) != 0) return LINKED + text(KEY + "linked");
        for (int i = 0; i < StarPart.SOCKETS; i++)
            if ((status(i) & StarPart.TYPE_MASK) == type.ordinal()) return IDLE + text(KEY + "idle");
        return ABSENT + text(KEY + "absent");
    }

    @Override
    protected ModularPanel getBasePanel(PosGuiData data, PanelSyncManager sync, UISettings settings) {
        return super.getBasePanel(data, sync, settings).themeOverride(THEME);
    }

    @Override
    protected Widget<?> makeLogoWidget(PanelSyncManager sync, ModularPanel panel) {
        return new HyperologyStarIcon(unstable::getBoolValue).asWidget()
            .size(HyperologyStarIcon.SIZE);
    }

    @Override
    protected ParentWidget<?> createTerminalParentWidget(ModularPanel panel, PanelSyncManager sync) {
        // Keep the maker's mark out of the scrolling GT status list and clear of the two warning icons.
        return new ParentWidget<>().size(getTerminalWidgetWidth(), getTerminalWidgetHeight())
            .background(TERMINAL)
            .child(
                MAKER.asWidget()
                    .size(61, 18)
                    .right(7)
                    .top(4))
            .child(
                IKey.dynamic(
                    () -> text(KEY + "short." + part.key)
                        + (part == StarPart.CORE ? "   " + Long.bitCount(read(0)) + " / " + StarPart.MODULES : ""))
                    .asWidget()
                    .pos(8, 4)
                    .size(108, 18))
            .child(
                createTerminalTextWidget(sync, panel).pos(7, 26)
                    .size(151, getTerminalWidgetHeight() - 31))
            .child(createTerminalRightCornerColumn(panel, sync).bottom(4));
    }

    @Override
    protected IWidget createStructureErrorWidget(PanelSyncManager sync) {
        // GT centers pale, wrapped diagnostics beside a fixed-size highlight button.
        IWidget errors = super.createStructureErrorWidget(sync);
        if (errors instanceof Widget<?>row) {
            row.fullWidth()
                .padding(1, 5)
                .background(new Rectangle().color(0xFF30514F))
                .setEnabledIf(w -> {
                    if (!w.hasChildren() || baseMetaTileEntity.isActive() || baseMetaTileEntity.isAllowedToWork())
                        return false;
                    // The synced column may be empty when GT filters unknown errors.
                    return w.getChildren()
                        .get(0)
                        .hasChildren();
                });
        }
        return errors;
    }

    @Override
    protected ListWidget<IWidget, ?> createTerminalTextWidget(PanelSyncManager sync, ModularPanel parent) {
        var list = super.createTerminalTextWidget(sync, parent).showScrollShadows(false);
        // Plain startup/running text uses the theme. GT also embeds bright colors in its status strings.
        for (IWidget child : list.getChildren()) {
            if (child instanceof TextWidget<?>line) {
                if (line.getColor() != null) line.color(null);
                else line.shadow(true);
            }
        }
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
                        IKey.lang(KEY + "short." + type.key)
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
        return selected == 0 ? WHITE + "-" : RED + selected;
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
            .syncedPanel(PANEL, true, (manager, handler) -> panel(parent, handler::closePanel, sync));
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
                    (t, enabled) -> t.addLine(IKey.lang(KEY + (enabled ? "effects.on" : "effects.off"))))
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
                    .addLine(IKey.lang(KEY + "ignition.restart")));
    }

    private ModularPanel panel(ModularPanel parent, Runnable close, PanelSyncManager sync) {
        int width = part == StarPart.BEAM ? 266 : 300;
        int height = switch (part) {
            case CORE -> 204;
            case BEAM -> 222;
            case COLLIDE -> 134;
            default -> 188;
        };
        ModularPanel panel = new ModularPanel(PANEL).relative(parent)
            .horizontalCenter()
            .top(0)
            .size(width, height)
            .themeOverride(THEME)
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
        if (hasTargetPicker()) targetButton(panel, sync);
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

    private static Widget<?> display(int y, int height) {
        // MUI draws sibling backgrounds before any foreground, including text field and button frames.
        return new Widget<>().background(DISPLAY)
            .left(6)
            .right(6)
            .top(y)
            .height(height);
    }

    private void dashboard(ModularPanel panel) {
        panel.child(display(20, 114))
            .child(display(146, 50));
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
                    .textAlign(Alignment.Center)
                    .shadow(true)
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
        panel.child(display(198, 18));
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
        return selected(options[0].getIntValue());
    }

    private HyperologyCollision selected(int index) {
        if (index == HyperologyCollision.ALL.length)
            return read(7) == HyperologyCollision.LOG_EXPERIMENTS ? HyperologyCollision.PLASMA
                : HyperologyCollision.RANDOMNESS_UXV;
        return HyperologyCollision.ALL[index];
    }

    private String product(HyperologyCollision recipe) {
        if (recipe.rp > 0) return format(
            "ote.gui.hpcm.experiment",
            recipe == HyperologyCollision.RANDOMNESS_UXV ? "UXV" : "UMV",
            grouped(recipe.rp));
        if (recipe == HyperologyCollision.PLASMA)
            return text("ote.gui.hpcm.plasma") + " " + grouped(recipe.amount) + " L";
        String first = text("particle." + recipe.first.getName()) + " x" + grouped(recipe.amount);
        return recipe.second == null ? first
            : first + " + " + text("particle." + recipe.second.getName()) + " x" + grouped(recipe.secondAmount);
    }

    private String colliderEnergy() {
        String energy = read(1) > 0 ? format(KEY + "paid", reading(0), reading(1)) : grouped(selected().eu) + " EU";
        return energy + "   " + grouped(HyperologyCollision.TICKS) + " t";
    }

    private String colliderStatus() {
        if (read(6) == 0) return DARK_RED + text(KEY + "offline");
        String state = text("ote.gui.hpcm.state." + read(2));
        return read(4) < 0 ? state : state + "  " + reading(3) + " / " + grouped(HyperologyCollision.TICKS) + " t";
    }

    private String colliderProduct() {
        int batch = (int) read(4);
        int choice = options[0].getIntValue();
        // A running batch keeps its product even if the player changes the selection.
        if (choice != HyperologyCollision.ALL.length && (batch < 0 || batch == choice)) return "";
        return format("ote.gui.hpcm.next", product(batch < 0 ? selected(choice) : HyperologyCollision.ALL[batch]));
    }

    private void targetButton(ModularPanel panel, PanelSyncManager sync) {
        // The picker is cached by ModularUI. Discard an unconfirmed preview whenever it reopens.
        IntValue choice = new IntValue(-1);
        IPanelHandler picker = IPanelHandler.simple(
            panel,
            (parent, player) -> new HyperologyTargetPanel(
                part,
                choice,
                this::target,
                this::selected,
                index -> sync.callSyncedAction(START, buf -> buf.writeInt(index))),
            true);
        IKey current = IKey.dynamic(() -> target(options[0].getIntValue()));
        panel.child(
            new ButtonWidget<>().size(280, 18)
                .pos(10, part == StarPart.BUILD ? 75 : 25)
                .overlay((context, x, y, w, h, theme) -> {
                    current.draw(context, x + 3, y, w - 20, h, theme);
                    GuiTextures.ARROW_DOWN.draw(context, x + w - 14, y + 4, 10, 10, theme);
                })
                .onMousePressed(b -> {
                    if (b != 0) return false;
                    choice.setIntValue(options[0].getIntValue());
                    picker.openPanel();
                    return true;
                }));
    }

    private void colliderPanel(ModularPanel panel) {
        panel.child(display(45, 83));
        panel.child(
            IKey.dynamic(() -> format("ote.gui.hpcm.input", grouped(selected().gev), grouped(selected().rate)))
                .asWidget()
                .pos(10, 49))
            .child(
                IKey.dynamic(() -> format("otht.nei.hgm.field", grouped(selected().bs), grouped(selected().bn)))
                    .asWidget()
                    .pos(10, 65))
            .child(
                IKey.dynamic(this::colliderEnergy)
                    .asWidget()
                    .scale(.9f)
                    .pos(10, 81))
            .child(
                IKey.dynamic(this::colliderStatus)
                    .asWidget()
                    .pos(10, 97))
            .child(
                IKey.dynamic(this::colliderProduct)
                    .asWidget()
                    .scale(.9f)
                    .pos(10, 113));
    }

    private void fields(ModularPanel panel) {
        for (int i = 0; i < 2; i++) {
            int k = i, y = 25 + i * 70;
            String unit = k == 0 ? "Bs" : "Bn";
            panel.child(display(y - 3, 65));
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

    private String target(int mode) {
        if (part == StarPart.COLLIDE) {
            return mode == HyperologyCollision.ALL.length
                ? format("ote.gui.hpcm.auto", Math.max(0, read(7)) + 1, HyperologyCollision.LOG_EXPERIMENTS + 1)
                : product(selected(mode));
        }
        if (part.logModule()) {
            int manual = part == StarPart.OBSERVE ? 1 : 0;
            return text(KEY + "mode." + (mode == 1 ? 2 : manual));
        }
        var list = RecipesHyperologyStar.processes(part);
        if (mode < 0 || mode >= list.size()) return "-";
        var p = list.get(mode);
        String name = p.recipe.mOutputs.length > 0 ? p.recipe.mOutputs[0].getDisplayName()
            : p.recipe.mFluidOutputs.length > 0 ? p.recipe.mFluidOutputs[0].getLocalizedName() : p.key;
        return name + " / " + grouped(p.bs) + " Bs";
    }

    private void processor(ModularPanel panel) {
        panel.child(display(21, 49));
        if (part.logModule()) panel.child(display(104, rpBalance == null ? 20 : 39));
        panel
            .child(
                IKey.dynamic(() -> read(6) == 0 ? DARK_RED + text(KEY + "offline") : DARK_GREEN + text(KEY + "online"))
                    .asWidget()
                    .pos(10, 26))
            .child(
                IKey.dynamic(() -> read(1) > 0 ? format(KEY + "paid", reading(0), reading(1)) : "")
                    .asWidget()
                    .scale(.9f)
                    .pos(10, 41))
            .child(
                IKey.dynamic(
                    () -> read(4) > 0 ? format(KEY + "run", reading(2), reading(3), reading(4))
                        : read(2) > 0 ? format("ote.gui.rph.parallel", reading(2)) : "")
                    .asWidget()
                    .pos(10, 56));
        if (part.logModule()) {
            panel.child(
                new ButtonWidget<>().size(280, 18)
                    .pos(10, 75)
                    .overlay(IKey.dynamic(() -> target(options[0].getIntValue())))
                    .tooltipBuilder(t -> t.addLine(IKey.lang(KEY + "cycle")))
                    .onMousePressed(b -> {
                        options[0].setIntValue(1 - options[0].getIntValue(), false, true);
                        return true;
                    }));
        }
        if (rpBalance != null) {
            NumberFormat amount = NumberFormat.getNumberInstance();
            panel.child(IKey.dynamic(() -> {
                BigDecimal balance = new BigDecimal(rpBalance.getStringValue());
                boolean shortfall = balance.compareTo(BigDecimal.valueOf(ProbabilityInterference.OBSERVATION)) < 0;
                return (shortfall && read(4) == 0 ? DARK_RED : DARK_GREEN)
                    + format("ote.gui.hlog.rp", amount.format(balance), grouped(ProbabilityInterference.OBSERVATION));
            })
                .asWidget()
                .pos(10, 128));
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
