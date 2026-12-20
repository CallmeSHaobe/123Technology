package com.newmaa.othtech.common.machine.machineclass;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import cofh.api.energy.IEnergyContainerItem;
import gregtech.api.GregTechAPI;
import gregtech.api.enums.Mods;
import ic2.api.item.ElectricItem;
import ic2.api.item.IElectricItem;
import ic2.api.item.IElectricItemManager;
import ic2.api.item.ISpecialElectricItem;

public final class WirelessCharging {

    private WirelessCharging() {}

    /** The configured radius sets the transmission loss, not the owner's position within it. */
    public static long inputEUt(int amperes, int voltage, int radiusBlocks) {
        return (long) Math.ceil((long) amperes * voltage * Math.pow(radiusBlocks, 0.18D));
    }

    public static long charge(ItemStack stack, int tier, long availableEU) {
        return charge(stack, tier, availableEU, false);
    }

    /** Returns the whole EU used from the pulse, without modifying the stack when simulating. */
    public static long charge(ItemStack stack, int tier, long availableEU, boolean simulate) {
        if (availableEU <= 0 || stack.stackSize != 1) return 0;
        Item item = stack.getItem();
        if (Mods.COFHCore.isModLoaded() && item instanceof IEnergyContainerItem rf) {
            int rate = GregTechAPI.mEUtoRF;
            if (rate <= 0) return 0;
            long missingRF = (long) rf.getMaxEnergyStored(stack) - rf.getEnergyStored(stack);
            if (missingRF <= 0) return 0;
            // RF's int ceiling applies before multiplication can overflow, even for sub-1:1 ratios.
            long offerRF = Math.min(availableEU, Integer.MAX_VALUE * 100L / rate + 1) * rate / 100;
            int offer = (int) Math.min(Integer.MAX_VALUE, Math.min(missingRF, offerRF));
            if (offer <= 0) return 0;
            int received = Math.max(0, Math.min(offer, rf.receiveEnergy(stack, offer, simulate)));
            return (received * 100L + rate - 1) / rate;
        }
        if (!(item instanceof IElectricItem)) return 0;
        IElectricItemManager manager = item instanceof ISpecialElectricItem special ? special.getManager(stack)
            : ElectricItem.manager;
        double accepted = manager.charge(stack, availableEU, tier, true, simulate);
        return Math.min(availableEU, Math.max(0L, (long) Math.ceil(accepted)));
    }
}
