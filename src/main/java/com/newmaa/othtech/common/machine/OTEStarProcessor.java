package com.newmaa.othtech.common.machine;

import static com.newmaa.othtech.recipe.RecipesHyperologyStar.BUFFER;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.fluids.FluidStack;

import com.newmaa.othtech.common.machine.machineclass.hyperology.HyperologyLedger;
import com.newmaa.othtech.common.machine.machineclass.hyperology.ProbabilityInterference;
import com.newmaa.othtech.common.machine.machineclass.hyperology.StarBatch;
import com.newmaa.othtech.common.machine.machineclass.hyperology.StarPart;
import com.newmaa.othtech.common.machine.machineclass.voidnexus.PsionicOutputQueue;
import com.newmaa.othtech.common.world.RPData;
import com.newmaa.othtech.recipe.RecipesHyperologyStar;
import com.newmaa.othtech.recipe.RecipesHyperologyStar.Process;

import gregtech.api.recipe.RecipeMap;
import gregtech.api.util.VoidProtectionHelper;

public abstract class OTEStarProcessor<T extends OTEStarProcessor<T>> extends OTEStarSatellite<T> {

    private static final int AUTO = 1;
    private static final String[] OLD_TARGETS = { "C", "B", "S", "Al", "Fe", "Cu", "Ni", "Zn", "Sn", "Pb", "Sb", "Nb",
        "Be", "Ti", "W", "Ta", "In", "Ag", "Au", "Gd", "Pt", "Pd", "Rh", "Ru", "Os", "Ir", "Eu", "Re", "p+e→n",
        "n→p+e" };
    private final StarBatch batch = new StarBatch();
    private final PsionicOutputQueue products = new PsionicOutputQueue();
    private final List<FluidStack> liquids = new ArrayList<>();
    private int selection, limit = 1;
    private boolean legacyBuffer;
    private Process order;
    private int count;
    private long retryAt;

    // ===================== Constructors =====================
    protected OTEStarProcessor(int id, String name, String local, StarPart part, Class<T> type) {
        super(id, name, local, part, type);
    }

    protected OTEStarProcessor(OTEStarProcessor<T> prototype) {
        super(prototype);
    }

    // ===================== Machine Parameters =====================
    @Override
    public RecipeMap<?> getRecipeMap() {
        return RecipesHyperologyStar.map(part);
    }

    @Override
    public int getMaxParallelRecipes() {
        return Math.max(1, limit);
    }

    private int choices() {
        return switch (part) {
            case BUILD -> RecipesHyperologyStar.processes(part)
                .size();
            case OBSERVE, POLYMERIZE -> 2;
            default -> 1;
        };
    }

    private int maximum() {
        return switch (part) {
            case BUILD -> 65536;
            case SPLIT -> 256;
            case REACT -> 4096;
            default -> 1;
        };
    }

    @Override
    public int option(int i) {
        return i == 0 ? selection : i == 1 ? limit : 0;
    }

    @Override
    public void configure(int i, int value) {
        if (i == 0 && value >= 0 && value < choices()) selection = value;
        else if (i == 1 && value > 0 && value <= maximum()) limit = value;
        else if (i != 2) return;
        cancel();
        markDirty();
    }

    private void cancel() {
        order = null;
        if (!batch.active()) count = 0;
        if (hub != null && hub.ledger.target(part.channel()) != 0) {
            hub.ledger.request(part.channel(), 0);
            hub.markDirty();
        }
    }

    @Override
    public long metric(int i) {
        return switch (i) {
            case 0 -> hub == null ? 0 : hub.ledger.balance(part.channel());
            case 1 -> hub == null ? 0 : hub.ledger.target(part.channel());
            case 2 -> count;
            case 3 -> batch.elapsed;
            case 4 -> batch.ticks;
            case 5 -> hub == null ? 0 : hub.ledger.logBuffer();
            case 6 -> hub == null ? 0 : 1;
            default -> 0;
        };
    }

    // ===================== Processing Logic =====================
    private long rpCost(Process process, int batches) {
        return Math.multiplyExact(process.rp * ProbabilityInterference.EIGHTHS, batches);
    }

    private boolean canAfford(Process process, int batches) {
        return process.rp == 0 || RPData.balanceOf(getBaseMetaTileEntity())
            .compareTo(BigInteger.valueOf(rpCost(process, batches))) >= 0;
    }

    private boolean startOrder() {
        if (order.rp == 0) return transact(this::consume);
        var tile = getBaseMetaTileEntity();
        long cost = rpCost(order, count);
        return RPData.get(tile.getWorld())
            .payIfAccepted(RPData.team(tile), cost, () -> transact(this::consume));
    }

    void process(OTEHyperologyGodMachine core, long tick, long power) {
        // Before the split, the observation controller owned the internal batch.
        if (legacyBuffer && core.ledger.storeLog()) {
            legacyBuffer = false;
            core.markDirty();
            markDirty();
        }
        mMaxProgresstime = mProgresstime = 0;
        if (batch.active()) {
            if (!batch.advance(core.bs, core.bn)) return;
            mProgresstime = batch.elapsed;
            mMaxProgresstime = batch.ticks;
            mEfficiency = 10000;
            markDirty();
            if (batch.elapsed < batch.ticks || !finish(core.ledger)) return;
            mMaxProgresstime = mProgresstime = 0;
            core.markDirty();
        }
        int account = part.channel();
        if (order == null) {
            if (tick < retryAt) return;
            retryAt = tick + 20;
            if (!transact(this::choose)) {
                cancel();
                return;
            }
        }
        // A different machine can spend the balance during precharge. Release the EU immediately.
        if (!canAfford(order, count)) {
            cancel();
            retryAt = tick + 20;
            return;
        }
        var recipe = order.recipe;
        core.ledger.request(account, HyperologyLedger.cost(order.euPerTick, recipe.mDuration, count));
        if (!core.ledger.ready(account) || core.bs < order.bs || core.bn < order.bn) return;
        if (!startOrder()) {
            cancel();
            retryAt = tick + 20;
            return;
        }
        core.ledger.commit(account);
        core.ledger.transfer(Math.min(0, order.pairs), Math.min(0, order.neutrons), count);
        // consume() has just rechecked the same, indivisible batch on this server thread.
        if (automatic() && part == StarPart.OBSERVE) core.ledger.takeLog();
        batch.bs = order.bs;
        batch.bn = order.bn;
        batch.pairs = Math.multiplyExact(Math.max(0, order.pairs), count);
        batch.neutrons = Math.multiplyExact(Math.max(0, order.neutrons), count);
        batch.bufferOutput = automatic() && part == StarPart.POLYMERIZE;
        batch.ticks = HyperologyLedger.duration(recipe.mDuration, Math.multiplyExact(order.euPerTick, count), power);
        for (ItemStack item : recipe.mOutputs) {
            ItemStack stack = item.copy();
            stack.stackSize = Math.multiplyExact(stack.stackSize, count);
            products.add(new ItemStack[] { stack });
        }
        if (!batch.bufferOutput) for (FluidStack fluid : recipe.mFluidOutputs) {
            FluidStack stack = fluid.copy();
            stack.amount = Math.multiplyExact(stack.amount, count);
            liquids.add(stack);
        }
        order = null;
        retryAt = 0;
        mMaxProgresstime = batch.ticks;
        mEfficiency = 10000;
        core.markDirty();
        markDirty();
    }

    private boolean automatic() {
        return part.logModule() && selection == AUTO;
    }

    private boolean choose(ItemStack[] items, FluidStack[] fluids) {
        List<Process> processes = RecipesHyperologyStar.processes(part);
        for (int i = 0; i < processes.size(); i++) {
            Process p = processes.get(i);
            if (part == StarPart.BUILD && i != selection) continue;
            if (!canAfford(p, 1)) continue;
            int available = available(p, items, inputs(p, fluids));
            if (available == 0) continue;
            order = p;
            count = available;
            return true;
        }
        return false;
    }

    // Only the central tank may pay for observation in automatic mode, even with an external copy attached.
    private FluidStack[] inputs(Process p, FluidStack[] fluids) {
        if (!automatic() || part != StarPart.OBSERVE) return fluids;
        FluidStack internal = p.recipe.mFluidInputs[0].copy();
        internal.amount = hub.ledger.logBuffer();
        List<FluidStack> result = new ArrayList<>();
        result.add(internal);
        for (FluidStack stack : fluids) if (!internal.isFluidEqual(stack)) result.add(stack);
        return result.toArray(new FluidStack[0]);
    }

    private int available(Process p, ItemStack[] items, FluidStack[] fluids) {
        if (hub.bs < p.bs || hub.bn < p.bn) return 0;
        if (automatic() && part == StarPart.OBSERVE && hub.ledger.logBuffer() != BUFFER) return 0;
        var r = p.recipe;
        if (part == StarPart.BUILD && ((r.mOutputs.length > 0 && getOutputBusses().isEmpty())
            || (r.mFluidOutputs.length > 0 && getOutputHatches().isEmpty()))) return 0;
        int n = Math.min(limit, HyperologyLedger.parallel(p.tier, part == StarPart.SPLIT || part == StarPart.BUILD));
        n = hub.ledger.limit(p.pairs, p.neutrons, n);
        if (n == 0) return 0;
        n = (int) r.maxParallelCalculatedByInputs(n, fluids, items);
        if (n <= 0) return 0;
        if (automatic() && part == StarPart.POLYMERIZE) return hub.ledger.logBuffer() == 0 ? 1 : 0;
        for (var item : r.mOutputs) if (item.stackSize > 0) n = Math.min(n, Integer.MAX_VALUE / item.stackSize);
        for (var fluid : r.mFluidOutputs) if (fluid.amount > 0) n = Math.min(n, Integer.MAX_VALUE / fluid.amount);
        if (n == 0 || p.euPerTick <= 0 || r.mDuration <= 0) return 0;
        n = (int) Math.min(n, HyperologyLedger.ACCOUNT_LIMIT / p.euPerTick / r.mDuration);
        if (n == 0) return 0;
        return new VoidProtectionHelper().setMachine(this)
            .setItemOutputs(r.mOutputs)
            .setFluidOutputs(r.mFluidOutputs)
            .setMaxParallel(n)
            .build()
            .getMaxParallel();
    }

    private boolean consume(ItemStack[] items, FluidStack[] fluids) {
        FluidStack[] source = inputs(order, fluids);
        if (available(order, items, source) < count) return false;
        snapshot(items, source);
        order.recipe.consumeInput(count, source, items);
        return true;
    }

    private boolean finish(HyperologyLedger ledger) {
        products.flush(getOutputBusses());
        if (!products.isEmpty()) return false;
        for (var stack : liquids) if (stack.amount > 0) addOutputPartial(stack);
        liquids.removeIf(stack -> stack.amount <= 0);
        if (!liquids.isEmpty()) return false;
        // A pre-split observation controller may still be finishing a prepaid polymerization.
        // Keep that delivery local if a new tower filled the core first, so observation can drain it.
        boolean oldDelivery = part == StarPart.OBSERVE && batch.bufferOutput;
        if (oldDelivery) batch.bufferOutput = false;
        if (!batch.settle(ledger)) {
            if (oldDelivery) batch.bufferOutput = true;
            return false;
        }
        if (oldDelivery) legacyBuffer = true;
        count = 0;
        return true;
    }

    // ===================== NBT =====================
    @Override
    public void saveNBTData(NBTTagCompound tag) {
        super.saveNBTData(tag);
        // Keep the old mode numbers on disk (0 polymerize, 1 observe, 2 automatic).
        int mode = part == StarPart.OBSERVE ? 1 : selection;
        tag.setInteger("starMode", automatic() ? 2 : mode);
        if (part == StarPart.BUILD && selection >= 0 && selection < choices()) tag.setString(
            "starTarget",
            RecipesHyperologyStar.processes(part)
                .get(selection).key);
        tag.setInteger("starLimit", limit);
        tag.setInteger("starBuffer", legacyBuffer ? BUFFER : 0);
        tag.setInteger("starCount", count);
        tag.setInteger("starTicks", batch.ticks);
        tag.setInteger("starElapsed", batch.elapsed);
        tag.setInteger("starBs", batch.bs);
        tag.setInteger("starBn", batch.bn);
        tag.setBoolean("starBeamUnits", true);
        tag.setLong("starPairs", batch.pairs);
        tag.setLong("starN", batch.neutrons);
        tag.setBoolean("starInternal", batch.bufferOutput);
        products.writeToNBT(tag);
        NBTTagList list = new NBTTagList();
        for (var stack : liquids) list.appendTag(stack.writeToNBT(new NBTTagCompound()));
        tag.setTag("starLiquids", list);
    }

    @Override
    public void loadNBTData(NBTTagCompound tag) {
        super.loadNBTData(tag);
        int mode = tag.getInteger("starMode");
        selection = Math.max(0, Math.min(choices() - 1, mode));
        if (part == StarPart.BUILD) {
            String key = tag.hasKey("starTarget") ? tag.getString("starTarget")
                : mode >= 0 && mode < OLD_TARGETS.length ? OLD_TARGETS[mode] : "";
            List<Process> targets = RecipesHyperologyStar.processes(part);
            // A missing target must not silently produce a different element after a pack change.
            selection = -1;
            for (int i = 0; i < targets.size(); i++) if (targets.get(i).key.equals(key)) {
                selection = i;
                break;
            }
        }
        if (part.logModule()) selection = mode == 2 ? AUTO : 0;
        limit = Math.max(1, Math.min(maximum(), tag.getInteger("starLimit")));
        legacyBuffer = part == StarPart.OBSERVE && tag.getInteger("starBuffer") == BUFFER;
        batch.ticks = Math.max(0, tag.getInteger("starTicks"));
        batch.elapsed = Math.max(0, Math.min(batch.ticks, tag.getInteger("starElapsed")));
        batch.bs = tag.getInteger("starBs");
        batch.bn = tag.getInteger("starBn");
        boolean legacy = !tag.getBoolean("starBeamUnits");
        batch.pairs = HyperologyLedger.restoreParticles(tag.getLong("starPairs"), legacy);
        batch.neutrons = HyperologyLedger.restoreParticles(tag.getLong("starN"), legacy);
        batch.bufferOutput = tag.getBoolean("starInternal");
        count = batch.active() ? tag.getInteger("starCount") : 0;
        order = null;
        products.readFromNBT(tag);
        liquids.clear();
        NBTTagList list = tag.getTagList("starLiquids", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            var stack = FluidStack.loadFluidStackFromNBT(list.getCompoundTagAt(i));
            if (stack != null && stack.amount > 0) liquids.add(stack);
        }
    }
}
