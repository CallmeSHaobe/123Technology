package com.newmaa.othtech.machine;

import static gregtech.api.enums.HatchElement.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.apache.commons.lang3.tuple.Pair;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.NotNull;

import com.cleanroommc.modularui.utils.item.ItemStackHandler;
import com.gtnewhorizon.structurelib.StructureLibAPI;
import com.gtnewhorizon.structurelib.alignment.constructable.IConstructable;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.alignment.enumerable.ExtendedFacing;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.IStructureElement;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;
import com.gtnewhorizon.structurelib.structure.StructureUtility;
import com.newmaa.othtech.common.blocks.deepseiko.DeepSeikoBlocks;
import com.newmaa.othtech.common.blocks.deepseiko.DeepSeikoCasingMeta;
import com.newmaa.othtech.common.blocks.deepseiko.DeepSeikoIcons;
import com.newmaa.othtech.common.blocks.deepseiko.TEDeepSeikoHolo;
import com.newmaa.othtech.common.item.itemMisc.ItemDeepSeikoToken;
import com.newmaa.othtech.common.recipemap.Recipemaps;
import com.newmaa.othtech.machine.gui.DeepSeikoGui;
import com.newmaa.othtech.machine.machineclass.DeepSeikoMath;
import com.newmaa.othtech.machine.machineclass.OTHMultiMachineBase;
import com.newmaa.othtech.machine.machineclass.OTHProcessingLogic;
import com.newmaa.othtech.utils.ShapeLoader;

import gregtech.api.enums.NaniteTier;
import gregtech.api.enums.SoundResource;
import gregtech.api.interfaces.IItemContainer;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.ProcessingLogic;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.recipe.check.SimpleCheckRecipeResult;
import gregtech.api.render.TextureFactory;
import gregtech.api.structure.error.StructureError;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTStructureUtility;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.common.gui.modularui.multiblock.base.MTEMultiBlockBaseGui;
import tectech.thing.CustomItemList;

@IMetaTileEntity.SkipGenerateDescription
public class OTEDeepSeiko extends OTHMultiMachineBase<OTEDeepSeiko> implements IConstructable, ISurvivalConstructable {

    public static final long TOKEN_COMPUTE = 100000000L;

    public static final String CH_FIN_TIME = "ds_left_fin";
    public static final String CH_FIN_SPACE = "ds_right_fin";
    public static final String CH_FIN_STAB = "ds_top_fin";

    public static final int FIN_CHANNEL_MAX = 10;

    private int timeTier = 0;

    private int spaceTier = 0;

    private int stabTier = 0;

    private float mSpeedMult = 1.0F;

    private boolean mBecUnlocked = false;

    private int mNaniteTier = 0;

    private boolean mSpeedUnlocked = false;

    public static final int UPGRADE_STAGE_SLOTS = 24;

    private final ItemStackHandler mUpgradeStage = new ItemStackHandler(UPGRADE_STAGE_SLOTS) {

        @Override
        protected void onContentsChanged(int slot) {
            OTEDeepSeiko.this.markDirty();
        }
    };

    public static final int NANITE_PER_TIER = 64;

    public static final int NANITE_TIER_MAX = 10;

    private static final int ULT_CASING_COUNT = 88;

    private static final int ULT_MAGMATTER_COUNT = 1234;

    private static final int ULT_STARGATE_COUNT = 1;

    private static ItemStack sReqBec;

    private static ItemStack sReqNanite;

    private static ItemStack sReqUltCasing;

    private static ItemStack sReqUltMagmatter;

    private static ItemStack sReqUltStargate;

    private static boolean sReqResolved = false;

    private static final Logger LOG = LogManager.getLogger("123Technology/DeepSeiko");

    public static final int HOLO_FRONT_DISTANCE = 6;

    public static final int HOLO_DROP = 4;

    private boolean mHoloPlaced = false;

    private int mHoloX = 0;

    private int mHoloY = 0;

    private int mHoloZ = 0;

    private int mHoloDiag = 0;

    private static final String STRUCTURE_PIECE_MAIN = "main";

    private static IStructureDefinition<OTEDeepSeiko> STRUCTURE_DEFINITION = null;

    private static final int HORIZONTAL_OFFSET = 16;

    private static final int VERTICAL_OFFSET = 10;

    private static final int DEPTH_OFFSET = 0;

    private static final IItemContainer[] TIME_GENS;

    private static final IItemContainer[] SPACE_GENS;

    private static final IItemContainer[] STAB_GENS;

    private static final ITexture CONTROLLER_FRONT_TEXTURE;

    private static final ITexture CONTROLLER_SIDE_TEXTURE;

    private float mBecBaseRate = 0.0F;

    private double mBecRateAccum = 0.0D;

    static {
        TIME_GENS = new IItemContainer[] { CustomItemList.TimeAccelerationFieldGeneratorTier0,
            CustomItemList.TimeAccelerationFieldGeneratorTier1, CustomItemList.TimeAccelerationFieldGeneratorTier2,
            CustomItemList.TimeAccelerationFieldGeneratorTier3, CustomItemList.TimeAccelerationFieldGeneratorTier4,
            CustomItemList.TimeAccelerationFieldGeneratorTier5, CustomItemList.TimeAccelerationFieldGeneratorTier6,
            CustomItemList.TimeAccelerationFieldGeneratorTier7, CustomItemList.TimeAccelerationFieldGeneratorTier8 };
        SPACE_GENS = new IItemContainer[] { CustomItemList.SpacetimeCompressionFieldGeneratorTier0,
            CustomItemList.SpacetimeCompressionFieldGeneratorTier1,
            CustomItemList.SpacetimeCompressionFieldGeneratorTier2,
            CustomItemList.SpacetimeCompressionFieldGeneratorTier3,
            CustomItemList.SpacetimeCompressionFieldGeneratorTier4,
            CustomItemList.SpacetimeCompressionFieldGeneratorTier5,
            CustomItemList.SpacetimeCompressionFieldGeneratorTier6,
            CustomItemList.SpacetimeCompressionFieldGeneratorTier7,
            CustomItemList.SpacetimeCompressionFieldGeneratorTier8 };
        STAB_GENS = new IItemContainer[] { CustomItemList.StabilisationFieldGeneratorTier0,
            CustomItemList.StabilisationFieldGeneratorTier1, CustomItemList.StabilisationFieldGeneratorTier2,
            CustomItemList.StabilisationFieldGeneratorTier3, CustomItemList.StabilisationFieldGeneratorTier4,
            CustomItemList.StabilisationFieldGeneratorTier5, CustomItemList.StabilisationFieldGeneratorTier6,
            CustomItemList.StabilisationFieldGeneratorTier7, CustomItemList.StabilisationFieldGeneratorTier8 };

        CONTROLLER_FRONT_TEXTURE = TextureFactory.builder()
            .addIcon(DeepSeikoIcons.CONTROLLER_FRONT_BASE)
            .extFacing()
            .build();
        CONTROLLER_SIDE_TEXTURE = TextureFactory.of(DeepSeikoIcons.CONTROLLER_SIDE);
        registerFinChannels();
    }

    public OTEDeepSeiko(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public OTEDeepSeiko(String aName) {
        super(aName);
    }

    public void saveNBTData(NBTTagCompound aNBT) {
        super.saveNBTData(aNBT);
        if (this.machineMode == 1 && this.mMaxProgresstime > 0) {
            aNBT.setFloat("dsBecBaseRate", this.mBecBaseRate);
            aNBT.setDouble("dsBecRateAccum", this.mBecRateAccum);
        }
        aNBT.setBoolean("dsBecUnlocked", this.mBecUnlocked);
        aNBT.setInteger("dsNaniteTier", this.mNaniteTier);
        aNBT.setBoolean("dsSpeedUnlocked", this.mSpeedUnlocked);
        aNBT.setTag("dsUpgradeStage", this.mUpgradeStage.serializeNBT());
    }

    public void loadNBTData(NBTTagCompound aNBT) {
        super.loadNBTData(aNBT);
        this.mBecBaseRate = 0.0F;
        this.mBecRateAccum = 0.0D;
        if (this.machineMode == 1 && this.mMaxProgresstime > 0) {
            float baseRate = aNBT.getFloat("dsBecBaseRate");
            double rateAccum = aNBT.getDouble("dsBecRateAccum");
            if (Float.isFinite(baseRate) && baseRate > 0.0F) {
                this.mBecBaseRate = baseRate;
                if (Double.isFinite(rateAccum)) this.mBecRateAccum = rateAccum;
            }
        }
        this.mBecUnlocked = aNBT.getBoolean("dsBecUnlocked");
        this.mNaniteTier = aNBT.getInteger("dsNaniteTier");
        this.mSpeedUnlocked = aNBT.getBoolean("dsSpeedUnlocked");
        if (aNBT.hasKey("dsUpgradeStage")) {
            this.mUpgradeStage.deserializeNBT(aNBT.getCompoundTag("dsUpgradeStage"));
            if (this.mUpgradeStage.getSlots() != UPGRADE_STAGE_SLOTS) {
                this.mUpgradeStage.setSize(UPGRADE_STAGE_SLOTS);
            }
        }

    }

    protected boolean isEnablePerfectOverclock() {
        return false;
    }

    public int getMaxParallelRecipes() {
        return this.getMaxParallel();
    }

    protected float getSpeedBonus() {
        return 1.0F;
    }

    public RecipeMap<?> getRecipeMap() {
        return this.machineMode == 0 ? Recipemaps.DeepSeikoAL : Recipemaps.DeepSeikoBEC;
    }

    public int totalMachineMode() {
        return 2;
    }

    public String getMachineModeName(int mode) {
        return StatCollector.translateToLocal(mode == 0 ? "ote.ds.gui.mode.al" : "ote.ds.gui.mode.bec");
    }

    @Override
    public void setMachineMode(int mode) {
        if (mode < 0 || mode >= totalMachineMode() || mode == machineMode || mMaxProgresstime > 0) return;
        super.setMachineMode(mode);
        if (getBaseMetaTileEntity() != null && getBaseMetaTileEntity().isServerSide()) {

            mProgresstime = 0;
            mBecBaseRate = 0.0F;
            mBecRateAccum = 0.0D;
            if (processingLogic != null) processingLogic.clear();
            getBaseMetaTileEntity().setActive(false);
            getBaseMetaTileEntity().markDirty();
        }
    }

    protected ProcessingLogic createProcessingLogic() {
        return (new OTHProcessingLogic() {

            @NotNull
            public CheckRecipeResult process() {
                if (OTEDeepSeiko.this.machineMode == 1) {

                    this.setOverclock(1.0D, 1.0D);
                } else {

                    this.setOverclock(4.0D, 4.0D);
                }
                this.setEuModifier(
                    (double) Math
                        .max(0.05F, OTEDeepSeiko.this.getRingEuFactor() * OTEDeepSeiko.this.getRingStabEuFactor()));
                return super.process();
            }

            private GTRecipe becRecipe;

            @Override
            public int getDuration() {
                if (OTEDeepSeiko.this.machineMode == 1 && this.becRecipe != null) {

                    int parallel = Math.max(1, this.getCurrentParallels());
                    int ticks = DeepSeikoMath.becDurationTicks(
                        this.becRecipe.mDuration,
                        parallel,
                        OTEDeepSeiko.this.isSpeedUnlocked(),
                        OTEDeepSeiko.this.getTimeLevel(),
                        OTEDeepSeiko.this.getStabLevel(),
                        OTEDeepSeiko.this.getComputeCardMultiplier());

                    return Math.max(20, Math.round(ticks / OTEDeepSeiko.this.getThroughputFactor()));
                }
                return super.getDuration();
            }

            @NotNull
            protected CheckRecipeResult validateRecipe(@NotNull GTRecipe recipe) {
                if (OTEDeepSeiko.this.machineMode == 1) {
                    if (!OTEDeepSeiko.this.isBecUnlocked()) {
                        return SimpleCheckRecipeResult.ofFailure("ds_need_adapter");
                    }
                    if (recipe.mSpecialValue > OTEDeepSeiko.this.getNaniteTier()) {
                        return SimpleCheckRecipeResult.ofFailure("ds_nanite_low");
                    }
                    if (OTEDeepSeiko.this.getComputeCardCoefficientSafe() <= 0.0F) {
                        return SimpleCheckRecipeResult.ofFailure("ds_need_card");
                    }

                    this.becRecipe = recipe;
                    OTEDeepSeiko.this.mBecBaseRate = Math.max(1.0F, OTEDeepSeiko.this.getBecPointsPerTick());
                    OTEDeepSeiko.this.mBecRateAccum = 0.0D;
                    OTEDeepSeiko.this.mSpeedMult = 1.0F;
                    return CheckRecipeResultRegistry.SUCCESSFUL;
                }

                float alSpeed = DeepSeikoMath
                    .alSpeed(OTEDeepSeiko.this.getTimeLevel(), OTEDeepSeiko.this.getStabLevel())
                    * OTEDeepSeiko.this.getThroughputFactor();
                OTEDeepSeiko.this.mSpeedMult = alSpeed;
                this.setSpeedBonus((double) DeepSeikoMath.durationModifier(alSpeed));
                return CheckRecipeResultRegistry.SUCCESSFUL;
            }
        }).setMaxParallelSupplier(this::getTrueParallel);
    }

    @Override
    protected void setProcessingLogicPower(ProcessingLogic logic) {
        if (this.machineMode != 0) {
            super.setProcessingLogicPower(logic);
            return;
        }
        logic.setAvailableVoltage(getMaxInputEu());
        logic.setAvailableAmperage(1);
        logic.setAmperageOC(false);
    }

    @Override
    public boolean onRunningTick(net.minecraft.item.ItemStack aStack) {
        boolean ok = super.onRunningTick(aStack);

        if (this.machineMode == 1 && this.mMaxProgresstime > 0 && getComputeCardCoefficientSafe() <= 0.0F) {
            this.mMaxProgresstime = 0;
            this.mProgresstime = 0;
            this.mEfficiency = 0;
            this.stopMachine(computeCardShutDown());
            return ok;
        }
        if (this.machineMode == 1 && this.mMaxProgresstime > 0 && this.mBecBaseRate <= 0.0F) {
            this.mBecBaseRate = Math.max(1.0F, getBecPointsPerTick());
        }
        if (this.machineMode == 1 && this.mMaxProgresstime > 0 && this.mBecBaseRate > 0.0F && this.mProgresstime > 0) {
            float ratio = getBecCurrentRate() / this.mBecBaseRate;
            ratio = Math.max(0.02F, Math.min(20.0F, ratio));
            this.mBecRateAccum += (ratio - 1.0D);
            int extra = (int) Math.floor(this.mBecRateAccum);
            if (extra != 0) {
                int next = this.mProgresstime + extra;
                if (next >= 0) {
                    this.mProgresstime = Math.min(this.mMaxProgresstime, next);
                    this.mBecRateAccum -= extra;
                }
            }
        }
        return ok;
    }

    public void onPreTick(IGregTechTileEntity aBaseMetaTileEntity, long aTick) {
        super.onPreTick(aBaseMetaTileEntity, aTick);
        if (aBaseMetaTileEntity.isServerSide() && (aTick & 15L) == 0L) {
            this.tickRiceHolo();
        }
    }

    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        this.timeTier = 0;
        this.spaceTier = 0;
        this.stabTier = 0;
        if (this.checkPiece(STRUCTURE_PIECE_MAIN, HORIZONTAL_OFFSET, VERTICAL_OFFSET, DEPTH_OFFSET, errors)) {
            this.repairMachine();
        }
    }

    public void construct(ItemStack stackSize, boolean hintsOnly) {
        this.repairMachine();
        this.buildPiece(STRUCTURE_PIECE_MAIN, stackSize, hintsOnly, HORIZONTAL_OFFSET, VERTICAL_OFFSET, DEPTH_OFFSET);
    }

    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        if (this.mMachine) {
            return -1;
        }
        int realBudget = elementBudget >= 200 ? elementBudget : Math.min(200, elementBudget * 5);
        return this.survivalBuildPiece(
            STRUCTURE_PIECE_MAIN,
            stackSize,
            HORIZONTAL_OFFSET,
            VERTICAL_OFFSET,
            DEPTH_OFFSET,
            realBudget,
            env,
            false,
            true);
    }

    public String[] getStructureDescription(ItemStack stackSize) {
        return new String[] { EnumChatFormatting.AQUA + StatCollector.translateToLocal("otht.con") + ":",
            "§7" + StatCollector.translateToLocal("ote.ds.struct.0"),
            "§7" + StatCollector.translateToLocal("ote.ds.struct.1"),
            "§7" + StatCollector.translateToLocal("ote.ds.struct.2"),
            "§7" + StatCollector.translateToLocal("ote.ds.struct.3"),
            "§7" + StatCollector.translateToLocal("ote.ds.struct.4") };
    }

    public IStructureDefinition<OTEDeepSeiko> getStructureDefinition() {
        if (STRUCTURE_DEFINITION == null) {
            int casingIndex = GTUtility.getCasingTextureIndex(DeepSeikoBlocks.dsCasing, 0);
            STRUCTURE_DEFINITION = StructureDefinition.<OTEDeepSeiko>builder()
                .addShape(
                    STRUCTURE_PIECE_MAIN,
                    ShapeLoader.loadCompressed("/assets/123technology/structures/ote/OTEDeepSeiko_main.shape.gz"))
                .addElement('A', StructureUtility.ofBlock(DeepSeikoBlocks.dsCasing, 0))
                .addElement('L', StructureUtility.ofBlock(DeepSeikoBlocks.dsCasing, 7))
                .addElement('K', StructureUtility.ofBlock(DeepSeikoBlocks.dsCasing, 8))
                .addElement('B', StructureUtility.ofBlock(DeepSeikoBlocks.dsCasing, 2))
                .addElement(
                    'H',
                    GTStructureUtility.buildHatchAdder(OTEDeepSeiko.class)
                        .atLeast(InputBus, OutputBus, InputHatch, OutputHatch, Energy.or(ExoticEnergy))
                        .adder(OTEDeepSeiko::addToMachineList)
                        .hint(1)
                        .casingIndex(casingIndex)
                        .buildAndChain(DeepSeikoBlocks.dsCasing, 0))
                .addElement('C', StructureUtility.ofBlock(DeepSeikoBlocks.dsCasing, 4))
                .addElement(
                    'T',
                    finSlot(
                        CH_FIN_TIME,
                        DeepSeikoCasingMeta.FIN_TIME,
                        TIME_GENS,
                        (t, lvl) -> { t.timeTier = lvl.intValue(); },
                        t -> t.timeTier))
                .addElement(
                    'S',
                    finSlot(
                        CH_FIN_SPACE,
                        DeepSeikoCasingMeta.FIN_SPACE,
                        SPACE_GENS,
                        (t, lvl) -> { t.spaceTier = lvl.intValue(); },
                        t -> t.spaceTier))
                .addElement(
                    'R',
                    finSlot(
                        CH_FIN_STAB,
                        DeepSeikoCasingMeta.FIN_STAB,
                        STAB_GENS,
                        (t, lvl) -> { t.stabTier = lvl.intValue(); },
                        t -> t.stabTier))
                .addElement(
                    'V',
                    StructureUtility.ofChain(
                        StructureUtility.ofBlock(DeepSeikoBlocks.dsCasing, 1),
                        StructureUtility.ofBlock(DeepSeikoBlocks.dsCasing, 6)))
                .addChannel(CH_FIN_TIME, 1, 10)
                .addChannel(CH_FIN_SPACE, 1, 10)
                .addChannel(CH_FIN_STAB, 1, 10)
                .build();
        }

        return STRUCTURE_DEFINITION;
    }

    protected MultiblockTooltipBuilder createTooltip() {
        final MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        tt.addMachineType(EnumChatFormatting.BLUE + StatCollector.translateToLocal("ote.tm.ds.type"))
            .addInfo(StatCollector.translateToLocal("ote.tm.ds.0"))
            .addInfo(StatCollector.translateToLocal("ote.tm.ds.0b"))
            .addInfo(StatCollector.translateToLocal("ote.tm.ds.1"))
            .addInfo(StatCollector.translateToLocal("ote.tm.ds.2"))
            .addInfo(StatCollector.translateToLocal("ote.tm.ds.3"))
            .addInfo(StatCollector.translateToLocal("ote.tm.ds.4"))
            .addInfo(StatCollector.translateToLocal("ote.tm.ds.5"))
            .addInfo(StatCollector.translateToLocal("ote.tm.ds.5b"))
            .addInfo(StatCollector.translateToLocal("ote.tm.ds.perf"))
            .addInfo(StatCollector.translateToLocal("ote.tm.ds.perf2"))
            .addInfo(StatCollector.translateToLocal("ote.tm.ds.6"))
            .addInfo(StatCollector.translateToLocal("ote.tm.ds.7"))
            .addSeparator()
            .addInfo(EnumChatFormatting.RED + "123Technology - The TERMINATOR of BEC && AL. ")
            .beginStructureBlock(33, 23, 60, false)
            .addController(StatCollector.translateToLocal("ote.tm.ds.hint.controller"))
            .addInputBus(StatCollector.translateToLocal("ote.tm.ds.hint.bays"), 1)
            .addOutputBus(StatCollector.translateToLocal("ote.tm.ds.hint.bays"), 1)
            .addInputHatch(StatCollector.translateToLocal("ote.tm.ds.hint.bays"), 1)
            .addOutputHatch(StatCollector.translateToLocal("ote.tm.ds.hint.bays"), 1)
            .addEnergyHatch(StatCollector.translateToLocal("ote.tm.ds.hint.bays"), 1)
            .addStructureInfo("")
            .addStructureInfo(StatCollector.translateToLocal("ote.tm.ds.hint.rings.2"))
            .addStructureInfo(StatCollector.translateToLocal("ote.tm.ds.hint.rings.4"))
            .addStructureInfo(StatCollector.translateToLocal("ote.tm.ds.hint.rings.5"))
            .addStructureInfo(StatCollector.translateToLocal("ote.tm.ds.hint.rings.6"))
            .toolTipFinisher();
        return tt;
    }

    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new OTEDeepSeiko(this.mName);
    }

    public String[] getInfoData() {
        List<String> info = new ArrayList(Arrays.asList(super.getInfoData()));
        if (this.machineMode == 1 && this.mMaxProgresstime > 0) {
            long totalPoints = (long) this.mMaxProgresstime * (long) effectiveBecBaseRate();
            long donePoints = (long) this.mProgresstime * (long) effectiveBecBaseRate();
            long rate = (long) Math.max(1.0F, getBecCurrentRate());
            long leftTicks = (long) Math.max(0, this.mMaxProgresstime - this.mProgresstime);
            long etaSec = leftTicks / 20L;
            info.add(
                EnumChatFormatting.LIGHT_PURPLE + StatCollector.translateToLocal("ote.ds.info.points")
                    + ": "
                    + GTUtility.formatShortenedLong(donePoints)
                    + " / "
                    + GTUtility.formatShortenedLong(totalPoints)
                    + "  §7("
                    + String.format("%.1f", 100.0F * this.mProgresstime / Math.max(1, this.mMaxProgresstime))
                    + "%)");
            info.add(
                EnumChatFormatting.LIGHT_PURPLE + StatCollector.translateToLocal("ote.ds.info.rate")
                    + ": "
                    + GTUtility.formatShortenedLong(rate)
                    + " "
                    + StatCollector.translateToLocal("ote.ds.info.perTick")
                    + "   §7"
                    + StatCollector.translateToLocal("ote.ds.info.eta")
                    + " "
                    + etaSec
                    + " "
                    + StatCollector.translateToLocal("ote.ds.info.seconds"));
        }
        info.add(
            StatCollector.translateToLocal("ote.ds.gui.probe.boost") + ": "
                + EnumChatFormatting.GOLD
                + "×"
                + String.format("%.1f", this.mSpeedMult)
                + (this.isSpeedUnlocked()
                    ? " " + EnumChatFormatting.DARK_GREEN + StatCollector.translateToLocal("ote.ds.gui.probe.ultimate")
                    : ""));
        info.add(
            StatCollector.translateToLocal("ote.ds.gui.probe.rings") + ": "
                + EnumChatFormatting.AQUA
                + this.getTimeLevel()
                + " / "
                + this.getSpaceLevel()
                + " / "
                + this.getStabLevel());
        if (this.isTokenInserted()) {
            info.add(EnumChatFormatting.GOLD + StatCollector.translateToLocal("ote.ds.gui.token"));
        }

        return (String[]) info.toArray(new String[0]);
    }

    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection facing,
        int colorIndex, boolean aActive, boolean aRedstone) {
        return side == facing ? new ITexture[] { CONTROLLER_FRONT_TEXTURE }
            : new ITexture[] { CONTROLLER_SIDE_TEXTURE };
    }

    protected SoundResource getActivitySoundLoop() {
        return SoundResource.TECTECH_MACHINES_NOISE;
    }

    public void setItemNBT(NBTTagCompound aNBT) {
        super.setItemNBT(aNBT);
        aNBT.setBoolean("dsBecUnlocked", this.mBecUnlocked);
        aNBT.setInteger("dsNaniteTier", this.mNaniteTier);
        aNBT.setBoolean("dsSpeedUnlocked", this.mSpeedUnlocked);
        aNBT.setTag("dsUpgradeStage", this.mUpgradeStage.serializeNBT());
    }

    public boolean supportsMachineModeSwitch() {
        return true;
    }

    public int getParallelLevel() {

        int t = this.ringInstalledLimit(this.timeTier);
        int sp = this.ringInstalledLimit(this.spaceTier);
        int st = this.ringInstalledLimit(this.stabTier);
        return Math.max(1, Math.min(9, (t + sp + st) / 3));
    }

    public int getMaxParallel() {
        return DeepSeikoMath.maxParallel(this.getParallelLevel());
    }

    public static float computeCardCoefficient(net.minecraft.item.ItemStack stack) {
        if (stack == null || stack.getItem() == null) return 0.0F;

        if (stack.getItem() == com.newmaa.othtech.common.item.ItemLoader.itemDeepSeikoToken) return 1.0F;
        if (stack.getItem() == com.newmaa.othtech.common.item.ItemLoader.itemComputeCenter) {
            switch (stack.getItemDamage()) {
                case 0:
                    return 0.08F;
                case 1:
                    return 0.16F;
                case 2:
                    return 0.25F;
                default:
                    return 0.0F;
            }
        }
        if (stack.getItem() == com.newmaa.othtech.common.item.ItemLoader.itemNukeThrowable) return 0.0123F;

        if (stack.getItem() == com.newmaa.othtech.common.item.ItemLoader.itemDeepSeikoTokenSilver) return 0.0123F;

        if (isDreamcraftItem(stack, "QuantumCircuit")) return 0.05F;
        if (isDreamcraftItem(stack, "PikoCircuit")) return 0.025F;
        if (isDreamcraftItem(stack, "PlanckCircuit")) return 0.10F;

        if (sameStackAs(stack, gregtech.api.enums.ItemList.Circuit_Quantumprocessor)
            || sameStackAs(stack, gregtech.api.enums.ItemList.Circuit_Quantumcomputer)
            || sameStackAs(stack, gregtech.api.enums.ItemList.Circuit_Quantummainframe)) return 0.05F;
        return 0.0F;
    }

    private static boolean isDreamcraftItem(net.minecraft.item.ItemStack stack, String name) {
        cpw.mods.fml.common.registry.GameRegistry.UniqueIdentifier id = cpw.mods.fml.common.registry.GameRegistry
            .findUniqueIdentifierFor(stack.getItem());
        return id != null && "dreamcraft".equals(id.modId) && name.equals(id.name);
    }

    private static boolean sameStackAs(net.minecraft.item.ItemStack stack, gregtech.api.enums.ItemList ref) {
        if (ref == null || !ref.hasBeenSet()) return false;
        net.minecraft.item.ItemStack expected = ref.get(1);
        return expected != null && stack.getItem() == expected.getItem()
            && stack.getItemDamage() == expected.getItemDamage();
    }

    public float getComputeCardCoefficientSafe() {
        return computeCardCoefficient(getControllerSlot());
    }

    public static gregtech.api.util.shutdown.ShutDownReason computeCardShutDown() {
        return gregtech.api.util.shutdown.ShutDownReasonRegistry
            .outOfStuff(StatCollector.translateToLocal("ote.ds.lang.computeCard"), 1);
    }

    public float effectiveBecBaseRate() {
        return this.mBecBaseRate > 0.0F ? this.mBecBaseRate : Math.max(1.0F, getBecPointsPerTick());
    }

    public long getProgressPointScaled() {
        if (this.mMaxProgresstime <= 0) return 0L;

        return (long) this.mProgresstime * (long) effectiveBecBaseRate();
    }

    public long getProgressPointTotal() {
        if (this.mMaxProgresstime <= 0) return 0L;
        return (long) this.mMaxProgresstime * (long) effectiveBecBaseRate();
    }

    public float getBecCurrentRate() {
        if (this.machineMode == 0) return 0.0F;
        return getBecPointsPerTick();
    }

    public float getBecPointsPerTick() {
        if (this.machineMode == 0) return 0.0F;
        return DeepSeikoMath
            .becPointsPerTick(isSpeedUnlocked(), getTimeLevel(), getStabLevel(), getComputeCardMultiplier())
            * getThroughputFactor();
    }

    public float getComputeCardMultiplier() {

        if (this.isTokenInserted()) return DeepSeikoMath.COMPUTE_MULT_CAP;
        net.minecraft.item.ItemStack card = getControllerSlot();
        float coef = computeCardCoefficient(card);
        if (coef <= 0.0F) return 1.0F;
        return 1.0F + (float) Math.cbrt(Math.max(1, card.stackSize)) * coef;
    }

    private static int installedLevel(int channelLevel) {
        return Math.max(1, Math.min(DeepSeikoMath.RING_LEVEL_MAX, channelLevel - 1));
    }

    private int ringInstalledLimit(int channelLevel) {
        return this.isTokenInserted() ? DeepSeikoMath.RING_LEVEL_MAX : installedLevel(channelLevel);
    }

    public int getTimeLevel() {
        return installedLevel(this.timeTier);
    }

    public int getSpaceLevel() {
        return installedLevel(this.spaceTier);
    }

    public int getStabLevel() {
        return installedLevel(this.stabTier);
    }

    public int getModeId() {
        return this.machineMode;
    }

    public float getRingStabSpeedFactor() {
        return DeepSeikoMath.ringStabSpeedFactor(getStabLevel());
    }

    public float getRingStabEuFactor() {
        return DeepSeikoMath.ringStabEuFactor(getStabLevel());
    }

    public float getRingSpeedFactor() {
        return DeepSeikoMath.ringSpeedFactor(this.getTimeLevel());
    }

    public float getRingEuFactor() {
        return DeepSeikoMath.ringEuFactor(this.getSpaceLevel());
    }

    public float getEuFactor() {
        return Math.max(0.05F, getRingEuFactor() * getRingStabEuFactor());
    }

    public float getRingWearFactor() {
        return DeepSeikoMath.ringWearFactor(this.getStabLevel());
    }

    public int getTimeLimit() {
        return this.ringInstalledLimit(this.timeTier);
    }

    public int getSpaceLimit() {
        return this.ringInstalledLimit(this.spaceTier);
    }

    public int getStabLimit() {
        return this.ringInstalledLimit(this.stabTier);
    }

    public boolean isTokenInserted() {
        ItemStack stack = this.getControllerSlot();
        return stack != null && stack.getItem() instanceof ItemDeepSeikoToken;
    }

    private static ItemStack lookup(String modid, String name, int meta, int size) {
        Item item = null;
        Object obj = Item.itemRegistry.getObject(modid + ":" + name);
        if (obj instanceof Item) {
            Item found = (Item) obj;
            item = found;
        } else {
            Object blockObj = Block.blockRegistry.getObject(modid + ":" + name);
            if (blockObj instanceof Block) {
                Block block = (Block) blockObj;
                item = Item.getItemFromBlock(block);
            }
        }

        return item == null ? null : new ItemStack(item, size, meta);
    }

    private static void resolveRequirements() {
        if (sReqResolved) return;
        sReqResolved = true;
        sReqBec = new ItemStack(DeepSeikoBlocks.dsCasing, 4, 6);
        sReqNanite = null;

        for (NaniteTier tier : NaniteTier.values()) {
            ItemStack ref;
            try {
                ref = tier.getStack();
            } catch (Throwable ignored) {
                continue;
            }
            if (!GTUtility.isStackInvalid(ref)) {
                sReqNanite = GTUtility.copyAmount(64, ref);
                break;
            }
        }

        sReqUltCasing = lookup("GoodGenerator", "componentAssemblylineCasing", 12, 88);
        sReqUltMagmatter = lookup("gregtech", "gt.metaitem.03", 4143, 1234);
        sReqUltStargate = lookup("dreamcraft", "StargateShieldingFoil", 0, 1);
        LOG.info(
            "[DeepSeiko] Resolved upgrade requirements: bec=" + sReqBec
                + " nanite="
                + sReqNanite
                + " ultCasing="
                + sReqUltCasing
                + " ultMagmatter="
                + sReqUltMagmatter
                + " ultStargate="
                + sReqUltStargate);
    }

    private int countInStage(ItemStack want) {
        if (want == null) {
            return 0;
        } else {
            int total = 0;

            for (int i = 0; i < this.mUpgradeStage.getSlots(); ++i) {
                ItemStack stack = this.mUpgradeStage.getStackInSlot(i);
                if (stack != null && stack.getItem() == want.getItem()
                    && stack.getItemDamage() == want.getItemDamage()) {
                    total += stack.stackSize;
                }
            }

            return total;
        }
    }

    private int countInStageTier(int tier) {
        int total = 0;

        for (int i = 0; i < this.mUpgradeStage.getSlots(); ++i) {
            ItemStack stack = this.mUpgradeStage.getStackInSlot(i);
            if (stack != null && naniteTierOf(stack) == tier) {
                total += stack.stackSize;
            }
        }

        return total;
    }

    public static int naniteTierOf(ItemStack stack) {
        if (GTUtility.isStackInvalid(stack)) return 0;
        for (NaniteTier tier : NaniteTier.values()) {
            ItemStack ref;
            try {
                ref = tier.getStack();
            } catch (Throwable ignored) {
                continue;
            }
            if (!GTUtility.isStackInvalid(ref) && GTUtility.areStacksEqual(ref, stack, true)) {
                return tier.getTier();
            }
        }
        return 0;
    }

    public static ItemStack naniteRefForTier(int tier) {
        for (NaniteTier t : NaniteTier.values()) {
            if (t.getTier() != tier) continue;
            ItemStack ref;
            try {
                ref = t.getStack();
            } catch (Throwable ignored) {
                return null;
            }
            if (!GTUtility.isStackInvalid(ref)) {
                return GTUtility.copyAmount(1, ref);
            }
        }
        return null;
    }

    public static int getUltCasingCount() {
        return 88;
    }

    public static int getUltMagmatterCount() {
        return 1234;
    }

    public static int getUltStargateCount() {
        return 1;
    }

    public static ItemStack[] getNaniteRefsByTier() {
        ItemStack[] refs = new ItemStack[10];

        for (int tier = 1; tier <= 10; ++tier) {
            refs[tier - 1] = naniteRefForTier(tier);
        }

        return refs;
    }

    public int fillUpgradeStage(EntityPlayer player) {
        if (player != null && player.inventory != null) {
            resolveRequirements();
            int moved = 0;
            if (!this.isBecUnlocked()) {
                moved += this.pullIntoStage(player, sReqBec, 4);
            }

            if (!this.isTokenInserted() && this.mNaniteTier < 10) {
                moved += this.pullIntoStageTier(player, this.mNaniteTier + 1, 64);
            }

            if (!this.isSpeedUnlocked()) {
                moved += this.pullIntoStage(player, sReqUltCasing, 88);
                moved += this.pullIntoStage(player, sReqUltMagmatter, 1234);
                moved += this.pullIntoStage(player, sReqUltStargate, 1);
            }

            if (moved > 0) {
                this.markDirty();
            }

            return moved;
        } else {
            return 0;
        }
    }

    private int pullIntoStage(EntityPlayer player, ItemStack want, int target) {
        if (want == null) {
            return 0;
        } else {
            int need = target - this.countInStage(want);
            if (need <= 0) {
                return 0;
            } else {
                int moved = 0;

                for (int i = 0; i < player.inventory.getSizeInventory() && moved < need; ++i) {
                    ItemStack stack = player.inventory.getStackInSlot(i);
                    if (stack != null && stack.getItem() == want.getItem()
                        && stack.getItemDamage() == want.getItemDamage()) {
                        int take = Math.min(need - moved, stack.stackSize);
                        int accepted = this.addToStage(stack, take);
                        if (accepted <= 0) {
                            break;
                        }

                        player.inventory.decrStackSize(i, accepted);
                        moved += accepted;
                    }
                }

                return moved;
            }
        }
    }

    private int pullIntoStageTier(EntityPlayer player, int tier, int target) {
        int need = target - this.countInStageTier(tier);
        if (need <= 0) {
            return 0;
        } else {
            int moved = 0;

            for (int i = 0; i < player.inventory.getSizeInventory() && moved < need; ++i) {
                ItemStack stack = player.inventory.getStackInSlot(i);
                if (stack != null && naniteTierOf(stack) == tier) {
                    int take = Math.min(need - moved, stack.stackSize);
                    int accepted = this.addToStage(stack, take);
                    if (accepted <= 0) {
                        break;
                    }

                    player.inventory.decrStackSize(i, accepted);
                    moved += accepted;
                }
            }

            return moved;
        }
    }

    private int addToStage(ItemStack source, int amount) {
        int left = amount;

        int i;
        for (i = 0; i < this.mUpgradeStage.getSlots() && left > 0; ++i) {
            ItemStack cur = this.mUpgradeStage.getStackInSlot(i);
            if (cur != null && cur.getItem() == source.getItem() && cur.getItemDamage() == source.getItemDamage()) {
                int room = 64 - cur.stackSize;
                if (room > 0) {
                    int add = Math.min(room, left);
                    ItemStack copy = cur.copy();
                    copy.stackSize += add;
                    this.mUpgradeStage.setStackInSlot(i, copy);
                    left -= add;
                }
            }
        }

        for (i = 0; i < this.mUpgradeStage.getSlots() && left > 0; ++i) {
            if (this.mUpgradeStage.getStackInSlot(i) == null) {
                int add = Math.min(64, left);
                ItemStack copy = source.copy();
                copy.stackSize = add;
                this.mUpgradeStage.setStackInSlot(i, copy);
                left -= add;
            }
        }

        return amount - left;
    }

    private void takeFromStage(ItemStack want, int amount) {
        if (want != null) {
            int left = amount;

            for (int i = 0; i < this.mUpgradeStage.getSlots() && left > 0; ++i) {
                ItemStack stack = this.mUpgradeStage.getStackInSlot(i);
                if (stack != null && stack.getItem() == want.getItem()
                    && stack.getItemDamage() == want.getItemDamage()) {
                    int take = Math.min(left, stack.stackSize);
                    ItemStack leftOver = stack.copy();
                    leftOver.stackSize -= take;
                    this.mUpgradeStage.setStackInSlot(i, leftOver.stackSize <= 0 ? null : leftOver);
                    left -= take;
                }
            }

            this.markDirty();
        }
    }

    public ItemStackHandler getUpgradeStage() {
        return this.mUpgradeStage;
    }

    public boolean isSilverTokenInserted() {
        net.minecraft.item.ItemStack stack = getControllerSlot();
        return stack != null && stack.getItem() == com.newmaa.othtech.common.item.ItemLoader.itemDeepSeikoTokenSilver;
    }

    public boolean isBecUnlocked() {
        return this.mBecUnlocked || this.isTokenInserted();
    }

    public int getNaniteTier() {
        if (isSilverTokenInserted()) return 1;
        if (this.isTokenInserted()) return NANITE_TIER_MAX;
        return this.mNaniteTier;
    }

    public boolean isSpeedUnlocked() {
        return this.mSpeedUnlocked || this.isTokenInserted();
    }

    public int getUpgradeSteps() {
        int steps = 0;
        if (this.isBecUnlocked()) steps++;
        if (this.getNaniteTier() >= NANITE_TIER_MAX) steps++;
        if (this.isSpeedUnlocked()) steps++;
        return steps;
    }

    public float getThroughputFactor() {
        return DeepSeikoMath.upgradeThroughput(this.getUpgradeSteps());
    }

    public boolean tryUpgradeBec() {
        if (this.machineMode == 0) return false;
        resolveRequirements();
        if (this.isBecUnlocked()) {
            return false;
        } else if (this.countInStage(sReqBec) < 4) {
            return false;
        } else {
            this.takeFromStage(sReqBec, 4);
            this.mBecUnlocked = true;
            return true;
        }
    }

    public boolean tryUpgradeNanite() {
        if (this.machineMode == 0) return false;
        resolveRequirements();
        if (!this.isTokenInserted() && this.mNaniteTier < 10) {
            if (!this.isBecUnlocked()) {
                return false;
            } else {
                int wantTier = this.mNaniteTier + 1;
                if (this.countInStageTier(wantTier) < 64) {
                    return false;
                } else {
                    this.takeFromStageNanite(wantTier, 64);
                    ++this.mNaniteTier;
                    return true;
                }
            }
        } else {
            return false;
        }
    }

    private void takeFromStageNanite(int tier, int amount) {
        int left = amount;

        for (int i = 0; i < this.mUpgradeStage.getSlots() && left > 0; ++i) {
            ItemStack stack = this.mUpgradeStage.getStackInSlot(i);
            if (stack != null && naniteTierOf(stack) == tier) {
                int take = Math.min(left, stack.stackSize);
                ItemStack leftOver = stack.copy();
                leftOver.stackSize -= take;
                this.mUpgradeStage.setStackInSlot(i, leftOver.stackSize <= 0 ? null : leftOver);
                left -= take;
            }
        }

        this.markDirty();
    }

    public boolean tryUpgradeUltimate() {
        if (this.machineMode == 0) return false;
        resolveRequirements();
        if (this.isSpeedUnlocked()) {
            return false;
        } else if (this.isBecUnlocked() && this.getNaniteTier() >= 10) {
            if (sReqUltCasing != null && sReqUltMagmatter != null && sReqUltStargate != null) {
                if (this.countInStage(sReqUltCasing) < 88) {
                    return false;
                } else if (this.countInStage(sReqUltMagmatter) < 1234) {
                    return false;
                } else if (this.countInStage(sReqUltStargate) < 1) {
                    return false;
                } else {
                    this.takeFromStage(sReqUltCasing, 88);
                    this.takeFromStage(sReqUltMagmatter, 1234);
                    this.takeFromStage(sReqUltStargate, 1);
                    this.mSpeedUnlocked = true;
                    return true;
                }
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    public static ItemStack[] getUpgradeRequirements() {
        resolveRequirements();
        return new ItemStack[] { sReqBec, sReqNanite, sReqUltCasing, sReqUltMagmatter, sReqUltStargate };
    }

    private void tickRiceHolo() {
        IGregTechTileEntity base = this.getBaseMetaTileEntity();
        if (base != null) {
            World world = base.getWorld();
            if (world != null && !world.isRemote) {
                if (!this.mMachine) {
                    this.diag(
                        "holo idle: structure not formed yet (controller " + base
                            .getXCoord() + "," + base.getYCoord() + "," + base.getZCoord() + ")");
                    this.clearRiceHolo();
                } else {
                    ForgeDirection front = base.getFrontFacing();
                    int holoX = base.getXCoord() + front.offsetX * HOLO_FRONT_DISTANCE;
                    int holoZ = base.getZCoord() + front.offsetZ * HOLO_FRONT_DISTANCE;
                    int baseY = base.getYCoord() + front.offsetY * HOLO_FRONT_DISTANCE;
                    int holoY = front.offsetY == 0 ? baseY - HOLO_DROP : baseY;
                    if (!world.blockExists(holoX, holoY, holoZ)) {
                        this.diag("holo skipped: chunk not loaded at " + holoX + "," + holoY + "," + holoZ);
                    } else {
                        int meta = this.mMaxProgresstime > 0 ? 2 : 1;
                        Block current = world.getBlock(holoX, holoY, holoZ);
                        if (current == DeepSeikoBlocks.dsHolo) {
                            if (world.getBlockMetadata(holoX, holoY, holoZ) != meta) {
                                world.setBlockMetadataWithNotify(holoX, holoY, holoZ, meta, 3);
                            }

                            this.rememberHolo(holoX, holoY, holoZ);
                        } else if (!world.isAirBlock(holoX, holoY, holoZ)) {
                            this.diag(
                                "holo skipped: " + holoX
                                    + ","
                                    + holoY
                                    + ","
                                    + holoZ
                                    + " occupied by "
                                    + current
                                    + " front="
                                    + front);
                        } else {
                            world.setBlock(holoX, holoY, holoZ, DeepSeikoBlocks.dsHolo, meta, 3);
                            TileEntity tile = world.getTileEntity(holoX, holoY, holoZ);
                            if (tile instanceof TEDeepSeikoHolo) {
                                TEDeepSeikoHolo holo = (TEDeepSeikoHolo) tile;
                                holo.setOwner(base.getXCoord(), base.getYCoord(), base.getZCoord());
                                this.rememberHolo(holoX, holoY, holoZ);
                                this.diag(
                                    "holo placed at " + holoX
                                        + ","
                                        + holoY
                                        + ","
                                        + holoZ
                                        + " front="
                                        + front
                                        + " meta="
                                        + meta);
                            } else {
                                this.diag(
                                    "holo placed but TE missing at " + holoX
                                        + ","
                                        + holoY
                                        + ","
                                        + holoZ
                                        + " -> "
                                        + tile);
                            }

                        }
                    }
                }
            }
        }
    }

    private void diag(String message) {
        if (this.mHoloDiag < 3) {
            ++this.mHoloDiag;
            LOG.info(message);
        }
    }

    private void rememberHolo(int x, int y, int z) {
        this.mHoloPlaced = true;
        this.mHoloX = x;
        this.mHoloY = y;
        this.mHoloZ = z;
    }

    private void clearRiceHolo() {
        if (this.mHoloPlaced) {
            this.mHoloPlaced = false;
            IGregTechTileEntity base = this.getBaseMetaTileEntity();
            if (base != null) {
                World world = base.getWorld();
                if (world != null && !world.isRemote) {
                    if (world.getBlock(this.mHoloX, this.mHoloY, this.mHoloZ) == DeepSeikoBlocks.dsHolo) {
                        world.setBlockToAir(this.mHoloX, this.mHoloY, this.mHoloZ);
                    }

                }
            }
        }
    }

    public void onRemoval() {
        super.onRemoval();
        this.clearRiceHolo();
    }

    public boolean isStructureFormed() {
        return this.mMachine;
    }

    public ExtendedFacing getExtendedFacing() {
        ExtendedFacing facing = super.getExtendedFacing();
        if (facing != null) return facing;
        IGregTechTileEntity base = this.getBaseMetaTileEntity();
        return base == null ? ExtendedFacing.DEFAULT : ExtendedFacing.of(base.getFrontFacing());
    }

    private static IStructureElement<OTEDeepSeiko> finSlot(String channel, int finMeta, IItemContainer[] gens,
        java.util.function.BiConsumer<OTEDeepSeiko, Integer> setter,
        java.util.function.ToIntFunction<OTEDeepSeiko> getter) {
        List<Pair<Block, Integer>> reps = new ArrayList<>();

        reps.add(Pair.of(DeepSeikoBlocks.dsCasing, finMeta));

        for (int i = 0; i < gens.length; ++i) {
            ItemStack stack = gens[i].get(1L, new Object[0]);
            if (stack == null || stack.getItem() == null) continue;
            Block block = Block.getBlockFromItem(stack.getItem());
            if (block == null) continue;
            reps.add(Pair.of(block, stack.getItemDamage()));
        }
        IStructureElement<OTEDeepSeiko> tiered = StructureUtility.ofBlocksTiered((block, meta) -> {
            for (int i = 0; i < reps.size(); ++i) {
                Pair<Block, Integer> p = reps.get(i);
                if (p.getLeft() == block && p.getRight() == meta) return Integer.valueOf(i + 1);
            }
            return null;
        }, reps, Integer.valueOf(0), setter, t -> Integer.valueOf(getter.applyAsInt(t)));

        // A casing fallback would let a missing fin pass structure validation.
        return StructureUtility.withChannel(channel, tiered);
    }

    @Override
    public boolean addToMachineList(IGregTechTileEntity tile, int casingIndex) {
        return super.addToMachineList(tile, casingIndex) || addExoticEnergyInputToMachineList(tile, casingIndex);
    }

    @NotNull
    protected MTEMultiBlockBaseGui<?> getGui() {
        return new DeepSeikoGui(this);
    }

    public int getTimeTier() {
        return this.timeTier;
    }

    public int getSpaceTier() {
        return this.spaceTier;
    }

    public int getStabTier() {
        return this.stabTier;
    }

    public float getSpeedMultiplier() {

        if (this.machineMode == 0) {
            return DeepSeikoMath.alSpeed(getTimeLevel(), getStabLevel());
        }
        if (this.isTokenInserted() && this.mSpeedMult <= 1.0F) {
            return DeepSeikoMath.totalSpeed(10000.0F, getTimeLevel(), true);
        }
        return this.mSpeedMult;
    }

    public float getComputeFactor() {

        return this.getComputeCardMultiplier();
    }

    public long getEnergyUsage() {
        return this.getActualEnergyUsage();
    }

    public int getProgressScaled(int scale) {
        return this.mMaxProgresstime <= 0 ? 0
            : (int) ((long) this.mProgresstime * (long) scale / (long) this.mMaxProgresstime);
    }

    private static void registerFinChannels() {
        try {
            registerFinChannel(CH_FIN_TIME, DeepSeikoCasingMeta.FIN_TIME, TIME_GENS);
            registerFinChannel(CH_FIN_SPACE, DeepSeikoCasingMeta.FIN_SPACE, SPACE_GENS);
            registerFinChannel(CH_FIN_STAB, DeepSeikoCasingMeta.FIN_STAB, STAB_GENS);
        } catch (Throwable ignored) {

        }
    }

    private static void registerFinChannel(String channel, int finMeta, IItemContainer[] gens) {
        StructureLibAPI.registerChannelDescription(channel, "123technology", "channels.123technology." + channel);
        StructureLibAPI
            .registerChannelItem(channel, "123technology", 1, new ItemStack(DeepSeikoBlocks.dsCasing, 1, finMeta));
        for (int i = 0; i < gens.length; ++i) {
            ItemStack stack = gens[i].get(1L, new Object[0]);
            if (stack != null) {
                StructureLibAPI.registerChannelItem(channel, "123technology", i + 2, stack);
            }
        }
    }

}
