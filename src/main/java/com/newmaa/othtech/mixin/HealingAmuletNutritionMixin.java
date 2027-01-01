package com.newmaa.othtech.mixin;

import net.minecraft.entity.player.EntityPlayer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.newmaa.othtech.common.item.itemMisc.ItemHealingAmulet;

@Pseudo
@Mixin(targets = "ca.wescook.nutrition.events.EventWorldTick", remap = false)
public abstract class HealingAmuletNutritionMixin {

    // Keep nutritionDecay's food-level snapshot current so unequipping never bills past hunger loss.
    @Inject(
        method = "calculateDecay(Lnet/minecraft/entity/player/EntityPlayer;I)V",
        at = @At("HEAD"),
        cancellable = true,
        require = 1,
        remap = false)
    private void oth$protectWornAmulet(EntityPlayer player, int lostFood, CallbackInfo ci) {
        if (ItemHealingAmulet.findWorn(player) != null) ci.cancel();
    }
}
