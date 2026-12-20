package com.newmaa.othtech.common.machine.machineclass.voidnexus;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToIntFunction;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import gregtech.api.util.GTUtility;

/** Actual withdrawals held until all resources for a round are available. */
public final class VoidNexusInputBuffer {

    private final List<ItemStack> items = new ArrayList<>();
    // Matrix fluid costs are untagged and identified by their registered fluid.
    private final Map<Fluid, Long> fluids = new HashMap<>();

    public List<ItemStack> startItemPlan() {
        // Keep references so the successful round debits the selected stacks exactly once.
        return new ArrayList<>(items);
    }

    public void hold(ItemStack extracted) {
        if (extracted != null && extracted.stackSize > 0) items.add(extracted);
    }

    public long stored(Fluid fluid) {
        return fluids.getOrDefault(fluid, 0L);
    }

    public boolean reserveFluids(Map<Fluid, Long> costs, ToIntFunction<FluidStack> drain) {
        for (Map.Entry<Fluid, Long> entry : costs.entrySet()) {
            Fluid fluid = entry.getKey();
            long missing = entry.getValue() - stored(fluid);
            while (missing > 0L) {
                int amount = (int) Math.min(Integer.MAX_VALUE, missing);
                int received = drain.applyAsInt(new FluidStack(fluid, amount));
                if (received > 0) fluids.merge(fluid, (long) received, Long::sum);
                if (received < amount) return false;
                missing -= received;
            }
        }
        return true;
    }

    public void finish(Map<Fluid, Long> costs) {
        items.removeIf(stack -> stack.stackSize <= 0);
        costs.forEach((fluid, cost) -> {
            long left = stored(fluid) - cost;
            if (left == 0L) fluids.remove(fluid);
            else fluids.put(fluid, left);
        });
    }

    public void writeToNBT(NBTTagCompound tag) {
        if (items.isEmpty()) tag.removeTag("voidPaidItems");
        else tag.setTag("voidPaidItems", GTUtility.saveItemList(items));
        if (fluids.isEmpty()) {
            tag.removeTag("voidPaidFluids");
            return;
        }
        NBTTagCompound saved = new NBTTagCompound();
        fluids.forEach((fluid, amount) -> saved.setLong(fluid.getName(), amount));
        tag.setTag("voidPaidFluids", saved);
    }

    public void readFromNBT(NBTTagCompound tag) {
        items.clear();
        // GTUtility.loadItemList unifies its inputs, which can change the aspects of paid material.
        NBTTagList stacks = tag.getTagList("voidPaidItems", 10);
        for (int i = 0; i < stacks.tagCount(); i++) {
            NBTTagCompound savedItem = stacks.getCompoundTagAt(i);
            ItemStack item = ItemStack.loadItemStackFromNBT(savedItem);
            if (item == null) continue;
            if (savedItem.hasKey("Count", 3)) item.stackSize = savedItem.getInteger("Count");
            hold(item);
        }
        fluids.clear();
        NBTTagCompound saved = tag.getCompoundTag("voidPaidFluids");
        for (Object key : saved.func_150296_c()) {
            String name = (String) key;
            Fluid fluid = FluidRegistry.getFluid(name);
            long amount = saved.getLong(name);
            if (fluid != null && amount > 0L) fluids.put(fluid, amount);
        }
    }
}
