package com.newmaa.othtech.machine.gui.blacksun;

import static com.newmaa.othtech.common.blocks.fluids.BlackSunFluids.*;
import static gregtech.api.modularui2.GTGuiTextures.*;

import java.util.function.IntConsumer;

import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;

import com.newmaa.othtech.machine.machineclass.blacksun.BlackSunConsole;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
final class StellarSiphonPage extends BlackSunDisplay {

    private static final int PAGE_SIZE = 24;

    StellarSiphonPage(BlackSunBoard board, BlackSunConsole.State state) {
        super(board, state, "sdmsa");
    }

    @Override
    void drawPage() {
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
        String[] modes = { machineText("mode.0"), machineText("mode.1"), machineText("mode.2") };
        for (int i = 0; i < 3; i++) {
            int x = 8 + 21 * i, choice = i;
            key(x, TOP, null, mode == i, modes[i] + "\n" + machineText("mode." + i + ".hint"), () -> {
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
            line(0, tier + "  " + machineText("mode"), modes[mode], AMBER);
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
}
