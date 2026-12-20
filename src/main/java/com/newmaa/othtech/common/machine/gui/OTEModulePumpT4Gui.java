package com.newmaa.othtech.common.machine.gui;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatFluid;
import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatNumber;
import static com.newmaa.othtech.common.machine.OTETileEntityModulePumpT4.MAX_BATCH_SIZE;
import static com.newmaa.othtech.common.machine.OTETileEntityModulePumpT4.MIN_BATCH_SIZE;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import net.minecraft.network.PacketBuffer;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.fluids.FluidStack;

import org.apache.commons.lang3.tuple.Pair;

import com.cleanroommc.modularui.api.drawable.IDrawable;
import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.api.widget.IWidget;
import com.cleanroommc.modularui.drawable.DrawableStack;
import com.cleanroommc.modularui.drawable.DynamicDrawable;
import com.cleanroommc.modularui.drawable.GuiTextures;
import com.cleanroommc.modularui.drawable.ItemDrawable;
import com.cleanroommc.modularui.drawable.Rectangle;
import com.cleanroommc.modularui.network.NetworkUtils;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.utils.Alignment;
import com.cleanroommc.modularui.utils.Color;
import com.cleanroommc.modularui.value.sync.GenericListSyncHandler;
import com.cleanroommc.modularui.value.sync.IntSyncValue;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.value.sync.SyncHandler;
import com.cleanroommc.modularui.widgets.ButtonWidget;
import com.cleanroommc.modularui.widgets.ListWidget;
import com.cleanroommc.modularui.widgets.SliderWidget;
import com.cleanroommc.modularui.widgets.layout.Flow;
import com.cleanroommc.modularui.widgets.layout.Grid;
import com.cleanroommc.modularui.widgets.textfield.TextFieldWidget;
import com.newmaa.othtech.common.machine.OTETileEntityModulePumpT4;

import gregtech.api.modularui2.GTGuiTextures;
import gregtech.api.util.ColorUtils;
import gregtech.api.util.GTUtility;
import gregtech.common.gui.modularui.multiblock.base.TileEntityModuleBaseGui;
import gtnhintergalactic.recipe.SpacePumpingRecipes;

/** GT5U's Space Pump quick picker layout, adapted to the T4 processing and voiding rules. */
public class OTEModulePumpT4Gui extends TileEntityModuleBaseGui<OTETileEntityModulePumpT4> {

    private static final String PICKER = "spacePumpUtility";
    private final List<Pair<Integer, Integer>> queue = new ArrayList<>();

    public OTEModulePumpT4Gui(OTETileEntityModulePumpT4 multiblock) {
        super(multiblock);
    }

    @Override
    protected void initPanelMap(ModularPanel parent, PanelSyncManager syncManager) {
        var selectionAction = new ApplySelection();
        syncManager.syncValue("applyFluidSelection", selectionAction);
        panelMap.put(
            PICKER,
            syncManager.syncedPanel(
                PICKER,
                true,
                (panelSync, handler) -> createPicker(
                    parent,
                    syncManager.findSyncHandler("batch", IntSyncValue.class),
                    selectionAction,
                    handler::closePanel)));
    }

    @Override
    protected Flow createLeftPanelGapRow(ModularPanel parent, PanelSyncManager syncManager) {
        return Flow.row()
            .coverChildrenWidth()
            .fullHeight()
            .child(
                new ButtonWidget<>().overlay(
                    GTGuiTextures.TT_OVERLAY_BUTTON_TARGET_ASTEROID.asIcon()
                        .size(16))
                    .addTooltipLine(IKey.lang("tt.spacepump.utilitypanelButtonTooltip"))
                    .onMousePressed(button -> {
                        panelMap.get(PICKER)
                            .togglePanel();
                        return true;
                    }))
            .child(createVoidExcessButton(syncManager));
    }

    @Override
    protected ListWidget<IWidget, ?> createTerminalTextWidget(PanelSyncManager syncManager, ModularPanel parent) {
        ListWidget<IWidget, ?> terminal = super.createTerminalTextWidget(syncManager, parent);
        var fluidBatch = new GenericListSyncHandler<Pair<FluidStack, Long>>(
            multiblock::getFluidBatchDisplay,
            null,
            buffer -> Pair.of(NetworkUtils.readFluidStack(buffer), buffer.readLong()),
            (buffer, row) -> {
                NetworkUtils.writeFluidStack(buffer, row.getLeft());
                buffer.writeLong(row.getRight());
            },
            (first, second) -> first.getLeft()
                .isFluidEqual(second.getLeft())
                && first.getRight()
                    .equals(second.getRight()),
            null);
        syncManager.syncValue("pumpLongFluidBatch", fluidBatch);
        IntSyncValue duration = syncManager.findSyncHandler("maxProgressTime", IntSyncValue.class);
        for (int i = 0; i < multiblock.getRecipeSlotCount(); i++) {
            int index = i;
            terminal.child(createFluidOutputRow(() -> {
                var rows = fluidBatch.getValue();
                return index < rows.size() ? rows.get(index) : null;
            }, duration));
        }
        terminal.child(
            IKey.lang("gt.blockmachines.multimachine.ig.elevator.gui.config")
                .asWidget()
                .color(Color.WHITE.main)
                .fullWidth());
        for (int i = 0; i < multiblock.getRecipeSlotCount(); i++) {
            int index = i;
            terminal.child(IKey.dynamic(() -> {
                String name = multiblock.getConfiguredFluidName(index);
                return name == null ? "" : " - " + name;
            })
                .asWidget()
                .color(Color.WHITE.main)
                .fullWidth()
                .setEnabledIf(widget -> multiblock.getConfiguredFluidName(index) != null));
        }
        return terminal;
    }

    private static IWidget createFluidOutputRow(Supplier<Pair<FluidStack, Long>> output, IntSyncValue duration) {
        var icon = new IDrawable.DrawableWidget(new DynamicDrawable(() -> {
            var row = output.get();
            return row == null ? IDrawable.EMPTY : fluidIcon(row.getLeft());
        })).size(14)
            .marginRight(2);
        return Flow.row()
            .fullWidth()
            .height(16)
            .setEnabledIf(widget -> output.get() != null)
            .child(icon)
            .child(
                Flow.column()
                    .coverChildren()
                    .crossAxisAlignment(Alignment.CrossAxis.START)
                    .child(IKey.dynamic(() -> {
                        var row = output.get();
                        return row == null ? ""
                            : EnumChatFormatting.AQUA + row.getLeft()
                                .getLocalizedName();
                    })
                        .asWidget()
                        .height(9)
                        .scale(0.75f))
                    .child(IKey.dynamic(() -> {
                        var row = output.get();
                        if (row == null) return "";
                        long amount = row.getRight();
                        return EnumChatFormatting.GOLD + GTUtility.formatShortenedLong(amount)
                            + " L"
                            + (duration.getValue() > 0 ? GTUtility.appendRate(true, amount, true, duration.getValue())
                                : "");
                    })
                        .asWidget()
                        .height(7)
                        .scale(0.65f)))
            .tooltipDynamic(tooltip -> {
                tooltip.clearText();
                var row = output.get();
                if (row == null) return;
                tooltip.addLine(
                    IKey.lang(
                        "GT5U.gui.text.fluid_amount_display",
                        row.getLeft()
                            .getLocalizedName(),
                        formatNumber(row.getRight())));
            });
    }

    private ModularPanel createPicker(ModularPanel parent, IntSyncValue batch, ApplySelection action, Runnable close) {
        List<IWidget> slots = new ArrayList<>();
        for (int i = 0; i < multiblock.getRecipeSlotCount(); i++) {
            int index = i;
            slots.add(new ButtonWidget<>().overlay(new DynamicDrawable(() -> {
                FluidStack fluid = queuedFluid(index);
                return fluid == null ? IDrawable.EMPTY : fluidIcon(fluid);
            }))
                .tooltipDynamic(tooltip -> {
                    tooltip.clearText();
                    tooltip.addLine(IKey.lang("tt.spacepump.utilityremove"));
                    FluidStack fluid = queuedFluid(index);
                    if (fluid != null)
                        tooltip.addLine(IKey.lang("tt.spacepump.utilityselected", fluid.getLocalizedName()));
                })
                .onMousePressed(button -> {
                    if (index >= queue.size()) return false;
                    queue.remove(index);
                    return true;
                }));
        }
        return new ModularPanel("pumpT4FluidList").coverChildren()
            .relative(parent)
            .topRel(0)
            .leftRel(0)
            .padding(5)
            .child(
                Flow.column()
                    .coverChildren()
                    .crossAxisAlignment(Alignment.CrossAxis.START)
                    .childPadding(4)
                    .child(createFluidGrid())
                    .child(
                        Flow.row()
                            .fullWidth()
                            .coverChildrenHeight()
                            .marginTop(16)
                            .mainAxisAlignment(Alignment.MainAxis.SPACE_BETWEEN)
                            .child(
                                new SliderWidget().value(batch)
                                    .widthRel(0.75f)
                                    .bounds(MIN_BATCH_SIZE, MAX_BATCH_SIZE)
                                    .background(GuiTextures.MC_BUTTON)
                                    .addTooltipLine(IKey.lang("tt.spacepump.batchslider")))
                            .child(
                                new TextFieldWidget().value(batch)
                                    .numbersInt(MIN_BATCH_SIZE, MAX_BATCH_SIZE)
                                    .setTextAlignment(Alignment.Center)))
                    .child(
                        IKey.lang("tt.spacepump.pendingqueue")
                            .asWidget())
                    .child(
                        Flow.row()
                            .fullWidth()
                            .coverChildrenHeight()
                            .mainAxisAlignment(Alignment.MainAxis.SPACE_BETWEEN)
                            .child(
                                new Grid().coverChildren()
                                    .minElementMargin(1, 1)
                                    .row(slots))
                            .child(
                                new ButtonWidget<>().overlay(GTGuiTextures.OVERLAY_BUTTON_CHECKMARK)
                                    .addTooltipLine(IKey.lang("tt.spacepump.utilityapply"))
                                    .onMousePressed(button -> {
                                        action.send(queue);
                                        queue.clear();
                                        close.run();
                                        return true;
                                    }))));
    }

    private Grid createFluidGrid() {
        var recipes = SpacePumpingRecipes.RECIPES.entrySet()
            .stream()
            .filter(entry -> entry.getValue() != null && entry.getValue().amount > 0)
            .sorted(Map.Entry.comparingByKey(Comparator.naturalOrder()))
            .collect(Collectors.toList());
        var grid = new Grid().coverChildren()
            .minElementMargin(1, 2);
        List<IWidget> row = new ArrayList<>();
        int planet = -1;
        int gas = 0;
        for (var entry : recipes) {
            var key = entry.getKey();
            if (planet != key.getLeft()) {
                if (!row.isEmpty()) grid.row(row);
                row = new ArrayList<>();
                planet = key.getLeft();
                gas = 1;
                row.add(
                    IKey.lang("tt.spacepump.planettier", planet)
                        .asWidget());
            }
            for (; gas < key.getRight(); gas++) {
                row.add(new ButtonWidget<>());
            }
            gas = key.getRight() + 1;
            row.add(createFluidButton(key, entry.getValue()));
        }
        if (!row.isEmpty()) grid.row(row);
        return grid;
    }

    private ButtonWidget<?> createFluidButton(Pair<Integer, Integer> key, FluidStack fluid) {
        IDrawable icon = fluidIcon(fluid);
        return new ButtonWidget<>()
            .overlay(
                new DynamicDrawable(
                    () -> queue.contains(key)
                        ? new DrawableStack(
                            new Rectangle().color(ColorUtils.SPACE_ELEVATOR_SELECTOR_WHITELIST.getColor())
                                .hollow(2f)
                                .asIcon()
                                .size(16),
                            icon)
                        : icon))
            .addTooltipLine(IKey.str(fluid.getLocalizedName()))
            .addTooltipLine(IKey.lang("tt.spacepump.rate", formatFluid(fluid.amount)))
            .addTooltipLine(
                IKey.lang(
                    "tt.spacepump.ratemax",
                    formatFluid((long) fluid.amount * multiblock.getMaxParallelsAtFullBuffer())))
            .onMousePressed(button -> {
                if (queue.size() >= multiblock.getRecipeSlotCount()) queue.remove(0);
                queue.add(key);
                return true;
            });
    }

    private FluidStack queuedFluid(int index) {
        return index < queue.size() ? SpacePumpingRecipes.RECIPES.get(queue.get(index)) : null;
    }

    private static IDrawable fluidIcon(FluidStack fluid) {
        return new ItemDrawable(GTUtility.getFluidDisplayStack(fluid.getFluid())).asIcon()
            .size(14);
    }

    private final class ApplySelection extends SyncHandler<ApplySelection> {

        private ApplySelection() {
            allowC2S();
        }

        private void send(List<Pair<Integer, Integer>> selection) {
            syncToServer(0, buffer -> {
                buffer.writeByte(selection.size());
                for (var key : selection) {
                    buffer.writeInt(key.getLeft());
                    buffer.writeInt(key.getRight());
                }
            });
        }

        @Override
        public void readOnClient(int id, PacketBuffer buffer) {}

        @Override
        public void readOnServer(int id, PacketBuffer buffer) {
            if (id != 0 || !buffer.isReadable()) return;
            int size = buffer.readUnsignedByte();
            if (size > multiblock.getRecipeSlotCount() || buffer.readableBytes() != size * 2 * Integer.BYTES) return;
            List<Pair<Integer, Integer>> selection = new ArrayList<>(size);
            for (int i = 0; i < size; i++) {
                selection.add(Pair.of(buffer.readInt(), buffer.readInt()));
            }
            multiblock.applyFluidSelection(selection);
        }
    }
}
