package com.newmaa.othtech.machine.machineclass.blacksun;

import net.minecraft.nbt.NBTTagCompound;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.newmaa.othtech.machine.OTEStellarSiphon;
import com.newmaa.othtech.machine.machineclass.OTHBlackSunMachineBase;

/** One open console. The client receives state, but can send only individual absolute control values. */
public final class BlackSunConsole {

    private static final Gson JSON = new Gson();
    private final OTHBlackSunMachineBase<?> host;
    private final long[] inventory = new long[7];
    private long lastPoll = -1, lastInventory = -1;
    private String cached;

    public BlackSunConsole(OTHBlackSunMachineBase<?> host) {
        this.host = host;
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
                if (settings[i] < 0 || settings[i] > max(kind, i)) return false;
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
        var tile = host.getBaseMetaTileEntity();
        if (tile == null || !tile.isServerSide()) return "";
        long now = tile.getWorld()
            .getTotalWorldTime();
        if (cached != null && now >= lastPoll && now - lastPoll < 4) return cached;
        // Dragging a slider invalidates the controls immediately, never the ME scan.
        if (lastInventory < 0 || now < lastInventory || now - lastInventory >= 10) {
            host.sampleInputs(inventory);
            lastInventory = now;
        }
        State state = new State();
        state.formed = host.mMachine;
        state.enabled = tile.isAllowedToWork();
        state.effects = host.effectsEnabled();
        state.kind = host.kind();
        state.tier = host.tier();
        state.settings = host.controlSnapshot();
        state.available = inventory;
        readBatch(state, host.readout());
        host.fillConsole(state);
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

    // Wire and save limits. Each controller also checks current tier and progression on edits.
    public static int max(int kind, int i) {
        if (i == 0) return 10; // no limit, 10^12 through 10^21 EU/t
        return switch (kind) {
            case 0 -> i == 1 ? 10 : i == 2 || i == 4 ? 1 : 0;
            case 1 -> switch (i) {
                    case 1, 3 -> 3;
                    case 2 -> 10;
                    case 4 -> 6;
                    case 5 -> 12;
                    default -> 0;
                };
            case 2 -> switch (i) {
                    case 1 -> 1;
                    case 2, 3, 4 -> 7;
                    case 5, 6, 7 -> 10;
                    case 8 -> 20;
                    default -> 0;
                };
            default -> switch (i) {
                    case 1 -> 11;
                    case 2 -> 9;
                    case 3 -> 10;
                    default -> 0;
                };
        };
    }

    // C2S: key:value, except 3:<registry name or empty> and 5:<litres>:<name> on a siphon.
    public void accept(String raw) {
        var tile = host.getBaseMetaTileEntity();
        if (tile == null || !tile.isServerSide()
            || raw == null
            || raw.length() < 2
            || raw.length() > 256
            || raw.charAt(1) != ':') return;
        int key = raw.charAt(0) - '0';
        if (key < 0 || key > 9) return;
        String value = raw.substring(2);
        if (host instanceof OTEStellarSiphon && (key == 3 || key == 5)) {
            if (!selectSource(key, value)) return;
        } else {
            long number = parseNumber(value);
            if (number < 0 || !host.applyControl(key, number)) return;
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
            if (litres < 0) return false;
            name = value.substring(separator + 1);
        }
        return ((OTEStellarSiphon) host).selectSource(name, key == 5, litres);
    }
}
