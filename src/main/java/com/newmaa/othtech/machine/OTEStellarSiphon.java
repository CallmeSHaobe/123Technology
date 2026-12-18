package com.newmaa.othtech.machine;

import static com.newmaa.othtech.common.blocks.fluids.BlackSunFluids.*;
import static com.newmaa.othtech.machine.machineclass.blacksun.BlackSunMath.*;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;

import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.newmaa.othtech.common.world.BlackSunProgress;
import com.newmaa.othtech.machine.machineclass.OTHBlackSunMachineBase;
import com.newmaa.othtech.machine.machineclass.blacksun.BlackSunConsole.State;
import com.newmaa.othtech.machine.machineclass.blacksun.BlackSunPresentation;
import com.newmaa.othtech.machine.machineclass.blacksun.BlackSunStructure;
import com.newmaa.othtech.machine.machineclass.blacksun.BlackSunStructure.Layout;

import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.common.misc.spaceprojects.SpaceProjectManager;

@IMetaTileEntity.SkipGenerateDescription
public final class OTEStellarSiphon extends OTHBlackSunMachineBase<OTEStellarSiphon> {

    // ===================== Tuning Constants =====================

    private static final Layout LAYOUT = Layout.SIPHON;
    private static final int CYCLE_TICKS = 20;
    private static final long MAX_ORDER = 39321600000L;
    private static final BlackSunStructure<OTEStellarSiphon> STRUCTURE = new BlackSunStructure<>(
        OTEStellarSiphon.class,
        LAYOUT,
        "SiphonUMV",
        "SiphonUXV");

    private int parallelLog, exactParallel;
    private boolean boostEnabled, orderMode;
    private String target = "";
    private final Map<String, Long> demand = new LinkedHashMap<>();
    private final Map<String, Double> shares = new LinkedHashMap<>();

    // ===================== Constructors =====================

    public OTEStellarSiphon(int id, String name, String regional) {
        super(id, name, regional, STRUCTURE, CYCLE_TICKS);
    }

    private OTEStellarSiphon(String name) {
        super(name, STRUCTURE, CYCLE_TICKS);
    }

    // ===================== NBT =====================

    @Override
    protected void saveMachine(NBTTagCompound t) {
        t.setString("target", target);
        t.setInteger("exactParallel", exactParallel);
        NBTTagCompound orders = new NBTTagCompound();
        demand.forEach(orders::setLong);
        t.setTag("demand", orders);
        NBTTagCompound fractions = new NBTTagCompound();
        shares.forEach(fractions::setDouble);
        t.setTag("shares", fractions);
    }

    @Override
    protected void loadMachine(NBTTagCompound t, int[] controls) {
        parallelLog = controls[1];
        boostEnabled = controls[2] == 1;
        orderMode = controls[4] == 1;
        target = t.getString("target");
        exactParallel = (int) bounded(t.getInteger("exactParallel"), 1024);
        demand.clear();
        NBTTagCompound orders = t.getCompoundTag("demand");
        for (Object key : orders.func_150296_c()) {
            long rate = bounded(orders.getLong(key.toString()), MAX_ORDER);
            if (rate > 0) demand.put(key.toString(), rate);
        }
        NBTTagCompound fractions = t.getCompoundTag("shares");
        shares.clear();
        for (Object key : fractions.func_150296_c()) shares.put(key.toString(), fractions.getDouble(key.toString()));
    }

    // ===================== Controls and Readout =====================

    @Override
    public int[] controlSnapshot() {
        return new int[] { powerLimit, parallelLog, boostEnabled ? 1 : 0, 0, orderMode ? 1 : 0, 0, 0, 0, 0 };
    }

    @Override
    protected boolean applyMachineControl(int key, long value) {
        if (key == 1) {
            if (value < 1 || value > (tier() == 0 ? 64 : 1024)) return false;
            exactParallel = (int) value;
        } else if (key == 2 && value <= 1) boostEnabled = value == 1;
        else if (key == 4 && value <= 1) orderMode = value == 1;
        else return false;
        return true;
    }

    public boolean selectSource(String name, boolean order, long litres) {
        if (litres < 0 || litres > MAX_ORDER) return false;
        if (order || !name.isEmpty()) {
            Fluid fluid = FluidRegistry.getFluid(name);
            if (fluid == null || !name.equals(fluid.getName()) || !sourceRates().containsKey(fluid)) return false;
        }
        target = name;
        orderMode = order;
        if (order) {
            if (litres == 0) demand.remove(name);
            else demand.put(name, litres);
        }
        return true;
    }

    @Override
    public void sampleInputs(long[] inventory) {
        inventory[0] = io.available(polar());
    }

    @Override
    public void fillConsole(State state) {
        state.target = target;
        state.numbers[1] = parallelLimit();
        state.numbers[5] = requested(target);
        var rates = sourceRates();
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
            state.demands[i] = requested(name);
            if (state.paid) state.outputs[i] = delivered(name);
            i++;
        }
    }

    // ===================== Processing Logic =====================

    private int parallelLimit() {
        return Math.min(tier() == 0 ? 64 : 1024, exactParallel == 0 ? 1 << parallelLog : exactParallel);
    }

    private Map<Fluid, Integer> sourceRates() {
        return sources(dimension(), tier());
    }

    private long requested(String name) {
        return demand.getOrDefault(name, 0L);
    }

    private static final Map<World, Map<UUID, Lease>> LEASES = new WeakHashMap<>();

    private static final class Lease {

        final long until;
        final int x, y, z;

        Lease(IGregTechTileEntity base, long until) {
            x = base.getXCoord();
            y = base.getYCoord();
            z = base.getZCoord();
            this.until = until;
        }

        boolean here(IGregTechTileEntity base) {
            return base.getXCoord() == x && base.getYCoord() == y && base.getZCoord() == z;
        }
    }

    @Override
    protected boolean runCycle(boolean enabled) {
        if (!enabled) return false;
        IGregTechTileEntity tile = getBaseMetaTileEntity();
        World world = tile.getWorld();
        UUID team = SpaceProjectManager.getLeader(io.owner());
        long now = world.getTotalWorldTime();
        var leases = LEASES.computeIfAbsent(world, w -> new LinkedHashMap<>());
        Lease lease = leases.get(team);
        if (lease != null && lease.until > now && !lease.here(tile)) return io.fail("occupied");
        int tier = tier();
        if (orderMode && demand.isEmpty()) return io.fail("demand");
        var rates = sourceRates();
        rates.keySet()
            .removeIf(
                f -> orderMode ? !demand.containsKey(f.getName()) : !target.isEmpty() && !target.equals(f.getName()));
        if (rates.isEmpty()) return io.fail("source");
        rates.keySet()
            .removeIf(f -> io.room(f) <= 0);
        if (rates.isEmpty()) return io.fail("blocked");
        int limit = parallelLimit();
        int consumption = tier == 0 ? 10 : 40;
        int boostedLimit = boostEnabled ? (int) Math.min(limit, io.available(polar()) / consumption) : 0;
        if (!allowed(siphon(tier, 1, false), CYCLE_TICKS)) return io.fail("power");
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
        if (!io.commit(siphon(tier, n, boost), CYCLE_TICKS)) return false;
        if (products.getOrDefault(proto(), 0L) > 0) BlackSunProgress.record(tile, 1 << 1);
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
        products.forEach((f, litres) -> recordFlow(f, litres));
        shares.putAll(next);
        leases.put(team, new Lease(tile, now + CYCLE_TICKS));
        lastParallel = n;
        return true;
    }

    private int siphonLimit(Map<Fluid, Integer> rates, SiphonLoad load, int tier, int limit, boolean boosted) {
        int low = 0, high = load.parallel(limit, boosted);
        while (low < high) {
            int n = (low + high + 1) / 2;
            if (allowed(siphon(tier, n, boosted), CYCLE_TICKS)
                && io.canFit(siphonProducts(rates, load, n, boosted, null))) low = n;
            else high = n - 1;
        }
        return low;
    }

    private SiphonLoad requestedLoad(Map<Fluid, Integer> rates) {
        if (!orderMode) return new SiphonLoad(Long.MAX_VALUE);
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
                + (orderMode ? Math.min(io.room(entry.getKey()), demand.get(key)) * ratio
                    : SiphonLoad.shared(entry.getValue(), rates.size(), n, boost));
            result.put(entry.getKey(), (long) amount);
            if (next != null) next.put(key, amount - (long) amount);
        }
        return result;
    }
    // ===================== Structure =====================

    @Override
    public IStructureDefinition<OTEStellarSiphon> getStructureDefinition() {
        return STRUCTURE.definition();
    }

    // ===================== Tooltip =====================

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        return BlackSunPresentation.tooltip(LAYOUT, 21, 53, 41, 21);
    }

    // ===================== Standard Overrides =====================

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity base) {
        return new OTEStellarSiphon(mName);
    }

}
