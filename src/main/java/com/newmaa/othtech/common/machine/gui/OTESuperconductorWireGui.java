package com.newmaa.othtech.common.machine.gui;

import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.widgets.layout.Flow;
import com.newmaa.othtech.common.machine.OTESuperconductorWire;

import gregtech.api.modularui2.GTGuiTextures;

public final class OTESuperconductorWireGui extends OTHMultiMachineGui<OTESuperconductorWire> {

    private static final String ANIMATION = "wireAnimation";

    public OTESuperconductorWireGui(OTESuperconductorWire multiblock) {
        super(multiblock);
    }

    @Override
    protected void registerSyncValues(PanelSyncManager sync) {
        super.registerSyncValues(sync);
        OTHWirelessModeButton.register(
            sync,
            ANIMATION,
            multiblock::isAnimationEnabled,
            multiblock::setAnimationEnabled,
            baseMetaTileEntity::isServerSide);
    }

    @Override
    protected Flow createLeftPanelGapRow(ModularPanel parent, PanelSyncManager sync) {
        return super.createLeftPanelGapRow(parent, sync).child(
            OTHWirelessModeButton
                .createModeButton(
                    sync,
                    ANIMATION,
                    () -> true,
                    GTGuiTextures.OVERLAY_BUTTON_LMA_ANIMATION_OFF,
                    GTGuiTextures.OVERLAY_BUTTON_LMA_ANIMATION_ON,
                    (tooltip, enabled) -> tooltip
                        .addLine(IKey.lang(enabled ? "ote.gui.swc.disable" : "ote.gui.swc.enable")))
                .size(16));
    }
}
