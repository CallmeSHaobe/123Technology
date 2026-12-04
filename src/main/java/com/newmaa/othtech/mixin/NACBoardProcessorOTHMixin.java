package com.newmaa.othtech.mixin;

import java.util.HashSet;

import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.newmaa.othtech.common.item.OTHCircuitComponent;

import goodgenerator.items.GGMaterial;
import gregtech.api.enums.Materials;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.recipe.metadata.BoardProcessingModuleFluidKey;
import gregtech.api.util.GTRecipe;
import gregtech.common.tileentities.machines.multi.nanochip.modules.MTEBoardProcessorModule;

@Mixin(value = MTEBoardProcessorModule.class, remap = false)
public abstract class NACBoardProcessorOTHMixin {

    @Shadow
    protected FluidStack storedFluidStack;

    @Shadow
    protected FluidStack impurityFluidStack;

    @Shadow
    protected int impurityFluidAmount;

    @Redirect(
        method = "fillTank",
        at = @At(value = "INVOKE", target = "Ljava/util/HashSet;contains(Ljava/lang/Object;)Z"))
    private boolean oth$acceptExoticBath(HashSet<Fluid> legalFluids, Object fluid) {
        return legalFluids.contains(fluid) || fluid instanceof Fluid candidate && oth$isExoticBath(candidate);
    }

    @Inject(method = "validateRecipe", at = @At("HEAD"), cancellable = true)
    private void oth$validateExoticBath(GTRecipe recipe, CallbackInfoReturnable<CheckRecipeResult> cir) {
        if (storedFluidStack == null) return;
        boolean needsExoticBath = recipe.getMetadataOrDefault(BoardProcessingModuleFluidKey.INSTANCE, 0)
            == OTHCircuitComponent.EXOTIC_BOARD_FLUID_MODE;
        if (needsExoticBath != oth$isExoticBath(storedFluidStack.getFluid())) {
            cir.setReturnValue(CheckRecipeResultRegistry.NO_RECIPE);
        }
    }

    @Inject(method = "fillTank", at = @At("RETURN"))
    private void oth$setExoticImpurity(CallbackInfo ci) {
        if (storedFluidStack != null && oth$isExoticBath(storedFluidStack.getFluid())) {
            // Keep the module's normal impurity buildup and purge behavior.
            if (impurityFluidStack == null || impurityFluidStack.getFluid() != Materials.HydrofluoricAcid.mFluid) {
                impurityFluidStack = Materials.HydrofluoricAcid.getFluid(impurityFluidAmount);
            }
        }
    }

    @Unique
    private static boolean oth$isExoticBath(Fluid fluid) {
        FluidStack acid = GGMaterial.fluoroantimonicAcid.getFluidOrGas(0);
        return acid != null && acid.getFluid() == fluid;
    }
}
