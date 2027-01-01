package com.newmaa.othtech.common.machine;

import static com.newmaa.othtech.common.machine.mint.MintMath.GT_GOLD;
import static com.newmaa.othtech.common.machine.mint.MintStructure.*;
import static com.newmaa.othtech.utils.OTHChatFormatting.*;
import static com.newmaa.othtech.utils.OTHLocalization.text;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.oredict.OreDictionary;

import org.jetbrains.annotations.NotNull;

import com.cleanroommc.modularui.utils.item.ItemStackHandler;
import com.gtnewhorizon.structurelib.alignment.IAlignmentLimits;
import com.gtnewhorizon.structurelib.alignment.enumerable.Flip;
import com.gtnewhorizon.structurelib.alignment.enumerable.Rotation;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.newmaa.othtech.common.machine.gui.OTECounterfeitMintGui;
import com.newmaa.othtech.common.machine.machineclass.OTHMultiMachineBase;
import com.newmaa.othtech.common.machine.mint.MintBatch;
import com.newmaa.othtech.common.machine.mint.MintItems;
import com.newmaa.othtech.common.machine.mint.MintMath;
import com.newmaa.othtech.common.machine.mint.MintRecipes;
import com.newmaa.othtech.common.machine.mint.MintStructure;
import com.newmaa.othtech.utils.OTHMachineTooltip;

import gregtech.api.enums.ItemList;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEHatchEnergy;
import gregtech.api.metatileentity.implementations.MTEHatchInputBus;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.render.TextureFactory;
import gregtech.api.structure.error.StructureError;
import gregtech.api.structure.error.StructureErrors;
import gregtech.api.util.ItemEjectionHelper;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.shutdown.ShutDownReason;
import gregtech.api.util.shutdown.ShutDownReasonRegistry;
import gregtech.common.gui.modularui.multiblock.base.MTEMultiBlockBaseGui;
import gregtech.common.tileentities.machines.IDualInputHatch;
import gregtech.common.tileentities.machines.IDualInputInventory;
import gregtech.common.tileentities.machines.MTEHatchCraftingInputME;

@IMetaTileEntity.SkipGenerateDescription
public class OTECounterfeitMint extends OTHMultiMachineBase<OTECounterfeitMint> {

    // ===================== Tuning Constants =====================

    private static final String MAIN = "main";
    private static final int[] VALUES = MintMath.denominations();
    private static final int[] GOLD = { 0 };
    private static final int[] ISSUE = { 100 };

    // ===================== Constructors =====================

    public OTECounterfeitMint(int id, String name, String regional) {
        super(id, name, regional);
    }

    public OTECounterfeitMint(String name) {
        super(name);
    }

    // ===================== NBT =====================

    private void saveMint(NBTTagCompound tag) {
        tag.setTag("MintDies", dies.serializeNBT());
        tag.setInteger("MintSelection", selected);
        tag.setInteger("MintMode", machineMode);
        if (!mintBusy()) {
            tag.removeTag("MintOrder");
            return;
        }
        NBTTagCompound order = new NBTTagCompound();
        order.setInteger("Circuit", circuit);
        order.setInteger("Value", value);
        order.setInteger("Runs", parallel);
        order.setInteger("Ticks", duration);
        order.setInteger("Done", mMaxProgresstime > 0 ? mProgresstime : suspendedProgress);
        order.setLong("EUt", cost);
        tag.setTag("MintOrder", order);
    }

    @Override
    public void saveNBTData(NBTTagCompound tag) {
        super.saveNBTData(tag);
        saveMint(tag);
    }

    @Override
    public void setItemNBT(NBTTagCompound tag) {
        super.setItemNBT(tag);
        saveMint(tag);
    }

    @Override
    public void loadNBTData(NBTTagCompound tag) {
        super.loadNBTData(tag);
        boolean running = mMaxProgresstime > 0;
        mOutputItems = null;
        mMaxProgresstime = mProgresstime = 0;
        outputAfterRecipe();
        selected = tag.getInteger("MintSelection");
        if (selected < 1 || selected > GT_GOLD) selected = 1;
        machineMode = tag.getInteger("MintMode") == 1 ? 1 : 0;
        NBTTagCompound data = (NBTTagCompound) tag.getCompoundTag("MintDies")
            .copy();
        data.setInteger("Size", GT_GOLD);
        dies.deserializeNBT(data);
        if (!tag.hasKey("MintOrder", 10)) return;
        NBTTagCompound order = tag.getCompoundTag("MintOrder");
        circuit = order.getInteger("Circuit");
        value = order.getInteger("Value");
        parallel = order.getInteger("Runs");
        duration = order.getInteger("Ticks");
        suspendedProgress = order.getInteger("Done");
        cost = order.getLong("EUt");
        // Reconstruct only a valid original batch. Neither the old bus contents nor arbitrary stored outputs travel.
        int id = activeDie();
        boolean issue = machineMode == 1;
        MintMath.Plan plan = MintMath.plan(id, issue, Long.MAX_VALUE, cost, parallel, parallel);
        if (plan == null || plan.ticks != duration
            || plan.eut != cost
            || plan.parallel != parallel
            || suspendedProgress < 0
            || suspendedProgress >= duration
            || new MintBatch(id, issue, value).yieldPerRun() < 1
            || !MintItems.installedDie(dies.getStackInSlot(id - 1), id)) {
            outputAfterRecipe();
            return;
        }
        if (running) resume();
        else status = 5;
    }

    // ===================== Machine Parameters =====================

    @Override
    protected boolean isEnablePerfectOverclock() {
        return true;
    }

    @Override
    public int getMaxParallelRecipes() {
        return MintMath.MAX_PARALLEL;
    }

    @Override
    protected float getSpeedBonus() {
        return 1F;
    }

    @Override
    public RecipeMap<?> getRecipeMap() {
        // NEI examples cannot express mixed currencies or the die library. Do not use them as an input filter.
        return null;
    }

    @Override
    public Collection<RecipeMap<?>> getAvailableRecipeMaps() {
        return Collections.singletonList(MintRecipes.MAP);
    }

    @Override
    public boolean supportsCraftingMEBuffer() {
        return true;
    }

    @Override
    public boolean supportsBatchMode() {
        return false;
    }

    @Override
    public boolean supportsInputSeparation() {
        return false;
    }

    @Override
    public boolean supportsSingleRecipeLocking() {
        return false;
    }

    @Override
    public boolean supportsVoidProtection() {
        // Coins are never voided. Both reservation and delivery always require space.
        return false;
    }

    @Override
    public int getPollutionPerSecond(ItemStack stack) {
        return 0;
    }

    // ===================== Die library and controls =====================

    // The GUI and automation both select a physical die. Circuits are scoped to one candidate input group.
    private final ItemStackHandler dies = new ItemStackHandler(GT_GOLD) {

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return !mintBusy() && MintItems.dieId(stack) == slot + 1;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return isItemValid(slot, stack) ? super.insertItem(slot, stack, simulate) : stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return mintBusy() ? null : super.extractItem(slot, amount, simulate);
        }

        @Override
        public void setStackInSlot(int slot, ItemStack stack) {
            if (!mintBusy() && (stack == null || (isItemValid(slot, stack) && stack.stackSize == 1))) {
                super.setStackInSlot(slot, stack);
            }
        }

        @Override
        protected void onContentsChanged(int slot) {
            scheduleRecipeCheckImmediate();
            markDirty();
        }
    };

    private int selected = 1;
    private int circuit, value, status, parallel;
    private int duration, suspendedProgress;
    private long cost;

    public ItemStackHandler getDieInventory() {
        return dies;
    }

    public boolean mintBusy() {
        return parallel > 0;
    }

    public int selectedDie() {
        return selected;
    }

    public int activeDie() {
        return circuit < 0 ? 0 : circuit == 0 ? selected : circuit;
    }

    public int circuitDie() {
        return circuit;
    }

    public int mintValue() {
        return value;
    }

    public int mintParallel() {
        return parallel;
    }

    public int mintStatus() {
        return status;
    }

    // The GT progress fields clear when a reserved batch stalls. Keep the console on that batch until it finishes.
    public int mintProgress() {
        return mMaxProgresstime > 0 ? mProgresstime : suspendedProgress;
    }

    public int mintDuration() {
        return duration;
    }

    public long mintEUt() {
        return cost;
    }

    public void selectDie(int id) {
        if (mintBusy() || id < 1 || id > GT_GOLD) return;
        selected = id;
        status = 0;
        scheduleRecipeCheckImmediate();
        markDirty();
    }

    @Override
    public void setMachineMode(int mode) {
        if (mintBusy() || mode < 0 || mode > 1) return;
        super.setMachineMode(mode);
        status = 0;
        markDirty();
    }

    @Override
    protected @NotNull MTEMultiBlockBaseGui<?> getGui() {
        return new OTECounterfeitMintGui(this);
    }

    // ===================== Inventory and planning =====================

    private int classify(ItemStack stack, int id, int face) {
        if (id == GT_GOLD) {
            for (int ore : OreDictionary.getOreIDs(stack)) {
                String name = OreDictionary.getOreName(ore);
                if ("plateCupronickel".equals(name)) return MintBatch.PLATE;
                if ("foilGold".equals(name)) return MintBatch.FOIL;
            }
        } else if (machineMode == 0) {
            if (MintItems.value(stack) == face && !MintItems.isFake(stack)) return MintBatch.COIN;
        } else {
            if (MintItems.isBlank(stack)) return MintBatch.BLANK;
            if (stack.getItem() == Items.feather) return MintBatch.FEATHER;
            if (stack.getItem() == Items.bread) return MintBatch.BREAD;
            for (int damage = 0; damage < 16; damage++) {
                if (MintMath.dye(id, damage) > 0 && MintRecipes.matchesDye(stack, damage))
                    return MintBatch.DYE + damage;
            }
        }
        return -1;
    }

    private static final class Inputs {

        final List<ItemStack> stacks = new ArrayList<>();
        int circuit;

        void add(ItemStack stack) {
            if (stack == null || stack.getItem() == null) return;
            // GT stores a ghost circuit with stack size zero.
            if (stack.getItem() == ItemList.Circuit_Integrated.getItem()) {
                circuit = MintBatch.circuit(circuit, stack.getItemDamage());
            } else if (stack.stackSize > 0) stacks.add(stack);
        }
    }

    // ===================== Processing Logic =====================

    private long voltage, power;

    @Override
    protected boolean shouldCheckRecipeThisTick(long tick) {
        // Normal energy hatches do not send inventory-change events when power comes back.
        return super.shouldCheckRecipeThisTick(tick) || (status == 5 && tick % 20 == 0);
    }

    private void readPower() {
        voltage = power = 0;
        for (MTEHatchEnergy hatch : mEnergyHatches) {
            if (!hatch.isValid()) continue;
            IGregTechTileEntity tile = hatch.getBaseMetaTileEntity();
            // One amp per standard hatch. Two lower-tier hatches cannot unlock a higher recipe tier.
            voltage = Math.max(voltage, tile.getInputVoltage());
            power += Math.min(tile.getStoredEU(), tile.getInputVoltage());
        }
    }

    @Override
    public @NotNull CheckRecipeResult checkProcessing() {
        readPower();
        if (mintBusy()) {
            if (mMaxProgresstime > 0) return CheckRecipeResultRegistry.SUCCESSFUL;
            if (!MintMath.canSupply(activeDie(), machineMode == 1, parallel, cost, voltage, power)) {
                status = 5;
                return CheckRecipeResultRegistry.insufficientPower(cost);
            }
            return resume() ? CheckRecipeResultRegistry.SUCCESSFUL : CheckRecipeResultRegistry.NO_RECIPE;
        }

        // Do not borrow ingredients or circuit numbers from a different ME pattern.
        int failure = 0;
        for (IDualInputHatch hatch : mDualInputHatches) {
            if (hatch.getBaseMetaTileEntity() == null || hatch.getBaseMetaTileEntity()
                .getMetaTileEntity() != hatch) continue;
            Iterator<? extends IDualInputInventory> inventories = hatch.inventories();
            while (inventories.hasNext()) {
                ItemStack[] pattern = inventories.next()
                    .getItemInputs();
                if (pattern == null || pattern.length == 0) continue;
                Inputs group = new Inputs();
                for (ItemStack stack : hatch.getSharedItems()) group.add(stack);
                for (ItemStack stack : pattern) group.add(stack);
                failure = tryStart(group);
                if (failure == 1) {
                    if (hatch instanceof MTEHatchCraftingInputME) ((MTEHatchCraftingInputME) hatch).updateSlots();
                    hatch.getBaseMetaTileEntity()
                        .markDirty();
                    return CheckRecipeResultRegistry.SUCCESSFUL;
                }
            }
        }
        Inputs buses = new Inputs();
        for (MTEHatchInputBus bus : mInputBusses) {
            if (bus.isValid()) {
                for (ItemStack stack : bus.getRealInventory()) buses.add(stack);
            }
        }
        if (failure == 0 || buses.circuit != 0 || !buses.stacks.isEmpty()) failure = tryStart(buses);
        status = failure;
        if (failure == 1) return CheckRecipeResultRegistry.SUCCESSFUL;
        if (failure == 6) return CheckRecipeResultRegistry.ITEM_OUTPUT_FULL;
        if (failure == 5 || failure == 7) {
            return CheckRecipeResultRegistry.insufficientPower(MintMath.baseEUt(activeDie(), machineMode == 1));
        }
        return CheckRecipeResultRegistry.NO_RECIPE;
    }

    private int tryStart(Inputs inputs) {
        circuit = inputs.circuit;
        value = 0;
        int id = activeDie();
        if (id == 0) return 3;
        ItemStack die = dies.getStackInSlot(id - 1);
        if (!MintItems.installedDie(die, id)) return 2;
        boolean issue = machineMode == 1;
        int max = MintMath.limit(id, issue, voltage);
        if (max == 0) return issue && id != GT_GOLD ? 7 : 5;
        if (power < MintMath.baseEUt(id, issue)) return 5;
        int failure = 4;
        for (int face : id == GT_GOLD ? GOLD : issue ? ISSUE : VALUES) {
            MintBatch batch = new MintBatch(id, issue, face);
            int[] kinds = new int[inputs.stacks.size()];
            for (int i = 0; i < kinds.length; i++) {
                ItemStack stack = inputs.stacks.get(i);
                kinds[i] = classify(stack, id, face);
                batch.add(kinds[i], stack.stackSize);
            }
            if (batch.limit() == 0) continue;
            ItemStack output = product(id, face, batch.yieldPerRun());
            if (output == null) continue;
            int capacity = new ItemEjectionHelper(getOutputBusses(), true, true)
                .ejectItems(Collections.singletonList(output), Math.min(max, batch.limit()));
            if (capacity == 0) {
                failure = 6;
                continue;
            }
            MintMath.Plan plan = MintMath.plan(id, issue, voltage, power, batch.limit(), capacity);
            if (plan == null) return 5;

            // Stage all debits before changing a slot. The server commits this reservation exactly once.
            batch.reserve(plan.parallel);
            for (int i = 0; i < kinds.length; i++) {
                kinds[i] = batch.take(kinds[i], inputs.stacks.get(i).stackSize);
            }
            if (!batch.settled()) return 4;
            for (int i = 0; i < kinds.length; i++) inputs.stacks.get(i).stackSize -= kinds[i];
            value = face;
            parallel = plan.parallel;
            duration = plan.ticks;
            cost = plan.eut;
            suspendedProgress = 0;
            resume();
            updateSlots();
            for (MTEHatchInputBus bus : mInputBusses) {
                if (bus.isValid()) bus.getBaseMetaTileEntity()
                    .markDirty();
            }
            markDirty();
            return 1;
        }
        return failure;
    }

    private static ItemStack product(int id, int face, int count) {
        return id == GT_GOLD ? MintItems.gold(count) : MintItems.coin(id, face, true, count);
    }

    private boolean resume() {
        int id = activeDie();
        int count = new MintBatch(id, machineMode == 1, value).yieldPerRun() * parallel;
        ItemStack output = product(id, value, 1);
        // A missing currency after a mod change must not erase the already paid order.
        if (output == null) {
            status = 4;
            return false;
        }
        int size = output.getMaxStackSize();
        mOutputItems = new ItemStack[(count + size - 1) / size];
        for (int i = 0; i < mOutputItems.length; i++) {
            mOutputItems[i] = product(id, value, Math.min(count, size));
            count -= size;
        }
        mEfficiency = mEfficiencyIncrease = 10000;
        mProgresstime = suspendedProgress;
        mMaxProgresstime = duration;
        lEUt = -cost;
        lastParallel = parallel;
        status = 1;
        return true;
    }

    @Override
    public boolean onRunningTick(ItemStack stack) {
        if (!mintBusy()) return false;
        if (mProgresstime + 1 < duration) return chargeTick(stack);
        // Take the last tick and commit a complete GT transaction together. A full bus stalls at no cost.
        ItemEjectionHelper delivery = new ItemEjectionHelper(getOutputBusses(), true);
        if (delivery.ejectItems(Arrays.asList(mOutputItems), 1) != 1) {
            status = 6;
            return false;
        }
        if (!chargeTick(stack)) return false;
        delivery.commit();
        mOutputItems = null;
        return true;
    }

    private boolean chargeTick(ItemStack stack) {
        // A running order restored from NBT skips checkProcessing. GT's normal drain only tests stored EU,
        // so check the current hatches before charging, including after a live replacement.
        readPower();
        if (!MintMath.canSupply(activeDie(), machineMode == 1, parallel, cost, voltage, power)) {
            stopMachine(ShutDownReasonRegistry.POWER_LOSS);
            return false;
        }
        return super.onRunningTick(stack);
    }

    @Override
    protected void outputAfterRecipe() {
        parallel = circuit = value = status = duration = suspendedProgress = 0;
        cost = lEUt = 0;
    }

    @Override
    public void stopMachine(ShutDownReason reason) {
        // Native GT resets its progress fields on shutdown. Retain just the paid order for the next enable.
        if (mintBusy() && mMaxProgresstime > 0) suspendedProgress = mProgresstime;
        super.stopMachine(reason);
        if (mintBusy()) status = 5;
    }

    // ===================== Structure =====================

    @Override
    public void checkMachine(IGregTechTileEntity base, ItemStack stack, List<StructureError> errors) {
        if (!checkPiece(MAIN, HORIZONTAL, VERTICAL, DEPTH, errors)) {
            if (errors.isEmpty()) errors.add(StructureErrors.of("ote.cm.mint.4"));
            return;
        }
        if ((mInputBusses.isEmpty() && mDualInputHatches.isEmpty()) || mOutputBusses.isEmpty()
            || mEnergyHatches.isEmpty()) {
            errors.add(StructureErrors.of("ote.cm.mint.5"));
            return;
        }
        repairMachine();
    }

    @Override
    protected IAlignmentLimits getInitialAlignmentLimits() {
        return (direction, rotation, flip) -> direction != ForgeDirection.UNKNOWN && direction.offsetY == 0
            && rotation == Rotation.NORMAL
            && flip == Flip.NONE;
    }

    @Override
    public void construct(ItemStack stack, boolean hintsOnly) {
        buildPiece(MAIN, stack, hintsOnly, HORIZONTAL, VERTICAL, DEPTH);
    }

    @Override
    public int survivalConstruct(ItemStack stack, int budget, ISurvivalBuildEnvironment env) {
        if (mMachine) return -1;
        int realBudget = budget >= 200 ? budget : Math.min(200, budget * 5);
        return survivalBuildPiece(MAIN, stack, HORIZONTAL, VERTICAL, DEPTH, realBudget, env, false, true);
    }

    @Override
    public IStructureDefinition<OTECounterfeitMint> getStructureDefinition() {
        return MintStructure.definition();
    }

    private static List<String> structureHints() {
        return OTHMachineTooltip.structureHints("ote.cm.mint.");
    }

    @Override
    public String[] getStructureDescription(ItemStack trigger) {
        List<String> lines = structureHints();
        lines.add(0, AQUA + text("otht.con") + ": " + text("ote.tn.mint"));
        return lines.toArray(new String[0]);
    }

    // ===================== Tooltip =====================

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        final MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        tt.addMachineType(text("ote.tm.mint.0"));
        OTHMachineTooltip.addInfoLines(tt, "ote.tm.mint.");
        tt.addSeparator()
            .addInfo(GREEN + "123Technology - " + GRAY + BOLD + "Counterfeit Mint")
            .beginStructureBlock(21, 16, 21, false)
            .addController(text("ote.tn.mint"));
        for (String hint : structureHints()) tt.addStructureInfo(hint);
        return tt.toolTipFinisher();
    }

    // ===================== Standard Overrides =====================

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity tile) {
        return new OTECounterfeitMint(mName);
    }

    // ===================== Textures =====================

    @Override
    public ITexture[] getTexture(IGregTechTileEntity base, ForgeDirection side, ForgeDirection facing, int color,
        boolean active, boolean redstone) {
        ITexture casing = TextureFactory.of(Textures.BlockIcons.MACHINE_CASING_SOLID_STEEL);
        if (side != facing) return new ITexture[] { casing };
        return new ITexture[] { casing, TextureFactory.builder()
            .addIcon(
                active ? Textures.BlockIcons.OVERLAY_FRONT_MULTI_COMPRESSOR_ACTIVE
                    : Textures.BlockIcons.OVERLAY_FRONT_MULTI_COMPRESSOR)
            .extFacing()
            .build(),
            TextureFactory.builder()
                .addIcon(
                    active ? Textures.BlockIcons.OVERLAY_FRONT_MULTI_COMPRESSOR_ACTIVE_GLOW
                        : Textures.BlockIcons.OVERLAY_FRONT_MULTI_COMPRESSOR_GLOW)
                .extFacing()
                .glow()
                .build() };
    }
}
