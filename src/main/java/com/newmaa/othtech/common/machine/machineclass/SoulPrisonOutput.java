package com.newmaa.othtech.common.machine.machineclass;

import java.util.Arrays;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.common.util.Constants.NBT;
import net.minecraftforge.fluids.FluidStack;

import gregtech.api.interfaces.tileentity.IVoidable;
import gregtech.api.util.FluidEjectionHelper;
import gregtech.api.util.GTUtility;
import gregtech.api.util.ItemEjectionHelper;

/**
 * GT clears mOutputItems and mOutputFluids after the completion callbacks, even on a failed transfer.
 * Keep at most one completed batch here. A queued batch must leave before the next spawners can run.
 */
public final class SoulPrisonOutput {

    private static final String ITEMS = "oth.eec.waitingItems";
    private static final String XP = "oth.eec.waitingXP";

    private ItemStack[] items;
    private FluidStack experience;

    public boolean hasItems() {
        return items != null;
    }

    public boolean hasExperience() {
        return experience != null;
    }

    // VoidProtectionHelper.copyAmount clamps items to 64. Use GT's long histogram transaction directly.
    public static boolean canStartItems(IVoidable host, ItemStack[] stacks) {
        if (stacks.length == 0 || !host.protectsExcessItem()) return true;
        return new ItemEjectionHelper(host.getOutputBusses(), true, true).ejectItems(Arrays.asList(stacks), 1) == 1;
    }

    public static boolean canStartExperience(IVoidable host, FluidStack xp) {
        if (xp == null || !host.protectsExcessFluid()) return true;
        return new FluidEjectionHelper(host.getOutputHatches(), true, true).ejectStack(xp.copy()) > 0;
    }

    public boolean finishItems(IVoidable host, ItemStack[] stacks) {
        if (stacks.length == 0) return true;
        items = stacks;
        return sendItems(host);
    }

    public boolean sendItems(IVoidable host) {
        if (items == null) return true;
        boolean protect = host.protectsExcessItem();
        ItemEjectionHelper transfer = new ItemEjectionHelper(host.getOutputBusses(), protect, protect);
        // Never commit a partial protected transaction. Recheck actual capacity after the 20-tick run.
        if (transfer.ejectItems(Arrays.asList(items), 1) != 1) return false;
        transfer.commit();
        items = null;
        return true;
    }

    public boolean finishExperience(IVoidable host, FluidStack xp) {
        experience = xp;
        return sendExperience(host);
    }

    public boolean sendExperience(IVoidable host) {
        if (experience == null) return true;
        boolean protect = host.protectsExcessFluid();
        FluidEjectionHelper transfer = new FluidEjectionHelper(host.getOutputHatches(), protect, protect);
        // The optional XP byproduct may take multiple transfers to drain a batch into smaller hatches.
        FluidStack remaining = experience.copy();
        if (transfer.ejectStack(remaining) > 0) {
            transfer.commit();
            experience = remaining.amount > 0 ? remaining : null;
        }
        return experience == null;
    }

    public void save(NBTTagCompound tag) {
        if (items != null) {
            NBTTagList list = new NBTTagList();
            for (ItemStack stack : items) if (stack != null) list.appendTag(GTUtility.saveItem(stack));
            tag.setTag(ITEMS, list);
        } else tag.removeTag(ITEMS);
        if (experience != null) tag.setTag(XP, experience.writeToNBT(new NBTTagCompound()));
        else tag.removeTag(XP);
    }

    public void load(NBTTagCompound tag) {
        NBTTagList list = tag.getTagList(ITEMS, NBT.TAG_COMPOUND);
        items = list.tagCount() == 0 ? null : new ItemStack[list.tagCount()];
        for (int i = 0; i < list.tagCount(); i++) items[i] = GTUtility.loadItem(list.getCompoundTagAt(i));
        experience = FluidStack.loadFluidStackFromNBT(tag.getCompoundTag(XP));
    }
}
