package com.newmaa.othtech.common.machine.gui;

import static com.newmaa.othtech.common.machine.mint.MintMath.GT_GOLD;
import static com.newmaa.othtech.common.machine.mint.MintMath.MAX_PARALLEL;
import static com.newmaa.othtech.utils.OTHLocalization.format;
import static com.newmaa.othtech.utils.OTHLocalization.text;
import static gregtech.api.modularui2.GTGuiTextures.BUTTON_STANDARD;
import static gregtech.api.modularui2.GTGuiTextures.BUTTON_STANDARD_PRESSED;
import static gregtech.api.modularui2.GTGuiTextures.OVERLAY_BUTTON_CROSS;
import static gregtech.api.modularui2.GTGuiTextures.PICTURE_INFO;

import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import com.cleanroommc.modularui.api.IPanelHandler;
import com.cleanroommc.modularui.api.drawable.IDrawable;
import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.drawable.DynamicDrawable;
import com.cleanroommc.modularui.drawable.ItemDrawable;
import com.cleanroommc.modularui.drawable.Rectangle;
import com.cleanroommc.modularui.drawable.UITexture;
import com.cleanroommc.modularui.drawable.text.TextRenderer;
import com.cleanroommc.modularui.factory.PosGuiData;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.utils.Alignment;
import com.cleanroommc.modularui.value.sync.BooleanSyncValue;
import com.cleanroommc.modularui.value.sync.IntSyncValue;
import com.cleanroommc.modularui.value.sync.LongSyncValue;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.widget.ParentWidget;
import com.cleanroommc.modularui.widgets.ButtonWidget;
import com.cleanroommc.modularui.widgets.slot.ItemSlot;
import com.cleanroommc.modularui.widgets.slot.ModularSlot;
import com.newmaa.othtech.common.machine.OTECounterfeitMint;
import com.newmaa.othtech.common.machine.mint.MintItems;
import com.newmaa.othtech.common.machine.mint.MintMath;

import gregtech.api.modularui2.common.CommonButtons;
import gregtech.common.modularui2.factory.GTBaseGuiBuilder;

/** The vault shares the GT container so each physical die can be moved directly from the player's inventory. */
public final class OTECounterfeitMintGui extends OTHMultiMachineGui<OTECounterfeitMint> {

    private static final String UI = "ote.mint.ui.";
    private static final String ACTION = "mintSelect";
    private static final int MODE_BUTTON = GT_GOLD + 1;
    private static final String DIES = "mintDies";
    private static final UITexture TERMINAL = UITexture.fullImage("123technology", "gui/mint/vault");
    private static final int WIDTH = 198, HEIGHT = 235;
    private static final int WHITE = 0xFFFFF3D8, GRAY = 0xFFC9C2AE, AMBER = 0xFFFFCE72;
    private static final int MINT = 0xFF82E1BD, RED = 0xFFFF967C, INK = 0xFF212635;
    private final IntSyncValue mode;
    private final IntSyncValue manual;
    private final IntSyncValue active;
    private final IntSyncValue circuit;
    private final IntSyncValue value;
    private final IntSyncValue parallel;
    private final IntSyncValue status;
    private final BooleanSyncValue busy;
    private final IntSyncValue progress;
    private final IntSyncValue duration;
    private final LongSyncValue power;
    private BooleanSyncValue formed;
    private BooleanSyncValue enabled;
    private boolean details;

    // ===================== Controller state and requests =====================

    public OTECounterfeitMintGui(OTECounterfeitMint machine) {
        super(machine);
        mode = new IntSyncValue(machine::getMachineMode);
        manual = new IntSyncValue(machine::selectedDie);
        active = new IntSyncValue(machine::activeDie);
        circuit = new IntSyncValue(machine::circuitDie);
        value = new IntSyncValue(machine::mintValue);
        parallel = new IntSyncValue(machine::mintParallel);
        status = new IntSyncValue(machine::mintStatus);
        busy = new BooleanSyncValue(machine::mintBusy);
        progress = new IntSyncValue(machine::mintProgress);
        duration = new IntSyncValue(machine::mintDuration);
        power = new LongSyncValue(machine::mintEUt);
    }

    @Override
    protected void registerSyncValues(PanelSyncManager sync) {
        super.registerSyncValues(sync);
        sync.syncValue("mintMode", mode);
        sync.syncValue("mintManual", manual);
        sync.syncValue("mintActive", active);
        sync.syncValue("mintCircuit", circuit);
        sync.syncValue("mintValue", value);
        sync.syncValue("mintParallel", parallel);
        sync.syncValue("mintStatus", status);
        sync.syncValue("mintBusy", busy);
        sync.syncValue("mintProgress", progress);
        sync.syncValue("mintDuration", duration);
        sync.syncValue("mintPower", power);
        formed = sync.findSyncHandler("machine", BooleanSyncValue.class);
        enabled = sync.findSyncHandler("powerSwitch", BooleanSyncValue.class);
        sync.registerServerSyncedAction(ACTION, buf -> {
            if (sync.isClient() || buf.readableBytes() != 3) return;
            EntityPlayer player = sync.getPlayer();
            if (player == null || player.openContainer != sync.getContainer()
                || baseMetaTileEntity == null
                || baseMetaTileEntity.getMetaTileEntity() != multiblock
                || !baseMetaTileEntity.isUseableByPlayer(player)
                || multiblock.mintBusy()) return;
            int button = buf.readUnsignedByte();
            // Ignore a delayed click if another operator has already changed the settings.
            int previousMode = buf.readUnsignedByte();
            int previousDie = buf.readUnsignedByte();
            if (previousMode != multiblock.getMachineMode() || previousDie != multiblock.selectedDie()) return;
            if (button >= 1 && button <= GT_GOLD) multiblock.selectDie(button);
            else if (button == MODE_BUTTON || button == MODE_BUTTON + 1) {
                multiblock.setMachineMode(button - MODE_BUTTON);
            }
        });
    }

    // ===================== Vault console =====================

    @Override
    public ModularPanel build(PosGuiData data, PanelSyncManager sync, UISettings settings) {
        setMachineModeIcons();
        registerSyncValues(sync);
        ModularPanel panel = new GTBaseGuiBuilder(multiblock, data, sync, settings).setWidth(WIDTH)
            .setHeight(HEIGHT)
            .doesAddTitle(false)
            .doesAddGregTechLogo(false)
            .doesBindPlayerInventory(false)
            .build()
            .background(TERMINAL)
            .disableHoverThemeBackground(true);
        initPanelMap(panel, sync);

        // Only the terminal changes pages. Keep the GT inventory, controller and power switch live below it.
        IPanelHandler dies = sync.syncedPanel(DIES, true, (manager, handler) -> diePanel(panel, sync, handler));
        panel.child(
            new ParentWidget<>().size(190, 76)
                .pos(4, 152)
                .child(createInventoryRow(panel, sync)));
        panel.child(readout().setEnabledIf(w -> !details && !dies.isPanelOpen()));
        panel.child(
            createTerminalParentWidget(panel, sync).pos(4, 4)
                .setEnabledIf(w -> details && !dies.isPanelOpen()));
        controls(panel, sync, dies);
        return panel;
    }

    private ParentWidget<?> readout() {
        ParentWidget<?> display = new ParentWidget<>().pos(4, 4)
            .size(190, 94);
        row(display, 13, () -> text("ote.tn.mint"), this::statusLine, WHITE, this::statusColor, 115);
        row(display, 28, "target", this::target, AMBER);
        row(display, 40, "source", this::source, WHITE);
        row(
            display,
            52,
            () -> text(UI + (active.getIntValue() == GT_GOLD ? "batch" : "value")),
            this::denomination,
            GRAY,
            () -> WHITE,
            57);
        row(display, 64, "parallel", () -> parallel.getIntValue() + " / " + MAX_PARALLEL, WHITE);
        row(display, 76, "progress", this::progressLine, WHITE);
        display.child(
            solid(0xFF77603C).asWidget()
                .pos(1, 77)
                .size(188, 1));
        row(
            display,
            89,
            () -> text(UI + "power"),
            () -> power.getLongValue() + " EU/t",
            GRAY,
            () -> power.getLongValue() == 0 ? GRAY : AMBER,
            54);
        return display;
    }

    private static void row(ParentWidget<?> parent, int y, String label, Supplier<String> value, int color) {
        row(parent, y, () -> text(UI + label), value, GRAY, () -> color, 54);
    }

    private static void row(ParentWidget<?> parent, int y, Supplier<String> name, Supplier<String> value, int leftColor,
        IntSupplier rightColor, int split) {
        parent.child(
            new ParentWidget<>().pos(6, y - 9)
                .size(178, 10)
                .child(
                    label(name, () -> leftColor, Alignment.CenterLeft).asWidget()
                        .pos(0, 0)
                        .size(split, 10))
                .child(
                    label(value, rightColor, Alignment.CenterRight).asWidget()
                        .pos(split + 7, 0)
                        .size(171 - split, 10))
                .tooltipDynamic(t -> t.addLine(IKey.str(name.get() + "  " + value.get()))));
    }

    private void controls(ModularPanel panel, PanelSyncManager sync, IPanelHandler dies) {
        for (int i = 0; i < 2; i++) {
            int index = i;
            panel.child(
                button(sync, MODE_BUTTON + index, () -> mode.getIntValue() == index, () -> text(UI + "mode." + index))
                    .pos(8 + index * 65, 103)
                    .size(61, 18)
                    .tooltipDynamic(t -> {
                        t.addLine(IKey.lang(UI + "hint." + index));
                        if (busy.getBoolValue()) t.addLine(IKey.lang(UI + "locked"));
                    }));
        }
        panel.childIf(
            multiblock.supportsPowerPanel(),
            () -> createPowerPanelButton(sync, panel).marginLeft(0)
                .pos(142, 103)
                .size(18));
        panel.child(
            new ButtonWidget<>().pos(172, 103)
                .size(18)
                .overlay(PICTURE_INFO)
                .background(pressed(() -> details))
                .onMousePressed(mouse -> {
                    if (mouse != 0) return false;
                    if (dies.isPanelOpen()) dies.closePanel();
                    details = !details;
                    return true;
                })
                .tooltipDynamic(t -> t.addLine(IKey.lang(UI + (details ? "back" : "details")))));

        panel.child(
            new DynamicDrawable(new CoinPreview()).asWidget()
                .pos(9, 128)
                .size(16)
                .tooltipDynamic(
                    t -> t.addLine(IKey.str(target()))
                        .addLine(IKey.str(ingredients()))
                        .addLine(IKey.str(yieldLine()))));
        panel.child(
            key(dies::isPanelOpen, () -> text(UI + "vault")).pos(28, 127)
                .size(56, 18)
                .onMousePressed(mouse -> {
                    if (mouse != 0) return false;
                    details = false;
                    if (dies.isPanelOpen()) dies.closePanel();
                    else dies.openPanel();
                    return true;
                })
                .tooltipDynamic(t -> {
                    t.addLine(IKey.lang(UI + (busy.getBoolValue() ? "locked" : "select")));
                    t.addLine(IKey.lang(UI + "priority"));
                }));
        panel.child(
            createLeftPanelGapRow(panel, sync).pos(88, 127)
                .size(72, 18));
        panel.childIf(
            multiblock.canBeMuffled(),
            () -> CommonButtons.createMuffleButton("mufflerSyncer")
                .pos(172, 127)
                .size(18));
    }

    // ===================== Physical die inventory =====================

    private ModularPanel diePanel(ModularPanel panel, PanelSyncManager sync, IPanelHandler handler) {
        // Use a synced subpanel so a closed drawer leaves no hidden container slots under the report.
        ModularPanel drawer = new ModularPanel(DIES) {

            @Override
            public boolean isDraggable() {
                return false;
            }
        }.relative(panel)
            .left(4)
            .top(4)
            .size(190, 94)
            .background(IDrawable.EMPTY)
            .disableHoverThemeBackground(true);
        drawer.child(
            label(() -> text(UI + "vault"), () -> AMBER, Alignment.CenterLeft).asWidget()
                .pos(6, 4)
                .size(53, 10));
        drawer.child(
            label(() -> text(UI + (busy.getBoolValue() ? "lock" : "select")), () -> GRAY, Alignment.CenterRight)
                .asWidget()
                .pos(60, 4)
                .size(104, 10));
        drawer.child(
            new ButtonWidget<>().pos(168, 2)
                .size(16)
                .background(IDrawable.EMPTY)
                .overlay(OVERLAY_BUTTON_CROSS)
                .onMousePressed(mouse -> {
                    if (mouse != 0) return false;
                    handler.closePanel();
                    return true;
                })
                .tooltip(t -> t.addLine(IKey.lang(UI + "back"))));
        for (int id = 1; id <= GT_GOLD; id++) {
            int x = 9 + (id - 1) % 8 * 22 + (id > 8 ? 11 : 0);
            int y = id > 8 ? 56 : 21;
            int index = id;
            drawer.child(
                solid(AMBER).hollow()
                    .asWidget()
                    .pos(x - 1, y - 1)
                    .size(20)
                    .setEnabledIf(w -> active.getIntValue() == index));
            drawer.child(dieSlot(sync, handler, id).pos(x, y));
            drawer.child(dieButton(sync, id).pos(x, y + 20));
        }
        return drawer;
    }

    private ItemSlot dieSlot(PanelSyncManager sync, IPanelHandler handler, int id) {
        ModularSlot slot = new ModularSlot(multiblock.getDieInventory(), id - 1) {

            private boolean locked() {
                // Cached slots can still be considered for shift-clicks while the drawer is closed.
                return !handler.isPanelOpen() || (sync.isClient() ? busy.getBoolValue() : multiblock.mintBusy());
            }

            @Override
            public boolean isItemValid(ItemStack stack) {
                return !locked() && MintItems.dieId(stack) == id && super.isItemValid(stack);
            }

            @Override
            public boolean canTakeStack(EntityPlayer player) {
                return !locked() && super.canTakeStack(player);
            }

            @Override
            public int getSlotStackLimit() {
                return 1;
            }
        };
        return new ItemSlot().size(18)
            .slot(slot.singletonSlotGroup())
            .tooltipBuilder(t -> t.addLine(IKey.dynamic(() -> format(UI + "slot", id, coin(id)))));
    }

    private ButtonWidget<?> dieButton(PanelSyncManager sync, int id) {
        String number = id < 10 ? "0" + id : Integer.toString(id);
        return button(sync, id, () -> manual.getIntValue() == id, () -> number).size(18, 12)
            .tooltipBuilder(
                t -> t.addLine(IKey.dynamic(() -> format(UI + "choose", coin(id))))
                    .addLine(IKey.lang(UI + (id == GT_GOLD ? "goldHint" : "priority"))));
    }

    private ButtonWidget<?> button(PanelSyncManager sync, int id, BooleanSupplier selected, Supplier<String> caption) {
        return key(selected, caption).onMousePressed(mouse -> {
            if (mouse != 0 || busy.getBoolValue()) return false;
            sync.callSyncedAction(ACTION, buf -> {
                buf.writeByte(id);
                buf.writeByte(mode.getIntValue());
                buf.writeByte(manual.getIntValue());
            });
            return true;
        });
    }

    private static ButtonWidget<?> key(BooleanSupplier selected, Supplier<String> caption) {
        return new ButtonWidget<>().background(pressed(selected))
            .overlay(label(caption, () -> INK, Alignment.Center));
    }

    private static IDrawable pressed(BooleanSupplier selected) {
        IDrawable border = solid(AMBER).hollow();
        return (context, x, y, width, height, theme) -> {
            boolean down = selected.getAsBoolean();
            (down ? BUTTON_STANDARD_PRESSED : BUTTON_STANDARD).draw(context, x, y, width, height, theme);
            if (down) border.draw(context, x - 1, y - 1, width + 2, height + 2, theme);
        };
    }

    // ===================== Localized readouts =====================

    private static String coin(int id) {
        return text("ote.mint.coin." + id);
    }

    private boolean validTarget() {
        int id = active.getIntValue();
        return id >= 1 && id <= GT_GOLD;
    }

    private String statusLine() {
        if (!formed.getBoolValue()) return text(UI + "incomplete");
        if (!enabled.getBoolValue() && !busy.getBoolValue()) return text(UI + "off");
        return text(UI + "status." + status.getIntValue());
    }

    private int statusColor() {
        if (!formed.getBoolValue() || status.getIntValue() > 1) return RED;
        if (!enabled.getBoolValue() && !busy.getBoolValue()) return RED;
        return busy.getBoolValue() ? MINT : AMBER;
    }

    private String target() {
        return validTarget() ? coin(active.getIntValue()) : text(UI + "noTarget");
    }

    private String source() {
        int id = circuit.getIntValue();
        if (id < 0) return text(UI + "invalid");
        if (id > 0) return format(UI + "circuit", id, manual.getIntValue());
        return format(UI + "manual", manual.getIntValue());
    }

    private int face() {
        return mode.getIntValue() == 1 ? 100 : value.getIntValue();
    }

    private String denomination() {
        if (!validTarget()) return "-";
        if (active.getIntValue() == GT_GOLD) return text(UI + "gold");
        return face() > 0 ? Integer.toString(face()) : text(UI + "fromInput");
    }

    private String ingredients() {
        if (!validTarget()) return text(UI + "invalid");
        if (active.getIntValue() == GT_GOLD) return text(UI + "gtCost");
        return text(UI + (mode.getIntValue() == 0 ? "exchangeCost" : "issueCost"));
    }

    private String yieldLine() {
        if (!validTarget()) return text(UI + "circuitHint");
        if (active.getIntValue() == GT_GOLD) return text(UI + "gtResult");
        if (mode.getIntValue() == 0) return text(UI + "exchangeResult");
        return format(UI + "issueDyes", MintMath.pixels(active.getIntValue()));
    }

    private String progressLine() {
        if (duration.getIntValue() <= 0) return text(UI + "idleProgress");
        return progress.getIntValue() + " / " + duration.getIntValue() + " t";
    }

    /** Show the die until the exchange has reserved a specific denomination. */
    private final class CoinPreview implements Supplier<IDrawable> {

        private final ItemDrawable icon = new ItemDrawable();
        private int lastDie;
        private int lastValue;

        @Override
        public IDrawable get() {
            if (!validTarget()) return IDrawable.EMPTY;
            int id = active.getIntValue();
            int denomination = face();
            if (lastDie != id || lastValue != denomination) {
                lastDie = id;
                lastValue = denomination;
                if (id == GT_GOLD) icon.setItem(MintItems.gold(1));
                else if (denomination > 0) icon.setItem(MintItems.coin(id, denomination, true, 1));
                else icon.setItem(MintItems.die(id));
            }
            return icon;
        }
    }

    // ===================== Terminal typography =====================

    private static Rectangle solid(int color) {
        return new Rectangle().color(color)
            .canApplyTheme(false);
    }

    private static IDrawable label(Supplier<String> caption, IntSupplier color, Alignment alignment) {
        return (context, x, y, width, height, theme) -> {
            String line = caption.get();
            if (width <= 2 || line.isEmpty()) return;
            if (TextRenderer.getFontRenderer()
                .getStringWidth(line) > width) {
                int space = (int) width - TextRenderer.getFontRenderer()
                    .getStringWidth("…");
                line = TextRenderer.getFontRenderer()
                    .trimStringToWidth(line, space) + "…";
            }
            IKey.str(line)
                .alignment(alignment)
                .color(color.getAsInt())
                .shadow(false)
                .draw(context, x, y, width, height, theme);
        };
    }
}
