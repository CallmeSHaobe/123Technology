package com.newmaa.othtech.common.machine.gui.blacksun;

import static gregtech.api.modularui2.GTGuiTextures.*;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.function.IntConsumer;

import net.minecraft.client.Minecraft;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.cleanroommc.modularui.drawable.GuiDraw;
import com.cleanroommc.modularui.drawable.UITexture;
import com.cleanroommc.modularui.utils.GlStateManager;
import com.newmaa.othtech.common.machine.gui.blacksun.BlackSunBoard.Region;
import com.newmaa.othtech.common.machine.machineclass.blacksun.BlackSunConsole;
import com.newmaa.othtech.utils.OTHLocalization;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** The readout, selectors, editor and GT diagnostics share the same 190 x 94 terminal. */
@SideOnly(Side.CLIENT)
abstract class BlackSunDisplay {

    private static final UITexture PANEL = UITexture.fullImage("123technology", "gui/blacksun/terminal");
    static final int WHITE = 0xf2f1ee, GRAY = 0xbabec8, AMBER = 0xffbc73, MINT = 0x99e6bc, RED = 0xff927e;
    static final int FIELD = 0x11151e, EDGE = 0x535460;
    static final int TOP = 103, BOTTOM = 127;
    static final String[] TIERS = { "UMV", "UXV", "MAX" };
    static final NumberFormat FORMAT = NumberFormat.getNumberInstance(Locale.US);
    final BlackSunBoard b;
    final BlackSunConsole.State s;
    final int[] cfg;
    private final int kind;
    private final String machineId;
    final String tier;

    BlackSunDisplay(BlackSunBoard board, BlackSunConsole.State state, String machineId) {
        b = board;
        s = state;
        this.machineId = machineId;
        kind = b.kind;
        cfg = s.settings;
        tier = TIERS[s.tier];
    }

    static String tr(String key) {
        return OTHLocalization.text("oth.blacksun." + key);
    }

    static String ui(String key) {
        return tr("gui." + key);
    }

    static String num(long n) {
        return FORMAT.format(n);
    }

    static String litres(long n) {
        return num(n) + " L";
    }

    static String rate(long n) {
        return litres(n) + "/s";
    }

    static String compact(long n) {
        if (n >= 1000000000000L) return FORMAT.format(n / 1e12) + "T";
        if (n >= 1000000000L) return FORMAT.format(n / 1e9) + "G";
        if (n >= 1000000L) return FORMAT.format(n / 1e6) + "M";
        return n >= 1000 ? FORMAT.format(n / 1e3) + "k" : num(n);
    }

    static String name(Fluid fluid) {
        return fluid == null ? tr("none") : fluid.getLocalizedName(new FluidStack(fluid, 1));
    }

    static String name(String id) {
        return name(FluidRegistry.getFluid(id));
    }

    static int clamp(int value, int high) {
        return Math.max(0, Math.min(value, high));
    }

    String machineText(String suffix) {
        return OTHLocalization.text("ote.tm." + machineId + "." + suffix);
    }

    String setting(int key) {
        return machineText("setting." + key);
    }

    static void rect(int x, int y, int w, int h, int color) {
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

    static int width(String value) {
        return Minecraft.getMinecraft().fontRenderer.getStringWidth(value);
    }

    static String fit(String value, int space) {
        if (width(value) <= space) return value;
        int available = space - width("…");
        if (available < 0) return "";
        return Minecraft.getMinecraft().fontRenderer.trimStringToWidth(value, available) + "…";
    }

    static void text(int x, int y, String value, int color, int space, float align) {
        if (value == null || value.isEmpty()) return;
        // Match the GT terminal's TextWidget. A changing value must never resize the font.
        var font = Minecraft.getMinecraft().fontRenderer;
        value = fit(value, space);
        int left = x - Math.round(align * width(value));
        GuiDraw.drawText(value, left, y - font.FONT_HEIGHT / 2, 1f, color | 0xff000000, false);
        GlStateManager.color(1, 1, 1, 1);
    }

    static void mid(int x, int y, String value, int color, int width) {
        text(x, y, value, color, width, .5f);
    }

    private static void fluid(int x, int y, Fluid f) {
        if (f != null) GuiDraw.drawFluidTexture(new FluidStack(f, 1), x, y, 16, 16, 0);
    }

    static void slot(int x, int y, Fluid f, boolean selected, boolean locked) {
        SLOT_FLUID_STANDARD.draw(x, y, 18, 18);
        fluid(x + 1, y + 1, f);
        if (selected) border(x - 1, y - 1, 20, 20, AMBER);
        if (locked) {
            GuiDraw.drawRect(x, y, 18, 18, 0x9905080c);
            rect(x + 9, y + 8, 9, 10, 0xf0c77a);
            OVERLAY_BUTTON_LOCKED.draw(x, y, 18, 18);
        }
    }

    static void field(int x, int y, int w, String value, boolean active) {
        rect(x, y, w, 18, FIELD);
        border(x, y, w, 18, active ? AMBER : EDGE);
        mid(x + w / 2, y + 9, value, WHITE, w - 2);
    }

    static void button(int x, int y, UITexture icon, boolean selected) {
        (selected ? BUTTON_STANDARD_PRESSED : BUTTON_STANDARD).draw(x, y, 18, 18);
        if (icon != null) icon.draw(x + 1, y + 1, 16, 16);
        if (selected) border(x - 1, y - 1, 20, 20, AMBER);
    }

    void key(int x, int y, UITexture icon, boolean selected, String tip, Runnable action) {
        button(x, y, icon, selected);
        b.region(x, y, 18, 18, tip, action);
    }

    void step(int x, int w, int id, int max, boolean wrap, String tip) {
        IntConsumer change = d -> b.send(id, wrap ? Math.floorMod(cfg[id] + d, max + 1) : clamp(cfg[id] + d, max));
        b.region(x, TOP, w, 18, tip + "\n" + ui("step"), () -> change.accept(1))
            .adjust(change)
            .reset(() -> change.accept(-1));
    }

    Region slider(int x, int y, int spacing, int id, int value, int max, String tip, boolean locked) {
        int w = spacing * max;
        rect(x, y + 7, w, 4, FIELD);
        if (value > 0) rect(x, y + 8, value * spacing, 2, locked ? GRAY : AMBER);
        rect(x + value * spacing - 2, y + 4, 4, 10, locked ? EDGE : WHITE);
        Region r = b.region(x - 3, y, w + 6, 18, tip, null);
        if (!locked) r.drag((mx, my) -> b.send(id, clamp(Math.round((mx - x) / (float) spacing), max)))
            .adjust(d -> b.send(id, clamp(value + d, max)));
        return r;
    }

    boolean reading() {
        return !b.diagnostics && b.picker < 0 && !b.editing();
    }

    void line(int i, String label, String value, int color) {
        line(i, label, value, color, label + "  " + value);
    }

    void line(int i, String label, String value, int color, String tip) {
        int y = 28 + i * 12;
        int left = Math.min(width(label), Math.max(72, 171 - width(value)));
        text(10, y, label, GRAY, left, 0);
        text(188, y, value, color, 171 - left, 1);
        b.region(6, y - 6, 186, 12, tip, null);
    }

    Region drawer(String title) {
        Region background = b.region(4, 4, 190, 94, "", null);
        text(10, 13, title, AMBER, 154, 0);
        OVERLAY_BUTTON_CROSS.draw(173, 7, 14, 14);
        b.region(172, 6, 16, 16, ui("close"), () -> b.picker = -1);
        return background;
    }

    static BlackSunDisplay page(BlackSunBoard board, BlackSunConsole.State state) {
        return switch (board.kind) {
            case 0 -> new StellarSiphonPage(board, state);
            case 1 -> new AntimatterBreederPage(board, state);
            case 2 -> new LagrangeAnnihilatorPage(board, state);
            case 3 -> new VacuumPolarizerPage(board, state);
            default -> throw new IllegalArgumentException("Unknown Black Sun controller " + board.kind);
        };
    }

    abstract void drawPage();

    final void render() {
        if (kind == 2 && b.picker > s.tier) b.picker = -1;
        GlStateManager.color(1, 1, 1, 1);
        PANEL.draw(0, 0, BlackSunBoard.WIDTH, BlackSunBoard.HEIGHT);
        if (reading()) summary();
        drawPage();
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
    }

    private void summary() {
        rect(5, 81, 188, 1, 0x453535);
        String title = OTHLocalization.text("ote.tn." + machineId);
        String status = !s.formed ? ui("structure") : !s.enabled && !s.paid ? ui("stopped") : tr("status." + s.status);
        String shortStatus = switch (s.status) {
            case "source", "sample", "blocked", "fuel", "occupied", "power", "tier", "seed", "ignite", "dimension", "paused", "target", "demand" -> ui(
                "state." + s.status);
            default -> status;
        };
        String state = s.formed && (s.enabled || s.paid) ? shortStatus : status;
        int right = Math.min(65, width(state));
        int space = 171 - right;
        text(
            10,
            13,
            width(title) > space ? OTHLocalization.text("ote.tn." + machineId + ".short") : title,
            WHITE,
            space,
            0);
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
        mid(99, 89, ui(b.invalidInput ? "invalid" : "applyHint"), b.invalidInput ? RED : GRAY, 175);
    }
}
