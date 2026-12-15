package com.newmaa.othtech.machine.machineclass.blacksun;

import static com.newmaa.othtech.common.blocks.fluids.BlackSunFluids.*;
import static com.newmaa.othtech.machine.machineclass.blacksun.BlackSunMath.*;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.newmaa.othtech.common.world.BlackSunProgress;

/** One open console. The client receives state, but can send only individual absolute control values. */
public final class BlackSunConsole {

    private static final Gson JSON = new Gson();
    private final BlackSunRuntime host;
    private final BlackSunProcess process;
    private final long[] inventory = new long[7];
    private long lastPoll = -1, lastInventory = -1;
    private String cached;

    public BlackSunConsole(BlackSunRuntime host) {
        this.host = host;
        process = host.process;
    }

    public static final class State {

        public int kind, tier, parallel, depth, medium;
        public boolean effects, running, paid, formed, enabled, boost, debugPower;
        public String status = "idle", power = "0", target = "", fluid = "";
        public long stock, active, fatigue, halfV, life, backlog, primary, secondary, retain, mediumCost;
        public double mass, upkeep;
        // Controls describe the next cycle. Paid quantities always describe the committed batch.
        public int[] settings = new int[9];
        public long[] numbers = new long[9];
        public long[] available = new long[7], used = new long[7];
        public boolean[] unlocked = new boolean[12];
        public String[] sources = new String[0];
        public long[] rates = new long[0], demands = new long[0], outputs = new long[0];

        private boolean valid() {
            if (kind < 0 || kind > 3
                || tier < 0
                || tier > (kind == 2 ? 2 : 1)
                || depth < 0
                || depth > 10
                || medium < 0
                || medium > 3
                || !Double.isFinite(mass)
                || !Double.isFinite(upkeep)
                || status == null
                || target == null
                || fluid == null
                || power == null
                || !power.matches("-?[0-9]{1,64}")) return false;
            if (settings == null || settings.length != 9
                || numbers == null
                || numbers.length != 9
                || available == null
                || available.length != 7
                || used == null
                || used.length != 7
                || unlocked == null
                || unlocked.length != 12
                || sources == null
                || rates == null
                || demands == null
                || outputs == null
                || sources.length != rates.length
                || sources.length != demands.length
                || sources.length != outputs.length) return false;
            for (int i = 0; i < settings.length; i++) {
                if (settings[i] < 0 || settings[i] > BlackSunProcess.max(kind, i)) return false;
            }
            for (int i = 0; i < sources.length; i++) {
                if (sources[i] == null || sources[i].isEmpty() || rates[i] <= 0) return false;
            }
            return true;
        }
    }

    public static State decode(String raw) {
        if (raw == null || raw.isEmpty()) return new State();
        try {
            State state = JSON.fromJson(raw, State.class);
            if (state != null && state.valid()) return state;
        } catch (JsonParseException ignored) {
            // Initial sync or a truncated packet: leave every control in a safe empty state.
        }
        return new State();
    }

    public String snapshot() {
        var tile = host.machine.getBaseMetaTileEntity();
        if (tile == null || !tile.isServerSide()) return "";
        long now = tile.getWorld()
            .getTotalWorldTime();
        if (cached != null && now >= lastPoll && now - lastPoll < 4) return cached;
        // Dragging a slider invalidates the controls immediately, never the ME scan.
        if (lastInventory < 0 || now < lastInventory || now - lastInventory >= 10) {
            sampleInputs();
            lastInventory = now;
        }
        State state = new State();
        state.formed = host.machine.mMachine;
        state.enabled = tile.isAllowedToWork();
        state.effects = host.effects;
        state.kind = host.kind;
        state.tier = host.tier();
        state.settings = process.settings.clone();
        state.available = inventory;
        readBatch(state, host.readout());
        switch (host.kind) {
            case 0 -> readSiphon(state);
            case 1 -> {
                for (int i = 5; i <= 8; i++) state.numbers[i] = process.number(i);
            }
            case 2 -> {
                state.life = (long) life(state.mass);
                if (state.paid) {
                    for (int i = 0; i < state.used.length; i++) {
                        Fluid f = positive(i);
                        if (f != null) state.used[i] = process.delivered(f.getName());
                    }
                }
            }
            case 3 -> {
                state.depth = depth(state.halfV, host.tier());
                if (host.tier() == 0) state.settings[2] = Math.min(5, state.settings[2]);
                for (int i = 0; i < state.unlocked.length; i++) state.unlocked[i] = unlocked(i);
            }
        }
        lastPoll = now;
        cached = JSON.toJson(state);
        return cached;
    }

    private static void readBatch(State state, NBTTagCompound data) {
        state.status = data.getString("status");
        state.running = "running".equals(state.status);
        state.power = data.getString("power");
        state.backlog = data.getLong("backlog");
        state.stock = data.getLong("stock");
        state.active = data.getLong("live");
        state.fatigue = data.getLong("fatigue");
        state.mass = data.getDouble("mass");
        state.upkeep = data.getDouble("upkeep");
        state.halfV = data.getLong("halfV");
        state.paid = data.hasKey("batch");
        if (!state.paid) return;
        state.parallel = data.getInteger("parallel");
        NBTTagCompound batch = data.getCompoundTag("batch");
        state.primary = batch.getLong("a");
        state.secondary = batch.getLong("b");
        state.retain = batch.getLong("retain");
        state.fluid = batch.getString("fluid");
        state.boost = batch.getBoolean("boost");
        state.debugPower = batch.getBoolean("debugPower");
        state.medium = batch.getInteger("medium");
        state.mediumCost = batch.getLong("mediumCost");
    }

    private void readSiphon(State state) {
        state.target = process.target;
        state.numbers[1] = process.number(1);
        state.numbers[5] = process.number(5);
        var rates = process.sourceRates();
        state.sources = new String[rates.size()];
        state.rates = new long[rates.size()];
        state.demands = new long[rates.size()];
        state.outputs = new long[rates.size()];
        int i = 0;
        for (var entry : rates.entrySet()) {
            String name = entry.getKey()
                .getName();
            state.sources[i] = name;
            state.rates[i] = entry.getValue();
            state.demands[i] = process.requested(name);
            if (state.paid) state.outputs[i] = process.delivered(name);
            i++;
        }
    }

    private void sampleInputs() {
        var io = process.io;
        switch (host.kind) {
            case 0 -> inventory[0] = io.available(polar());
            case 1 -> {
                for (int i = 1; i <= 3; i++) inventory[i] = io.available(medium(i));
            }
            case 2 -> {
                for (int i = 0; i < inventory.length; i++) inventory[i] = io.available(positive(i));
            }
            case 3 -> {
                inventory[0] = io.available(voidFluid());
                inventory[1] = io.available(full());
            }
        }
    }

    private boolean unlocked(int recipe) {
        if (regenerated(recipe) == null) return false;
        if (recipe == 11) return host.tier() > 0;
        if (host.tier() == 0 && DEPTH[recipe] > 6) return false;
        var tile = host.machine.getBaseMetaTileEntity();
        return recipe == 0 || BlackSunProgress.knows(tile.getWorld(), tile.getOwnerUuid(), recipe);
    }

    // C2S: key:value, except 3:<registry name or empty> and 5:<litres>:<name> on a siphon.
    public void accept(String raw) {
        var tile = host.machine.getBaseMetaTileEntity();
        if (tile == null || !tile.isServerSide()
            || raw == null
            || raw.length() < 2
            || raw.length() > 256
            || raw.charAt(1) != ':') return;
        int key = raw.charAt(0) - '0';
        if (key < 0 || key > 9) return;
        String value = raw.substring(2);
        if (host.kind == 0 && (key == 3 || key == 5)) {
            if (!selectSource(key, value)) return;
        } else {
            long number = parseNumber(value);
            if (number < 0 || !setControl(key, number)) return;
        }
        cached = null;
        tile.markDirty();
    }

    private static long parseNumber(String text) {
        if (text.isEmpty() || text.length() > 13) return -1;
        long value = 0;
        for (int i = 0; i < text.length(); i++) {
            int digit = text.charAt(i) - '0';
            if (digit < 0 || digit > 9) return -1;
            value = 10 * value + digit;
        }
        return value;
    }

    private boolean selectSource(int key, String value) {
        long litres = 0;
        String name = value;
        if (key == 5) {
            int separator = value.indexOf(':');
            if (separator <= 0) return false;
            litres = parseNumber(value.substring(0, separator));
            if (litres < 0 || litres > 39321600000L) return false;
            name = value.substring(separator + 1);
        }
        if (key == 5 || !name.isEmpty()) {
            Fluid fluid = FluidRegistry.getFluid(name);
            if (fluid == null || !name.equals(fluid.getName())
                || !process.sourceRates()
                    .containsKey(fluid))
                return false;
        }
        process.target = name;
        process.settings[4] = key == 5 ? 1 : 0;
        if (key == 5) process.number(5, litres);
        return true;
    }

    private boolean setControl(int key, long value) {
        if (key == 9) {
            if (value > 1) return false;
            host.effects = value == 1;
            return true;
        }
        if (host.kind == 0 && key == 1) {
            if (value < 1 || value > (host.tier() == 0 ? 64 : 1024)) return false;
            process.number(key, value);
            return true;
        }
        if (host.kind == 1 && key >= 5) {
            long max = key < 7 ? process.seedCapacity() : key == 7 ? 98500 : Chambers.COUNT;
            if (value > max || (value == 0 && (key == 5 || key == 8))) return false;
            process.number(key, value);
            return true;
        }
        int max = BlackSunProcess.max(host.kind, key);
        if (max == 0 || value > max) return false;
        int v = (int) value;
        switch (host.kind) {
            case 1 -> {
                if (key == 2 && host.tier() == 0 && v > 0) return false;
                if (key == 3 && v > 0 && medium(v) == null) return false;
            }
            case 2 -> {
                if (key == 0 || (key == 1 && host.tier() == 0 && v > 0)) return false;
                if (key >= 2 && key <= 4) {
                    if (key - 2 > host.tier() || (v != 0 && positive(v - 1) == null)) return false;
                    if (v == 0) process.settings[key + 3] = 0;
                }
                if (key >= 5 && key <= 7 && (key - 5 > host.tier() || process.settings[key - 3] == 0)) return false;
            }
            case 3 -> {
                if (key == 1 && (!unlocked(v) || depth(process.halfV, host.tier()) < (v == 11 ? 6 : DEPTH[v])))
                    return false;
                if (key == 2 && (v > (host.tier() == 0 ? 5 : 9) || process.settings[1] == 11)) return false;
                if (key == 3 && host.tier() == 0 && v > 6) return false;
            }
        }
        process.settings[key] = v;
        return true;
    }
}
