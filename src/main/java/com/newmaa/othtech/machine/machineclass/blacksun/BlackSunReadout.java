package com.newmaa.othtech.machine.machineclass.blacksun;

import static net.minecraft.util.StatCollector.translateToLocal;

import java.math.BigInteger;
import java.util.List;
import java.util.Locale;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

/** Wire data is numeric or an internal registry name. Localize only on the reader's side. */
final class BlackSunReadout {

    static final String KEY = "oth.blackSun.readout";
    private static final String[] TIERS = { "§dUMV", "§bUXV", "§cMAX" };

    private BlackSunReadout() {}

    static NBTTagCompound snapshot(BlackSunController machine, boolean paid) {
        BlackSunProcess p = machine.process;
        NBTTagCompound data = new NBTTagCompound();
        data.setInteger("kind", machine.kind);
        data.setInteger("tier", machine.tier);
        // Maintenance can reset the transient IO status while a stopped machine holds a paid batch.
        boolean running = "running".equals(p.io.status);
        data.setString("status", paid && !running ? "paused" : p.io.status);
        data.setString("power", p.io.power.toString());
        data.setLong("backlog", p.io.backlog() + p.reflux);
        // The clock reaches zero at the end of the final running tick. Polling at a fixed
        // interval must still see that tick's batch, even if it lands here every cycle.
        if ((paid || running) && p.lastBatch()
            .hasKey("a")) {
            data.setTag("batch", p.lastBatch());
            data.setInteger("parallel", p.lastParallel);
        }
        switch (machine.kind) {
            case 1 -> {
                data.setLong("stock", p.stock);
                data.setLong("live", p.active);
                data.setLong("fatigue", Math.round(p.fatigue));
            }
            case 2 -> {
                data.setDouble("mass", p.mass);
                data.setDouble(
                    "upkeep",
                    running ? p.lastBatch()
                        .getDouble("upkeep") : p.mass * 10);
            }
            case 3 -> data.setLong("halfV", p.halfV);
        }
        return data;
    }

    private static String tr(String key) {
        return translateToLocal("oth.blacksun." + key);
    }

    private static String number(long value) {
        return String.format(Locale.ROOT, "%,d", value);
    }

    private static String voltage(String signed, boolean debugPower) {
        if (!signed.matches("-?[0-9]{1,64}")) return "";
        BigInteger power = new BigInteger(signed);
        if (power.signum() == 0) return "";
        String draw = debugPower ? "hud.debugDraw" : "hud.draw";
        return (power.signum() > 0 ? "§a" + tr("hud.produce") : "§e" + tr(draw)) + " §f"
            + String.format(Locale.ROOT, "%,d", power.abs())
            + " §7EU/t";
    }

    private static String fluid(NBTTagCompound batch) {
        String key = batch.getString("fluid");
        Fluid f = FluidRegistry.getFluid(key);
        return f == null ? tr("hud.total") : f.getLocalizedName(new FluidStack(f, 1));
    }

    private static String points(long v) {
        return number(v / 2) + (v % 2 == 0 ? "" : ".5") + " V";
    }

    private static String time(double mass) {
        long s = (long) BlackSunMath.life(mass);
        return String.format(Locale.ROOT, "%02d:%02d:%02d", s / 3600, s / 60 % 60, s % 60);
    }

    static void append(List<String> tip, NBTTagCompound data, boolean detail) {
        if (!data.hasKey("tier")) return;
        int tier = Math.min(2, Math.max(0, data.getInteger("tier")));
        String status = data.getString("status");
        String state = TIERS[tier] + " §7· " + ("running".equals(status) ? "§a" : "§e") + tr("status." + status);
        NBTTagCompound batch = data.getCompoundTag("batch");
        int kind = data.getInteger("kind");
        boolean show = batch.hasKey("a");
        int n = data.getInteger("parallel");
        if (show && n > 0 && kind != 2) state += "  §b" + tr(kind == 1 ? "setting.1.4" : "parallel") + " " + n + "×";
        if (show && batch.getBoolean("boost")) state += " §6" + tr("hud.boost");
        tip.add(state);
        String power = voltage(data.getString("power"), batch.getBoolean("debugPower"));
        if (!power.isEmpty()) tip.add(power);
        long a = batch.getLong("a");
        long b = batch.getLong("b");
        switch (kind) {
            case 0 -> {
                if (show) tip
                    .add("§b" + fluid(batch) + " §f" + number(a) + " L" + (b > 1 ? "  §7" + b + tr("hud.fluids") : ""));
            }
            case 1 -> {
                tip.add(
                    "§7" + tr(
                        "seed") + " §f" + number(data.getLong("live")) + " / " + number(data.getLong("stock")) + " L");
                if (show) tip.add(
                    "§b" + tr("hud.half") + " §f" + number(a) + " L   §d" + tr("hud.full") + " §f" + number(b) + " L");
                if (detail) tip.add(
                    "§7" + tr("fatigue")
                        + " §f"
                        + number(data.getLong("fatigue"))
                        + (show ? "  §7" + tr("hud.retain") + " §f" + number(batch.getLong("retain")) + " L" : ""));
            }
            case 2 -> {
                double mass = data.getDouble("mass");
                tip.add(
                    "§6" + tr("hud.mass")
                        + " §f"
                        + String.format(Locale.ROOT, "%.5f", mass)
                        + "   §7"
                        + tr("hud.life")
                        + " §f"
                        + time(mass));
                if (show) tip.add(
                    "§7" + tr("hud.batch")
                        + " §f"
                        + fluid(batch)
                        + " "
                        + number(a)
                        + " L  §7→ §d"
                        + tr("hud.void")
                        + " §f"
                        + number(b)
                        + " L");
                double upkeep = data.getDouble("upkeep");
                if ("running".equals(status) && upkeep > 0)
                    tip.add("§7" + tr("hud.demand") + " §f" + String.format(Locale.ROOT, "%,.2f", upkeep) + " L/s");
                if (detail && mass > 0)
                    tip.add("§7" + tr("hud.upkeep") + " §f" + String.format(Locale.ROOT, "%,.2f", mass * 10) + " L/s");
            }
            case 3 -> {
                long halfV = data.getLong("halfV");
                tip.add("§b" + tr("hud.depth") + " §f" + BlackSunMath.depth(halfV, tier) + "  §7" + points(halfV));
                if (show) tip.add("§7" + points(b) + " → §b" + fluid(batch) + " §f" + number(a) + " L");
            }
        }
        long backlog = data.getLong("backlog");
        if (backlog > 0) tip.add("§e" + tr("buffer") + " §f" + number(backlog) + " L");
    }
}
