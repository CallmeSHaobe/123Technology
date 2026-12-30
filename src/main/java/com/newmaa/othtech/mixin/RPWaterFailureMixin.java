package com.newmaa.othtech.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import com.newmaa.othtech.common.machine.machineclass.hyperology.RPPort;

import gregtech.common.tileentities.machines.multi.purification.MTEPurificationUnitPlasmaHeater;
import gregtech.common.tileentities.machines.multi.purification.MTEPurificationUnitUVTreatment;

@Mixin(value = { MTEPurificationUnitPlasmaHeater.class, MTEPurificationUnitUVTreatment.class }, remap = false)
public abstract class RPWaterFailureMixin implements RPPort.CycleFailure {

    // The heater and UV unit use different names for their irreversible failure flag.
    @Shadow(aliases = "removedTooEarly", remap = false)
    private boolean ruinedCycle;

    @Override
    public boolean oth$cycleFailed() {
        return ruinedCycle;
    }
}
