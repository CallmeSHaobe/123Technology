package com.newmaa.othtech.common.world;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import com.newmaa.othtech.common.blocks.fluids.BlackSunFluids;

import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.common.misc.spaceprojects.SpaceProjectManager;

/** Production certificates follow the GT wireless team across dimensions, never a traded controller. */
public final class BlackSunProgress extends WorldSavedData {

    private static final String KEY = "oth_black_sun_team_v1";
    private final Map<UUID, Integer> learned = new HashMap<>();

    public BlackSunProgress(String name) {
        super(name);
    }

    private static BlackSunProgress get(World world) {
        BlackSunProgress data = (BlackSunProgress) world.mapStorage.loadData(BlackSunProgress.class, KEY);
        if (data == null) {
            data = new BlackSunProgress(KEY);
            world.mapStorage.setData(KEY, data);
        }
        return data;
    }

    public static boolean knows(World world, UUID owner, int index) {
        return owner != null && !world.isRemote
            && (get(world).learned.getOrDefault(SpaceProjectManager.getLeader(owner), 0) & (1 << index)) != 0;
    }

    // Leave the legacy Eye flag at bit zero unused. Bits 1..10 still index the polarizer products.
    public static void record(IGregTechTileEntity tile, int mask) {
        if (mask == 0 || tile == null || !tile.isServerSide() || tile.getOwnerUuid() == null) return;
        BlackSunProgress data = get(tile.getWorld());
        UUID owner = SpaceProjectManager.getLeader(tile.getOwnerUuid());
        int old = data.learned.getOrDefault(owner, 0);
        if ((old & mask) == mask) return;
        data.learned.put(owner, old | mask);
        data.markDirty();
    }

    // Resolve only after pack fluid registration. Nothing is allocated per ordinary GT output.
    private static final class Products {

        static final Map<Fluid, Integer> MASKS = new IdentityHashMap<>();
        static {
            for (int i = 1; i <= 10; i++) {
                Fluid fluid = BlackSunFluids.regenerated(i);
                if (fluid != null) MASKS.put(fluid, 1 << i);
            }
        }
    }

    public static int product(Fluid fluid) {
        return Products.MASKS.getOrDefault(fluid, 0);
    }

    public static int products(FluidStack[] outputs) {
        int mask = 0;
        for (FluidStack stack : outputs) {
            if (stack != null && stack.amount > 0) mask |= product(stack.getFluid());
        }
        return mask;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        learned.clear();
        for (Object key : tag.func_150296_c()) {
            String id = key.toString();
            if (id.length() == 36) {
                try {
                    learned.put(UUID.fromString(id), tag.getInteger(id) & 2047);
                } catch (IllegalArgumentException ignored) {
                    // A malformed team record must not prevent the remaining teams from loading.
                }
            }
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        learned.forEach((id, mask) -> tag.setInteger(id.toString(), mask));
    }
}
