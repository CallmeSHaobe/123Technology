package com.newmaa.othtech.common.blocks.fluids;

import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;

public final class LiquidSmog extends Fluid {

    public static final LiquidSmog INSTANCE = new LiquidSmog();

    private LiquidSmog() {
        super("oth.liquidsmog");
    }

    public static void initialize() {
        if (!FluidRegistry.registerFluid(INSTANCE))
            throw new IllegalStateException("Duplicate fluid " + INSTANCE.getName());
    }

    @Override
    public int getColor() {
        return 0xff605d4e;
    }
}
