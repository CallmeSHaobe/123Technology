package com.newmaa.othtech.mixin;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.google.common.collect.ImmutableMap;
import com.newmaa.othtech.common.dimensions.solar.SolarMoteLock;

import gregtech.api.recipe.check.SingleRecipeCheck;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility.ItemId;

@Mixin(value = SingleRecipeCheck.class, remap = false)
public abstract class SolarMoteLockMixin {

    @Shadow
    @Final
    private GTRecipe recipe;

    @Shadow
    @Final
    private ImmutableMap<ItemId, Integer> itemCost;

    @Inject(method = "checkRecipeInputs", at = @At("HEAD"), cancellable = true, require = 1)
    private void oth$checkMoteCompression(boolean consume, int limit, ItemStack[] items, FluidStack[] fluids,
        CallbackInfoReturnable<Integer> result) {
        if (SolarMoteLock.matches(recipe)) {
            result.setReturnValue(SolarMoteLock.check(recipe, itemCost, consume, limit, items));
        }
    }
}
