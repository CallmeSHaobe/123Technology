package com.newmaa.othtech.mixin;

import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.newmaa.othtech.common.dimensions.solar.SolarCoreLoader;
import com.newmaa.othtech.common.dimensions.solar.SolarCoverOwner;

import gregtech.api.metatileentity.BaseMetaPipeEntity;
import gregtech.api.metatileentity.CoverableTileEntity;

/** Keep the installer outside GT's copyable cover settings and the dropped pipe stack. */
@Mixin(value = CoverableTileEntity.class, remap = false)
public abstract class SolarCoverStorageMixin {

    @Inject(method = "writeCoverNBT", at = @At("RETURN"), require = 1)
    private void oth$saveInstaller(NBTTagCompound tag, boolean isDrop, CallbackInfo ci) {
        if (isDrop || !((Object) this instanceof BaseMetaPipeEntity pipe)
            || !(pipe.getCoverAtSide(ForgeDirection.UP) instanceof SolarCoverOwner panel)
            || !SolarCoreLoader.isCore(pipe.getWorld())) return;
        UUID installer = panel.oth$getSolarInstaller();
        if (installer == null) return;
        tag.setLong("othSolarInstallerHi", installer.getMostSignificantBits());
        tag.setLong("othSolarInstallerLo", installer.getLeastSignificantBits());
    }

    @Inject(method = "readCoverNBT", at = @At("RETURN"), require = 1)
    private void oth$loadInstaller(NBTTagCompound tag, CallbackInfo ci) {
        if (!tag.hasKey("othSolarInstallerHi", 4) || !tag.hasKey("othSolarInstallerLo", 4)
            || !((Object) this instanceof BaseMetaPipeEntity pipe)
            || !(pipe.getCoverAtSide(ForgeDirection.UP) instanceof SolarCoverOwner panel)) return;
        panel.oth$setSolarInstaller(new UUID(tag.getLong("othSolarInstallerHi"), tag.getLong("othSolarInstallerLo")));
    }
}
