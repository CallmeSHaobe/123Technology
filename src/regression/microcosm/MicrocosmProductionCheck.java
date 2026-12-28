package com.newmaa.othtech.common.machine.machineclass.microcosm;

import static com.newmaa.othtech.common.machine.hatch.OTEMicrocosmInputHatch.stock;
import static com.newmaa.othtech.utils.LongFluidEjection.capacity;
import static com.newmaa.othtech.utils.LongFluidEjection.transferred;
import static gregtech.common.misc.WirelessNetworkManager.*;

import java.math.BigInteger;
import java.util.Arrays;
import java.util.LinkedHashMap;

import net.minecraft.nbt.NBTTagCompound;

import com.newmaa.othtech.common.machine.hatch.OTEMicrocosmCellBus;
import com.newmaa.othtech.common.machine.hatch.OTEMicrocosmInputHatch;

import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.util.GTUtility.FluidId;
import gregtech.api.util.GTUtility.ItemId;
import gregtech.api.util.ParallelHelper;
import tectech.recipe.EyeOfHarmonyRecipe;

/** Runs the production cycle and plan against deterministic inventory, energy and output boundaries. */
final class MicrocosmProductionCheck {

    private static final IGregTechTileEntity TILE = () -> OWNER;
    private static final BigInteger INITIAL = BigInteger.TEN.pow(35);
    private final OTEMicrocosmInputHatch upper = new OTEMicrocosmInputHatch(), lower = new OTEMicrocosmInputHatch();
    private final OTEMicrocosmCellBus bus;
    private MicrocosmCycle cycle = new MicrocosmCycle();

    private MicrocosmProductionCheck() throws ReflectiveOperationException {
        // Substitute only the physical AE read. Use the actual manifest and plan after that point.
        Class<MicrocosmManifest> type = MicrocosmManifest.class;
        java.lang.reflect.Constructor<MicrocosmManifest> constructor = type.getDeclaredConstructor();
        constructor.setAccessible(true);
        MicrocosmManifest manifest = constructor.newInstance();
        for (String name : new String[] { "fields", "counts", "recipe", "debug" }) {
            java.lang.reflect.Field field = type.getDeclaredField(name);
            field.setAccessible(true);
            switch (name) {
                case "fields": Arrays.fill((int[]) field.get(manifest), 8); break;
                case "counts": ((long[]) field.get(manifest))[MicrocosmManifest.Part.ARRAY.ordinal()] = 1; break;
                case "recipe": field.set(manifest, new EyeOfHarmonyRecipe()); break;
                case "debug": field.setBoolean(manifest, true); break;
            }
        }
        bus = new OTEMicrocosmCellBus(manifest);
        cycle.lock(bus, manifest);
    }

    private static void check(boolean ok) {
        if (!ok) throw new AssertionError();
    }

    private void start() { cycle.start(TILE, bus, upper, lower); }
    private void advance(long tick) { cycle.advance(TILE, bus, null, null, tick); }

    private void reload() {
        NBTTagCompound saved = cycle.save();
        cycle = new MicrocosmCycle();
        cycle.load(saved);
        check(saved.equals(cycle.save()));
    }

    private static void reset() {
        balance = INITIAL;
        debits = credits = ParallelHelper.rolls = 0;
        capacity = transferred = stock = 0;
    }

    static void run() throws ReflectiveOperationException {
        plans();
        reset();
        new MicrocosmProductionCheck().cancelCollection();
        reset();
        new MicrocosmProductionCheck().legacyCollection();
        reset();
        refillAfterRestart();
        reset();
        eightColumns();
    }

    private static void plans() {
        int[] arrays = { 0, 1, 2, 64, 1024, 8637 };
        int[] parallels = { 1, 8, 32, 2048, 65536, 2097152 };
        EyeOfHarmonyRecipe recipe = new EyeOfHarmonyRecipe();
        for (int i = 0; i < arrays.length; i++) {
            for (int level = 0; level <= 24; level++) {
                MicrocosmPlan p = new MicrocosmPlan(recipe, 8, 8, 8, arrays[i], level, false, true);
                check(p.parallels == parallels[i] && p.ticks == Math.max(1, 14527 >> level));
                check(p.hydrogen == (i == 0 ? 5_000_000_000L : 0) && p.helium == p.hydrogen);
                check(p.stellar == (i == 0 ? 0 : 62000L * parallels[i]));
                check(Math.abs(p.baseChance - .21) < 1E-12 && p.outputYield == .6);
                BigInteger cost = BigInteger.valueOf(recipe.getEUStartCost()).shiftLeft(2 * level);
                BigInteger refund = BigInteger.valueOf(recipe.getEUOutput());
                if (i > 0) {
                    double power = gregtech.api.util.GTUtility.powInt(2.3, Integer.numberOfTrailingZeros(parallels[i]));
                    BigInteger divisor = BigInteger.valueOf(20_700_000);
                    cost = cost.multiply(BigInteger.valueOf((long) (power * 1.63 * 1_000_000))).divide(divisor);
                    refund = refund.multiply(BigInteger.valueOf((long) (power * 1_000_000))).divide(divisor);
                }
                check(p.cost.equals(cost) && p.refund.equals(refund));
            }
        }
        MicrocosmPlan p = new MicrocosmPlan(recipe, 8, 8, 8, 1, 0, true, true);
        check(p.ticks == 200 && p.stellar == 496000);
        LinkedHashMap<ItemId, Long> items = new LinkedHashMap<>();
        LinkedHashMap<FluidId, Long> fluids = new LinkedHashMap<>();
        p.outputs(2, items, fluids);
        check(items.size() == 1 && items.containsValue(16L));
        check(fluids.size() == 1 && fluids.containsValue(24_000_000_000L));
    }

    private void legacyCollection() {
        cycle.confirmStart();
        stock = 400000;
        start();
        NBTTagCompound old = cycle.save();
        NBTTagCompound plan = old.getCompoundTag("plan");
        plan.removeTag("cabinetBonus");
        plan.setLong("stellar", 992000);
        cycle = new MicrocosmCycle();
        cycle.load(old);
        stock = 592000;
        start();
        check(stock == 0 && cycle.running() && cycle.duration() == 400 && debits == 1);
        reload();
        capacity = Long.MAX_VALUE;
        for (int tick = 1; tick <= 400; tick++) advance(tick);
        check(transferred == 12386304L && credits == 1);
        stock = 496000;
        start();
        check(cycle.running() && cycle.duration() == 200 && stock == 0 && debits == 2);
        check("running".equals(cycle.stateKey()));
    }

    private void cancelCollection() {
        stock = 400000;
        reload();
        start();
        check(cycle.configurable() && stock == 400000 && upper.calls == 0);
        check("standby".equals(cycle.stateKey()));
        cycle.confirmStart();
        balance = BigInteger.ZERO;
        start();
        check(upper.calls == 0 && cycle.batch() == 0);
        check("power".equals(cycle.stateKey()));
        balance = INITIAL;
        upper.limit = 100000;
        start();
        check(stock == 0 && lower.calls == 1 && !cycle.running());
        check("supply".equals(cycle.stateKey()));
        reload();
        upper.online = lower.online = false;
        stock = 96000;
        start();
        check(stock == 96000 && debits == 0);
        lower.online = true;
        balance = BigInteger.ZERO;
        start();
        check(stock == 0 && debits == 0 && !cycle.running());
        reload();
        cycle.requestRelease(bus);
        advance(20);
        check(bus.locked() && transferred == 0);
        capacity = 123456;
        advance(40);
        check(bus.locked() && transferred == 123456);
        check("return".equals(cycle.stateKey()));
        reload();
        capacity = Long.MAX_VALUE;
        advance(60);
        check(!bus.locked() && transferred == 496000 && credits == 0 && debits == 0);
    }

    private static void refillAfterRestart() throws ReflectiveOperationException {
        MicrocosmProductionCheck first = new MicrocosmProductionCheck();
        MicrocosmProductionCheck second = new MicrocosmProductionCheck();
        MicrocosmProductionCheck[] pair = { first, second };
        first.cycle.confirmStart();
        second.cycle.confirmStart();
        stock = 400000;
        first.start();
        second.start();
        first.reload();
        second.reload();
        check(stock == 0 && debits == 0);
        MicrocosmCycle[] cycles = { first.cycle, second.cycle };
        stock = 96000;
        for (int index : MicrocosmCycle.startOrder(cycles, 1)) pair[index].start();
        check(first.cycle.running() && !second.cycle.running() && stock == 0 && debits == 1);
        check(Arrays.equals(MicrocosmCycle.startOrder(cycles, 1), new int[] { 1, 0 }));
        stock = 321000;
        second.start();
        second.cycle.requestRelease(second.bus);
        capacity = Long.MAX_VALUE;
        second.advance(20);
        check(!second.bus.locked() && transferred == 321000 && debits == 1);
        first.cycle.requestRelease(first.bus);
        for (int tick = 1; tick <= 420; tick++) first.advance(tick);
        check(!first.bus.locked() && credits == 1 && ParallelHelper.rolls == 1);
    }

    private static void eightColumns() throws ReflectiveOperationException {
        MicrocosmProductionCheck[] columns = new MicrocosmProductionCheck[8];
        stock = 496000;
        for (int i = 0; i < columns.length; i++) {
            MicrocosmProductionCheck col = columns[i] = new MicrocosmProductionCheck();
            col.cycle.confirmStart();
            col.start();
            check(col.cycle.running() == (i == 0));
        }
        check(stock == 0 && debits == 1);
        stock = 7 * 496000L;
        for (MicrocosmProductionCheck col : columns) {
            col.start();
            check(col.cycle.running() && col.cycle.batch() == 1);
            col.cycle.requestRelease(col.bus);
        }
        MicrocosmPlan plan = columns[0].bus.inspect().plan();
        check(stock == 0 && debits == 8 && credits == 0);
        check(balance.equals(INITIAL.subtract(plan.cost.multiply(BigInteger.valueOf(8)))));
        for (int tick = 1; tick <= 520; tick++) {
            if (tick == 450) capacity = 100;
            if (tick == 500) capacity = Long.MAX_VALUE;
            for (MicrocosmProductionCheck col : columns) {
                if (tick == 100 || tick == 210 || tick == 460) col.reload();
                col.advance(tick);
                if (tick % 20 == 0) col.start();
                if (tick < 200) check(col.cycle.running() && col.cycle.progress() == tick);
                else check(!col.cycle.running() && col.bus.locked() == (tick < 500));
            }
            if (tick == 480) check(transferred == 100);
        }
        check(debits == 8 && credits == 8 && ParallelHelper.rolls == 8 && transferred == 198180864L);
        check(balance.equals(INITIAL.add(plan.refund.subtract(plan.cost).multiply(BigInteger.valueOf(8)))));
    }
}
