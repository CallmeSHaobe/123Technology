package com.newmaa.othtech.common.machine;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.withChannel;
import static com.newmaa.othtech.utils.OTHChatFormatting.*;
import static gregtech.api.GregTechAPI.*;
import static gregtech.api.GregTechAPI.sBlockCasings8;
import static gregtech.api.enums.HatchElement.*;
import static gregtech.api.enums.Textures.BlockIcons.*;
import static gregtech.api.util.GTStructureUtility.*;
import static net.minecraft.util.StatCollector.translateToLocal;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.jetbrains.annotations.NotNull;

import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;
import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.common.machine.gui.OTHPrimaryModeGui;
import com.newmaa.othtech.common.machine.machineclass.OTHMultiMachineBase;
import com.newmaa.othtech.common.machine.machineclass.OTHProcessingLogic;
import com.newmaa.othtech.utils.OTHLocalization;
import com.newmaa.othtech.utils.Utils;

import bartworks.API.BorosilicateGlass;
import gregtech.api.enums.HeatingCoilLevel;
import gregtech.api.enums.Materials;
import gregtech.api.enums.SoundResource;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.ProcessingLogic;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.recipe.check.SimpleCheckRecipeResult;
import gregtech.api.render.TextureFactory;
import gregtech.api.structure.error.StructureError;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.common.gui.modularui.multiblock.base.MTEMultiBlockBaseGui;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;

@IMetaTileEntity.SkipGenerateDescription
public class OTELaoBaChemicalReactor extends OTHMultiMachineBase<OTELaoBaChemicalReactor> {

    private boolean isUnlocked = false;

    private byte mode = 0;

    public byte glassTier = 0;

    private HeatingCoilLevel coilLevel;

    private static final String STRUCTURE_PIECE_MAIN = "main";

    private final int horizontalOffSet = 3;

    private final int verticalOffSet = 12;

    private final int depthOffSet = 0;

    private static IStructureDefinition<OTELaoBaChemicalReactor> STRUCTURE_DEFINITION = null;

    // Structured by LyeeR
    private final String[][] shapeMain = com.newmaa.othtech.utils.ShapeLoader
        .loadCompressed("/assets/123technology/structures/ote/OTELaoBaChemicalReactor_shapeMain.shape.gz");

    private static ITexture CASING_TEXTURE = null;

    private static final int CASING_TEXTURE_ID = 182;

    // ===================== Constructors =====================

    public OTELaoBaChemicalReactor(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public OTELaoBaChemicalReactor(String aName) {
        super(aName);
    }

    // ===================== NBT =====================

    @Override
    public void saveNBTData(NBTTagCompound aNBT) {
        super.saveNBTData(aNBT);
        aNBT.setBoolean("isUnlocked", isUnlocked);
        aNBT.setByte("glassTier", glassTier);
        aNBT.setByte("mode", mode);
    }

    @Override
    public void loadNBTData(final NBTTagCompound aNBT) {
        super.loadNBTData(aNBT);
        isUnlocked = aNBT.getBoolean("isUnlocked");
        glassTier = aNBT.getByte("glassTier");
        mode = aNBT.getByte("mode");
    }

    // ===================== Machine Parameters =====================

    @Override
    protected boolean isEnablePerfectOverclock() {
        if (mode == 0 && !isUnlocked) {
            return false;
        } else {
            return true;
        }
    }

    public int getMaxParallelRecipes() {
        if (mode == 0 && !isUnlocked) {
            return 16;
        } else {
            return Integer.MAX_VALUE;
        }
    }

    protected float getSpeedBonus() {
        if (mode == 1) {
            return Math.max(0.1F, 1 - getCoilTier() * 0.1F);
        } else {
            return Math.max(0.1F, 1 - getCoilTier() * 0.15F);
        }
    }

    @Override
    public RecipeMap<?> getRecipeMap() {
        if (this.mode == 0) return RecipeMaps.chemicalPlantRecipes;
        return RecipeMaps.multiblockChemicalReactorRecipes;
    }

    @NotNull
    @Override
    public Collection<RecipeMap<?>> getAvailableRecipeMaps() {
        return Arrays.asList(RecipeMaps.chemicalPlantRecipes, RecipeMaps.multiblockChemicalReactorRecipes);
    }

    public HeatingCoilLevel getCoilLevel() {
        return this.coilLevel;
    }

    public void setCoilLevel(HeatingCoilLevel coilLevel) {
        this.coilLevel = coilLevel;
    }

    public int getCoilTier() {
        return Utils.getCoilTier(coilLevel);
    }

    // ===================== Processing Logic =====================

    @Override
    protected ProcessingLogic createProcessingLogic() {

        return new OTHProcessingLogic() {

            @NotNull
            @Override
            public CheckRecipeResult process() {
                setSpeedBonus(getSpeedBonus());
                setOverclock(isEnablePerfectOverclock() ? 4 : 2, 4);
                return super.process();
            }

            @NotNull
            @Override
            protected CheckRecipeResult validateRecipe(@NotNull GTRecipe recipe) {
                if (mode == 0 && recipe.mSpecialValue > glassTier) {
                    return SimpleCheckRecipeResult.ofFailure("glassErr");
                }
                return CheckRecipeResultRegistry.SUCCESSFUL;
            }

        }.setMaxParallelSupplier(this::getMaxParallelRecipes);
    }

    @NotNull
    @Override
    public CheckRecipeResult checkProcessing() {
        updatetier();
        return super.checkProcessing();
    }

    // ===================== Structure =====================

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        updatetier();
        repairMachine();
        coilLevel = HeatingCoilLevel.None;
        glassTier = 0;
        if (!checkPiece(STRUCTURE_PIECE_MAIN, horizontalOffSet, verticalOffSet, depthOffSet, errors)) return;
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

    @Override
    public String[] getStructureDescription(ItemStack stackSize) {
        return new String[] { AQUA + OTHLocalization.text("otht.con") + ":", OTHLocalization.text("ote.cm.chem.0") };
    }

    @Override
    public IStructureDefinition<OTELaoBaChemicalReactor> getStructureDefinition() {
        if (STRUCTURE_DEFINITION == null) {
            STRUCTURE_DEFINITION = StructureDefinition.<OTELaoBaChemicalReactor>builder()
                .addShape(STRUCTURE_PIECE_MAIN, shapeMain)
                .addElement(
                    'A',
                    withChannel(
                        "glass",
                        BorosilicateGlass.ofBoroGlass(
                            (byte) 0,
                            (byte) 1,
                            Byte.MAX_VALUE,
                            (te, t) -> te.glassTier = t,
                            te -> te.glassTier)))
                .addElement('B', ofBlock(sBlockCasings1, 6))
                .addElement('C', ofBlock(sBlockCasings4, 12))
                .addElement('E', ofBlock(sBlockCasings8, 1))
                .addElement('G', ofFrame(Materials.Iridium))
                .addElement(
                    'D',
                    withChannel(
                        "coil",
                        ofCoil(OTELaoBaChemicalReactor::setCoilLevel, OTELaoBaChemicalReactor::getCoilLevel)))
                .addElement(
                    'F',
                    buildHatchAdder(OTELaoBaChemicalReactor.class)
                        .atLeast(Energy.or(ExoticEnergy), InputBus, OutputBus, InputHatch, OutputHatch)
                        .adder(OTELaoBaChemicalReactor::addToMachineList)
                        .hint(1)
                        .casingIndex(CASING_TEXTURE_ID)
                        .buildAndChain(sBlockCasings8, 6))
                .build();
        }
        return STRUCTURE_DEFINITION;
    }

    @Override
    public boolean addToMachineList(IGregTechTileEntity aTileEntity, int aBaseCasingIndex) {
        return super.addToMachineList(aTileEntity, aBaseCasingIndex)
            || addExoticEnergyInputToMachineList(aTileEntity, aBaseCasingIndex);
    }

    // ===================== Tooltip =====================

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        final MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        tt.addMachineType(YELLOW + BOLD + OTHLocalization.text("ote.tm.chem.0"))
            .addInfo(OTHLocalization.text("ote.tm.chem.2"))
            .addInfo(OTHLocalization.text("ote.tm.chem.3"))
            .addInfo(OTHLocalization.text("ote.tm.chem.4"))
            .addInfo(OTHLocalization.text("ote.tm.chem.7"))
            .addTecTechHatchInfo()
            .addSeparator()
            .addInfo(YELLOW + "123Technology - LaoBa Chemical Reactor")
            .addController(OTHLocalization.text("ote.tn.chem"))
            .beginStructureBlock(7, 13, 7, false)
            .addInputBus(OTHLocalization.text("oth.hint.any_input_bus"), 1)
            .addOutputBus(OTHLocalization.text("oth.hint.any_output_bus"), 1)
            .addInputHatch(OTHLocalization.text("oth.hint.any_input_hatch"), 1)
            .addOutputHatch(OTHLocalization.text("oth.hint.any_output_hatch"), 1)
            .addEnergyHatch(OTHLocalization.text("oth.hint.any_energy_hatch"), 1)
            .toolTipFinisher();
        return tt;
    }

    // ===================== Standard Overrides =====================

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new OTELaoBaChemicalReactor(this.mName);
    }

    // ===================== Textures =====================

    @Override
    public ITexture[] getTexture(final IGregTechTileEntity baseMetaTileEntity, final ForgeDirection sideDirection,
        final ForgeDirection facing, final int aColorIndex, final boolean active, final boolean aRedstone) {

        if (CASING_TEXTURE == null) {
            CASING_TEXTURE = Textures.BlockIcons
                .getCasingTextureForId(GTUtility.getCasingTextureIndex(sBlockCasings8, 6));
        }
        if (sideDirection == facing) {
            if (active) return new ITexture[] { CASING_TEXTURE, TextureFactory.builder()
                .addIcon(OVERLAY_FRONT_ASSEMBLY_LINE_ACTIVE)
                .extFacing()
                .build(),
                TextureFactory.builder()
                    .addIcon(OVERLAY_FRONT_ASSEMBLY_LINE_ACTIVE_GLOW)
                    .extFacing()
                    .build() };
            return new ITexture[] { CASING_TEXTURE, TextureFactory.builder()
                .addIcon(OVERLAY_FRONT_ASSEMBLY_LINE)
                .extFacing()
                .build(),
                TextureFactory.builder()
                    .addIcon(OVERLAY_FRONT_ASSEMBLY_LINE_GLOW)
                    .extFacing()
                    .glow()
                    .build() };
        }
        return new ITexture[] { CASING_TEXTURE };
    }

    @Override
    protected SoundResource getProcessStartSound() {
        return SoundResource.GT_MACHINES_DISTILLERY_LOOP;
    }

    // ===================== Misc =====================

    protected void updatetier() {
        ItemStack aGuiStack = this.getControllerSlot();
        isUnlocked = aGuiStack != null
            && GTUtility.areStacksEqual(aGuiStack, GTModHandler.getModItem(OTHTechnology.MODID, "MetaItemOTH", 1, 0));
    }

    @Override
    public void getWailaNBTData(EntityPlayerMP player, TileEntity tile, NBTTagCompound tag, World world, int x, int y,
        int z) {
        super.getWailaNBTData(player, tile, tag, world, x, y, z);
        final IGregTechTileEntity tileEntity = getBaseMetaTileEntity();
        if (tileEntity != null) {
            tag.setBoolean("123Processing", isUnlocked);
            tag.setInteger("Mode", mode);
        }
    }

    @Override
    public void getWailaBody(ItemStack itemStack, List<String> currentTip, IWailaDataAccessor accessor,
        IWailaConfigHandler config) {
        super.getWailaBody(itemStack, currentTip, accessor, config);
        final NBTTagCompound tag = accessor.getNBTData();
        currentTip.add(
            translateToLocal("otht.waila.123") + EnumChatFormatting.RESET
                + ": "
                + EnumChatFormatting.GOLD
                + tag.getBoolean("123Processing")
                + EnumChatFormatting.RESET);
        currentTip.add(
            translateToLocal("otht.waila.mode") + EnumChatFormatting.RESET
                + ": "
                + EnumChatFormatting.GOLD
                + translateToLocal("ote.tm.chem.mode." + tag.getInteger("Mode"))
                + EnumChatFormatting.RESET);
    }

    @Override
    protected @NotNull MTEMultiBlockBaseGui<?> getGui() {
        return new OTHPrimaryModeGui<>(
            this,
            "laoba",
            2,
            () -> mode,
            this::cyclePrimaryMode,
            index -> "ote.tm.chem.mode." + index);
    }

    private void cyclePrimaryMode() {
        IGregTechTileEntity base = getBaseMetaTileEntity();
        if (base == null || !base.isServerSide()) return;
        mode = (byte) (mode == 0 ? 1 : 0);
        setSingleRecipeCheck(null);
        scheduleRecipeCheckImmediate();
        base.markDirty();
    }
}
