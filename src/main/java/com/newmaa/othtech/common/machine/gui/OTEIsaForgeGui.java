package com.newmaa.othtech.common.machine.gui;

import static com.newmaa.othtech.utils.OTHChatFormatting.*;

import java.util.function.IntSupplier;

import com.cleanroommc.modularui.api.widget.IWidget;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.widgets.ListWidget;
import com.newmaa.othtech.common.OTHItemList;
import com.newmaa.othtech.common.machine.OTEMegaIsaForge;

/** ISA's terminal shows the server's current module state independently of its recipe status. */
public final class OTEIsaForgeGui extends OTHPrimaryModeGui<OTEMegaIsaForge> {

    public OTEIsaForgeGui(OTEMegaIsaForge machine, IntSupplier mode, Runnable cycle) {
        super(machine, "isa_forge", 2, mode, cycle, index -> "ote.tm.mifo.mode." + index);
    }

    @Override
    protected void registerSyncValues(PanelSyncManager sync) {
        super.registerSyncValues(sync);
        OTHIsaBBLinkRow.register(sync, multiblock::getBBModuleStatus);
    }

    @Override
    protected ListWidget<IWidget, ?> createTerminalTextWidget(PanelSyncManager sync, ModularPanel parent) {
        return super.createTerminalTextWidget(sync, parent).child(
            OTHIsaBBLinkRow
                .create(sync, OTHItemList.BBPlasmaForgeModule.get(1), "ote.gui.isa.bb.module", AQUA + ITALIC));
    }
}
