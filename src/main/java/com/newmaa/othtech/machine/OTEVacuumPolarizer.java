package com.newmaa.othtech.machine;

import static com.newmaa.othtech.common.blocks.fluids.BlackSunFluids.*;
import static com.newmaa.othtech.machine.machineclass.blacksun.BlackSunMath.*;

import java.math.BigInteger;
import java.util.List;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.Fluid;

import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.newmaa.othtech.common.dimensions.RegisterDimensions;
import com.newmaa.othtech.common.world.BlackSunProgress;
import com.newmaa.othtech.machine.machineclass.OTHBlackSunMachineBase;
import com.newmaa.othtech.machine.machineclass.blacksun.BlackSunConsole.State;
import com.newmaa.othtech.machine.machineclass.blacksun.BlackSunFrame.UpgradeProbe;
import com.newmaa.othtech.machine.machineclass.blacksun.BlackSunPresentation;
import com.newmaa.othtech.machine.machineclass.blacksun.BlackSunStructure;
import com.newmaa.othtech.machine.machineclass.blacksun.BlackSunStructure.Layout;

import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.structure.error.StructureError;
import gregtech.api.util.MultiblockTooltipBuilder;

@IMetaTileEntity.SkipGenerateDescription
public final class OTEVacuumPolarizer extends OTHBlackSunMachineBase<OTEVacuumPolarizer> {

    // ===================== Tuning Constants =====================

    private static final Layout LAYOUT = Layout.POLARIZER;
    private static final int CYCLE_TICKS = 20;
    private static final BlackSunStructure<OTEVacuumPolarizer> STRUCTURE = new BlackSunStructure<>(
        OTEVacuumPolarizer.class,
        LAYOUT,
        "RegeneratorUMV");

    // Polarization is stored in half-volts, not litres or whole volts.
    private long halfV;
    private int selectedRecipe, reserveDepth;
    private int parallelLog = 9;

    // ===================== Constructors =====================

    public OTEVacuumPolarizer(int id, String name, String regional) {
        super(id, name, regional, STRUCTURE, CYCLE_TICKS);
    }

    private OTEVacuumPolarizer(String name) {
        super(name, STRUCTURE, CYCLE_TICKS);
    }

    // ===================== NBT =====================

    @Override
    protected void saveMachine(NBTTagCompound t) {
        t.setLong("halfV", halfV);
    }

    @Override
    protected void loadMachine(NBTTagCompound t, int[] controls) {
        selectedRecipe = controls[1];
        parallelLog = controls[2];
        reserveDepth = controls[3];
        halfV = Math.max(0, Math.min(4000000000L, t.getLong("halfV")));
    }

    // ===================== Controls and Readout =====================

    @Override
    public int[] controlSnapshot() {
        return new int[] { powerLimit, selectedRecipe, parallelLog, reserveDepth, 0, 0, 0, 0, 0 };
    }

    @Override
    protected boolean applyMachineControl(int key, long value) {
        if (!validSetting(key, value)) return false;
        int v = (int) value;
        if (key == 1) {
            if (!unlocked(v) || depth(halfV, tier()) < (v == 11 ? 6 : DEPTH[v])) return false;
            selectedRecipe = v;
        } else if (key == 2) {
            if (v > (tier() == 0 ? 5 : 9) || selectedRecipe == 11) return false;
            parallelLog = v;
        } else {
            if (tier() == 0 && v > 6) return false;
            reserveDepth = v;
        }
        return true;
    }

    @Override
    public void sampleInputs(long[] inventory) {
        inventory[0] = io.available(voidFluid());
        inventory[1] = io.available(full());
    }

    @Override
    public void fillConsole(State state) {
        state.depth = depth(state.halfV, tier());
        if (tier() == 0) state.settings[2] = Math.min(5, state.settings[2]);
        for (int i = 0; i < state.unlocked.length; i++) state.unlocked[i] = unlocked(i);
    }

    @Override
    protected void appendReadout(NBTTagCompound data, boolean running) {
        data.setLong("halfV", halfV);
    }

    // ===================== Processing Logic =====================

    private boolean unlocked(int recipe) {
        if (regenerated(recipe) == null) return false;
        if (recipe == 11) return tier() > 0;
        if (tier() == 0 && DEPTH[recipe] > 6) return false;
        var tile = getBaseMetaTileEntity();
        return recipe == 0 || BlackSunProgress.knows(tile.getWorld(), tile.getOwnerUuid(), recipe);
    }

    @Override
    protected boolean runCycle(boolean enabled) {
        if (!enabled) return false;
        if (dimension() != RegisterDimensions.ID_DIM) return io.fail("dimension");
        boolean high = tier() > 0;
        long limit = high ? 4000000000L : 200000000L;
        long feed = Math.min(Math.min(io.available(voidFluid()), high ? 500000 : 20000), (limit - halfV) / 2);
        if (feed > 0) {
            io.need(voidFluid(), feed);
            if (!io.commit(BigInteger.ZERO, CYCLE_TICKS)) return false;
            halfV += 2 * feed;
            io.begin();
        }
        int recipe = selectedRecipe;
        int d = depth(halfV, tier());
        if (recipe == 11 ? !high || d < 6 : d < DEPTH[recipe]) return io.fail("tier");
        int n = Math.min(1 << (d - 1), 1 << parallelLog);
        long units = Math.max(0, halfV - reserve(reserveDepth));
        boolean down = recipe == 11;
        int unitCost = down ? 2 : HALF_V[recipe];
        Fluid out = regenerated(recipe);
        if (!down && recipe > 0 && !BlackSunProgress.knows(getBaseMetaTileEntity().getWorld(), io.owner(), recipe))
            return io.fail("sample");
        long room = io.room(out);
        int outputPerUnit = down ? 12 : 1;
        if (room < outputPerUnit) return io.fail("blocked");
        long litres = Math.min(units / unitCost, Math.min((down ? 1024 : 2048L * n / unitCost), room / outputPerUnit));
        if (down) litres = Math.min(litres, io.available(full()));
        if (litres <= 0) return io.fail("fuel");
        BigInteger price = BigInteger.valueOf(EU_PER_HALF_V * unitCost);
        long lo = 0, hi = litres;
        while (lo < hi) {
            long mid = (lo + hi + 1) / 2;
            if (allowed(price.multiply(BigInteger.valueOf(mid)), CYCLE_TICKS)) lo = mid;
            else hi = mid - 1;
        }
        if (lo == 0) return io.fail("power");
        if (down) io.need(full(), lo);
        io.make(out, lo * outputPerUnit);
        if (!io.commit(price.multiply(BigInteger.valueOf(lo)), CYCLE_TICKS)) return false;
        describeBatch(lo * outputPerUnit, lo * unitCost, 0, out, false);
        halfV -= lo * unitCost;
        lastParallel = (int) ((lo * unitCost + 2047) / 2048);
        return true;
    }
    // ===================== Structure =====================

    @Override
    public int checkUpgrade(UpgradeProbe scan, List<StructureError> errors) {
        // Both cores occupy the same cell. Never require the old core when testing the replacement.
        if (tier() == 0 && !scan.partial() && scan.probe(1)) return 1;
        return scan.required(tier()) ? tier() : -1;
    }

    @Override
    public IStructureDefinition<OTEVacuumPolarizer> getStructureDefinition() {
        return STRUCTURE.definition();
    }

    // ===================== Tooltip =====================

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        return BlackSunPresentation.tooltip(LAYOUT, 65, 65, 41, 23);
    }

    // ===================== Standard Overrides =====================

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity base) {
        return new OTEVacuumPolarizer(mName);
    }

}
