package net.minecraftforge.fluids;

import java.lang.reflect.Proxy;

import cpw.mods.fml.common.registry.RegistryDelegate;

/** Only the forked test JVM uses this one-fluid registry. Forge is not bootstrapped. */
public final class FluidRegistry {

    public static final Fluid WATER = new Fluid("water");

    public static Fluid getFluid(String name) {
        return "water".equals(name) ? WATER : null;
    }

    public static boolean isFluidRegistered(Fluid fluid) {
        return fluid == WATER;
    }

    public static String getFluidName(Fluid fluid) {
        return fluid.getName();
    }

    public static RegistryDelegate makeDelegate(Fluid fluid) {
        return (RegistryDelegate) Proxy.newProxyInstance(RegistryDelegate.class.getClassLoader(),
            new Class[] { RegistryDelegate.class }, (p, method, args) -> fluid);
    }
}
