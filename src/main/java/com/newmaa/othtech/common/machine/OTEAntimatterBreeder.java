package com.newmaa.othtech.common.machine;

import static com.newmaa.othtech.common.blocks.fluids.BlackSunFluids.*;
import static com.newmaa.othtech.common.machine.machineclass.blacksun.BlackSunMath.*;
import static com.newmaa.othtech.utils.OTHLocalization.text;
import static net.minecraft.util.StatCollector.canTranslate;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.Fluid;

import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;
import com.newmaa.othtech.common.OTHItemList;
import com.newmaa.othtech.common.blocks.solar.SolarCasing;
import com.newmaa.othtech.common.blocks.solar.SolarMachineBlockLoader;
import com.newmaa.othtech.common.dimensions.solar.SolarCoreLoader;
import com.newmaa.othtech.common.machine.machineclass.OTHBlackSunMachineBase;
import com.newmaa.othtech.common.machine.machineclass.blacksun.BlackSunConsole.State;
import com.newmaa.othtech.common.machine.machineclass.blacksun.BlackSunFrame.UpgradeProbe;
import com.newmaa.othtech.common.machine.machineclass.blacksun.BlackSunStructure;
import com.newmaa.othtech.common.machine.machineclass.blacksun.BlackSunStructure.Layout;

import goodgenerator.loader.Loaders;
import gregtech.api.GregTechAPI;
import gregtech.api.casing.Casings;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.structure.error.StructureError;
import gregtech.api.structure.error.StructureErrors;
import gregtech.api.util.MultiblockTooltipBuilder;

@IMetaTileEntity.SkipGenerateDescription
public final class OTEAntimatterBreeder extends OTHBlackSunMachineBase<OTEAntimatterBreeder> {

    // ===================== Tuning Constants =====================

    private static final int CYCLE_TICKS = 20;
    private static final String BASE = "Breeder";
    private static final BlackSunStructure<OTEAntimatterBreeder> STRUCTURE = new BlackSunStructure<>(
        OTEAntimatterBreeder.class,
        Layout.BREEDER,
        new String[] { BASE },
        new String[] { BASE });

    private int breedingMode, stableRatio, selectedMedium;
    private int excitationLog = 2; // New arrays start at 4x.
    private int seedTargetLog = 6;
    private final Chambers chambers = new Chambers();
    private long stock, active, reflux;
    private long activeLimit, seedTarget, rateLimit;
    private int channels = Chambers.COUNT;
    private double fatigue, fraction, mediumCredit;
    private int idle, mediumType, normalCarry, stableCarry;
    private boolean frozen;

    // ===================== Constructors =====================

    public OTEAntimatterBreeder(int id, String name, String regional) {
        super(id, name, regional, STRUCTURE, CYCLE_TICKS);
    }

    private OTEAntimatterBreeder(String name) {
        super(name, STRUCTURE, CYCLE_TICKS);
    }

    // ===================== NBT =====================

    @Override
    protected void saveMachine(NBTTagCompound t) {
        t.setLong("stock", stock);
        t.setDouble("fatigue", fatigue);
        t.setDouble("fraction", fraction);
        t.setInteger("normalCarry", normalCarry);
        t.setInteger("stableCarry", stableCarry);
        t.setDouble("mediumCredit", mediumCredit);
        t.setInteger("mediumType", mediumType);
        t.setInteger("idle", idle);
        t.setBoolean("frozen", frozen);
        t.setLong("active", active);
        t.setLong("activeLimit", activeLimit);
        t.setLong("reflux", reflux);
        t.setLong("seedTarget", seedTarget);
        t.setLong("rateLimit", rateLimit);
        t.setInteger("channels", channels);
    }

    @Override
    protected void loadMachine(NBTTagCompound t, int[] controls) {
        breedingMode = controls[1];
        stableRatio = controls[2];
        selectedMedium = controls[3];
        excitationLog = controls[4];
        seedTargetLog = controls[5];
        stock = Math.max(0, Math.min(1000000000000L, t.getLong("stock")));
        fatigue = Math.max(0, t.getDouble("fatigue"));
        fraction = t.getDouble("fraction");
        normalCarry = Math.floorMod(t.getInteger("normalCarry"), 100);
        stableCarry = Math.floorMod(t.getInteger("stableCarry"), 1600);
        mediumCredit = t.getDouble("mediumCredit");
        mediumType = t.getInteger("mediumType");
        idle = t.getInteger("idle");
        frozen = t.getBoolean("frozen");
        active = frozen ? 0 : t.hasKey("active") ? bounded(t.getLong("active"), stock) : stock;
        activeLimit = bounded(t.getLong("activeLimit"), 1000000000000L);
        seedTarget = bounded(t.getLong("seedTarget"), 1000000000000L);
        rateLimit = bounded(t.getLong("rateLimit"), 98500);
        reflux = bounded(t.getLong("reflux"), 1576000);
        channels = (int) bounded(t.getInteger("channels"), Chambers.COUNT);
        if (channels == 0) channels = Chambers.COUNT;
    }

    // ===================== Controls and Readout =====================

    @Override
    public int[] controlSnapshot() {
        return new int[] { powerLimit, breedingMode, stableRatio, selectedMedium, excitationLog, seedTargetLog, 0, 0,
            0 };
    }

    @Override
    protected boolean applyMachineControl(int key, long value) {
        // The console sends an absolute seed target, while old saves store its exponent in slot 5.
        if (key >= 5) {
            long max = key < 7 ? seedCapacity() : key == 7 ? 98500 : Chambers.COUNT;
            if (value > max || (value == 0 && (key == 5 || key == 8))) return false;
            switch (key) {
                case 5 -> seedTarget = value;
                case 6 -> activeLimit = value;
                case 7 -> rateLimit = value;
                case 8 -> channels = (int) value;
            }
            return true;
        }
        if (!validSetting(key, value)) return false;
        int v = (int) value;
        if (key == 2 && tier() == 0 && v > 0) return false;
        if (key == 3 && v > 0 && medium(v) == null) return false;
        switch (key) {
            case 1 -> breedingMode = v;
            case 2 -> stableRatio = v;
            case 3 -> selectedMedium = v;
            case 4 -> excitationLog = v;
        }
        return true;
    }

    @Override
    public void sampleInputs(long[] inventory) {
        for (int i = 1; i <= 3; i++) inventory[i] = io.available(medium(i));
    }

    @Override
    public void fillConsole(State state, NBTTagCompound data) {
        state.stock = data.getLong("stock");
        state.active = data.getLong("live");
        state.fatigue = data.getLong("fatigue");
        if (state.paid) {
            NBTTagCompound batch = data.getCompoundTag("batch");
            state.retain = batch.getLong("retain");
            state.medium = batch.getInteger("medium");
            state.mediumCost = batch.getLong("mediumCost");
        }
        state.numbers[5] = seedGoal();
        state.numbers[6] = activeLimit;
        state.numbers[7] = rateLimit;
        state.numbers[8] = channels;
    }

    @Override
    protected void appendReadout(NBTTagCompound data, boolean running) {
        data.setLong("stock", stock);
        data.setLong("live", active);
        data.setLong("fatigue", Math.round(fatigue));
        data.setLong("backlog", data.getLong("backlog") + reflux);
    }

    @Override
    protected String parallelInfo(int parallel) {
        return "  §b" + text("ote.tm.saba.setting.4") + " " + parallel + "×";
    }

    @Override
    protected void appendMachineInfo(List<String> tip, NBTTagCompound data, NBTTagCompound batch, boolean detail) {
        boolean show = batch.hasKey("a");
        long a = batch.getLong("a");
        long b = batch.getLong("b");
        tip.add(
            "§7" + tr("seed") + " §f" + number(data.getLong("live")) + " / " + number(data.getLong("stock")) + " L");
        if (show)
            tip.add("§b" + tr("hud.half") + " §f" + number(a) + " L   §d" + tr("hud.full") + " §f" + number(b) + " L");
        if (detail) tip.add(
            "§7" + tr("fatigue")
                + " §f"
                + number(data.getLong("fatigue"))
                + (show ? "  §7" + tr("hud.retain") + " §f" + number(batch.getLong("retain")) + " L" : ""));
    }

    // ===================== Processing Logic =====================

    private long seedCapacity() {
        return tier() == 0 ? 10000000000L : 1000000000000L;
    }

    private long seedGoal() {
        return Math.min(seedCapacity(), seedTarget > 0 ? seedTarget : (long) Math.pow(10, seedTargetLog));
    }

    @Override
    protected boolean runCycle(boolean enabled) {
        double before = fatigue;
        if (!enabled || dimension() != SolarCoreLoader.id()) {
            if (stock > 0) freeze();
            fatigue = Math.max(0, before - 25000);
            return io.fail(enabled ? "dimension" : frozen ? "frozen" : "idle");
        }
        duringPaidCycle();
        boolean ok = breed();
        if (!ok) {
            fatigue = Math.max(0, before - 25000);
            if (stock > 0 && !frozen) {
                String cause = io.status();
                io.begin();
                BigInteger upkeep = energy(restraint(active), CYCLE_TICKS);
                if (++idle >= 60 || !allowed(upkeep, CYCLE_TICKS) || !io.commit(upkeep, CYCLE_TICKS)) freeze();
                io.fail(frozen ? "frozen" : cause);
            }
        }
        return ok;
    }

    private void freeze() {
        frozen = true;
        active = chambers.distribute(stock, seedCapacity(), 0, channels);
    }

    // One bounded, already-paid return pass for single-fluid hatches. Once moved into
    // the IO queue a litre belongs only to that queue, including on a partial ME flush.
    @Override
    protected void duringPaidCycle() {
        if (reflux <= 0 || io.hasPending() || dimension() != SolarCoreLoader.id()) return;
        io.begin();
        long amount = Math.min(reflux, io.room(half()));
        if (amount > 0) {
            io.make(half(), amount);
            if (io.commit(BigInteger.ZERO, CYCLE_TICKS)) {
                reflux -= amount;
                getBaseMetaTileEntity().markDirty();
                io.flush();
            }
        }
        io.begin();
    }

    private boolean fitsTogether(long normal, long stable) {
        Map<Fluid, Long> products = new LinkedHashMap<>();
        products.put(half(), normal);
        products.put(full(), stable);
        return io.canFit(products);
    }

    private boolean breed() {
        if (reflux != 0 || io.hasPending()) return io.fail("blocked");
        int tier = tier();
        long cap = seedCapacity();
        long goal = seedGoal();
        int mode = breedingMode;
        // The seed is transferred to inventory, not counted as new output.
        long seed = Math.min(Math.max(0, goal - stock), io.available(half()));
        if (seed > 0) {
            io.need(half(), seed);
            if (!io.commit(BigInteger.ZERO, CYCLE_TICKS)) return false;
            stock += seed;
            io.begin();
        }
        if (stock == 0) return io.fail("seed");
        long live = chambers.distribute(stock, cap, activeLimit == 0 ? cap : activeLimit, channels);
        if (!frozen) active = Math.min(live, active + seed);
        long warming = live - active;
        BigInteger thaw = warming > 0 ? energy(restraint(warming), 6000) : BigInteger.ZERO;
        int log = excitationLog;
        while (log >= 0 && !allowed(energy(excitation(tier, live, 1 << log), CYCLE_TICKS).add(thaw), CYCLE_TICKS)) {
            if (mode == 3) return io.fail("power");
            log--;
        }
        if (log < 0) return io.fail("power");
        BreedingRequest request = new BreedingRequest();
        request.tier = tier;
        request.live = live;
        request.toKeep = Math.max(0, goal - stock);
        if (mode == 2 && request.toKeep == 0) return io.fail("target");
        request.percent = tier == 0 ? 0 : stableRatio * 10;
        request.capacity = io.available(proto());
        request.rateLimit = rateLimit;
        request.halfRoom = io.room(half());
        long primeAvailable = tier == 0 && selectedMedium != 2 ? 0 : io.available(prime());
        request.fullRoom = tier == 0 ? 0 : Math.min(io.room(full()), primeAvailable);
        request.medium = log == 0 ? 0 : selectedMedium;
        request.mediumAvailable = request.medium == 2 ? primeAvailable
            : request.medium == 0 ? 0 : io.available(medium(request.medium));
        request.mediumCredit = request.medium == mediumType ? mediumCredit : 0;
        request.fatigue = fatigue;
        request.fraction = fraction;
        request.normalCarry = normalCarry;
        request.stableCarry = stableCarry;

        BreedingBatch batch = request.select(log, mode == 0, this::fitsTogether);
        Split split = batch.split;
        long normal = split.normal, stable = split.stable;
        if (batch.actual == 0) {
            boolean partial = batch.fraction > fraction || split.normalCarry > normalCarry
                || split.stableCarry > stableCarry;
            if (request.capacity == 0
                || (request.percent == 100 && request.toKeep == 0 && (primeAvailable == 0 || request.capacity < 16)))
                return io.fail("fuel");
            if (!partial || (request.toKeep == 0 && !((request.percent < 100 && request.halfRoom > 0)
                || (request.percent > 0 && request.fullRoom > 0 && request.capacity >= 16)))) return io.fail("blocked");
        }
        // A single-fluid tank needs two passes. Only the selected batch is charged.
        long returnHalf = normal > 0 && stable > 0 && !fitsTogether(normal, stable) ? normal : 0;
        io.need(proto(), batch.actual);
        io.need(prime(), stable);
        io.need(medium(batch.medium), batch.fluidCost);
        io.make(half(), normal - returnHalf);
        io.make(full(), stable);
        int parallel = 1 << batch.log;
        BigInteger bill = energy(excitation(tier, live, parallel), CYCLE_TICKS).add(thaw);
        if (!io.commit(bill, CYCLE_TICKS)) return false;
        describeBatch(normal, stable, batch.keep, null, false);
        lastBatch().setInteger("medium", batch.medium);
        lastBatch().setLong("mediumCost", batch.fluidCost);
        reflux = returnHalf;
        stock += batch.keep;
        active = chambers.distribute(stock, cap, activeLimit == 0 ? cap : activeLimit, channels);
        idle = 0;
        frozen = false;
        fraction = batch.fraction;
        normalCarry = split.normalCarry;
        stableCarry = split.stableCarry;
        mediumCredit = batch.mediumCredit;
        mediumType = batch.medium;
        fatigue = Math.max(0, fatigue + batch.actual / 16D - 25000);
        lastParallel = parallel;
        return true;
    }
    // ===================== Structure =====================

    @Override
    public ItemStack upgradeItem() {
        return OTHItemList.PhaseConjugateCore.get(1);
    }

    @Override
    public int checkUpgrade(UpgradeProbe scan, List<StructureError> errors) {
        boolean core = scan.hasCore();
        if (tier() > 0 && !core) {
            errors.add(StructureErrors.of("ote.cm.saba.missing_core"));
            return -1;
        }
        return core && !scan.partial() ? 1 : tier();
    }

    @Override
    public IStructureDefinition<OTEAntimatterBreeder> getStructureDefinition() {
        return STRUCTURE.definition(() -> {
            return StructureDefinition.<OTEAntimatterBreeder>builder()
                .addShape(BASE, STRUCTURE.load(BASE))
                .addElement('B', STRUCTURE.block(Loaders.magneticFluxCasing, 0))
                .addElement('D', STRUCTURE.block(Loaders.antimatterContainmentCasing, 0))
                .addElement('F', STRUCTURE.block(GregTechAPI.sBlockCasingsBEC, 0))
                .addElement('I', STRUCTURE.block(Casings.FusionMachineCasingMKIV.getBlock(), 0))
                .addElement('J', STRUCTURE.solar(SolarCasing.SOLARON_FLUX_YOKE))
                .addElement('L', STRUCTURE.block(SolarMachineBlockLoader.window, 0))
                .addElement('N', STRUCTURE.solar(SolarCasing.ANTIMATTER_CELL))
                .addElement('O', STRUCTURE.solar(SolarCasing.PHASE_CONJUGATE))
                .addElement('P', STRUCTURE.solar(SolarCasing.CRYSTAL_LIGHTGUIDE))
                .addElement('b', STRUCTURE.hatch('b', Casings.FusionMachineCasingMKIV.getBlock(), 0))
                .build();
        });
    }

    private static List<String> structureHints() {
        List<String> hints = new ArrayList<>();
        String key = "ote.cm.saba.";
        for (int i = 0; canTranslate(key + i); i++) hints.add(text(key + i));
        hints.add(text("oth.hint.blacksun.tier_lock"));
        hints.add(text("oth.hint.blacksun.ports"));
        return hints;
    }

    @Override
    public String[] getStructureDescription(ItemStack trigger) {
        List<String> lines = new ArrayList<>();
        lines.add("§b" + text("otht.con") + ": " + text("ote.tn.saba"));
        lines.addAll(structureHints());
        lines.add(text("oth.hint.blacksun.build"));
        return lines.toArray(new String[0]);
    }

    // ===================== Tooltip =====================

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        final MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        tt.addMachineType(text("ote.tm.saba.0"));
        String key = "ote.tm.saba.";
        for (int i = 1; canTranslate(key + i); i++) {
            String line = text(key + i);
            if ("---".equals(line)) tt.addSeparator();
            else tt.addInfo(line);
        }
        tt.addSeparator()
            .addInfo(text("oth.hint.blacksun.wireless"))
            .addSeparator()
            .addInfo("§a123Technology - §7§lProject Black Sun")
            .beginStructureBlock(67, 92, 75, false)
            .addController(text("ote.tn.saba"));
        for (String hint : structureHints()) tt.addStructureInfo(hint);
        tt.addInputHatch(text("oth.hint.blacksun.input"), 1)
            .addOutputHatch(text("oth.hint.blacksun.output"), 1)
            .addStructureInfo(text("oth.hint.blacksun.debug"))
            .toolTipFinisher();
        return tt;
    }

    // ===================== Standard Overrides =====================

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity base) {
        return new OTEAntimatterBreeder(mName);
    }

}
