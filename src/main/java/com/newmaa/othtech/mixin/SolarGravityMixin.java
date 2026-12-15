package com.newmaa.othtech.mixin;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityFlying;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.newmaa.othtech.common.dimensions.solar.SolarCoreLoader;

import micdoodle8.mods.galacticraft.core.util.WorldUtil;

@Mixin(value = WorldUtil.class, remap = false)
public abstract class SolarGravityMixin {

    // Galacticraft already substitutes these values in vanilla movement. Leave fall damage processing untouched.
    @Inject(method = "getGravityForEntity", at = @At("HEAD"), cancellable = true, require = 1)
    private static void oth$solarGravity(Entity entity, CallbackInfoReturnable<Double> result) {
        if (!SolarCoreLoader.isCore(entity.worldObj) || !(entity instanceof EntityLivingBase)
            || entity instanceof EntityFlying
            || entity.ridingEntity != null
            || (entity instanceof EntityPlayer player && player.capabilities.isFlying)) return;
        double acceleration = 0.08D * 123;
        if (entity instanceof EntityPlayer) {
            // In 1.7.10 a second unbounded step would exceed the server's 10-block movement limit.
            // Retain full acceleration from rest and cap the descent after ordinary 0.98 air drag.
            acceleration = Math.min(acceleration, Math.max(0, entity.motionY + acceleration));
        }
        result.setReturnValue(acceleration);
    }

    @Inject(method = "getItemGravity", at = @At("HEAD"), cancellable = true, require = 1)
    private static void oth$itemGravity(EntityItem item, CallbackInfoReturnable<Double> result) {
        if (SolarCoreLoader.isCore(item.worldObj)) result.setReturnValue(0.03999999910593033D * 123);
    }
}
