package com.newmaa.othtech.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.gtnewhorizons.modularui.api.ModularUITextures;
import com.newmaa.othtech.common.dimensions.solar.SolarMoteLock;

import codechicken.nei.PositionedStack;
import gregtech.api.gui.modularui.GTUITextures;
import gregtech.api.util.GTRecipe;
import gregtech.nei.GTNEIDefaultHandler;
import gregtech.nei.GTNEIDefaultHandler.CachedDefaultRecipe;

/** The compressor's single item slot and GT's second overflow input share the same coordinates. */
@Mixin(value = GTNEIDefaultHandler.class, remap = false)
public abstract class SolarMoteNeiMixin {

    @Shadow
    private CachedDefaultRecipe currentRecipe;

    @Inject(method = "createCachedRecipe", at = @At("RETURN"), require = 1)
    private void oth$separateMotes(GTRecipe recipe, CallbackInfoReturnable<CachedDefaultRecipe> result) {
        if (!SolarMoteLock.matches(recipe)) return;
        var inputs = result.getReturnValue().mInputs;
        if (inputs.size() != 2) return;
        PositionedStack motes = inputs.get(0);
        PositionedStack rock = inputs.get(1);
        if (motes.relx == rock.relx && motes.rely == rock.rely) motes.relx -= 18;
    }

    @Inject(method = "drawBackground", at = @At("RETURN"), require = 1)
    private void oth$drawMoteSlot(int index, CallbackInfo info) {
        if (currentRecipe == null || !SolarMoteLock.matches(currentRecipe.mRecipe) || currentRecipe.mInputs.size() != 2)
            return;
        PositionedStack motes = currentRecipe.mInputs.get(0);
        int x = motes.relx - 1;
        int y = motes.rely - 1;
        ModularUITextures.ITEM_SLOT.draw(x, y, 18, 18, 0);
        GTUITextures.OVERLAY_SLOT_COMPRESSOR.draw(x, y, 18, 18, 0);
    }
}
