package com.newmaa.othtech.common.materials;

import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.newmaa.othtech.utils.ModsEnum;

import bartworks.system.material.WerkstoffLoader;

public final class AbstractSanctumContent {

    /** TST Werkstoff name is {@code Liquid Mana}, BartWorks registers the fluid as lower case. */
    private static final String MANA_FLUID = "liquid mana";
    public static final String BLOOD_FLUID = "lifeessence";

    private AbstractSanctumContent() {}

    public static Fluid getManaFluid() {
        if (ModsEnum.TwistSpaceTechnology.isModLoaded()) return FluidRegistry.getFluid(MANA_FLUID);
        return OTHMaterials.OTHLiquidMana == null ? null : OTHMaterials.OTHLiquidMana.mFluid;
    }

    public static FluidStack getManaStack(int amount) {
        Fluid fluid = getManaFluid();
        return fluid == null || amount <= 0 ? null : new FluidStack(fluid, amount);
    }

    public static FluidStack getBloodStack(int amount) {
        Fluid fluid = FluidRegistry.getFluid(BLOOD_FLUID);
        return fluid == null || amount <= 0 ? null : new FluidStack(fluid, amount);
    }

    public static FluidStack getOganessonStack(int amount) {
        return amount <= 0 ? null : WerkstoffLoader.Oganesson.getFluidOrGas(amount);
    }
}
