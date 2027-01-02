package com.newmaa.othtech.common.machine;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatNumber;
import static com.newmaa.othtech.utils.OTHChatFormatting.*;
import static gregtech.api.enums.TierEU.RECIPE_MAX;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntPredicate;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;

import org.apache.commons.lang3.tuple.Pair;
import org.jetbrains.annotations.NotNull;

import com.newmaa.othtech.common.machine.gui.OTEModulePumpT4Gui;
import com.newmaa.othtech.utils.LongFluidAmounts;
import com.newmaa.othtech.utils.LongFluidEjection;
import com.newmaa.othtech.utils.OTHLocalization;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.enums.Textures;
import gregtech.api.enums.VoidingMode;
import gregtech.api.enums.VoltageIndex;
import gregtech.api.interfaces.IIconContainer;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.util.GTUtility;
import gregtech.api.util.GTUtility.FluidId;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.shutdown.ShutDownReason;
import gregtech.common.gui.modularui.multiblock.base.MTEMultiBlockBaseGui;
import gtnhintergalactic.recipe.SpacePumpingRecipes;
import gtnhintergalactic.tile.multi.elevator.TileEntitySpaceElevator;
import gtnhintergalactic.tile.multi.elevatormodules.TileEntityModuleBase;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;
import mcp.mobius.waila.overlay.tooltiprenderers.TTRenderStack;
import tectech.thing.metaTileEntity.multi.base.TTMultiblockBase;
import tectech.thing.metaTileEntity.multi.base.parameter.CompositeParameter;
import tectech.thing.metaTileEntity.multi.base.parameter.IParametrized;
import tectech.thing.metaTileEntity.multi.base.parameter.IntegerParameter;
import tectech.thing.metaTileEntity.multi.base.parameter.Parameter;
import tectech.thing.metaTileEntity.multi.base.render.TTRenderedExtendedFacingTexture;

public abstract class OTETileEntityModulePumpT4 extends TileEntityModuleBase implements IParametrized {

    public static final long ENERGY_CONSUMPTION = RECIPE_MAX;
    public static final int MIN_BATCH_SIZE = 1;
    public static final int MAX_BATCH_SIZE = 128;
    private static final int TICKS_PER_BATCH = 20;
    // EU needed for five lines at 123,123 parallels each, for ten 20-tick recharge intervals.
    private static final long EU_BUFFER_CAPACITY = 24_787_933_888_317_600L * 10;
    private static final String PARAM_KEY_PREFIX = "gt.blockmachines.multimachine.project.ig.pump.cfgi.";

    private IntegerParameter batchSetting;
    private List<PumpRecipeSettings> recipeSettings;
    private List<Parameter<?, ?>> parameters;
    // In flight until TecTech completes the recipe; afterwards this contains only the undelivered balance.
    private Map<FluidId, Long> fluidBatch = new LinkedHashMap<>();
    private boolean fluidBatchReady;

    private static final class PumpRecipeSettings {

        private final IntegerParameter planet;
        private final IntegerParameter gas;
        private final IntegerParameter parallels;

        private PumpRecipeSettings(IntegerParameter planet, IntegerParameter gas, IntegerParameter parallels) {
            this.planet = planet;
            this.gas = gas;
            this.parallels = parallels;
        }

        private FluidStack getFluid() {
            return SpacePumpingRecipes.RECIPES.get(Pair.of(planet.getValue(), gas.getValue()));
        }
    }

    protected static IIconContainer engraving;

    protected abstract int getParallels();

    protected abstract int getParallelRecipes();

    @IMetaTileEntity.SkipGenerateDescription
    public static class ModulePumpT4 extends OTETileEntityModulePumpT4 {

        /** Voltage tier of this module */
        protected static final int MODULE_VOLTAGE_TIER = VoltageIndex.MAX;
        /** Tier of this module */
        protected static final int MODULE_TIER = 4;
        /** Minimum motor tier that is needed for this module */
        protected static final int MINIMUM_MOTOR_TIER = 5;
        /** Maximum amount of parallels of one recipe */
        protected static final int MAX_PARALLELS = 123123;
        /** Maximum amount of different recipes that can be done at once */
        protected static final int MAX_PARALLEL_RECIPES = 5;

        /**
         * Create a new T4 mining module controller
         *
         * @param aID           ID of the controller
         * @param aName         Name of the controller
         * @param aNameRegional Localized name of the controller
         */
        public ModulePumpT4(int aID, String aName, String aNameRegional) {
            super(aID, aName, aNameRegional, MODULE_VOLTAGE_TIER, MODULE_TIER, MINIMUM_MOTOR_TIER);
        }

        /**
         * Create a new T4 mining module controller
         *
         * @param aName Name of the controller
         */
        public ModulePumpT4(String aName) {
            super(aName, MODULE_VOLTAGE_TIER, MODULE_TIER, MINIMUM_MOTOR_TIER);
        }

        /**
         * Get the number of parallels that this module can handle
         *
         * @return Number of possible parallels
         */
        protected int getParallels() {
            return MAX_PARALLELS;
        }

        /**
         * Get the number of parallel recipes that this module can handle
         *
         * @return Number of possible parallel recipes
         */
        protected int getParallelRecipes() {
            return MAX_PARALLEL_RECIPES;
        }

        /**
         * Get a new meta tile entity of this controller
         *
         * @param iGregTechTileEntity this
         * @return New meta tile entity
         */
        @Override
        public IMetaTileEntity newMetaEntity(IGregTechTileEntity iGregTechTileEntity) {
            return new ModulePumpT4(mName);
        }

        @Override
        protected MultiblockTooltipBuilder createTooltip() {
            final MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
            tt.addMachineType(OTHLocalization.text("ote.tm.pump.0"))
                .addInfo(OTHLocalization.text("ote.tm.pump.1"))
                .addInfo(LIGHT_PURPLE + BOLD + OTHLocalization.text("ote.tm.pump.2"))
                .addInfo(OTHLocalization.text("ote.tm.pump.3"))
                .addInfo(OTHLocalization.text("ote.tm.pump.4"))
                .addInfo(OTHLocalization.text("ote.tm.pump.5"))
                .addInfo(BLUE + OTHLocalization.format("ote.tm.pump.6", GREEN, RESET))
                .addInfo(OTHLocalization.format("ote.tm.pump.7", YELLOW, RESET))
                .addInfo(OTHLocalization.format("ote.tm.pump.8", GOLD, RESET))
                .addSeparator()
                .beginStructureBlock(1, 5, 2, false)
                .addCasingInfoRange(OTHLocalization.text("ote.tm.pump.9"), 0, 9, false)
                .addOutputHatch(OTHLocalization.text("ote.tm.pump.10"), 1)
                .addSeparator()
                .addInfo(GREEN + "123Technology - SpacePump")
                .toolTipFinisher();
            return tt;
        }
    }

    // ===================== Constructors =====================

    public OTETileEntityModulePumpT4(int aID, String aName, String aNameRegional, int tTier, int tModuleTier,
        int tMinMotorTier) {
        super(aID, aName, aNameRegional, tTier, tModuleTier, tMinMotorTier);
    }

    public OTETileEntityModulePumpT4(String aName, int tTier, int tModuleTier, int tMinMotorTier) {
        super(aName, tTier, tModuleTier, tMinMotorTier);
    }

    // ===================== Machine Parameters =====================

    @Override
    public long maxEUStore() {
        return EU_BUFFER_CAPACITY;
    }

    @Override
    public void initParameters() {
        batchSetting = boundedParameter(MIN_BATCH_SIZE, "3", "batch", MIN_BATCH_SIZE, MAX_BATCH_SIZE);
        var settings = new ArrayList<PumpRecipeSettings>(getParallelRecipes());
        var guiParameters = new ArrayList<Parameter<?, ?>>();
        guiParameters.add(batchSetting);
        for (int i = 0; i < getParallelRecipes(); i++) {
            var recipe = new PumpRecipeSettings(
                boundedParameter(1, "0", "planetType", 0, 100),
                boundedParameter(1, "1", "gasType", 0, 100),
                boundedParameter(getParallels(), "2", "parallel", 0, getParallels()));
            settings.add(recipe);
            guiParameters.add(
                new CompositeParameter(
                    Arrays.asList(recipe.planet, recipe.gas, recipe.parallels),
                    PARAM_KEY_PREFIX + "recipe",
                    "recipe" + i,
                    i + 1));
        }
        recipeSettings = Collections.unmodifiableList(settings);
        parameters = Collections.unmodifiableList(guiParameters);
    }

    private static IntegerParameter boundedParameter(int initial, String label, String key, int min, int max) {
        return new IntegerParameter(initial, PARAM_KEY_PREFIX + label, key, () -> min, () -> max) {

            @Override
            public void setValue(Integer value) {
                // The text editor's limits alone do not constrain packets or parameter cards.
                super.setValue(validate(value));
            }
        };
    }

    @Override
    public List<Parameter<?, ?>> getParameters() {
        return parameters;
    }

    // ===================== NBT =====================

    @Override
    public void loadLegacyParameters(NBTTagCompound nbt) {
        NBTTagCompound inputs = nbt.getCompoundTag("eParamsInD");
        // TecTech stored the second input of each group ten positions after the first input.
        for (int i = 0; i < recipeSettings.size(); i++) {
            var recipe = recipeSettings.get(i);
            loadLegacyInput(inputs, i * 2, recipe.planet);
            loadLegacyInput(inputs, i * 2 + 10, recipe.gas);
            loadLegacyInput(inputs, i * 2 + 1, recipe.parallels);
        }
        loadLegacyInput(inputs, 19, batchSetting);
    }

    private static void loadLegacyInput(NBTTagCompound inputs, int index, IntegerParameter parameter) {
        String key = Integer.toString(index);
        if (inputs.hasKey(key)) parameter.setValue((int) inputs.getDouble(key));
    }

    @Override
    public void saveNBTData(NBTTagCompound nbt) {
        super.saveNBTData(nbt);
        // Also keep the legacy inputs readable if the world is reopened on the old module.
        NBTTagCompound inputs = nbt.getCompoundTag("eParamsInD");
        for (int i = 0; i < recipeSettings.size(); i++) {
            var recipe = recipeSettings.get(i);
            inputs.setDouble(Integer.toString(i * 2), recipe.planet.getValue());
            inputs.setDouble(Integer.toString(i * 2 + 10), recipe.gas.getValue());
            inputs.setDouble(Integer.toString(i * 2 + 1), recipe.parallels.getValue());
        }
        inputs.setDouble("19", batchSetting.getValue());
        nbt.setTag("otePumpFluidBatch", LongFluidAmounts.writeToNBT(fluidBatch));
        nbt.setBoolean("otePumpFluidBatchReady", fluidBatchReady);
    }

    @Override
    public void loadNBTData(NBTTagCompound nbt) {
        // Both GT and TecTech would unpack this legacy array. Read it one entry at a time instead.
        int legacyLength = nbt.getInteger("mOutputFluidsLength");
        if (legacyLength > 0) nbt.setInteger("mOutputFluidsLength", 0);
        try {
            super.loadNBTData(nbt);
        } finally {
            if (legacyLength > 0) nbt.setInteger("mOutputFluidsLength", legacyLength);
        }
        mOutputFluids = null;
        fluidBatch.clear();
        if (nbt.hasKey("otePumpFluidBatch")) {
            fluidBatch = LongFluidAmounts.readFromNBT(nbt.getTagList("otePumpFluidBatch", Constants.NBT.TAG_COMPOUND));
        } else if (mMaxProgresstime > 0) {
            for (int i = 0; i < legacyLength; i++) {
                FluidStack fluid = FluidStack.loadFluidStackFromNBT(nbt.getCompoundTag("mOutputFluids" + i));
                LongFluidAmounts.add(fluidBatch, fluid);
            }
        }
        fluidBatchReady = !fluidBatch.isEmpty() && nbt.getBoolean("otePumpFluidBatchReady");
        if (!fluidBatchReady && mMaxProgresstime <= 0) fluidBatch.clear();
    }

    // ===================== Processing Logic =====================

    @Override
    public boolean protectsExcessFluid() {
        return getVoidingMode().protectFluid;
    }

    @Override
    public @NotNull CheckRecipeResult checkProcessing_EM() {
        if (fluidBatchReady) return CheckRecipeResultRegistry.FLUID_OUTPUT_FULL;

        // The elevator recharges module buffers once per second. Reserve enough for the first interval.
        long availableParallels = getEUVar() / (ENERGY_CONSUMPTION * TICKS_PER_BATCH);
        int totalParallels = 0;
        boolean hasRecipe = false;
        Map<FluidId, Long> outputsPerBatch = new LinkedHashMap<>();
        for (var recipe : recipeSettings) {
            int requested = recipe.parallels.getValue();
            if (requested <= 0) continue;
            FluidStack fluid = recipe.getFluid();
            if (fluid == null || fluid.amount <= 0) continue;
            hasRecipe = true;
            int parallels = (int) Math.min(requested, availableParallels - totalParallels);
            if (parallels <= 0) continue;
            FluidId fluidId = FluidId.create(fluid);
            if (protectsExcessFluid()) {
                parallels = findFittingParallels(outputsPerBatch, fluidId, fluid.amount, parallels);
            }
            if (parallels <= 0) continue;
            LongFluidAmounts.add(outputsPerBatch, fluidId, (long) fluid.amount * parallels);
            totalParallels += parallels;
        }
        if (!hasRecipe) return CheckRecipeResultRegistry.NO_RECIPE;
        if (availableParallels <= 0) return CheckRecipeResultRegistry.insufficientPower(ENERGY_CONSUMPTION);
        if (totalParallels == 0) return CheckRecipeResultRegistry.FLUID_OUTPUT_FULL;

        int batchSize = batchSetting.getValue();
        if (protectsExcessFluid()) {
            // All accepted lines run for the same batch size, so EU/t and output scale together.
            batchSize = fittingBatches(outputsPerBatch, batchSize);
            if (batchSize <= 0) return CheckRecipeResultRegistry.FLUID_OUTPUT_FULL;
        }
        fluidBatch = LongFluidAmounts.scaled(outputsPerBatch, batchSize);
        fluidBatchReady = false;
        lEUt = -ENERGY_CONSUMPTION * totalParallels;
        eAmpereFlow = 1;
        mEfficiencyIncrease = 10000;
        mMaxProgresstime = TICKS_PER_BATCH * batchSize;
        return CheckRecipeResultRegistry.SUCCESSFUL;
    }

    private int findFittingParallels(Map<FluidId, Long> accepted, FluidId fluid, int amountPerParallel, int requested) {
        return maxFitting(requested, candidate -> {
            Map<FluidId, Long> combined = new LinkedHashMap<>(accepted);
            LongFluidAmounts.add(combined, fluid, (long) amountPerParallel * candidate);
            return fitsOutput(combined);
        });
    }

    private int fittingBatches(Map<FluidId, Long> outputs, int requested) {
        return maxFitting(requested, batches -> fitsOutput(LongFluidAmounts.scaled(outputs, batches)));
    }

    private boolean fitsOutput(Map<FluidId, Long> outputs) {
        return LongFluidEjection.fits(outputs, getOutputHatches());
    }

    private static int maxFitting(int requested, IntPredicate fits) {
        if (fits.test(requested)) return requested;
        int low = 0;
        int high = requested - 1;
        while (low < high) {
            int candidate = low + (high - low + 1) / 2;
            if (fits.test(candidate)) low = candidate;
            else high = candidate - 1;
        }
        return low;
    }

    // ===================== Fluid Delivery =====================

    @Override
    public void outputAfterRecipe_EM() {
        super.outputAfterRecipe_EM();
        if (fluidBatch.isEmpty()) return;
        fluidBatchReady = true;
        drainCompletedBatch(!protectsExcessFluid());
        markDirty();
    }

    private void drainCompletedBatch(boolean discardExcess) {
        Map<FluidId, Long> remaining = LongFluidEjection
            .transfer(fluidBatch, getOutputHatches(), false, !discardExcess);
        if (discardExcess) remaining.clear();
        if (!remaining.equals(fluidBatch)) {
            fluidBatch = remaining;
            fluidBatchReady = !remaining.isEmpty();
            markDirty();
        }
    }

    @Override
    public void onPostTick(IGregTechTileEntity tile, long tick) {
        super.onPostTick(tile, tick);
        if (tile.isServerSide() && isConnected()
            && mMachine
            && mStartUpCheck < 0
            && fluidBatchReady
            && tick % TICKS_PER_BATCH == 0) {
            // Retry only the undelivered balance, even when the player has stopped further production.
            drainCompletedBatch(false);
            if (!fluidBatchReady) scheduleRecipeCheckImmediate();
        }
    }

    @Override
    public void stopMachine(@NotNull ShutDownReason reason) {
        super.stopMachine(reason);
        discardUnfinishedBatch();
    }

    @Override
    protected void afterRecipeCheckFailed() {
        super.afterRecipeCheckFailed();
        discardUnfinishedBatch();
    }

    private void discardUnfinishedBatch() {
        if (!fluidBatchReady && !fluidBatch.isEmpty()) {
            fluidBatch.clear();
            markDirty();
        }
    }

    // ===================== Textures =====================

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection facing,
        int colorIndex, boolean aActive, boolean aRedstone) {
        if (side == facing) {
            return new ITexture[] {
                Textures.BlockIcons.getCasingTextureForId(TileEntitySpaceElevator.CASING_INDEX_BASE),
                new TTRenderedExtendedFacingTexture(aActive ? TTMultiblockBase.ScreenON : TTMultiblockBase.ScreenOFF) };
        } else if (facing.getRotation(ForgeDirection.UP) == side || facing.getRotation(ForgeDirection.DOWN) == side) {
            return new ITexture[] {
                Textures.BlockIcons.getCasingTextureForId(TileEntitySpaceElevator.CASING_INDEX_BASE),
                new TTRenderedExtendedFacingTexture(engraving) };
        }
        return new ITexture[] { Textures.BlockIcons.getCasingTextureForId(TileEntitySpaceElevator.CASING_INDEX_BASE) };
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister aBlockIconRegister) {
        engraving = Textures.BlockIcons.custom("iconsets/OVERLAY_SIDE_PUMP_MODULE");
        super.registerIcons(aBlockIconRegister);
    }

    // ===================== GUI =====================

    @Override
    protected boolean useMui2() {
        return true;
    }

    @Override
    protected @NotNull MTEMultiBlockBaseGui<?> getGui() {
        return new OTEModulePumpT4Gui(this);
    }

    @Override
    public boolean supportsPowerPanel() {
        return false;
    }

    @Override
    public boolean supportsVoidProtection() {
        return true;
    }

    @Override
    public Set<VoidingMode> getAllowedVoidingModes() {
        return VoidingMode.FLUID_ONLY_MODES;
    }

    @Override
    public VoidingMode getVoidingMode() {
        // Keep the legacy eVoid flag as the source of truth, including for existing saves.
        return eSafeVoid ? VoidingMode.VOID_FLUID : VoidingMode.VOID_NONE;
    }

    @Override
    public void setVoidingMode(VoidingMode mode) {
        if (!getAllowedVoidingModes().contains(mode)) return;
        eSafeVoid = mode == VoidingMode.VOID_FLUID;
        super.setVoidingMode(mode);
    }

    public List<Pair<FluidStack, Long>> getFluidBatchDisplay() {
        List<Pair<FluidStack, Long>> entries = new ArrayList<>(fluidBatch.size());
        fluidBatch.forEach((fluid, amount) -> entries.add(Pair.of(fluid.getFluidStack(), amount)));
        return entries;
    }

    // ===================== Waila =====================

    @Override
    public void getExtraWailaNBT(EntityPlayerMP player, TileEntity tile, NBTTagCompound tag, World world, int x, int y,
        int z) {
        super.getExtraWailaNBT(player, tile, tag, world, x, y, z);
        if (fluidBatch.isEmpty() || (!fluidBatchReady && !tag.getBoolean("isActive"))) return;
        // The GT output tags use int quantities; keep this compact long batch separate.
        tag.setTag("otePumpOutput", LongFluidAmounts.writeToNBT(fluidBatch));
        tag.setBoolean("otePumpOutputPending", fluidBatchReady);
    }

    @Override
    public void getExtraWailaBody(ItemStack itemStack, List<String> tip, NBTTagCompound tag,
        IWailaDataAccessor accessor, IWailaConfigHandler config) {
        super.getExtraWailaBody(itemStack, tip, tag, accessor, config);
        var outputs = LongFluidAmounts.readFromNBT(tag.getTagList("otePumpOutput", Constants.NBT.TAG_COMPOUND));
        if (outputs.isEmpty()) return;
        tip.add(
            OTHLocalization
                .text(tag.getBoolean("otePumpOutputPending") ? "ote.tm.pump.output_pending" : "GT5U.waila.producing"));
        outputs.forEach((id, amount) -> {
            FluidStack fluid = id.getFluidStack();
            String icon = TTRenderStack.create(GTUtility.getFluidDisplayStack(fluid, false), true);
            tip.add(
                "  " + icon
                    + OTHLocalization
                        .format("GT5U.gui.text.fluid_amount_display", fluid.getLocalizedName(), formatNumber(amount)));
        });
    }

    // ===================== Picker Configuration =====================

    public int getRecipeSlotCount() {
        return getParallelRecipes();
    }

    public int getMaxParallelsAtFullBuffer() {
        return (int) Math.min(getParallels(), maxEUStore() / (ENERGY_CONSUMPTION * TICKS_PER_BATCH));
    }

    public String getConfiguredFluidName(int index) {
        var recipe = recipeSettings.get(index);
        FluidStack fluid = recipe.getFluid();
        return recipe.parallels.getValue() > 0 && fluid != null ? fluid.getLocalizedName() : null;
    }

    public void applyFluidSelection(List<Pair<Integer, Integer>> selection) {
        if (selection.size() > recipeSettings.size()) return;
        // Validate the entire selection before writing any slots. The client sends only recipe IDs.
        for (var key : selection) {
            if (key.getLeft() < 0 || key.getLeft() > 100 || key.getRight() < 0 || key.getRight() > 100) return;
            FluidStack fluid = SpacePumpingRecipes.RECIPES.get(key);
            if (fluid == null || fluid.amount <= 0) return;
        }
        for (int i = 0; i < recipeSettings.size(); i++) {
            var recipe = recipeSettings.get(i);
            if (i < selection.size()) {
                var key = selection.get(i);
                recipe.planet.setValue(key.getLeft());
                recipe.gas.setValue(key.getRight());
                if (recipe.parallels.getValue() == 0) recipe.parallels.setValue(getParallels());
            } else {
                recipe.planet.setValue(0);
                recipe.gas.setValue(0);
                recipe.parallels.setValue(0);
            }
        }
        scheduleRecipeCheckImmediate();
    }
}
