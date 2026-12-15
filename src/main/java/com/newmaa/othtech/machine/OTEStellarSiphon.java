package com.newmaa.othtech.machine;

import static com.newmaa.othtech.machine.machineclass.blacksun.BlackSunFluids.*;
import static com.newmaa.othtech.machine.machineclass.blacksun.BlackSunMath.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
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
import com.newmaa.othtech.machine.machineclass.OTHMultiMachineBase;
import com.newmaa.othtech.machine.machineclass.blacksun.BlackSunBlueprintHost;
import com.newmaa.othtech.machine.machineclass.blacksun.BlackSunFrame;
import com.newmaa.othtech.machine.machineclass.blacksun.BlackSunPresentation;
import com.newmaa.othtech.machine.machineclass.blacksun.BlackSunProcess;
import com.newmaa.othtech.machine.machineclass.blacksun.BlackSunProgress;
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
import gregtech.common.misc.spaceprojects.SpaceProjectManager;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;

@IMetaTileEntity.SkipGenerateDescription
public final class OTEStellarSiphon extends OTHMultiMachineBase<OTEStellarSiphon> implements BlackSunBlueprintHost {

    // ===================== Tuning Constants =====================

    private static final Layout LAYOUT = Layout.SIPHON;
    private static final int CYCLE_TICKS = 20;
    private static final BlackSunStructure<OTEStellarSiphon> STRUCTURE = new BlackSunStructure<>(
        OTEStellarSiphon.class,
        LAYOUT,
        "SiphonUMV",
        "SiphonUXV");

    private final BlackSunFrame<OTEStellarSiphon> frame = new BlackSunFrame<>(this, STRUCTURE);
    private final BlackSunRuntime runtime = new BlackSunRuntime(frame, CYCLE_TICKS, SiphonProcess::new);

    // ===================== Constructors =====================

    public OTEStellarSiphon(int id, String name, String regional) {
        super(id, name, regional);
    }

    private OTEStellarSiphon(String name) {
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

    private static final class SiphonProcess extends BlackSunProcess {

        private static final Map<World, Map<UUID, Lease>> LEASES = new WeakHashMap<>();

        private static final class Lease {

            final long until;
            final int x, y, z;

            Lease(IGregTechTileEntity base, long until) {
                x = base.getXCoord();
                y = base.getYCoord();
                z = base.getZCoord();
                this.until = until;
            }

            boolean here(IGregTechTileEntity base) {
                return base.getXCoord() == x && base.getYCoord() == y && base.getZCoord() == z;
            }
        }

        private SiphonProcess(BlackSunRuntime runtime) {
            super(runtime);
        }

        @Override
        protected boolean runCycle(boolean enabled) {
            if (!enabled) return false;
            IGregTechTileEntity tile = base();
            World world = tile.getWorld();
            UUID team = SpaceProjectManager.getLeader(io.owner());
            long now = world.getTotalWorldTime();
            var leases = LEASES.computeIfAbsent(world, w -> new LinkedHashMap<>());
            Lease lease = leases.get(team);
            if (lease != null && lease.until > now && !lease.here(tile)) return io.fail("occupied");
            int tier = tier();
            if (settings[4] == 1 && demand.isEmpty()) return io.fail("demand");
            var rates = sourceRates();
            rates.keySet()
                .removeIf(
                    f -> settings[4] == 1 ? !demand.containsKey(f.getName())
                        : !target.isEmpty() && !target.equals(f.getName()));
            if (rates.isEmpty()) return io.fail("source");
            rates.keySet()
                .removeIf(f -> io.room(f) <= 0);
            if (rates.isEmpty()) return io.fail("blocked");
            int limit = parallelLimit();
            int consumption = tier == 0 ? 10 : 40;
            int boostedLimit = settings[2] == 1 ? (int) Math.min(limit, io.available(polar()) / consumption) : 0;
            if (!allowed(siphon(tier, 1, false), CYCLE_TICKS)) return io.fail("power");
            // Drop the most constrained outlet only if the smallest whole cycle cannot fit.
            SiphonLoad load = requestedLoad(rates);
            while (!io.canFit(siphonProducts(rates, load, 1, false, null))) {
                Fluid worst = null;
                double ratio = Double.POSITIVE_INFINITY;
                for (var entry : rates.entrySet()) {
                    double r = (double) io.room(entry.getKey()) / entry.getValue();
                    if (r < ratio) {
                        worst = entry.getKey();
                        ratio = r;
                    }
                }
                rates.remove(worst);
                if (rates.isEmpty()) return io.fail("blocked");
                load = requestedLoad(rates);
            }
            int plain = siphonLimit(rates, load, tier, limit, false);
            int enhanced = siphonLimit(rates, load, tier, boostedLimit, true);
            boolean boost = load.preferBoost(tier, plain, enhanced);
            int n = boost ? enhanced : plain;
            if (n == 0) return io.fail("blocked");
            if (boost) io.need(polar(), (long) n * consumption);
            Map<String, Double> next = new LinkedHashMap<>();
            Map<Fluid, Long> products = siphonProducts(rates, load, n, boost, next);
            products.forEach(io::make);
            if (!io.commit(siphon(tier, n, boost), CYCLE_TICKS)) return false;
            if (products.getOrDefault(proto(), 0L) > 0) BlackSunProgress.record(tile, 1 << 1);
            long amount = 0;
            Fluid only = null;
            int kinds = 0;
            for (var product : products.entrySet()) {
                if (product.getValue() <= 0) continue;
                amount += product.getValue();
                only = product.getKey();
                kinds++;
            }
            describeBatch(amount, kinds, 0, kinds == 1 ? only : null, boost);
            products.forEach((f, litres) -> recordFlow(f, litres));
            shares.putAll(next);
            leases.put(team, new Lease(tile, now + CYCLE_TICKS));
            lastParallel = n;
            return true;
        }

        private int siphonLimit(Map<Fluid, Integer> rates, SiphonLoad load, int tier, int limit, boolean boosted) {
            int low = 0, high = load.parallel(limit, boosted);
            while (low < high) {
                int n = (low + high + 1) / 2;
                if (allowed(siphon(tier, n, boosted), CYCLE_TICKS)
                    && io.canFit(siphonProducts(rates, load, n, boosted, null))) low = n;
                else high = n - 1;
            }
            return low;
        }

        private SiphonLoad requestedLoad(Map<Fluid, Integer> rates) {
            if (settings[4] == 0) return new SiphonLoad(Long.MAX_VALUE);
            long sum = 0;
            for (var entry : rates.entrySet()) {
                String key = entry.getKey()
                    .getName();
                sum += SiphonLoad.demand(Math.min(io.room(entry.getKey()), demand.get(key)), entry.getValue());
            }
            return new SiphonLoad(sum);
        }

        private Map<Fluid, Long> siphonProducts(Map<Fluid, Integer> rates, SiphonLoad load, int n, boolean boost,
            Map<String, Double> next) {
            Map<Fluid, Long> result = new LinkedHashMap<>();
            double ratio = load.fraction(n, boost);
            for (var entry : rates.entrySet()) {
                String key = entry.getKey()
                    .getName();
                double amount = shares.getOrDefault(key, 0D)
                    + (settings[4] == 1 ? Math.min(io.room(entry.getKey()), demand.get(key)) * ratio
                        : SiphonLoad.shared(entry.getValue(), rates.size(), n, boost));
                result.put(entry.getKey(), (long) amount);
                if (next != null) next.put(key, amount - (long) amount);
            }
            return result;
        }
    }

    // ===================== Structure =====================

    @Override
    protected IAlignmentLimits getInitialAlignmentLimits() {
        return BlackSunFrame.alignmentLimits();
    }

    @Override
    public IStructureDefinition<OTEStellarSiphon> getStructureDefinition() {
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
        return BlackSunPresentation.tooltip(LAYOUT.index(), 21, 53, 41, 21, true, false);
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
        return new OTEStellarSiphon(mName);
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
