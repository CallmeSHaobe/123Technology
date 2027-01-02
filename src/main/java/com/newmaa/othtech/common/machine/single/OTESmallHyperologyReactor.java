package com.newmaa.othtech.common.machine.single;

import static com.newmaa.othtech.common.machine.machineclass.hyperology.HyperologyTooltip.signature;
import static com.newmaa.othtech.utils.OTHChatFormatting.*;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;
import net.minecraftforge.fluids.IFluidTank;

import com.cleanroommc.modularui.factory.PosGuiData;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.newmaa.othtech.common.machine.gui.HyperologyReactorGui;
import com.newmaa.othtech.common.machine.machineclass.OTHSingleMachineBase;
import com.newmaa.othtech.common.recipemap.Recipemaps;
import com.newmaa.othtech.utils.OTHLocalization;

import gregtech.api.enums.GTValues;
import gregtech.api.enums.Materials;
import gregtech.api.enums.SoundResource;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.api.util.OverclockCalculator;

@IMetaTileEntity.SkipGenerateDescription
@IMetaTileEntity.SkipGenerateName
public final class OTESmallHyperologyReactor extends OTHSingleMachineBase {

    public static final OTHLocalization.Scope LANG = OTHLocalization.scope("ote.hyperology");
    public final HyperologyTier tier;

    public enum State {
        IDLE,
        SULFUR,
        BORON,
        CHARGING,
        FIELD,
        BLOCKED,
        RUNNING
    }

    private State state = State.IDLE;
    private boolean externalFuelInput = true;
    private int field;
    private int fieldTicks;
    private int fieldDuration;
    private long cost;
    private final FluidTank secondInput = new FluidTank(getCapacity());
    private final FluidTank secondOutput = new FluidTank(getCapacity());
    private FluidStack pendingSecondOutput;

    // ===================== Constructors =====================
    public OTESmallHyperologyReactor(HyperologyTier tier) {
        super(
            tier.id,
            "SmallHyperologyReactor" + tier.name(),
            LANG.format("name", tier.romanLevel()),
            tier.voltageTier,
            new String[0],
            Recipemaps.HYPEROLOGY_REACTOR,
            4,
            2,
            true,
            true,
            SoundResource.GTCEU_LOOP_CHEMICAL,
            SpecialEffects.NONE,
            othFrontOverlays("hyperology"));
        this.tier = tier;
    }

    private OTESmallHyperologyReactor(OTESmallHyperologyReactor prototype) {
        super(prototype);
        tier = prototype.tier;
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity tile) {
        return new OTESmallHyperologyReactor(this);
    }

    // ===================== Input routing =====================
    public boolean isExternalFuelInputEnabled() {
        return externalFuelInput;
    }

    public void setExternalFuelInputEnabled(boolean enabled) {
        if (externalFuelInput == enabled) return;
        externalFuelInput = enabled;
        markDirty();
        getBaseMetaTileEntity().markInventoryBeenModified();
    }

    public boolean accepts(int index, ItemStack stack) {
        if (stack == null) return false;
        if (GTUtility.areStacksEqual(stack, Materials.Sulfur.getDust(1))) return index == 0;
        if (GTUtility.areStacksEqual(stack, Materials.Boron.getDust(1))) return index == 1;
        return index >= 2 && index < 4 && getRecipeMap().containsInput(stack);
    }

    @Override
    public boolean isItemValidForSlot(int index, ItemStack stack) {
        if (isIOSlot(index)) return accepts(index - getInputSlot(), stack);
        return super.isItemValidForSlot(index, stack);
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        // Preserve GT cover restrictions. Move only the exposed fuel slots ahead of the other slots.
        int[] slots = super.getAccessibleSlotsFromSide(side);
        int next = 0;
        for (int i = 0; i < slots.length; i++) {
            int slot = slots[i];
            if (slot != getInputSlot() && slot != getInputSlot() + 1) continue;
            System.arraycopy(slots, next, slots, next + 1, i - next);
            slots[next++] = slot;
        }
        return slots;
    }

    @Override
    public boolean allowPutStack(IGregTechTileEntity tile, int index, ForgeDirection side, ItemStack stack) {
        // Check here even for cached automation adaptors. Manual slots remain available with the switch off.
        int input = index - getInputSlot();
        return (externalFuelInput || input >= 2) && accepts(input, stack)
            && super.allowPutStack(tile, index, side, stack);
    }

    // ===================== Fluid routing =====================
    public IFluidTank secondInput() {
        return secondInput;
    }

    public IFluidTank secondOutput() {
        return secondOutput;
    }

    @Override
    public FluidTankInfo[] getTankInfo(ForgeDirection side) {
        return new FluidTankInfo[] { getFluidTank().getInfo(), secondInput.getInfo(), getFluidOutputTank().getInfo(),
            secondOutput.getInfo() };
    }

    @Override
    public boolean isFluidInputAllowed(FluidStack fluid) {
        return fluid != null && fluid.getFluid() != null && getRecipeMap().containsInput(fluid);
    }

    @Override
    public int fill(FluidStack fluid, boolean doFill) {
        if (!canTankBeFilled() || !isFluidInputAllowed(fluid) || fluid.amount <= 0) return 0;
        // Keep the other tank available for a different reagent when one fluid is supplied continuously.
        IFluidTank tank = getFluidTank();
        if (fluid.isFluidEqual(secondInput.getFluid()) || (mFluid != null && !fluid.isFluidEqual(mFluid))) {
            tank = secondInput;
        }
        int filled = tank.fill(fluid, doFill);
        if (doFill && filled > 0) fluidChanged();
        return filled;
    }

    private void fluidChanged() {
        markDirty();
        getBaseMetaTileEntity().markInventoryBeenModified();
    }

    @Override
    public FluidStack getFluid() {
        return getDrainableStack() != null ? getDrainableStack() : secondOutput.getFluid();
    }

    @Override
    public int getFluidAmount() {
        return getFluid() == null ? 0 : getFluid().amount;
    }

    @Override
    public FluidStack drain(int amount, boolean doDrain) {
        return drain(ForgeDirection.UNKNOWN, getFluid(), amount, doDrain);
    }

    @Override
    public FluidStack drain(ForgeDirection side, FluidStack fluid, int amount, boolean doDrain) {
        if (fluid == null || amount <= 0 || !canTankBeEmptied()) return null;
        FluidStack drained;
        if (fluid.isFluidEqual(getDrainableStack())) drained = super.drain(amount, doDrain);
        else if (fluid.isFluidEqual(secondOutput.getFluid())) drained = secondOutput.drain(amount, doDrain);
        else return null;
        if (doDrain && drained != null) fluidChanged();
        return drained;
    }

    private boolean fitsSecond(FluidStack product) {
        return product == null || secondOutput.fill(product, false) == product.amount;
    }

    // Reserve a destination for each product before committing any EU or inputs. GT handles the first tank.
    private FluidStack[] planOutputs(GTRecipe recipe) {
        if (recipe.mFluidOutputs.length > 2 || !canOutput(recipe.mOutputs)) return null;
        if (recipe.mNeedsEmptyOutput && (!isOutputEmpty() || getFluid() != null)) return null;
        FluidStack first = recipe.getFluidOutput(0);
        FluidStack second = recipe.getFluidOutput(1);
        if (first != null && first.isFluidEqual(secondOutput.getFluid()) && fitsSecond(first) && canOutput(second)) {
            return new FluidStack[] { second, first };
        }
        if (canOutput(first) && fitsSecond(second)) return new FluidStack[] { first, second };
        if (canOutput(second) && fitsSecond(first)) return new FluidStack[] { second, first };
        return null;
    }

    @Override
    public void endProcess() {
        super.endProcess();
        if (pendingSecondOutput != null) {
            secondOutput.fill(pendingSecondOutput, true);
            pendingSecondOutput = null;
        }
    }

    private void exportSecondOutput(IGregTechTileEntity tile) {
        if (!doesAutoOutputFluids() || secondOutput.getFluid() == null || tile.getFrontFacing() == mMainFacing) return;
        IFluidHandler target = tile.getITankContainerAtSide(tile.getFrontFacing());
        if (target == null) return;
        int accepted = target.fill(tile.getBackFacing(), secondOutput.drain(1000, false), true);
        if (accepted > 0) {
            secondOutput.drain(accepted, true);
            fluidChanged();
        }
    }

    // ===================== Processing Logic =====================
    @Override
    public long maxEUStore() {
        return HyperologyTier.capacity(mTier);
    }

    @Override
    protected boolean hasEnoughEnergyToCheckRecipe() {
        // The exact OC cost is checked before consumption. Skip the default GT buffer threshold.
        return true;
    }

    public int fuelLimit() {
        return 1 << tier.level();
    }

    private boolean hasFuel() {
        for (int i = 0; i < 2; i++) {
            ItemStack stack = getInputAt(i);
            if (!accepts(i, stack) || stack.stackSize <= 0) {
                state = i == 0 ? State.SULFUR : State.BORON;
                return false;
            }
        }
        return true;
    }

    private void ignite() {
        int sulfur = Math.min(fuelLimit(), getInputAt(0).stackSize);
        int boron = Math.min(fuelLimit(), getInputAt(1).stackSize);
        decrStackSize(getInputSlot(), sulfur);
        decrStackSize(getInputSlot() + 1, boron);
        // 0.8 * 2 seconds per level and dust pair, exactly 32 ticks.
        fieldDuration = 32 * tier.level() * sulfur * boron;
        fieldTicks = fieldDuration;
        markDirty();
    }

    @Override
    public boolean canHaveInsufficientEnergy() {
        // A field interruption must not trigger GT's -100 tick power-loss reset.
        return false;
    }

    @Override
    public void stutterProcess() {
        getBaseMetaTileEntity().setActive(false);
    }

    @Override
    protected boolean drainEnergyForProcess(long eut) {
        // The EU was paid at startup. Only advance the job while the field is live.
        if (fieldTicks == 0) {
            if (!hasFuel()) return false;
            ignite();
            state = State.RUNNING;
            mStuttering = false;
        }
        fieldTicks--;
        return true;
    }

    @Override
    public void onPostTick(IGregTechTileEntity tile, long tick) {
        if (tile.isServerSide()) {
            // Count down between jobs before GT can start another reaction this tick.
            if (mMaxProgresstime == 0 && fieldTicks > 0) {
                fieldTicks--;
                markDirty();
            }
            if (state == State.CHARGING && tile.getStoredEU() >= cost && tile.isAllowedToWork()) {
                tile.markInventoryBeenModified();
            }
        }
        // GT may finish a job and schedule the next one in the same tick.
        FluidStack pending = pendingSecondOutput;
        super.onPostTick(tile, tick);
        if (tile.isServerSide() && (tick % 20 == 0 || (pending != null && pending != pendingSecondOutput))) {
            exportSecondOutput(tile);
        }
        if (tile.isServerSide() && mMaxProgresstime == 0 && state == State.RUNNING) resetPreview();
    }

    private void resetPreview() {
        cost = 0;
        state = State.IDLE;
    }

    private int waitFor(State next) {
        state = next;
        return FOUND_RECIPE_BUT_DID_NOT_MEET_REQUIREMENTS;
    }

    @Override
    public int checkRecipe(boolean skipOC) {
        if (mMaxProgresstime > 0) return FOUND_RECIPE_BUT_DID_NOT_MEET_REQUIREMENTS;
        resetPreview();
        ItemStack[] inputs = getAllInputs();
        if (fieldTicks == 0 && !hasFuel()) return FOUND_RECIPE_BUT_DID_NOT_MEET_REQUIREMENTS;
        // NEI lists minimum ignition inputs. GT consumes these copies and the real reagents.
        inputs[0] = Materials.Sulfur.getDust(1);
        inputs[1] = Materials.Boron.getDust(1);
        FluidStack[] fluids = { getFillableStack(), secondInput.getFluid() };
        // Query up to the highest supported tier to distinguish insufficient field from an unknown recipe.
        GTRecipe recipe = getRecipeMap().findRecipeQuery()
            .items(inputs)
            .fluids(fluids)
            .voltage(GTValues.V[HyperologyTier.ZPM.voltageTier])
            .find();
        if (recipe == null) return DID_NOT_FIND_RECIPE;
        if (recipe.mSpecialValue > tier.field || recipe.mEUt > GTValues.V[mTier]) return waitFor(State.FIELD);
        OverclockCalculator calculator = overclockDescriber.createCalculator(
            new OverclockCalculator().setRecipeEUt(recipe.mEUt)
                .setDuration(recipe.mDuration),
            recipe);
        calculator.calculate();
        long power = skipOC ? recipe.mEUt : calculator.getConsumption();
        int ticks = skipOC ? recipe.mDuration : calculator.getDuration();
        if (power <= 0 || power > GTValues.V[mTier] || ticks <= 0) return waitFor(State.FIELD);
        cost = power * ticks;
        FluidStack[] products = planOutputs(recipe);
        if (products == null) return waitFor(State.BLOCKED);
        if (!recipe.isRecipeInputEqual(false, fluids, inputs)) return DID_NOT_FIND_RECIPE;
        IGregTechTileEntity tile = getBaseMetaTileEntity();
        if (tile.getStoredEU() < cost || !tile.decreaseStoredEnergyUnits(cost, false)) return waitFor(State.CHARGING);
        if (!recipe.isRecipeInputEqual(true, fluids, inputs)) {
            tile.increaseStoredEnergyUnits(cost, false);
            resetPreview();
            return DID_NOT_FIND_RECIPE;
        }
        if (mFluid != null && mFluid.amount <= 0) setFillableStack(null);
        if (secondInput.getFluidAmount() <= 0) secondInput.setFluid(null);
        if (fieldTicks == 0) ignite();
        field = recipe.mSpecialValue;
        for (int i = 0; i < mOutputItems.length; i++) mOutputItems[i] = recipe.getOutput(i);
        mOutputFluid = products[0];
        pendingSecondOutput = products[1];
        mEUt = (int) power;
        mMaxProgresstime = ticks;
        state = State.RUNNING;
        markDirty();
        return FOUND_AND_SUCCESSFULLY_USED_RECIPE;
    }

    // ===================== NBT =====================
    @Override
    public void saveNBTData(NBTTagCompound tag) {
        super.saveNBTData(tag);
        tag.setTag("hyperologyInput2", secondInput.writeToNBT(new NBTTagCompound()));
        tag.setTag("hyperologyOutput2", secondOutput.writeToNBT(new NBTTagCompound()));
        if (pendingSecondOutput != null) {
            tag.setTag("hyperologyPending2", pendingSecondOutput.writeToNBT(new NBTTagCompound()));
        }
        tag.setBoolean("hyperologyExternalFuel", externalFuelInput);
        tag.setInteger("hyperologyField", field);
        tag.setInteger("hyperologyTicks", fieldTicks);
        tag.setInteger("hyperologyDuration", fieldDuration);
    }

    @Override
    public void loadNBTData(NBTTagCompound tag) {
        super.loadNBTData(tag);
        secondInput.readFromNBT(tag.getCompoundTag("hyperologyInput2"));
        secondOutput.readFromNBT(tag.getCompoundTag("hyperologyOutput2"));
        pendingSecondOutput = FluidStack.loadFluidStackFromNBT(tag.getCompoundTag("hyperologyPending2"));
        externalFuelInput = !tag.hasKey("hyperologyExternalFuel") || tag.getBoolean("hyperologyExternalFuel");
        resetPreview();
        field = tag.getInteger("hyperologyField");
        fieldDuration = Math.max(0, tag.getInteger("hyperologyDuration"));
        fieldTicks = Math.max(0, Math.min(fieldDuration, tag.getInteger("hyperologyTicks")));
        if (mMaxProgresstime > 0) {
            // Finish a legacy paid job using its original fuel.
            if (!tag.hasKey("hyperologyTicks")) {
                fieldDuration = mMaxProgresstime;
                fieldTicks = mMaxProgresstime - mProgresstime;
            }
            state = State.RUNNING;
            cost = (long) mMaxProgresstime * mEUt;
        }
    }

    // ===================== GUI and Tooltip =====================
    @Override
    public String getLocalName() {
        return LANG.format("name", tier.romanLevel());
    }

    public int field() {
        return fieldTicks > 0 ? field : 0;
    }

    public int fieldTicks() {
        return fieldTicks;
    }

    public int fieldDuration() {
        return fieldDuration;
    }

    public long cost() {
        return cost;
    }

    public State state() {
        return state;
    }

    @Override
    public ModularPanel buildUI(PosGuiData data, PanelSyncManager sync, UISettings settings) {
        return new HyperologyReactorGui(this, getUIProperties()).build(data, sync, settings);
    }

    @Override
    public String[] getDescription() {
        return new String[] { LANG.text("type"), GRAY + ITALIC + LANG.text("joke." + tier.level()),
            LANG.text("formula"), LANG.format("max", tier.field),
            signature("SmallHyperologyReactor" + tier.romanLevel()) };
    }
}
