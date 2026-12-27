package com.newmaa.othtech.common.machine.gui;

import static com.newmaa.othtech.utils.OTHLocalization.format;

import java.util.Locale;

import com.cleanroommc.modularui.api.IPanelHandler;
import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.drawable.UITexture;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.utils.Alignment;
import com.cleanroommc.modularui.value.sync.IntSyncValue;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.widgets.ButtonWidget;
import com.cleanroommc.modularui.widgets.layout.Flow;
import com.cleanroommc.modularui.widgets.textfield.TextFieldWidget;
import com.newmaa.othtech.common.machine.OTELargeHyperologyReactor;
import com.newmaa.othtech.common.machine.machineclass.AntimonyField;

import gregtech.api.modularui2.GTGuiTextures;

public final class LargeHyperologyReactorGui extends OTHMultiMachineGui<OTELargeHyperologyReactor> {

    private static final String PANEL = "antimonyField";
    private static final String KEY = "ote.gui.lhr.";
    private final IntSyncValue strength;
    private final IntSyncValue sulfur;
    private final IntSyncValue boron;
    private final IntSyncValue tier;
    private final IntSyncValue remaining;
    private final IntSyncValue required;
    private final IntSyncValue wireless;

    public LargeHyperologyReactorGui(OTELargeHyperologyReactor machine) {
        super(machine);
        strength = new IntSyncValue(machine::getStrength, machine::setStrength).allowC2S();
        sulfur = new IntSyncValue(machine::getSulfurLimit, machine::setSulfurLimit).allowC2S();
        boron = new IntSyncValue(machine::getBoronLimit, machine::setBoronLimit).allowC2S();
        tier = new IntSyncValue(machine::energyTier);
        remaining = new IntSyncValue(machine::getFieldTicks);
        required = new IntSyncValue(machine::getRequiredStrength);
        wireless = new IntSyncValue(machine::getWirelessBs);
    }

    @Override
    protected void registerSyncValues(PanelSyncManager sync) {
        super.registerSyncValues(sync);
        sync.syncValue("sbStrength", strength);
        sync.syncValue("sbSulfur", sulfur);
        sync.syncValue("sbBoron", boron);
        sync.syncValue("sbTier", tier);
        sync.syncValue("sbTicks", remaining);
        sync.syncValue("sbRequired", required);
        sync.syncValue("sbWireless", wireless);
    }

    @Override
    protected Flow createRightPanelGapRow(ModularPanel parent, PanelSyncManager sync) {
        IPanelHandler settings = sync
            .syncedPanel(PANEL, true, (manager, handler) -> settingsPanel(parent, handler::closePanel));
        UITexture icon = UITexture.fullImage("123technology", HyperologyFieldIcon.TEXTURE);
        return super.createRightPanelGapRow(parent, sync).child(
            new ButtonWidget<>().size(18)
                .overlay((context, x, y, w, h, theme) -> {
                    float v = HyperologyFieldIcon.frameStart(remaining.getIntValue() > 0 || wireless.getIntValue() > 0);
                    icon.drawSubArea(x, y, w, h, 0, v, 1, v + HyperologyFieldIcon.FRAME_HEIGHT, theme);
                })
                .onMousePressed(button -> {
                    if (settings.isPanelOpen()) settings.closePanel();
                    else settings.openPanel();
                    return true;
                })
                .tooltipBuilder(
                    t -> t.addLine(IKey.lang(KEY + "title"))
                        .addLine(IKey.dynamic(this::fieldStatus))));
    }

    private String fieldStatus() {
        return wireless.getIntValue() > 0 ? format(KEY + "wireless", wireless.getIntValue())
            : format(KEY + "remaining", seconds(remaining.getIntValue()));
    }

    private ModularPanel settingsPanel(ModularPanel parent, Runnable close) {
        return new ModularPanel(PANEL).relative(parent)
            .left(4)
            .top(4)
            .size(196, 171)
            .background(GTGuiTextures.BACKGROUND_POPUP_STANDARD)
            .child(
                IKey.lang(KEY + "title")
                    .asWidget()
                    .pos(10, 8))
            .child(
                new ButtonWidget<>().size(14)
                    .pos(174, 6)
                    .overlay(IKey.str("×"))
                    .onMousePressed(button -> {
                        close.run();
                        return true;
                    }))
            .child(row("strength", strength, 1, AntimonyField.MAX_STRENGTH, 27))
            .child(row("sulfur", sulfur, 2, Integer.MAX_VALUE, 48))
            .child(row("boron", boron, 2, Integer.MAX_VALUE, 69))
            .child(
                IKey.dynamic(
                    () -> format(
                        KEY + "power",
                        wireless.getIntValue() > 0 ? 0 : AntimonyField.idleEUt(strength.getIntValue())))
                    .asWidget()
                    .pos(10, 93))
            .child(
                IKey.dynamic(
                    () -> wireless.getIntValue() > 0 ? format(KEY + "standby")
                        : format(
                            KEY + "estimate",
                            seconds(
                                AntimonyField
                                    .durationTicks(tier.getIntValue(), sulfur.getIntValue(), boron.getIntValue()))))
                    .asWidget()
                    .pos(10, 110))
            .child(
                IKey.dynamic(this::fieldStatus)
                    .asWidget()
                    .pos(10, 127))
            .child(
                IKey.dynamic(
                    () -> required.getIntValue() == 0 ? ""
                        : ((wireless.getIntValue() > 0 ? wireless.getIntValue() : strength.getIntValue())
                            < required.getIntValue() ? "§c" : "")
                            + format("ote.hyperology.required", required.getIntValue()))
                    .asWidget()
                    .pos(10, 144));
    }

    private static Flow row(String key, IntSyncValue value, int min, int max, int y) {
        return Flow.row()
            .pos(10, y)
            .size(176, 17)
            .crossAxisAlignment(Alignment.CrossAxis.CENTER)
            .child(
                IKey.lang(KEY + key)
                    .asWidget()
                    .width(105))
            .child(
                new TextFieldWidget().value(value)
                    .numbersInt(min, max)
                    .setMaxLength(10)
                    .setTextAlignment(Alignment.Center)
                    .size(70, 16));
    }

    private static String seconds(int ticks) {
        return String.format(Locale.ROOT, "%.2f", ticks / 20.0);
    }
}
