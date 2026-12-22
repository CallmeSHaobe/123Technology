package com.newmaa.othtech.mixin;

import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.newmaa.othtech.common.materials.OTHMaterials;

import gregtech.api.enums.OrePrefixes;
import gregtech.api.util.GTUtility;
import gregtech.common.tileentities.machines.multi.MTEIntegratedOreFactory;
import gregtech.common.tileentities.machines.multi.MTEIntegratedOreFactoryLegacy;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;

/** Both ore factories round Gaussian chance outputs up, making rare crystal grades common in small batches. */
@Mixin(value = { MTEIntegratedOreFactory.class, MTEIntegratedOreFactoryLegacy.class }, remap = false)
public abstract class SolarIntegratedOreMixin {

    @Shadow(remap = false)
    @Final
    private static IntOpenHashSet isCrushedPureOre;

    @Inject(method = "initHash", at = @At("RETURN"), require = 1)
    private static void oth$leavePurifiedCrystalForSifter(CallbackInfo ci) {
        // Leave the purified intermediate in the output. Do not change the global ore dictionary.
        String name = OrePrefixes.crushedPurified.get(OTHMaterials.SolarCoreCrystal)
            .toString();
        for (ItemStack stack : OreDictionary.getOres(name, false)) {
            isCrushedPureOre.remove(GTUtility.stackToInt(stack));
        }
    }
}
