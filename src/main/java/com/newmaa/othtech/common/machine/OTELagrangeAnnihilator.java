package com.newmaa.othtech.common.machine;

import static com.newmaa.othtech.common.blocks.fluids.BlackSunFluids.*;
import static com.newmaa.othtech.common.machine.machineclass.blacksun.BlackSunMath.*;
import static com.newmaa.othtech.utils.OTHLocalization.text;
import static net.minecraft.util.StatCollector.canTranslate;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.Fluid;

import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;
import com.newmaa.othtech.common.blocks.solar.SolarCasing;
import com.newmaa.othtech.common.blocks.solar.SolarMachineBlockLoader;
import com.newmaa.othtech.common.machine.machineclass.OTHBlackSunMachineBase;
import com.newmaa.othtech.common.machine.machineclass.blacksun.BlackSunConsole.State;
import com.newmaa.othtech.common.machine.machineclass.blacksun.BlackSunFrame.UpgradeProbe;
import com.newmaa.othtech.common.machine.machineclass.blacksun.BlackSunStructure;
import com.newmaa.othtech.common.machine.machineclass.blacksun.BlackSunStructure.Layout;

import goodgenerator.loader.Loaders;
import gregtech.api.GregTechAPI;
import gregtech.api.casing.Casings;
import gregtech.api.enums.ItemList;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEHatchInputBus;
import gregtech.api.metatileentity.implementations.MTEHatchInputBusDebug;
import gregtech.api.structure.error.StructureError;
import gregtech.api.util.MultiblockTooltipBuilder;

@IMetaTileEntity.SkipGenerateDescription
public final class OTELagrangeAnnihilator extends OTHBlackSunMachineBase<OTELagrangeAnnihilator> {

    // ===================== Tuning Constants =====================

    private static final int CYCLE_TICKS = 100;
    private static final String BASE = "AnnihilatorUMV";
    private static final String UXV = "AnnihilatorUXV";
    private static final String MAX = "AnnihilatorMAX";
    private static final BlackSunStructure<OTELagrangeAnnihilator> STRUCTURE = new BlackSunStructure<>(
        OTELagrangeAnnihilator.class,
        Layout.ANNIHILATOR,
        new String[] { BASE },
        new String[] { BASE, UXV },
        new String[] { BASE, UXV, MAX });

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
    public void fillConsole(State state, NBTTagCompound data) {
        state.mass = data.getDouble("mass");
        state.upkeep = data.getDouble("upkeep");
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

    @Override
    protected String parallelInfo(int parallel) {
        return "";
    }

    private static String time(double mass) {
        long s = (long) life(mass);
        return String.format(Locale.ROOT, "%02d:%02d:%02d", s / 3600, s / 60 % 60, s % 60);
    }

    @Override
    protected void appendMachineInfo(List<String> tip, NBTTagCompound data, NBTTagCompound batch, boolean detail) {
        boolean show = batch.hasKey("a");
        long a = batch.getLong("a");
        long b = batch.getLong("b");
        String status = data.getString("status");
        double mass = data.getDouble("mass");
        tip.add(
            "§6" + tr("hud.mass")
                + " §f"
                + String.format(Locale.ROOT, "%.5f", mass)
                + "   §7"
                + tr("hud.life")
                + " §f"
                + time(mass));
        if (show) tip.add(
            "§7" + tr("hud.batch")
                + " §f"
                + batchFluid(batch)
                + " "
                + number(a)
                + " L  §7→ §d"
                + tr("hud.void")
                + " §f"
                + number(b)
                + " L");
        double upkeep = data.getDouble("upkeep");
        if ("running".equals(status) && upkeep > 0)
            tip.add("§7" + tr("hud.demand") + " §f" + String.format(Locale.ROOT, "%,.2f", upkeep) + " L/s");
        if (detail && mass > 0)
            tip.add("§7" + tr("hud.upkeep") + " §f" + String.format(Locale.ROOT, "%,.2f", mass * 10) + " L/s");
    }

    // ===================== Processing Logic =====================

    private static boolean isSeed(ItemStack stack) {
        return stack != null && stack.stackSize > 0 && ItemList.Black_Hole_Opener.isStackEqual(stack, false, true);
    }

    /** Select now, consume only when the fluid and energy transaction succeeds in this same tick. */
    private Runnable ignitionSeed() {
        if (isSeed(getControllerSlot())) return () -> decrStackSize(getControllerSlotIndex(), 1);
        for (MTEHatchInputBus bus : mInputBusses) {
            if (!bus.isValid() || !bus.getBaseMetaTileEntity()
                .isAllowedToWork()) continue;
            boolean debug = bus instanceof MTEHatchInputBusDebug;
            int slots = bus.getSizeInventory() - (debug ? 1 : 0);
            for (int i = 0; i < slots; i++) {
                if (!debug && !bus.isValidSlot(i)) continue;
                if (!isSeed(bus.getStackInSlot(i))) continue;
                if (debug) return () -> {};
                int slot = i;
                return () -> bus.decrStackSize(slot, 1);
            }
        }
        return null;
    }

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
    public boolean acceptsHatch(IMetaTileEntity hatch) {
        return (hatch != null && hatch.getClass() == MTEHatchInputBus.class) || super.acceptsHatch(hatch);
    }

    @Override
    public boolean keepsServiceInputs() {
        return true;
    }

    @Override
    public int checkUpgrade(UpgradeProbe scan, List<StructureError> errors) {
        // MAX adds to UXV, so it can never bypass a missing lower ring.
        int candidate = tier();
        for (int i = 1; i <= candidate; i++) {
            if (!scan.required(i)) return -1;
        }
        if (scan.partial()) return candidate;
        while (candidate < STRUCTURE.highestTier() && scan.probe(candidate + 1)) candidate++;
        return candidate;
    }

    @Override
    public IStructureDefinition<OTELagrangeAnnihilator> getStructureDefinition() {
        return STRUCTURE.definition(() -> {
            return StructureDefinition.<OTELagrangeAnnihilator>builder()
                .addShape(BASE, STRUCTURE.load(BASE))
                .addShape(UXV, STRUCTURE.load(UXV))
                .addShape(MAX, STRUCTURE.load(MAX))
                .addElement('B', STRUCTURE.block(Loaders.magneticFluxCasing, 0))
                .addElement('D', STRUCTURE.block(Loaders.antimatterContainmentCasing, 0))
                .addElement('F', STRUCTURE.block(GregTechAPI.sBlockCasingsBEC, 0))
                .addElement('I', STRUCTURE.block(Casings.FusionMachineCasingMKIV.getBlock(), 0))
                .addElement('J', STRUCTURE.solar(SolarCasing.SOLARON_FLUX_YOKE))
                .addElement('P', STRUCTURE.solar(SolarCasing.CRYSTAL_LIGHTGUIDE))
                .addElement('Q', STRUCTURE.solar(SolarCasing.SINGULARITY_CONTAINMENT))
                .addElement('R', STRUCTURE.solar(SolarCasing.GRAVITATIONAL_LENS))
                .addElement('S', STRUCTURE.solar(SolarCasing.LAGRANGE_STABILIZER))
                .addElement('W', STRUCTURE.solar(SolarCasing.LAGRANGE_PHASE_LOCKER))
                .addElement('X', STRUCTURE.solar(SolarCasing.EVENT_HORIZON_CONFLUENCE_VALVE))
                .addElement(
                    'c',
                    STRUCTURE.hatch('c', SolarMachineBlockLoader.casing, SolarCasing.SOLARON_FLUX_YOKE.meta))
                .build();
        });
    }

    private static List<String> structureHints() {
        List<String> hints = new ArrayList<>();
        String key = "ote.cm.sclac.";
        for (int i = 0; canTranslate(key + i); i++) hints.add(text(key + i));
        hints.add(text("oth.hint.blacksun.tier_lock"));
        hints.add(text("oth.hint.blacksun.ports"));
        return hints;
    }

    @Override
    public String[] getStructureDescription(ItemStack trigger) {
        List<String> lines = new ArrayList<>();
        lines.add("§b" + text("otht.con") + ": " + text("ote.tn.sclac"));
        lines.addAll(structureHints());
        lines.add(text("oth.hint.blacksun.build"));
        lines.add(text("ote.cm.sclac.seed_bus"));
        return lines.toArray(new String[0]);
    }

    // ===================== Tooltip =====================

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        final MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        tt.addMachineType(text("ote.tm.sclac.0"));
        String key = "ote.tm.sclac.";
        for (int i = 1; canTranslate(key + i); i++) {
            String line = text(key + i);
            if ("---".equals(line)) tt.addSeparator();
            else tt.addInfo(line);
        }
        tt.addSeparator()
            .addInfo(text("oth.hint.blacksun.wireless"))
            .addSeparator()
            .addInfo("§a123Technology - §7§lProject Black Sun")
            .beginStructureBlock(115, 59, 97, false)
            .addController(text("ote.tn.sclac"));
        for (String hint : structureHints()) tt.addStructureInfo(hint);
        tt.addInputHatch(text("oth.hint.blacksun.input"), 1)
            .addOutputHatch(text("oth.hint.blacksun.output"), 1)
            .addInputBus(text("ote.cm.sclac.seed_bus"), 1)
            .addStructureInfo(text("oth.hint.blacksun.debug"))
            .toolTipFinisher();
        return tt;
    }

    // ===================== Standard Overrides =====================

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity base) {
        return new OTELagrangeAnnihilator(mName);
    }

}
