package com.newmaa.othtech.mixin;

import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.newmaa.othtech.common.dimensions.solar.SolarEyeRecipe;
import com.newmaa.othtech.common.materials.OTHMaterials;

import tectech.recipe.EyeOfHarmonyRecipe;

@Mixin(value = EyeOfHarmonyRecipe.class, remap = false)
public abstract class SolarEyeStoneMixin {

    // Substitute before TecTech builds both of its NEI amount/probability maps.
    @Inject(method = "getStoneDustType", at = @At("HEAD"), cancellable = true, require = 1)
    private void oth$stellarDust(String key, CallbackInfoReturnable<ItemStack> cir) {
        if (SolarEyeRecipe.KEY.equals(key)) cir.setReturnValue(OTHMaterials.StellarRock.getDust(1));
    }
}
