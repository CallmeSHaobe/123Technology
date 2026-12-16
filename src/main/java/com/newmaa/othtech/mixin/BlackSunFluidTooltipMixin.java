package com.newmaa.othtech.mixin;

import java.util.List;

import net.minecraftforge.fluids.Fluid;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.newmaa.othtech.common.item.itemsHelper.BlackSunTooltips;

import gregtech.common.items.ItemFluidDisplay;

@Mixin(value = ItemFluidDisplay.class, remap = false)
public abstract class BlackSunFluidTooltipMixin {

    @Inject(method = "addTooltipForFluid", at = @At("RETURN"), require = 1)
    private static void oth$appendBlackSunTooltip(Fluid fluid, List<String> lines, CallbackInfo ci) {
        BlackSunTooltips.appendFluid(lines, fluid);
    }
}
