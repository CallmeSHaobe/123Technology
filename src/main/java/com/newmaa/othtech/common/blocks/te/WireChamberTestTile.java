package com.newmaa.othtech.common.blocks.te;

import net.minecraft.tileentity.TileEntity;

/** Legacy save ID. The controller now owns the chamber renderer. */
public final class WireChamberTestTile extends TileEntity {

    @Override
    public boolean canUpdate() {
        return false;
    }
}
