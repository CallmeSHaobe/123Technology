package com.newmaa.othtech.mixin;

import net.minecraftforge.fluids.FluidStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.newmaa.othtech.machine.machineclass.blacksun.BlackSunProgress;

import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;
import gregtech.api.recipe.RecipeMaps;

@Mixin(value = MTEMultiBlockBase.class, remap = false)
public abstract class BlackSunProductionMixin {

    // Observe only the completed batch, including machines that override the
    // single-argument output method. Never award progress for a canner unload.
    @WrapOperation(
        method = "runMachine",
        at = @At(
            value = "INVOKE",
            target = "Lgregtech/api/metatileentity/implementations/MTEMultiBlockBase;addFluidOutputs([Lnet/minecraftforge/fluids/FluidStack;)Z"),
        require = 1)
    private boolean oth$recordProducts(MTEMultiBlockBase machine, FluidStack[] outputs, Operation<Boolean> original) {
        int mask = BlackSunProgress.products(outputs);
        boolean ok = original.call(machine, outputs);
        if (ok && mask != 0 && machine.getRecipeMap() != RecipeMaps.cannerRecipes) {
            BlackSunProgress.record(machine.getBaseMetaTileEntity(), mask);
        }
        return ok;
    }
}
