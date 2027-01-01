package com.newmaa.othtech.mixin;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.newmaa.othtech.common.OTHItemList;
import com.newmaa.othtech.common.item.itemMisc.ItemHealingAmulet;

@Mixin(EntityLivingBase.class)
public abstract class HealingAmuletHungerMixin {

    @Inject(method = "isPotionApplicable", at = @At("HEAD"), cancellable = true, require = 1)
    private void oth$blockHunger(PotionEffect effect, CallbackInfoReturnable<Boolean> ci) {
        if (effect.getPotionID() == Potion.hunger.id && (Object) this instanceof EntityPlayer player
            && OTHItemList.HealingAmulet.hasBeenSet()
            && ItemHealingAmulet.findWorn(player) != null) {
            ci.setReturnValue(false);
        }
    }
}
