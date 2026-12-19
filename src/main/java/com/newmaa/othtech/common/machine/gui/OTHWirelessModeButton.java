package com.newmaa.othtech.common.machine.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;

import net.minecraft.util.StatCollector;

import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.drawable.DynamicDrawable;
import com.cleanroommc.modularui.drawable.UITexture;
import com.cleanroommc.modularui.screen.RichTooltip;
import com.cleanroommc.modularui.utils.BooleanConsumer;
import com.cleanroommc.modularui.value.sync.BooleanSyncValue;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.widgets.ButtonWidget;
import com.gtnewhorizons.modularui.api.drawable.IDrawable;
import com.gtnewhorizons.modularui.api.screen.ModularWindow;
import com.gtnewhorizons.modularui.common.widget.FakeSyncWidget;

import gregtech.api.gui.modularui.GTUITextures;

public final class OTHWirelessModeButton {

    private static final String DOMAIN = "123technology";
    private static final String OFF_PATH = "gui/modes/wireless_0";
    private static final String ON_PATH = "gui/modes/wireless_1";
    private static final String LABEL = "ote.gui.mode.wireless";
    private static final UITexture OFF_ICON = UITexture.fullImage(DOMAIN, OFF_PATH);
    private static final UITexture ON_ICON = UITexture.fullImage(DOMAIN, ON_PATH);

    private OTHWirelessModeButton() {}

    public static void register(PanelSyncManager sync, String key, BooleanSupplier getter, BooleanConsumer setter,
        BooleanSupplier serverSide) {
        BooleanSyncValue state = new BooleanSyncValue(getter);
        sync.syncValue(key, state);
        // Send desired state separately. The icon only follows the server's accepted state.
        sync.syncValue(key + "Request", new BooleanSyncValue(() -> false, requested -> {
            if (!serverSide.getAsBoolean()) return;
            setter.accept(requested);
            state.notifyUpdate();
        }).allowC2S());
    }

    public static ButtonWidget<?> create(PanelSyncManager sync, String key, BooleanSupplier canClick,
        BiConsumer<RichTooltip, Boolean> tooltip) {
        return createModeButton(sync, key, canClick, OFF_ICON, ON_ICON, tooltip);
    }

    public static ButtonWidget<?> createModeButton(PanelSyncManager sync, String key, BooleanSupplier canClick,
        UITexture off, UITexture on, BiConsumer<RichTooltip, Boolean> tooltip) {
        BooleanSyncValue state = sync.findSyncHandler(key, BooleanSyncValue.class);
        BooleanSyncValue request = sync.findSyncHandler(key + "Request", BooleanSyncValue.class);
        // ModularUI2 skips drawing disabled widgets. Keep the icon and requirement tooltip visible.
        return new ButtonWidget<>().overlay(new DynamicDrawable(() -> state.getBoolValue() ? on : off))
            .onMousePressed(button -> {
                if (button != 0 || !canClick.getAsBoolean()) return false;
                request.setBoolValue(!state.getBoolValue(), false, true);
                return true;
            })
            .tooltipAutoUpdate(true)
            .tooltipBuilder(t -> tooltip.accept(t, state.getBoolValue()));
    }

    public static void addWirelessTooltip(RichTooltip tooltip, boolean enabled) {
        tooltip.addLine(IKey.lang(LABEL))
            .addLine(IKey.lang(stateKey(enabled)));
    }

    public static void addLegacy(ModularWindow.Builder builder, int x, int y, BooleanSupplier getter,
        BooleanConsumer setter, BooleanSupplier canClick, String... requirementKeys) {
        boolean[] clientState = { false };
        boolean[] clientCanClick = { false };
        IDrawable off = com.gtnewhorizons.modularui.api.drawable.UITexture.fullImage(DOMAIN, OFF_PATH);
        IDrawable on = com.gtnewhorizons.modularui.api.drawable.UITexture.fullImage(DOMAIN, ON_PATH);
        builder.widget(new com.gtnewhorizons.modularui.common.widget.ButtonWidget().setOnClick((click, widget) -> {
            if (!widget.isClient() && click.mouseButton == 0 && canClick.getAsBoolean()) {
                setter.accept(!getter.getAsBoolean());
            }
        })
            .setBackground(() -> new IDrawable[] { GTUITextures.BUTTON_STANDARD, clientState[0] ? on : off })
            .dynamicTooltip(() -> {
                List<String> lines = new ArrayList<>();
                lines.add(StatCollector.translateToLocal(LABEL));
                lines.add(StatCollector.translateToLocal(stateKey(clientState[0])));
                if (!clientCanClick[0]) {
                    for (String key : requirementKeys) lines.add(StatCollector.translateToLocal(key));
                }
                return lines;
            })
            .setUpdateTooltipEveryTick(true)
            .setPos(x, y)
            .setSize(16, 16));
        builder.widget(new FakeSyncWidget.BooleanSyncer(getter::getAsBoolean, state -> clientState[0] = state));
        builder
            .widget(new FakeSyncWidget.BooleanSyncer(canClick::getAsBoolean, allowed -> clientCanClick[0] = allowed));
    }

    private static String stateKey(boolean enabled) {
        return LABEL + (enabled ? ".on" : ".off");
    }
}
