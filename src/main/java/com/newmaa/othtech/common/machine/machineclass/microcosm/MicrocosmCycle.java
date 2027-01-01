package com.newmaa.othtech.common.machine.machineclass.microcosm;

import static com.newmaa.othtech.utils.OTHLocalization.format;
import static com.newmaa.othtech.utils.OTHLocalization.text;
import static gregtech.common.misc.WirelessNetworkManager.addEUToGlobalEnergyMap;
import static gregtech.common.misc.WirelessNetworkManager.getUserEU;

import java.math.BigInteger;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.fluids.FluidStack;

import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.common.machine.hatch.OTEMicrocosmCellBus;
import com.newmaa.othtech.common.machine.hatch.OTEMicrocosmInputHatch;
import com.newmaa.othtech.common.world.BlackSunProgress;
import com.newmaa.othtech.utils.LongFluidAmounts;
import com.newmaa.othtech.utils.LongFluidEjection;

import gregtech.api.enums.Materials;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEHatchOutput;
import gregtech.api.metatileentity.implementations.MTEHatchOutputBus;
import gregtech.api.util.GTUtility.FluidId;
import gregtech.api.util.GTUtility.ItemId;
import gregtech.api.util.ParallelHelper;
import gregtech.common.tileentities.machines.outputme.MTEHatchOutputBusME;
import gregtech.common.tileentities.machines.outputme.MTEHatchOutputME;

/** Server-thread state for one column. No item cell or live hatch is serialized here. */
public final class MicrocosmCycle {

    private enum Phase {
        IDLE,
        COLLECT,
        DRAIN,
        RETURN,
        DEBIT,
        RUN,
        CREDIT,
        OUTPUT,
        WRITE,
        FROZEN
    }

    private Phase phase = Phase.IDLE;
    private String binding = "", signature = "", history = "", waitReason = "idle";
    private boolean release, enabled;
    // Negative values are legacy saves whose effective level depends on the physical cell.
    private static final int FOLLOW_CELL = -1, LEGACY_ON = -2;
    private int level;
    private long batch, successes;
    private UUID account;
    private BigInteger cost = BigInteger.ZERO, refund = BigInteger.ZERO;
    private int progress, duration, parallels, recorded;
    private double pity = Double.MIN_VALUE, lastChance, chance;
    private long failure;
    private Map<FluidId, Long> held = new LinkedHashMap<>();
    private final Map<ItemId, Long> items = new LinkedHashMap<>();
    private Map<FluidId, Long> fluids = new LinkedHashMap<>();
    private NBTTagCompound snapshot = new NBTTagCompound();

    public int progress() {
        return progress;
    }

    public int duration() {
        return duration;
    }

    public long batch() {
        return batch;
    }

    public boolean locked() {
        return !binding.isEmpty();
    }

    public int renderKey() {
        if (!running()) return 0;
        return 1 + (int) snapshot.getLong("tier") * 16 + (int) snapshot.getLong("required");
    }

    public boolean running() {
        return phase == Phase.RUN;
    }

    public boolean bound(OTEMicrocosmCellBus bus) {
        return bus.matches(binding);
    }

    public void lock(OTEMicrocosmCellBus bus, MicrocosmManifest manifest) {
        if (locked() || bus.locked() || phase != Phase.IDLE) return;
        binding = UUID.randomUUID()
            .toString();
        signature = manifest.signature();
        enabled = false;
        level = manifest.circuit();
        bus.lock(binding);
        waitReason = "idle";
    }

    public String controlKey() {
        return "/" + enabled + "/" + level + "/" + release;
    }

    public boolean configurable() {
        return locked() && !enabled && !release && phase == Phase.IDLE;
    }

    public int overclock(MicrocosmManifest manifest) {
        if (!locked() || level == FOLLOW_CELL) return manifest.circuit();
        return level == LEGACY_ON ? Math.max(1, manifest.circuit()) : level;
    }

    // A partially collected pre-upgrade batch must finish against its original reservation.
    private MicrocosmPlan batchPlan(MicrocosmManifest manifest) {
        return manifest.plan(overclock(manifest), phase == Phase.IDLE || snapshot.getBoolean("cabinetBonus"));
    }

    public void setLevel(int value) {
        if (configurable() && value >= 0 && value <= 24) level = value;
    }

    public void confirmStart() {
        if (configurable()) enabled = true;
    }

    public void requestRelease(OTEMicrocosmCellBus bus) {
        if (!bound(bus)) return;
        release = true;
        if (phase == Phase.COLLECT) phase = held.isEmpty() ? Phase.IDLE : Phase.RETURN;
        if (phase == Phase.IDLE) finish(bus);
    }

    private void finish(OTEMicrocosmCellBus bus) {
        phase = Phase.IDLE;
        progress = duration = 0;
        waitReason = "idle";
        if (release && bound(bus)) {
            bus.release(binding);
            binding = signature = "";
            release = enabled = false;
            level = 0;
        }
    }

    public String status() {
        String state = switch (phase) {
            case IDLE -> text("ote.mcc." + (enabled ? waitReason : "standby"));
            case COLLECT -> text("ote.mcc." + waitReason);
            case RUN -> format("ote.mcc.running", progress, duration);
            case OUTPUT -> format(
                "ote.mcc.output",
                successes,
                parallels,
                items.size(),
                fluids.size() + (failure > 0 ? 1 : 0));
            case RETURN -> text("ote.mcc.return");
            default -> format(
                "ote.mcc.frozen",
                batch,
                phase.name(),
                String.valueOf(account),
                MicrocosmPlan.scientific(MicrocosmPlan.maxUnits(cost)),
                MicrocosmPlan.scientific(MicrocosmPlan.maxUnits(refund)));
        };
        return release ? state + " " + text("ote.mcc.releasing") : state;
    }

    /** Small read-only panel payload. No stack, token or full manifest crosses the network. */
    public static final class View {

        public String state = "offline", planet = "", icon = "", error = "", pending = "";
        public int version, progress, duration, parallels, arrays, circuit, a, c, s, itemTypes, fluidTypes;
        public long first, second, needFirst, needSecond, successes, batch;
        public boolean locked, release, debug, ready, configurable, present, complete;
        public int networkMask, planetTier;
        public boolean firstInstalled, secondInstalled, itemOutput, fluidOutput, waitingForChunks;

        public double probability, cost, refund, yieldFactor;
        public long[] amounts;

        // The controller can start the next batch only on a 20-tick scheduling boundary.
        public long cycleTicks() {
            return Math.max(1L, (duration + 19L) / 20) * 20;
        }

        public double perSecond(int index) {
            if (amounts == null || duration <= 0 || !"running".equals(state)) return 0;
            double chance = (int) (probability * 10000) / 10000.0;
            return amounts[index] * yieldFactor * parallels * chance * 20.0 / cycleTicks();
        }

        public void preview(MicrocosmManifest manifest, MicrocosmCycle cycle) {
            state = "unreadable";
            if (!manifest.valid()) {
                if (!manifest.errors()
                    .isEmpty())
                    error = manifest.errors()
                        .get(0)
                        .getUnformattedText();
                return;
            }
            var plan = cycle.batchPlan(manifest);
            planet = plan.recipe.getRecipeTriggerItem()
                .getDisplayName();
            debug = manifest.debug();
            planetTier = (int) plan.recipe.getRocketTier() + 1;
            duration = plan.ticks;
            parallels = plan.parallels;
            arrays = plan.arrays;
            circuit = plan.circuit;
            a = plan.acceleration + 1;
            c = plan.compression + 1;
            s = plan.stability + 1;
            needFirst = plan.stellar > 0 ? plan.stellar : plan.hydrogen;
            needSecond = plan.helium;
            cost = MicrocosmPlan.maxUnits(plan.cost);
            refund = MicrocosmPlan.maxUnits(plan.refund);
            yieldFactor = plan.outputYield * plan.outputMultiplier;
            amounts = manifest.dashboardFluids();
            probability = MicrocosmPlan.clamp(plan.baseChance);
            state = "unlocked";
            ready = true;
        }
    }

    /** Shared by the GUI and the wall display. Never build a manifest just to refresh the panel. */
    public String stateKey() {
        return switch (phase) {
            case IDLE, COLLECT -> enabled ? waitReason : "standby";
            case RETURN -> "return";
            case OUTPUT -> "output";
            case RUN -> "running";
            default -> "frozen";
        };
    }

    public void describe(View v) {
        v.locked = locked();
        v.configurable = configurable();
        v.release = release;
        v.batch = batch;
        if (!locked()) return;
        v.state = stateKey();
        v.progress = progress;
        if (phase == Phase.COLLECT || phase == Phase.RETURN) {
            held.forEach((id, amount) -> {
                if (id.getFluidStack()
                    .isFluidEqual(Materials.Helium.getGas(1))) v.second = amount;
                else v.first = amount;
            });
        }
        if (phase == Phase.RUN || phase == Phase.OUTPUT) {
            v.cost = MicrocosmPlan.maxUnits(cost);
            v.refund = MicrocosmPlan.maxUnits(refund);
            v.duration = duration;
            v.parallels = parallels;
            v.probability = chance;
            v.first = v.needFirst;
            v.second = v.needSecond;
        }
        if (phase == Phase.OUTPUT) {
            v.successes = successes;
            v.itemTypes = items.size();
            v.fluidTypes = fluids.size() + (failure > 0 ? 1 : 0);
            if (!items.isEmpty()) {
                var item = items.entrySet()
                    .iterator()
                    .next();
                v.pending = item.getValue() + " x "
                    + item.getKey()
                        .getItemStack()
                        .getDisplayName();
            }
            if (failure > 0) v.pending += "\n" + failure
                + " mB "
                + Materials.SpaceTime.getMolten(1)
                    .getLocalizedName();
            if (!fluids.isEmpty()) {
                var fluid = fluids.entrySet()
                    .iterator()
                    .next();
                v.pending += "\n" + fluid.getValue()
                    + " mB "
                    + fluid.getKey()
                        .getFluidStack()
                        .getLocalizedName();
            }
        }
        if ("frozen".equals(v.state)) v.error = status();
    }

    // Queue rotation is for fairness only. Keep page order stable while a hatch is blocked.
    public java.util.List<String> remaining() {
        java.util.List<String> rows = new java.util.ArrayList<>();
        if (phase == Phase.RETURN || phase == Phase.COLLECT || phase == Phase.DRAIN || phase == Phase.WRITE) {
            held.forEach(
                (id, amount) -> rows.add(
                    text("ote.mcc.gui.reserved") + " "
                        + id.getFluidStack()
                            .getLocalizedName()
                        + "  "
                        + amount
                        + " mB"));
        }
        if (phase == Phase.OUTPUT || phase == Phase.WRITE) {
            items.forEach(
                (id, amount) -> rows.add(
                    id.getItemStack()
                        .getDisplayName() + "  ×"
                        + amount));
            fluids.forEach(
                (id, amount) -> rows.add(
                    id.getFluidStack()
                        .getLocalizedName() + "  "
                        + amount
                        + " mB"));
            if (failure > 0) rows.add(
                text("ote.mcc.gui.failure") + " "
                    + Materials.SpaceTime.getMolten(1)
                        .getLocalizedName()
                    + "  "
                    + failure
                    + " mB");
        }
        Collections.sort(rows);
        return rows;
    }

    // ===================== Start and rollback =====================

    // Finish partial reservations before empty columns can split a refill from the same ME network.
    // Snapshot the order before any pull changes the queues. Both groups retain the controller's rotation.
    public static int[] startOrder(MicrocosmCycle[] columns, int next) {
        int[] order = new int[columns.length];
        int count = 0;
        for (int pass = 0; pass < 2; pass++) {
            for (int offset = 0; offset < columns.length; offset++) {
                int index = (next + offset) % columns.length;
                MicrocosmCycle column = columns[index];
                boolean reserved = column.phase == Phase.COLLECT && !column.held.isEmpty();
                if (reserved == (pass == 0)) order[count++] = index;
            }
        }
        return order;
    }

    public void start(IGregTechTileEntity tile, OTEMicrocosmCellBus bus, OTEMicrocosmInputHatch a,
        OTEMicrocosmInputHatch b) {
        if (pending != null || !enabled
            || (phase != Phase.IDLE && phase != Phase.COLLECT)
            || release
            || !bound(bus)
            || a == b) return;
        try {
            var manifest = bus.inspect();
            if (!manifest.valid() || !signature.equals(manifest.signature())) {
                waitReason = "changed";
                return;
            }
            var plan = batchPlan(manifest);
            if (phase == Phase.IDLE) {
                account = tile.getOwnerUuid();
                cost = plan.cost;
                refund = plan.refund;
                if (account == null || getUserEU(account).compareTo(cost) < 0) {
                    waitReason = "power";
                    return;
                }
                plan.validateOutputs();
                batch++;
                snapshot = new NBTTagCompound();
                snapshot.setString(
                    "planet",
                    net.minecraft.item.Item.itemRegistry.getNameForObject(
                        plan.recipe.getRecipeTriggerItem()
                            .getItem()));
                snapshot.setBoolean("cabinetBonus", true);
                snapshot.setInteger("acceleration", plan.acceleration);
                snapshot.setInteger("compression", plan.compression);
                snapshot.setInteger("stability", plan.stability);
                snapshot.setInteger("arrays", plan.arrays);
                snapshot.setInteger("circuit", plan.circuit);
                snapshot.setLong("hydrogen", plan.hydrogen);
                snapshot.setLong("helium", plan.helium);
                snapshot.setLong("stellar", plan.stellar);
                snapshot.setLong("tier", plan.recipe.getRocketTier());
                snapshot.setLong("required", plan.recipe.getSpacetimeCasingTierRequired());
                snapshot.setDouble("yield", plan.outputYield);
                phase = Phase.COLLECT;
            }
            if (!account.equals(tile.getOwnerUuid()) || !cost.equals(plan.cost)
                || !refund.equals(plan.refund)
                || plan.stellar != snapshot.getLong("stellar")
                || plan.hydrogen != snapshot.getLong("hydrogen")
                || plan.helium != snapshot.getLong("helium")) {
                waitReason = "changed";
                return;
            }
            waitReason = "supply";
            boolean ready = collect(tile, a, b, plan.input(0), plan.stellar > 0 ? plan.stellar : plan.hydrogen);
            if (plan.stellar == 0) ready &= collect(tile, b, a, plan.input(1), plan.helium);
            if (!ready) return;
            // Prepare the outcome before debit so recovery never rolls an already paid batch again.
            if (!items.isEmpty() || !fluids.isEmpty() || failure != 0)
                throw new IllegalStateException("Unpaid inventory");
            parallels = plan.parallels;
            duration = plan.ticks;
            progress = recorded = 0;
            if (!signature.equals(history)) {
                history = signature;
                pity = Double.MIN_VALUE;
                lastChance = 0;
            }
            if (pity == Double.MIN_VALUE) pity = plan.baseChance;
            chance = MicrocosmPlan
                .clamp(parallels == 1 && lastChance == plan.baseChance && pity >= 1 ? 1 : plan.baseChance);
            successes = ParallelHelper.calculateIntegralChancedOutputMultiplier((int) (10000 * chance), parallels);
            plan.outputs(successes, items, fluids);
            failure = plan.failure(successes, chance);
            begin(tile, Operation.DEBIT, null, null, 1, 0);
            if (!addEUToGlobalEnergyMap(account, cost.negate())) {
                discardUnpaid();
                complete(Phase.COLLECT);
                waitReason = "power";
                return;
            }
            held.clear();
            complete(Phase.RUN);
        } catch (RuntimeException ex) {
            freeze(tile, ex);
        }
    }

    // A real extraction is the only inventory reservation. Shared grids never contribute simulated stock.
    private boolean collect(IGregTechTileEntity tile, OTEMicrocosmInputHatch first, OTEMicrocosmInputHatch second,
        FluidStack fluid, long required) {
        FluidId id = FluidId.create(fluid);
        if (held.getOrDefault(id, 0L) == required) return true;
        reserve(
            held,
            id,
            required,
            limit -> pull(tile, first, fluid, id, limit),
            limit -> pull(tile, second, fluid, id, limit));
        complete(Phase.COLLECT);
        return held.getOrDefault(id, 0L) == required;
    }

    private int pull(IGregTechTileEntity tile, OTEMicrocosmInputHatch hatch, FluidStack fluid, FluidId id, int limit) {
        begin(tile, Operation.DRAIN, id, null, limit, held.getOrDefault(id, 0L));
        var port = hatch.getBaseMetaTileEntity();
        pending.port = port.getXCoord() + "," + port.getYCoord() + "," + port.getZCoord();
        return hatch.pull(fluid, limit);
    }

    static void reserve(Map<FluidId, Long> buffer, FluidId id, long required, java.util.function.IntUnaryOperator first,
        java.util.function.IntUnaryOperator second) {
        long missing = required - buffer.getOrDefault(id, 0L);
        if (missing < 0) throw new IllegalStateException("Excess input");
        if (missing == 0) return;
        int limit = (int) Math.min(Integer.MAX_VALUE, missing);
        int taken = first.applyAsInt(limit);
        LongFluidAmounts.add(buffer, id, taken);
        if (taken < limit) LongFluidAmounts.add(buffer, id, second.applyAsInt(limit - taken));
    }

    // ===================== Settlement =====================

    public void advance(IGregTechTileEntity tile, OTEMicrocosmCellBus bus, MTEHatchOutputBus itemBus,
        MTEHatchOutput fluidHatch, long tick) {
        if (phase == Phase.IDLE || pending != null || !bound(bus)) return;
        if (account == null || !account.equals(tile.getOwnerUuid())) {
            phase = Phase.FROZEN;
            tile.markDirty();
            return;
        }
        try {
            if (phase == Phase.RETURN) {
                if (tick % 20 != 0) return;
                var returning = held.entrySet()
                    .iterator();
                while (returning.hasNext()) {
                    var entry = returning.next();
                    begin(tile, Operation.RETURN, entry.getKey(), null, entry.getValue(), entry.getValue());
                    long left = send(fluidHatch, entry.getKey(), entry.getValue());
                    if (left == 0) returning.remove();
                    else entry.setValue(left);
                    complete(Phase.RETURN);
                }
                if (held.isEmpty()) finish(bus);
                tile.markDirty();
                return;
            }
            if (phase == Phase.RUN) {
                tile.markDirty();
                if (progress + 1 < duration) {
                    progress++;
                    return;
                }
                // A changed cell must never settle a batch. A removed recipe may still deliver saved products.
                var current = bus.inspect();
                if (!signature.equals(current.signature()) && !(current.debug() && !current.valid())) {
                    phase = Phase.FROZEN;
                    return;
                }
                progress = duration;
                begin(tile, Operation.CREDIT, null, null, 1, 0);
                if (!addEUToGlobalEnergyMap(account, refund)) return;
                credited();
            }
            if (phase != Phase.OUTPUT || tick % 5 != 0) return;
            tile.markDirty();
            ejectItems(tile, itemBus);
            if (failure > 0) {
                var id = FluidId.create(Materials.SpaceTime.getMolten(1));
                begin(tile, Operation.FAILURE, id, null, failure, failure);
                failure = send(fluidHatch, id, failure);
                complete(Phase.OUTPUT);
            }
            int budget = 8;
            var iterator = fluids.entrySet()
                .iterator();
            while (iterator.hasNext() && budget-- > 0) {
                var entry = iterator.next();
                begin(tile, Operation.FLUID, entry.getKey(), null, entry.getValue(), entry.getValue());
                long left = send(fluidHatch, entry.getKey(), entry.getValue());
                if (left < entry.getValue()) {
                    record(tile, entry.getKey());
                    if (left == 0) iterator.remove();
                    else entry.setValue(left);
                }
                complete(Phase.OUTPUT);
            }
            rotate(fluids, 8);
            rotate(items, 16);
            phase = Phase.OUTPUT;
            if (items.isEmpty() && fluids.isEmpty() && failure == 0) finish(bus);
        } catch (RuntimeException ex) {
            freeze(tile, ex);
        }
    }

    // A blocked prefix must not starve other products outside this tick's output budget.
    private static <K> void rotate(Map<K, Long> pending, int budget) {
        if (pending.size() <= budget) return;
        for (int i = 0; i < budget; i++) {
            K key = pending.keySet()
                .iterator()
                .next();
            pending.put(key, pending.remove(key));
        }
    }

    private static long send(MTEHatchOutput hatch, FluidId id, long amount) {
        if (hatch instanceof MTEHatchOutputME me && me.getProvider()
            .canVoidOverflow()) return amount;
        return LongFluidEjection
            .transfer(Collections.singletonMap(id, amount), Collections.singletonList(hatch), false, true)
            .getOrDefault(id, 0L);
    }

    private void ejectItems(IGregTechTileEntity tile, MTEHatchOutputBus bus) {
        int budget = 16;
        var iterator = items.entrySet()
            .iterator();
        while (iterator.hasNext() && budget-- > 0) {
            var entry = iterator.next();
            long limit = Integer.MAX_VALUE;
            if (bus instanceof MTEHatchOutputBusME me) {
                var provider = me.getProvider();
                if (provider.canVoidOverflow()) return;
                if (provider.getCheckMode()) limit = Math.min(limit, provider.getPhysicalSpace());
                if (limit <= 0) return;
            }
            int offered = (int) Math.min(limit, entry.getValue());
            ItemStack stack = entry.getKey()
                .getItemStack(offered);
            begin(tile, Operation.ITEM, null, entry.getKey(), offered, entry.getValue());
            bus.storePartial(stack, false);
            if (stack.stackSize < 0 || stack.stackSize > offered)
                throw new IllegalStateException("Invalid output remainder");
            long left = entry.getValue() - (offered - stack.stackSize);
            if (left == 0) iterator.remove();
            else entry.setValue(left);
            complete(Phase.OUTPUT);
        }
    }

    private void freeze(IGregTechTileEntity tile, RuntimeException ex) {
        OTHTechnology.LOG.error("Microcosm batch {} failed in {}", batch, phase, ex);
        if (phase == Phase.IDLE || phase == Phase.COLLECT
            || phase == Phase.RUN
            || phase == Phase.OUTPUT
            || phase == Phase.RETURN) phase = Phase.FROZEN;
        tile.markDirty();
    }

    private void record(IGregTechTileEntity tile, FluidId id) {
        int mask = BlackSunProgress.product(
            id.getFluidStack()
                .getFluid())
            & ~recorded;
        if (mask != 0) {
            BlackSunProgress.record(tile, mask);
            recorded |= mask;
        }
    }

    private void credited() {
        if (parallels == 1) {
            if (successes == 1) pity = Double.MIN_VALUE;
            else if (lastChance == chance) pity += (1 - chance) * chance;
            else pity = chance;
        }
        lastChance = chance;
        complete(Phase.OUTPUT);
    }

    private void discardUnpaid() {
        items.clear();
        fluids.clear();
        failure = successes = 0;
        parallels = duration = progress = 0;
    }

    // ===================== Interrupted external operations =====================

    private enum Operation {

        DRAIN(Phase.DRAIN),
        DEBIT(Phase.DEBIT),
        CREDIT(Phase.CREDIT),
        RETURN(Phase.WRITE),
        ITEM(Phase.WRITE),
        FLUID(Phase.WRITE),
        FAILURE(Phase.WRITE);

        final Phase phase;

        Operation(Phase phase) {
            this.phase = phase;
        }
    }

    // Only one external call may be outstanding. Keep its exact pre-call balance, including NBT identity.
    private static final class Pending {

        final Operation op;
        final FluidId fluid;
        final ItemId item;
        final long limit, before;
        String port = "";

        Pending(Operation op, FluidId fluid, ItemId item, long limit, long before) {
            this.op = op;
            this.fluid = fluid;
            this.item = item;
            this.limit = limit;
            this.before = before;
        }

        NBTTagCompound save(long batch) {
            var n = new NBTTagCompound();
            n.setLong("batch", batch);
            n.setString("op", op.name());
            n.setString("port", port);
            n.setLong("limit", limit);
            n.setLong("before", before);
            if (fluid != null) n.setTag("fluid", fluid.writeToNBT());
            if (item != null) n.setTag(
                "item",
                item.getItemStack()
                    .writeToNBT(new NBTTagCompound()));
            return n;
        }

        static Pending load(NBTTagCompound n) {
            // Missing numeric tags otherwise read as zero, a valid pre-call balance for a first pull.
            if (!n.hasKey("batch", 4) || !n.hasKey("before", 4) || !n.hasKey("limit", 4)) return null;
            var op = Operation.valueOf(n.getString("op"));
            boolean energy = op == Operation.DEBIT || op == Operation.CREDIT;
            if (n.hasKey("item") != (op == Operation.ITEM) || n.hasKey("fluid") != (!energy && op != Operation.ITEM))
                return null;
            FluidId fluid = n.hasKey("fluid") ? FluidId.create(n.getCompoundTag("fluid")) : null;
            ItemId item = n.hasKey("item") ? ItemId.create(ItemStack.loadItemStackFromNBT(n.getCompoundTag("item")))
                : null;
            var p = new Pending(op, fluid, item, n.getLong("limit"), n.getLong("before"));
            p.port = n.getString("port");
            return p;
        }
    }

    private Pending pending;
    private NBTTagCompound damaged;

    private void begin(IGregTechTileEntity tile, Operation op, FluidId fluid, ItemId item, long limit, long before) {
        pending = new Pending(op, fluid, item, limit, before);
        phase = op.phase;
        tile.markDirty();
    }

    private void complete(Phase next) {
        pending = null;
        phase = next;
    }

    private boolean consistent(Pending p) {
        if (p == null || phase != p.op.phase
            || account == null
            || !locked()
            || batch <= 0
            || p.limit <= 0
            || p.before < 0) return false;
        return switch (p.op) {
            case DEBIT, CREDIT -> p.limit == 1 && p.before == 0
                && duration > 0
                && parallels > 0
                && cost.signum() > 0
                && refund.signum() >= 0
                && (p.op == Operation.DEBIT ? progress == 0 && !held.isEmpty()
                    : progress == duration && held.isEmpty());
            case DRAIN -> p.fluid != null && p.limit <= Integer.MAX_VALUE
                && items.isEmpty()
                && fluids.isEmpty()
                && failure == 0
                && p.before <= Long.MAX_VALUE - p.limit
                && held.getOrDefault(p.fluid, 0L) == p.before;
            case RETURN -> p.fluid != null && items.isEmpty()
                && fluids.isEmpty()
                && failure == 0
                && held.getOrDefault(p.fluid, 0L) == p.before
                && p.limit == p.before;
            case FAILURE -> held.isEmpty() && FluidId.create(Materials.SpaceTime.getMolten(1))
                .equals(p.fluid) && failure == p.before && p.limit == failure;
            case FLUID -> held.isEmpty() && p.fluid != null
                && fluids.getOrDefault(p.fluid, 0L) == p.before
                && p.limit == p.before;
            case ITEM -> held.isEmpty() && p.item != null
                && p.limit <= Integer.MAX_VALUE
                && items.getOrDefault(p.item, 0L) == p.before
                && p.limit <= p.before;
        };
    }

    public String evidence() {
        if (!consistent(pending)) return "";
        String resource = switch (pending.op) {
            case CREDIT -> "+" + refund + " EU";
            case DEBIT -> "-" + cost + " EU";
            case ITEM -> pending.item.getItemStack()
                .getDisplayName() + " " + pending.item;
            default -> pending.fluid.getFluidStack()
                .getFluid()
                .getName() + " mB " + pending.port;
        };
        return format(
            "ote.mcc.review.info",
            batch,
            pending.op.name(),
            account,
            resource,
            pending.before,
            pending.limit);
    }

    private static <K> void deduct(Map<K, Long> queue, K key, long left) {
        if (left == 0) queue.remove(key);
        else queue.put(key, left);
    }

    private UUID reviewer;
    private long reviewUntil, reviewedAmount;
    private Pending reviewed;

    // 0 means no transfer. EU calls are all-or-nothing (0/1), stores and pulls may be partial.
    public String review(IGregTechTileEntity tile, UUID actor, long expected, String op, long amount, boolean confirm) {
        String result = decide(
            tile.getOwnerUuid(),
            actor,
            tile.getTimer(),
            expected,
            op,
            amount,
            confirm,
            id -> record(tile, id));
        if ("done".equals(result)) tile.markDirty();
        return result;
    }

    String decide(UUID owner, UUID actor, long tick, long expected, String op, long amount, boolean confirm,
        java.util.function.Consumer<FluidId> recordProduct) {
        Pending p = pending;
        // A changed or rejected submission consumes the preview too. Never reuse an earlier confirmation.
        boolean matchesPreview = reviewed == p && actor.equals(reviewer)
            && reviewedAmount == amount
            && tick <= reviewUntil;
        reviewed = null;
        if (!consistent(p) || batch != expected
            || !p.op.name()
                .equals(op)
            || amount < 0
            || amount > p.limit
            || !account.equals(owner)) return "denied";
        if (!confirm) {
            reviewer = actor;
            reviewed = p;
            reviewedAmount = amount;
            reviewUntil = tick + 200;
            return "confirm";
        }
        if (!matchesPreview) return "denied";
        // Stop after this batch. Never fabricate a cell or call a network from the command.
        release = true;
        switch (p.op) {
            case DRAIN -> {
                LongFluidAmounts.add(held, p.fluid, amount);
                complete(Phase.RETURN);
            }
            case DEBIT -> {
                if (amount == 1) {
                    held.clear();
                    complete(Phase.RUN);
                } else {
                    discardUnpaid();
                    complete(Phase.RETURN);
                }
            }
            case CREDIT -> {
                if (amount == 1) credited();
                else {
                    progress = duration - 1;
                    complete(Phase.RUN);
                }
            }
            case RETURN -> {
                deduct(held, p.fluid, p.before - amount);
                complete(Phase.RETURN);
            }
            case ITEM -> {
                deduct(items, p.item, p.before - amount);
                complete(Phase.OUTPUT);
            }
            case FLUID -> {
                if (amount > 0) recordProduct.accept(p.fluid);
                deduct(fluids, p.fluid, p.before - amount);
                complete(Phase.OUTPUT);
            }
            case FAILURE -> {
                failure -= amount;
                complete(Phase.OUTPUT);
            }
        }
        return "done";
    }

    // ===================== NBT =====================

    public NBTTagCompound save() {
        if (damaged != null) return (NBTTagCompound) damaged.copy();
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("binding", binding);
        tag.setString("signature", signature);
        tag.setString("history", history);
        tag.setString("phase", phase.name());
        tag.setBoolean("release", release);
        tag.setBoolean("enabled", enabled);
        if (level >= 0) tag.setInteger("ocLevel", level);
        if (level != FOLLOW_CELL) tag.setBoolean("overclock", level != 0);
        tag.setLong("batch", batch);
        tag.setLong("successes", successes);
        tag.setInteger("parallels", parallels);
        tag.setInteger("progress", progress);
        tag.setInteger("duration", duration);
        tag.setInteger("recorded", recorded);
        tag.setDouble("chance", chance);
        tag.setDouble("lastChance", lastChance);
        tag.setDouble("pity", pity);
        tag.setLong("failure", failure);
        tag.setString("cost", cost.toString());
        tag.setString("refund", refund.toString());
        if (account != null) tag.setString("owner", account.toString());
        tag.setTag("plan", snapshot);
        if (pending != null) tag.setTag("pending", pending.save(batch));
        if (!held.isEmpty()) tag.setTag("reserved", LongFluidAmounts.writeToNBT(held));
        tag.setTag("fluids", LongFluidAmounts.writeToNBT(fluids));
        NBTTagList list = new NBTTagList();
        items.forEach((id, amount) -> {
            NBTTagCompound entry = id.getItemStack()
                .writeToNBT(new NBTTagCompound());
            entry.setLong("quantity", amount);
            list.appendTag(entry);
        });
        tag.setTag("items", list);
        return tag;
    }

    // getTagList silently substitutes an empty list for the wrong tag or element type.
    private static boolean validQueue(NBTTagCompound tag, String name) {
        if (!tag.hasKey(name)) return true;
        return tag.getTag(name) instanceof NBTTagList list && (list.tagCount() == 0 || list.func_150303_d() == 10);
    }

    public void load(NBTTagCompound tag) {
        damaged = null;
        pending = reviewed = null;
        account = null;
        binding = tag.getString("binding");
        signature = tag.getString("signature");
        history = tag.getString("history");
        try {
            phase = Phase.valueOf(tag.getString("phase"));
            release = tag.getBoolean("release");
            // Version 2 locks implicitly enabled production and used the physical circuit.
            enabled = tag.hasKey("enabled") ? tag.getBoolean("enabled") : locked();
            if (tag.hasKey("ocLevel")) {
                level = tag.getInteger("ocLevel");
                if (level < 0 || level > 24) phase = Phase.FROZEN;
            } else if (locked() && !tag.hasKey("overclock")) level = FOLLOW_CELL;
            else level = tag.getBoolean("overclock") ? LEGACY_ON : 0;
            batch = tag.getLong("batch");
            successes = tag.getLong("successes");
            parallels = tag.getInteger("parallels");
            progress = tag.getInteger("progress");
            duration = tag.getInteger("duration");
            recorded = tag.getInteger("recorded");
            chance = tag.getDouble("chance");
            lastChance = tag.getDouble("lastChance");
            pity = tag.getDouble("pity");
            failure = tag.getLong("failure");
            cost = new BigInteger(tag.getString("cost"));
            refund = new BigInteger(tag.getString("refund"));
            if (tag.hasKey("owner")) account = UUID.fromString(tag.getString("owner"));
            snapshot = tag.getCompoundTag("plan");
            if (!validQueue(tag, "reserved") || !validQueue(tag, "fluids") || !validQueue(tag, "items"))
                phase = Phase.FROZEN;
            var reserved = tag.getTagList("reserved", 10);
            held = LongFluidAmounts.readFromNBT(reserved);
            if (held.size() != reserved.tagCount()) phase = Phase.FROZEN;
            for (int i = 0; i < 2; i++) {
                if (!tag.hasKey("held" + i)) continue;
                FluidStack legacy = FluidStack.loadFluidStackFromNBT(tag.getCompoundTag("held" + i));
                if (legacy == null) phase = Phase.FROZEN;
                else LongFluidAmounts.add(held, legacy);
            }
            if (phase == Phase.COLLECT) waitReason = "supply";
            var saved = tag.getTagList("fluids", 10);
            fluids = LongFluidAmounts.readFromNBT(saved);
            if (fluids.size() != saved.tagCount()) phase = Phase.FROZEN;
            items.clear();
            var list = tag.getTagList("items", 10);
            for (int i = 0; i < list.tagCount(); i++) {
                var entry = list.getCompoundTagAt(i);
                ItemStack stack = ItemStack.loadItemStackFromNBT(entry);
                if (stack == null || entry.getLong("quantity") <= 0) phase = Phase.FROZEN;
                else items.put(ItemId.create(stack), entry.getLong("quantity"));
            }
            if (items.size() != list.tagCount() || failure < 0
                || successes < 0
                || successes > parallels
                || (phase != Phase.IDLE && (!locked() || signature.isEmpty() || account == null))
                || (phase == Phase.RETURN && !release)
                || (phase == Phase.IDLE && !held.isEmpty())
                || ((phase == Phase.RUN || phase == Phase.OUTPUT) && !held.isEmpty())
                || ((phase == Phase.IDLE || phase == Phase.COLLECT || phase == Phase.RETURN)
                    && (!items.isEmpty() || !fluids.isEmpty() || failure > 0)))
                phase = Phase.FROZEN;
            if (tag.hasKey("pending")) {
                var n = tag.getCompoundTag("pending");
                pending = Pending.load(n);
                if (n.getLong("batch") != batch || !consistent(pending)) phase = Phase.FROZEN;
            } else if (phase == Phase.DRAIN || phase == Phase.DEBIT || phase == Phase.CREDIT || phase == Phase.WRITE)
                phase = Phase.FROZEN;
            if (phase == Phase.RUN && (duration <= 0 || progress < 0
                || progress >= duration
                || parallels <= 0
                || cost.signum() <= 0
                || refund.signum() < 0)) phase = Phase.FROZEN;
            if (phase == Phase.RUN && signature.startsWith("{debug:") && duration > 400) {
                duration = 400;
                progress = Math.min(progress, 399);
            }
        } catch (RuntimeException ex) {
            phase = Phase.FROZEN;
            OTHTechnology.LOG.error("Invalid Microcosm batch {}", batch, ex);
        }
        if (phase == Phase.FROZEN) {
            damaged = (NBTTagCompound) tag.copy();
            damaged.setString("phase", "FROZEN");
        }
    }
}
