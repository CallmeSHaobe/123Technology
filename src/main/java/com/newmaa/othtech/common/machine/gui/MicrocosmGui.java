package com.newmaa.othtech.common.machine.gui;

import static com.newmaa.othtech.common.machine.machineclass.microcosm.MicrocosmPlan.scientific;
import static com.newmaa.othtech.utils.OTHLocalization.format;
import static com.newmaa.othtech.utils.OTHLocalization.text;

import net.minecraft.client.Minecraft;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import com.cleanroommc.modularui.api.UpOrDown;
import com.cleanroommc.modularui.api.drawable.IDrawable;
import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.api.widget.Interactable;
import com.cleanroommc.modularui.drawable.GuiDraw;
import com.cleanroommc.modularui.factory.PosGuiData;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.screen.viewport.ModularGuiContext;
import com.cleanroommc.modularui.theme.WidgetThemeEntry;
import com.cleanroommc.modularui.utils.GlStateManager;
import com.cleanroommc.modularui.value.sync.IntSyncValue;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.value.sync.StringSyncValue;
import com.cleanroommc.modularui.widget.Widget;
import com.cleanroommc.modularui.widgets.SlotGroupWidget;
import com.google.gson.Gson;
import com.newmaa.othtech.common.machine.OTEMicrocosmCabinet;
import com.newmaa.othtech.common.machine.hatch.OTEMicrocosmCellBus;
import com.newmaa.othtech.common.machine.machineclass.microcosm.MicrocosmCycle.View;
import com.newmaa.othtech.common.machine.machineclass.microcosm.MicrocosmManifest;
import com.newmaa.othtech.common.machine.machineclass.microcosm.MicrocosmRenderMode;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.util.GTUtility;
import gregtech.common.modularui2.factory.GTBaseGuiBuilder;

public final class MicrocosmGui extends OTHMultiMachineGui<OTEMicrocosmCabinet> {

    private static final Gson JSON = new Gson();
    private static final int WIDTH = 420, HEIGHT = 236;

    public MicrocosmGui(OTEMicrocosmCabinet machine) {
        super(machine);
    }

    // One preview per window and physical slot. The client can only echo its version.
    private final class Preview {

        final int index;
        OTEMicrocosmCellBus bus;
        String key = "", payload = "";
        MicrocosmManifest manifest;
        long checked = Long.MIN_VALUE;
        int version;

        Preview(int index) {
            this.index = index;
        }

        String snapshot() {
            var tile = multiblock.getBaseMetaTileEntity();
            if (!tile.isServerSide()) return "";
            long now = tile.getTimer();
            if (checked != Long.MIN_VALUE && now - checked < 5) return payload;
            checked = now;
            var current = multiblock.displayBus(index);
            var fingerprint = current == null ? "" : current.viewKey() + multiblock.controlKey(index);
            if (current != bus || !key.equals(fingerprint)) {
                bus = current;
                key = fingerprint;
                version++;
                manifest = bus != null && bus.hasCell() ? bus.inspect() : null;
            }
            View v = new View();
            v.waitingForChunks = multiblock.waitingForChunks();
            if (bus != null) {
                v.version = version;
                v.state = "empty";
                multiblock.describe(index, v, manifest);
            }
            return payload = JSON.toJson(v);
        }

        void accept(PosGuiData data, String request) {
            String prefix = version + "/";
            if (bus == null || !request.startsWith(prefix)) return;
            multiblock.consoleAction(
                index,
                data.getPlayer(),
                bus,
                key,
                manifest == null ? "" : manifest.signature(),
                request.substring(prefix.length()));
        }
    }

    private static final int DETAIL_ROWS = 10, PAGE_SIZE = 2 * DETAIL_ROWS;
    private static final int PANEL_TOP = 45, PANEL_BOTTOM = 209, INVENTORY_RIGHT = 12;
    private static final String RENDER_ACTION = "mcc.toggleRendering";

    // Only the open page is synchronized. No client-supplied stack, amount or lock token.
    private static final class Detail {

        int index, page, pages;
        boolean remaining;
        String[] lines;
    }

    private final class Details {

        final Preview[] previews = new Preview[8];
        int index = -1, page;
        boolean remaining;
        long checked = Long.MIN_VALUE;
        String payload = "";

        void select(String request) {
            if ("close".equals(request)) index = -1;
            else if (request.matches("[0-7]/[01]/[0-9]{1,6}")) {
                index = request.charAt(0) - '0';
                remaining = request.charAt(2) == '1';
                page = Integer.parseInt(request.substring(4));
            } else return;
            checked = Long.MIN_VALUE;
        }

        String snapshot() {
            if (index < 0 || !multiblock.getBaseMetaTileEntity()
                .isServerSide()) return "";
            long now = multiblock.getBaseMetaTileEntity()
                .getTimer();
            if (checked != Long.MIN_VALUE && now - checked < 5) return payload;
            checked = now;
            Preview preview = previews[index];
            preview.snapshot();
            Detail d = new Detail();
            d.index = index;
            d.remaining = remaining;
            java.util.List<String> lines = preview.bus == null ? java.util.Collections.emptyList()
                : remaining ? multiblock.remaining(index)
                    : preview.manifest == null ? java.util.Collections.emptyList() : preview.manifest.checklist();
            d.pages = Math.max(1, (lines.size() + PAGE_SIZE - 1) / PAGE_SIZE);
            d.page = page = Math.min(page, d.pages - 1);
            int start = page * PAGE_SIZE;
            d.lines = lines.subList(start, Math.min(start + PAGE_SIZE, lines.size()))
                .toArray(new String[0]);
            for (int i = 0; i < d.lines.length; i++) {
                String line = d.lines[i];
                if (line.length() > 200) d.lines[i] = line.substring(0, 199) + "…";
            }
            return payload = JSON.toJson(d);
        }
    }

    @Override
    public ModularPanel build(PosGuiData data, PanelSyncManager sync, UISettings settings) {
        setMachineModeIcons();
        registerSyncValues(sync);
        int width = multiblock.getBaseMetaTileEntity()
            .isClientSide() ? clientWidth() : WIDTH;
        Board board = new Board(width, sync);
        board.renderMode = new IntSyncValue(multiblock::renderMode);
        sync.syncValue("mcc.renderMode", board.renderMode);
        sync.registerServerSyncedAction(
            RENDER_ACTION,
            buf -> multiblock.toggleRendering(data.getPlayer(), buf.readBoolean(), buf.readBoolean()));
        Details details = new Details();
        board.details = new StringSyncValue(details::snapshot);
        board.query = new StringSyncValue(() -> "", details::select);
        sync.syncValue("mcc.details", board.details);
        sync.syncValue("mcc.query", board.query.allowC2S());
        for (int i = 0; i < 8; i++) {
            Preview preview = details.previews[i] = new Preview(i);
            board.rows[i] = new StringSyncValue(preview::snapshot);
            board.actions[i] = new StringSyncValue(() -> "", value -> preview.accept(data, value));
            sync.syncValue("mcc.row" + i, board.rows[i]);
            sync.syncValue("mcc.action" + i, board.actions[i].allowC2S());
        }
        ModularPanel panel = new GTBaseGuiBuilder(multiblock, data, sync, settings).setWidth(width)
            .setHeight(HEIGHT)
            .doesAddTitle(false)
            .doesAddGregTechLogo(false)
            .doesBindPlayerInventory(false)
            .build()
            .background(IDrawable.EMPTY)
            .disableHoverThemeBackground(true);
        initPanelMap(panel, sync);
        panel.child(board.size(width, HEIGHT));
        panel.child(
            SlotGroupWidget.playerInventory(HEIGHT - PANEL_BOTTOM + 2, false)
                .right(INVENTORY_RIGHT)
                .setEnabledIf(w -> board.page == Page.CABINET));
        panel.child(createPowerSwitchButton().pos(width - 44, 2));
        panel.child(
            new com.cleanroommc.modularui.widget.ParentWidget<>().size(18)
                .pos(width - 24, 2)
                .child(createStructureUpdateButton(sync)));
        panel.child(
            new com.cleanroommc.modularui.widget.ParentWidget<>().pos(14, 68)
                .size(width - 32, 118)
                .child(createStructureErrorWidget(sync))
                .setEnabledIf(w -> board.page == Page.PORTS && board.offline() && !board.waitingForChunks()));
        return panel;
    }

    @SideOnly(Side.CLIENT)
    private static int clientWidth() {
        var mc = Minecraft.getMinecraft();
        return Math.min(
            WIDTH,
            new net.minecraft.client.gui.ScaledResolution(mc, mc.displayWidth, mc.displayHeight).getScaledWidth() - 4);
    }

    private enum Page {

        OVERVIEW("overview"),
        CABINET("control"),
        PORTS("ports"),
        DETAILS("details");

        final String key;

        Page(String name) {
            key = "ote.mcc.gui." + name;
        }
    }

    private static final class Board extends Widget<Board> implements Interactable {

        final StringSyncValue[] rows = new StringSyncValue[8], actions = new StringSyncValue[8];
        final View[] views = new View[8];
        final String[] raw = new String[8];
        private static final int MINT = 0x7cead9, WHITE = 0xe7efff, GRAY = 0xabbad2, GOLD = 0xffc880;
        private static final int CARDS_Y = 102, ROW = 32, GRID_Y = 75;
        private static final String[] FLUIDS = { "star", "black", "white", "universium" };
        final String[] rates = new String[4];
        String total = "", average = "";
        int running;
        private static final int FOOT_Y = 212, FOOT_H = 18, RIGHT_W = 170;
        private static final int RENDER_W = 66, STYLE_W = 50;
        final int width, rightX, socketX, renderX;
        final PanelSyncManager sync;
        IntSyncValue renderMode;
        int selected;
        StringSyncValue details, query;
        Detail detail;
        String rawDetail = "";
        boolean remaining;

        private void requestPage(int number) {
            query.setStringValue(selected + "/" + (remaining ? 1 : 0) + "/" + number, false, true);
        }

        private static final Page[] PAGES = Page.values();
        private static final int PORT_Y = 82, PORT_ROW = 18;
        private static final String[] HEADERS = { "number", "bus", "upper", "lower", "items", "fluid" };
        Page page = Page.OVERVIEW;
        String hint = "";

        Board(int width, PanelSyncManager sync) {
            this.width = width;
            this.sync = sync;
            rightX = width - 8 - RIGHT_W;
            socketX = rightX + 5;
            renderX = width - 8 - STYLE_W - 2 - RENDER_W;
            tooltipDynamic(
                t -> { if (!hint.isEmpty()) for (String line : hint.split("\n")) t.addLine(IKey.str(line)); });
        }

        private int tabLeft(int index) {
            return 8 + (width - 13) * index / PAGES.length;
        }

        private boolean waitingForChunks() {
            return views[0] != null && views[0].waitingForChunks;
        }

        private boolean offline() {
            for (View v : views) if (v != null && !"offline".equals(v.state)) return false;
            return true;
        }

        // Share the footer geometry between drawing and hit testing, including narrow windows.
        private int cabinetX(int index) {
            return 8 + (rightX - 10) * index / views.length;
        }

        private int actionX(int index) {
            return rightX + (RIGHT_W + 2) * index / 3;
        }

        private boolean currentDetail() {
            return detail != null && detail.index == selected && detail.remaining == remaining;
        }

        @Override
        public boolean onMouseScroll(UpOrDown direction, int amount) {
            if (page != Page.DETAILS || !currentDetail() || detail.pages < 2) return false;
            int next = detail.page + (direction.isUp() ? -1 : 1);
            if (next >= 0 && next < detail.pages) requestPage(next);
            return true;
        }

        @Override
        public Result onMousePressed(int button) {
            if (button != 0) return Result.IGNORE;
            int x = getContext().getMouseX(), y = getContext().getMouseY();
            if (y >= 24 && y < 41) {
                for (Page tab : PAGES) {
                    int left = tabLeft(tab.ordinal()), right = tabLeft(tab.ordinal() + 1) - 3;
                    if (x < left || x >= right) continue;
                    if (tab == page) return Result.SUCCESS;
                    if (tab == Page.DETAILS) requestPage(0);
                    else if (page == Page.DETAILS) query.setStringValue("close", false, true);
                    page = tab;
                    return Result.SUCCESS;
                }
                return Result.IGNORE;
            }
            boolean footer = y >= FOOT_Y && y < FOOT_Y + FOOT_H;
            if (footer && (page == Page.CABINET || page == Page.DETAILS)) {
                for (int i = 0; i < views.length; i++) {
                    if (x < cabinetX(i) || x >= cabinetX(i + 1) - 2) continue;
                    selected = i;
                    if (page == Page.DETAILS) requestPage(0);
                    return Result.SUCCESS;
                }
            }
            if (page == Page.DETAILS) {
                if (y >= 46 && y < 64 && x >= 8 && x < width - 8) {
                    if (x >= width / 2 - 1 && x < width / 2 + 1) return Result.IGNORE;
                    remaining = x >= width / 2;
                    requestPage(0);
                    return Result.SUCCESS;
                }
                if (currentDetail() && detail.pages > 1 && x >= width - 16 && x < width - 8 && y >= 67 && y < 207) {
                    requestPage(Math.round((y - 67) * (detail.pages - 1) / 139f));
                    return Result.SUCCESS;
                }
                return Result.IGNORE;
            }
            if (page == Page.PORTS) {
                if (offline() || x < 8 || x >= width - 8 || y < PORT_Y || y >= PORT_Y + 8 * PORT_ROW)
                    return Result.IGNORE;
                selected = (y - PORT_Y) / PORT_ROW;
                page = Page.CABINET;
                return Result.SUCCESS;
            }
            if (page == Page.OVERVIEW) {
                if (y >= 45 && y < 61 && x >= renderX && x < width - 8) {
                    boolean style = x >= width - 8 - STYLE_W;
                    if (!style && x >= renderX + RENDER_W) return Result.IGNORE;
                    var mode = MicrocosmRenderMode.fromId(renderMode.getIntValue());
                    sync.callSyncedAction(
                        RENDER_ACTION,
                        buf -> buf.writeBoolean(style)
                            .writeBoolean(style ? mode.custom : mode.enabled));
                    return Result.SUCCESS;
                }
                int col = x < width / 2 ? 0 : 1;
                if (x < 8 + col * (width / 2 - 6) || x >= (col + 1) * (width / 2 - 6) + 4
                    || y < CARDS_Y
                    || y >= CARDS_Y + ROW * 4
                    || (y - CARDS_Y) % ROW >= 30) return Result.IGNORE;
                selected = (y - CARDS_Y) / ROW + col * 4;
                page = Page.CABINET;
                return Result.SUCCESS;
            }
            View v = views[selected];
            if (v == null || v.release || "changed".equals(v.state)) return Result.IGNORE;
            String action = null;
            int dx = x - socketX;
            if (!v.locked && dx >= 0 && dx < 24 && y >= 47 && y < 71 && !"offline".equals(v.state)) action = "cell";
            if (v.configurable && v.ready && v.circuit > 0 && dx >= 0 && dx < 160 && y >= GRID_Y && y < GRID_Y + 54) {
                int level = 1 + dx / 20 + 8 * ((y - GRID_Y) / 18);
                if (level != v.circuit) action = "oc" + level;
            }
            if (footer && v.present) {
                int part = 0;
                while (part < 3 && x >= actionX(part + 1)) part++;
                if (part == 3 || x < actionX(part) || x >= actionX(part + 1) - 2) return Result.IGNORE;
                if (part == 0 && v.locked) action = "release";
                if (part == 1 && v.configurable && v.ready) action = v.circuit > 0 ? "oc0" : "oc1";
                if (part == 2 && v.ready) {
                    if (!v.locked) action = "lock";
                    else if (v.configurable) action = "start";
                }
            }
            if (action == null) return Result.IGNORE;
            actions[selected].setStringValue(v.version + "/" + action, false, true);
            return Result.SUCCESS;
        }

        // A batch pays once, up front. Show both that commitment and the mean draw over its duration.
        private void totals() {
            double cost = 0, perTick = 0;
            double[] output = new double[4];
            running = 0;
            for (View v : views) {
                if (!"running".equals(v.state) || v.duration <= 0) continue;
                running++;
                cost += v.cost;
                perTick += v.cost / v.cycleTicks();
                for (int i = 0; i < output.length; i++) output[i] += v.perSecond(i);
            }
            total = scientific(cost);
            average = scientific(perTick);
            for (int i = 0; i < output.length; i++) rates[i] = scientific(output[i]);
        }

        @SideOnly(Side.CLIENT)
        private void box(int x, int y, int w, int h, int color) {
            GuiDraw.drawRect(x, y, w, h, color | 0xff000000);
        }

        @SideOnly(Side.CLIENT)
        private void line(int x, int y, String value, int color, int width) {
            var font = Minecraft.getMinecraft().fontRenderer;
            if (font.getStringWidth(value) > width) {
                if (getContext().getMouseY() >= y - 1 && getContext().getMouseY() < y + 10
                    && getContext().getMouseX() >= x
                    && getContext().getMouseX() < x + width) hint = value;
                value = font.trimStringToWidth(value, width - 7) + "…";
            }
            GuiDraw.drawText(value, x, y, 1f, color | 0xff000000, false);
            GlStateManager.color(1, 1, 1, 1);
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void draw(ModularGuiContext context, WidgetThemeEntry<?> theme) {
            hint = "";
            box(0, 0, width, HEIGHT, 0x40758b);
            box(1, 1, width - 2, HEIGHT - 2, 0x081320);
            box(2, 2, width - 4, 19, 0x132b40);
            for (int i = 0; i < 3; i++) box(8 + i * 4, 12 - i * 3, 2, 4 + i * 3, MINT);
            line(25, 7, text("ote.tn.mcc"), WHITE, width - 160);
            boolean changed = total.isEmpty();
            for (int i = 0; i < 8; i++) {
                String value = rows[i].getStringValue();
                if (value != null && !value.isEmpty() && !value.equals(raw[i])) {
                    changed = true;
                    raw[i] = value;
                    views[i] = JSON.fromJson(value, View.class);
                }
                if (views[i] == null) views[i] = new View();
            }
            if (changed) totals();
            String active = format("ote.mcc.gui.active", running);
            int label = Minecraft.getMinecraft().fontRenderer.getStringWidth(active);
            int counter = width - 52 - label;
            if (width >= 380) {
                for (int i = 0; i < views.length; i++) {
                    box(counter - 46 + i * 5, 7, 3, 8, "running".equals(views[i].state) ? MINT : 0x375369);
                }
            }
            line(counter, 7, active, MINT, label);
            for (Page tab : PAGES) {
                int left = tabLeft(tab.ordinal()), right = tabLeft(tab.ordinal() + 1) - 3;
                boolean current = page == tab;
                button(left, 24, right - left, 17, text(tab.key), current ? MINT : GRAY);
            }
            if (page == Page.CABINET || page == Page.DETAILS) {
                for (int i = 0; i < views.length; i++) {
                    int x = cabinetX(i), w = cabinetX(i + 1) - x - 2;
                    button(x, FOOT_Y, w, FOOT_H, String.valueOf(i + 1), i == selected ? MINT : GRAY);
                    if (hover(x, FOOT_Y, w, FOOT_H)) hint = format("ote.mcc.gui.open", i + 1);
                }
            }
            switch (page) {
                case OVERVIEW -> {
                    summary();
                    for (int i = 0; i < 8; i++) card(i, views[i]);
                }
                case CABINET -> control(views[selected]);
                case PORTS -> ports();
                case DETAILS -> details();
            }
        }

        @SideOnly(Side.CLIENT)
        private boolean hover(int x, int y, int w, int h) {
            int mx = getContext().getMouseX(), my = getContext().getMouseY();
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }

        @SideOnly(Side.CLIENT)
        private void button(int x, int y, int w, int h, String label, int color) {
            box(x, y, w, h, hover(x, y, w, h) ? 0x285069 : color == MINT ? 0x184350 : 0x192f44);
            box(x, y + h - 1, w, 1, color);
            int pad = Math.max(4, (w - Minecraft.getMinecraft().fontRenderer.getStringWidth(label)) / 2);
            line(x + pad, y + (h - 8) / 2, label, color, w - pad - 3);
        }

        private static int accent(View v) {
            if (v.release && !"frozen".equals(v.state)) return GOLD;
            return switch (v.state) {
                case "running" -> MINT;
                case "changed", "frozen", "unreadable" -> 0xff8592;
                case "empty", "offline" -> GRAY;
                case "standby", "unlocked", "idle" -> 0x80caff;
                default -> GOLD;
            };
        }

        @SideOnly(Side.CLIENT)
        private void bar(int x, int y, int w, View v) {
            box(x, y, w, 3, 0x304259);
            if (v.duration > 0 && v.progress > 0)
                box(x, y, (int) Math.min(w, (long) w * v.progress / v.duration), 3, accent(v));
        }

        @SideOnly(Side.CLIENT)
        private void network(int x, int y, View v) {
            line(x, y, "ME", GRAY, 17);
            for (int slot = 0; slot < 2; slot++) {
                int left = x + 17 + 14 * slot;
                boolean online = (v.networkMask & (1 << slot)) != 0;
                box(left, y - 1, 12, 10, online ? 0x126050 : 0x354158);
                line(left + 3, y, String.valueOf(slot + 1), online ? MINT : GRAY, 8);
            }
            if (hover(x, y, 46, 10)) hint = text("ote.mcc.gui.network");
        }

        // Lend spare space to longer names or tier breakdowns, keeping at least a third for each column.
        @SideOnly(Side.CLIENT)
        private int firstColumnWidth(int available) {
            if (detail.lines.length <= DETAIL_ROWS) return (available - 4) / 2;
            var font = Minecraft.getMinecraft().fontRenderer;
            int span = available - 4, left = span / 3, right = span / 3;
            for (int i = 0; i < detail.lines.length; i++) {
                int need = font.getStringWidth(detail.lines[i]) + 8;
                if (i < DETAIL_ROWS) left = Math.max(left, need);
                else right = Math.max(right, need);
            }
            int half = span / 2;
            if (left > half && right < half) return Math.min(left, span - right);
            if (right > half && left < half) return Math.max(left, span - right);
            return half;
        }

        @SideOnly(Side.CLIENT)
        private void details() {
            int half = width / 2;
            button(8, 46, half - 9, 18, text("ote.mcc.gui.manifest"), remaining ? GRAY : MINT);
            button(half + 1, 46, width - half - 9, 18, text("ote.mcc.gui.pending"), remaining ? MINT : GRAY);
            String value = details.getStringValue();
            if (value != null && !value.equals(rawDetail)) {
                rawDetail = value;
                detail = value.isEmpty() ? null : JSON.fromJson(value, Detail.class);
            }
            if (!currentDetail()) return;
            boolean overflow = detail.pages > 1;
            int available = width - 16 - (overflow ? 10 : 0);
            int firstWidth = firstColumnWidth(available);
            for (int i = 0; i < PAGE_SIZE; i++) {
                int top = 67 + i % DETAIL_ROWS * 14;
                int left = i < DETAIL_ROWS ? 8 : 12 + firstWidth;
                int columnWidth = i < DETAIL_ROWS ? firstWidth : available - firstWidth - 4;
                box(left, top, columnWidth, 13, i % 2 == 0 ? 0x142d42 : 0x102336);
                if (i < detail.lines.length) line(left + 4, top + 2, detail.lines[i], WHITE, columnWidth - 8);
            }
            String state = views[selected].state;
            String status = "0" + (selected + 1) + "  " + text("ote.mcc.gui." + state);
            if ("empty".equals(state)) status += "  " + text("ote.mcc.gui.waiting");
            else if (remaining && detail.lines.length == 0 && !"offline".equals(state))
                status += "  " + text("ote.mcc.gui.clear");
            line(rightX + 3, FOOT_Y + 5, status, WHITE, overflow ? 78 : RIGHT_W - 6);
            if (overflow) {
                int height = Math.max(6, 140 / detail.pages);
                box(width - 16, 67, 8, 140, 0x192f44);
                box(width - 16, 67 + (140 - height) * detail.page / (detail.pages - 1), 8, height, MINT);
                line(rightX + 84, FOOT_Y + 5, format("ote.mcc.gui.scroll", detail.page + 1, detail.pages), MINT, 86);
            }
        }

        // ===================== Cabinet port inspection =====================

        @SideOnly(Side.CLIENT)
        private void portLabel(int column, int y, String value, int color) {
            int left = column == 0 ? 8 : 35 + (width - 43) * (column - 1) / 5;
            int right = 35 + (width - 43) * column / 5;
            int pad = Math.max(2, (right - left - Minecraft.getMinecraft().fontRenderer.getStringWidth(value)) / 2);
            line(left + pad, y, value, color, right - left - pad - 1);
        }

        @SideOnly(Side.CLIENT)
        private void port(int column, int y, boolean installed, boolean online, boolean occupied) {
            String status = !installed ? "absent"
                : column == 1 ? (occupied ? "present" : "empty")
                    : column <= 3 ? (online ? "online" : "disconnected") : "installed";
            int color = !installed ? (occupied ? GOLD : GRAY) : !online ? 0xff8592 : MINT;
            portLabel(column, y, text("ote.mcc.gui." + status), color);
        }

        @SideOnly(Side.CLIENT)
        private void ports() {
            box(8, 45, width - 16, 16, 0x18394a);
            if (offline()) {
                boolean unloaded = waitingForChunks();
                line(14, 49, text("ote.mcc.gui." + (unloaded ? "chunks" : "recheck")), GOLD, width - 28);
                if (unloaded) line(14, 68, text("ote.mcc.gui.load"), WHITE, width - 28);
                return;
            }
            int complete = 0, online = 0, inputs = 0;
            for (View v : views) {
                if (v.complete) complete++;
                online += Integer.bitCount(v.networkMask);
                if (v.firstInstalled) inputs++;
                if (v.secondInstalled) inputs++;
            }
            line(14, 49, format("ote.mcc.gui.equipped", complete), WHITE, width / 2 - 16);
            String connected = format("ote.mcc.gui.connected", online, inputs);
            int length = Minecraft.getMinecraft().fontRenderer.getStringWidth(connected);
            line(width - 14 - length, 49, connected, online < inputs ? GOLD : MINT, length);
            for (int col = 0; col < HEADERS.length; col++)
                portLabel(col, 68, text("ote.mcc.gui." + HEADERS[col]), GRAY);
            for (int i = 0; i < 8; i++) {
                View v = views[i];
                int top = PORT_Y + i * PORT_ROW, y = top + 4;
                boolean over = hover(8, top, width - 16, PORT_ROW);
                box(8, top, width - 16, PORT_ROW - 1, over ? 0x24475c : i % 2 == 0 ? 0x142d42 : 0x102336);
                portLabel(0, y, "0" + (i + 1), WHITE);
                if ("offline".equals(v.state)) {
                    line(40, y, text("ote.mcc.gui.offline"), GOLD, width - 54);
                    continue;
                }
                port(1, y, true, true, v.present);
                port(2, y, v.firstInstalled, (v.networkMask & 1) != 0, v.present);
                port(3, y, v.secondInstalled, (v.networkMask & 2) != 0, v.present);
                port(4, y, v.itemOutput, true, v.present);
                port(5, y, v.fluidOutput, true, v.present);
                if (over) hint = format("ote.mcc.gui.open", i + 1);
            }
        }

        @SideOnly(Side.CLIENT)
        private void summary() {
            int statWidth = (renderX - 10) / 2;
            box(8, 45, statWidth * 2, 16, 0x203445);
            box(8 + statWidth, 48, 1, 10, 0x40758b);
            String cost = format("ote.mcc.gui.total", total);
            String mean = format("ote.mcc.gui.mean", average);
            var font = Minecraft.getMinecraft().fontRenderer;
            float scale = Math
                .min(1f, (statWidth - 8f) / Math.max(font.getStringWidth(cost), font.getStringWidth(mean)));
            GuiDraw.drawText(cost, 12, 49, scale, GOLD | 0xff000000, false);
            GuiDraw.drawText(mean, 12 + statWidth, 49, scale, WHITE | 0xff000000, false);
            GlStateManager.color(1, 1, 1, 1);
            if (hover(8, 45, statWidth * 2, 16)) hint = text("ote.mcc.gui.powerHint");
            var mode = MicrocosmRenderMode.fromId(renderMode.getIntValue());
            button(
                renderX,
                45,
                RENDER_W,
                16,
                text(mode.enabled ? "ote.mcc.gui.renderOn" : "ote.mcc.gui.renderOff"),
                mode.enabled ? MINT : GRAY);
            button(
                width - 8 - STYLE_W,
                45,
                STYLE_W,
                16,
                text(mode.custom ? "ote.mcc.gui.render1" : "ote.mcc.gui.render0"),
                GOLD);
            if (hover(renderX, 45, RENDER_W, 16)) hint = text("ote.mcc.gui.renderHint");
            if (hover(width - 8 - STYLE_W, 45, STYLE_W, 16)) hint = text("ote.mcc.gui.styleHint");
            for (int i = 0; i < 4; i++) {
                int x = 8 + (width - 16) * i / 4;
                int size = (width - 16) * (i + 1) / 4 + 8 - x - 1;
                box(x, 63, size, 35, 0x112d3b);
                line(x + 4, 66, text("ote.mcc.gui." + FLUIDS[i]), GRAY, size - 6);
                int offset = Minecraft.getMinecraft().fontRenderer.getStringWidth(rates[i] + " ");
                boolean inline = offset + Minecraft.getMinecraft().fontRenderer.getStringWidth("mB/s") <= size - 6;
                line(x + 4, inline ? 81 : 78, rates[i], MINT, size - 6);
                int unitOffset = inline ? offset : 0;
                line(x + 4 + unitOffset, inline ? 81 : 88, "mB/s", GRAY, size - 6 - unitOffset);
                if (hover(x, 63, size, 35) && hint.isEmpty()) hint = text("ote.mcc.gui.rateHint");
            }
        }

        @SideOnly(Side.CLIENT)
        private void card(int i, View v) {
            int w = width / 2 - 10, x = 8 + i / 4 * (w + 4), y = CARDS_Y + i % 4 * ROW;
            int color = accent(v);
            box(x, y, w, 30, hover(x, y, w, 30) ? 0x20435a : 0x12263a);
            box(x, y, 2, 30, color);
            line(x + 6, y + 4, "0" + (i + 1), color, 16);
            line(x + 23, y + 4, v.planet.isEmpty() ? text("ote.mcc.gui." + v.state) : v.planet, WHITE, w - 77);
            network(x + w - 50, y + 4, v);
            String state = v.release && !"frozen".equals(v.state) ? text("ote.mcc.releasing")
                : text("ote.mcc.gui." + v.state);
            if (!v.present && "empty".equals(v.state))
                state = text(v.complete ? "ote.mcc.complete" : "ote.mcc.incomplete");
            line(x + 6, y + 16, state, color, v.ready && !v.release ? w - 74 : w - 10);
            if (v.ready && !v.release) line(x + w - 66, y + 16, "OC" + v.circuit + "  " + remaining(v), GRAY, 64);
            bar(x + 2, y + 27, w - 2, v);
        }

        private static String remaining(View v) {
            return Math.max(0, (v.duration - (long) v.progress + 19) / 20) + "s";
        }

        @SideOnly(Side.CLIENT)
        private void socket(View v) {
            int x = socketX;
            box(rightX, PANEL_TOP, RIGHT_W, FOOT_Y + FOOT_H - PANEL_TOP, 0x11273b);
            int accent = v.locked ? GOLD : hover(x, 47, 24, 24) ? WHITE : MINT;
            box(x, 47, 24, 24, accent);
            box(x + 1, 48, 22, 22, 0x081320);
            Item item = v.icon.isEmpty() ? null : (Item) Item.itemRegistry.getObject(v.icon);
            if (item != null && v.present)
                GuiDraw.drawItem(new ItemStack(item), x + 4, 51, 16, 16, getContext().getCurrentDrawingZ());
            else line(x + 9, 55, "+", accent, 10);
            line(
                x + 30,
                49,
                text("ote.mcc.gui." + (v.locked ? "locked" : v.present ? "pickup" : "insert")),
                accent,
                108);
            line(
                x + 30,
                61,
                v.circuit > 0 ? format("ote.mcc.gui.virtual", v.circuit) : text("ote.mcc.gui.ocOff"),
                GRAY,
                108);
            if (v.circuit > 0) GuiDraw.drawItem(
                GTUtility.getIntegratedCircuit(v.circuit),
                x + 142,
                51,
                16,
                16,
                getContext().getCurrentDrawingZ());
            if (hover(x, 47, 24, 24))
                hint = text(v.locked ? "ote.mcc.gui.locked" : v.present ? "ote.mcc.gui.pickup" : "ote.tt.mcc.bus.0");
            if (v.configurable && v.ready && v.circuit > 0) {
                for (int n = 0; n < 24; n++) {
                    int left = x + n % 8 * 20, top = GRID_Y + n / 8 * 18;
                    boolean active = n + 1 == v.circuit;
                    box(left, top, 19, 16, active ? 0x217065 : hover(left, top, 19, 16) ? 0x345775 : 0x1b374d);
                    line(left + (n < 9 ? 7 : 4), top + 4, String.valueOf(n + 1), active ? WHITE : GRAY, 14);
                }
            } else {
                String key = !v.present ? "slotHint" : !v.locked ? "lockHint" : v.configurable ? "ocHint" : "fixed";
                line(x + 2, 83, text("ote.mcc.gui." + key), GRAY, 157);
                line(x + 2, 113, text("ote.mcc.gui.inventory"), MINT, 157);
            }
        }

        @SideOnly(Side.CLIENT)
        private void control(View v) {
            socket(v);
            int w = rightX - 12, span = w - 12;
            box(8, PANEL_TOP, w, PANEL_BOTTOM - PANEL_TOP, 0x102336);
            box(8, PANEL_TOP, w, 17, 0x1b394f);
            line(14, 50, "0" + (selected + 1) + "  " + text("ote.mcc.gui." + v.state), accent(v), w - 57);
            network(8 + w - 49, 50, v);
            if (!v.present) {
                String message = text("ote.mcc.gui.waiting");
                int padding = Math.max(0, (span - Minecraft.getMinecraft().fontRenderer.getStringWidth(message)) / 2);
                line(14 + padding, 130, message, GRAY, span);
                return;
            }
            line(14, 67, (v.debug ? "§dT" + v.planetTier + " §r" : "") + v.planet + "  #" + v.batch, WHITE, span);
            if (v.ready) {
                line(14, 79, format("ote.mcc.gui.fields", v.a, v.c, v.s, v.arrays, v.circuit), GRAY, span);
                line(
                    14,
                    91,
                    "×" + v.parallels + "   " + Math.round(v.probability * 10000) / 100.0 + "%   " + remaining(v),
                    WHITE,
                    span);
                bar(14, 102, span, v);
                line(14, 109, (v.needSecond > 0 ? "H₂ " : "RSM ") + v.first + "/" + v.needFirst + " mB", MINT, span);
                if (v.needSecond > 0) line(14, 120, "He " + v.second + "/" + v.needSecond + " mB", MINT, span);
                line(14, 133, format("ote.mcc.gui.debit", scientific(v.cost)), GOLD, span);
                line(14, 145, format("ote.mcc.gui.credit", scientific(v.refund)), MINT, span);
                line(14, 157, v.progress + " / " + v.duration + " t", GRAY, span);
            }
            if (!v.error.isEmpty()) line(14, 170, v.error, GOLD, span);
            else if ("output".equals(v.state)) {
                line(
                    14,
                    168,
                    format("ote.mcc.gui.left", v.successes, v.parallels, v.itemTypes, v.fluidTypes),
                    GOLD,
                    span);
                int y = 178;
                for (String row : v.pending.split("\n")) if (!row.isEmpty()) {
                    line(14, y, row, WHITE, span);
                    y += 10;
                }
            } else if (v.configurable) line(14, 183, text("ote.mcc.gui.ocHint"), GRAY, span);
            if (v.release) {
                line(rightX + 3, FOOT_Y + 5, text("ote.mcc.releasing"), GOLD, RIGHT_W - 6);
                return;
            }
            if ("changed".equals(v.state)) return;
            if (v.locked) actionButton(0, "unlock", GOLD);
            if (!v.ready) return;
            if (v.configurable) actionButton(1, v.circuit > 0 ? "ocOn" : "ocOff", v.circuit > 0 ? MINT : WHITE);
            if (!v.locked || v.configurable) actionButton(2, v.locked ? "start" : "lock", MINT);
        }

        @SideOnly(Side.CLIENT)
        private void actionButton(int index, String key, int color) {
            int x = actionX(index), w = actionX(index + 1) - x - 2;
            String label = text("ote.mcc.gui." + key);
            String display = Minecraft.getMinecraft().fontRenderer.getStringWidth(label) > w - 7
                ? text("ote.mcc.gui.short." + key)
                : label;
            button(x, FOOT_Y, w, FOOT_H, display, color);
            if (hover(x, FOOT_Y, w, FOOT_H)) hint = label;
        }
    }
}
