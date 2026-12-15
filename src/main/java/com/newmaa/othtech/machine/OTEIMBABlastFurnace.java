package com.newmaa.othtech.machine;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.transpose;
import static gregtech.api.enums.HatchElement.*;
import static gregtech.api.enums.Textures.BlockIcons.*;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.ofCoil;
import static net.minecraft.util.StatCollector.translateToLocal;

import java.util.List;

import javax.annotation.Nonnull;

import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.common.util.ForgeDirection;

import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;
import com.newmaa.othtech.machine.machineclass.OTHProcessingLogic;
import com.newmaa.othtech.utils.OTHLocalization;

import gregtech.api.GregTechAPI;
import gregtech.api.enums.HeatingCoilLevel;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.ProcessingLogic;
import gregtech.api.render.TextureFactory;
import gregtech.api.structure.error.StructureError;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.OverclockCalculator;
import gregtech.api.util.ParallelHelper;
import gregtech.common.tileentities.machines.multi.MTEElectricBlastFurnace;

@IMetaTileEntity.SkipGenerateDescription
public class OTEIMBABlastFurnace extends MTEElectricBlastFurnace {

    private int mHeatingCapacity = 0;

    private static final String STRUCTURE_PIECE_MAIN = "main";

    private static final int CASING_INDEX = 11;

    private static final IStructureDefinition<MTEElectricBlastFurnace> STRUCTURE_DEFINITION = StructureDefinition
        .<MTEElectricBlastFurnace>builder()
        .addShape(
            STRUCTURE_PIECE_MAIN,
            transpose(
                com.newmaa.othtech.utils.ShapeLoader
                    .loadCompressed("/assets/123technology/structures/ote/OTEIMBABlastFurnace_1.shape.gz")))
        .addElement(
            't',
            buildHatchAdder(MTEElectricBlastFurnace.class)
                .atLeast(OutputHatch.withAdder((instance, hatchTileEntity, textureIndex) -> {
                    if (instance instanceof OTEIMBABlastFurnace) {
                        OTEIMBABlastFurnace blastFurnace = (OTEIMBABlastFurnace) instance;
                        int hatchCount = blastFurnace.getPollutionOutputHatchCount();
                        if (hatchCount > 0 && hatchTileEntity != null) {
                            return true;
                        }
                    }
                    return false;
                }))
                .casingIndex(CASING_INDEX)
                .hint(1)
                .buildAndChain(GregTechAPI.sBlockCasings1, CASING_INDEX))
        .addElement(
            'm', // 消音舱口
            Muffler.newAny(CASING_INDEX, 2))
        .addElement(
            'C', // 加热线圈
            ofCoil(MTEElectricBlastFurnace::setCoilLevel, MTEElectricBlastFurnace::getCoilLevel))
        .addElement(
            'b', // 输入舱口、输出舱口
            buildHatchAdder(MTEElectricBlastFurnace.class)
                .atLeast(InputHatch, OutputHatch, InputBus, OutputBus, Maintenance)
                .casingIndex(CASING_INDEX)
                .hint(1)
                .buildAndChain(GregTechAPI.sBlockCasings1, CASING_INDEX))
        .build();

    // ===================== Constructors =====================

    public OTEIMBABlastFurnace(int aID, String aName) {
        super(aID, aName, EnumChatFormatting.LIGHT_PURPLE + translateToLocal("ote.tn.imba"));
    }

    public OTEIMBABlastFurnace(String aName) {
        super(aName);
    }

    // ===================== Processing Logic =====================

    @Override
    protected ProcessingLogic createProcessingLogic() {
        return new OTHProcessingLogic() {

            @Nonnull
            @Override
            protected ParallelHelper createParallelHelper(@Nonnull GTRecipe recipe) {
                return new ParallelHelper().setRecipe(recipe)
                    .setItemInputs(inputItems)
                    .setFluidInputs(inputFluids)
                    .setAvailableEUt(Integer.MAX_VALUE)
                    .setMachine(machine, protectItems, protectFluids)
                    .setRecipeLocked(recipeLockableMachine, isRecipeLocked)
                    .setMaxParallel(Integer.MAX_VALUE)
                    .setEUtModifier(0)
                    .enableBatchMode(batchSize)
                    .setConsumption(true)
                    .setOutputCalculation(true);
            }

            @Override
            protected double calculateDuration(@Nonnull GTRecipe recipe, @Nonnull ParallelHelper helper,
                @Nonnull OverclockCalculator calculator) {
                return 10;
            }
        };
    }

    // ===================== Structure =====================

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        this.mHeatingCapacity = 0;
        setCoilLevel(HeatingCoilLevel.None);
        mMufflerHatches.clear();
        if (!checkPiece(STRUCTURE_PIECE_MAIN, 2, 3, 0, errors)) return;
        if (getCoilLevel() == HeatingCoilLevel.None) return;
        if (mMaintenanceHatches.size() != 1) return;
        this.mHeatingCapacity = 20001;
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        buildPiece(STRUCTURE_PIECE_MAIN, stackSize, hintsOnly, 2, 3, 0);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        if (mMachine) return -1;
        return survivalBuildPiece(STRUCTURE_PIECE_MAIN, stackSize, 2, 3, 0, elementBudget, env, false, true);
    }

    @Override
    public String[] getStructureDescription(ItemStack stackSize) {
        return new String[] { EnumChatFormatting.AQUA + OTHLocalization.text("otht.con") + ":",
            EnumChatFormatting.GOLD + OTHLocalization.text("ote.cm.imba.0") };
    }

    @Override
    public IStructureDefinition<MTEElectricBlastFurnace> getStructureDefinition() {
        return STRUCTURE_DEFINITION;
    }

    // ===================== Tooltip =====================

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        tt.addMachineType(OTHLocalization.text("ote.tm.imba.0"))
            .addInfo(OTHLocalization.text("ote.tm.imba.1"))
            .addInfo(OTHLocalization.text("ote.tm.imba.2"))
            .addInfo(OTHLocalization.text("ote.tm.imba.3"))
            .addInfo(OTHLocalization.text("ote.tm.imba.4"))
            .addInfo(OTHLocalization.text("ote.tm.imba.5"))
            .addInfo(OTHLocalization.text("ote.tm.imba.6"))
            .addInfo(OTHLocalization.text("ote.tm.imba.7"))
            .addInfo(OTHLocalization.text("ote.tm.imba.8"))
            .addInfo(OTHLocalization.text("ote.tm.imba.9"))
            .addInfo(OTHLocalization.text("ote.tm.imba.10"))
            .addPollutionAmount(getPollutionPerSecond(null))
            .beginStructureBlock(5, 4, 5, true)
            .addController(OTHLocalization.text("oth.hint.front_bottom"))
            .addCasingInfoRange(OTHLocalization.text("oth.hint.heat_proof_casing"), 0, 15, false)
            .addOtherStructurePart(
                OTHLocalization.text("oth.hint.heating_coils"),
                OTHLocalization.text("oth.hint.two_middle_layers"))
            .addMaintenanceHatch(OTHLocalization.text("oth.hint.any_bottom_casing"), 3)
            .addMufflerHatch(OTHLocalization.text("oth.hint.top_middle"), 2)
            .addInputBus(OTHLocalization.text("oth.hint.any_bottom_casing"), 3)
            .addInputHatch(OTHLocalization.text("oth.hint.any_bottom_casing"), 3)
            .addOutputBus(OTHLocalization.text("oth.hint.any_bottom_casing"), 3)
            .addOutputHatch(OTHLocalization.text("oth.hint.fluid_outputs_bottom"))
            .addOutputHatch(OTHLocalization.text("oth.hint.pollution_gases_top"), 1)
            .addStructureInfo(OTHLocalization.text("oth.hint.pollution_scales_muffler"))
            .addInfo("§7§l" + OTHLocalization.text("oth.tooltip.author") + OTHLocalization.text("ote.tm.imba.12"))
            .addSeparator()
            .addInfo("§4§l123Technology - IMBA")
            .toolTipFinisher();

        return tt;
    }

    // ===================== Standard Overrides =====================

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new OTEIMBABlastFurnace(this.mName);
    }

    // ===================== Textures =====================

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection aFacing,
        int colorIndex, boolean aActive, boolean redstoneLevel) {
        if (side == aFacing) {
            if (aActive) return new ITexture[] { casingTexturePages[0][CASING_INDEX], TextureFactory.builder()
                .addIcon(OVERLAY_FRONT_ELECTRIC_BLAST_FURNACE_ACTIVE)
                .extFacing()
                .build(),
                TextureFactory.builder()
                    .addIcon(OVERLAY_FRONT_ELECTRIC_BLAST_FURNACE_ACTIVE_GLOW)
                    .extFacing()
                    .glow()
                    .build() };
            return new ITexture[] { casingTexturePages[0][CASING_INDEX], TextureFactory.builder()
                .addIcon(OVERLAY_FRONT_ELECTRIC_BLAST_FURNACE)
                .extFacing()
                .build(),
                TextureFactory.builder()
                    .addIcon(OVERLAY_FRONT_ELECTRIC_BLAST_FURNACE_GLOW)
                    .extFacing()
                    .glow()
                    .build() };
        }
        return new ITexture[] { casingTexturePages[0][CASING_INDEX] };
    }

    // ===================== Misc =====================

    @Override
    public boolean drainEnergyInput(long aEUt) {
        return true;
    }

    public int getPollutionOutputHatchCount() {
        return this.mMufflerHatches.size();
    }

    public int getmHeatingCapacity() {
        return mHeatingCapacity;
    }
}
