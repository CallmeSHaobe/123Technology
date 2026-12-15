package com.newmaa.othtech.machine.machineclass.blacksun;

import static com.newmaa.othtech.machine.machineclass.blacksun.BlackSunFluids.*;
import static com.newmaa.othtech.machine.machineclass.blacksun.BlackSunMath.*;

import java.math.BigInteger;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.fluids.Fluid;

import com.newmaa.othtech.common.dimensions.RegisterDimensions;
import com.newmaa.othtech.common.dimensions.solar.SolarCoreLoader;

import gregtech.common.misc.spaceprojects.SpaceProjectManager;

/** Server-owned state. One complete prepaid cycle per dispatch. */
final class BlackSunProcess {

    private final BlackSunController host;
    final BlackSunIO io;
    final int[] settings = new int[9];
    long stock, halfV;
    double mass, fatigue;
    private double fraction, mediumCredit, voidFraction, maintenanceCredit;
    private int idle, mediumType, normalCarry, stableCarry;
    private boolean frozen;

    // Snapshot what this batch paid for, before hatches flush or a player edits the next run.
    // A and B hold per-machine quantities, not outstanding IO or credits.
    private NBTTagCompound lastBatch = new NBTTagCompound();
    // Keep the detailed breakdown for the open console out of the compact Waila packet.
    private NBTTagCompound lastFlows = new NBTTagCompound();

    NBTTagCompound lastBatch() {
        return lastBatch;
    }

    long delivered(String name) {
        return lastFlows.getLong(name);
    }

    private void describeBatch(long primary, long secondary, long retained, Fluid fluid, boolean boost) {
        lastBatch = new NBTTagCompound();
        lastFlows = new NBTTagCompound();
        lastBatch.setLong("a", primary);
        lastBatch.setLong("b", secondary);
        lastBatch.setLong("retain", retained);
        if (fluid != null) lastBatch.setString("fluid", fluid.getName());
        lastBatch.setBoolean("boost", boost);
        if (io.debugPowered) lastBatch.setBoolean("debugPower", true);
    }

    private int blendPhase, blendRecipe;
    private final Chambers chambers = new Chambers();
    long active, reflux;
    private long activeLimit, seedTarget, rateLimit;
    private int channels = Chambers.COUNT;
    private int exactParallel;
    private final Map<String, Long> demand = new LinkedHashMap<>();
    String target = "";
    private final Map<String, Double> shares = new LinkedHashMap<>();
    private static final Map<World, Map<UUID, Lease>> LEASES = new WeakHashMap<>();

    private static final class Lease {

        long until;
        final int x, y, z;

        Lease(BlackSunController h, long until) {
            var base = h.getBaseMetaTileEntity();
            x = base.getXCoord();
            y = base.getYCoord();
            z = base.getZCoord();
            this.until = until;
        }

        boolean here(BlackSunController h) {
            var base = h.getBaseMetaTileEntity();
            return base.getXCoord() == x && base.getYCoord() == y && base.getZCoord() == z;
        }
    }

    BlackSunProcess(BlackSunController h) {
        host = h;
        io = new BlackSunIO(h);
        if (h.kind == 1) {
            settings[4] = 6;
            settings[5] = 6;
        }
        if (h.kind == 3) settings[2] = 9;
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

    long seedCapacity() {
        return host.tier == 0 ? 10000000000L : 1000000000000L;
    }

    private int parallelLimit() {
        return Math.min(host.tier == 0 ? 64 : 1024, exactParallel == 0 ? 1 << settings[1] : exactParallel);
    }

    Map<Fluid, Integer> sourceRates() {
        return sources(dimension(), host.tier);
    }

    long requested(String name) {
        return demand.getOrDefault(name, 0L);
    }

    long number(int key) {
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
            if (key == 1) exactParallel = (int) Math.max(1, bounded(value, host.tier == 0 ? 64 : 1024));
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

    private int dimension() {
        return host.getBaseMetaTileEntity()
            .getWorld().provider.dimensionId;
    }

    private boolean allowed(BigInteger eu, int ticks) {
        return io.canPay(eu) && (settings[0] == 0 || eu.compareTo(
            BigInteger.TEN.pow(11 + settings[0])
                .multiply(BigInteger.valueOf(ticks)))
            <= 0);
    }

    boolean cycle(boolean enabled) {
        io.begin();
        lastParallel = 0;
        if (io.owner == null) enabled = false;
        switch (host.kind) {
            case 0:
                return enabled && siphonCycle();
            case 1: {
                double before = fatigue;
                if (!enabled || dimension() != SolarCoreLoader.id()) {
                    if (stock > 0) freeze();
                    fatigue = Math.max(0, before - 25000);
                    return io.fail(enabled ? "dimension" : frozen ? "frozen" : "idle");
                }
                flushReflux();
                boolean ok = breed();
                if (!ok) {
                    fatigue = Math.max(0, before - 25000);
                    if (stock > 0 && !frozen) {
                        String cause = io.status;
                        io.begin();
                        BigInteger upkeep = energy(restraint(active), 20);
                        if (++idle >= 60 || !allowed(upkeep, 20) || !io.commit(upkeep, 20)) freeze();
                        io.status = frozen ? "frozen" : cause;
                    }
                }
                return ok;
            }
            case 2: {
                if (enabled && annihilate()) return true;
                if (mass > 0) maintain(1);
                return false;
            }
            default:
                return enabled && regenerate();
        }
    }

    private boolean siphonCycle() {
        World world = host.getBaseMetaTileEntity()
            .getWorld();
        UUID team = SpaceProjectManager.getLeader(io.owner);
        long now = world.getTotalWorldTime();
        var leases = LEASES.computeIfAbsent(world, w -> new LinkedHashMap<>());
        Lease lease = leases.get(team);
        if (lease != null && lease.until > now && !lease.here(host)) return io.fail("occupied");
        int tier = host.tier;
        if (settings[4] == 1 && demand.isEmpty()) return io.fail("demand");
        var rates = sourceRates();
        rates.keySet()
            .removeIf(
                f -> settings[4] == 1 ? !demand.containsKey(f.getName())
                    : !target.isEmpty() && !target.equals(f.getName()));
        if (rates.isEmpty()) return io.fail("source");
        rates.keySet()
            .removeIf(f -> io.room(f) <= 0);
        if (rates.isEmpty()) return io.fail("blocked");
        int limit = parallelLimit();
        int consumption = tier == 0 ? 10 : 40;
        int boostedLimit = settings[2] == 1 ? (int) Math.min(limit, io.available(polar()) / consumption) : 0;
        if (!allowed(siphon(tier, 1, false), 20)) return io.fail("power");
        // Drop the most constrained outlet only if the smallest whole cycle cannot fit.
        SiphonLoad load = requestedLoad(rates);
        while (!io.canFit(siphonProducts(rates, load, 1, false, null))) {
            Fluid worst = null;
            double ratio = Double.POSITIVE_INFINITY;
            for (var entry : rates.entrySet()) {
                double r = (double) io.room(entry.getKey()) / entry.getValue();
                if (r < ratio) {
                    worst = entry.getKey();
                    ratio = r;
                }
            }
            rates.remove(worst);
            if (rates.isEmpty()) return io.fail("blocked");
            load = requestedLoad(rates);
        }
        int plain = siphonLimit(rates, load, tier, limit, false);
        int enhanced = siphonLimit(rates, load, tier, boostedLimit, true);
        boolean boost = load.preferBoost(tier, plain, enhanced);
        int n = boost ? enhanced : plain;
        if (n == 0) return io.fail("blocked");
        if (boost) io.need(polar(), (long) n * consumption);
        Map<String, Double> next = new LinkedHashMap<>();
        Map<Fluid, Long> products = siphonProducts(rates, load, n, boost, next);
        products.forEach(io::make);
        if (!io.commit(siphon(tier, n, boost), 20)) return false;
        if (products.getOrDefault(proto(), 0L) > 0) BlackSunProgress.record(host.getBaseMetaTileEntity(), 1 << 1);
        long amount = 0;
        Fluid only = null;
        int kinds = 0;
        for (var product : products.entrySet()) {
            if (product.getValue() <= 0) continue;
            amount += product.getValue();
            only = product.getKey();
            kinds++;
        }
        describeBatch(amount, kinds, 0, kinds == 1 ? only : null, boost);
        products.forEach((f, litres) -> lastFlows.setLong(f.getName(), litres));
        shares.putAll(next);
        leases.put(team, new Lease(host, now + 20));
        lastParallel = n;
        return true;
    }

    private int siphonLimit(Map<Fluid, Integer> rates, SiphonLoad load, int tier, int limit, boolean boosted) {
        int low = 0, high = load.parallel(limit, boosted);
        while (low < high) {
            int n = (low + high + 1) / 2;
            if (allowed(siphon(tier, n, boosted), 20) && io.canFit(siphonProducts(rates, load, n, boosted, null)))
                low = n;
            else high = n - 1;
        }
        return low;
    }

    private SiphonLoad requestedLoad(Map<Fluid, Integer> rates) {
        if (settings[4] == 0) return new SiphonLoad(Long.MAX_VALUE);
        long sum = 0;
        for (var entry : rates.entrySet()) {
            String key = entry.getKey()
                .getName();
            sum += SiphonLoad.demand(Math.min(io.room(entry.getKey()), demand.get(key)), entry.getValue());
        }
        return new SiphonLoad(sum);
    }

    private Map<Fluid, Long> siphonProducts(Map<Fluid, Integer> rates, SiphonLoad load, int n, boolean boost,
        Map<String, Double> next) {
        Map<Fluid, Long> result = new LinkedHashMap<>();
        double ratio = load.fraction(n, boost);
        for (var entry : rates.entrySet()) {
            String key = entry.getKey()
                .getName();
            double amount = shares.getOrDefault(key, 0D)
                + (settings[4] == 1 ? Math.min(io.room(entry.getKey()), demand.get(key)) * ratio
                    : SiphonLoad.shared(entry.getValue(), rates.size(), n, boost));
            result.put(entry.getKey(), (long) amount);
            if (next != null) next.put(key, amount - (long) amount);
        }
        return result;
    }

    int lastParallel;

    private void freeze() {
        frozen = true;
        active = chambers.distribute(stock, seedCapacity(), 0, channels);
    }

    // One bounded, already-paid return pass for single-fluid hatches. Once moved into
    // the IO queue a litre belongs only to that queue, including on a partial ME flush.
    void flushReflux() {
        if (reflux <= 0 || io.hasPending() || dimension() != SolarCoreLoader.id()) return;
        io.begin();
        long amount = Math.min(reflux, io.room(half()));
        if (amount > 0) {
            io.make(half(), amount);
            if (io.commit(BigInteger.ZERO, 20)) {
                reflux -= amount;
                host.getBaseMetaTileEntity()
                    .markDirty();
                io.flush();
            }
        }
        io.begin();
    }

    private boolean fitsTogether(long normal, long stable) {
        Map<Fluid, Long> products = new LinkedHashMap<>();
        products.put(half(), normal);
        products.put(full(), stable);
        return io.canFit(products);
    }

    // Reduce both legs together on a shared ME cache. Round via the same carry
    // calculation as normal batches, so small caches do not skew the blend.
    private Split fitMixed(Split plan, long free, int percent, long capacity) {
        if (plan.normal == 0 || plan.stable == 0 || fitsTogether(plan.normal, plan.stable)) return plan;
        if (!fitsTogether(1, 1)) return plan;
        long lo = 0, hi = free;
        Split best = null;
        while (lo < hi) {
            long mid = (lo + hi + 1) / 2;
            Split trial = new Split(mid, percent, normalCarry, stableCarry, capacity, plan.normal, plan.stable, false);
            if (trial.stable == 0 || trial.normal == 0 || fitsTogether(trial.normal, trial.stable)) {
                lo = mid;
                best = trial;
            } else hi = mid - 1;
        }
        return best == null ? plan : best;
    }

    private boolean breed() {
        if (reflux != 0 || io.hasPending()) return io.fail("blocked");
        int tier = host.tier;
        long cap = seedCapacity();
        long goal = number(5);
        int mode = settings[1];
        // The seed is transferred to inventory, not counted as new output.
        long seed = Math.min(Math.max(0, goal - stock), io.available(half()));
        if (seed > 0) {
            io.need(half(), seed);
            if (!io.commit(BigInteger.ZERO, 20)) return false;
            stock += seed;
            io.begin();
        }
        if (stock == 0) return io.fail("seed");
        long live = chambers.distribute(stock, cap, activeLimit == 0 ? cap : activeLimit, channels);
        if (!frozen) active = Math.min(live, active + seed);
        long warming = live - active;
        BigInteger thaw = warming > 0 ? energy(restraint(warming), 6000) : BigInteger.ZERO;
        int log = settings[4];
        while (log >= 0 && !allowed(energy(excitation(tier, live, 1 << log), 20).add(thaw), 20)) {
            if (mode == 3) return io.fail("power");
            log--;
        }
        if (log < 0) return io.fail("power");
        int med = log == 0 ? 0 : settings[3];
        int percent = tier == 0 ? 0 : settings[2] * 10;
        long capacity = io.available(proto());
        long toKeep = Math.max(0, goal - stock);
        if (mode == 2 && toKeep == 0) return io.fail("target");
        long halfRoom = io.room(half()), fullRoom = tier == 0 ? 0 : io.room(full());
        long keep, normal, stable, fluidCost, returnHalf;
        double carry = 0, credit = 0;
        Split split;
        long primeAvailable = tier == 0 ? 0 : io.available(prime());
        for (;;) {
            double physical = production(tier, live, log, med, fatigue) * 16 + fraction;
            long total = Math.min(capacity, (long) physical);
            if (rateLimit > 0) total = Math.min(total, rateLimit * 16);
            keep = Math.min(toKeep, total);
            long free = total - keep;
            split = new Split(
                free,
                percent,
                normalCarry,
                stableCarry,
                capacity - keep,
                halfRoom,
                Math.min(fullRoom, primeAvailable),
                mode == 0);
            split = fitMixed(split, free, percent, capacity - keep);
            normal = split.normal;
            stable = split.stable;
            // A single-fluid tank needs two passes. Both are paid for only once.
            returnHalf = normal > 0 && stable > 0 && !fitsTogether(normal, stable) ? normal : 0;
            double cost = mediumCost((keep + normal) / 16D + stable, log, med);
            double old = med == mediumType ? mediumCredit : 0;
            fluidCost = Math.max(0, (long) Math.ceil(cost - old));
            credit = old + fluidCost - cost;
            if (med != 0 && io.available(medium(med)) < fluidCost + (med == 2 ? stable : 0)) {
                med = 0;
                continue;
            }
            carry = physical - Math.floor(physical);
            if (mode == 0 && log > 0 && physical > Math.max(1, keep + normal + 16 * stable) * 2.0) {
                log--;
                if (log == 0) med = 0;
                continue;
            }
            break;
        }
        long actual = keep + normal + 16 * stable;
        if (actual == 0) {
            boolean partial = carry > fraction || split.normalCarry > normalCarry || split.stableCarry > stableCarry;
            if (capacity == 0 || (percent == 100 && toKeep == 0 && (primeAvailable == 0 || capacity < 16)))
                return io.fail("fuel");
            if (!partial || (toKeep == 0 && !((percent < 100 && halfRoom > 0)
                || (percent > 0 && fullRoom > 0 && primeAvailable > 0 && capacity >= 16)))) return io.fail("blocked");
        }
        io.need(proto(), actual);
        io.need(prime(), stable);
        io.need(medium(med), fluidCost);
        io.make(half(), normal - returnHalf);
        io.make(full(), stable);
        BigInteger bill = energy(excitation(tier, live, 1 << log), 20).add(thaw);
        if (!io.commit(bill, 20)) return false;
        describeBatch(normal, stable, keep, null, false);
        lastBatch.setInteger("medium", med);
        lastBatch.setLong("mediumCost", fluidCost);
        reflux = returnHalf;
        stock += keep;
        active = chambers.distribute(stock, cap, activeLimit == 0 ? cap : activeLimit, channels);
        idle = 0;
        frozen = false;
        fraction = carry;
        normalCarry = split.normalCarry;
        stableCarry = split.stableCarry;
        mediumCredit = credit;
        mediumType = med;
        fatigue = Math.max(0, fatigue + actual / 16D - 25000);
        lastParallel = 1 << log;
        return true;
    }

    private boolean annihilate() {
        Runnable consumeSeed = null;
        double initialMass = mass;
        if (initialMass <= 0) {
            consumeSeed = host.ignitionSeed();
            if (consumeSeed == null) return io.fail("ignite");
            initialMass = 1;
        }
        boolean advanced = settings[1] == 1;
        int tier = host.tier;
        if (advanced && tier == 0) return io.fail("tier");
        Fluid fuel = advanced ? full() : half();
        long max = (long) (1250 * initialMass);
        long amount = Math.min(io.available(fuel), max / (advanced ? 16 : 1));
        int[] weights = new int[7];
        int sum = 0;
        for (int slot = 0; slot <= tier; slot++) {
            int id = settings[slot + 2] - 1;
            if (id < 0) continue;
            int weight = 1 + settings[slot + 5];
            weights[id] += weight;
            sum += weight;
        }
        if (sum == 0 || amount == 0) return io.fail("fuel");
        long[] available = new long[weights.length];
        int recipe = 0;
        for (int i = 0; i < weights.length; i++) {
            recipe = 34 * recipe + weights[i];
            if (weights[i] > 0) available[i] = io.available(positive(i));
        }
        Blend blend = new Blend(weights, recipe == blendRecipe ? blendPhase : 0);
        long room = io.room(voidFluid());
        if (room == 0) return io.fail("blocked");
        long carry = Math.round(voidFraction * 100);
        int scale = advanced ? 16 : 1;
        amount = blend.fit(amount, available, room, carry, scale);
        if (amount == 0) {
            // Even one litre of fuel can yield several litres of Nullity. Probe the next blend slot only.
            blend.allocate(1);
            return io.fail(blend.residue(carry, scale) / 100 > room ? "blocked" : "fuel");
        }
        double alpha = 0, growth = 0;
        for (int i = 0; i < weights.length; i++) {
            long share = blend.used[i];
            if (share == 0) continue;
            io.need(positive(i), share);
            alpha += share * exponent(i, initialMass) / amount;
            growth += share * GROWTH[i] / amount;
        }
        long equivalent = amount * (advanced ? 16 : 1);
        double load = equivalent / (1250 * initialMass);
        double divert = settings[8] / 20D;
        double gross = (advanced ? 4e10 : 1e10) * Math.pow(equivalent, alpha);
        BigInteger delivered = java.math.BigDecimal.valueOf(gross * (1 - divert))
            .movePointRight(2)
            .toBigInteger();
        long waste = blend.residue(carry, scale);
        io.need(fuel, amount);
        io.make(voidFluid(), waste / 100);
        if (!io.commit(delivered.negate(), 100)) return false;
        if (consumeSeed != null) {
            consumeSeed.run();
            mass = initialMass;
        }
        describeBatch(amount, waste / 100, 0, fuel, false);
        for (int i = 0; i < blend.used.length; i++) {
            if (blend.used[i] > 0) lastFlows.setLong(positive(i).getName(), blend.used[i]);
        }
        voidFraction = (waste % 100) / 100D;
        blendPhase = blend.allocate(amount);
        blendRecipe = recipe;
        if (load < .1) {
            double required = maintain(1 - load * 10);
            lastBatch.setDouble("upkeep", required / 5);
        } else mass = grow(mass, tier, 5 * ((load - .1) / .9) * (1 + 7 * divert) * growth);
        lastParallel = 1;
        return true;
    }

    // Return demand for the five-second interval before credit, partial payment or mass loss.
    private double maintain(double deficit) {
        double required = mass * 50 * deficit;
        if (required <= 0) return 0;
        String state = io.status;
        BigInteger power = io.power;
        io.begin();
        maintenanceCredit += io.takeUpTo(spacetime(), Math.max(0, (long) Math.ceil(required - maintenanceCredit)));
        double used = Math.min(required, maintenanceCredit);
        maintenanceCredit -= used;
        if (used < required) mass = decay(mass, 5 * deficit * (1 - used / required));
        io.status = state;
        io.power = power;
        return required;
    }

    private boolean regenerate() {
        if (dimension() != RegisterDimensions.ID_DIM) return io.fail("dimension");
        boolean high = host.tier > 0;
        long limit = high ? 4000000000L : 200000000L;
        long feed = Math.min(Math.min(io.available(voidFluid()), high ? 500000 : 20000), (limit - halfV) / 2);
        if (feed > 0) {
            io.need(voidFluid(), feed);
            if (!io.commit(BigInteger.ZERO, 20)) return false;
            halfV += 2 * feed;
            io.begin();
        }
        int recipe = settings[1];
        int d = depth(halfV, host.tier);
        if (recipe == 11 ? !high || d < 6 : d < DEPTH[recipe]) return io.fail("tier");
        int n = Math.min(1 << (d - 1), 1 << settings[2]);
        long units = Math.max(0, halfV - reserve(settings[3]));
        boolean down = recipe == 11;
        int unitCost = down ? 2 : HALF_V[recipe];
        Fluid out = regenerated(recipe);
        if (!down && recipe > 0
            && !BlackSunProgress.knows(
                host.getBaseMetaTileEntity()
                    .getWorld(),
                io.owner,
                recipe))
            return io.fail("sample");
        long room = io.room(out);
        int outputPerUnit = down ? 12 : 1;
        if (room < outputPerUnit) return io.fail("blocked");
        long litres = Math.min(units / unitCost, Math.min((down ? 1024 : 2048L * n / unitCost), room / outputPerUnit));
        if (down) litres = Math.min(litres, io.available(full()));
        if (litres <= 0) return io.fail("fuel");
        BigInteger price = BigInteger.valueOf(EU_PER_HALF_V * unitCost);
        long lo = 0, hi = litres;
        while (lo < hi) {
            long mid = (lo + hi + 1) / 2;
            if (allowed(price.multiply(BigInteger.valueOf(mid)), 20)) lo = mid;
            else hi = mid - 1;
        }
        if (lo == 0) return io.fail("power");
        if (down) io.need(full(), lo);
        io.make(out, lo * outputPerUnit);
        if (!io.commit(price.multiply(BigInteger.valueOf(lo)), 20)) return false;
        describeBatch(lo * outputPerUnit, lo * unitCost, 0, out, false);
        halfV -= lo * unitCost;
        lastParallel = (int) ((lo * unitCost + 2047) / 2048);
        return true;
    }
}
