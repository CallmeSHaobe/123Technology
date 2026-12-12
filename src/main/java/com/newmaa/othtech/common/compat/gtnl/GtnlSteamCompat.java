package com.newmaa.othtech.common.compat.gtnl;

import net.minecraftforge.fluids.FluidStack;

import com.science.gtnl.common.machine.hatch.CustomFluidHatch;
import com.science.gtnl.common.machine.hatch.WirelessSteamEnergyHatch;
import com.science.gtnl.utils.enums.GTNLMachineID;
import com.science.gtnl.utils.enums.SteamTypes;

import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEHatch;

/** Only called after Forge has confirmed GTNL is loaded. */
public final class GtnlSteamCompat {

    private GtnlSteamCompat() {}

    public static int[] steamInputHatchIds() {
        return new int[] { GTNLMachineID.BIG_STEAM_INPUT_HATCH.ID, GTNLMachineID.PIPELESS_STEAM_HATCH.ID,
            GTNLMachineID.PIPELESS_JETSTREAM_HATCH.ID };
    }

    public static MTEHatch getSteamInputHatch(IGregTechTileEntity tile) {
        int id = tile.getMetaTileID();
        if (id == GTNLMachineID.BIG_STEAM_INPUT_HATCH.ID && tile.getMetaTileEntity() instanceof CustomFluidHatch hatch)
            return hatch;
        if ((id == GTNLMachineID.PIPELESS_STEAM_HATCH.ID || id == GTNLMachineID.PIPELESS_JETSTREAM_HATCH.ID)
            && tile.getMetaTileEntity() instanceof WirelessSteamEnergyHatch hatch) return hatch;
        return null;
    }

    public static int steamEfficiency(FluidStack fluid) {
        SteamTypes type = SteamTypes.fromFluid(fluid.getFluid());
        return type == null ? 0 : type.efficiencyFactor;
    }
}
