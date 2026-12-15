package com.newmaa.othtech.mixin;

import net.minecraftforge.fluids.FluidStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.newmaa.othtech.machine.machineclass.blacksun.BlackSunProgress;

import tectech.thing.metaTileEntity.multi.MTEEyeOfHarmony;

@Mixin(value = MTEEyeOfHarmony.class, remap = false)
public abstract class BlackSunEyeMixin {

    @Shadow
    private long successfulParallelAmount;

    // The successful loop uses long quantities and bypasses normal GT output.
    // Hook its call site, not the separate failed-parallel byproduct method.
    @WrapOperation(
        method = "outputAfterRecipe_EM",
        at = @At(
            value = "INVOKE",
            target = "Ltectech/thing/metaTileEntity/multi/MTEEyeOfHarmony;outputFluidToAENetwork(Lnet/minecraftforge/fluids/FluidStack;J)V"),
        require = 1)
    private void oth$recordEyeFluid(MTEEyeOfHarmony eye, FluidStack fluid, long amount, Operation<Void> original) {
        original.call(eye, fluid, amount);
        if (amount > 0 && fluid != null && successfulParallelAmount > 0) {
            BlackSunProgress.record(eye.getBaseMetaTileEntity(), BlackSunProgress.product(fluid.getFluid()));
        }
    }
}
