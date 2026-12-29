package com.newmaa.othtech.common.machine;

import static com.newmaa.othtech.utils.OTHChatFormatting.*;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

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
import com.newmaa.othtech.common.world.EntanglementPointData;
import com.newmaa.othtech.common.world.EntanglementPointData.CreditResult;
import com.newmaa.othtech.common.world.EntanglementPoints;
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
import gregtech.api.util.GTUtility;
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
public final class OTEOrbitalEntanglementLaunchModule extends TileEntityModuleBase implements IParametrized {

    // ===================== Tuning Constants =====================

    private static final int MODULE_TIER = 2;
    private static final int MIN_MOTOR_TIER = 4;
    private static final int DEFAULT_PARALLELS = 8;
    private static final int POWER_INTERVAL = 20;
    private static final int TICKS_PER_SECOND = 20;
    private static final int LAUNCH_TIME = 20 * TICKS_PER_SECOND;
    private static final int DEFAULT_DURATION_TICKS = LAUNCH_TIME;
    private static final double LAUNCH_POWER_EXPONENT = 0.78;

    // ===================== Runtime State =====================

    private IntegerParameter parallelParameter;
    private IntegerParameter durationParameter;
    private TileEntitySpaceElevator elevator;
    private Runnable confirmedStart;
    private int pendingCount;
    private int pendingMatrices;
    private boolean settlementReady;
    private UUID launchId;

    // ===================== Constructors =====================

    public OTEOrbitalEntanglementLaunchModule(int id, String name, String regionalName) {
        super(id, name, regionalName, VoltageIndex.UEV, MODULE_TIER, MIN_MOTOR_TIER);
    }

    private OTEOrbitalEntanglementLaunchModule(String name) {
        super(name, VoltageIndex.UEV, MODULE_TIER, MIN_MOTOR_TIER);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity base) {
        return new OTEOrbitalEntanglementLaunchModule(mName);
    }

    // ===================== NBT =====================

    @Override
    public void saveNBTData(NBTTagCompound tag) {
        super.saveNBTData(tag);
        tag.setInteger("othEntanglementCount", pendingCount);
        tag.setInteger("othEntanglementMatrices", pendingMatrices);
        tag.setBoolean("othEntanglementReady", settlementReady);
        if (launchId != null) {
            tag.setLong("othEntanglementLaunchMost", launchId.getMostSignificantBits());
            tag.setLong("othEntanglementLaunchLeast", launchId.getLeastSignificantBits());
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
        int matrices = tag.getInteger("othEntanglementMatrices");
        if (count <= 0 || matrices < 0 || matrices > count) return;
        if (!tag.hasKey("othEntanglementLaunchMost", 4) || !tag.hasKey("othEntanglementLaunchLeast", 4)) return;
        launchId = new UUID(tag.getLong("othEntanglementLaunchMost"), tag.getLong("othEntanglementLaunchLeast"));
        pendingCount = count;
        pendingMatrices = matrices;
        settlementReady = tag.getBoolean("othEntanglementReady");
        if (!settlementReady && mMaxProgresstime <= 0) clearPending();
    }

    // ===================== Machine Parameters =====================

    @Override
    public RecipeMap<?> getRecipeMap() {
        return null;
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
        CheckRecipeResult settlement = settle(ledger);
        if (!settlement.wasSuccessful()) return settlement;
        if (pendingCount != 0) return CheckRecipeResultRegistry.NO_RECIPE;

        int limit = parallelParameter.validate(parallelParameter.getValue());
        if (limit == 0) return CheckRecipeResultRegistry.NO_RECIPE;
        return EntanglementModuleInputs.tryInputs(this, inputs -> startLaunch(ledger, inputs, limit));
    }

    private CheckRecipeResult startLaunch(EntanglementPointData ledger, ItemStack[] inputs, int limit) {
        ItemStack satellite = OTHItemList.ExoticEntanglementComputationArray.get(1);
        ItemStack matrix = OTHItemList.AlephExoticComputationMatrix.get(1);
        int count = 0;
        int matrices = 0;
        for (ItemStack input : inputs) {
            boolean aleph = GTUtility.areStacksEqual(input, matrix);
            if (!aleph && !GTUtility.areStacksEqual(input, satellite)) continue;
            int used = Math.min(input.stackSize, limit - count);
            input.stackSize -= used;
            if (aleph) matrices += used;
            count += used;
            if (count == limit) break;
        }
        if (count == 0) return CheckRecipeResultRegistry.NO_RECIPE;
        if (EntanglementPoints.launchPoints(count, matrices) > Long.MAX_VALUE - ledger.getBalance()) {
            return SimpleCheckRecipeResult.ofFailure("oth_entanglement_full");
        }
        int duration = durationParameter.validate(durationParameter.getValue());
        long power = calculatePower(
            count,
            LAUNCH_TIME,
            duration,
            Config.orbitalEntanglementLaunchEUt,
            LAUNCH_POWER_EXPONENT);
        if (!canStart(power, duration)) return CheckRecipeResultRegistry.insufficientPower(power);
        int launchCount = count;
        int matrixCount = matrices;
        confirmedStart = () -> {
            launchId = UUID.randomUUID();
            pendingMatrices = matrixCount;
            begin(launchCount, duration, power);
        };
        return CheckRecipeResultRegistry.SUCCESSFUL;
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
        settle(EntanglementPointData.get(getBaseMetaTileEntity().getWorld()));
        markDirty();
    }

    private CheckRecipeResult settle(EntanglementPointData ledger) {
        if (!settlementReady || pendingCount <= 0) return CheckRecipeResultRegistry.SUCCESSFUL;
        CreditResult result = ledger
            .creditLaunch(launchId, EntanglementPoints.launchPoints(pendingCount, pendingMatrices));
        if (result == CreditResult.OVERFLOW) return SimpleCheckRecipeResult.ofFailure("oth_entanglement_full");
        if (result == CreditResult.CONFLICTING_AMOUNT) {
            return SimpleCheckRecipeResult.ofFailure("oth_entanglement_invalid_launch");
        }
        clearPending();
        markDirty();
        return CheckRecipeResultRegistry.SUCCESSFUL;
    }

    private void clearPending() {
        pendingCount = 0;
        pendingMatrices = 0;
        settlementReady = false;
        launchId = null;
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
            .custom(OTHTechnology.MODID, "iconsets/OVERLAY_SIDE_ORBITAL_ENTANGLEMENT_LAUNCH");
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
            .addInfo(OTHLocalization.text("ote.tm.la.0"))
            .addInfo(LIGHT_PURPLE + BOLD + OTHLocalization.text("ote.tm.la.7"))
            .addInfo(OTHLocalization.text("ote.tm.la.3"))
            .addInfo(OTHLocalization.text("ote.tm.la.4"))
            .addInfo(
                OTHLocalization
                    .format("ote.tm.la.8", EntanglementPoints.SATELLITE, EntanglementPoints.ALEPH_MATRIX_YIELD))
            .addInfo(OTHLocalization.text("ote.tm.la.5"))
            .addInfo(OTHLocalization.text("ote.tm.la.6"))
            .addInfo(OTHLocalization.text("ote.tm.la.2"))
            .addInfo(OTHLocalization.text("gt.blockmachines.multimachine.project.ig.motorT4"))
            .addSeparator()
            .addInfo(EnumChatFormatting.LIGHT_PURPLE + ITALIC + BOLD + "123Technology - ProjectExotic : Launcher")
            .beginStructureBlock(1, 5, 2, false)
            .addController(OTHLocalization.text("ote.entanglement.structure"))
            .addCasingInfoRange(OTHLocalization.text("ote.tm.pump.9"), 0, 9, false)
            .toolTipFinisher();
    }
}
