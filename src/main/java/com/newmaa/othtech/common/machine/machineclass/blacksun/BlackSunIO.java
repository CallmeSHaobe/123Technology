package com.newmaa.othtech.common.machine.machineclass.blacksun;

import java.math.BigInteger;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.newmaa.othtech.common.machine.machineclass.OTHBlackSunMachineBase;

import gregtech.common.misc.WirelessNetworkManager;
import gregtech.common.tileentities.machines.MTEHatchInputME;

/**
 * Direct hatch transactions outside GT recipe processing. A partial ME extraction is held for
 * the next attempt. Production is committed only after every ingredient and all EU are reserved.
 */
public final class BlackSunIO {

    private final OTHBlackSunMachineBase<?> host;
    private final Map<String, Long> pending = new LinkedHashMap<>();
    private final Map<String, Long> reserved = new LinkedHashMap<>();
    private final Map<String, Long> inputs = new LinkedHashMap<>();
    private final Map<String, Long> outputs = new LinkedHashMap<>();
    private BlackSunOutputPlan preview;
    private UUID owner;
    private BigInteger power = BigInteger.ZERO;
    private boolean debugPowered;
    private String status = "idle";

    public BlackSunIO(OTHBlackSunMachineBase<?> host) {
        this.host = host;
    }

    public UUID owner() {
        return owner;
    }

    public String status() {
        return status;
    }

    public BigInteger power() {
        return power;
    }

    public boolean debugPowered() {
        return debugPowered;
    }

    public void restoreReadout(String status, BigInteger power) {
        this.status = status;
        this.power = power;
    }

    public void begin() {
        owner = host.getBaseMetaTileEntity()
            .getOwnerUuid();
        preview = null;
        inputs.clear();
        outputs.clear();
        power = BigInteger.ZERO;
        debugPowered = false;
        status = "idle";
    }

    public void need(Fluid f, long amount) {
        if (amount <= 0) return;
        inputs.merge(f == null ? "" : f.getName(), amount, Math::addExact);
    }

    public void make(Fluid f, long amount) {
        if (amount <= 0) return;
        outputs.merge(f == null ? "" : f.getName(), amount, Math::addExact);
    }

    public boolean fail(String key) {
        status = key;
        return false;
    }

    public boolean canPay(BigInteger amount) {
        return owner != null && (amount.signum() <= 0 || host.hasDebugPower()
            || WirelessNetworkManager.getUserEU(owner)
                .compareTo(amount) >= 0);
    }

    public long available(Fluid f) {
        if (f == null) return 0;
        return reserved.getOrDefault(f.getName(), 0L) + extract(f, Integer.MAX_VALUE, false);
    }

    /** Maintenance can use a partial payment immediately, including a previous incomplete extraction. */
    public long takeUpTo(Fluid fluid, long requested) {
        if (fluid == null || requested <= 0) return 0;
        String key = fluid.getName();
        long held = reserved.getOrDefault(key, 0L);
        long paid = Math.min(held, requested);
        if (paid > 0) {
            if (paid == held) reserved.remove(key);
            else reserved.put(key, held - paid);
        }
        if (paid < requested) paid += extract(fluid, (int) Math.min(Integer.MAX_VALUE, requested - paid), true);
        if (paid > 0) host.getBaseMetaTileEntity()
            .markDirty();
        return paid;
    }

    private int extract(Fluid f, int amount, boolean actual) {
        int left = amount;
        Set<Object> grids = null;
        for (var hatch : host.mInputHatches) {
            if (left == 0) break;
            if (!hatch.isValid() || !hatch.getBaseMetaTileEntity()
                .isAllowedToWork()) continue;
            FluidStack sample = new FluidStack(f, left);
            FluidStack drained = hatch.drain(ForgeDirection.UNKNOWN, sample, actual);
            if (drained == null || !drained.isFluidEqual(sample) || drained.amount <= 0) continue;
            // All ME hatches on a grid see the same stored quantity. Count the grid only after a
            // matching, accessible slot answered. Actual extraction already reduces the network.
            if (!actual && hatch instanceof MTEHatchInputME me) {
                var node = me.getGridNode(ForgeDirection.UNKNOWN);
                if (node == null) continue;
                var grid = node.getGrid();
                if (grid == null) continue;
                if (grids == null) grids = Collections.newSetFromMap(new IdentityHashMap<>());
                if (!grids.add(grid)) continue;
            }
            left -= Math.min(left, drained.amount);
        }
        return amount - left;
    }

    private BlackSunOutputPlan preview() {
        if (preview == null) preview = new BlackSunOutputPlan(host);
        return preview;
    }

    public long room(Fluid fluid) {
        return fluid == null || hasPending() ? 0 : preview().room(fluid);
    }

    /** A trial never drains an input, debits EU or reserves a hatch in the world. */
    public boolean canFit(Map<Fluid, Long> products) {
        return products.isEmpty() || (!hasPending() && preview().fits(products));
    }

    private boolean confirmOutputs() {
        if (outputs.isEmpty()) return true;
        if (hasPending()) return false;
        Map<Fluid, Long> products = new LinkedHashMap<>();
        for (var entry : outputs.entrySet()) {
            Fluid fluid = FluidRegistry.getFluid(entry.getKey());
            if (fluid == null) return false;
            products.put(fluid, entry.getValue());
        }
        // Recheck the entire batch on a fresh snapshot before the first irreversible operation.
        return new BlackSunOutputPlan(host).fits(products);
    }

    public boolean commit(BigInteger total, int ticks) {
        if (!canPay(total)) return fail("power");
        if (!confirmOutputs()) return fail("blocked");
        for (var e : inputs.entrySet()) {
            if (available(FluidRegistry.getFluid(e.getKey())) < e.getValue()) return fail("fuel");
        }
        for (var e : inputs.entrySet()) {
            String key = e.getKey();
            long missing = e.getValue() - reserved.getOrDefault(key, 0L);
            if (missing <= 0) continue;
            int got = extract(FluidRegistry.getFluid(key), Math.toIntExact(missing), true);
            if (got > 0) {
                reserved.merge(key, (long) got, Math::addExact);
                host.getBaseMetaTileEntity()
                    .markDirty();
            }
            if (got < missing) return fail("fuel");
        }
        // Only waive consumption. Keep the real EU/t readout, configured limits and wireless generation.
        boolean charge = total.signum() > 0 && !host.hasDebugPower();
        if ((charge || total.signum() < 0) && !WirelessNetworkManager.addEUToGlobalEnergyMap(owner, total.negate()))
            return fail("power");
        debugPowered = total.signum() > 0 && !charge;
        inputs.forEach((k, v) -> reserved.compute(k, (s, old) -> old.equals(v) ? null : old - v));
        outputs.forEach((k, v) -> pending.merge(k, v, Math::addExact));
        power = total.negate()
            .divide(BigInteger.valueOf(ticks));
        status = "running";
        return true;
    }

    public boolean hasPending() {
        return !pending.isEmpty();
    }

    public long backlog() {
        long n = 0;
        for (long v : pending.values()) n += v;
        return n;
    }

    public void flush() {
        preview = null;
        if (hasPending()) new BlackSunOutputPlan(host).flush(pending);
    }

    public void save(NBTTagCompound tag) {
        saveMap(tag, "pending", pending);
        saveMap(tag, "reserved", reserved);
    }

    public void load(NBTTagCompound tag) {
        preview = null;
        loadMap(tag.getCompoundTag("pending"), pending);
        loadMap(tag.getCompoundTag("reserved"), reserved);
    }

    private static void saveMap(NBTTagCompound tag, String key, Map<String, Long> map) {
        NBTTagCompound data = new NBTTagCompound();
        map.forEach(data::setLong);
        tag.setTag(key, data);
    }

    private static void loadMap(NBTTagCompound tag, Map<String, Long> map) {
        map.clear();
        for (Object key : tag.func_150296_c()) {
            long n = tag.getLong(key.toString());
            if (n > 0) map.put(key.toString(), n);
        }
    }
}
