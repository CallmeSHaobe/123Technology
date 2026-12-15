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
public final class OTELagrangeAnnihilator extends OTHMultiMachineBase<OTELagrangeAnnihilator>
    implements BlackSunBlueprintHost {

    // ===================== Tuning Constants =====================

    private static final Layout LAYOUT = Layout.ANNIHILATOR;
    private static final int CYCLE_TICKS = 100;
    private static final BlackSunStructure<OTELagrangeAnnihilator> STRUCTURE = new BlackSunStructure<>(
        OTELagrangeAnnihilator.class,
        LAYOUT,
        "AnnihilatorUMV",
        "AnnihilatorUXV",
        "AnnihilatorMAX");

    private final BlackSunFrame<OTELagrangeAnnihilator> frame = new BlackSunFrame<>(this, STRUCTURE);
    private final BlackSunRuntime runtime = new BlackSunRuntime(frame, CYCLE_TICKS, AnnihilatorProcess::new);

    // ===================== Constructors =====================

    public OTELagrangeAnnihilator(int id, String name, String regional) {
        super(id, name, regional);
    }

    private OTELagrangeAnnihilator(String name) {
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

    private static final class AnnihilatorProcess extends BlackSunProcess {

        private AnnihilatorProcess(BlackSunRuntime runtime) {
            super(runtime);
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
            boolean advanced = settings[1] == 1;
            int tier = tier();
            if (advanced && tier == 0) return io.fail("tier");
            Fluid fuel = advanced ? full() : half();
            long max = (long) (1250 * initialMass);
            long amount = Math.min(io.available(fuel), max / (advanced ? 16 : 1));
            int[] weights = new int[7];
            int sum = 0;
            for (int slot = 0; slot <= tier; slot++) {
                int id = settings[slot + 2] - 1;
                if (id < 0) continue;
                int weight = 1 + settings[slot + 5];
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
            double divert = settings[8] / 20D;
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
    }

    // ===================== Structure =====================

    @Override
    protected IAlignmentLimits getInitialAlignmentLimits() {
        return BlackSunFrame.alignmentLimits();
    }

    @Override
    public IStructureDefinition<OTELagrangeAnnihilator> getStructureDefinition() {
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
        return BlackSunPresentation.tooltip(LAYOUT.index(), 115, 115, 59, 97, false, true);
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
        return new OTELagrangeAnnihilator(mName);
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
