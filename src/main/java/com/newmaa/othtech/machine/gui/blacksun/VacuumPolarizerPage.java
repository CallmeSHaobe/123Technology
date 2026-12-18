package com.newmaa.othtech.machine.gui.blacksun;

import static com.newmaa.othtech.common.blocks.fluids.BlackSunFluids.*;
import static com.newmaa.othtech.machine.machineclass.blacksun.BlackSunMath.*;
import static gregtech.api.modularui2.GTGuiTextures.*;

import net.minecraftforge.fluids.FluidRegistry;

import com.newmaa.othtech.machine.machineclass.blacksun.BlackSunConsole;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
final class VacuumPolarizerPage extends BlackSunDisplay {

    VacuumPolarizerPage(BlackSunBoard board, BlackSunConsole.State state) {
        super(board, state, "vpr");
    }

    private static String points(long half) {
        return num(half / 2) + (half % 2 == 0 ? "" : ".5") + " V";
    }

    @Override
    void drawPage() {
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
