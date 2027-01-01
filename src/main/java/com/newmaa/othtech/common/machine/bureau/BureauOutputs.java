package com.newmaa.othtech.common.machine.bureau;

import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.FluidStack;

import com.newmaa.othtech.common.blocks.fluids.LiquidSmog;

import gregtech.api.enums.Materials;
import gregtech.api.interfaces.IOutputBusTransaction;
import gregtech.api.metatileentity.implementations.MTEHatchOutput;
import gregtech.api.metatileentity.implementations.MTEHatchOutputBus;
import gregtech.api.util.GTUtility;

/** The bureau only accepts a standard LV bus and two or three single-fluid output hatches. */
public final class BureauOutputs {

    static final int INGOTS = 12;
    static final int LITRES = 123;
    private static final String TAG = "BureauRewards";
    private boolean items;
    private int hydrogen;
    private int chlorine;

    /** Keep using one tank even when full. The other tanks must remain available for the final inspection. */
    public int fillSmog(List<MTEHatchOutput> hatches, int amount) {
        if (amount <= 0 || pending()) return 0;
        FluidStack smog = new FluidStack(LiquidSmog.INSTANCE, amount);
        MTEHatchOutput empty = null;
        MTEHatchOutput locked = null;
        for (MTEHatchOutput hatch : hatches) {
            if (!hatch.isValid() || !hatch.canStoreFluid(smog)) continue;
            if (hatch.getFluid() != null) return fill(hatch, smog);
            if (hatch.getLockedFluid() == LiquidSmog.INSTANCE) locked = hatch;
            else if (empty == null) empty = hatch;
        }
        if (locked != null) return fill(locked, smog);
        return empty == null ? 0 : fill(empty, smog);
    }

    private static int fill(MTEHatchOutput hatch, FluidStack stack) {
        int amount = acceptedFill(stack.amount, hatch.fill(stack, true), hatch::markDirty);
        // Direct fill bypasses GT's transaction callback for "lock to next fluid".
        if (amount > 0 && hatch.isFluidLocked() && hatch.getLockedFluid() == null)
            hatch.setLockedFluid(stack.getFluid());
        return amount;
    }

    static int acceptedFill(int requested, int filled, Runnable markDirty) {
        int amount = Math.max(0, Math.min(requested, filled));
        // GT 2.9.0's MTEBasicTank skips markDirty when topping up an existing tank with a partial fill.
        // The hatch can be in a different chunk from the controller.
        if (amount > 0 && amount < requested) markDirty.run();
        return amount;
    }

    public void beginReward() {
        if (pending()) return;
        items = true;
        hydrogen = chlorine = LITRES;
    }

    public boolean pending() {
        return items || hydrogen > 0 || chlorine > 0;
    }

    /** 0 ready, 1 ingot bus, 2 hydrogen, 3 chlorine, 4 both gases would claim the same hatch. */
    public int rewardProblem(List<MTEHatchOutput> hatches, List<MTEHatchOutputBus> buses) {
        return check(hatches, buses, false);
    }

    public boolean deliver(List<MTEHatchOutput> hatches, List<MTEHatchOutputBus> buses) {
        if (pending()) check(hatches, buses, true);
        return !pending();
    }

    private int check(List<MTEHatchOutput> hatches, List<MTEHatchOutputBus> buses, boolean commit) {
        boolean preview = !pending();
        IOutputBusTransaction metals = null;
        if (preview || items) {
            if (buses.size() != 1) return 1;
            metals = stageIngots(buses.get(0));
            if (metals == null) return 1;
        }
        int h = preview ? LITRES : hydrogen;
        int c = preview ? LITRES : chlorine;
        FluidStack h2 = h > 0 ? Materials.Hydrogen.getGas(h) : null;
        FluidStack cl2 = c > 0 ? Materials.Chlorine.getGas(c) : null;
        int hMask = candidates(hatches, h2);
        int cMask = candidates(hatches, cl2);
        if (h > 0 && hMask == 0) return 2;
        if (c > 0 && cMask == 0) return 3;
        int hSlot = hydrogenSlot(hMask, cMask);
        if (h > 0 && hSlot == 0) return 4;
        if (!commit) return 0;

        if (metals != null) {
            metals.commit();
            items = false;
        }
        if (h > 0) hydrogen -= fill(hatches.get(Integer.numberOfTrailingZeros(hSlot)), h2);
        if (c > 0) chlorine -= fill(hatches.get(Integer.numberOfTrailingZeros(cMask & ~hSlot)), cl2);
        return 0;
    }

    private static int candidates(List<MTEHatchOutput> hatches, FluidStack gas) {
        if (gas == null) return 0;
        int mask = 0;
        for (int i = 0; i < hatches.size(); i++) {
            MTEHatchOutput hatch = hatches.get(i);
            if (hatch.isValid() && hatch.canStoreFluid(gas) && hatch.fill(gas, false) >= gas.amount) mask |= 1 << i;
        }
        return mask;
    }

    /** A single chlorine candidate is reserved first. Both masks may also include unrestricted hatches. */
    static int hydrogenSlot(int hydrogenMask, int chlorineMask) {
        if (Integer.bitCount(chlorineMask) == 1) hydrogenMask &= ~chlorineMask;
        return Integer.lowestOneBit(hydrogenMask);
    }

    private static IOutputBusTransaction stageIngots(MTEHatchOutputBus bus) {
        if (!bus.isValid() || bus.isLocked()) return null;
        ItemStack gold = Materials.Gold.getIngots(INGOTS);
        ItemStack silver = Materials.Silver.getIngots(INGOTS);
        if (GTUtility.isStackInvalid(gold) || GTUtility.isStackInvalid(silver)) return null;
        IOutputBusTransaction trial = bus.createTransaction();
        if (stage(trial, gold) && stage(trial, silver)) return trial;
        // GT fills the first empty slot before later partial stacks. Try allocating that slot to silver instead.
        trial = bus.createTransaction();
        return stage(trial, silver) && stage(trial, gold) ? trial : null;
    }

    private static boolean stage(IOutputBusTransaction trial, ItemStack item) {
        ItemStack stack = item.copy();
        GTUtility.ItemId id = GTUtility.ItemId.create(stack);
        while (stack.stackSize > 0) {
            if (!trial.storePartial(id, stack, 2 * INGOTS, INGOTS)) return false;
        }
        return true;
    }

    public void save(NBTTagCompound nbt) {
        if (!pending()) {
            nbt.removeTag(TAG);
            return;
        }
        NBTTagCompound remaining = new NBTTagCompound();
        remaining.setBoolean("Ingots", items);
        remaining.setInteger("Hydrogen", hydrogen);
        remaining.setInteger("Chlorine", chlorine);
        nbt.setTag(TAG, remaining);
    }

    public void load(NBTTagCompound nbt) {
        NBTTagCompound remaining = nbt.getCompoundTag(TAG);
        items = remaining.getBoolean("Ingots");
        hydrogen = Math.max(0, Math.min(LITRES, remaining.getInteger("Hydrogen")));
        chlorine = Math.max(0, Math.min(LITRES, remaining.getInteger("Chlorine")));
    }
}
