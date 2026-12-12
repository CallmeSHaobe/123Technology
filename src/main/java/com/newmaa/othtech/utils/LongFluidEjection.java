package com.newmaa.othtech.utils;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

import appeng.api.AEApi;
import appeng.api.config.Actionable;
import appeng.api.storage.IMEInventoryHandler;
import appeng.api.storage.data.IAEFluidStack;
import appeng.util.item.AEFluidStack;
import gregtech.api.interfaces.IOutputHatch;
import gregtech.api.interfaces.IOutputHatchTransaction;
import gregtech.api.interfaces.IOutputTransaction;
import gregtech.api.metatileentity.implementations.MTEHatchVoid;
import gregtech.api.util.GTUtility.FluidId;
import gregtech.common.tileentities.machines.outputme.MTEHatchOutputME;

/** Routes long mB amounts to GT output hatches without building an array of Forge-sized chunks. */
public final class LongFluidEjection {

    // Regular GT tanks have int-sized slots. Limit work even when a third-party hatch accepts only tiny increments.
    private static final int MAX_SLOT_WRITES_PER_FLUID = 64;

    private LongFluidEjection() {}

    /** Simulates a transfer with fluid-overflow protection enabled. */
    public static boolean fits(Map<FluidId, Long> batch, List<? extends IOutputHatch> hatches) {
        return transfer(batch, hatches, true, true).isEmpty();
    }

    /**
     * Returns a new map of undelivered amounts; never modifies the input map. Supply valid, distinct hatches, e.g.
     * from {@code getOutputHatches()}. Call on the server thread: simulation does not commit hatch transactions, but
     * hatch implementations may inspect live state. Explicit void hatches still accept their configured fluids.
     * The caller decides whether to keep or discard the returned remainder.
     */
    public static Map<FluidId, Long> transfer(Map<FluidId, Long> batch, List<? extends IOutputHatch> hatches,
        boolean simulate, boolean protectFluids) {
        Map<FluidId, Long> remaining = new LinkedHashMap<>();
        batch.entrySet()
            .stream()
            .filter(entry -> entry.getValue() > 0)
            .sorted(
                Map.Entry.<FluidId, Long>comparingByValue()
                    .reversed())
            .forEach(entry -> remaining.put(entry.getKey(), entry.getValue()));
        List<IOutputHatch> ordered = new ArrayList<>(hatches);
        ordered.sort(Comparator.comparing(IOutputHatch::getHatchType));
        for (IOutputHatch hatch : ordered) {
            if (remaining.isEmpty()) break;
            if (hatch instanceof MTEHatchOutputME me) {
                transferToME(remaining, me, simulate);
            } else if (hatch instanceof MTEHatchVoid) {
                // The explicit void hatch is an unlimited sink, but only for its configured fluid.
                remaining.keySet()
                    .removeIf(hatch::isFilteredToFluid);
            } else {
                transferToTanks(remaining, hatch, simulate, protectFluids);
            }
        }
        return remaining;
    }

    private static void transferToTanks(Map<FluidId, Long> remaining, IOutputHatch hatch, boolean simulate,
        boolean protectFluids) {
        IOutputHatchTransaction transaction = hatch.createTransaction();
        if (transaction instanceof IOutputTransaction.IRecipeCheckAware recipeCheck)
            recipeCheck.setRecipeCheck(simulate);
        if (transaction instanceof IOutputTransaction.IProtectOutputAware protect)
            protect.setProtectOutput(protectFluids);
        boolean changed = false;
        Iterator<Map.Entry<FluidId, Long>> iterator = remaining.entrySet()
            .iterator();
        while (iterator.hasNext() && transaction.hasAvailableSpace()) {
            var entry = iterator.next();
            FluidId id = entry.getKey();
            if (transaction.isFiltered() && !transaction.isFilteredTo(id)) continue;
            long amount = entry.getValue();
            long total = amount;
            if (transaction.needsTotalParallelData()) {
                total = remaining.entrySet()
                    .stream()
                    .filter(other -> !transaction.isFiltered() || transaction.isFilteredTo(other.getKey()))
                    .mapToLong(Map.Entry::getValue)
                    // This is a capacity hint, not a balance. Do not wrap across distinct fluid totals.
                    .reduce(0L, (sum, next) -> sum > Long.MAX_VALUE - next ? Long.MAX_VALUE : sum + next);
            }
            FluidStack chunk = id.getFluidStack();
            long left = amount;
            for (int i = 0; left > 0 && i < MAX_SLOT_WRITES_PER_FLUID && transaction.hasAvailableSpace(); i++) {
                int offered = (int) Math.min(left, Integer.MAX_VALUE);
                chunk.amount = offered;
                transaction.storePartial(id, chunk, total, amount);
                if (chunk.amount >= offered) break;
                left -= offered - Math.max(0, chunk.amount);
            }
            transaction.complete(id);
            if (left == 0) iterator.remove();
            else entry.setValue(left);
            changed |= left < amount;
        }
        if (!simulate && changed) transaction.commit();
    }

    private static void transferToME(Map<FluidId, Long> remaining, MTEHatchOutputME hatch, boolean simulate) {
        var provider = hatch.getProvider();
        long free = provider.getPhysicalSpace();
        if (free <= 0) return;
        // Unchecked GT ME hatches can accept a batch bigger than their nominal cache when it has some free space.
        long space = provider.getCheckMode() ? free : Long.MAX_VALUE - provider.getCachedAmount();
        IMEInventoryHandler<IAEFluidStack> trialCell = null;
        if (provider.shouldCheckCell()) {
            ItemStack cell = hatch.getCellStack();
            if (cell == null) return;
            trialCell = AEApi.instance()
                .registries()
                .cell()
                .getCellInventory(cell.copy(), null, hatch.getChannel());
            if (trialCell == null) return;
            // One copied cell for all outputs, including the cache already waiting to be flushed. A per-fluid
            // SIMULATE call would repeatedly count the same free cell space for different fluid types.
            for (IAEFluidStack cached : provider.getCacheList()) {
                trialCell.injectItems(cached.copy(), Actionable.MODULATE, hatch.getActionSource());
            }
        }
        Iterator<Map.Entry<FluidId, Long>> iterator = remaining.entrySet()
            .iterator();
        while (iterator.hasNext() && space > 0) {
            var entry = iterator.next();
            IAEFluidStack stack = AEFluidStack.create(
                entry.getKey()
                    .getFluidStack());
            if (!provider.canStore(stack)) continue;
            long accepted = Math.min(entry.getValue(), space);
            if (trialCell != null) {
                stack.setStackSize(accepted);
                IAEFluidStack rejected = trialCell.injectItems(stack, Actionable.MODULATE, hatch.getActionSource());
                if (rejected != null) accepted -= rejected.getStackSize();
            }
            if (accepted <= 0) continue;
            if (!simulate) {
                stack.setStackSize(accepted);
                provider.storePartial(stack, false);
                accepted -= stack.getStackSize();
            }
            space -= accepted;
            long left = entry.getValue() - accepted;
            if (left == 0) iterator.remove();
            else entry.setValue(left);
        }
    }
}
