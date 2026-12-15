package com.newmaa.othtech.machine.gui.blacksun;

import com.cleanroommc.modularui.api.drawable.IDrawable;
import com.cleanroommc.modularui.factory.PosGuiData;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.utils.MathUtils;
import com.cleanroommc.modularui.value.StringValue;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.value.sync.StringSyncValue;
import com.cleanroommc.modularui.widget.ParentWidget;
import com.cleanroommc.modularui.widgets.textfield.TextFieldWidget;
import com.newmaa.othtech.machine.gui.OTHMultiMachineGui;
import com.newmaa.othtech.machine.machineclass.OTHMultiMachineBase;
import com.newmaa.othtech.machine.machineclass.blacksun.BlackSunConsole;
import com.newmaa.othtech.machine.machineclass.blacksun.BlackSunRuntime;

import gregtech.common.modularui2.factory.GTBaseGuiBuilder;

public final class BlackSunGui extends OTHMultiMachineGui<OTHMultiMachineBase<?>> {

    private final BlackSunRuntime runtime;

    public BlackSunGui(OTHMultiMachineBase<?> machine, BlackSunRuntime runtime) {
        super(machine);
        this.runtime = runtime;
    }

    @Override
    public ModularPanel build(PosGuiData data, PanelSyncManager sync, UISettings settings) {
        setMachineModeIcons();
        registerSyncValues(sync);
        BlackSunConsole console = new BlackSunConsole(runtime);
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
        BlackSunBoard board = new BlackSunBoard(runtime.kind(), state, command);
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
        return panel;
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
