package com.newmaa.othtech.common.machine.machineclass.blacksun;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.newmaa.othtech.common.machine.machineclass.OTHBlackSunMachineBase;

import appeng.api.AEApi;
import appeng.api.config.Actionable;
import appeng.api.storage.IMEInventoryHandler;
import appeng.api.storage.data.IAEFluidStack;
import appeng.util.item.AEFluidStack;
import appeng.util.item.AEFluidStackType;
import gregtech.api.metatileentity.implementations.MTEHatchOutput;
import gregtech.common.tileentities.machines.outputme.MTEHatchOutputME;

/**
 * One server-side snapshot per planning pass. Probes are reused by the parallelism search. Allocation
 * is private to each trial, so two fluids cannot both spend the same empty tank or ME cache space.
 */
final class BlackSunOutputPlan {

    // Largest possible one-second batch is 39,321,600,000 L. Bound the work for legacy NBT too.
    private static final long MAX_TRANSFER = 20L * Integer.MAX_VALUE;
    private final OTHBlackSunMachineBase<?> host;
    private final List<Port> ports = new ArrayList<>();

    BlackSunOutputPlan(OTHBlackSunMachineBase<?> host) {
        this.host = host;
        for (MTEHatchOutput hatch : host.mOutputHatches) {
            if (hatch.isValid()) ports.add(new Port(hatch));
        }
    }

    long room(Fluid fluid) {
        long total = 0;
        for (Port port : ports) total += port.room(fluid);
        return total;
    }

    boolean fits(Map<Fluid, Long> products) {
        return allocate(products, null);
    }

    void flush(Map<String, Long> pending) {
        Map<Fluid, Long> products = new LinkedHashMap<>();
        for (var entry : pending.entrySet()) {
            Fluid fluid = FluidRegistry.getFluid(entry.getKey());
            if (fluid != null) products.put(fluid, entry.getValue());
        }
        allocate(products, pending);
    }

    /** Prefer restricted hatches and hard-to-place fluids over unrestricted ones in both passes. */
    private boolean allocate(Map<Fluid, Long> products, Map<String, Long> pending) {
        boolean write = pending != null;
        List<Fluid> fluids = new ArrayList<>();
        Map<Fluid, Integer> choices = new HashMap<>();
        List<Budget> budgets = new ArrayList<>();
        for (Port port : ports) budgets.add(new Budget(port));
        for (var entry : products.entrySet()) {
            Fluid fluid = entry.getKey();
            if (entry.getValue() <= 0) continue;
            if (fluid == null) return false;
            int count = 0;
            long space = 0;
            for (Budget budget : budgets) {
                long possible = budget.port.room(fluid);
                if (possible <= 0) continue;
                budget.options++;
                space += possible;
                count++;
            }
            if (!write && space < entry.getValue()) return false;
            if (count != 0) {
                choices.put(fluid, count);
                fluids.add(fluid);
            }
        }
        fluids.sort(
            Comparator.<Fluid>comparingInt(choices::get)
                .thenComparing(
                    Comparator.comparingLong(products::get)
                        .reversed()));
        if (fluids.size() == 2) assignTanks(budgets, fluids.get(0), fluids.get(1), products);
        for (Fluid fluid : fluids) {
            long requested = products.get(fluid);
            budgets.sort(
                Comparator.<Budget>comparingInt(b -> b.options)
                    .thenComparingLong(b -> b.bestFit(fluid, requested)));
            long left = requested;
            for (Budget budget : budgets) {
                long amount = budget.reserve(fluid, left);
                if (amount == 0) continue;
                left -= amount;
                if (write) publish(budget.port.hatch, fluid, amount, pending);
                if (left == 0) break;
            }
            if (left != 0 && !write) return false;
        }
        return true;
    }

    // For a blend, claiming the largest available tank first can needlessly throttle both outputs.
    // Try the possible assignments of ordinary tanks (at most nine panel positions). ME caches can
    // share their remaining space, but storage cells with type limits still need the live-copy probe.
    private static void assignTanks(List<Budget> budgets, Fluid a, Fluid b, Map<Fluid, Long> products) {
        List<Budget> tanks = new ArrayList<>();
        long leftA = products.get(a);
        long leftB = products.get(b);
        long shared = 0;
        for (Budget budget : budgets) {
            Port port = budget.port;
            if (budget.options < 2) {
                leftA -= port.room(a);
                leftB -= port.room(b);
            } else if (port.me == null) tanks.add(budget);
            else if (port.checkCell) return;
            else shared += port.capacity;
        }
        if (tanks.isEmpty() || Math.max(0, leftA) <= shared - Math.max(0, leftB)) return;
        long[] capacities = new long[tanks.size()];
        for (int i = 0; i < tanks.size(); i++) {
            Port port = tanks.get(i).port;
            capacities[i] = port.room(a);
            if (capacities[i] != port.room(b)) return;
        }
        int mask = BlackSunMath.assignOutputTanks(leftA, leftB, shared, capacities);
        if (mask < 0) return;
        for (int i = 0; i < tanks.size(); i++) {
            Budget tank = tanks.get(i);
            tank.assigned = (mask & (1 << i)) == 0 ? a : b;
            tank.options = 1;
        }
    }

    private void publish(MTEHatchOutput hatch, Fluid fluid, long amount, Map<String, Long> pending) {
        String key = fluid.getName();
        while (amount > 0 && hatch.isValid()) {
            int chunk = (int) Math.min(Integer.MAX_VALUE, amount);
            FluidStack stack = new FluidStack(fluid, chunk);
            if (!hatch.canStoreFluid(stack)) break;
            int accepted = Math.min(chunk, hatch.fill(stack, true));
            if (accepted <= 0) break;
            // Direct fill bypasses StandardOutputHatchTransaction.commit's first-fluid lock.
            if (!(hatch instanceof MTEHatchOutputME) && hatch.isFluidLocked() && hatch.getLockedFluid() == null)
                hatch.setLockedFluid(fluid);
            // Write each receipt back immediately. If storage changed under us, retry only the remainder.
            long left = pending.get(key) - accepted;
            if (left == 0) pending.remove(key);
            else pending.put(key, left);
            host.getBaseMetaTileEntity()
                .markDirty();
            if (accepted != chunk) break;
            amount -= accepted;
        }
    }

    private static final class Port {

        final MTEHatchOutput hatch;
        final MTEHatchOutputME me;
        final long capacity;
        final boolean checkCell;
        final Map<Fluid, Long> probes = new HashMap<>();

        Port(MTEHatchOutput hatch) {
            this.hatch = hatch;
            me = hatch instanceof MTEHatchOutputME output ? output : null;
            checkCell = me != null && me.shouldCheckCell();
            if (me == null) {
                capacity = Math.max(0, (long) hatch.getCapacity() - hatch.getFluidAmount());
            } else {
                long space = Math.max(
                    0,
                    me.getProvider()
                        .getPhysicalSpace());
                // GT admits all chunks of one same-tick batch when checking is off. Never start
                // a new batch with a full cache, and keep the provider's long counter in range.
                if (!me.getCheckMode() && space > 0) space = Long.MAX_VALUE - Math.max(
                    0L,
                    me.getProvider()
                        .getCachedAmount());
                capacity = Math.min(MAX_TRANSFER, space);
            }
        }

        long room(Fluid fluid) {
            return probes.computeIfAbsent(fluid, this::probe);
        }

        private long probe(Fluid fluid) {
            if (capacity == 0 || !hatch.canStoreFluid(new FluidStack(fluid, 1))) return 0;
            if (checkCell) return insert(copyCell(), fluid, capacity, Actionable.SIMULATE);
            int limit = (int) Math.min(capacity, Integer.MAX_VALUE);
            int accepted = hatch.fill(new FluidStack(fluid, limit), false);
            return accepted == limit ? capacity : Math.max(0, accepted);
        }

        // GT's recipe-check transaction flushes the real cache. Probe a detached copy instead,
        // replaying previously queued fluids before testing additional types or amounts.
        @SuppressWarnings("unchecked")
        private IMEInventoryHandler<IAEFluidStack> copyCell() {
            var stack = me.getCellStack();
            if (stack == null) return null;
            IMEInventoryHandler<IAEFluidStack> cell = AEApi.instance()
                .registries()
                .cell()
                .getCellInventory(stack.copy(), null, AEFluidStackType.FLUID_STACK_TYPE);
            if (cell == null) return null;
            for (IAEFluidStack queued : me.getProvider()
                .getCacheList()) {
                IAEFluidStack rejected = cell.injectItems(queued.copy(), Actionable.MODULATE, me.getActionSource());
                if (rejected != null && rejected.getStackSize() > 0) return null;
            }
            return cell;
        }

        private long insert(IMEInventoryHandler<IAEFluidStack> cell, Fluid fluid, long amount, Actionable mode) {
            if (cell == null) return 0;
            IAEFluidStack request = AEFluidStack.create(new FluidStack(fluid, 1));
            request.setStackSize(amount);
            IAEFluidStack rejected = cell.injectItems(request, mode, me.getActionSource());
            return rejected == null ? amount : Math.max(0, amount - rejected.getStackSize());
        }
    }

    private static final class Budget {

        final Port port;
        int options;
        long free;
        Fluid assigned;
        IMEInventoryHandler<IAEFluidStack> cell;

        Budget(Port port) {
            this.port = port;
            free = port.capacity;
        }

        long bestFit(Fluid fluid, long requested) {
            long amount = Math.min(free, port.room(fluid));
            // Smallest tank that fits. If the fluid needs splitting, take the largest first.
            return amount >= requested ? amount - requested : Long.MAX_VALUE - amount;
        }

        long reserve(Fluid fluid, long requested) {
            if (assigned != null && assigned != fluid) return 0;
            long amount = Math.min(requested, Math.min(free, port.room(fluid)));
            if (amount <= 0) return 0;
            if (port.checkCell && options > 1) {
                if (cell == null) cell = port.copyCell();
                amount = port.insert(cell, fluid, amount, Actionable.MODULATE);
            }
            free = port.me == null ? 0 : free - amount;
            return amount;
        }
    }
}
