package com.newmaa.othtech.machine;

import static com.newmaa.othtech.machine.machineclass.blacksun.BlackSunFluids.*;
import static com.newmaa.othtech.machine.machineclass.blacksun.BlackSunMath.*;

import java.math.BigInteger;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ObjIntConsumer;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;

import com.gtnewhorizon.structurelib.alignment.IAlignmentLimits;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.newmaa.othtech.common.dimensions.solar.SolarCoreLoader;
import com.newmaa.othtech.machine.machineclass.OTHMultiMachineBase;
import com.newmaa.othtech.machine.machineclass.blacksun.BlackSunBlueprintHost;
import com.newmaa.othtech.machine.machineclass.blacksun.BlackSunFrame;
import com.newmaa.othtech.machine.machineclass.blacksun.BlackSunPresentation;
import com.newmaa.othtech.machine.machineclass.blacksun.BlackSunProcess;
import com.newmaa.othtech.machine.machineclass.blacksun.BlackSunRuntime;
import com.newmaa.othtech.machine.machineclass.blacksun.BlackSunStructure;
import com.newmaa.othtech.machine.machineclass.blacksun.BlackSunStructure.Layout;

import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.structure.error.StructureError;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.common.gui.modularui.multiblock.base.MTEMultiBlockBaseGui;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;

@IMetaTileEntity.SkipGenerateDescription
public final class OTEAntimatterBreeder extends OTHMultiMachineBase<OTEAntimatterBreeder>
    implements BlackSunBlueprintHost {

    // ===================== Tuning Constants =====================

    private static final Layout LAYOUT = Layout.BREEDER;
    private static final int CYCLE_TICKS = 20;
    private static final BlackSunStructure<OTEAntimatterBreeder> STRUCTURE = new BlackSunStructure<>(
        OTEAntimatterBreeder.class,
        LAYOUT,
        "Breeder");

    private final BlackSunFrame<OTEAntimatterBreeder> frame = new BlackSunFrame<>(this, STRUCTURE);
    private final BlackSunRuntime runtime = new BlackSunRuntime(frame, CYCLE_TICKS, BreederProcess::new);

    // ===================== Constructors =====================

    public OTEAntimatterBreeder(int id, String name, String regional) {
        super(id, name, regional);
    }

    private OTEAntimatterBreeder(String name) {
        super(name);
    }

    // ===================== NBT =====================

    @Override
    public void saveNBTData(NBTTagCompound tag) {
        super.saveNBTData(tag);
        frame.save(tag);
        runtime.saveProcess(tag);
    }

    @Override
    public void loadNBTData(NBTTagCompound tag) {
        super.loadNBTData(tag);
        frame.load(tag);
        runtime.loadProcess(tag);
    }

    @Override
    public void setItemNBT(NBTTagCompound tag) {
        super.setItemNBT(tag);
        runtime.saveItem(tag);
    }

    // ===================== Machine Parameters =====================

    @Override
    protected boolean isEnablePerfectOverclock() {
        return false;
    }

    @Override
    protected float getSpeedBonus() {
        return 1;
    }

    @Override
    protected float getEuModifier() {
        return 1;
    }

    @Override
    public int getMaxParallelRecipes() {
        return runtime == null ? 1 : runtime.maxParallel();
    }

    @Override
    public boolean supportsPowerPanel() {
        return false;
    }

    @Override
    public boolean supportsVoidProtection() {
        return false;
    }

    @Override
    public boolean supportsInputSeparation() {
        return false;
    }

    @Override
    public boolean supportsBatchMode() {
        return false;
    }

    @Override
    public boolean supportsSingleRecipeLocking() {
        return false;
    }

    // ===================== Processing Logic =====================

    @Override
    public CheckRecipeResult checkProcessing() {
        return CheckRecipeResultRegistry.NO_RECIPE;
    }

    // Black Sun pays for a whole interval in onPostTick instead of running GT's per-tick recipe loop.
    @Override
    protected void runMachine(IGregTechTileEntity base, long tick) {}

    @Override
    public void onPostTick(IGregTechTileEntity base, long tick) {
        super.onPostTick(base, tick);
        runtime.tick(base);
    }

    private static final class BreederProcess extends BlackSunProcess {

        private BreederProcess(BlackSunRuntime runtime) {
            super(runtime);
            settings[4] = 6;
            settings[5] = 6;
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
                    base().markDirty();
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

        // Reduce both legs together on a shared ME cache. Round via the same carry
        // calculation as normal batches, so small caches do not skew the blend.
        private Split fitMixed(Split plan, long free, int percent, long capacity) {
            if (plan.normal == 0 || plan.stable == 0 || fitsTogether(plan.normal, plan.stable)) return plan;
            if (!fitsTogether(1, 1)) return plan;
            long lo = 0, hi = free;
            Split best = null;
            while (lo < hi) {
                long mid = (lo + hi + 1) / 2;
                Split trial = new Split(
                    mid,
                    percent,
                    normalCarry,
                    stableCarry,
                    capacity,
                    plan.normal,
                    plan.stable,
                    false);
                if (trial.stable == 0 || trial.normal == 0 || fitsTogether(trial.normal, trial.stable)) {
                    lo = mid;
                    best = trial;
                } else hi = mid - 1;
            }
            return best == null ? plan : best;
        }

        private boolean breed() {
            if (reflux != 0 || io.hasPending()) return io.fail("blocked");
            int tier = tier();
            long cap = seedCapacity();
            long goal = number(5);
            int mode = settings[1];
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
            int log = settings[4];
            while (log >= 0 && !allowed(energy(excitation(tier, live, 1 << log), CYCLE_TICKS).add(thaw), CYCLE_TICKS)) {
                if (mode == 3) return io.fail("power");
                log--;
            }
            if (log < 0) return io.fail("power");
            int med = log == 0 ? 0 : settings[3];
            int percent = tier == 0 ? 0 : settings[2] * 10;
            long capacity = io.available(proto());
            long toKeep = Math.max(0, goal - stock);
            if (mode == 2 && toKeep == 0) return io.fail("target");
            long halfRoom = io.room(half()), fullRoom = tier == 0 ? 0 : io.room(full());
            long keep, normal, stable, fluidCost, returnHalf;
            double carry = 0, credit = 0;
            Split split;
            long primeAvailable = tier == 0 ? 0 : io.available(prime());
            for (;;) {
                double physical = production(tier, live, log, med, fatigue) * 16 + fraction;
                long total = Math.min(capacity, (long) physical);
                if (rateLimit > 0) total = Math.min(total, rateLimit * 16);
                keep = Math.min(toKeep, total);
                long free = total - keep;
                split = new Split(
                    free,
                    percent,
                    normalCarry,
                    stableCarry,
                    capacity - keep,
                    halfRoom,
                    Math.min(fullRoom, primeAvailable),
                    mode == 0);
                split = fitMixed(split, free, percent, capacity - keep);
                normal = split.normal;
                stable = split.stable;
                // A single-fluid tank needs two passes. Both are paid for only once.
                returnHalf = normal > 0 && stable > 0 && !fitsTogether(normal, stable) ? normal : 0;
                double cost = mediumCost((keep + normal) / 16D + stable, log, med);
                double old = med == mediumType ? mediumCredit : 0;
                fluidCost = Math.max(0, (long) Math.ceil(cost - old));
                credit = old + fluidCost - cost;
                if (med != 0 && io.available(medium(med)) < fluidCost + (med == 2 ? stable : 0)) {
                    med = 0;
                    continue;
                }
                carry = physical - Math.floor(physical);
                if (mode == 0 && log > 0 && physical > Math.max(1, keep + normal + 16 * stable) * 2.0) {
                    log--;
                    if (log == 0) med = 0;
                    continue;
                }
                break;
            }
            long actual = keep + normal + 16 * stable;
            if (actual == 0) {
                boolean partial = carry > fraction || split.normalCarry > normalCarry
                    || split.stableCarry > stableCarry;
                if (capacity == 0 || (percent == 100 && toKeep == 0 && (primeAvailable == 0 || capacity < 16)))
                    return io.fail("fuel");
                if (!partial || (toKeep == 0 && !((percent < 100 && halfRoom > 0)
                    || (percent > 0 && fullRoom > 0 && primeAvailable > 0 && capacity >= 16))))
                    return io.fail("blocked");
            }
            io.need(proto(), actual);
            io.need(prime(), stable);
            io.need(medium(med), fluidCost);
            io.make(half(), normal - returnHalf);
            io.make(full(), stable);
            BigInteger bill = energy(excitation(tier, live, 1 << log), CYCLE_TICKS).add(thaw);
            if (!io.commit(bill, CYCLE_TICKS)) return false;
            describeBatch(normal, stable, keep, null, false);
            lastBatch().setInteger("medium", med);
            lastBatch().setLong("mediumCost", fluidCost);
            reflux = returnHalf;
            stock += keep;
            active = chambers.distribute(stock, cap, activeLimit == 0 ? cap : activeLimit, channels);
            idle = 0;
            frozen = false;
            fraction = carry;
            normalCarry = split.normalCarry;
            stableCarry = split.stableCarry;
            mediumCredit = credit;
            mediumType = med;
            fatigue = Math.max(0, fatigue + actual / 16D - 25000);
            lastParallel = 1 << log;
            return true;
        }
    }

    // ===================== Structure =====================

    @Override
    protected IAlignmentLimits getInitialAlignmentLimits() {
        return BlackSunFrame.alignmentLimits();
    }

    @Override
    public IStructureDefinition<OTEAntimatterBreeder> getStructureDefinition() {
        return STRUCTURE.definition();
    }

    @Override
    public void onPreTick(IGregTechTileEntity base, long tick) {
        super.onPreTick(base, tick);
        frame.onPreTick(base, tick);
    }

    @Override
    public void checkMachine(IGregTechTileEntity base, ItemStack stack, List<StructureError> errors) {
        frame.checkMachine(base, errors);
    }

    @Override
    public void construct(ItemStack trigger, boolean hintsOnly) {
        frame.construct(trigger, hintsOnly, this::buildPiece);
    }

    @Override
    public int survivalConstruct(ItemStack trigger, int elementBudget, ISurvivalBuildEnvironment env) {
        return frame.survivalConstruct(trigger, elementBudget, env, this::buildPiece, this::survivalBuildPiece);
    }

    @Override
    public int describeBlueprints(ObjIntConsumer<ItemStack> upgrade) {
        return frame.describeBlueprints(upgrade);
    }

    @Override
    public ItemStack getPreviewSlotItem() {
        return frame.getPreviewSlotItem();
    }

    // ===================== Tooltip =====================

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        return BlackSunPresentation.tooltip(LAYOUT.index(), 67, 67, 92, 75, false, false);
    }

    // ===================== GUI and Readout =====================

    @Override
    protected MTEMultiBlockBaseGui<?> getGui() {
        return runtime.createGui();
    }

    @Override
    public String[] getInfoData() {
        return runtime.appendInfo(super.getInfoData()[0]);
    }

    @Override
    public void getWailaNBTData(EntityPlayerMP player, TileEntity tile, NBTTagCompound tag, World world, int x, int y,
        int z) {
        super.getWailaNBTData(player, tile, tag, world, x, y, z);
        runtime.writeWailaData(tag);
    }

    @Override
    public void getWailaBody(ItemStack stack, List<String> tip, IWailaDataAccessor accessor,
        IWailaConfigHandler config) {
        super.getWailaBody(stack, tip, accessor, config);
        BlackSunRuntime.appendWailaBody(tip, accessor);
    }

    // ===================== Standard Overrides =====================

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity base) {
        return new OTEAntimatterBreeder(mName);
    }

    // ===================== Textures and Effects =====================

    @Override
    public ITexture[] getTexture(IGregTechTileEntity base, ForgeDirection side, ForgeDirection facing, int color,
        boolean active, boolean redstone) {
        return BlackSunPresentation.texture(LAYOUT.index(), side, facing, active);
    }

    @Override
    public void onFirstTick(IGregTechTileEntity base) {
        super.onFirstTick(base);
        // GT may retire the controller from the client tick list immediately after this callback.
        if (base.isClientSide()) runtime.registerClientEffects(base);
        base.setLightValue((byte) 15);
    }

    @Override
    public byte getUpdateData() {
        return runtime.getUpdateData();
    }

    @Override
    public void onValueUpdate(byte value) {
        runtime.onValueUpdate(value);
    }
}
