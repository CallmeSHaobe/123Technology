package com.newmaa.othtech.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.Nxer.TwistSpaceTechnology.system.DysonSphereProgram.machines.TST_DSPLauncher;
import com.Nxer.TwistSpaceTechnology.system.DysonSphereProgram.machines.TST_DSPReceiver;
import com.newmaa.othtech.common.dimensions.solar.SolarCoreLoader;

import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.SimpleCheckRecipeResult;
import gregtech.api.util.shutdown.ShutDownReasonRegistry;

@Mixin(value = { TST_DSPLauncher.class, TST_DSPReceiver.class }, remap = false)
public abstract class SolarDysonMixin {

    @Inject(method = "checkProcessing", at = @At("HEAD"), cancellable = true, require = 1)
    private void oth$denyDysonStart(CallbackInfoReturnable<CheckRecipeResult> result) {
        MTEMultiBlockBase machine = (MTEMultiBlockBase) (Object) this;
        IGregTechTileEntity tile = machine.getBaseMetaTileEntity();
        if (tile != null && SolarCoreLoader.blocksDyson(tile.getWorld())) {
            result.setReturnValue(SimpleCheckRecipeResult.ofFailure("oth_solar_dyson"));
        }
    }

    @Inject(method = "onPreTick", at = @At("HEAD"), require = 1)
    private void oth$stopExistingRun(IGregTechTileEntity tile, long tick, CallbackInfo ci) {
        if (!tile.isServerSide() || !SolarCoreLoader.blocksDyson(tile.getWorld())) return;
        MTEMultiBlockBase machine = (MTEMultiBlockBase) (Object) this;
        if (machine.mMaxProgresstime > 0 || machine.mProgresstime > 0) {
            machine.stopMachine(ShutDownReasonRegistry.NONE);
        }
        // Do not cancel. Receiver.onPreTick releases its own reserved points once progress is reset to zero.
    }
}
