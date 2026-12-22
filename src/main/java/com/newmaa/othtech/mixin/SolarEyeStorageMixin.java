package com.newmaa.othtech.mixin;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.newmaa.othtech.common.dimensions.solar.SolarEyeRecipe;
import com.newmaa.othtech.common.dimensions.solar.SolarOres;

import gregtech.api.enums.Materials;
import gtPlusPlus.core.material.Material;
import tectech.recipe.EyeOfHarmonyRecipe;
import tectech.recipe.EyeOfHarmonyRecipeStorage;

@Mixin(value = EyeOfHarmonyRecipeStorage.class, remap = false)
public abstract class SolarEyeStorageMixin {

    // TecTech builds fresh lists from the ore dictionary, independently of the void miner.
    // Filter before processDD computes probabilities or the two NEI output maps.
    @Inject(method = "processDD", at = @At("HEAD"), require = 1)
    private void oth$excludeSolarOres(ArrayList<Materials> gt, ArrayList<Material> gtpp,
        CallbackInfoReturnable<?> cir) {
        gt.removeIf(SolarOres::isExclusive);
        gtpp.removeIf(SolarOres::isExclusive);
    }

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
