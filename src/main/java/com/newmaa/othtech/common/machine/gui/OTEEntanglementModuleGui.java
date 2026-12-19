package com.newmaa.othtech.common.machine.gui;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatNumber;
import static net.minecraft.util.StatCollector.translateToLocalFormatted;

import java.util.function.LongSupplier;

import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.api.widget.IWidget;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.value.sync.LongSyncValue;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.widgets.ListWidget;

import gregtech.common.gui.modularui.multiblock.base.TileEntityModuleBaseGui;
import gregtech.common.gui.modularui.widget.settings.SettingsPanel;
import gregtech.common.gui.modularui.widget.settings.SettingsPanelBuilder;
import gtnhintergalactic.tile.multi.elevatormodules.TileEntityModuleBase;
import tectech.thing.metaTileEntity.multi.base.parameter.IntegerParameter;

public final class OTEEntanglementModuleGui<T extends TileEntityModuleBase> extends TileEntityModuleBaseGui<T> {

    // ===================== GUI State =====================

    private static final String BALANCE_SYNC = "othEntanglementBalance";

    private final LongSupplier dimensionBalance;
    private final IntegerParameter parallelLimit;
    private final IntegerParameter duration;

    // ===================== Constructors =====================

    public OTEEntanglementModuleGui(T multiblock, LongSupplier dimensionBalance, IntegerParameter parallelLimit,
        IntegerParameter duration) {
        super(multiblock);
        this.dimensionBalance = dimensionBalance;
        this.parallelLimit = parallelLimit;
        this.duration = duration;
    }

    // ===================== Settings =====================

    @Override
    protected SettingsPanelBuilder getSettingsPanelBuilder() {
        SettingsPanelBuilder builder = SettingsPanel.builder();
        addParameterEditor(builder, parallelLimit);
        addParameterEditor(builder, duration);
        return builder;
    }

    private void addParameterEditor(SettingsPanelBuilder builder, IntegerParameter parameter) {
        // Each panel gets its own sync handler; do not reuse a handler across GUI instances.
        builder
            .addIntEditor(IKey.lang(parameter.getLangKey()), () -> parameter.validate(parameter.getValue()), value -> {
                int validated = parameter.validate(value);
                if (validated == parameter.getValue()) return;
                parameter.setValue(validated);
                if (multiblock.getBaseMetaTileEntity()
                    .isServerSide()) multiblock.markDirty();
            }, parameter::validate, (panel, syncManager, editor) -> editor.acceptsExpressions(false));
    }

    // ===================== Sync and Widgets =====================

    @Override
    protected void registerSyncValues(PanelSyncManager syncManager) {
        super.registerSyncValues(syncManager);
        syncManager.syncValue(BALANCE_SYNC, new LongSyncValue(dimensionBalance));
    }

    @Override
    protected ListWidget<IWidget, ?> createTerminalTextWidget(PanelSyncManager syncManager, ModularPanel parent) {
        LongSyncValue balance = syncManager.findSyncHandler(BALANCE_SYNC, LongSyncValue.class);
        return super.createTerminalTextWidget(syncManager, parent).child(
            IKey.dynamic(() -> translateToLocalFormatted("ote.entanglement.balance", formatNumber(balance.getValue())))
                .asWidget()
                .color(0x55FFFF)
                .fullWidth()
                .marginBottom(3));
    }
}
