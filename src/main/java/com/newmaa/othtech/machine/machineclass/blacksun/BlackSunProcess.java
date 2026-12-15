package com.newmaa.othtech.machine.machineclass.blacksun;

import static com.newmaa.othtech.machine.machineclass.blacksun.BlackSunFluids.*;
import static com.newmaa.othtech.machine.machineclass.blacksun.BlackSunMath.*;

import java.math.BigInteger;
import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.Fluid;

import gregtech.api.interfaces.tileentity.IGregTechTileEntity;

/** Shared transaction and save state. Each concrete controller supplies its own batch algorithm. */
public abstract class BlackSunProcess {

    private final BlackSunRuntime host;
    protected int lastParallel;
    protected final BlackSunIO io;
    protected final int[] settings = new int[9];
    protected long stock, halfV;
    protected double mass, fatigue;
    protected double fraction, mediumCredit, voidFraction, maintenanceCredit;
    protected int idle, mediumType, normalCarry, stableCarry;
    protected boolean frozen;

    // Snapshot what this batch paid for, before hatches flush or a player edits the next run.
    // A and B hold per-machine quantities, not outstanding IO or credits.
    private NBTTagCompound lastBatch = new NBTTagCompound();
    // Keep the detailed breakdown for the open console out of the compact Waila packet.
    private NBTTagCompound lastFlows = new NBTTagCompound();

    protected final NBTTagCompound lastBatch() {
        return lastBatch;
    }

    long delivered(String name) {
        return lastFlows.getLong(name);
    }

    protected final void describeBatch(long primary, long secondary, long retained, Fluid fluid, boolean boost) {
        lastBatch = new NBTTagCompound();
        lastFlows = new NBTTagCompound();
        lastBatch.setLong("a", primary);
        lastBatch.setLong("b", secondary);
        lastBatch.setLong("retain", retained);
        if (fluid != null) lastBatch.setString("fluid", fluid.getName());
        lastBatch.setBoolean("boost", boost);
        if (io.debugPowered) lastBatch.setBoolean("debugPower", true);
    }

    protected int blendPhase, blendRecipe;
    protected final Chambers chambers = new Chambers();
    protected long active, reflux;
    protected long activeLimit, seedTarget, rateLimit;
    protected int channels = Chambers.COUNT;
    private int exactParallel;
    protected final Map<String, Long> demand = new LinkedHashMap<>();
    protected String target = "";
    protected final Map<String, Double> shares = new LinkedHashMap<>();

    protected BlackSunProcess(BlackSunRuntime runtime) {
        host = runtime;
        io = new BlackSunIO(runtime);
    }

    void save(NBTTagCompound t) {
        t.setTag("lastBatch", lastBatch);
        t.setTag("lastFlows", lastFlows);
        t.setIntArray("controls", settings.clone());
        t.setString("target", target);
        t.setLong("stock", stock);
        t.setLong("halfV", halfV);
        t.setDouble("mass", mass);
        t.setDouble("fatigue", fatigue);
        t.setDouble("fraction", fraction);
        t.setInteger("normalCarry", normalCarry);
        t.setInteger("stableCarry", stableCarry);
        t.setDouble("voidFraction", voidFraction);
        t.setDouble("mediumCredit", mediumCredit);
        t.setInteger("mediumType", mediumType);
        t.setDouble("maintenanceCredit", maintenanceCredit);
        t.setInteger("idle", idle);
        t.setBoolean("frozen", frozen);
        t.setInteger("blendPhase", blendPhase);
        t.setInteger("blendRecipe", blendRecipe);
        t.setLong("active", active);
        t.setLong("activeLimit", activeLimit);
        t.setLong("reflux", reflux);
        t.setLong("seedTarget", seedTarget);
        t.setLong("rateLimit", rateLimit);
        t.setInteger("channels", channels);
        t.setInteger("exactParallel", exactParallel);
        NBTTagCompound orders = new NBTTagCompound();
        demand.forEach(orders::setLong);
        t.setTag("demand", orders);
        NBTTagCompound fractions = new NBTTagCompound();
        shares.forEach(fractions::setDouble);
        t.setTag("shares", fractions);
        io.save(t);
    }

    void load(NBTTagCompound t) {
        lastBatch = t.getCompoundTag("lastBatch");
        lastFlows = t.getCompoundTag("lastFlows");
        int[] stored = t.getIntArray("controls");
        for (int i = 0; i < Math.min(stored.length, settings.length); i++)
            settings[i] = Math.max(0, Math.min(max(host.kind, i), stored[i]));
        target = t.getString("target");
        stock = Math.max(0, Math.min(1000000000000L, t.getLong("stock")));
        halfV = Math.max(0, Math.min(4000000000L, t.getLong("halfV")));
        mass = Math.max(0, Math.min(1600, t.getDouble("mass")));
        fatigue = Math.max(0, t.getDouble("fatigue"));
        fraction = t.getDouble("fraction");
        normalCarry = Math.floorMod(t.getInteger("normalCarry"), 100);
        stableCarry = Math.floorMod(t.getInteger("stableCarry"), 1600);
        voidFraction = t.getDouble("voidFraction");
        mediumCredit = t.getDouble("mediumCredit");
        mediumType = t.getInteger("mediumType");
        maintenanceCredit = t.getDouble("maintenanceCredit");
        idle = t.getInteger("idle");
        frozen = t.getBoolean("frozen");
        blendPhase = t.getInteger("blendPhase");
        blendRecipe = t.getInteger("blendRecipe");
        active = frozen ? 0 : t.hasKey("active") ? bounded(t.getLong("active"), stock) : stock;
        activeLimit = bounded(t.getLong("activeLimit"), 1000000000000L);
        seedTarget = bounded(t.getLong("seedTarget"), 1000000000000L);
        rateLimit = bounded(t.getLong("rateLimit"), 98500);
        reflux = bounded(t.getLong("reflux"), 1576000);
        channels = (int) bounded(t.getInteger("channels"), Chambers.COUNT);
        if (channels == 0) channels = Chambers.COUNT;
        exactParallel = (int) bounded(t.getInteger("exactParallel"), 1024);
        demand.clear();
        NBTTagCompound orders = t.getCompoundTag("demand");
        for (Object key : orders.func_150296_c()) {
            long rate = bounded(orders.getLong(key.toString()), 39321600000L);
            if (rate > 0) demand.put(key.toString(), rate);
        }
        NBTTagCompound fractions = t.getCompoundTag("shares");
        shares.clear();
        for (Object key : fractions.func_150296_c()) shares.put(key.toString(), fractions.getDouble(key.toString()));
        io.load(t);
    }

    private static long bounded(long value, long max) {
        return Math.max(0, Math.min(max, value));
    }

    protected final long seedCapacity() {
        return host.tier() == 0 ? 10000000000L : 1000000000000L;
    }

    protected final int parallelLimit() {
        return Math.min(host.tier() == 0 ? 64 : 1024, exactParallel == 0 ? 1 << settings[1] : exactParallel);
    }

    protected final Map<Fluid, Integer> sourceRates() {
        return sources(dimension(), host.tier());
    }

    long requested(String name) {
        return demand.getOrDefault(name, 0L);
    }

    protected final long number(int key) {
        if (host.kind == 0) return key == 1 ? parallelLimit() : requested(target);
        return switch (key) {
            case 5 -> Math.min(seedCapacity(), seedTarget > 0 ? seedTarget : (long) Math.pow(10, settings[5]));
            case 6 -> activeLimit;
            case 7 -> rateLimit;
            case 8 -> channels;
            default -> 0;
        };
    }

    void number(int key, long value) {
        if (host.kind == 0) {
            if (key == 1) exactParallel = (int) Math.max(1, bounded(value, host.tier() == 0 ? 64 : 1024));
            if (key == 5 && !target.isEmpty()) {
                if (value <= 0) demand.remove(target);
                else demand.put(target, bounded(value, 39321600000L));
            }
        } else if (host.kind == 1) {
            switch (key) {
                case 5 -> seedTarget = Math.max(1, bounded(value, seedCapacity()));
                case 6 -> activeLimit = bounded(value, seedCapacity());
                case 7 -> rateLimit = bounded(value, 98500);
                case 8 -> channels = (int) Math.max(1, bounded(value, Chambers.COUNT));
            }
        }
    }

    // Absolute bounds for the saved controls. The console also enforces current tier and progression.
    static int max(int kind, int i) {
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

    protected final int dimension() {
        return base().getWorld().provider.dimensionId;
    }

    protected final boolean allowed(BigInteger eu, int ticks) {
        return io.canPay(eu) && (settings[0] == 0 || eu.compareTo(
            BigInteger.TEN.pow(11 + settings[0])
                .multiply(BigInteger.valueOf(ticks)))
            <= 0);
    }

    protected final IGregTechTileEntity base() {
        return host.machine.getBaseMetaTileEntity();
    }

    protected final int tier() {
        return host.tier();
    }

    protected final Runnable ignitionSeed() {
        return host.ignitionSeed();
    }

    protected final void recordFlow(Fluid fluid, long litres) {
        lastFlows.setLong(fluid.getName(), litres);
    }

    final boolean cycle(boolean enabled) {
        io.begin();
        lastParallel = 0;
        return runCycle(enabled && io.owner != null);
    }

    protected abstract boolean runCycle(boolean enabled);

    /** Optional work while a prepaid batch is in progress, after the pending output flush. */
    protected void duringPaidCycle() {}
}
