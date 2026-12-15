package com.newmaa.othtech.mixin;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.newmaa.othtech.common.dimensions.solar.SolarPower;
import com.newmaa.othtech.common.dimensions.solar.SolarWorld;

@Mixin(TileEntity.class)
public abstract class SolarOwnerMixin {

    @Inject(method = "readFromNBT", at = @At("RETURN"))
    private void oth$readSolarOwner(NBTTagCompound tag, CallbackInfo ci) {
        if (tag.hasKey("othSolarOwnerHi")) SolarPower.readOwner((TileEntity) (Object) this, tag);
    }

    @Inject(method = "writeToNBT", at = @At("RETURN"))
    private void oth$writeSolarOwner(NBTTagCompound tag, CallbackInfo ci) {
        TileEntity tile = (TileEntity) (Object) this;
        if (SolarWorld.isCore(tile.getWorldObj())) SolarPower.writeOwner(tile, tag);
    }
}
