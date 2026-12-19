package com.newmaa.othtech.common.machine.gui;

import java.util.function.Supplier;

import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;

import com.cleanroommc.modularui.api.drawable.IDrawable;
import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.utils.Alignment;
import com.cleanroommc.modularui.value.sync.BooleanSyncValue;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.widgets.ItemDisplayWidget;
import com.cleanroommc.modularui.widgets.layout.Flow;
import com.newmaa.othtech.common.machine.OTEMegaIsaForge.BBModuleStatus;

/** Read-only, server-synced status for both ends of the ISA/BB connection. */
final class OTHIsaBBLinkRow {

    private static final String CONNECTED = "othIsaBBConnected";
    private static final String INCOMPLETE = "othIsaBBIncomplete";

    private OTHIsaBBLinkRow() {}

    static void register(PanelSyncManager sync, Supplier<BBModuleStatus> status) {
        sync.syncValue(CONNECTED, new BooleanSyncValue(() -> status.get() == BBModuleStatus.CONNECTED));
        sync.syncValue(INCOMPLETE, new BooleanSyncValue(() -> status.get() == BBModuleStatus.INCOMPLETE));
    }

    static Flow create(PanelSyncManager sync, ItemStack counterpart, String textKey) {
        BooleanSyncValue connected = sync.findSyncHandler(CONNECTED, BooleanSyncValue.class);
        BooleanSyncValue incomplete = sync.findSyncHandler(INCOMPLETE, BooleanSyncValue.class);
        return Flow.row()
            .coverChildren()
            .marginTop(2)
            .child(
                new ItemDisplayWidget().background(IDrawable.EMPTY)
                    .disableHoverBackground()
                    .size(14)
                    .marginRight(4)
                    .item(counterpart))
            .child(
                IKey.lang(textKey)
                    .alignment(Alignment.CenterLeft)
                    .asWidget()
                    .width(90)
                    .height(14))
            .child(IKey.dynamic(() -> {
                if (connected.getBoolValue()) return EnumChatFormatting.GREEN + "true";
                return (incomplete.getBoolValue() ? EnumChatFormatting.YELLOW : EnumChatFormatting.RED) + "false";
            })
                .alignment(Alignment.CenterLeft)
                .asWidget()
                .width(33)
                .height(14)
                .tooltipBuilder(
                    t -> t.addLine(
                        IKey.dynamic(
                            () -> net.minecraft.util.StatCollector.translateToLocal(
                                connected.getBoolValue() ? "ote.gui.isa.bb.connected"
                                    : incomplete.getBoolValue() ? "ote.gui.isa.bb.incomplete"
                                        : "ote.gui.isa.bb.unlinked")))));
    }
}
