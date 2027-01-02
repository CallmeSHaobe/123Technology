package com.newmaa.othtech.mixin;

import org.spongepowered.asm.mixin.Mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.newmaa.othtech.common.machine.bureau.BureauEvidence;

import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEHatch;
import gregtech.common.pollution.Pollution;

@Mixin(value = Pollution.class, remap = false)
public abstract class BureauDirectPollutionMixin {

    // The IGT overload retains the identity of direct emitters such as the bricked blast furnace.
    // Exclude hatches (handled at their controller), cleanup, and anonymous chunk mutations.
    @WrapMethod(method = "addPollution(Lgregtech/api/interfaces/tileentity/IGregTechTileEntity;I)V")
    private static void oth$recordDirect(IGregTechTileEntity tile, int amount, Operation<Void> original) {
        IMetaTileEntity machine = tile != null && amount > 0 && tile.isServerSide() ? tile.getMetaTileEntity() : null;
        if (machine == null || machine instanceof MTEHatch) {
            original.call(tile, amount);
            return;
        }
        int before = Pollution.getPollution(tile);
        original.call(tile, amount);
        if (Pollution.getPollution(tile) > before) BureauEvidence.record(machine, machine);
    }
}
