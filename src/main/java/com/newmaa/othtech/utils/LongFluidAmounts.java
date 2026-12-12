package com.newmaa.othtech.utils;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.fluids.FluidStack;

import gregtech.api.util.GTUtility.FluidId;

/** Compact fluid quantities in mB, keyed by fluid and NBT (not stack size). No hatch or machine state is needed. */
public final class LongFluidAmounts {

    private static final String AMOUNT_KEY = "AmountLong";

    private LongFluidAmounts() {}

    /** Adds a Forge stack using its amount; empty or absent stacks contribute nothing. */
    public static void add(Map<FluidId, Long> amounts, FluidStack stack) {
        if (stack != null && stack.amount > 0) add(amounts, FluidId.create(stack), stack.amount);
    }

    /** Adds mB to an existing total. Use amount-independent IDs, e.g. {@link FluidId#create(FluidStack)}. */
    public static void add(Map<FluidId, Long> amounts, FluidId fluid, long amount) {
        if (amount < 0) throw new IllegalArgumentException("Fluid amount cannot be negative");
        if (amount > 0) amounts.merge(Objects.requireNonNull(fluid), amount, Math::addExact);
    }

    /** Returns a scaled copy, without building int-sized stacks or wrapping on overflow. */
    public static Map<FluidId, Long> scaled(Map<FluidId, Long> amounts, long multiplier) {
        if (multiplier < 0) throw new IllegalArgumentException("Fluid multiplier cannot be negative");
        Map<FluidId, Long> scaled = new LinkedHashMap<>();
        amounts.forEach((fluid, amount) -> add(scaled, fluid, Math.multiplyExact(amount, multiplier)));
        return scaled;
    }

    /** Writes one record per fluid identity using a Forge stack only as the fluid/NBT descriptor. */
    public static NBTTagList writeToNBT(Map<FluidId, Long> amounts) {
        NBTTagList fluids = new NBTTagList();
        amounts.forEach((id, amount) -> {
            if (amount <= 0) return;
            NBTTagCompound entry = id.getFluidStack()
                .writeToNBT(new NBTTagCompound());
            entry.setLong(AMOUNT_KEY, amount);
            fluids.appendTag(entry);
        });
        return fluids;
    }

    /** Reads the compact format, ignoring empty entries and fluids no longer registered. */
    public static Map<FluidId, Long> readFromNBT(NBTTagList fluids) {
        Map<FluidId, Long> amounts = new LinkedHashMap<>();
        for (int i = 0; i < fluids.tagCount(); i++) {
            NBTTagCompound entry = fluids.getCompoundTagAt(i);
            FluidStack fluid = FluidStack.loadFluidStackFromNBT(entry);
            long amount = entry.getLong(AMOUNT_KEY);
            if (fluid != null && amount > 0) add(amounts, FluidId.create(fluid), amount);
        }
        return amounts;
    }
}
