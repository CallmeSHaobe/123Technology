package com.newmaa.othtech.machine;

import static com.newmaa.othtech.common.blocks.fluids.BlackSunFluids.*;
import static com.newmaa.othtech.machine.machineclass.blacksun.BlackSunMath.*;

import java.math.BigInteger;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.Fluid;

import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.newmaa.othtech.machine.machineclass.OTHBlackSunMachineBase;
import com.newmaa.othtech.machine.machineclass.blacksun.BlackSunConsole.State;
import com.newmaa.othtech.machine.machineclass.blacksun.BlackSunPresentation;
import com.newmaa.othtech.machine.machineclass.blacksun.BlackSunStructure;
import com.newmaa.othtech.machine.machineclass.blacksun.BlackSunStructure.Layout;

import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.util.MultiblockTooltipBuilder;

@IMetaTileEntity.SkipGenerateDescription
public final class OTELagrangeAnnihilator extends OTHBlackSunMachineBase<OTELagrangeAnnihilator> {

    // ===================== Tuning Constants =====================

    private static final Layout LAYOUT = Layout.ANNIHILATOR;
    private static final int CYCLE_TICKS = 100;
    private static final BlackSunStructure<OTELagrangeAnnihilator> STRUCTURE = new BlackSunStructure<>(
        OTELagrangeAnnihilator.class,
        LAYOUT,
        "AnnihilatorUMV",
        "AnnihilatorUXV",
        "AnnihilatorMAX");

    private boolean useStableFuel;
    private final int[] ports = new int[3];
    private final int[] weightOffsets = new int[3];
    private int diversion;
    private double mass, voidFraction, maintenanceCredit;
    private int blendPhase, blendRecipe;

    // ===================== Constructors =====================

    public OTELagrangeAnnihilator(int id, String name, String regional) {
        super(id, name, regional, STRUCTURE, CYCLE_TICKS);
    }

    private OTELagrangeAnnihilator(String name) {
        super(name, STRUCTURE, CYCLE_TICKS);
    }

    // ===================== NBT =====================

    @Override
    protected void saveMachine(NBTTagCompound t) {
        t.setDouble("mass", mass);
        t.setDouble("voidFraction", voidFraction);
        t.setDouble("maintenanceCredit", maintenanceCredit);
        t.setInteger("blendPhase", blendPhase);
        t.setInteger("blendRecipe", blendRecipe);
    }

    @Override
    protected void loadMachine(NBTTagCompound t, int[] controls) {
        useStableFuel = controls[1] == 1;
        ports[0] = controls[2];
        ports[1] = controls[3];
        ports[2] = controls[4];
        weightOffsets[0] = controls[5];
        weightOffsets[1] = controls[6];
        weightOffsets[2] = controls[7];
        diversion = controls[8];
        mass = Math.max(0, Math.min(1600, t.getDouble("mass")));
        voidFraction = t.getDouble("voidFraction");
        maintenanceCredit = t.getDouble("maintenanceCredit");
        blendPhase = t.getInteger("blendPhase");
        blendRecipe = t.getInteger("blendRecipe");
    }

    // ===================== Controls and Readout =====================

    @Override
    public int[] controlSnapshot() {
        return new int[] { powerLimit, useStableFuel ? 1 : 0, ports[0], ports[1], ports[2], weightOffsets[0],
            weightOffsets[1], weightOffsets[2], diversion };
    }

    @Override
    protected boolean acceptsPowerLimit() {
        return false;
    }

    @Override
    protected boolean applyMachineControl(int key, long value) {
        if (!validSetting(key, value)) return false;
        int v = (int) value;
        if (key == 1) {
            if (tier() == 0 && v > 0) return false;
            useStableFuel = v == 1;
        } else if (key <= 4) {
            int slot = key - 2;
            if (slot > tier() || (v != 0 && positive(v - 1) == null)) return false;
            ports[slot] = v;
            if (v == 0) weightOffsets[slot] = 0;
        } else if (key <= 7) {
            int slot = key - 5;
            if (slot > tier() || ports[slot] == 0) return false;
            weightOffsets[slot] = v;
        } else diversion = v;
        return true;
    }

    @Override
    public void sampleInputs(long[] inventory) {
        for (int i = 0; i < inventory.length; i++) inventory[i] = io.available(positive(i));
    }

    @Override
    public void fillConsole(State state) {
        state.life = (long) life(state.mass);
        if (state.paid) {
            for (int i = 0; i < state.used.length; i++) {
                Fluid f = positive(i);
                if (f != null) state.used[i] = delivered(f.getName());
            }
        }
    }

    @Override
    protected void appendReadout(NBTTagCompound data, boolean running) {
        data.setDouble("mass", mass);
        data.setDouble("upkeep", running ? lastBatch().getDouble("upkeep") : mass * 10);
    }

    // ===================== Processing Logic =====================

    @Override
    protected double reactorMass() {
        return mass;
    }

    @Override
    protected boolean runCycle(boolean enabled) {
        if (enabled && annihilate()) return true;
        if (mass > 0) maintain(1);
        return false;
    }

    private boolean annihilate() {
        Runnable consumeSeed = null;
        double initialMass = mass;
        if (initialMass <= 0) {
            consumeSeed = ignitionSeed();
            if (consumeSeed == null) return io.fail("ignite");
            initialMass = 1;
        }
        boolean advanced = useStableFuel;
        int tier = tier();
        if (advanced && tier == 0) return io.fail("tier");
        Fluid fuel = advanced ? full() : half();
        long max = (long) (1250 * initialMass);
        long amount = Math.min(io.available(fuel), max / (advanced ? 16 : 1));
        int[] weights = new int[7];
        int sum = 0;
        for (int slot = 0; slot <= tier; slot++) {
            int id = ports[slot] - 1;
            if (id < 0) continue;
            int weight = 1 + weightOffsets[slot];
            weights[id] += weight;
            sum += weight;
        }
        if (sum == 0 || amount == 0) return io.fail("fuel");
        long[] available = new long[weights.length];
        int recipe = 0;
        for (int i = 0; i < weights.length; i++) {
            recipe = 34 * recipe + weights[i];
            if (weights[i] > 0) available[i] = io.available(positive(i));
        }
        Blend blend = new Blend(weights, recipe == blendRecipe ? blendPhase : 0);
        long room = io.room(voidFluid());
        if (room == 0) return io.fail("blocked");
        long carry = Math.round(voidFraction * 100);
        int scale = advanced ? 16 : 1;
        amount = blend.fit(amount, available, room, carry, scale);
        if (amount == 0) {
            // Even one litre of fuel can yield several litres of Nullity. Probe the next blend slot only.
            blend.allocate(1);
            return io.fail(blend.residue(carry, scale) / 100 > room ? "blocked" : "fuel");
        }
        double alpha = 0, growth = 0;
        for (int i = 0; i < weights.length; i++) {
            long share = blend.used(i);
            if (share == 0) continue;
            io.need(positive(i), share);
            alpha += share * exponent(i, initialMass) / amount;
            growth += share * GROWTH[i] / amount;
        }
        long equivalent = amount * (advanced ? 16 : 1);
        double load = equivalent / (1250 * initialMass);
        double divert = diversion / 20D;
        double gross = (advanced ? 4e10 : 1e10) * Math.pow(equivalent, alpha);
        BigInteger delivered = java.math.BigDecimal.valueOf(gross * (1 - divert))
            .movePointRight(2)
            .toBigInteger();
        long waste = blend.residue(carry, scale);
        io.need(fuel, amount);
        io.make(voidFluid(), waste / 100);
        if (!io.commit(delivered.negate(), CYCLE_TICKS)) return false;
        if (consumeSeed != null) {
            consumeSeed.run();
            mass = initialMass;
        }
        describeBatch(amount, waste / 100, 0, fuel, false);
        for (int i = 0; i < weights.length; i++) {
            if (blend.used(i) > 0) recordFlow(positive(i), blend.used(i));
        }
        voidFraction = (waste % 100) / 100D;
        blendPhase = blend.allocate(amount);
        blendRecipe = recipe;
        if (load < .1) {
            double required = maintain(1 - load * 10);
            lastBatch().setDouble("upkeep", required / 5);
        } else mass = grow(mass, tier, 5 * ((load - .1) / .9) * (1 + 7 * divert) * growth);
        lastParallel = 1;
        return true;
    }

    // Return demand for the five-second interval before credit, partial payment or mass loss.
    private double maintain(double deficit) {
        double required = mass * 50 * deficit;
        if (required <= 0) return 0;
        String state = io.status();
        BigInteger power = io.power();
        io.begin();
        maintenanceCredit += io.takeUpTo(spacetime(), Math.max(0, (long) Math.ceil(required - maintenanceCredit)));
        double used = Math.min(required, maintenanceCredit);
        maintenanceCredit -= used;
        if (used < required) mass = decay(mass, 5 * deficit * (1 - used / required));
        io.restoreReadout(state, power);
        return required;
    }
    // ===================== Structure =====================

    @Override
    public IStructureDefinition<OTELagrangeAnnihilator> getStructureDefinition() {
        return STRUCTURE.definition();
    }

    // ===================== Tooltip =====================

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        return BlackSunPresentation.tooltip(LAYOUT, 115, 115, 59, 97);
    }

    // ===================== Standard Overrides =====================

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity base) {
        return new OTELagrangeAnnihilator(mName);
    }

}
