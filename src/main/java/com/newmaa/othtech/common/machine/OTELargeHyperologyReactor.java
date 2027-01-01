package com.newmaa.othtech.common.machine;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.transpose;
import static com.newmaa.othtech.common.blocks.hyperology.BlockCasingsHypero.*;
import static com.newmaa.othtech.common.blocks.hyperology.HyperologyCasings.hyperologyCasings;
import static com.newmaa.othtech.common.machine.machineclass.hyperology.HyperologyTooltip.casing;
import static com.newmaa.othtech.common.machine.machineclass.hyperology.HyperologyTooltip.signature;
import static com.newmaa.othtech.utils.OTHChatFormatting.*;
import static com.newmaa.othtech.utils.OTHLocalization.text;
import static gregtech.api.enums.HatchElement.*;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraftforge.common.util.ForgeDirection;

import com.google.common.io.ByteArrayDataInput;
import com.gtnewhorizon.structurelib.alignment.IAlignmentLimits;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.IStructureElement;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;
import com.newmaa.othtech.common.machine.gui.LargeHyperologyReactorGui;
import com.newmaa.othtech.common.machine.hatch.OTEAntimonyFieldReceiverHatch;
import com.newmaa.othtech.common.machine.machineclass.AntimonyField;
import com.newmaa.othtech.common.machine.machineclass.OTHMultiMachineBase;
import com.newmaa.othtech.common.machine.machineclass.OTHProcessingLogic;
import com.newmaa.othtech.common.machine.machineclass.OTHSingleMachineBase;
import com.newmaa.othtech.common.machine.machineclass.WirelessAntimonyField.Reading;
import com.newmaa.othtech.common.recipemap.Recipemaps;
import com.newmaa.othtech.utils.ShapeLoader;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.casing.Casings;
import gregtech.api.enums.HatchElement;
import gregtech.api.enums.Materials;
import gregtech.api.enums.SoundResource;
import gregtech.api.enums.Textures;
import gregtech.api.enums.VoidingMode;
import gregtech.api.enums.VoltageIndex;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.ProcessingLogic;
import gregtech.api.metatileentity.implementations.MTEHatchInputBus;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.recipe.check.SimpleCheckRecipeResult;
import gregtech.api.structure.error.StructureError;
import gregtech.api.structure.error.StructureErrors;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.shutdown.ShutDownReason;
import gregtech.common.blocks.ItemMachines;
import gregtech.common.gui.modularui.multiblock.base.MTEMultiBlockBaseGui;
import gregtech.common.render.IMTERenderer;
import gregtech.common.tileentities.machines.IDualInputHatch;
import gregtech.common.tileentities.machines.IRecipeProcessingAwareHatch;
import io.netty.buffer.ByteBuf;

@IMetaTileEntity.SkipGenerateDescription
public class OTELargeHyperologyReactor extends OTHMultiMachineBase<OTELargeHyperologyReactor> implements IMTERenderer {

    // ===================== Controller Overlays =====================

    private static final ITexture FRONT = OTHSingleMachineBase.othFrontOverlay("hyperology", false);
    private static final ITexture FRONT_ACTIVE = OTHSingleMachineBase.othFrontOverlay("hyperology", true);

    // ===================== Constructors =====================

    public OTELargeHyperologyReactor(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public OTELargeHyperologyReactor(String aName) {
        super(aName);
    }

    // ===================== Machine Parameters =====================

    // OTH uses a 4x power / 4x speed step for perfect overclocking.
    @Override
    protected boolean isEnablePerfectOverclock() {
        return true;
    }

    @Override
    public int getMaxParallelRecipes() {
        return 1;
    }

    @Override
    public boolean supportsVoidProtection() {
        return false;
    }

    // GT also checks this set when restoring a saved voiding mode.
    @Override
    public Set<VoidingMode> getAllowedVoidingModes() {
        return Collections.singleton(VoidingMode.VOID_ALL);
    }

    @Override
    public void setVoidingMode(VoidingMode mode) {
        super.setVoidingMode(VoidingMode.VOID_ALL);
    }

    @Override
    protected float getSpeedBonus() {
        return 1F;
    }

    @Override
    public RecipeMap<?> getRecipeMap() {
        return Recipemaps.LARGE_HYPEROLOGY_REACTOR;
    }

    // ===================== Wireless Field =====================

    private final List<OTEAntimonyFieldReceiverHatch> receivers = new ArrayList<>();

    private boolean addReceiver(IGregTechTileEntity tile, int texture) {
        if (!(tile.getMetaTileEntity() instanceof OTEAntimonyFieldReceiverHatch hatch)) return false;
        hatch.setStructureCasing(texture);
        hatch.updateCraftingIcon(getMachineCraftingIcon(), getBaseMetaTileEntity());
        return receivers.add(hatch);
    }

    private void clearReceivers() {
        for (var hatch : receivers) hatch.setStructureCasing(0);
        clearCraftingIcons(receivers);
        receivers.clear();
    }

    @Override
    protected void onStructureCheckFinished(IGregTechTileEntity tile) {
        super.onStructureCheckFinished(tile);
        if (!mMachine) clearReceivers();
    }

    private int wirelessBs;

    public int getWirelessBs() {
        return wirelessBs;
    }

    private int effectiveStrength() {
        return wirelessBs > 0 ? wirelessBs : strength;
    }

    public Reading getWirelessField() {
        if (!mMachine) return Reading.NONE;
        Reading strongest = Reading.NONE;
        for (var hatch : receivers) strongest = strongest.strongestWith(hatch.reading());
        return strongest;
    }

    @Override
    protected void runMachine(IGregTechTileEntity base, long tick) {
        // 在 GT 决定续跑还是开工之前切场。仅撤销本地余场和空载周期，保留在制配方。
        int received = getWirelessField().antimonyBs;
        if (received != wirelessBs) {
            wirelessBs = received;
            if (mMaxProgresstime == 0 || maintaining) scheduleRecipeCheckImmediate();
        }
        if (wirelessBs > 0) clearField();
        super.runMachine(base, tick);
    }

    // ===================== Dedicated Fuel Buses =====================

    private MTEHatchInputBus sulfurBus;
    private MTEHatchInputBus boronBus;

    @Override
    public void clearHatches() {
        super.clearHatches();
        clearReceivers();
        sulfurBus = null;
        boronBus = null;
    }

    // Keep both buses outside mInputBusses so separation mode and ME patterns cannot mix their contents.
    private static boolean isFuelBus(IMetaTileEntity mte) {
        return mte instanceof MTEHatchInputBus;
    }

    private static IStructureElement<OTELargeHyperologyReactor> fuelBus(boolean sulfur) {
        return buildHatchAdder(OTELargeHyperologyReactor.class).anyOf(InputBus)
            .hatchItemFilter(stackOwner -> stack -> isFuelBus(ItemMachines.getMetaTileEntity(stack)))
            .shouldSkip((machine, tile) -> isFuelBus(tile.getMetaTileEntity()))
            .adder((machine, tile, texture) -> machine.attachFuelBus(tile, texture, sulfur))
            .casingIndex(hyperologyCasings.getTextureIndex(PLUTONIUM_ANTIMONY))
            .hint(sulfur ? 2 : 3)
            .build();
    }

    private boolean attachFuelBus(IGregTechTileEntity tile, int texture, boolean sulfur) {
        if (!isFuelBus(tile.getMetaTileEntity())) return false;
        MTEHatchInputBus bus = (MTEHatchInputBus) tile.getMetaTileEntity();
        bus.updateTexture(texture);
        bus.updateCraftingIcon(getMachineCraftingIcon(), getBaseMetaTileEntity());
        // Field fuel is not an ingredient in the reactor's process recipes.
        bus.mRecipeMap = null;
        addIfSmartInput(bus);
        if (sulfur) sulfurBus = bus;
        else boronBus = bus;
        return true;
    }

    // ===================== Field Settings =====================

    private int strength = 25;
    private int sulfurLimit = 64;
    private int boronLimit = 64;
    private int fieldTicks;
    private int requiredStrength;
    private boolean maintaining;
    private int clientStrength;
    private int lastSentStrength;
    private boolean poweredThisTick;
    private int retryTicks;

    public int getStrength() {
        return strength;
    }

    public int getSulfurLimit() {
        return sulfurLimit;
    }

    public int getBoronLimit() {
        return boronLimit;
    }

    public int getFieldTicks() {
        return fieldTicks;
    }

    public int getRequiredStrength() {
        return requiredStrength;
    }

    public void setStrength(int value) {
        strength = AntimonyField.clampStrength(value);
        markDirty();
    }

    public void setSulfurLimit(int value) {
        sulfurLimit = Math.max(2, value);
        markDirty();
    }

    public void setBoronLimit(int value) {
        boronLimit = Math.max(2, value);
        markDirty();
    }

    public int energyTier() {
        int tier = 0;
        for (var hatch : getExoticAndNormalEnergyHatchList()) {
            if (hatch.isValid()) tier = Math.max(tier, hatch.mTier);
        }
        return tier;
    }

    @Override
    public void saveNBTData(NBTTagCompound tag) {
        super.saveNBTData(tag);
        tag.setInteger("sbStrength", strength);
        tag.setInteger("sbSulfur", sulfurLimit);
        tag.setInteger("sbBoron", boronLimit);
        tag.setInteger("sbTicks", fieldTicks);
        tag.setInteger("sbRequired", requiredStrength);
        tag.setBoolean("sbMaintaining", maintaining);
    }

    @Override
    public void loadNBTData(NBTTagCompound tag) {
        super.loadNBTData(tag);
        if (!tag.hasKey("sbStrength")) return;
        strength = AntimonyField.clampStrength(tag.getInteger("sbStrength"));
        sulfurLimit = Math.max(2, tag.getInteger("sbSulfur"));
        boronLimit = Math.max(2, tag.getInteger("sbBoron"));
        fieldTicks = Math.max(0, tag.getInteger("sbTicks"));
        requiredStrength = tag.getInteger("sbRequired");
        maintaining = tag.getBoolean("sbMaintaining");
    }

    // ===================== Ignition and Processing =====================

    @Override
    protected ProcessingLogic createProcessingLogic() {
        return new OTHProcessingLogic() {

            @Override
            protected CheckRecipeResult validateRecipe(GTRecipe recipe) {
                // GT calls this before consuming any reagents, including for locked recipes.
                if (effectiveStrength() < recipe.mSpecialValue) {
                    requiredStrength = recipe.mSpecialValue;
                    return SimpleCheckRecipeResult.ofFailure("lhr_field");
                }
                return super.validateRecipe(recipe);
            }

            @Override
            protected CheckRecipeResult onRecipeStart(GTRecipe recipe) {
                requiredStrength = recipe.mSpecialValue;
                return super.onRecipeStart(recipe);
            }
        }.setOverclock(isEnablePerfectOverclock() ? 4 : 2, 4)
            .setMaxParallelSupplier(this::getLimitedMaxParallel);
    }

    // Dedicated buses are outside mInputBusses, so bracket their virtual inventories here.
    private static final class FuelDraw {

        private final MTEHatchInputBus bus;
        private final List<ItemStack> stacks = new ArrayList<>();
        private int amount;

        FuelDraw(MTEHatchInputBus bus, ItemStack dust, int limit) {
            this.bus = bus;
            if (bus instanceof IRecipeProcessingAwareHatch aware) aware.startRecipeProcessing();
            if (bus instanceof IDualInputHatch dual) {
                for (ItemStack stack : dual.getAllItems()) {
                    collect(stack, dust, limit);
                    if (amount == limit) break;
                }
                return;
            }
            // Debug and ME expose dust at virtual slot 0 despite getCircuitSlot() returning 0.
            // Match only the requested dust, scanning backwards to prefer the ME manual slot.
            for (int slot = bus.getSizeInventory() - 1; slot >= 0 && amount < limit; slot--) {
                collect(bus.getStackInSlot(slot), dust, limit);
            }
        }

        private void collect(ItemStack stack, ItemStack dust, int limit) {
            if (stack == null || stack.stackSize <= 0 || !GTOreDictUnificator.isInputStackEqual(stack, dust)) return;
            stacks.add(stack);
            amount += Math.min(limit - amount, stack.stackSize);
        }

        CheckRecipeResult finish(OTELargeHyperologyReactor machine, boolean consume) {
            if (consume) {
                int remaining = amount;
                for (ItemStack stack : stacks) {
                    int take = Math.min(remaining, stack.stackSize);
                    stack.stackSize -= take;
                    remaining -= take;
                }
                bus.updateSlots();
                bus.markDirty();
            }
            if (bus instanceof IRecipeProcessingAwareHatch aware) return aware.endRecipeProcessing(machine);
            return CheckRecipeResultRegistry.SUCCESSFUL;
        }
    }

    @Override
    public CheckRecipeResult checkProcessing() {
        if (wirelessBs > 0) {
            requiredStrength = 0;
            lEUt = 0;
            return super.checkProcessing();
        }
        return fieldTicks > 0 ? startCycle() : ignite(false);
    }

    private CheckRecipeResult ignite(boolean resume) {
        if (sulfurBus == null || boronBus == null || !sulfurBus.isValid() || !boronBus.isValid()) {
            return CheckRecipeResultRegistry.NO_FUEL_FOUND;
        }
        FuelDraw sulfur = new FuelDraw(sulfurBus, Materials.Sulfur.getDust(1), sulfurLimit);
        FuelDraw boron = new FuelDraw(boronBus, Materials.Boron.getDust(1), boronLimit);
        int ticks = AntimonyField.durationTicks(energyTier(), sulfur.amount, boron.amount);
        CheckRecipeResult result = CheckRecipeResultRegistry.NO_FUEL_FOUND;
        if (ticks > 0) result = resume ? CheckRecipeResultRegistry.SUCCESSFUL : startCycle();
        CheckRecipeResult left = sulfur.finish(this, result.wasSuccessful());
        CheckRecipeResult right = boron.finish(this, result.wasSuccessful() && left.wasSuccessful());
        if (!left.wasSuccessful()) return left;
        if (!right.wasSuccessful()) return right;
        if (result.wasSuccessful()) {
            fieldTicks = ticks;
            markDirty();
        }
        return result;
    }

    private CheckRecipeResult startCycle() {
        maintaining = false;
        requiredStrength = 0;
        CheckRecipeResult recipe = super.checkProcessing();
        if (recipe.wasSuccessful()) return recipe;
        int power = AntimonyField.idleEUt(strength);
        if (power > getMaxInputEu() || !hasStoredPower(power)) {
            // A failed cycle precheck never reaches GT's POWER_LOSS shutdown.
            clearField();
            return CheckRecipeResultRegistry.insufficientPower(power);
        }
        maintaining = true;
        mOutputItems = null;
        mOutputFluids = null;
        mEfficiency = 10000;
        mEfficiencyIncrease = 10000;
        lEUt = -power;
        mProgresstime = 0;
        mMaxProgresstime = 20;
        return CheckRecipeResultRegistry.SUCCESSFUL;
    }

    private boolean hasStoredPower(long required) {
        for (var hatch : getExoticAndNormalEnergyHatchList()) {
            if (!hatch.isValid()) continue;
            required -= hatch.getBaseMetaTileEntity()
                .getStoredEU();
            if (required <= 0) return true;
        }
        return false;
    }

    // A maintenance cycle has no pending output. Drop it when there is no field to maintain,
    // so the next check can start a real recipe immediately after restocking.
    private void endMaintenance() {
        maintaining = false;
        lEUt = 0;
        mProgresstime = 0;
        mMaxProgresstime = 0;
        markDirty();
    }

    @Override
    public boolean onRunningTick(ItemStack stack) {
        if (!getBaseMetaTileEntity().isAllowedToWork()) return false;
        // A mid-batch reduction must not bypass the threshold or re-consume the recipe inputs.
        if (!maintaining && effectiveStrength() < requiredStrength) {
            clearField();
            checkRecipeResult = SimpleCheckRecipeResult.ofFailure("lhr_field");
            return false;
        }
        if (wirelessBs > 0) {
            // 无线场只免去点火和维持，实际配方仍按 GT 的超频功率扣电。
            if (!super.onRunningTick(stack)) return false;
            checkRecipeResult = CheckRecipeResultRegistry.SUCCESSFUL;
            return true;
        }
        if (maintaining) {
            int power = AntimonyField.idleEUt(strength);
            if (power > getMaxInputEu()) {
                clearField();
                setResultIfFailure(CheckRecipeResultRegistry.insufficientPower(power));
                return false;
            }
            lEUt = -power;
        }
        if (fieldTicks <= 0) {
            // Renew an in-flight batch without looking up or consuming its ingredients again.
            if (retryTicks > 0) {
                retryTicks--;
                return false;
            }
            long required = getActualEnergyUsage();
            CheckRecipeResult renewal = hasStoredPower(required) ? ignite(true)
                : CheckRecipeResultRegistry.insufficientPower(required);
            checkRecipeResult = renewal;
            if (!renewal.wasSuccessful()) {
                if (maintaining) endMaintenance();
                else retryTicks = 19;
                return false;
            }
        }
        if (!super.onRunningTick(stack)) {
            clearField();
            return false;
        }
        poweredThisTick = true;
        fieldTicks--;
        return true;
    }

    // Disabling work bypasses stopMachine. Keep real recipe progress, but discard the field.
    private void clearField() {
        if (fieldTicks == 0 && !poweredThisTick && !maintaining && retryTicks == 0) return;
        retryTicks = 0;
        poweredThisTick = false;
        fieldTicks = 0;
        if (maintaining) endMaintenance();
        else markDirty();
    }

    @Override
    public void onDisableWorking() {
        super.onDisableWorking();
        if (getBaseMetaTileEntity().isServerSide()) clearField();
    }

    @Override
    public void stopMachine(ShutDownReason reason) {
        super.stopMachine(reason);
        wirelessBs = 0;
        requiredStrength = 0;
        clearField();
    }

    // ===================== GUI and Field Rendering =====================

    @Override
    protected MTEMultiBlockBaseGui<?> getGui() {
        return new LargeHyperologyReactorGui(this);
    }

    private int visibleStrength() {
        return mMachine && mMaxProgresstime > 0 && (fieldTicks > 0 || poweredThisTick) ? strength : 0;
    }

    @Override
    public void onPostTick(IGregTechTileEntity base, long tick) {
        poweredThisTick = false;
        // Disabled machines loaded from older saves may still have a stored field.
        if (base.isServerSide() && !base.isAllowedToWork()) clearField();
        super.onPostTick(base, tick);
        if (!base.isServerSide()) return;
        if (!mMachine) wirelessBs = 0;
        if (mMaxProgresstime > 0 && fieldTicks <= 0
            && !poweredThisTick
            && (wirelessBs == 0 || wirelessBs < requiredStrength || !base.isAllowedToWork())) base.setActive(false);
        int visible = visibleStrength();
        if (visible != lastSentStrength || (visible > 0 && tick % 20 == 0)) {
            lastSentStrength = visible;
            sendRenderDataToClient(this);
        }
    }

    @Override
    public void encodeRenderData(ByteBuf data) {
        data.writeShort(visibleStrength());
    }

    @Override
    public void decodeRenderData(ByteArrayDataInput data) {
        clientStrength = data.readUnsignedShort();
    }

    @Override
    public AxisAlignedBB getRenderBoundingBox(int x, int y, int z) {
        ForgeDirection front = getBaseMetaTileEntity().getFrontFacing();
        int cx = x - 4 * front.offsetX;
        int cz = z - 4 * front.offsetZ;
        return AxisAlignedBB.getBoundingBox(cx - 4, y, cz - 4, cx + 5, y + 9, cz + 5);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void renderTESR(double x, double y, double z, float partialTicks) {
        if (clientStrength <= 0) return;
        var base = getBaseMetaTileEntity();
        var front = base.getFrontFacing();
        com.newmaa.othtech.client.AntimonyFieldRenderer.renderReactor(
            x + 0.5 - front.offsetX * 4,
            y + 4.5,
            z + 0.5 - front.offsetZ * 4,
            clientStrength,
            base.getWorld()
                .getTotalWorldTime(),
            partialTicks);
    }

    // ===================== Structure =====================

    @Override
    protected IAlignmentLimits getInitialAlignmentLimits() {
        // Preserve the player's left and right when viewed from the front.
        return (direction, rotation, flip) -> direction != ForgeDirection.UNKNOWN && direction.offsetY == 0
            && rotation.isNotRotated()
            && flip.isNotFlipped();
    }

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        if (!checkPiece(STRUCTURE_PIECE_MAIN, horizontalOffSet, verticalOffSet, depthOffSet, errors)) return;
        var energy = getExoticAndNormalEnergyHatchList();
        if (energy.isEmpty()) {
            errors.add(StructureErrors.missingHatch(Energy));
        } else if (energy.stream()
            .noneMatch(hatch -> hatch.mTier >= VoltageIndex.IV)) {
                errors.add(StructureErrors.energyHatchTierTooLow(VoltageIndex.IV));
            }
        for (HatchElement required : new HatchElement[] { InputBus, InputHatch }) {
            if (required.count(this) == 0) errors.add(StructureErrors.missingHatch(required));
        }
        if (errors.isEmpty()) repairMachine();
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        repairMachine();
        buildPiece(STRUCTURE_PIECE_MAIN, stackSize, hintsOnly, horizontalOffSet, verticalOffSet, depthOffSet);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        if (this.mMachine) return -1;
        int realBudget = elementBudget >= 200 ? elementBudget : Math.min(200, elementBudget * 5);

        return this.survivalBuildPiece(
            STRUCTURE_PIECE_MAIN,
            stackSize,
            horizontalOffSet,
            verticalOffSet,
            depthOffSet,
            realBudget,
            env,
            false,
            true);
    }

    private static final String STRUCTURE_PIECE_MAIN = "main";

    private static final int horizontalOffSet = 4;
    private static final int verticalOffSet = 8;
    private static final int depthOffSet = 0;

    private static IStructureDefinition<OTELargeHyperologyReactor> STRUCTURE_DEFINITION = null;

    @Override
    public String[] getStructureDescription(ItemStack stackSize) {
        String bus = text("oth.hint.input_bus") + ": ";
        return new String[] { AQUA + text("otht.con") + ":", WHITE + text("ote.cm.lhr.0"),
            WHITE + "2 - " + bus + text("ote.cm.lhr.1"), WHITE + "3 - " + bus + text("ote.cm.lhr.2"),
            GOLD + text("ote.cm.lhr.quip") };
    }

    @Override
    public IStructureDefinition<OTELargeHyperologyReactor> getStructureDefinition() {
        if (STRUCTURE_DEFINITION == null) {
            STRUCTURE_DEFINITION = StructureDefinition.<OTELargeHyperologyReactor>builder()
                .addShape(
                    STRUCTURE_PIECE_MAIN,
                    transpose(
                        ShapeLoader.loadCompressed(
                            "/assets/123technology/structures/ote/OTELargeHyperologyReactor_shapeMain.shape.gz")))
                .addElement('S', fuelBus(true))
                .addElement('R', fuelBus(false))
                .addElement('A', Casings.ReinforcedGlass.asElement())
                .addElement('B', ofBlock(hyperologyCasings, RODIN_IV))
                .addElement(
                    'C',
                    buildHatchAdder(OTELargeHyperologyReactor.class)
                        .atLeast(Energy.or(ExoticEnergy), InputBus, OutputBus, InputHatch, OutputHatch)
                        .casingIndex(hyperologyCasings.getTextureIndex(PLUTONIUM_ANTIMONY))
                        .hint(1)
                        .buildAndChain(
                            buildHatchAdder(OTELargeHyperologyReactor.class)
                                .hatchClass(OTEAntimonyFieldReceiverHatch.class)
                                .adder(OTELargeHyperologyReactor::addReceiver)
                                .description(() -> "ote.tn.wafr")
                                .casingIndex(hyperologyCasings.getTextureIndex(PLUTONIUM_ANTIMONY))
                                .hint(1)
                                .shouldReject(machine -> true)
                                .build(),
                            ofBlock(hyperologyCasings, PLUTONIUM_ANTIMONY)))
                .addElement('D', ofBlock(hyperologyCasings, PLUTONIUM_ANTIMONY_PIPE))
                .addElement('E', ofBlock(hyperologyCasings, EXCITATION))
                .addElement('F', ofBlock(hyperologyCasings, CONCENTRATOR))
                .addElement('G', ofBlock(hyperologyCasings, COLLIMATOR))
                .build();
        }
        return STRUCTURE_DEFINITION;
    }

    // ===================== Tooltip =====================

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        final MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        tt.addMachineType(text("ote.tm.lhr.0"))
            .addInfo(text("ote.tm.lhr.1"))
            .addInfo(text("ote.tm.lhr.3"))
            .addInfo(text("ote.tm.lhr.5"))
            .addSeparator()
            .addInfo(signature("LargeHyperologyReactor"))
            .addStructureInfo(AQUA + text("ote.tn.lhr"))
            .beginStructureBlock(9, 9, 9, false)
            .addController(RED + text("oth.hint.bottom_center"))
            .addCasing("88", Casings.ReinforcedGlass.getLocalizedName(), false)
            .addCasing("20", casing(RODIN_IV), false)
            .addCasing("120", casing(PLUTONIUM_ANTIMONY_PIPE), false)
            .addCasing("8", casing(EXCITATION), false)
            .addCasing("2", casing(CONCENTRATOR), false)
            .addCasing("8", casing(COLLIMATOR), false)
            .addCasing("0-51", casing(PLUTONIUM_ANTIMONY), false)
            .addEnergyHatch("1-52", text("ote.cm.lhr.power"), 1)
            .addInputBus("1", text("ote.cm.lhr.1"), 2)
            .addInputBus("1", text("ote.cm.lhr.2"), 3)
            .addInputBus("1-52", text("ote.cm.lhr.feed"), 1)
            .addInputHatch("1-52", casing(PLUTONIUM_ANTIMONY), 1)
            .addOutputBus("0-51", casing(PLUTONIUM_ANTIMONY), 1)
            .addOutputHatch("0-51", casing(PLUTONIUM_ANTIMONY), 1)
            .addOtherStructurePart(text("ote.tn.wafr"), text("ote.cm.lhr.3"), 1)
            .addStructureInfo(GRAY + text("oth.hint.dual_input"))
            .toolTipFinisher();
        return tt;
    }

    // ===================== Standard Overrides =====================

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new OTELargeHyperologyReactor(this.mName);
    }

    // ===================== Textures =====================

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection facing,
        int colorIndex, boolean aActive, boolean aRedstone) {
        ITexture casing = Textures.BlockIcons
            .getCasingTextureForId(hyperologyCasings.getTextureIndex(PLUTONIUM_ANTIMONY));
        return side == facing ? new ITexture[] { casing, aActive ? FRONT_ACTIVE : FRONT } : new ITexture[] { casing };
    }

    // ===================== Sounds =====================

    @SideOnly(Side.CLIENT)
    @Override
    protected SoundResource getActivitySoundLoop() {
        return SoundResource.GTCEU_LOOP_CHEMICAL;
    }

}
