package com.newmaa.othtech.common.machine.gui;

import static com.newmaa.othtech.common.machine.icecream.IcePanel.*;
import static com.newmaa.othtech.utils.OTHChatFormatting.BOLD;
import static com.newmaa.othtech.utils.OTHLocalization.format;
import static com.newmaa.othtech.utils.OTHLocalization.text;
import static gregtech.api.modularui2.GTGuiTextures.*;

import java.io.IOException;
import java.util.Arrays;
import java.util.function.Supplier;
import java.util.regex.Pattern;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketBuffer;

import com.cleanroommc.modularui.api.IPanelHandler;
import com.cleanroommc.modularui.api.UpOrDown;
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
import com.cleanroommc.modularui.value.StringValue;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.value.sync.SyncHandler;
import com.cleanroommc.modularui.widget.ParentWidget;
import com.cleanroommc.modularui.widget.Widget;
import com.cleanroommc.modularui.widgets.ButtonWidget;
import com.cleanroommc.modularui.widgets.textfield.TextFieldWidget;
import com.newmaa.othtech.client.effects.IceServiceModel;
import com.newmaa.othtech.common.machine.OTEIceCreamMachine;
import com.newmaa.othtech.common.machine.icecream.IceMaterials;
import com.newmaa.othtech.common.machine.icecream.IceOrder;
import com.newmaa.othtech.common.machine.icecream.IceServiceGuide;
import com.newmaa.othtech.common.machine.icecream.IceShop;

import gregtech.api.enums.ItemList;
import gregtech.common.modularui2.factory.GTBaseGuiBuilder;

/** Only navigation and confirmation prompts are local. Every change goes through the owning controller. */
public final class OTEIceCreamMachineGui extends OTHMultiMachineGui<OTEIceCreamMachine> {

    private static final String UI = "ote.icm.ui.";
    private static final String ACTION = "icmAction";
    private static final String TOOL = "icmTool";
    private static final int MAX_TOOL_BYTES = 32768;
    private static final int BLUE = 0xFF7DDAFF;
    private static final UITexture TERMINAL = UITexture.fullImage("123technology", "gui/icecream/till");
    private static final UITexture SHOP = UITexture.fullImage("123technology", "gui/icecream/counter");
    private static final int WHITE = 0xFFFFF4E5;
    private static final int GRAY = 0xFFB2D6D7;
    private static final int AMBER = 0xFFFFCD85;
    private static final int MINT = 0xFF81F3D2;
    private static final int RED = 0xFFFF9DAF;
    private static final int FIELD = 0xFF10222D;
    private static final int EDGE = 0xFF517581;
    private static final int DIVIDER = 0xFF376569;
    private static final int WARNING = 0xFF3B2127;
    private static final int CHARCOAL = 0xFF193741;
    private static final int DARK_TEXT = 0xFF15161A;
    private boolean diagnostics;
    private int nextPage;
    private final Display display = new Display();

    public OTEIceCreamMachineGui(OTEIceCreamMachine machine) {
        super(machine);
    }

    // ===================== Read-only terminal snapshot =====================

    private final class Display extends SyncHandler<Display> {

        private final int[] values = new int[SIZE];

        private Display() {
            values[PENDING] = -1;
        }

        @Override
        public void detectAndSendChanges(boolean init) {
            if (getSyncManager().isClient()) return;
            int[] live = multiblock.panel();
            if (!init && Arrays.equals(values, live)) return;
            // Send a full snapshot on open, then only the fields changed together in one tick.
            syncToClient(0, buf -> {
                for (int i = 0; i < SIZE; i++) {
                    if (init || values[i] != live[i]) {
                        buf.writeByte(i);
                        buf.writeInt(live[i]);
                    }
                }
            });
            System.arraycopy(live, 0, values, 0, SIZE);
        }

        @Override
        public void readOnClient(int id, PacketBuffer buf) {
            if (id != 0 || buf.readableBytes() > SIZE * 5 || buf.readableBytes() % 5 != 0) return;
            while (buf.isReadable()) {
                int index = buf.readUnsignedByte();
                if (index >= SIZE) return;
                values[index] = buf.readInt();
            }
        }

        @Override
        public void readOnServer(int id, PacketBuffer buf) {}
    }

    @Override
    protected void registerSyncValues(PanelSyncManager sync) {
        super.registerSyncValues(sync);
        sync.syncValue("icmDisplay", display);
        sync.registerServerSyncedAction(ACTION, buf -> {
            if (buf.readableBytes() != 9 || !ownsPanel(sync)) return;
            EntityPlayer player = sync.getPlayer();
            int action = buf.readUnsignedByte();
            int value = buf.readInt();
            int revision = buf.readInt();
            if (action < INSTALL || action > SWITCH && action < 100 || action > 126 && action < 150 || action > 159)
                return;
            if (action == 153 || action == 154 || action == 157) return;
            multiblock.act(player, action, value, revision);
        });
        // This packet carries a snapshot for comparison only. Never use a client stack for payment.
        sync.registerServerSyncedAction(TOOL, buf -> {
            if (!ownsPanel(sync) || buf.readableBytes() < 9 || buf.readableBytes() > MAX_TOOL_BYTES) return;
            int revision = buf.readInt();
            int action = buf.readUnsignedByte();
            int part = buf.readUnsignedByte();
            int slot = buf.readUnsignedByte();
            // Reject stale requests and impossible targets before decoding a stack's compressed tag.
            IceShop shop = multiblock.shop;
            if (part >= 32 || slot >= 9
                || revision != shop.revision
                || action != toolAction(shop.mechanics.fault(), shop.order.jammed, part)) return;
            ItemStack expected;
            try {
                expected = buf.readItemStackFromBuffer();
            } catch (IOException | RuntimeException malformed) {
                return;
            }
            if (buf.isReadable() || expected == null) return;
            multiblock.useTool(sync.getPlayer(), action, part, slot, expected, revision);
        });
    }

    private boolean ownsPanel(PanelSyncManager sync) {
        if (sync.isClient()) return false;
        EntityPlayer player = sync.getPlayer();
        return player != null && player.openContainer == sync.getContainer()
            && baseMetaTileEntity != null
            && baseMetaTileEntity.getMetaTileEntity() == multiblock
            && baseMetaTileEntity.isUseableByPlayer(player);
    }

    private int get(int field) {
        return display.values[field];
    }

    private long mask(int field) {
        return Integer.toUnsignedLong(get(field)) | (long) get(field + 1) << 32;
    }

    private boolean has(int field, int id) {
        return (mask(field) & (1L << id)) != 0;
    }

    private static String tr(String key, Object... args) {
        return args.length == 0 ? text(UI + key) : format(UI + key, args);
    }

    private String status() {
        if (get(FORMED) == 0) return tr("status.5");
        if (get(PAUSED) != 0) return tr("paused");
        if (get(PENDING) >= 0) return tr("pending");
        return tr("status." + get(STATUS));
    }

    // ===================== Cash register and GT diagnostics =====================

    @Override
    public ModularPanel build(PosGuiData data, PanelSyncManager sync, UISettings settings) {
        setMachineModeIcons();
        registerSyncValues(sync);
        ModularPanel panel = new GTBaseGuiBuilder(multiblock, data, sync, settings).setWidth(198)
            .setHeight(235)
            .doesAddTitle(false)
            .doesAddGregTechLogo(false)
            .doesBindPlayerInventory(false)
            .build()
            .background(TERMINAL)
            .disableHoverThemeBackground(true);
        initPanelMap(panel, sync);
        panel.child(readout().setEnabledIf(w -> !diagnostics));
        panel.child(
            createTerminalParentWidget(panel, sync).pos(4, 4)
                .setEnabledIf(w -> diagnostics));

        IPanelHandler menu = IPanelHandler.simple(panel, (parent, player) -> new ShopPanel(sync), true);
        for (int i = 0; i < 5; i++) {
            int index = i;
            panel.child(button(8 + i * 31, 103, 29, 18, "tab." + index, GRAY, () -> {
                nextPage = index;
                // A new panel cannot resume a half-confirmed payment or repair from a previous visit.
                menu.deleteCachedPanel();
                menu.openPanel();
            }).addTooltipLine(IKey.dynamic(() -> tr("open") + " - " + tr("tab." + index))));
        }
        panel.child(
            new ButtonWidget<>().pos(172, 103)
                .size(18)
                .background(new DynamicDrawable(() -> diagnostics ? BUTTON_STANDARD_PRESSED : BUTTON_STANDARD))
                .overlay(PICTURE_INFO)
                .addTooltipLine(IKey.lang(UI + "diagnostics"))
                .onMousePressed(mouse -> {
                    if (mouse != 0) return false;
                    diagnostics = !diagnostics;
                    return true;
                }));
        panel.child(
            new ParentWidget<>().pos(4, 125)
                .size(160, 22)
                .child(createPanelGap(panel, sync)));
        if (multiblock.canBeMuffled()) panel.child(
            createMuffleButton().top(127)
                .right(8)
                .size(18));
        panel.child(
            new ParentWidget<>().pos(4, 152)
                .size(190, 76)
                .child(createInventoryRow(panel, sync)));
        return panel;
    }

    private ParentWidget<?> readout() {
        ParentWidget<?> screen = new ParentWidget<>().pos(4, 4)
            .size(190, 94);
        screen.child(label(4, 3, 111, 12, WHITE, () -> tr("shop")));
        screen.child(
            type(this::status, Alignment.CenterRight, MINT, 1).asWidget()
                .pos(117, 3)
                .size(69, 12)
                .setEnabledIf(w -> active()));
        screen.child(
            type(this::status, Alignment.CenterRight, RED, 1).asWidget()
                .pos(117, 3)
                .size(69, 12)
                .setEnabledIf(w -> !active()));
        line(screen, 18, "tillBatch", () -> tr("cups", get(BATCH) + " / " + get(CAPACITY)), WHITE);
        line(screen, 30, "tillProgress", () -> percent() + "  " + timing(), MINT);
        line(screen, 42, "balance", () -> tr("tillPrice", get(COINS), get(PRICE)), AMBER);
        line(screen, 54, "sales", () -> tr("cups", get(SOLD)), WHITE);
        line(screen, 66, "upgrades", () -> get(COMPLETED) + " / 36", MINT);
        screen.child(box(1, 77, 188, 1, DIVIDER));
        line(screen, 79, "tillPower", () -> get(BATCH) * OTEIceCreamMachine.EU_PER_CUP + " EU/t", AMBER);
        return screen;
    }

    private void line(ParentWidget<?> screen, int y, String key, Supplier<String> value, int color) {
        screen.child(label(4, y, 62, 12, GRAY, () -> tr(key)));
        screen.child(
            type(() -> fitReading(value.get(), 115), Alignment.CenterRight, color, 1).asWidget()
                .pos(67, y)
                .size(119, 12)
                .tooltipAutoUpdate(true)
                .addTooltipLine(IKey.dynamic(() -> tr(key) + "  " + value.get())));
    }

    // Hovering a truncated value still gives the exact reading.
    private static String fitReading(String value, int width) {
        var font = TextRenderer.getFontRenderer();
        if (font.getStringWidth(value) <= width) return value;
        return font.trimStringToWidth(value, width - font.getStringWidth("…")) + "…";
    }

    private boolean active() {
        return get(FORMED) != 0 && get(ENABLED) != 0 && get(STATUS) == 1 && get(PAUSED) == 0 && get(PENDING) < 0;
    }

    private String timing() {
        if (get(BATCH) <= 0) return tr("cycle", IceOrder.DURATION / 20);
        int remaining = Math.max(0, IceOrder.DURATION - get(PROGRESS));
        return remaining > 0 ? tr("tillEta", (remaining + 19) / 20) : tr("finished");
    }

    private String percent() {
        return get(PROGRESS) * 100 / IceOrder.DURATION + "%";
    }

    // ===================== Shop console =====================

    private static Rectangle solid(int color) {
        return new Rectangle().color(color)
            .canApplyTheme(false);
    }

    private static Widget<?> box(int x, int y, int w, int h, int color) {
        // ModularUI draws sibling backgrounds first. A foreground fill would mask the buttons on top.
        return new Widget<>().background(solid(color))
            .pos(x, y)
            .size(w, h);
    }

    /** Fit the current resource pack's font. Keep sentences readable without clipping long translated labels. */
    private static IDrawable type(Supplier<String> label, Alignment align, int color, int lines) {
        return (context, x, y, width, height, theme) -> {
            String value = label.get();
            if (value == null || value.isEmpty() || width < 4) return;
            int space = width - 4;
            float scale = 1;
            if (lines == 1) {
                scale = Math.min(
                    1F,
                    (float) space / Math.max(
                        1,
                        TextRenderer.getFontRenderer()
                            .getStringWidth(value)));
            } else {
                while (scale > .61F && TextRenderer.getFontRenderer()
                    .listFormattedStringToWidth(value, (int) (space / scale))
                    .size() > lines) scale -= .05F;
            }
            IKey.str(value)
                .alignment(align)
                .scale(scale)
                .color(color)
                .shadow(false)
                .draw(context, x + 2, y, space, height, theme);
        };
    }

    private static Widget<?> label(int x, int y, int w, int h, int color, Supplier<String> value) {
        return type(value, Alignment.CenterLeft, color, Math.max(1, h / 10)).asWidget()
            .pos(x, y)
            .size(w, h);
    }

    private static Widget<?> centerLabel(int x, int y, int w, int h, int color, Supplier<String> value) {
        return type(value, Alignment.Center, color, 1).asWidget()
            .pos(x, y)
            .size(w, h);
    }

    private static Widget<?> meter(int x, int y, int width, int height, int base, int fill, int limit,
        Supplier<Integer> current) {
        IDrawable background = solid(base);
        IDrawable foreground = solid(fill);
        IDrawable bar = (ctx, left, top, w, h, theme) -> {
            background.draw(ctx, left, top, w, h, theme);
            int amount = Math.min(limit, Math.max(0, current.get()));
            if (amount > 0) foreground.draw(ctx, left, top, Math.max(1, w * amount / limit), h, theme);
        };
        return bar.asWidget()
            .pos(x, y)
            .size(width, height);
    }

    private static ButtonWidget<?> button(Supplier<String> title, int accent, Runnable run) {
        return new ButtonWidget<>().disableThemeBackground(true)
            .disableHoverThemeBackground(true)
            .background(BUTTON_STANDARD, accent == RED ? solid(0xFF9D372B).hollow() : IDrawable.EMPTY)
            .hoverBackground(BUTTON_STANDARD, solid(accent == RED ? RED : AMBER).hollow())
            .overlay(type(title, Alignment.Center, accent == RED ? 0xFF631708 : DARK_TEXT, 1))
            .onMousePressed(mouse -> {
                if (mouse != 0) return false;
                run.run();
                return true;
            });
    }

    private static ButtonWidget<?> button(int x, int y, int w, int h, String key, int color, Runnable run) {
        return button(() -> tr(key), color, run).pos(x, y)
            .size(w, h);
    }

    private final class ShopPanel extends ModularPanel {

        private final PanelSyncManager sync;
        private int page;
        private int selected;
        private int confirmAction;
        private int confirmRevision;
        private int lastRevision;
        private int feedbackTicks;
        private final ViewState view = new ViewState();
        private final IceWorkbenchWidget bench;
        private int noticeTicks;
        private String notice = "";
        private boolean serviceUpgrades;
        private final TextFieldWidget amount = new TextFieldWidget();

        ShopPanel(PanelSyncManager sync) {
            super("icmShop");
            this.sync = sync;
            bench = new IceWorkbenchWidget(sync.getPlayer(), view);
            onCloseAction(bench::releaseView);
            size(306, 220).center()
                .disableHoverBackground()
                .background(solid(CHARCOAL), solid(EDGE).hollow());
            lastRevision = get(REVISION);
            switchTo(nextPage);

            child(menu());
            child(
                button(() -> tr("back"), GRAY, this::closeIfOpen).pos(282, 3)
                    .size(18)
                    .overlay(OVERLAY_BUTTON_CROSS));

            child(desk());
            child(orders());
            child(support());
            child(workshop());
            child(
                centerLabel(66, 198, 233, 16, WHITE, this::footer)
                    .background(new DynamicDrawable(() -> solid(footerColor())))
                    .setEnabledIf(w -> !inWorkshop())
                    .tooltipAutoUpdate(true)
                    .addTooltipLine(IKey.dynamic(this::footer)));
        }

        private ParentWidget<?> menu() {
            ParentWidget<?> menu = new ParentWidget<>().size(306, 220)
                .setEnabledIf(w -> !inWorkshop());
            menu.child(
                new Widget<>().pos(61, 24)
                    .size(242, 172)
                    .background(SHOP, solid(DIVIDER).hollow()));
            menu.child(box(4, 22, 298, 1, EDGE));
            menu.child(label(6, 4, 167, 16, WHITE, () -> tr("shop")));
            menu.child(
                type(OTEIceCreamMachineGui.this::status, Alignment.CenterRight, MINT, 1).asWidget()
                    .pos(177, 4)
                    .size(99, 16)
                    .setEnabledIf(w -> active()));
            menu.child(
                type(OTEIceCreamMachineGui.this::status, Alignment.CenterRight, RED, 1).asWidget()
                    .pos(177, 4)
                    .size(99, 16)
                    .setEnabledIf(w -> !active()));
            ItemDrawable[] tabs = { new ItemDrawable(ItemList.Credit_Greg_Gold.get(1)), new ItemDrawable(Items.paper),
                new ItemDrawable(Items.iron_pickaxe), new ItemDrawable(Items.comparator),
                new ItemDrawable(Items.writable_book) };
            for (int id = 0; id < tabs.length; id++) {
                int index = id;
                IDrawable tab = (ctx, x, y, width, height, theme) -> {
                    tabs[index].draw(ctx, x + 3, y + 2, 14, 14, theme);
                    type(() -> tr("tab." + index), Alignment.Center, DARK_TEXT, 1)
                        .draw(ctx, x + 17, y, width - 19, height, theme);
                    if (attention(index)) solid(0xFF9D372B).draw(ctx, x + width - 5, y + 2, 3, 3, theme);
                };
                menu.child(
                    button(() -> tr("tab." + index), GRAY, () -> switchTo(index)).pos(5, 29 + 24 * index)
                        .size(52, 18)
                        .background(
                            new DynamicDrawable(() -> page == index ? BUTTON_STANDARD_PRESSED : BUTTON_STANDARD),
                            new DynamicDrawable(() -> page == index ? solid(AMBER).hollow() : IDrawable.EMPTY))
                        .overlay(tab));
            }
            menu.child(box(7, 151, 46, 1, EDGE));
            menu.child(centerLabel(3, 155, 54, 12, GRAY, () -> tr("upgrades")));
            menu.child(centerLabel(3, 168, 54, 13, WHITE, () -> get(COMPLETED) + " / 36"));
            menu.child(meter(7, 183, 46, 3, FIELD, AMBER, 36, () -> get(COMPLETED)));
            menu.child(
                button(() -> tr(get(ENABLED) == 0 ? "start" : "stop"), GRAY, () -> send(SWITCH, 0)).pos(5, 195)
                    .size(52, 18)
                    .background(
                        new DynamicDrawable(() -> get(ENABLED) == 0 ? BUTTON_STANDARD : BUTTON_STANDARD_PRESSED)));

            return menu;
        }

        private boolean attention(int index) {
            switch (index) {
                case 1:
                    return get(TASK) != 0 || get(UNCLAIMED) > 0 && !has(UPGRADES, 7);
                case 2:
                    return get(FAULT) != 0 || get(QUOTA_STOP) != 0;
                case 3:
                    return get(PENDING) >= 0;
                case 4:
                    return get(SERVICE) != 0 || get(OPENED) != 0 && get(CLAIMED) == 0;
                default:
                    return get(PAUSED) != 0;
            }
        }

        private int footerColor() {
            if (feedbackTicks > 0) return get(RESULT) == 5 ? 0xFF234439 : WARNING;
            return get(PENDING) >= 0 || get(PAUSED) != 0 ? 0xFF503622 : FIELD;
        }

        @Override
        public boolean disablePanelsBelow() {
            return true;
        }

        @Override
        public void onUpdate() {
            super.onUpdate();
            if (noticeTicks > 0) noticeTicks--;
            if (lastRevision != get(REVISION)) {
                lastRevision = get(REVISION);
                if (confirmRevision != lastRevision) confirmAction = 0;
                feedbackTicks = get(RESULT) == 0 ? 0 : 70;
            } else if (feedbackTicks > 0) feedbackTicks--;
        }

        private String footer() {
            if (feedbackTicks > 0) return tr("result." + get(RESULT));
            if (get(PENDING) >= 0) return tr(
                "due",
                node(get(PENDING)),
                get(COINS),
                IceShop.fee(get(PENDING)),
                Math.max(0, IceShop.fee(get(PENDING)) - get(COINS)));
            if (page != 0 && get(PAUSED) != 0) return tr("pauseHelp");
            return tr("bottom." + page);
        }

        private ParentWidget<?> section(int index) {
            return new ParentWidget<>().pos(66, 29)
                .size(233, 164)
                .setEnabledIf(w -> page == index);
        }

        private void switchTo(int index) {
            if (inWorkshop()) bench.releaseView();
            page = index;
            confirmAction = noticeTicks = 0;
            serviceUpgrades = false;
            if (!inWorkshop()) return;
            int target = index == 2 ? view.fault() : -1;
            select(target < 0 ? firstNode() : target);
            serviceUpgrades = selected >= 32;
            view.home();
        }

        private void send(int action, int value) {
            sync.callSyncedAction(ACTION, buf -> {
                buf.writeByte(action);
                buf.writeInt(value);
                buf.writeInt(get(REVISION));
            });
            confirmAction = 0;
        }

        private void confirm(int action) {
            confirmAction = action;
            confirmRevision = get(REVISION);
        }

        // ===================== Counter =====================

        private ParentWidget<?> desk() {
            ParentWidget<?> p = section(0);
            p.child(label(2, 1, 161, 15, WHITE, () -> tr("batch", get(BATCH), get(CAPACITY))));
            p.child(centerLabel(167, 1, 65, 15, AMBER, OTEIceCreamMachineGui.this::percent));
            p.child(meter(4, 21, 225, 4, EDGE, AMBER, IceOrder.DURATION, () -> get(PROGRESS)));
            p.child(label(2, 30, 129, 14, MINT, OTEIceCreamMachineGui.this::timing));
            p.child(
                type(() -> tr("draw", get(BATCH) * OTEIceCreamMachine.EU_PER_CUP), Alignment.CenterRight, AMBER, 1)
                    .asWidget()
                    .pos(133, 30)
                    .size(98, 14));
            p.child(label(2, 45, 229, 14, GRAY, () -> tr("power", get(POWER_LIMIT))));
            p.child(box(4, 63, 225, 1, DIVIDER));
            counterLine(p, 68, "balance", () -> tr("coins", get(COINS)), AMBER);
            counterLine(p, 83, "price", () -> tr("unit", get(PRICE)), WHITE);
            counterLine(p, 98, "sales", () -> tr("cups", get(SOLD)), MINT);
            counterLine(p, 113, "pickup", () -> tr("window", ticket(LEFT), ticket(RIGHT)), WHITE);
            p.child(box(4, 129, 225, 1, DIVIDER));
            p.child(
                label(6, 132, 221, 31, GRAY, this::counterMessage)
                    .setEnabledIf(w -> get(PAUSED) == 0 && get(PENDING) < 0));
            p.child(
                label(
                    5,
                    132,
                    142,
                    31,
                    AMBER,
                    () -> get(PENDING) >= 0 ? tr("pendingHelp", node(get(PENDING))) : tr("pauseHelp"))
                        .setEnabledIf(w -> get(PAUSED) != 0 || get(PENDING) >= 0));
            p.child(
                button(151, 136, 77, 23, "resume", MINT, () -> send(RESUME, 0))
                    .setEnabledIf(w -> get(PAUSED) != 0 && get(PENDING) < 0));
            p.child(
                button(151, 136, 77, 23, "cancel", RED, () -> send(CANCEL, 0)).setEnabledIf(w -> get(PENDING) >= 0));
            return p;
        }

        private void counterLine(ParentWidget<?> p, int y, String title, Supplier<String> value, int color) {
            p.child(label(2, y, 91, 14, GRAY, () -> tr(title)));
            p.child(
                type(value, Alignment.CenterRight, color, 1).asWidget()
                    .pos(95, y)
                    .size(136, 14));
        }

        private String counterMessage() {
            if (get(FORMED) == 0) return tr("structure");
            if (get(FAULT) != 0) return fault();
            if (get(QUOTA_STOP) != 0) return tr("tape");
            if (get(TASK) != 0) return task();
            if (get(SERVICE) != 0) return tr("ticket." + get(SERVICE));
            return tr("guide." + get(STATUS));
        }

        // ===================== Orders and cash desk =====================

        private String task() {
            if (get(TASK) == 104) return tr("task.104", get(NOTICES));
            return tr("task." + get(TASK));
        }

        private ParentWidget<?> orders() {
            ParentWidget<?> p = section(1);
            p.child(box(116, 1, 1, 77, EDGE));
            p.child(box(1, 79, 231, 1, DIVIDER));
            p.child(centerLabel(0, 0, 115, 17, AMBER, () -> BOLD + tr("receipt")).background(solid(FIELD)));
            p.child(label(4, 19, 107, 14, WHITE, () -> tr("bought", get(QUANTITY), get(ORDER_PRICE))));
            p.child(label(4, 33, 107, 14, WHITE, () -> tr("paid", get(PREPAID), get(USED))));
            p.child(
                label(
                    4,
                    47,
                    107,
                    14,
                    MINT,
                    () -> get(INSPECTED) == 0 ? tr("unchecked") : tr("loss", get(LOST), get(QUANTITY) - get(LOST))));
            p.child(label(4, 61, 107, 14, GRAY, () -> tr("last", get(DELIVERED), get(CHARGED))));
            p.child(
                centerLabel(119, 0, 114, 17, AMBER, () -> BOLD + tr("window", ticket(LEFT), ticket(RIGHT)))
                    .background(solid(FIELD)));
            p.child(label(123, 19, 106, 14, WHITE, () -> tr("days", get(SOLD), get(YESTERDAY))));
            p.child(label(123, 33, 106, 14, WHITE, () -> tr("invoices", get(INVOICES))));
            p.child(label(123, 47, 106, 14, WHITE, () -> tr("held", get(VOUCHERS))));
            p.child(label(123, 61, 106, 14, AMBER, () -> tr("waiting", get(UNCLAIMED))));

            p.child(
                label(0, 84, 233, 29, WHITE, this::task)
                    .background(new DynamicDrawable(() -> solid(get(TASK) == 0 ? FIELD : 0xFF392D23))));
            p.child(
                button(() -> tr("handle." + get(TASK)), MINT, () -> send(get(TASK), 0)).pos(0, 113)
                    .size(233, 21)
                    .setEnabledIf(w -> get(TASK) != 0 && get(TASK) != 107 && get(TASK) != 113));
            p.child(button(0, 113, 115, 21, "outgoing", MINT, () -> send(113, 0)).setEnabledIf(w -> get(TASK) == 113));
            p.child(
                button(119, 113, 114, 21, "incoming", GRAY, () -> send(113, 1)).setEnabledIf(w -> get(TASK) == 113));
            p.child(
                amount.value(new StringValue(""))
                    .acceptsExpressions(false)
                    .setMaxLength(3)
                    .setPattern(Pattern.compile("[0-9]{0,3}"))
                    .pos(0, 113)
                    .size(76, 21)
                    .setEnabledIf(w -> get(TASK) == 107));
            p.child(button(80, 113, 153, 21, "verify", MINT, () -> {
                String value = amount.getText();
                if (value != null && value.matches("[0-9]{1,3}")) send(107, Integer.parseInt(value));
            }).setEnabledIf(w -> get(TASK) == 107));
            p.child(
                centerLabel(0, 113, 233, 21, MINT, () -> tr("account", get(COINS), get(PRICE))).background(solid(FIELD))
                    .setEnabledIf(w -> get(TASK) == 0));

            p.child(
                button(0, 140, 75, 24, "collect", AMBER, () -> send(123, 0))
                    .setEnabledIf(w -> get(UNCLAIMED) > 0 && !has(UPGRADES, 7)));
            p.child(
                centerLabel(0, 140, 75, 24, GRAY, () -> tr("noCoupons")).background(solid(FIELD))
                    .setEnabledIf(w -> get(UNCLAIMED) <= 0 && !has(UPGRADES, 7)));
            p.child(
                button(() -> tr(get(NO_VOUCHER) == 0 ? "exclude" : "apply"), GRAY, () -> send(124, 0)).pos(79, 140)
                    .size(75, 24)
                    .setEnabledIf(w -> has(UPGRADES, 3) && !has(UPGRADES, 7)));
            p.child(
                centerLabel(79, 140, 75, 24, GRAY, () -> tr("lockedCoupons")).background(solid(FIELD))
                    .setEnabledIf(w -> !has(UPGRADES, 3) && !has(UPGRADES, 7)));
            p.child(button(158, 140, 75, 24, "refund", RED, () -> send(125, 0)).setEnabledIf(w -> refundable()));
            p.child(
                centerLabel(158, 140, 75, 24, GRAY, () -> tr("noRefund")).background(solid(FIELD))
                    .setEnabledIf(w -> !refundable() && !has(UPGRADES, 7)));
            p.child(
                centerLabel(0, 140, 233, 24, AMBER, () -> tr("contract")).background(solid(FIELD))
                    .setEnabledIf(w -> has(UPGRADES, 7)));
            return p;
        }

        private boolean refundable() {
            return !has(UPGRADES, 0) && get(BATCH) > 0 && get(PROGRESS) < IceOrder.DURATION && get(TASK) == 0;
        }

        private String ticket(int field) {
            int number = get(field);
            if (number <= 0) return "---";
            return (number < 10 ? "00" : number < 100 ? "0" : "") + number;
        }

        // ===================== Cutaway and tool gestures =====================

        private boolean inWorkshop() {
            return page == 2 || page == 3;
        }

        @Override
        public boolean onKeyPressed(char c, int keyCode) {
            if (inWorkshop() && IceWorkbenchWidget.blocksKey(keyCode)) {
                bench.cancelDrag();
                return true;
            }
            return super.onKeyPressed(c, keyCode);
        }

        @Override
        public boolean onMouseScroll(UpOrDown direction, int amount) {
            return inWorkshop() || super.onMouseScroll(direction, amount);
        }

        private void warn(String key) {
            notice = tr("bench." + key);
            noticeTicks = 50;
        }

        private final class ViewState implements IceWorkbenchWidget.State {

            private int layer;
            private float yaw;
            private float pitch;

            public int layer() {
                return layer;
            }

            public int revision() {
                return get(REVISION);
            }

            public long upgrades() {
                return mask(UPGRADES);
            }

            public float yaw() {
                return yaw;
            }

            public float pitch() {
                return pitch;
            }

            public int selected() {
                return ShopPanel.this.selected;
            }

            public int fault() {
                return IceServiceGuide.target(get(FAULT), get(QUOTA_STOP) != 0);
            }

            public long available() {
                return IceServiceGuide.highlighted(upgrades(), mask(INCIDENTS) | mask(REPORTS), get(PART));
            }

            public void rotate(float yaw, float pitch) {
                this.yaw = yaw % 360;
                this.pitch = Math.max(-60, Math.min(75, pitch));
            }

            private void home() {
                layer = 0;
                rotate(32, 18);
            }

            private void locate(int part) {
                if (part < 0 || part >= IceShop.NODES) return;
                select(part);
                layer = 2;
                rotate(IceServiceModel.yaw(part), 8);
            }

            public void selectPart(int part) {
                if (part < 0 || part >= IceShop.NODES || (part >= 32) != serviceUpgrades) return;
                if (layer == 0) {
                    openLayer();
                    return;
                }
                select(part);
            }

            public void openLayer() {
                layer = Math.min(2, layer + 1);
                confirmAction = 0;
            }

            public void dropTool(int part, int slot, ItemStack expected, int revision) {
                confirmAction = 0;
                if (!inWorkshop() || revision != get(REVISION)) {
                    warn("stale");
                    return;
                }
                if (layer == 0 || part == -2) {
                    warn("uncover");
                    return;
                }
                int action = toolAction(get(FAULT), get(QUOTA_STOP) != 0, part);
                if (action < 0 || slot < 0 || slot > 8 || expected == null) {
                    warn("wrong");
                    return;
                }
                noticeTicks = 0;
                sync.callSyncedAction(TOOL, buf -> {
                    buf.writeInt(revision);
                    buf.writeByte(action);
                    buf.writeByte(part);
                    buf.writeByte(slot);
                    try {
                        buf.writeItemStackToBuffer(expected);
                        if (buf.readableBytes() <= MAX_TOOL_BYTES) return;
                    } catch (IOException | RuntimeException malformed) {
                        // Discard a partial write just like an oversized stack.
                    }
                    buf.clear();
                    warn("stale");
                });
            }
        }

        private String workshopFooter() {
            if (noticeTicks > 0) return notice;
            if (feedbackTicks > 0 || get(PENDING) >= 0 || get(PAUSED) != 0) return footer();
            if (get(FROZEN_GEAR) != 0) return tr("bench.frozen");
            if (view.layer == 0) return tr("bench.rotate");
            if (view.fault() >= 0) return repairMessage();
            return tr("bench.help");
        }

        private void locateFault() {
            int target = view.fault();
            if (target < 0) return;
            serviceUpgrades = false;
            view.locate(target);
        }

        private ParentWidget<?> workshop() {
            ParentWidget<?> p = new ParentWidget<>().size(306, 220)
                .setEnabledIf(w -> inWorkshop());
            p.child(box(4, 23, 298, 1, EDGE));
            p.child(
                button(5, 3, 34, 18, "back", GRAY, () -> switchTo(serviceUpgrades ? 4 : 0))
                    .addTooltipLine(IKey.dynamic(() -> tr("open"))));
            for (int index = 0; index < 3; index++) {
                int level = index;
                p.child(button(42 + index * 32, 3, 30, 18, "bench.layer." + index, GRAY, () -> {
                    confirmAction = 0;
                    if (level == 0) view.home();
                    else view.layer = level;
                }).background(
                    new DynamicDrawable(() -> view.layer == level ? BUTTON_STANDARD_PRESSED : BUTTON_STANDARD),
                    new DynamicDrawable(() -> view.layer == level ? solid(MINT).hollow() : IDrawable.EMPTY))
                    .addTooltipLine(IKey.dynamic(() -> tr("bench.rotate"))));
            }
            p.child(
                button(141, 3, 48, 18, "bench.locate", AMBER, this::locateFault).setEnabledIf(w -> view.fault() >= 0)
                    .addTooltipLine(IKey.dynamic(this::repairMessage)));
            p.child(
                centerLabel(141, 3, 48, 18, MINT, () -> get(COMPLETED) + " / 36").setEnabledIf(w -> view.fault() < 0));
            p.child(
                button(192, 3, 50, 18, "bench.focus", BLUE, () -> view.locate(selected))
                    .addTooltipLine(IKey.dynamic(() -> node(selected))));
            p.child(button(245, 3, 34, 18, "tab.4", GRAY, () -> switchTo(4)));

            p.child(box(5, 28, 164, 141, DIVIDER));
            p.child(box(6, 29, 162, 139, 0xFF151A25));
            p.child(
                bench.pos(6, 29)
                    .size(162, 163));
            p.child(repairControls());
            p.child(retrofits());
            p.child(
                centerLabel(5, 197, 296, 17, WHITE, this::workshopFooter)
                    .background(new DynamicDrawable(() -> solid(noticeTicks > 0 ? WARNING : footerColor())))
                    .tooltipAutoUpdate(true)
                    .addTooltipLine(IKey.dynamic(this::workshopFooter)));
            return p;
        }

        private String fault() {
            return text("ote.icm.mech.fault." + get(FAULT));
        }

        private String repairMessage() {
            if (confirmAction == 156) return tr("damage", get(BATCH), get(PREPAID));
            if (get(FAULT) == 0 && get(QUOTA_STOP) != 0) return tr("tape");
            return fault();
        }

        private boolean canForce() {
            return IceServiceGuide
                .canForce(get(FAULT), get(FROZEN_GEAR) != 0, get(BATCH) > 0 && get(PROGRESS) < IceOrder.DURATION);
        }

        private String repairHint() {
            int tool = toolAction(get(FAULT), get(QUOTA_STOP) != 0, view.fault());
            if (tool >= 0) return tr("bench.drag") + "  " + text("ote.icm.mech.action." + tool);
            if (IceServiceGuide.fieldRepair(get(FAULT))) return tr("bench.field");
            if (get(COOLING) > 0) return tr("cooling") + "  " + get(COOLING);
            return tr(get(STOPPED) != 0 ? "idle" : "running", get(SCRAPPED));
        }

        private ParentWidget<?> repairControls() {
            ParentWidget<?> p = new ParentWidget<>().pos(172, 29)
                .size(128, 62);
            p.child(box(0, 0, 128, 62, FIELD));
            p.child(
                centerLabel(0, 0, 128, 13, MINT, () -> tr("bench.status", get(RPM), get(CURRENT), get(COOLING)))
                    .tooltipAutoUpdate(true)
                    .addTooltipLine(IKey.dynamic(() -> tr(get(STOPPED) != 0 ? "idle" : "running", get(SCRAPPED)))));
            p.child(
                label(0, 13, 128, 31, WHITE, this::repairMessage)
                    .background(
                        new DynamicDrawable(() -> solid(confirmAction == 156 || attention(2) ? WARNING : FIELD)))
                    .tooltipAutoUpdate(true)
                    .addTooltipLine(IKey.dynamic(this::repairMessage)));
            // Never leave an old GUI button that could skip a tool or a physical replacement.
            for (int width : new int[] { 79, 128 }) {
                boolean split = width == 79;
                p.child(button(() -> text("ote.icm.mech.action." + IceServiceGuide.control(get(FAULT))), MINT, () -> {
                    int action = IceServiceGuide.control(get(FAULT));
                    if (action >= 0) send(action, 0);
                }).pos(0, 45)
                    .size(width, 17)
                    .setEnabledIf(
                        w -> confirmAction != 156 && split == canForce() && IceServiceGuide.control(get(FAULT)) >= 0));
                p.child(
                    centerLabel(0, 45, width, 17, AMBER, this::repairHint).background(solid(0xFF3B3229))
                        .setEnabledIf(
                            w -> confirmAction != 156 && split == canForce()
                                && IceServiceGuide.control(get(FAULT)) < 0));
            }
            p.child(
                button(() -> text("ote.icm.mech.action.156"), RED, () -> confirm(156)).pos(81, 45)
                    .size(47, 17)
                    .setEnabledIf(w -> canForce() && confirmAction != 156));
            p.child(
                button(0, 45, 47, 17, "back", GRAY, () -> confirmAction = 0).setEnabledIf(w -> confirmAction == 156));
            p.child(
                button(49, 45, 79, 17, "force", RED, () -> send(156, 0))
                    .setEnabledIf(w -> confirmAction == 156 && confirmRevision == get(REVISION)));
            return p;
        }

        // ===================== Installed parts and research =====================

        private ItemStack[] materials = new ItemStack[0];
        private final ItemDrawable[] icons = { new ItemDrawable(), new ItemDrawable(), new ItemDrawable(),
            new ItemDrawable() };

        private int firstNode() {
            int pending = get(PENDING);
            if (pending >= 0 && pending < 32) return pending;
            long ready = view.available();
            if (ready != 0) return Long.numberOfTrailingZeros(ready);
            return IceServiceGuide.nextInBranch(view.upgrades(), 1);
        }

        private void select(int id) {
            selected = id;
            confirmAction = noticeTicks = 0;
            materials = IceMaterials.costs(id);
            for (int i = 0; i < icons.length; i++) {
                if (available(i)) icons[i].setItem(materials[i]);
            }
        }

        private boolean eligible(int id) {
            return IceShop.prerequisite(view.upgrades(), id);
        }

        private boolean recorded(int id) {
            return has(INCIDENTS, id) || has(REPORTS, id);
        }

        private String node(int id) {
            return text("ote.icm.node." + id);
        }

        private String nodeState(int id) {
            if (has(UPGRADES, id)) return tr("bench.installed");
            if (!eligible(id)) {
                if (id == 32) return tr("half");
                if (id == 35) return tr("all");
                return tr("needs", node(id - 1));
            }
            if (id == 8 && get(PART) != 0) return tr("repairFirst");
            if (has(REPORTS, id)) return tr("report");
            if (has(INCIDENTS, id)) return tr("experience");
            if (id == get(PENDING)) return tr("pending");
            return tr("missing");
        }

        private int nodeTint() {
            if (has(UPGRADES, selected)) return 0xFF225743;
            if (get(PENDING) == selected || needsRepair()) return 0xFF713627;
            if (eligible(selected) && recorded(selected)) return 0xFF155878;
            return 0xFF354554;
        }

        private void cycle(int delta) {
            int count = serviceUpgrades ? 4 : 8;
            int next = selected / 8 * 8 + Math.floorMod(selected % 8 + delta, count);
            view.locate(next);
        }

        private void showPending() {
            int id = get(PENDING);
            if (id < 0 || id >= IceShop.NODES) return;
            serviceUpgrades = id >= 32;
            view.locate(id);
        }

        private String details() {
            return text((has(UPGRADES, 32) ? "ote.icm.diag." : "ote.icm.hint.") + selected);
        }

        private ParentWidget<?> retrofits() {
            ParentWidget<?> p = new ParentWidget<>().pos(172, 95)
                .size(128, 97);
            for (int b = 0; b < 4; b++) {
                int branch = b;
                p.child(
                    button(
                        b * 32,
                        0,
                        31,
                        15,
                        "branch." + branch,
                        GRAY,
                        () -> view.locate(IceServiceGuide.nextInBranch(view.upgrades(), branch)))
                            .background(
                                new DynamicDrawable(
                                    () -> selected / 8 == branch ? BUTTON_STANDARD_PRESSED : BUTTON_STANDARD),
                                new DynamicDrawable(
                                    () -> (view.available() & (255L << (8 * branch))) != 0 ? solid(BLUE).hollow()
                                        : selected / 8 == branch ? solid(MINT).hollow() : IDrawable.EMPTY))
                            .addTooltipLine(IKey.dynamic(() -> tr("branchFull." + branch)))
                            .setEnabledIf(w -> !serviceUpgrades));
            }
            p.child(button(0, 0, 128, 15, "branchFull.4", GRAY, () -> switchTo(4)).setEnabledIf(w -> serviceUpgrades));
            p.child(
                button(() -> "<", GRAY, () -> cycle(-1)).pos(0, 17)
                    .size(15, 16)
                    .addTooltipLine(IKey.dynamic(() -> tr("bench.prev"))));
            p.child(
                button(() -> ">", GRAY, () -> cycle(1)).pos(113, 17)
                    .size(15, 16)
                    .addTooltipLine(IKey.dynamic(() -> tr("bench.next"))));
            p.child(
                button(() -> "", BLUE, () -> view.locate(selected)).pos(16, 17)
                    .size(96, 16)
                    .background(new DynamicDrawable(() -> solid(nodeTint())))
                    .hoverBackground(solid(EDGE))
                    .overlay(type(() -> (selected % 8 + 1) + "  " + node(selected), Alignment.Center, WHITE, 1))
                    .tooltipAutoUpdate(true)
                    .addTooltipLine(IKey.dynamic(() -> tr("bench.panel") + "  " + node(selected)))
                    .addTooltipLine(IKey.dynamic(this::details)));
            p.child(centerLabel(0, 34, 128, 13, BLUE, () -> {
                if (confirmAction == COMMISSION) return tr("quote");
                String state = nodeState(selected);
                return eligible(selected) && recorded(selected) && !needsRepair() ? tr("bench.ready") + "  /  " + state
                    : state;
            }).background(solid(FIELD))
                .tooltipAutoUpdate(true)
                .addTooltipLine(IKey.dynamic(() -> tr(has(UPGRADES, 32) ? "diagnosis" : "terms")))
                .addTooltipLine(IKey.dynamic(this::details)));

            p.child(
                label(0, 47, 128, 30, AMBER, () -> tr("confirm", IceShop.fee(selected), get(COINS)))
                    .background(solid(WARNING))
                    .setEnabledIf(w -> confirmAction == COMMISSION));
            p.child(
                centerLabel(0, 47, 128, 11, GRAY, () -> tr("parts")).setEnabledIf(w -> confirmAction != COMMISSION));
            for (int i = 0; i < icons.length; i++) {
                int slot = i;
                int x = i * 32;
                p.child(
                    icons[i].asWidget()
                        .pos(x, 59)
                        .size(16)
                        .setEnabledIf(w -> confirmAction != COMMISSION && available(slot))
                        .tooltipAutoUpdate(true)
                        .tooltipBuilder(t -> {
                            if (!available(slot)) return;
                            t.addLine(IKey.str(materials[slot].getDisplayName()));
                            if (slot == 0) t.addLine(IKey.dynamic(() -> tr("circuit")));
                        }));
                p.child(
                    centerLabel(x + 16, 59, 16, 16, WHITE, () -> available(slot) ? "x" + materials[slot].stackSize : "")
                        .setEnabledIf(w -> confirmAction != COMMISSION && available(slot)));
            }

            p.child(
                button(0, 79, 128, 18, "install", MINT, () -> send(INSTALL, selected))
                    .setEnabledIf(w -> eligible(selected) && recorded(selected) && get(PENDING) < 0 && !needsRepair()));
            p.child(
                button(0, 79, 128, 18, "bench.work", RED, this::locateFault)
                    .setEnabledIf(w -> needsRepair() && get(PENDING) < 0));
            p.child(
                button(() -> tr("inspect", IceShop.fee(selected)), AMBER, () -> confirm(COMMISSION)).pos(0, 79)
                    .size(128, 18)
                    .setEnabledIf(w -> canCommission() && confirmAction != COMMISSION));
            p.child(
                button(0, 79, 50, 18, "back", GRAY, () -> confirmAction = 0)
                    .setEnabledIf(w -> canCommission() && confirmAction == COMMISSION));
            p.child(
                button(52, 79, 76, 18, "agree", RED, () -> send(COMMISSION, selected)).setEnabledIf(
                    w -> canCommission() && confirmAction == COMMISSION && confirmRevision == get(REVISION)));
            p.child(
                button(0, 79, 128, 18, "cancel", RED, () -> send(CANCEL, 0))
                    .setEnabledIf(w -> get(PENDING) == selected));
            p.child(
                button(0, 79, 128, 18, "showPending", GRAY, this::showPending)
                    .setEnabledIf(w -> get(PENDING) >= 0 && selected != get(PENDING)));
            p.child(
                centerLabel(0, 79, 128, 18, WHITE, () -> tr(has(UPGRADES, selected) ? "done" : "locked"))
                    .background(solid(FIELD))
                    .setEnabledIf(w -> get(PENDING) < 0 && !eligible(selected)));
            return p;
        }

        private boolean needsRepair() {
            return selected == 8 && get(PART) != 0 && eligible(selected);
        }

        private boolean available(int index) {
            return index < materials.length && materials[index] != null;
        }

        private boolean canCommission() {
            return eligible(selected) && !recorded(selected) && !needsRepair() && get(PENDING) < 0;
        }

        // ===================== Factory archive =====================

        private int ticketSubject = -1;

        private ParentWidget<?> support() {
            ParentWidget<?> p = section(4);
            p.child(box(0, 100, 233, 1, DIVIDER));
            p.child(box(0, 19, 233, 1, DIVIDER));
            p.child(
                centerLabel(3, 0, 230, 19, AMBER, () -> BOLD + text("item.othIceCertificate.name"))
                    .background(solid(FIELD)));
            for (int i = 0; i < 6; i++) {
                int line = i;
                p.child(
                    label(8, 20 + i * 13, 220, 13, line == 4 ? MINT : WHITE, () -> text("ote.icm.cert." + line))
                        .setEnabledIf(w -> get(OPENED) != 0));
            }
            p.child(
                new ItemDrawable(Items.paper).asWidget()
                    .pos(105, 29)
                    .size(24)
                    .setEnabledIf(w -> get(OPENED) == 0));
            p.child(centerLabel(6, 57, 221, 15, WHITE, () -> tr("empty")).setEnabledIf(w -> get(OPENED) == 0));
            p.child(centerLabel(6, 73, 221, 16, GRAY, () -> tr("issueHelp")).setEnabledIf(w -> get(OPENED) == 0));
            p.child(
                button(0, 108, 77, 21, "claim", MINT, () -> send(CLAIM, 0))
                    .setEnabledIf(w -> get(OPENED) != 0 && get(CLAIMED) == 0));
            p.child(
                centerLabel(0, 108, 77, 21, MINT, () -> tr(get(CLAIMED) != 0 ? "claimed" : "notIssued"))
                    .background(solid(FIELD))
                    .setEnabledIf(w -> get(CLAIMED) != 0 || get(OPENED) == 0));
            p.child(label(80, 103, 153, 31, WHITE, this::supportMessage));
            for (int i = 0; i < 5; i++) {
                int subject = i;
                p.child(
                    button(() -> subjectName(subject), GRAY, () -> ticketSubject = subject).pos(i * 47, 140)
                        .size(45, 24)
                        .setEnabledIf(w -> get(SERVICE) == 1 && ticketSubject < 0));
            }
            p.child(
                button(0, 140, 77, 24, "back", GRAY, () -> ticketSubject = -1)
                    .setEnabledIf(w -> get(SERVICE) == 1 && ticketSubject >= 0));
            p.child(
                button(81, 140, 152, 24, "file", MINT, () -> send(FEEDBACK, ticketSubject + 1))
                    .setEnabledIf(w -> get(SERVICE) == 1 && ticketSubject >= 0));
            for (int rate = 1; rate <= 5; rate++) {
                int vote = rate;
                p.child(
                    button(() -> tr("rate." + vote), vote < 3 ? GRAY : MINT, () -> send(FEEDBACK, vote))
                        .pos((vote - 1) * 47, 140)
                        .size(45, 24)
                        .setEnabledIf(w -> get(SERVICE) == 2));
            }
            p.child(button(0, 140, 233, 24, "track", GRAY, () -> {
                switchTo(3);
                serviceUpgrades = true;
                select(IceServiceGuide.nextInBranch(view.upgrades(), 4));
                view.locate(selected);
            }).setEnabledIf(w -> get(SERVICE) == 0));
            return p;
        }

        private String subjectName(int subject) {
            return tr(subject == 4 ? "whole" : "branch." + subject);
        }

        private String supportMessage() {
            if (get(SERVICE) == 1 && ticketSubject >= 0) return tr("request", subjectName(ticketSubject));
            if (get(SERVICE) > 0) return tr("ticket." + get(SERVICE));
            if (has(UPGRADES, 35)) return tr("automatic");
            if (recorded(35)) return tr("returned");
            if (recorded(34)) return tr("assigned");
            if (recorded(33)) return tr("filed");
            return tr(get(COMPLETED) >= 18 ? "refused" : "warranty");
        }
    }
}
