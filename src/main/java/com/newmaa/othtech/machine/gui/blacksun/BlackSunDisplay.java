package com.newmaa.othtech.machine.gui.blacksun;

import static com.newmaa.othtech.common.blocks.fluids.BlackSunFluids.*;
import static com.newmaa.othtech.machine.machineclass.blacksun.BlackSunMath.*;
import static gregtech.api.modularui2.GTGuiTextures.*;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.function.IntConsumer;

import net.minecraft.client.Minecraft;
import net.minecraft.util.StatCollector;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.cleanroommc.modularui.drawable.GuiDraw;
import com.cleanroommc.modularui.drawable.UITexture;
import com.cleanroommc.modularui.utils.GlStateManager;
import com.newmaa.othtech.machine.gui.blacksun.BlackSunBoard.Region;
import com.newmaa.othtech.machine.machineclass.blacksun.BlackSunConsole;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** The readout, selectors, editor and GT diagnostics share the same 190 x 94 terminal. */
@SideOnly(Side.CLIENT)
final class BlackSunDisplay {

    private static final UITexture PANEL = UITexture.fullImage("123technology", "gui/blacksun/terminal");
    private static final int WHITE = 0xf2f1ee, GRAY = 0xbabec8, AMBER = 0xffbc73, MINT = 0x99e6bc, RED = 0xff927e;
    private static final int FIELD = 0x11151e, EDGE = 0x535460;
    private static final int TOP = 103, BOTTOM = 127, PAGE_SIZE = 24;
    private static final String[] TIERS = { "UMV", "UXV", "MAX" };
    private static final NumberFormat FORMAT = NumberFormat.getNumberInstance(Locale.US);
    private final BlackSunBoard b;
    private final BlackSunConsole.State s;
    private final int[] cfg;
    private final int kind;
    private final String tier;

    BlackSunDisplay(BlackSunBoard board, BlackSunConsole.State state) {
        b = board;
        s = state;
        kind = b.kind;
        cfg = s.settings;
        tier = TIERS[s.tier];
    }

    private static String tr(String key) {
        return StatCollector.translateToLocal("oth.blacksun." + key);
    }

    private static String ui(String key) {
        return tr("gui." + key);
    }

    private static String num(long n) {
        return FORMAT.format(n);
    }

    private static String litres(long n) {
        return num(n) + " L";
    }

    private static String rate(long n) {
        return litres(n) + "/s";
    }

    private static String points(long half) {
        return num(half / 2) + (half % 2 == 0 ? "" : ".5") + " V";
    }

    private static String name(Fluid fluid) {
        return fluid == null ? tr("none") : fluid.getLocalizedName(new FluidStack(fluid, 1));
    }

    private static String name(String id) {
        return name(FluidRegistry.getFluid(id));
    }

    private static int clamp(int value, int high) {
        return Math.max(0, Math.min(value, high));
    }

    private String setting(int key) {
        return tr("setting." + kind + "." + key);
    }

    private static void rect(int x, int y, int w, int h, int color) {
        GuiDraw.drawRect(x, y, w, h, 0xff000000 | color);
    }

    private static void border(int x, int y, int w, int h, int color) {
        rect(x, y, w, 1, color);
        rect(x, y + h - 1, w, 1, color);
        rect(x, y, 1, h, color);
        rect(x + w - 1, y, 1, h, color);
    }

    static void highlight(Region r) {
        GuiDraw.drawRect(r.x, r.y, r.w, r.h, 0x22ffffff);
    }

    private static int width(String value) {
        return Minecraft.getMinecraft().fontRenderer.getStringWidth(value);
    }

    private static String fit(String value, int space) {
        if (width(value) <= space) return value;
        int available = space - width("…");
        if (available < 0) return "";
        return Minecraft.getMinecraft().fontRenderer.trimStringToWidth(value, available) + "…";
    }

    private static void text(int x, int y, String value, int color, int space, float align) {
        if (value == null || value.isEmpty()) return;
        // Match the GT terminal's TextWidget. A changing value must never resize the font.
        var font = Minecraft.getMinecraft().fontRenderer;
        value = fit(value, space);
        int left = x - Math.round(align * width(value));
        GuiDraw.drawText(value, left, y - font.FONT_HEIGHT / 2, 1f, color | 0xff000000, false);
        GlStateManager.color(1, 1, 1, 1);
    }

    private static void mid(int x, int y, String value, int color, int width) {
        text(x, y, value, color, width, .5f);
    }

    private static void fluid(int x, int y, Fluid f) {
        if (f != null) GuiDraw.drawFluidTexture(new FluidStack(f, 1), x, y, 16, 16, 0);
    }

    private static void slot(int x, int y, Fluid f, boolean selected, boolean locked) {
        SLOT_FLUID_STANDARD.draw(x, y, 18, 18);
        fluid(x + 1, y + 1, f);
        if (selected) border(x - 1, y - 1, 20, 20, AMBER);
        if (locked) {
            GuiDraw.drawRect(x, y, 18, 18, 0x9905080c);
            rect(x + 9, y + 8, 9, 10, 0xf0c77a);
            OVERLAY_BUTTON_LOCKED.draw(x, y, 18, 18);
        }
    }

    private static void field(int x, int y, int w, String value, boolean active) {
        rect(x, y, w, 18, FIELD);
        border(x, y, w, 18, active ? AMBER : EDGE);
        mid(x + w / 2, y + 9, value, WHITE, w - 2);
    }

    private static void button(int x, int y, UITexture icon, boolean selected) {
        (selected ? BUTTON_STANDARD_PRESSED : BUTTON_STANDARD).draw(x, y, 18, 18);
        if (icon != null) icon.draw(x + 1, y + 1, 16, 16);
        if (selected) border(x - 1, y - 1, 20, 20, AMBER);
    }

    private void key(int x, int y, UITexture icon, boolean selected, String tip, Runnable action) {
        button(x, y, icon, selected);
        b.region(x, y, 18, 18, tip, action);
    }

    private void step(int x, int w, int id, int max, boolean wrap, String tip) {
        IntConsumer change = d -> b.send(id, wrap ? Math.floorMod(cfg[id] + d, max + 1) : clamp(cfg[id] + d, max));
        b.region(x, TOP, w, 18, tip + "\n" + ui("step"), () -> change.accept(1))
            .adjust(change)
            .reset(() -> change.accept(-1));
    }

    private Region slider(int x, int y, int spacing, int id, int value, int max, String tip, boolean locked) {
        int w = spacing * max;
        rect(x, y + 7, w, 4, FIELD);
        if (value > 0) rect(x, y + 8, value * spacing, 2, locked ? GRAY : AMBER);
        rect(x + value * spacing - 2, y + 4, 4, 10, locked ? EDGE : WHITE);
        Region r = b.region(x - 3, y, w + 6, 18, tip, null);
        if (!locked) r.drag((mx, my) -> b.send(id, clamp(Math.round((mx - x) / (float) spacing), max)))
            .adjust(d -> b.send(id, clamp(value + d, max)));
        return r;
    }

    private boolean reading() {
        return !b.diagnostics && b.picker < 0 && !b.editing();
    }

    private void line(int i, String label, String value, int color) {
        line(i, label, value, color, label + "  " + value);
    }

    private void line(int i, String label, String value, int color, String tip) {
        int y = 28 + i * 12;
        int left = Math.min(width(label), Math.max(72, 171 - width(value)));
        text(10, y, label, GRAY, left, 0);
        text(188, y, value, color, 171 - left, 1);
        b.region(6, y - 6, 186, 12, tip, null);
    }

    private Region drawer(String title) {
        Region background = b.region(4, 4, 190, 94, "", null);
        text(10, 13, title, AMBER, 154, 0);
        OVERLAY_BUTTON_CROSS.draw(173, 7, 14, 14);
        b.region(172, 6, 16, 16, ui("close"), () -> b.picker = -1);
        return background;
    }

    void render() {
        if (kind == 2 && b.picker > s.tier) b.picker = -1;
        GlStateManager.color(1, 1, 1, 1);
        PANEL.draw(0, 0, BlackSunBoard.WIDTH, BlackSunBoard.HEIGHT);
        if (reading()) summary();
        switch (kind) {
            case 0 -> siphon();
            case 1 -> breeder();
            case 2 -> annihilator();
            case 3 -> polarizer();
        }
        if (kind != 2) {
            int level = cfg[0];
            String cap = level == 0 ? tr("unlimited") : "10^" + (11 + level) + " EU/t";
            button(142, TOP, OVERLAY_BUTTON_EMIT_ENERGY, level > 0);
            step(142, 18, 0, 10, false, tr("limit") + "  " + cap);
        }
        if (b.editing()) {
            b.lockSettings();
            GuiDraw.drawRect(6, 101, 159, 46, 0x88101319);
            editor();
        }
        key(172, TOP, PICTURE_INFO, b.diagnostics, ui("report"), () -> {
            boolean show = !b.diagnostics;
            b.cancel();
            b.picker = -1;
            b.diagnostics = show;
        });
        key(
            172,
            BOTTOM,
            s.effects ? OVERLAY_BUTTON_LMA_ANIMATION_ON : OVERLAY_BUTTON_LMA_ANIMATION_OFF,
            s.effects,
            tr("effects") + "  " + tr(s.effects ? "on" : "off"),
            () -> b.send(9, s.effects ? 0 : 1));
    }

    private void summary() {
        rect(5, 81, 188, 1, 0x453535);
        String title = tr("machine." + kind);
        String status = !s.formed ? ui("structure") : !s.enabled && !s.paid ? ui("stopped") : tr("status." + s.status);
        String shortStatus = switch (s.status) {
            case "source", "sample", "blocked", "fuel", "occupied", "power", "tier", "seed", "ignite", "dimension", "paused", "target", "demand" -> ui(
                "state." + s.status);
            default -> status;
        };
        String state = s.formed && (s.enabled || s.paid) ? shortStatus : status;
        int right = Math.min(65, width(state));
        int space = 171 - right;
        text(10, 13, width(title) > space ? ui("title." + kind) : title, WHITE, space, 0);
        boolean running = s.running && s.enabled && s.formed;
        text(188, 13, state, running ? MINT : RED, right, 1);
        b.region(
            5,
            5,
            188,
            16,
            title + "  " + tier + "\n" + status + (s.backlog > 0 ? "\n" + tr("buffer") + "  " + litres(s.backlog) : ""),
            null);

        BigInteger power = new BigInteger(s.power);
        String flow = tr(kind == 2 ? "hud.produce" : s.debugPower ? "hud.debugDraw" : "hud.draw");
        String exact = (power.signum() > 0 ? "+" : "") + FORMAT.format(power) + " EU/t";
        int left = Math.min(82, width(flow));
        String display = width(exact) > 171 - left ? String.format(Locale.ROOT, "%+.5e EU/t", new BigDecimal(power))
            : exact;
        text(10, 89, flow, GRAY, left, 0);
        text(188, 89, display, power.signum() == 0 ? GRAY : kind == 2 ? MINT : AMBER, 171 - left, 1);
        b.region(5, 82, 188, 15, flow + "  " + exact, null);
    }

    private void editor() {
        mid(99, 13, b.heading, AMBER, 175);
        if (width(b.heading) > 175) b.region(6, 5, 186, 16, b.heading, null);
        mid(99, 35, num(b.min) + " – " + num(b.max), b.invalidInput ? RED : GRAY, 175);
        key(145, 49, null, false, ui("apply"), b::confirm);
        mid(154, 58, "OK", 0x173e24, 14);
        key(166, 49, OVERLAY_BUTTON_CROSS, false, ui("close"), b::cancel);
        mid(99, 89, ui(b.invalidInput ? "invalid" : "applyHint"), b.invalidInput ? RED : GRAY, 175);
    }

    private void siphon() {
        int count = s.sources.length;
        int mode = cfg[4] == 1 ? 2 : s.target.isEmpty() ? 0 : 1;
        String selected = mode == 1 || b.focus.isEmpty() ? s.target : b.focus;
        int index = 0;
        for (int i = 0; i < count; i++) if (selected.equals(s.sources[i])) index = i;
        String id = count == 0 ? "" : s.sources[index];
        boolean unavailable = mode == 1 && !s.target.equals(id);
        Fluid f = FluidRegistry.getFluid(unavailable ? s.target : id);
        long amount = count > 0 && !unavailable ? s.outputs[index] : 0;
        long request = count > 0 && !unavailable ? s.demands[index] : 0;
        long max = s.tier == 0 ? 64 : 1024, p = Math.max(1, s.numbers[1]);
        String[] modes = { tr("all"), ui("single"), tr("ordered") };
        for (int i = 0; i < 3; i++) {
            int x = 8 + 21 * i, choice = i;
            key(x, TOP, null, mode == i, modes[i] + "\n" + ui("mode" + i), () -> {
                b.focus = id;
                b.picker = -1;
                if (choice == 2) b.send(4, 1);
                else if (choice == 0 || count > 0) b.send(3, choice == 0 ? "" : id);
            });
            // Equal, single and proportional flows, drawn on the same scale.
            for (int bar = 0; bar < 3; bar++) {
                int w = i == 0 ? 12 : i == 1 ? (bar == 1 ? 12 : 2) : 12 - 4 * bar;
                rect(x + 3, TOP + 4 + bar * 4, w, 2, 0x2b3540);
            }
        }
        String parallel = tr("parallel") + " " + p;
        field(74, TOP, 62, width(parallel) <= 60 ? parallel : p + "×", false);
        b.region(
            74,
            TOP,
            62,
            18,
            setting(1) + "  " + p + "×\n" + ui("edit"),
            () -> b.edit(setting(1), p, 1, max, v -> b.send(1, v)))
            .adjust(d -> b.send(1, Math.max(1, Math.min(max, p + d))));
        for (int sign : new int[] { -1, 1 }) {
            String next = count == 0 ? "" : s.sources[Math.floorMod(index + sign, count)];
            int x = sign < 0 ? 8 : 50;
            key(
                x,
                BOTTOM,
                null,
                false,
                ui(sign < 0 ? "prev" : "next") + "\n" + name(next),
                count > 0 ? () -> chooseSource(next, mode) : null);
            for (int i = 0; i < 5; i++) rect(x + 8 + sign * (2 - i), BOTTOM + 8 - i, 2, 2 + i * 2, 0x283340);
        }
        slot(29, BOTTOM, f, b.picker == 0, false);
        b.region(29, BOTTOM, 18, 18, name(f) + "\n" + ui("select"), () -> b.open(0));
        field(
            74,
            BOTTOM,
            62,
            request == 0 ? ui("demand") : width(rate(request)) > 60 ? compact(request) + "L/s" : rate(request),
            mode == 2);
        Runnable order = count == 0 || unavailable ? null
            : () -> b.edit(name(id) + "  L/s", request, 0, 39321600000L, n -> b.send(5, n + ":" + id));
        String tip = unavailable ? tr("status.source")
            : count == 0 ? ui("noFluid") : name(f) + "\n" + ui("demand") + "  " + rate(request) + "\n" + ui("order");
        b.region(74, BOTTOM, 62, 18, tip, order);
        int use = s.tier == 0 ? 10 : 40;
        String boost = setting(2) + "  "
            + tr(cfg[2] == 0 ? "off" : "on")
            + "\n"
            + ui("extract")
            + "  "
            + litres(s.available[0])
            + "\n"
            + ui("per")
            + "  "
            + rate(use)
            + "\n"
            + ui("boostUsed")
            + "  "
            + (s.boost ? rate((long) s.parallel * use) : ui("plain"));
        slot(142, BOTTOM, polar(), cfg[2] == 1, false);
        b.region(142, BOTTOM, 18, 18, boost, () -> b.send(2, 1 - cfg[2]));
        if (reading()) {
            line(0, tier + "  " + ui("mode"), modes[mode], AMBER);
            line(1, ui("view"), name(f), unavailable ? RED : WHITE);
            line(2, ui("itemRate"), rate(amount), WHITE);
            line(3, tr("parallel"), s.parallel + " / " + num(p) + (s.boost ? "  ×1.2" : ""), WHITE);
            line(4, tr("hud.total"), rate(s.primary), WHITE);
        } else if (b.picker == 0) sourcePicker(mode, unavailable ? -1 : index);
    }

    private void sourcePicker(int mode, int index) {
        int count = s.sources.length;
        int pages = Math.max(1, (count + PAGE_SIZE - 1) / PAGE_SIZE);
        b.page = clamp(b.page, pages - 1);
        IntConsumer turn = d -> b.page = clamp(b.page - d, pages - 1);
        drawer(ui("sources")).adjust(turn);
        if (pages > 1) {
            mid(134, 13, (b.page + 1) + "/" + pages, WHITE, 34);
            for (int sign : new int[] { -1, 1 }) {
                int x = sign < 0 ? 100 : 152;
                mid(x + 8, 13, sign < 0 ? "<" : ">", AMBER, 14);
                b.region(x, 6, 16, 16, ui(sign < 0 ? "prevPage" : "nextPage"), () -> turn.accept(-sign))
                    .adjust(turn);
            }
        }
        if (count == 0) mid(99, 54, ui("noFluid"), GRAY, 170);
        int start = b.page * PAGE_SIZE;
        for (int i = start; i < Math.min(count, start + PAGE_SIZE); i++) {
            int x = 12 + i % 8 * 21, y = 29 + (i - start) / 8 * 21;
            String source = s.sources[i];
            slot(x, y, FluidRegistry.getFluid(source), i == index, false);
            if (s.demands[i] > 0) rect(x + 14, y + 2, 3, 3, MINT);
            String tip = name(source) + "\n"
                + ui("base")
                + "  "
                + rate(s.rates[i])
                + "\n"
                + ui("demand")
                + "  "
                + rate(s.demands[i])
                + "\n"
                + ui("itemRate")
                + "  "
                + rate(s.outputs[i]);
            b.region(x, y, 18, 18, tip, () -> chooseSource(source, mode))
                .adjust(turn);
        }
    }

    private void chooseSource(String id, int mode) {
        b.focus = id;
        b.picker = -1;
        if (mode == 1) b.send(3, id);
    }

    private void breeder() {
        int channels = clamp((int) s.numbers[8], 16);
        int ratio = s.tier == 0 ? 0 : cfg[2];
        String mode = tr("mode." + cfg[1]);
        button(8, TOP, null, false);
        for (int i = 0; i < 4; i++) {
            rect(11 + 6 * (i % 2), TOP + 3 + 6 * (i / 2), 5, 5, i == cfg[1] ? 0xffdb84 : 0x283340);
        }
        step(8, 18, 1, 3, true, setting(1) + "  " + mode);
        button(29, TOP, null, false);
        String multiplier = (1 << cfg[4]) + "×";
        mid(38, TOP + 9, width(multiplier) <= 16 ? multiplier : Integer.toString(1 << cfg[4]), 0x222a37, 16);
        step(29, 18, 4, 6, false, setting(4) + "  " + (1 << cfg[4]) + "×");
        int med = cfg[3];
        slot(50, TOP, medium(med), false, false);
        if (med == 0) OVERLAY_SLOT_FILTER.draw(51, TOP + 1, 16, 16);
        if (med > 0 && s.running && s.parallel > 1 && s.medium == 0 && s.available[med] == 0)
            OVERLAY_BUTTON_CROSS.draw(59, TOP + 9, 9, 9);
        step(
            50,
            18,
            3,
            3,
            true,
            setting(3) + "  "
                + name(medium(med))
                + "\n"
                + ui("mediumUsed")
                + "  "
                + name(medium(s.medium))
                + "  "
                + litres(s.mediumCost)
                + (med == 0 ? "" : "\n" + ui("extract") + "  " + litres(s.available[med])));
        key(
            71,
            TOP,
            OVERLAY_BUTTON_SCREWDRIVER,
            b.picker == 1,
            ui("seedSettings") + "\n"
                + tr("hud.retain")
                + "  "
                + litres(s.retain)
                + "\n"
                + tr("fatigue")
                + "  "
                + num(s.fatigue),
            () -> b.open(1));
        field(94, TOP, 42, channels + "/16", b.picker == 2);
        b.region(94, TOP, 42, 18, setting(8) + "  " + channels + "/16\n" + ui("setCells"), () -> b.open(2))
            .adjust(d -> b.send(8, Math.max(1, clamp(channels + d, 16))));

        text(8, BOTTOM + 9, ui("share"), GRAY, 42, 0);
        String mix = tr("hud.half") + "  " + (100 - 10 * ratio) + "%  " + tr("hud.full") + "  " + 10 * ratio + "%";
        slider(
            54,
            BOTTOM,
            7,
            2,
            ratio,
            10,
            ui("target") + "\n" + mix + "\n" + (s.tier == 0 ? "UXV · " + tr("locked") : ui("slide")),
            s.tier == 0);
        text(160, BOTTOM + 9, ratio * 10 + "%", s.tier == 0 ? GRAY : AMBER, 30, 1);
        if (reading()) {
            line(0, tier + "  " + mode, setting(4) + "  " + s.parallel + "×", AMBER);
            String stock = num(s.active) + " / " + litres(s.stock);
            String seeds = width(stock) > 110 ? compact(s.active) + " / " + compact(s.stock) + " L" : stock;
            line(1, tr("seed"), seeds, WHITE, tr("seed") + "\n" + stock);
            line(2, tr("hud.half"), rate(s.primary), WHITE);
            line(3, tr("hud.full"), rate(s.secondary), WHITE);
            line(4, name(proto()), rate(s.primary + s.retain + 16 * s.secondary), WHITE);
        } else if (b.picker == 1) seeds();
        else if (b.picker == 2) chambers(channels);
    }

    private static String compact(long n) {
        if (n >= 1000000000000L) return FORMAT.format(n / 1e12) + "T";
        if (n >= 1000000000L) return FORMAT.format(n / 1e9) + "G";
        if (n >= 1000000L) return FORMAT.format(n / 1e6) + "M";
        return n >= 1000 ? FORMAT.format(n / 1e3) + "k" : num(n);
    }

    private void seeds() {
        drawer(ui("seedSettings"));
        for (int i = 5; i <= 7; i++) {
            int key = i, y = 29 + (i - 5) * 21;
            long n = s.numbers[i], max = i == 7 ? 98500 : s.tier == 0 ? 10000000000L : 1000000000000L;
            String title = setting(i);
            text(11, y + 9, i == 5 ? title : ui(i == 6 ? "activeLimit" : "rateLimit"), GRAY, 84, 0);
            String value = n == 0 ? (i == 6 ? ui("auto") : tr("unlimited")) : num(n);
            field(99, y, 89, width(value) > 87 ? Long.toString(n) : value, false);
            b.region(
                10,
                y,
                178,
                18,
                title + "  " + value + "\n" + ui("input"),
                () -> b.edit(title, n, key == 5 ? 1 : 0, max, v -> b.send(key, v)));
        }
    }

    private void chambers(int channels) {
        drawer(setting(8) + "  " + channels + "/16");
        Chambers preview = new Chambers();
        long cap = s.tier == 0 ? 10000000000L : 1000000000000L;
        preview.distribute(s.stock, cap, s.numbers[6] == 0 ? cap : s.numbers[6], channels);
        for (int i = 0; i < Chambers.COUNT; i++) {
            int id = i + 1, x = 12 + (i % 8) * 21, y = 29 + (i / 8) * 21;
            field(x, y, 18, String.valueOf(id), id <= channels);
            b.region(
                x,
                y,
                18,
                18,
                ui("cell") + " "
                    + id
                    + "\n"
                    + ui("allocation")
                    + "  "
                    + litres(preview.activeLitres(i))
                    + "\n"
                    + ui("setCells"),
                () -> b.send(8, id));
        }
        mid(99, 89, ui("cellsHint"), GRAY, 176);
    }

    private void annihilator() {
        for (int i = 0; i < 2; i++) {
            int fuel = i;
            boolean locked = i > s.tier;
            String tip = tr(i == 0 ? "hud.half" : "hud.full") + " "
                + setting(1)
                + (locked ? "\nUXV · " + tr("locked") : "");
            slot(8 + i * 21, TOP, i == 0 ? half() : full(), cfg[1] == i, locked);
            b.region(8 + 21 * i, TOP, 18, 18, tip, locked ? null : () -> b.send(1, fuel));
        }
        int divert = cfg[8];
        String pct = divert * 5 + "%";
        text(53, TOP + 9, ui("divert"), GRAY, 36, 0);
        String help = ui("target") + "  " + setting(8) + "  " + pct + "\n";
        slider(92, TOP, 2, 8, divert, 20, help + ui("slide"), false);
        field(137, TOP, 27, pct, false);
        b.region(
            137,
            TOP,
            27,
            18,
            help + ui("edit") + " · 5%",
            () -> b.edit(setting(8) + " %  ·  5%", divert * 5, 0, 100, n -> b.send(8, (n + 2) / 5)))
            .adjust(d -> b.send(8, clamp(divert + d, 20)));

        int total = 0;
        StringBuilder weights = new StringBuilder();
        for (int i = 0; i <= s.tier; i++) {
            if (cfg[2 + i] == 0) continue;
            int weight = 1 + cfg[5 + i];
            if (total > 0) weights.append(" : ");
            weights.append(weight);
            total += weight;
        }
        for (int i = 0; i < 3; i++) port(i, total);
        if (reading()) {
            line(0, tier + "  " + tr("hud.mass"), FORMAT.format(s.mass) + " / " + num(MAX_MASS[s.tier]), AMBER);
            String batchLabel = setting(1) + " / " + tr("hud.batch");
            String batch = s.paid ? name(s.fluid) + "  " + litres(s.primary) : litres(0);
            String fuel = tr(FluidRegistry.getFluid(s.fluid) == full() ? "hud.full" : "hud.half");
            line(
                1,
                tr("hud.batch"),
                s.paid && width(batch) > 171 - width(tr("hud.batch")) ? fuel + " " + litres(s.primary) : batch,
                WHITE,
                batchLabel + "  " + batch);
            String ratio = total == 0 ? ui("unset") : weights.toString();
            line(2, ui("ratio"), ratio, WHITE, ui("target") + "  " + ui("ratio") + "  " + ratio);
            line(3, tr("hud.void") + " / " + tr("hud.batch"), litres(s.secondary), WHITE);
            if (s.mass <= 0) {
                line(4, ui("ignition"), ui("seedSlot"), AMBER, tr("status.ignite"));
                return;
            }
            String life = String.format(Locale.ROOT, "%02d:%02d:%02d", s.life / 3600, s.life / 60 % 60, s.life % 60);
            String upkeep = FORMAT.format(s.upkeep) + " L/s";
            String idle = FORMAT.format(s.mass * 10) + " L/s";
            String detail = tr("life") + "  " + life + "\n" + tr("hud.upkeep") + "  " + idle;
            if (s.running) detail += "\n" + tr("hud.demand") + "  " + upkeep;
            if (s.running && s.upkeep > 0) line(4, tr("hud.demand"), upkeep, AMBER, detail);
            else line(4, tr("life"), life, WHITE, detail);
        } else if (b.picker >= 0 && b.picker <= s.tier) positivePicker();
    }

    private void port(int port, int total) {
        int x = 8 + port * 52, id = cfg[2 + port] - 1;
        boolean locked = port > s.tier;
        Fluid fuel = id < 0 ? null : positive(id);
        slot(x, BOTTOM, fuel, b.picker == port, locked);
        String label = setting(2 + port);
        if (locked || id < 0) {
            if (!locked) mid(x + 9, BOTTOM + 9, "+", WHITE, 12);
            String tip = label + "\n" + (locked ? TIERS[port] + " · " + tr("locked") : ui("select"));
            mid(x + 34, BOTTOM + 9, locked ? TIERS[port] : "–", GRAY, 25);
            b.region(x, BOTTOM, 48, 18, tip, locked ? null : () -> b.open(port));
            return;
        }
        int key = 5 + port, weight = 1 + cfg[key];
        if (s.available[id] == 0) OVERLAY_BUTTON_CROSS.draw(x + 8, BOTTOM + 8, 10, 10);
        String tip = label + "  "
            + name(fuel)
            + "  ×"
            + weight
            + "\n"
            + ui("extract")
            + "  "
            + litres(s.available[id])
            + "\n"
            + ui("used")
            + "  "
            + litres(s.used[id])
            + "\n"
            + ui("portHelp");
        IntConsumer change = d -> b.send(key, clamp(cfg[key] + d, 10));
        b.region(x, BOTTOM, 18, 18, tip, () -> b.open(port))
            .adjust(change)
            .reset(() -> {
                b.picker = -1;
                b.send(2 + port, 0);
            });
        int color = s.available[id] == 0 ? RED : AMBER;
        mid(x + 33, BOTTOM + 6, Math.round(100f * weight / total) + "%", WHITE, 25);
        rect(x + 22, BOTTOM + 13, 22, 3, FIELD);
        rect(x + 22, BOTTOM + 13, 2 * weight, 3, color);
        b.region(x + 20, BOTTOM, 27, 18, setting(key) + "  " + weight + "/11\n" + ui("slide"), null)
            .drag((mx, my) -> b.send(key, clamp((mx - x - 22) / 2, 10)))
            .adjust(change);
    }

    private void positivePicker() {
        int port = b.picker;
        drawer(setting(2 + port));
        // The projection is by stable port index. Dry fluids remain valid filters.
        for (int id = 0; id < 7; id++) {
            int x = 12 + 21 * id, value = id + 1;
            Fluid f = positive(id);
            slot(x, 36, f, cfg[2 + port] == value, f == null);
            if (s.available[id] > 0) rect(x + 13, 38, 3, 3, MINT);
            b.region(
                x,
                36,
                18,
                18,
                name(f) + "\n" + ui("extract") + "  " + litres(s.available[id]),
                f == null ? null : () -> {
                    b.send(2 + port, value);
                    b.picker = -1;
                });
        }
        key(159, 36, OVERLAY_BUTTON_CROSS, false, ui("clear"), () -> {
            b.send(2 + port, 0);
            b.picker = -1;
        });
        mid(99, 69, ui("supplied"), MINT, 170);
        mid(99, 89, ui("portHint"), GRAY, 175);
    }

    private void polarizer() {
        int target = cfg[1], limit = s.tier == 0 ? 6 : 10, hold = Math.min(cfg[3], limit);
        long floor = reserve(hold);
        String product = target == 11 ? tr("down") : name(regenerated(target));
        slot(8, TOP, regenerated(target), b.picker == 0, false);
        b.region(8, TOP, 18, 18, product + "\n" + ui("select"), () -> b.open(0));
        String detail = ui("storage") + "\n"
            + ui("floor")
            + "  "
            + points(floor)
            + "\n"
            + ui("free")
            + "  "
            + points(Math.max(0, s.halfV - floor));
        key(29, TOP, null, b.picker == 1, detail, () -> b.open(1));
        rect(33, TOP + 3, 10, 12, 0x283340);
        for (int i = 0; i < 3; i++) rect(35, TOP + 5 + 3 * i, 6, 2, i == 0 ? 0x646976 : 0xffcf83);
        String cap = target == 11 ? "1:12" : (1 << cfg[2]) + "×";
        field(54, TOP, 82, (target == 11 ? ui("convert") : tr("parallel")) + " " + cap, false);
        if (target == 11) b.region(54, TOP, 82, 18, ui("fixed"), null);
        else step(54, 82, 2, limit - 1, false, setting(2) + "  " + cap);
        text(8, BOTTOM + 9, setting(3), GRAY, 48, 0);
        slider(
            64,
            BOTTOM,
            60 / limit,
            3,
            hold,
            limit,
            setting(
                3) + "  " + hold + " / " + limit + "\n" + ui("floor") + "  " + points(floor) + "\n" + ui("holdHelp"),
            false).reset(() -> b.send(3, 0));
        text(160, BOTTOM + 9, hold + "/" + limit, AMBER, 30, 1);

        if (reading()) {
            line(0, tier + "  " + tr("hud.depth"), s.depth + " / " + limit, AMBER);
            line(1, ui("points"), points(s.halfV), WHITE);
            String next = width(ui("target")) + width(product) <= 171 ? ui("target") : setting(1);
            line(2, next, product, WHITE, setting(1) + "  " + product);
            String output = rate(s.primary);
            String batch = (s.paid ? name(s.fluid) + "  " : "") + output;
            boolean same = s.paid && FluidRegistry.getFluid(s.fluid) == regenerated(target);
            if (s.paid && !same) {
                int space = 171 - width(ui("batch")) - width(" " + output);
                output = fit(name(s.fluid), space) + " " + output;
            }
            line(3, ui("batch"), output, WHITE, ui("batch") + "  " + batch);
            line(4, ui("cost"), points(s.secondary) + "/s", WHITE);
        } else if (b.picker == 1) {
            drawer(ui("storage"));
            line(0, ui("floor"), points(floor), WHITE);
            line(1, ui("free"), points(Math.max(0, s.halfV - floor)), MINT);
            line(2, ui("capacity"), points(s.tier == 0 ? 200000000L : 4000000000L), WHITE);
            line(3, tr("hud.void"), litres(s.available[0]), WHITE);
            line(4, tr("hud.full"), litres(s.available[1]), WHITE);
            mid(99, 89, ui("extract"), GRAY, 175);
        } else if (b.picker == 0) productPicker();
    }

    private void productPicker() {
        drawer(setting(1) + "  ·  " + tr("hud.depth") + " " + s.depth);
        for (int i = 0; i < 12; i++) {
            int id = i, need = i == 11 ? 6 : DEPTH[i];
            boolean locked = !s.unlocked[i] || s.depth < need;
            Runnable action = locked ? null : () -> {
                b.send(1, id);
                b.picker = -1;
            };
            String reason = (need > 6 || i == 11) && s.tier == 0 ? "UXV · " + tr("locked")
                : !s.unlocked[i] ? tr("status.sample") : s.depth < need ? tr("status.tier") : "";
            String tip = (i == 11 ? tr("down") + "  1:12\n" + ui("extract") + "  " + litres(s.available[1])
                : name(regenerated(i)) + "  " + points(HALF_V[i]) + "/L") + "\n"
                + tr("hud.depth")
                + " ≥ "
                + need
                + (reason.isEmpty() ? "" : "\n" + reason);
            if (i < 11) {
                int x = 12 + (i % 6) * 29, y = 29 + (i / 6) * 21;
                slot(x, y, regenerated(i), cfg[1] == i, locked);
                text(x + 19, y + 9, String.valueOf(need), locked ? GRAY : AMBER, need >= 10 ? 15 : 9, 0);
                b.region(x, y, 28, 18, tip, action);
            } else {
                slot(12, 74, full(), false, false);
                mid(52, 83, "1:12", WHITE, 36);
                slot(73, 74, half(), cfg[1] == i, locked);
                text(98, 83, tr("down"), locked ? GRAY : AMBER, 86, 0);
                b.region(12, 74, 172, 18, tip, action);
            }
        }
    }
}
