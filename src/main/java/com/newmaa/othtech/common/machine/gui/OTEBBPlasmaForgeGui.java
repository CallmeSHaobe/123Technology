package com.newmaa.othtech.common.machine.gui;

import static com.newmaa.othtech.utils.OTHChatFormatting.*;

import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.api.widget.IWidget;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.value.sync.BooleanSyncValue;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.widgets.ListWidget;
import com.cleanroommc.modularui.widgets.layout.Flow;
import com.newmaa.othtech.common.OTHItemList;
import com.newmaa.othtech.common.machine.OTEBBPlasmaForge;
import com.newmaa.othtech.common.machine.OTEBBPlasmaForgeModule;

import gregtech.common.gui.modularui.multiblock.base.MTEMultiBlockBaseGui;

public class OTEBBPlasmaForgeGui extends MTEMultiBlockBaseGui<OTEBBPlasmaForge> {

    public OTEBBPlasmaForgeGui(OTEBBPlasmaForge multiblock) {
        super(multiblock);
    }

    @Override
    protected void registerSyncValues(PanelSyncManager syncManager) {
        super.registerSyncValues(syncManager);
        OTHWirelessModeButton.register(
            syncManager,
            "wireless",
            multiblock::isWirelessModeEnabled,
            multiblock::setWirelessModeEnabled,
            baseMetaTileEntity::isServerSide);
        syncManager.syncValue("wirelessAvailable", new BooleanSyncValue(multiblock::canEnableWirelessMode));
        if (multiblock instanceof OTEBBPlasmaForgeModule module) {
            OTHIsaBBLinkRow.register(syncManager, module::getIsaLinkStatus);
        }
    }

    @Override
    protected ListWidget<IWidget, ?> createTerminalTextWidget(PanelSyncManager sync, ModularPanel parent) {
        ListWidget<IWidget, ?> terminal = super.createTerminalTextWidget(sync, parent);
        if (multiblock instanceof OTEBBPlasmaForgeModule) {
            terminal.child(
                OTHIsaBBLinkRow.create(sync, OTHItemList.MegaIsaForge.get(1), "ote.gui.isa.bb.host", DARK_RED + BOLD));
        }
        return terminal;
    }

    @Override
    protected Flow createButtonColumn(ModularPanel panel, PanelSyncManager syncManager) {
        BooleanSyncValue state = syncManager.findSyncHandler("wireless", BooleanSyncValue.class);
        BooleanSyncValue available = syncManager.findSyncHandler("wirelessAvailable", BooleanSyncValue.class);
        return super.createButtonColumn(panel, syncManager).child(
            OTHWirelessModeButton.create(
                syncManager,
                "wireless",
                () -> state.getBoolValue() || available.getBoolValue(),
                (tooltip, enabled) -> {
                    OTHWirelessModeButton.addWirelessTooltip(tooltip, enabled);
                    if (!available.getBoolValue()) {
                        tooltip.addLine(IKey.lang("ote.bbpf.wireless.invalid"))
                            .addLine(IKey.lang("ote.bbpf.wireless.energyhatch"));
                    }
                })
                .marginBottom(2));
    }
}
