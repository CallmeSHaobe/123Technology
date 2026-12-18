package com.newmaa.othtech.mixin;

import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.util.ForgeDirection;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import com.newmaa.othtech.common.dimensions.solar.SolarCoreLoader;
import com.newmaa.othtech.common.dimensions.solar.SolarCoverOwner;
import com.newmaa.othtech.common.dimensions.solar.SolarPower;

import gregtech.api.covers.CoverContext;
import gregtech.api.interfaces.tileentity.ICoverable;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.BaseMetaPipeEntity;
import gregtech.common.covers.Cover;
import gregtech.common.covers.CoverSolarPanel;

@Mixin(value = CoverSolarPanel.class, remap = false)
public abstract class SolarCoverMixin extends Cover implements SolarCoverOwner {

    @Unique
    private UUID oth$solarInstaller;

    protected SolarCoverMixin(CoverContext context) {
        super(context, null);
    }

    @Override
    public UUID oth$getSolarInstaller() {
        return oth$solarInstaller;
    }

    @Override
    public void oth$setSolarInstaller(UUID installer) {
        oth$solarInstaller = installer;
    }

    @Override
    public void onPlayerAttach(EntityPlayer player, ItemStack stack) {
        super.onPlayerAttach(player, stack);
        if (getSide() == ForgeDirection.UP && getTile() instanceof BaseMetaPipeEntity pipe
            && pipe.getCoverAtSide(ForgeDirection.UP) == this) SolarCoverOwner.bind(pipe, player);
    }

    // The GT call site has already checked the upper face, day state and dust-adjusted voltage.
    @Redirect(
        method = "doCoverThings",
        at = @At(
            value = "INVOKE",
            target = "Lgregtech/api/interfaces/tileentity/ICoverable;injectEnergyUnits(Lnet/minecraftforge/common/util/ForgeDirection;JJ)J"),
        require = 1)
    private long oth$coverPremium(ICoverable tile, ForgeDirection side, long voltage, long amps) {
        if (SolarCoreLoader.isCore(tile.getWorld())) {
            if (!tile.getSkyAtSide(ForgeDirection.UP)) return 0;
            if (!tile.getWorld().isRemote && tile.getCoverAtSide(ForgeDirection.UP) == this) {
                if (tile instanceof BaseMetaPipeEntity) SolarPower.credit(oth$solarInstaller, voltage);
                else if (tile instanceof IGregTechTileEntity gt) SolarPower.credit(gt.getOwnerUuid(), voltage);
            }
        }
        return tile.injectEnergyUnits(side, voltage, amps);
    }
}
