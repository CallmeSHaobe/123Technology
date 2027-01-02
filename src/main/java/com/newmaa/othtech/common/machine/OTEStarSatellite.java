package com.newmaa.othtech.common.machine;

import java.util.Arrays;
import java.util.IdentityHashMap;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

import com.newmaa.othtech.common.machine.machineclass.hyperology.StarPart;

import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;

/** Only the server tick of the matching core can advance a satellite. */
public abstract class OTEStarSatellite<T extends OTEStarSatellite<T>> extends OTEHyperologyPart<T> {

    protected OTEHyperologyGodMachine hub;
    private Attempt attempt;
    private final IdentityHashMap<ItemStack, Integer> itemsBefore = new IdentityHashMap<>();
    private final IdentityHashMap<FluidStack, Integer> fluidsBefore = new IdentityHashMap<>();

    protected OTEStarSatellite(int id, String name, String local, StarPart part, Class<T> type) {
        super(id, name, local, part, type);
    }

    protected OTEStarSatellite(OTEStarSatellite<T> prototype) {
        super(prototype);
    }

    @Override
    public final boolean isFieldUnstable() {
        return hub != null && hub.isFieldUnstable();
    }

    final boolean connect(OTEHyperologyGodMachine core) {
        if (hub != null && hub != core && hub.online()) return false;
        hub = core;
        return true;
    }

    void disconnect(OTEHyperologyGodMachine core) {
        if (hub != core) return;
        hub = null;
        mProgresstime = mMaxProgresstime = 0;
    }

    @Override
    public void onRemoval() {
        disconnect(hub);
        super.onRemoval();
    }

    @Override
    public void onUnload() {
        disconnect(hub);
        super.onUnload();
    }

    @Override
    public void onDisableWorking() {
        disconnect(hub);
        super.onDisableWorking();
    }

    @Override
    protected void onStructureCheckFinished(IGregTechTileEntity tile) {
        super.onStructureCheckFinished(tile);
        if (!mMachine) disconnect(hub);
    }

    @Override
    protected final void runMachine(IGregTechTileEntity tile, long tick) {
        if (hub == null || !hub.online() || !tile.isAllowedToWork()) disconnect(hub);
    }

    // ===================== Input transaction =====================
    @FunctionalInterface
    interface Attempt {

        boolean apply(ItemStack[] items, FluidStack[] fluids);
    }

    // Defer all irreversible changes outside the hatches until GT's endRecipeProcessing succeeds.
    final boolean transact(Attempt operation) {
        attempt = operation;
        boolean accepted = false;
        try {
            accepted = checkRecipe();
            if (accepted) {
                updateSlots();
                markDirty();
            }
            return accepted;
        } finally {
            if (!accepted) {
                itemsBefore.forEach((s, n) -> s.stackSize = n);
                fluidsBefore.forEach((s, n) -> s.amount = n);
            }
            itemsBefore.clear();
            fluidsBefore.clear();
            attempt = null;
        }
    }

    final void snapshot(ItemStack[] items, FluidStack[] fluids) {
        for (var item : items) itemsBefore.put(item, item.stackSize);
        for (var fluid : fluids) fluidsBefore.put(fluid, fluid.amount);
    }

    @Override
    public final CheckRecipeResult checkProcessing() {
        if (attempt == null || hub == null || !hub.online() || !online()) return CheckRecipeResultRegistry.NO_RECIPE;
        for (var hatch : mDualInputHatches) for (var it = hatch.inventories(); it.hasNext();) {
            var inv = it.next();
            if (!inv.isEmpty() && tryInputs(inv.getItemInputs(), inv.getFluidInputs()))
                return CheckRecipeResultRegistry.SUCCESSFUL;
        }
        return tryInputs(getStoredInputs().toArray(new ItemStack[0]), getStoredFluids().toArray(new FluidStack[0]))
            ? CheckRecipeResultRegistry.SUCCESSFUL
            : CheckRecipeResultRegistry.NO_RECIPE;
    }

    private boolean tryInputs(ItemStack[] items, FluidStack[] fluids) {
        // A virtual slot can appear more than once. Equal but independent stacks remain distinct.
        var seen = new IdentityHashMap<Object, Boolean>();
        return attempt.apply(
            items == null ? new ItemStack[0]
                : Arrays.stream(items)
                    .filter(s -> s != null && s.stackSize > 0 && seen.put(s, true) == null)
                    .toArray(ItemStack[]::new),
            fluids == null ? new FluidStack[0]
                : Arrays.stream(fluids)
                    .filter(s -> s != null && s.amount > 0 && seen.put(s, true) == null)
                    .toArray(FluidStack[]::new));
    }
}
