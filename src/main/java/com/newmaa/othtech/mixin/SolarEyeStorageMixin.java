package com.newmaa.othtech.mixin;

import java.util.Collection;
import java.util.HashMap;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.newmaa.othtech.common.dimensions.solar.SolarEyeRecipe;

import tectech.recipe.EyeOfHarmonyRecipe;
import tectech.recipe.EyeOfHarmonyRecipeStorage;

@Mixin(value = EyeOfHarmonyRecipeStorage.class, remap = false)
public abstract class SolarEyeStorageMixin {

    // The constructor has populated DD and is about to publish its runtime map to NEI.
    @WrapOperation(
        method = "<init>()V",
        at = @At(value = "INVOKE", target = "Ljava/util/HashMap;values()Ljava/util/Collection;"),
        require = 1)
    private Collection<EyeOfHarmonyRecipe> oth$publishSolarRecipe(HashMap<String, EyeOfHarmonyRecipe> recipes,
        Operation<Collection<EyeOfHarmonyRecipe>> original) {
        SolarEyeRecipe.register(recipes);
        return original.call(recipes);
    }
}
