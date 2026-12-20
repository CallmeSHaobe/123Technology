package com.newmaa.othtech.common.machine.gui.blacksun;

import static com.newmaa.othtech.common.blocks.fluids.BlackSunFluids.*;
import static com.newmaa.othtech.common.machine.machineclass.blacksun.BlackSunMath.*;
import static gregtech.api.modularui2.GTGuiTextures.*;

import java.util.Locale;
import java.util.function.IntConsumer;

import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;

import com.newmaa.othtech.common.machine.machineclass.blacksun.BlackSunConsole;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
final class LagrangeAnnihilatorPage extends BlackSunDisplay {

    LagrangeAnnihilatorPage(BlackSunBoard board, BlackSunConsole.State state) {
        super(board, state, "sclac");
    }

    @Override
    void drawPage() {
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
}
