package com.newmaa.othtech.common.machine.gui;

import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.value.sync.BooleanSyncValue;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.widgets.layout.Flow;
import com.newmaa.othtech.common.machine.OTETangShanSteelFactory;

public class OTETangShanSteelFactoryGui extends OTHMultiMachineGui<OTETangShanSteelFactory> {

    public OTETangShanSteelFactoryGui(OTETangShanSteelFactory multiblock) {
        super(multiblock);
    }

    @Override
    protected void registerSyncValues(PanelSyncManager sync) {
        super.registerSyncValues(sync);
        OTHWirelessModeButton.register(
            sync,
            "wireless",
            multiblock::isWirelessModeEnabled,
            multiblock::setWirelessModeEnabled,
            baseMetaTileEntity::isServerSide);
        sync.syncValue("wirelessSwitchAvailable", new BooleanSyncValue(multiblock::canSwitchWirelessMode));
    }

    @Override
    protected Flow createButtonColumn(ModularPanel panel, PanelSyncManager sync) {
        BooleanSyncValue available = sync.findSyncHandler("wirelessSwitchAvailable", BooleanSyncValue.class);
        return super.createButtonColumn(panel, sync)
            .child(OTHWirelessModeButton.create(sync, "wireless", available::getBoolValue, (tooltip, enabled) -> {
                OTHWirelessModeButton.addWirelessTooltip(tooltip, enabled);
                if (!available.getBoolValue()) tooltip.addLine(IKey.lang("ote.gui.mode.wireless.idle_required"));
            })
                .marginBottom(2));
    }
}
