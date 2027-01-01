package com.newmaa.othtech.common.machine;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.onElementPass;
import static com.newmaa.othtech.utils.OTHChatFormatting.*;
import static gregtech.api.enums.HatchElement.Dynamo;
import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;

import java.util.List;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.util.ForgeDirection;

import org.jetbrains.annotations.NotNull;

import com.gtnewhorizon.structurelib.alignment.constructable.IConstructable;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IItemSource;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.newmaa.othtech.common.machine.machineclass.OTHTTMultiMachineBaseEM;
import com.newmaa.othtech.utils.OTHLocalization;

import gregtech.api.enums.SoundResource;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.SimpleCheckRecipeResult;
import gregtech.api.structure.error.StructureError;
import gregtech.api.util.MultiblockTooltipBuilder;
import tectech.thing.casing.BlockGTCasingsTT;
import tectech.thing.casing.TTCasingsContainer;
import tectech.thing.metaTileEntity.multi.base.TTMultiblockBase;
import tectech.thing.metaTileEntity.multi.base.render.TTRenderedExtendedFacingTexture;

@IMetaTileEntity.SkipGenerateDescription
public class OTEMiniActiveTransformer extends OTHTTMultiMachineBaseEM
    implements IConstructable, ISurvivalConstructable {

    private boolean grace = false;

    private int casingCount = 0;

    private static final IStructureDefinition<OTEMiniActiveTransformer> STRUCTURE_DEFINITION = IStructureDefinition
        .<OTEMiniActiveTransformer>builder()
        .addShape(
            "main",
            com.newmaa.othtech.utils.ShapeLoader
                .loadCompressed("/assets/123technology/structures/ote/OTEMiniActiveTransformer_1.shape.gz"))
        .addElement(
            '1',
            buildHatchAdder(OTEMiniActiveTransformer.class)
                .atLeast(Energy, HatchElement.EnergyMulti, Dynamo, HatchElement.DynamoMulti)
                .casingIndex(BlockGTCasingsTT.textureOffset)
                .hint(1)
                .buildAndChain(onElementPass(t -> t.casingCount++, ofBlock(TTCasingsContainer.sBlockCasingsTT, 0))))
        .build();

    // ===================== Constructors =====================

    public OTEMiniActiveTransformer(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
        eDismantleBoom = true;
    }

    public OTEMiniActiveTransformer(String aName) {
        super(aName);
        eDismantleBoom = true;
    }

    // ===================== Machine Parameters =====================

    @Override
    public boolean isSafeVoidButtonEnabled() {
        return false;
    }

    @Override
    public boolean isPowerPassButtonEnabled() {
        return true;
    }

    @Override
    public boolean isAllowedToWorkButtonEnabled() {
        return true;
    }

    // ===================== Processing Logic =====================

    @Override
    @NotNull
    protected CheckRecipeResult checkProcessing_EM() {
        if (ePowerPass) {
            mEfficiencyIncrease = 10000;
            mMaxProgresstime = 20;
        } else {
            mEfficiencyIncrease = 0;
            mMaxProgresstime = 0;
        }
        eAmpereFlow = 0;
        mEUt = 0;
        return ePowerPass ? SimpleCheckRecipeResult.ofSuccess("routing")
            : SimpleCheckRecipeResult.ofFailure("no_routing");
    }

    @Override
    public boolean onRunningTick(ItemStack aStack) {
        return true;
    }

    @Override
    public void onPreTick(IGregTechTileEntity aBaseMetaTileEntity, long aTick) {
        if ((aTick & 31) == 31) {
            ePowerPass = aBaseMetaTileEntity.isAllowedToWork();
        }
    }

    @Override
    public void onFirstTick_EM(IGregTechTileEntity aBaseMetaTileEntity) {
        if (!mMachine) {
            aBaseMetaTileEntity.disableWorking();
        }
    }

    // ===================== Structure =====================

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        repairMachine();
        casingCount = 0;
        if (!checkPiece("main", 0, 1, 0, errors)) return;
        if (checkPiece("main", 0, 1, 0, errors) && casingCount >= 0) {
            grace = true;
        } else if (grace) {
            grace = false;
        }
        return;
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        repairMachine();
        buildPiece("main", stackSize, hintsOnly, 0, 1, 0);

    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, IItemSource source, EntityPlayerMP actor) {
        if (mMachine) return -1;
        return survivalBuildPiece("main", stackSize, 0, 1, 0, elementBudget, source, actor, false, true);
    }

    @Override
    public String[] getStructureDescription(ItemStack stackSize) {
        return new String[] { AQUA + OTHLocalization.text("otht.con") + ":", OTHLocalization.text("ote.cm.mat.0"), // 1
                                                                                                                   // -
                                                                                                                   // Energy
                                                                                                                   // IO
        };
    }

    @Override
    public IStructureDefinition<OTEMiniActiveTransformer> getStructure_EM() {
        return STRUCTURE_DEFINITION;
    }

    // ===================== Tooltip =====================

    @Override
    public MultiblockTooltipBuilder createTooltip() {
        final MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        tt.addMachineType(OTHLocalization.text("ote.tm.mat.0"))
            .addInfo(OTHLocalization.text("ote.tm.mat.1"))
            .addInfo(OTHLocalization.text("ote.tm.mat.2"))
            .addInfo(OTHLocalization.text("ote.tm.mat.3"))
            .addInfo(OTHLocalization.text("ote.tm.mat.4"))
            .addInfo(RED + BOLD + OTHLocalization.text("ote.tm.mat.5"))
            .addTecTechHatchInfo()
            .addSeparator()
            .addInfo(GREEN + "123Technology - MINI NUKE")
            // .addInfo(translateToLocal("爆炸威力等于安培数"))
            .beginStructureBlock(1, 3, 1, false)
            .addController(OTHLocalization.text("ote.tm.mat.6"))
            .addCasingInfoMin(OTHLocalization.text("ote.tm.mat.7"), 5, false)
            .addEnergyHatch(OTHLocalization.text("ote.tm.mat.8"), 1)
            .addDynamoHatch(OTHLocalization.text("ote.tm.mat.9"), 1)
            .toolTipFinisher();
        return tt;
    }

    // ===================== Standard Overrides =====================

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new OTEMiniActiveTransformer(mName);
    }

    // ===================== Textures =====================

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection facing,
        int colorIndex, boolean aActive, boolean aRedstone) {
        if (side == facing) {
            return new ITexture[] { Textures.BlockIcons.casingTexturePages[BlockGTCasingsTT.texturePage][0],
                new TTRenderedExtendedFacingTexture(aActive ? TTMultiblockBase.ScreenON : TTMultiblockBase.ScreenOFF) };
        }
        return new ITexture[] { Textures.BlockIcons.casingTexturePages[BlockGTCasingsTT.texturePage][0] };
    }

    @Override
    protected SoundResource getActivitySoundLoop() {
        return SoundResource.TECTECH_MACHINES_NOISE;
    }

    // ===================== Misc =====================

    @Override
    public void onRemoval() {
        super.onRemoval();
    }

    @Override
    public boolean doRandomMaintenanceDamage() {
        return true;
    }

    @Override
    public boolean getDefaultHasMaintenanceChecks() {
        return false;
    }
}
