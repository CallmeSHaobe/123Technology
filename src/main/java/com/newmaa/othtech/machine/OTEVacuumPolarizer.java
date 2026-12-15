package com.newmaa.othtech.machine;

import static com.newmaa.othtech.machine.machineclass.blacksun.BlackSunFluids.*;
import static com.newmaa.othtech.machine.machineclass.blacksun.BlackSunMath.*;

import java.math.BigInteger;
import java.util.List;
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
import com.newmaa.othtech.common.dimensions.RegisterDimensions;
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
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;

@IMetaTileEntity.SkipGenerateDescription
public final class OTEVacuumPolarizer extends OTHMultiMachineBase<OTEVacuumPolarizer> implements BlackSunBlueprintHost {

    // ===================== Tuning Constants =====================

    private static final Layout LAYOUT = Layout.POLARIZER;
    private static final int CYCLE_TICKS = 20;
    private static final BlackSunStructure<OTEVacuumPolarizer> STRUCTURE = new BlackSunStructure<>(
        OTEVacuumPolarizer.class,
        LAYOUT,
        "RegeneratorUMV");

    private final BlackSunFrame<OTEVacuumPolarizer> frame = new BlackSunFrame<>(this, STRUCTURE);
    private final BlackSunRuntime runtime = new BlackSunRuntime(frame, CYCLE_TICKS, PolarizerProcess::new);

    // ===================== Constructors =====================

    public OTEVacuumPolarizer(int id, String name, String regional) {
        super(id, name, regional);
    }

    private OTEVacuumPolarizer(String name) {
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

    private static final class PolarizerProcess extends BlackSunProcess {

        private PolarizerProcess(BlackSunRuntime runtime) {
            super(runtime);
            settings[2] = 9;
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
            int recipe = settings[1];
            int d = depth(halfV, tier());
            if (recipe == 11 ? !high || d < 6 : d < DEPTH[recipe]) return io.fail("tier");
            int n = Math.min(1 << (d - 1), 1 << settings[2]);
            long units = Math.max(0, halfV - reserve(settings[3]));
            boolean down = recipe == 11;
            int unitCost = down ? 2 : HALF_V[recipe];
            Fluid out = regenerated(recipe);
            if (!down && recipe > 0 && !BlackSunProgress.knows(base().getWorld(), io.owner(), recipe))
                return io.fail("sample");
            long room = io.room(out);
            int outputPerUnit = down ? 12 : 1;
            if (room < outputPerUnit) return io.fail("blocked");
            long litres = Math
                .min(units / unitCost, Math.min((down ? 1024 : 2048L * n / unitCost), room / outputPerUnit));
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
    }

    // ===================== Structure =====================

    @Override
    protected IAlignmentLimits getInitialAlignmentLimits() {
        return BlackSunFrame.alignmentLimits();
    }

    @Override
    public IStructureDefinition<OTEVacuumPolarizer> getStructureDefinition() {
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
        return BlackSunPresentation.tooltip(LAYOUT.index(), 65, 65, 41, 23, false, false);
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
        return new OTEVacuumPolarizer(mName);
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
