package com.newmaa.othtech.common.machine.gui;

import static com.newmaa.othtech.common.machine.single.OTESmallHyperologyReactor.LANG;

import java.util.function.Supplier;

import net.minecraftforge.fluids.IFluidTank;

import com.cleanroommc.modularui.api.drawable.IDrawable;
import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.drawable.UITexture;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.value.sync.BooleanSyncValue;
import com.cleanroommc.modularui.value.sync.FluidSlotSyncHandler;
import com.cleanroommc.modularui.value.sync.IntSyncValue;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.widget.ParentWidget;
import com.cleanroommc.modularui.widget.Widget;
import com.cleanroommc.modularui.widgets.ButtonWidget;
import com.cleanroommc.modularui.widgets.ProgressWidget;
import com.cleanroommc.modularui.widgets.TextWidget;
import com.cleanroommc.modularui.widgets.layout.Flow;
import com.cleanroommc.modularui.widgets.slot.FluidSlot;
import com.cleanroommc.modularui.widgets.slot.ItemSlot;
import com.newmaa.othtech.common.machine.single.OTESmallHyperologyReactor;

import gregtech.api.modularui2.GTGuiTextures;
import gregtech.api.recipe.BasicUIProperties;
import gregtech.common.gui.modularui.singleblock.base.MTEBasicMachineBaseGui;
import gregtech.common.gui.modularui.util.MachineModularSlot;

public final class HyperologyReactorGui extends MTEBasicMachineBaseGui<OTESmallHyperologyReactor> {

    public HyperologyReactorGui(OTESmallHyperologyReactor machine, BasicUIProperties properties) {
        super(machine, properties);
    }

    @Override
    protected int getBasePanelWidth() {
        return 216;
    }

    @Override
    protected int getBasePanelHeight() {
        // Keep the status line above both rows of GT's error / charging controls.
        return 228;
    }

    @Override
    protected boolean doesAddSpecialSlot() {
        return false;
    }

    @Override
    protected Flow createBottomLeftCornerFlow(ModularPanel panel, PanelSyncManager sync) {
        return super.createBottomLeftCornerFlow(panel, sync).child(fluidSlot(machine.secondInput(), 1, false));
    }

    @Override
    protected Flow createBottomRightCornerFlow(ModularPanel panel, PanelSyncManager sync) {
        return super.createBottomRightCornerFlow(panel, sync).child(fluidSlot(machine.secondOutput(), 1, true));
    }

    @Override
    protected FluidSlot createFluidInputSlot() {
        return fluidSlot(machine.getFluidTank(), 0, false);
    }

    private FluidSlot fluidSlot(IFluidTank tank, int index, boolean output) {
        FluidSlotSyncHandler handler = new FluidSlotSyncHandler(tank) {

            @Override
            protected void onValueChanged() {
                super.onValueChanged();
                if (!getSyncManager().isClient()) {
                    machine.markDirty();
                    baseMetaTileEntity.markInventoryBeenModified();
                }
            }
        };
        if (output) handler.canFillSlot(false);
        else handler.filter(machine::isFluidInputAllowed);
        return new FluidSlot().backgroundOverlay(slotOverlayFunction.apply(index, true, output, false))
            .syncHandler(handler);
    }

    @Override
    protected Widget<?> makeLogoWidget() {
        return OTHGuiBranding.logo();
    }

    private ItemSlot input(int index, int x, int y) {
        ItemSlot slot = new ItemSlot()
            .slot(
                new MachineModularSlot(machine.inventoryHandler, machine.getInputSlot() + index, baseMetaTileEntity)
                    .slotGroup(index < 2 ? "hyperology_fuel" : "item_inv"))
            .pos(x, y);
        if (index < 2) {
            slot.backgroundOverlay(GTGuiTextures.OVERLAY_BUTTON_LOCKED)
                .tooltip(
                    t -> t.addLine(IKey.lang(index == 0 ? "ote.hyperology.slot.sulfur" : "ote.hyperology.slot.boron")));
        }
        return slot;
    }

    private static Widget<?> fieldIcon(IntSyncValue remaining) {
        UITexture icon = UITexture.fullImage("123technology", HyperologyFieldIcon.TEXTURE);
        return new IDrawable.DrawableWidget((context, x, y, width, height, theme) -> {
            float v = HyperologyFieldIcon.frameStart(remaining.getIntValue() > 0);
            icon.drawSubArea(x, y, width, height, 0, v, 1, v + HyperologyFieldIcon.FRAME_HEIGHT, theme);
        }).size(HyperologyFieldIcon.SIZE)
            .pos(98, 3);
    }

    private static Widget<?> fuelSwitch(BooleanSyncValue enabled) {
        return new ButtonWidget<>().pos(136, 32)
            .size(54, 17)
            .overlay(
                IKey.lang(() -> enabled.getBoolValue() ? "ote.hyperology.external.on" : "ote.hyperology.external.off"))
            .tooltip(
                t -> t.addLine(IKey.lang("ote.hyperology.external.title"))
                    .addLine(IKey.lang("ote.hyperology.external.help")))
            .onMousePressed(button -> {
                if (button != 0) return false;
                enabled.setBoolValue(!enabled.getBoolValue());
                return true;
            });
    }

    private static TextWidget<?> line(int y, Supplier<String> text) {
        return IKey.dynamic(text)
            .asWidget()
            .size(194, 10)
            .pos(4, y);
    }

    @Override
    protected ParentWidget<?> createContentSection(ModularPanel panel, PanelSyncManager sync) {
        // MUI2 visits lower priorities first when shift-clicking stacks into the machine.
        sync.registerSlotGroup("hyperology_fuel", 1, Integer.MIN_VALUE);
        BooleanSyncValue fuel = new BooleanSyncValue(
            machine::isExternalFuelInputEnabled,
            machine::setExternalFuelInputEnabled).allowC2S();
        sync.syncValue("externalFuel", fuel);
        IntSyncValue field = new IntSyncValue(machine::field);
        IntSyncValue remaining = new IntSyncValue(machine::fieldTicks);
        IntSyncValue duration = new IntSyncValue(machine::fieldDuration);
        sync.syncValue("field", field);
        sync.syncValue("remaining", remaining);
        sync.syncValue("duration", duration);
        return getEmptyContent().child(
            OTHGuiBranding.glyphColumn(7)
                .pos(1, 4))
            .child(
                new IDrawable.DrawableWidget(UITexture.fullImage("123technology", "gui/hyperology/panel")).size(184, 50)
                    .pos(12, 4))
            .child(fieldIcon(remaining))
            .child(input(0, 32, 7))
            .child(input(1, 32, 29))
            .child(input(2, 59, 29))
            .child(input(3, 79, 29))
            .child(createProgressBar(panel, sync).pos(104, 36))
            .child(
                createItemOutputSlots(panel, sync).height(38)
                    .pos(144, 0))
            .child(fuelSwitch(fuel))
            .child(line(55, () -> LANG.format("field", field.getIntValue())))
            .child(line(68, () -> LANG.text(remaining.getIntValue() > 0 ? "status.RUNNING" : "status.IDLE")))
            .child(line(81, () -> LANG.format("remaining", remaining.getIntValue() / 20.0)).width(140))
            .child(
                new ProgressWidget()
                    .progress(() -> (double) remaining.getIntValue() / Math.max(1, duration.getIntValue()))
                    .texture(UITexture.fullImage("123technology", "gui/hyperology/buffer"), 48)
                    .size(48, 6)
                    .pos(148, 83));
    }
}
