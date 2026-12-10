package com.newmaa.othtech.machine;

import static gregtech.api.enums.TierEU.RECIPE_MAX;
import static net.minecraft.util.StatCollector.translateToLocal;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;

import org.apache.commons.lang3.tuple.Pair;
import org.jetbrains.annotations.NotNull;

import com.gtnewhorizons.modularui.common.widget.DynamicPositionedColumn;
import com.gtnewhorizons.modularui.common.widget.FakeSyncWidget;
import com.gtnewhorizons.modularui.common.widget.SlotWidget;
import com.gtnewhorizons.modularui.common.widget.TextWidget;
import com.newmaa.othtech.utils.OTHLocalization;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.enums.Textures;
import gregtech.api.enums.VoltageIndex;
import gregtech.api.interfaces.IIconContainer;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.util.FluidEjectionHelper;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.ParallelHelper;
import gtnhintergalactic.recipe.SpacePumpingRecipes;
import gtnhintergalactic.tile.multi.elevator.TileEntitySpaceElevator;
import gtnhintergalactic.tile.multi.elevatormodules.TileEntityModuleBase;
import micdoodle8.mods.galacticraft.core.util.GCCoreUtil;
import tectech.thing.metaTileEntity.multi.base.INameFunction;
import tectech.thing.metaTileEntity.multi.base.IStatusFunction;
import tectech.thing.metaTileEntity.multi.base.LedStatus;
import tectech.thing.metaTileEntity.multi.base.Parameters;
import tectech.thing.metaTileEntity.multi.base.TTMultiblockBase;
import tectech.thing.metaTileEntity.multi.base.render.TTRenderedExtendedFacingTexture;

public abstract class OTETileEntityModulePumpT4 extends TileEntityModuleBase {

    public static final long ENERGY_CONSUMPTION = RECIPE_MAX;
    private static final int TICKS_PER_BATCH = 20;
    // Preserve the original EU buffer when switching from the invalid tier index 16 to MAX (14).
    private static final int BUFFER_SIZE_MULTIPLIER = 4;

    /** Input parameters */
    Parameters.Group.ParameterIn[] parallelSettings;

    Parameters.Group.ParameterIn[] gasTypeSettings;

    Parameters.Group.ParameterIn[] planetTypeSettings;

    Parameters.Group.ParameterIn batchSetting;

    /** Name of the planet type setting */
    private static final INameFunction<OTETileEntityModulePumpT4> PLANET_TYPE_SETTING_NAME = (base,
        p) -> GCCoreUtil.translate("gt.blockmachines.multimachine.project.ig.pump.cfgi.0") + " "
            + (p.hatchId() / 2 + 1); // Planet Type
    /** Status of the planet type setting */
    private static final IStatusFunction<OTETileEntityModulePumpT4> PLANET_TYPE_STATUS = (base, p) -> LedStatus
        .fromLimitsInclusiveOuterBoundary(p.get(), 1, 0, 100, 100);

    /** Name of the gas type setting */
    private static final INameFunction<OTETileEntityModulePumpT4> GAS_TYPE_SETTING_NAME = (base,
        p) -> GCCoreUtil.translate("gt.blockmachines.multimachine.project.ig.pump.cfgi.1") + " "
            + (p.hatchId() / 2 + 1); // Gas Type
    /** Status of the gas type setting */
    private static final IStatusFunction<OTETileEntityModulePumpT4> GAS_TYPE_STATUS = (base, p) -> LedStatus
        .fromLimitsInclusiveOuterBoundary(p.get(), 1, 0, 100, 100);

    /** Name of the parallel setting */
    private static final INameFunction<OTETileEntityModulePumpT4> PARALLEL_SETTING_NAME = (base,
        p) -> GCCoreUtil.translate("gt.blockmachines.multimachine.project.ig.pump.cfgi.2") + " "
            + (p.hatchId() / 2 + 1); // Parallels
    /** Status of the parallel setting */
    private static final IStatusFunction<OTETileEntityModulePumpT4> PARALLEL_STATUS = (base, p) -> LedStatus
        .fromLimitsInclusiveOuterBoundary(p.get(), 0, 1, 123123, base.getParallels());

    /** Name of the batch setting */
    private static final INameFunction<OTETileEntityModulePumpT4> BATCH_SETTING_NAME = (base, p) -> GCCoreUtil
        .translate("gt.blockmachines.multimachine.project.ig.pump.cfgi.3"); // Batch size
    /** Status of the batch setting */
    private static final IStatusFunction<OTETileEntityModulePumpT4> BATCH_STATUS = (base, p) -> LedStatus
        .fromLimitsInclusiveOuterBoundary(p.get(), 1, 0, 32, 128);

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
                .addInfo(EnumChatFormatting.LIGHT_PURPLE + OTHLocalization.text("ote.tm.pump.2"))
                .addInfo(OTHLocalization.text("ote.tm.pump.3"))
                .addInfo(OTHLocalization.text("ote.tm.pump.4"))
                .addInfo(OTHLocalization.text("ote.tm.pump.5"))
                .addInfo(OTHLocalization.text("ote.tm.pump.6"))
                .addInfo(OTHLocalization.text("ote.tm.pump.7"))
                .addInfo(OTHLocalization.text("ote.tm.pump.8"))
                .addSeparator()
                .beginStructureBlock(1, 5, 2, false)
                .addCasingInfoRange(OTHLocalization.text("ote.tm.pump.9"), 0, 9, false)
                .addOutputHatch(OTHLocalization.text("ote.tm.pump.10"), 1)
                .addInfo(OTHLocalization.text("ote.tm.pump.11"))
                .addSeparator()
                .addInfo("§a123Technology - SpacePump")
                .toolTipFinisher();
            return tt;
        }
    }

    // ===================== Constructors =====================

    public OTETileEntityModulePumpT4(int aID, String aName, String aNameRegional, int tTier, int tModuleTier,
        int tMinMotorTier) {
        super(aID, aName, aNameRegional, tTier, tModuleTier, tMinMotorTier, BUFFER_SIZE_MULTIPLIER);
    }

    public OTETileEntityModulePumpT4(String aName, int Tier, int tModuleTier, int tMinMotorTier) {
        super(aName, Tier, tModuleTier, tMinMotorTier, BUFFER_SIZE_MULTIPLIER);
    }

    // ===================== Processing Logic =====================

    @Override
    public boolean protectsExcessFluid() {
        return !eSafeVoid;
    }

    @Override
    public @NotNull CheckRecipeResult checkProcessing_EM() {
        // The elevator recharges module buffers once per second. Reserve enough for the first interval.
        long availableParallels = getEUVar() / (ENERGY_CONSUMPTION * TICKS_PER_BATCH);
        int totalParallels = 0;
        boolean hasRecipe = false;
        ArrayList<FluidStack> outputsPerBatch = new ArrayList<>();
        for (int i = 0; i < getParallelRecipes(); i++) {
            int requested = Math.min((int) parallelSettings[i].get(), getParallels());
            if (requested <= 0) continue;
            FluidStack fluid = SpacePumpingRecipes.RECIPES
                .get(Pair.of((int) planetTypeSettings[i].get(), (int) gasTypeSettings[i].get()));
            if (fluid == null || fluid.amount <= 0) continue;
            hasRecipe = true;
            int parallels = (int) Math.min(requested, availableParallels - totalParallels);
            if (parallels <= 0) continue;
            if (protectsExcessFluid()) {
                parallels = findFittingParallels(outputsPerBatch, fluid, parallels);
            }
            if (parallels <= 0) continue;
            ParallelHelper.addFluidsLong(outputsPerBatch, fluid, (long) fluid.amount * parallels);
            totalParallels += parallels;
        }
        if (!hasRecipe) return CheckRecipeResultRegistry.NO_RECIPE;
        if (availableParallels <= 0) return CheckRecipeResultRegistry.insufficientPower(ENERGY_CONSUMPTION);
        if (totalParallels == 0) return CheckRecipeResultRegistry.FLUID_OUTPUT_FULL;

        int batchSize = Math.max(1, Math.min((int) batchSetting.get(), 128));
        if (protectsExcessFluid()) {
            // All accepted lines run for the same batch size, so EU/t and output scale together.
            batchSize = fittingBatches(outputsPerBatch, batchSize);
            if (batchSize <= 0) return CheckRecipeResultRegistry.FLUID_OUTPUT_FULL;
        }
        ArrayList<FluidStack> outputs = new ArrayList<>();
        for (FluidStack fluid : outputsPerBatch) {
            ParallelHelper.addFluidsLong(outputs, fluid, (long) fluid.amount * batchSize);
        }
        lEUt = -ENERGY_CONSUMPTION * totalParallels;
        mOutputFluids = outputs.toArray(new FluidStack[0]);
        eAmpereFlow = 1;
        mEfficiencyIncrease = 10000;
        mMaxProgresstime = TICKS_PER_BATCH * batchSize;
        return CheckRecipeResultRegistry.SUCCESSFUL;
    }

    private int findFittingParallels(List<FluidStack> accepted, FluidStack fluid, int requested) {
        int low = 0;
        int high = requested;
        while (low < high) {
            int candidate = low + (high - low + 1) / 2;
            ArrayList<FluidStack> combined = new ArrayList<>(accepted);
            ParallelHelper.addFluidsLong(combined, fluid, (long) fluid.amount * candidate);
            if (fittingBatches(combined, 1) == 1) {
                low = candidate;
            } else {
                high = candidate - 1;
            }
        }
        return low;
    }

    private int fittingBatches(List<FluidStack> outputs, int requested) {
        // Simulate all outputs together without committing, including filtered and ME output hatches.
        return new FluidEjectionHelper(getOutputHatches(outputs.toArray(new FluidStack[0])), true, true)
            .ejectFluids(outputs, requested);
    }

    @Override
    protected void parametersInstantiation_EM() {
        super.parametersInstantiation_EM();
        int parallels = getParallelRecipes();
        planetTypeSettings = new Parameters.Group.ParameterIn[parallels];
        gasTypeSettings = new Parameters.Group.ParameterIn[parallels];
        parallelSettings = new Parameters.Group.ParameterIn[parallels];
        for (int i = 0; i < getParallelRecipes(); i++) {
            planetTypeSettings[i] = parametrization.getGroup(i * 2, false)
                .makeInParameter(0, 1, PLANET_TYPE_SETTING_NAME, PLANET_TYPE_STATUS);
            gasTypeSettings[i] = parametrization.getGroup(i * 2, false)
                .makeInParameter(1, 1, GAS_TYPE_SETTING_NAME, GAS_TYPE_STATUS);
            parallelSettings[i] = parametrization.getGroup(i * 2 + 1, false)
                .makeInParameter(0, getParallels(), PARALLEL_SETTING_NAME, PARALLEL_STATUS);
        }
        batchSetting = parametrization.getGroup(9, false)
            .makeInParameter(1, 1, BATCH_SETTING_NAME, BATCH_STATUS);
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

    // ===================== Misc =====================

    @Override
    protected void drawTexts(DynamicPositionedColumn screenElements, SlotWidget inventorySlot) {
        super.drawTexts(screenElements, inventorySlot);
        screenElements.widget(
            new TextWidget(translateToLocal("gt.blockmachines.multimachine.ig.elevator.gui.config"))
                .setDefaultColor(COLOR_TEXT_WHITE.get())
                .setEnabled(widget -> mMachine));
        for (int i = 0; i < getParallelRecipes(); i++) {
            final int fluidIndex = i;
            screenElements.widget(TextWidget.dynamicString(() -> {
                String fluidName = getPumpedFluid(fluidIndex);
                if (fluidName != null) {
                    return " - " + fluidName;
                }
                return "";
            })
                .setSynced(false)
                .setDefaultColor(COLOR_TEXT_WHITE.get())
                .setEnabled(widget -> mMachine && getPumpedFluid(fluidIndex) != null))
                .widget(
                    new FakeSyncWidget.IntegerSyncer(
                        () -> (int) planetTypeSettings[fluidIndex].get(),
                        val -> parametrization.trySetParameters(
                            planetTypeSettings[fluidIndex].id % 10,
                            planetTypeSettings[fluidIndex].id / 10,
                            val)))
                .widget(
                    new FakeSyncWidget.IntegerSyncer(
                        () -> (int) gasTypeSettings[fluidIndex].get(),
                        val -> parametrization.trySetParameters(
                            gasTypeSettings[fluidIndex].id % 10,
                            gasTypeSettings[fluidIndex].id / 10,
                            val)));
        }
    }

    private String getPumpedFluid(int index) {
        if (index < 0 || index >= getParallelRecipes()) {
            return null;
        }
        FluidStack fluid = SpacePumpingRecipes.RECIPES
            .get(Pair.of((int) planetTypeSettings[index].get(), (int) gasTypeSettings[index].get()));
        if (fluid == null) {
            return null;
        }
        return fluid.getLocalizedName();
    }
}
