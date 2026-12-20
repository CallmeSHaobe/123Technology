package com.newmaa.othtech.common.machine.gui;

import com.cleanroommc.modularui.api.widget.IWidget;
import com.cleanroommc.modularui.drawable.UITexture;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.newmaa.othtech.common.machine.OTESunFactory;

import gregtech.common.gui.modularui.multiblock.base.MTEMultiBlockBaseGui;

public class OTESunFactoryGui extends MTEMultiBlockBaseGui<OTESunFactory> {

    /** Mode icons, index = machine mode = recipe map (0 PCB, 1 SMD, 2 wafer, 3 components). */
    public static final UITexture[] MODE_ICONS = { UITexture.fullImage("123technology", "gui/modes/sun_0"),
        UITexture.fullImage("123technology", "gui/modes/sun_1"),
        UITexture.fullImage("123technology", "gui/modes/sun_2"),
        UITexture.fullImage("123technology", "gui/modes/sun_3") };

    public OTESunFactoryGui(OTESunFactory multiblock) {
        super(multiblock);
        withMachineModeIcons(MODE_ICONS);
    }

    @Override
    protected IWidget createModeSwitchButton(PanelSyncManager syncManager) {
        return OTHPrimaryModeGui.createPrimaryModeButton(
            syncManager,
            MODE_ICONS,
            multiblock::getMachineMode,
            () -> multiblock.setMachineMode(multiblock.nextMachineMode()),
            multiblock::getMachineModeName);
    }
}
