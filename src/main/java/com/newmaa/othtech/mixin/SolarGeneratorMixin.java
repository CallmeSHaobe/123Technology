package com.newmaa.othtech.mixin;

import net.minecraftforge.common.util.ForgeDirection;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import com.newmaa.othtech.common.dimensions.solar.SolarCoreLoader;
import com.newmaa.othtech.common.dimensions.solar.SolarPower;

import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.common.tileentities.generators.MTESolarGenerator;

@Mixin(value = MTESolarGenerator.class, remap = false)
public abstract class SolarGeneratorMixin {

    @Redirect(
        method = "onPostTick",
        at = @At(
            value = "INVOKE",
            target = "Lgregtech/api/interfaces/tileentity/IGregTechTileEntity;increaseStoredEnergyUnits(JZ)Z"),
        require = 1)
    private boolean oth$generatorPremium(IGregTechTileEntity tile, long eu, boolean ignoreLimit) {
        // The original GT generator caches its sky check for five seconds.
        if (SolarCoreLoader.isCore(tile.getWorld()) && tile.isServerSide() && tile.getSkyAtSide(ForgeDirection.UP)) {
            SolarPower.credit(tile.getOwnerUuid(), eu);
        }
        return tile.increaseStoredEnergyUnits(eu, ignoreLimit);
    }
}
