package com.newmaa.othtech.common.machine.gui;

import static com.newmaa.othtech.common.machine.machineclass.AntimonyFieldGenerator.LIMIT_BS;
import static com.newmaa.othtech.utils.OTHLocalization.format;

import com.cleanroommc.modularui.api.IPanelHandler;
import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.drawable.UITexture;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.utils.Alignment;
import com.cleanroommc.modularui.value.IntValue;
import com.cleanroommc.modularui.value.sync.IntSyncValue;
import com.cleanroommc.modularui.value.sync.LongSyncValue;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.widgets.ButtonWidget;
import com.cleanroommc.modularui.widgets.layout.Flow;
import com.cleanroommc.modularui.widgets.textfield.TextFieldWidget;
import com.newmaa.othtech.common.machine.OTEExtraLargeAntimonyFieldGenerator;
import com.newmaa.othtech.common.machine.machineclass.AntimonyFieldGenerator.Costs;

import gregtech.api.modularui2.GTGuiTextures;

public final class ExtraLargeAntimonyFieldGeneratorGui extends OTHMultiMachineGui<OTEExtraLargeAntimonyFieldGenerator> {

    private static final String PANEL = "xlAntimonyField";
    private static final String KEY = "ote.gui.xlafg.";
    private final IntSyncValue target;
    private final IntSyncValue output;
    private final LongSyncValue stored;
    private final IntValue draft = new IntValue(0);
    private Costs preview = new Costs(0);

    public ExtraLargeAntimonyFieldGeneratorGui(OTEExtraLargeAntimonyFieldGenerator machine) {
        super(machine);
        target = new IntSyncValue(machine::getStrength, machine::setStrength).allowC2S();
        output = new IntSyncValue(machine::getTransmittedBs);
        stored = new LongSyncValue(machine::getStoredIgnitionEU);
    }

    @Override
    protected void registerSyncValues(PanelSyncManager sync) {
        super.registerSyncValues(sync);
        sync.syncValue("sbTarget", target);
        sync.syncValue("sbOutput", output);
        sync.syncValue("sbStored", stored);
    }

    @Override
    protected Flow createRightPanelGapRow(ModularPanel parent, PanelSyncManager sync) {
        IPanelHandler settings = sync
            .syncedPanel(PANEL, true, (manager, handler) -> settingsPanel(parent, handler::closePanel));
        UITexture icon = UITexture.fullImage("123technology", HyperologyFieldIcon.TEXTURE);
        return super.createRightPanelGapRow(parent, sync).child(
            new ButtonWidget<>().size(18)
                .overlay((context, x, y, w, h, theme) -> {
                    float v = HyperologyFieldIcon.frameStart(output.getIntValue() != 0);
                    icon.drawSubArea(x, y, w, h, 0, v, 1, v + HyperologyFieldIcon.FRAME_HEIGHT, theme);
                })
                .onMousePressed(button -> {
                    if (settings.isPanelOpen()) settings.closePanel();
                    else {
                        draft.setIntValue(target.getIntValue());
                        settings.openPanel();
                    }
                    return true;
                })
                .tooltipAutoUpdate(true)
                .tooltipBuilder(
                    t -> t.addLine(IKey.lang(KEY + "title"))
                        .addLine(IKey.dynamic(this::status))
                        .addLine(IKey.dynamic(() -> format(KEY + "stored", stored.getLongValue())))));
    }

    private String status() {
        int bs = output.getIntValue();
        return bs < 0 ? format(KEY + "niobium", -bs) : format(KEY + "antimony", bs);
    }

    private Costs preview(TextFieldWidget input) {
        int value;
        try {
            value = Integer.parseInt(input.getText());
        } catch (NumberFormatException ignored) {
            value = draft.getIntValue();
        }
        if (preview.strengthBs != value) preview = new Costs(value);
        return preview;
    }

    private ModularPanel settingsPanel(ModularPanel parent, Runnable close) {
        TextFieldWidget input = new TextFieldWidget().value(draft)
            .numbersInt(-LIMIT_BS, LIMIT_BS)
            .setMaxLength(7)
            .setTextAlignment(Alignment.Center)
            .size(67, 16)
            .pos(125, 25);
        return new ModularPanel(PANEL).relative(parent)
            .left(2)
            .top(2)
            .size(202, 177)
            .background(GTGuiTextures.BACKGROUND_POPUP_STANDARD)
            .child(
                IKey.lang(KEY + "title")
                    .asWidget()
                    .pos(10, 8))
            .child(
                new ButtonWidget<>().size(14)
                    .pos(180, 6)
                    .overlay(IKey.str("×"))
                    .onMousePressed(button -> {
                        close.run();
                        return true;
                    }))
            .child(
                IKey.lang(KEY + "target")
                    .asWidget()
                    .pos(10, 29))
            .child(input)
            .child(
                IKey.dynamic(this::status)
                    .asWidget()
                    .pos(10, 46))
            .child(
                IKey.dynamic(() -> format(KEY + "stored", stored.getLongValue()))
                    .asWidget()
                    .pos(10, 59))
            .child(
                IKey.dynamic(() -> format(KEY + "ignite", preview(input).ignitionEU))
                    .asWidget()
                    .pos(10, 72))
            .child(
                IKey.dynamic(() -> format(KEY + "power", preview(input).maintenanceEUt))
                    .asWidget()
                    .pos(10, 85))
            .child(
                IKey.dynamic(() -> format(KEY + "boron", preview(input).boronL))
                    .asWidget()
                    .pos(10, 98))
            .child(
                IKey.dynamic(() -> format(KEY + "sulfur", preview(input).sulfurL))
                    .asWidget()
                    .pos(10, 111))
            .child(
                IKey.dynamic(() -> format(KEY + "excited", preview(input).excitedAntimonyL))
                    .asWidget()
                    .pos(10, 124))
            .child(
                IKey.lang(KEY + "warning")
                    .asWidget()
                    .pos(10, 137))
            .child(
                new ButtonWidget<>().size(182, 17)
                    .pos(10, 151)
                    .overlay(IKey.lang(KEY + "apply"))
                    .onMousePressed(button -> {
                        if (button != 0) return false;
                        target.setIntValue(preview(input).strengthBs, false, true);
                        close.run();
                        return true;
                    }));
    }
}
