package gregtech.api.enums;

import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

public final class Materials {

    public static final Materials RawStarMatter = new Materials(), SpaceTime = new Materials();

    public FluidStack getFluid(long amount) { return new FluidStack(FluidRegistry.WATER, (int) amount); }
    public FluidStack getMolten(long amount) { return getFluid(amount); }
}
