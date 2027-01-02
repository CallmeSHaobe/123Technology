package com.newmaa.othtech.common.machine.hatch;

import net.minecraftforge.fluids.FluidStack;

import gregtech.api.interfaces.tileentity.IGregTechTileEntity;

public final class OTEMicrocosmInputHatch {

    public static long stock;
    public boolean online = true;
    public int limit = Integer.MAX_VALUE;
    public int calls;

    public IGregTechTileEntity getBaseMetaTileEntity() { return () -> null; }

    public int pull(FluidStack fluid, int amount) {
        calls++;
        if (!online) return 0;
        int taken = (int) Math.min(stock, Math.min(amount, limit));
        stock -= taken;
        return taken;
    }
}
