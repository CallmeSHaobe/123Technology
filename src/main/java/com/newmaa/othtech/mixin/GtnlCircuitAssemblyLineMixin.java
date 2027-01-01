package com.newmaa.othtech.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.newmaa.othtech.recipe.RecipesMCATransformer;

@Pseudo
@Mixin(targets = "com.science.gtnl.common.recipe.gregtech.CircuitAssemblyLineRecipes", remap = false)
public abstract class GtnlCircuitAssemblyLineMixin {

    // GTNL replaces CAL recipes after FML load-complete and invalidates NEI after this method returns.
    @Inject(method = "loadDeleteRecipe()V", at = @At("RETURN"), require = 0)
    private void oth$syncMegaCal(CallbackInfo ci) {
        RecipesMCATransformer.load();
    }
}
