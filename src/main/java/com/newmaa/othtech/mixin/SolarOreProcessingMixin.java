package com.newmaa.othtech.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.Nxer.TwistSpaceTechnology.common.api.giver.ItemStacksGiver;
import com.Nxer.TwistSpaceTechnology.system.OreProcess.logic.OP_Logic;
import com.newmaa.othtech.common.dimensions.solar.SolarOreFactory;
import com.newmaa.othtech.common.materials.SolarMaterials;

import gregtech.api.enums.Materials;

/** TST scans every material with an ore entry, including ones marked NO_ORE_PROCESSING. */
@Mixin(value = OP_Logic.class, remap = false)
public abstract class SolarOreProcessingMixin {

    @Inject(method = "gtGenerate", at = @At("HEAD"), cancellable = true, require = 1)
    private void oth$skipSolarOres(Materials material, ItemStacksGiver output, CallbackInfo ci) {
        if (SolarMaterials.isSolar(material)) ci.cancel();
    }

    @Inject(method = "init", at = @At("TAIL"), require = 1)
    private void oth$addSolarOres(CallbackInfo ci) {
        SolarOreFactory.register((OP_Logic) (Object) this);
    }
}
