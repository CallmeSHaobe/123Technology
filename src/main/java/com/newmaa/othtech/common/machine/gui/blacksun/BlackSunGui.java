package com.newmaa.othtech.common.machine.gui.blacksun;

import static gregtech.api.modularui2.GTGuiTextures.*;

import com.cleanroommc.modularui.api.drawable.IDrawable;
import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.drawable.DynamicDrawable;
import com.cleanroommc.modularui.factory.PosGuiData;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.utils.MathUtils;
import com.cleanroommc.modularui.value.StringValue;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.value.sync.StringSyncValue;
import com.cleanroommc.modularui.widget.ParentWidget;
import com.cleanroommc.modularui.widgets.ButtonWidget;
import com.cleanroommc.modularui.widgets.textfield.TextFieldWidget;
import com.newmaa.othtech.common.machine.gui.OTHMultiMachineGui;
import com.newmaa.othtech.common.machine.machineclass.OTHBlackSunMachineBase;
import com.newmaa.othtech.common.machine.machineclass.blacksun.BlackSunConsole;

import gregtech.common.modularui2.factory.GTBaseGuiBuilder;

public final class BlackSunGui extends OTHMultiMachineGui<OTHBlackSunMachineBase<?>> {

    public BlackSunGui(OTHBlackSunMachineBase<?> machine) {
        super(machine);
    }

    @Override
    public ModularPanel build(PosGuiData data, PanelSyncManager sync, UISettings settings) {
        setMachineModeIcons();
        registerSyncValues(sync);
        BlackSunConsole console = new BlackSunConsole(multiblock);
        StringSyncValue state = new StringSyncValue(console::snapshot);
        StringSyncValue command = new StringSyncValue(() -> "", console::accept);
        sync.syncValue("bs.state", state);
        sync.syncValue("bs.command", command.allowC2S());

        ModularPanel panel = new GTBaseGuiBuilder(multiblock, data, sync, settings).setWidth(BlackSunBoard.WIDTH)
            .setHeight(BlackSunBoard.HEIGHT)
            .doesAddTitle(false)
            .doesAddGregTechLogo(false)
            .doesBindPlayerInventory(false)
            .build()
            .background(IDrawable.EMPTY)
            .disableHoverThemeBackground(true);
        initPanelMap(panel, sync);
        // Native GT scale even at 320 x 240. Only the terminal changes when a picker opens.
        BlackSunBoard board = new BlackSunBoard(multiblock.kind(), state, command);
        panel.child(board.size(BlackSunBoard.WIDTH, BlackSunBoard.HEIGHT));
        panel.child(
            new ParentWidget<>().size(190, 76)
                .pos(4, 152)
                .child(createInventoryRow(panel, sync)));
        panel.child(
            createTerminalParentWidget(panel, sync).pos(4, 4)
                .setEnabledIf(w -> board.diagnostics));
        panel.child(
            new TextFieldWidget().value(new StringValue.Dynamic(() -> board.draft, s -> board.draft = s))
                .formatAsInteger(true)
                .setValidator(raw -> resolveInput(raw, board.max))
                .setMaxLength(24)
                .size(129, 16)
                .pos(12, 50)
                .setEnabledIf(w -> board.editing()));
        panel.child(
            button(145, 49, OVERLAY_BUTTON_CHECKMARK, board::confirm)
                .tooltip(t -> t.addLine(IKey.lang("oth.blacksun.gui.apply")))
                .setEnabledIf(w -> board.editing()));
        panel.child(
            button(166, 49, OVERLAY_BUTTON_CROSS, board::cancel)
                .tooltip(t -> t.addLine(IKey.lang("oth.blacksun.gui.close")))
                .setEnabledIf(w -> board.editing()));
        panel.child(
            button(172, 103, PICTURE_INFO, board::toggleDiagnostics)
                .background(new DynamicDrawable(() -> board.diagnostics ? BUTTON_STANDARD_PRESSED : BUTTON_STANDARD))
                .tooltip(t -> t.addLine(IKey.lang("oth.blacksun.gui.report"))));
        IDrawable effects = new DynamicDrawable(
            () -> board.effectsEnabled() ? OVERLAY_BUTTON_LMA_ANIMATION_ON : OVERLAY_BUTTON_LMA_ANIMATION_OFF);
        panel.child(
            button(172, 127, effects, () -> board.send(9, board.effectsEnabled() ? 0 : 1))
                .background(
                    new DynamicDrawable(() -> board.effectsEnabled() ? BUTTON_STANDARD_PRESSED : BUTTON_STANDARD))
                .tooltipAutoUpdate(true)
                .tooltipBuilder(
                    t -> t.addLine(IKey.lang("oth.blacksun.effects"))
                        .addLine(IKey.lang(board.effectsEnabled() ? "oth.blacksun.on" : "oth.blacksun.off"))));
        return panel;
    }

    private static ButtonWidget<?> button(int x, int y, IDrawable icon, Runnable action) {
        return new ButtonWidget<>().size(18)
            .pos(x, y)
            .overlay(icon)
            .onMousePressed(button -> {
                if (button != 0) return false;
                action.run();
                return true;
            });
    }

    // Keep GT expressions and percentages. The bounded numbersLong validator would turn
    // empty input into zero and clamp bad values before the player even presses OK.
    static String resolveInput(String raw, long max) {
        if (raw.isEmpty()) return raw;
        var result = MathUtils.parseExpressionWholeNumber(raw, -1);
        if (result.isFailure() || !result.getResult()
            .isNumberValue()) return raw;
        double value = result.getResult()
            .getNumberValue()
            .doubleValue();
        if (!Double.isFinite(value) || value < 0) return raw;
        return Long.toString(MathUtils.percentOrSelf(raw, value, max));
    }
}
