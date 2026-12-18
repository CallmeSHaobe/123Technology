package com.newmaa.othtech.common.dimensions.solar;

import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;

import gregtech.api.metatileentity.BaseMetaPipeEntity;

/** A pipe has no GT owner. Bind the actual top cover to its installer, never the cable position. */
public interface SolarCoverOwner {

    UUID oth$getSolarInstaller();

    void oth$setSolarInstaller(UUID installer);

    static void bind(BaseMetaPipeEntity pipe, EntityPlayer player) {
        if (!SolarCoreLoader.isCore(pipe.getWorld()) || pipe.getWorld().isRemote) return;
        if (!(pipe.getCoverAtSide(ForgeDirection.UP) instanceof SolarCoverOwner panel)) return;
        panel.oth$setSolarInstaller(player == null || player instanceof FakePlayer ? null : player.getUniqueID());
        pipe.markDirty();
    }
}
