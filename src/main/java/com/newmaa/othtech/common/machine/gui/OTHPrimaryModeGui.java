package com.newmaa.othtech.common.machine.gui;

import java.util.Arrays;
import java.util.function.IntFunction;
import java.util.function.IntSupplier;

import net.minecraft.util.StatCollector;

import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.api.widget.IWidget;
import com.cleanroommc.modularui.drawable.DynamicDrawable;
import com.cleanroommc.modularui.drawable.UITexture;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.value.sync.IntSyncValue;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.widgets.ButtonWidget;
import com.cleanroommc.modularui.widgets.layout.Flow;
import com.gtnewhorizons.modularui.api.drawable.IDrawable;
import com.gtnewhorizons.modularui.api.screen.ModularWindow;
import com.gtnewhorizons.modularui.common.widget.FakeSyncWidget;

import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;
import gregtech.api.util.GTUtility;
import tectech.thing.gui.TecTechUITextures;

/** The GT mode button slot, using each controller's existing persisted mode as its source of truth. */
public class OTHPrimaryModeGui<T extends MTEMultiBlockBase> extends OTHMultiMachineGui<T> {

    private static final String DOMAIN = "123technology";
    private static final String STATE = "othPrimaryMode";
    private static final String CYCLE = "othCyclePrimaryMode";
    private static final String TITLE = "GT5U.gui.button.mode_switch";

    private final UITexture[] icons;
    private final IntSupplier mode;
    private final Runnable cycle;
    private final IntFunction<String> label;

    public OTHPrimaryModeGui(T machine, String key, int count, IntSupplier mode, Runnable cycle,
        IntFunction<String> label) {
        super(machine);
        this.mode = mode;
        this.cycle = cycle;
        this.label = label;
        icons = new UITexture[count];
        for (int i = 0; i < count; i++) {
            icons[i] = UITexture.fullImage(DOMAIN, iconPath(key, i));
        }
    }

    @Override
    protected Flow createLeftPanelGapRow(ModularPanel parent, PanelSyncManager sync) {
        return super.createLeftPanelGapRow(parent, sync).child(
            createPrimaryModeButton(
                sync,
                icons,
                mode,
                cycle,
                index -> StatCollector.translateToLocal(label.apply(index))));
    }

    public static IWidget createPrimaryModeButton(PanelSyncManager sync, UITexture[] icons, IntSupplier mode,
        Runnable cycle, IntFunction<String> localizedLabel) {
        IntSyncValue state = new IntSyncValue(mode);
        sync.syncValue(STATE, state);
        // A click carries no mode value. The server evaluates the current state and any upgrade gates.
        sync.registerServerSyncedAction(CYCLE, buf -> cycle.run());
        return new ButtonWidget<>().onMousePressed(button -> {
            if (button != 0) return false;
            sync.callSyncedAction(CYCLE);
            return true;
        })
            .overlay(new DynamicDrawable(() -> icons[iconIndex(state.getIntValue(), icons.length)]))
            .tooltipAutoUpdate(true)
            .tooltipBuilder(
                t -> t.addLine(IKey.lang(TITLE))
                    .addLine(
                        IKey.dynamic(
                            () -> GTUtility.getColoredSecondaryTooltip(
                                localizedLabel.apply(iconIndex(state.getIntValue(), icons.length))))));
    }

    /** Keep the legacy TecTech window and its other controls intact. */
    public static void addLegacy(ModularWindow.Builder builder, String key, int count, IntSupplier mode, Runnable cycle,
        IntFunction<String> label) {
        IDrawable[] icons = new IDrawable[count];
        for (int i = 0; i < count; i++) {
            icons[i] = com.gtnewhorizons.modularui.api.drawable.UITexture.fullImage(DOMAIN, iconPath(key, i));
        }
        int[] clientMode = { 0 };
        builder.widget(
            new com.gtnewhorizons.modularui.common.widget.ButtonWidget()
                .setOnClick((click, widget) -> { if (!widget.isClient() && click.mouseButton == 0) cycle.run(); })
                .setBackground(
                    () -> new IDrawable[] { TecTechUITextures.BUTTON_STANDARD_16x16,
                        icons[iconIndex(clientMode[0], icons.length)] })
                .dynamicTooltip(
                    () -> Arrays
                        .asList(StatCollector.translateToLocal(TITLE), modeLabel(label, clientMode[0], icons.length)))
                .setUpdateTooltipEveryTick(true)
                .setPos(174, 56)
                .setSize(16, 16));
        builder.widget(new FakeSyncWidget.IntegerSyncer(mode::getAsInt, value -> clientMode[0] = value));
    }

    private static String iconPath(String key, int index) {
        return "gui/modes/" + key + "_" + index;
    }

    private static int iconIndex(int value, int count) {
        return value >= 0 && value < count ? value : 0;
    }

    private static String modeLabel(IntFunction<String> label, int value, int count) {
        return GTUtility
            .getColoredSecondaryTooltip(StatCollector.translateToLocal(label.apply(iconIndex(value, count))));
    }
}
