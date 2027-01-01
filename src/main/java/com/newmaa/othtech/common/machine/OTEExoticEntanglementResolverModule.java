package com.newmaa.othtech.common.machine;

import static com.newmaa.othtech.utils.OTHChatFormatting.*;
import static gregtech.api.enums.GTValues.emptyFluidStackArray;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.jetbrains.annotations.NotNull;

import com.newmaa.othtech.Config;
import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.common.OTHItemList;
import com.newmaa.othtech.common.machine.gui.OTEEntanglementModuleGui;
import com.newmaa.othtech.common.machine.machineclass.EntanglementModuleInputs;
import com.newmaa.othtech.common.recipemap.EntanglementPointCostKey;
import com.newmaa.othtech.common.recipemap.Recipemaps;
import com.newmaa.othtech.common.world.EntanglementPointData;
import com.newmaa.othtech.utils.OTHLocalization;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.enums.Textures;
import gregtech.api.enums.TierEU;
import gregtech.api.enums.VoltageIndex;
import gregtech.api.interfaces.IIconContainer;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.recipe.check.SimpleCheckRecipeResult;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.api.util.ItemEjectionHelper;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.shutdown.ShutDownReason;
import gregtech.common.gui.modularui.multiblock.base.MTEMultiBlockBaseGui;
import gtnhintergalactic.tile.multi.elevator.TileEntitySpaceElevator;
import gtnhintergalactic.tile.multi.elevatormodules.TileEntityModuleBase;
import tectech.thing.metaTileEntity.multi.base.parameter.IParametrized;
import tectech.thing.metaTileEntity.multi.base.parameter.IntegerParameter;
import tectech.thing.metaTileEntity.multi.base.parameter.Parameter;
import tectech.thing.metaTileEntity.multi.base.render.TTRenderedExtendedFacingTexture;

@IMetaTileEntity.SkipGenerateDescription
public final class OTEExoticEntanglementResolverModule extends TileEntityModuleBase implements IParametrized {

    // ===================== Tuning Constants =====================

    private static final int MODULE_TIER = 2;
    private static final int MIN_MOTOR_TIER = 4;
    private static final int DEFAULT_PARALLELS = 8;
    private static final int POWER_INTERVAL = 20;
    private static final int TICKS_PER_SECOND = 20;
    private static final int DEFAULT_DURATION_TICKS = 5 * TICKS_PER_SECOND;
    private static final double RESOLVE_POWER_EXPONENT = 0.91;

    // ===================== Runtime State =====================

    private IntegerParameter parallelParameter;
    private IntegerParameter durationParameter;
    private TileEntitySpaceElevator elevator;
    private Runnable confirmedStart;
    private int pendingCount;
    private boolean settlementReady;
    private ItemStack pendingOutput;

    // ===================== Constructors =====================

    public OTEExoticEntanglementResolverModule(int id, String name, String regionalName) {
        super(id, name, regionalName, VoltageIndex.UEV, MODULE_TIER, MIN_MOTOR_TIER);
    }

    private OTEExoticEntanglementResolverModule(String name) {
        super(name, VoltageIndex.UEV, MODULE_TIER, MIN_MOTOR_TIER);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity base) {
        return new OTEExoticEntanglementResolverModule(mName);
    }

    // ===================== NBT =====================

    @Override
    public void saveNBTData(NBTTagCompound tag) {
        super.saveNBTData(tag);
        tag.setInteger("othEntanglementCount", pendingCount);
        tag.setBoolean("othEntanglementReady", settlementReady);
        if (pendingOutput != null) {
            tag.setTag(
                "othEntanglementOutput",
                GTUtility.copyAmountUnsafe(1, pendingOutput)
                    .writeToNBT(new NBTTagCompound()));
            tag.setInteger("othEntanglementOutputCount", pendingOutput.stackSize);
        }
    }

    @Override
    public void loadNBTData(NBTTagCompound tag) {
        super.loadNBTData(tag);
        NBTTagCompound settings = tag.getCompoundTag("parameters");
        if (!settings.hasKey("othDurationTicks") && settings.hasKey("othDurationSeconds")) {
            int oldSeconds = settings.getInteger("othDurationSeconds");
            if (oldSeconds > 0) {
                durationParameter.setValue((int) Math.min(Integer.MAX_VALUE, (long) oldSeconds * TICKS_PER_SECOND));
            }
        }
        clearPending();
        int count = tag.getInteger("othEntanglementCount");
        if (count <= 0) return;
        if (tag.hasKey("othEntanglementOutput")) {
            ItemStack saved = ItemStack.loadItemStackFromNBT(tag.getCompoundTag("othEntanglementOutput"));
            int amount = tag.getInteger("othEntanglementOutputCount");
            if (saved == null || amount <= 0) return;
            saved.stackSize = amount;
            pendingOutput = saved;
        } else {
            // Old saves have previously paid batches without an explicit output stack.
            pendingOutput = OTHItemList.ExoticEntanglementResolverArray.get(count);
        }
        pendingCount = count;
        settlementReady = tag.getBoolean("othEntanglementReady");
        if (!settlementReady && mMaxProgresstime <= 0) clearPending();
    }

    // ===================== Machine Parameters =====================

    @Override
    public RecipeMap<?> getRecipeMap() {
        return Recipemaps.ExoticEntanglementResolver;
    }

    @Override
    public void initParameters() {
        parallelParameter = new IntegerParameter(
            DEFAULT_PARALLELS,
            "ote.entanglement.setting.parallels",
            "othParallels",
            () -> 0,
            () -> Integer.MAX_VALUE);
        durationParameter = new IntegerParameter(
            DEFAULT_DURATION_TICKS,
            "ote.entanglement.setting.duration",
            "othDurationTicks",
            () -> 1,
            () -> Integer.MAX_VALUE);
    }

    @Override
    public void loadLegacyParameters(NBTTagCompound tag) {
        // Earlier versions had no user-adjustable settings.
    }

    @Override
    public List<Parameter<?, ?>> getParameters() {
        return Arrays.asList(parallelParameter, durationParameter);
    }

    @Override
    public long maxEUStore() {
        return 256 * TierEU.UHV * TierEU.MAX * 100;
    }

    // ===================== Elevator Connection =====================

    @Override
    public void connect(TileEntitySpaceElevator parent) {
        super.connect(parent);
        elevator = parent;
    }

    @Override
    public void disconnect() {
        super.disconnect();
        elevator = null;
    }

    @Override
    public void onPostTick(IGregTechTileEntity tile, long tick) {
        if (tile.isServerSide() && isConnected() && !hasWorkingElevator()) disconnect();
        super.onPostTick(tile, tick);
    }

    private boolean hasWorkingElevator() {
        if (elevator == null || !elevator.mMachine
            || elevator.getMotorTier() < MIN_MOTOR_TIER
            || !elevator.mProjectModuleHatches.contains(this)) return false;
        IGregTechTileEntity tile = elevator.getBaseMetaTileEntity();
        return tile != null && tile.isAllowedToWork();
    }

    // ===================== Processing Logic =====================

    @Override
    protected boolean shouldCheckRecipeThisTick(long tick) {
        // Balance and elevator charge can change without triggering any local hatch update.
        return super.shouldCheckRecipeThisTick(tick) || tick % POWER_INTERVAL == 0;
    }

    @Override
    protected @NotNull CheckRecipeResult checkProcessing_EM() {
        World world = getBaseMetaTileEntity().getWorld();
        if (world == null || world.isRemote || !isConnected() || !hasWorkingElevator()) {
            return CheckRecipeResultRegistry.NO_RECIPE;
        }
        EntanglementPointData ledger = EntanglementPointData.get(world);
        CheckRecipeResult settlement = deliverOutput();
        if (!settlement.wasSuccessful()) return settlement;
        if (pendingCount != 0) return CheckRecipeResultRegistry.NO_RECIPE;

        int limit = parallelParameter.validate(parallelParameter.getValue());
        if (limit == 0) return CheckRecipeResultRegistry.NO_RECIPE;
        return EntanglementModuleInputs.tryInputs(this, inputs -> startResolution(ledger, inputs, limit));
    }

    private CheckRecipeResult startResolution(EntanglementPointData ledger, ItemStack[] inputs, int limit) {
        GTRecipe recipe = getRecipeMap().findRecipeQuery()
            .items(inputs)
            .filter(OTEExoticEntanglementResolverModule::isResolverRecipe)
            .find();
        if (recipe == null) return CheckRecipeResultRegistry.NO_RECIPE;
        int count = (int) recipe.maxParallelCalculatedByInputs(limit, emptyFluidStackArray, inputs);
        if (count <= 0) return CheckRecipeResultRegistry.NO_RECIPE;

        long unitCost = recipe.getMetadataOrDefault(EntanglementPointCostKey.INSTANCE, 0L);
        if (ledger.getBalance() / unitCost < count) {
            return SimpleCheckRecipeResult.ofFailure("oth_entanglement_no_points");
        }
        int duration = durationParameter.validate(durationParameter.getValue());
        long power = calculatePower(count, recipe.mDuration, duration, baseEUt(recipe), RESOLVE_POWER_EXPONENT);
        if (!canStart(power, duration)) return CheckRecipeResultRegistry.insufficientPower(power);

        ItemStack output = recipe.mOutputs[0];
        long totalOutput = (long) output.stackSize * count;
        if (totalOutput > Integer.MAX_VALUE) return CheckRecipeResultRegistry.ITEM_OUTPUT_FULL;
        int fitting = new ItemEjectionHelper(getOutputBusses(), true, true)
            .ejectItems(Collections.singletonList(output), count);
        if (fitting < count) return CheckRecipeResultRegistry.ITEM_OUTPUT_FULL;
        ItemStack batchOutput = GTUtility.copyAmountUnsafe((int) totalOutput, output);

        recipe.consumeInput(count, emptyFluidStackArray, inputs);
        confirmedStart = () -> {
            if (!ledger.tryDebit(unitCost * count)) {
                setResultIfFailure(SimpleCheckRecipeResult.ofFailure("oth_entanglement_no_points"));
                return;
            }
            pendingOutput = batchOutput;
            begin(count, duration, power);
        };
        return CheckRecipeResultRegistry.SUCCESSFUL;
    }

    private static boolean isResolverRecipe(GTRecipe recipe) {
        return recipe.mDuration > 0 && recipe.mInputs.length > 0
            && recipe.mFluidInputs.length == 0
            && recipe.mFluidOutputs.length == 0
            && recipe.mOutputs.length == 1
            && recipe.mOutputs[0] != null
            && recipe.mOutputs[0].stackSize > 0
            && recipe.getOutputChance(0) == 10000
            && recipe.getMetadataOrDefault(EntanglementPointCostKey.INSTANCE, 0L) > 0L;
    }

    private static long baseEUt(GTRecipe recipe) {
        // Preserve the server's per-parallel UHV setting and scale the UEV core by one voltage tier.
        long configured = Config.exoticEntanglementResolverEUt;
        if (recipe.mEUt != TierEU.UEV) return configured;
        return configured > Long.MAX_VALUE / 4 ? Long.MAX_VALUE : configured * 4;
    }

    private static long calculatePower(int parallels, int defaultTicks, int selectedTicks, long baseEUt,
        double exponent) {
        if (defaultTicks == selectedTicks) {
            return baseEUt > Long.MAX_VALUE / parallels ? Long.MAX_VALUE : baseEUt * parallels;
        }
        double scaled = parallels * Math.pow((double) defaultTicks / selectedTicks, exponent) * baseEUt;
        return Math.max(1L, (long) Math.ceil(scaled));
    }

    private boolean canStart(long power, int duration) {
        // Divide the buffer rather than multiplying the cost, which is configurable up to Long.MAX_VALUE.
        return power <= getEUVar() / Math.min(POWER_INTERVAL, duration);
    }

    private void begin(int count, int duration, long power) {
        pendingCount = count;
        mOutputItems = null;
        mOutputFluids = null;
        lEUt = -power;
        eAmpereFlow = 1;
        mEfficiencyIncrease = 10000;
        mMaxProgresstime = duration;
        markDirty();
    }

    @Override
    public void endRecipeProcessing() {
        Runnable start = confirmedStart;
        confirmedStart = null;
        super.endRecipeProcessing();
        // ME stocking buses extract for real in the end hook and can turn the recipe result into a failure.
        if (start != null && getCheckRecipeResult().wasSuccessful()) start.run();
    }

    // ===================== Batch Settlement =====================

    @Override
    public void outputAfterRecipe_EM() {
        if (pendingCount <= 0) return;
        settlementReady = true;
        deliverOutput();
        markDirty();
    }

    private CheckRecipeResult deliverOutput() {
        if (!settlementReady || pendingCount <= 0) return CheckRecipeResultRegistry.SUCCESSFUL;
        // Check at completion again. Keep the finished batch if the output filled while we were running.
        ItemEjectionHelper output = new ItemEjectionHelper(getOutputBusses(), true, true);
        ItemStack delivery = pendingOutput.copy();
        if (output.ejectStack(delivery) != pendingOutput.stackSize) {
            return CheckRecipeResultRegistry.ITEM_OUTPUT_FULL;
        }
        output.commit();
        clearPending();
        markDirty();
        return CheckRecipeResultRegistry.SUCCESSFUL;
    }

    private void clearPending() {
        pendingCount = 0;
        settlementReady = false;
        pendingOutput = null;
    }

    @Override
    public void stopMachine(@NotNull ShutDownReason reason) {
        super.stopMachine(reason);
        if (!settlementReady && pendingCount > 0) {
            clearPending();
            markDirty();
        }
    }

    // ===================== GUI =====================

    private long getDimensionBalance() {
        World world = getBaseMetaTileEntity().getWorld();
        return world != null && !world.isRemote ? EntanglementPointData.get(world)
            .getBalance() : 0L;
    }

    @Override
    protected boolean useMui2() {
        return true;
    }

    @Override
    protected @NotNull MTEMultiBlockBaseGui<?> getGui() {
        return new OTEEntanglementModuleGui<>(this, this::getDimensionBalance, parallelParameter, durationParameter);
    }

    // ===================== Textures =====================

    private static IIconContainer sideEngraving;

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister iconRegister) {
        sideEngraving = Textures.BlockIcons
            .custom(OTHTechnology.MODID, "iconsets/OVERLAY_SIDE_EXOTIC_ENTANGLEMENT_RESOLVER");
        super.registerIcons(iconRegister);
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity tile, ForgeDirection side, ForgeDirection facing, int colorIndex,
        boolean active, boolean redstone) {
        // Like the drill module: only the two lateral faces get an overlay.
        if (sideEngraving != null
            && (side == facing.getRotation(ForgeDirection.UP) || side == facing.getRotation(ForgeDirection.DOWN))) {
            return new ITexture[] { getCasingTexture(), new TTRenderedExtendedFacingTexture(sideEngraving) };
        }
        return super.getTexture(tile, side, facing, colorIndex, active, redstone);
    }

    // ===================== Tooltip =====================

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        return new MultiblockTooltipBuilder()
            .addMachineType(LIGHT_PURPLE + OTHLocalization.format("ote.entanglement.machine_type", RED, EXTENDED_H))
            .addInfo(OTHLocalization.text("ote.tm.so.0"))
            .addInfo(LIGHT_PURPLE + BOLD + OTHLocalization.text("ote.tm.so.7"))
            .addInfo(OTHLocalization.text("ote.tm.so.3"))
            .addInfo(OTHLocalization.text("ote.tm.so.5"))
            .addInfo(OTHLocalization.text("ote.tm.so.8"))
            .addInfo(OTHLocalization.text("ote.tm.so.6"))
            .addInfo(OTHLocalization.text("ote.tm.so.2"))
            .addInfo(OTHLocalization.text("gt.blockmachines.multimachine.project.ig.motorT4"))
            .addSeparator()
            .addInfo(EnumChatFormatting.LIGHT_PURPLE + ITALIC + BOLD + "123Technology - ProjectExotic : Resolver")
            .beginStructureBlock(1, 5, 2, false)
            .addController(OTHLocalization.text("ote.entanglement.structure"))
            .addCasingInfoRange(OTHLocalization.text("ote.tm.pump.9"), 0, 9, false)
            .toolTipFinisher();
    }
}
