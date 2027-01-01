package com.newmaa.othtech.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.newmaa.othtech.common.machine.bureau.BureauEvidence;

import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.MetaTileEntity;
import gregtech.api.metatileentity.implementations.MTEHatchMuffler;
import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;
import gregtech.common.pollution.Pollution;

@Mixin(value = MTEMultiBlockBase.class, remap = false)
public abstract class BureauMufflerMixin {

    // Observe each actual vent in both the single and split paths. A successful filter may emit zero.
    @WrapOperation(
        method = "polluteEnvironment(I)Z",
        at = @At(
            value = "INVOKE",
            target = "Lgregtech/api/metatileentity/implementations/MTEHatchMuffler;polluteEnvironment(Lgregtech/api/metatileentity/MetaTileEntity;I)Z"),
        require = 2)
    private boolean oth$recordMuffler(MTEHatchMuffler muffler, MetaTileEntity machine, int amount,
        Operation<Boolean> original) {
        IGregTechTileEntity port = muffler.getBaseMetaTileEntity();
        if (port == null || !port.isServerSide()) return original.call(muffler, machine, amount);
        int before = Pollution.getPollution(port);
        boolean vented = original.call(muffler, machine, amount);
        if (vented && Pollution.getPollution(port) > before) BureauEvidence.record(machine, muffler);
        return vented;
    }
}
