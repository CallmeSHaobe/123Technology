package com.newmaa.othtech.mixin;

import net.minecraft.item.Item;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.newmaa.othtech.common.dimensions.solar.SolarCoreLoader;
import com.newmaa.othtech.common.dimensions.solar.SolarOres;

import bwcrossmod.galacticgreg.VoidMinerUtility;

/**
 * Deep Dark enumerates all supported ores. Other integrations can also add blocks, raw ores or dust
 * directly to an extra map. All paths converge here before either the weight or the sampling cache changes.
 */
@Mixin(value = VoidMinerUtility.DropMap.class, remap = false)
public abstract class SolarVoidMinerMixin {

    @Inject(method = "addDrop(Lnet/minecraft/item/Item;IF)V", at = @At("HEAD"), cancellable = true, require = 1)
    private void oth$limitSolarDrops(Item item, int meta, float weight, CallbackInfo ci) {
        if (SolarOres.isExclusiveDrop(item, meta)
            && (Object) this != VoidMinerUtility.dropMapsByDimName.get(SolarCoreLoader.DIMENSION_NAME)) ci.cancel();
    }
}
