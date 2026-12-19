package com.newmaa.othtech.common.machine.gui.blacksun;

import static com.newmaa.othtech.common.blocks.fluids.BlackSunFluids.*;
import static com.newmaa.othtech.common.machine.machineclass.blacksun.BlackSunMath.*;
import static gregtech.api.modularui2.GTGuiTextures.*;

import com.newmaa.othtech.common.machine.machineclass.blacksun.BlackSunConsole;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
final class AntimatterBreederPage extends BlackSunDisplay {

    AntimatterBreederPage(BlackSunBoard board, BlackSunConsole.State state) {
        super(board, state, "saba");
    }

    @Override
    void drawPage() {
        int channels = clamp((int) s.numbers[8], 16);
        int ratio = s.tier == 0 ? 0 : cfg[2];
        String mode = machineText("mode." + cfg[1]);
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
}
