package com.newmaa.othtech.common.machine;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.transpose;
import static com.newmaa.othtech.common.recipemap.Recipemaps.BIN;
import static com.newmaa.othtech.utils.Utils.setStackSize;
import static gregtech.api.GregTechAPI.*;
import static gregtech.api.enums.HatchElement.*;
import static gregtech.api.enums.Mods.AppliedEnergistics2;
import static gregtech.api.recipe.RecipeMaps.recyclerRecipes;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static net.minecraft.util.StatCollector.translateToLocal;
import static tectech.thing.casing.TTCasingsContainer.sBlockCasingsTT;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;

import org.jetbrains.annotations.NotNull;

import com.gtnewhorizon.structurelib.alignment.constructable.IConstructable;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IItemSource;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;
import com.newmaa.othtech.common.machine.gui.OTHPrimaryModeGui;
import com.newmaa.othtech.common.machine.machineclass.OTHMultiMachineBase;
import com.newmaa.othtech.common.machine.machineclass.OTHProcessingLogic;
import com.newmaa.othtech.common.recipemap.Recipemaps;
import com.newmaa.othtech.utils.OTHLocalization;

import bartworks.API.BorosilicateGlass;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.SoundResource;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.IIconContainer;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.ProcessingLogic;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.recipe.check.SimpleCheckRecipeResult;
import gregtech.api.structure.error.StructureError;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.common.blocks.BlockCasings1;
import gregtech.common.blocks.BlockCasings2;
import gregtech.common.blocks.BlockCasings4;
import gregtech.common.gui.modularui.multiblock.base.MTEMultiBlockBaseGui;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;
import tectech.thing.metaTileEntity.multi.base.render.TTRenderedExtendedFacingTexture;

@IMetaTileEntity.SkipGenerateDescription
public class OTELargeBin extends OTHMultiMachineBase<OTELargeBin> implements IConstructable, ISurvivalConstructable {

    private int mode = 0;

    public int mSA = 0;

    public int Tier = 1;

    public static String Tier1 = "Tier1";

    public static String Tier2 = "Tier2";

    public static String Tier3 = "Tier3";

    public static String Tier4 = "Tier4";

    protected static final int[] progressingTick = { 1, 5, 10, 20, 32, 64, 128, 192, 256, 512 };

    protected byte progressingTickIndex = 5;

    private static final IStructureDefinition<OTELargeBin> STRUCTURE_DEFINITION = StructureDefinition
        .<OTELargeBin>builder()
        .addShape(
            Tier1,
            transpose(
                com.newmaa.othtech.utils.ShapeLoader
                    .loadCompressed("/assets/123technology/structures/ote/OTELargeBin_1.shape.gz")))
        .addShape(
            Tier2,
            transpose(
                com.newmaa.othtech.utils.ShapeLoader
                    .loadCompressed("/assets/123technology/structures/ote/OTELargeBin_2.shape.gz")))
        .addShape(
            Tier3,
            transpose(
                com.newmaa.othtech.utils.ShapeLoader
                    .loadCompressed("/assets/123technology/structures/ote/OTELargeBin_3.shape.gz")))
        .addShape(
            Tier4,
            transpose(
                com.newmaa.othtech.utils.ShapeLoader
                    .loadCompressed("/assets/123technology/structures/ote/OTELargeBin_4.shape.gz")))
        .addElement(
            'A',
            buildHatchAdder(OTELargeBin.class).atLeast(InputBus, InputHatch, Energy.or(ExoticEnergy), Dynamo, OutputBus)
                .hint(1)
                .casingIndex(((BlockCasings2) sBlockCasings2).getTextureIndex(0))
                .buildAndChain(sBlockCasings2, 0))
        .addElement(
            'Y',
            buildHatchAdder(OTELargeBin.class).atLeast(InputBus, InputHatch, Energy.or(ExoticEnergy), Dynamo, OutputBus)
                .hint(1)
                .casingIndex(((BlockCasings4) sBlockCasings4).getTextureIndex(2))
                .buildAndChain(sBlockCasings4, 2))
        .addElement(
            'M',
            buildHatchAdder(OTELargeBin.class).atLeast(InputBus, InputHatch, Energy.or(ExoticEnergy), Dynamo, OutputBus)
                .hint(1)
                .casingIndex(((BlockCasings4) sBlockCasings4).getTextureIndex(0))
                .buildAndChain(sBlockCasings4, 0))
        .addElement(
            'N',
            buildHatchAdder(OTELargeBin.class).atLeast(InputBus, InputHatch, Energy.or(ExoticEnergy), Dynamo, OutputBus)
                .hint(1)
                .casingIndex(((BlockCasings1) sBlockCasings1).getTextureIndex(12))
                .buildAndChain(sBlockCasings1, 12))
        .addElement('Z', ofBlock(sBlockCasings3, 10))
        .addElement('X', ofBlock(sBlockCasings2, 0))
        .addElement('P', BorosilicateGlass.ofBoroGlass(3))
        .addElement('E', ofBlock(sBlockCasings10, 8))
        .addElement('C', ofBlock(sBlockCasings1, 14))
        .addElement('1', BorosilicateGlass.ofBoroGlass(9))
        .addElement('D', ofBlock(sBlockCasings10, 6))
        .addElement('F', ofBlock(sBlockCasings9, 1))
        .addElement('G', ofBlock(sBlockCasingsTT, 6))
        .build();

    protected static IIconContainer ScreenOFF;

    protected static IIconContainer ScreenON;

    // ===================== Constructors =====================

    public OTELargeBin(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public OTELargeBin(String aName) {
        super(aName);
    }

    // ===================== NBT =====================

    @Override
    public void saveNBTData(NBTTagCompound aNBT) {
        aNBT.setInteger("mode", this.mode);
        aNBT.setInteger("Tier", this.Tier);
        aNBT.setInteger("MSA", this.mSA);
        aNBT.setByte("progressingTickIndex", progressingTickIndex);
        super.saveNBTData(aNBT);
    }

    @Override
    public void loadNBTData(final NBTTagCompound aNBT) {
        this.mode = aNBT.getInteger("mode");
        mSA = aNBT.getInteger("MSA");
        Tier = Math.max(1, Math.min(4, aNBT.getInteger("Tier")));
        progressingTickIndex = aNBT.getByte("progressingTickIndex");
        super.loadNBTData(aNBT);
    }

    // ===================== Machine Parameters =====================

    @Override
    protected boolean isEnablePerfectOverclock() {
        return mode == 1;
    }

    @Override
    public int getMaxParallelRecipes() {
        return mode == 1 ? (GTUtility.getTier(this.getMaxInputVoltage()) * 2560) : 256;
    }

    @Override
    protected float getSpeedBonus() {
        return 1;
    }

    @Override
    public RecipeMap<?> getRecipeMap() {
        if (mode == 1) return recyclerRecipes;
        if (mode == 2) return Recipemaps.AE2;
        if (mode == 3) return RecipeMaps.neutroniumCompressorRecipes;
        return BIN;
    }

    @NotNull
    @Override
    public Collection<RecipeMap<?>> getAvailableRecipeMaps() {
        return Arrays.asList(recyclerRecipes, Recipemaps.AE2, RecipeMaps.neutroniumCompressorRecipes);
    }

    @Override
    public int getMaxEfficiency(ItemStack aStack) {
        return 10000;
    }

    @Override
    public int getDamageToComponent(ItemStack aStack) {
        return 0;
    }

    @Override
    public boolean isCorrectMachinePart(ItemStack aStack) {
        return true;
    }

    @Override
    public boolean supportsVoidProtection() {
        return true;
    }

    @Override
    public boolean supportsInputSeparation() {
        return true;
    }

    @Override
    public boolean supportsSingleRecipeLocking() {
        return true;
    }

    // ===================== Processing Logic =====================

    @Override
    protected ProcessingLogic createProcessingLogic() {
        return new OTHProcessingLogic() {

            @NotNull
            @Override
            public CheckRecipeResult process() {
                setSpeedBonus(getSpeedBonus());
                setEuModifier(getEuModifier());
                setOverclock(isEnablePerfectOverclock() ? 4 : 2, 4);
                return super.process();
            }
        }.setMaxParallelSupplier(this::getMaxParallelRecipes);
    }

    @Override
    @NotNull
    public CheckRecipeResult checkProcessing() {
        setupProcessingLogic(processingLogic);

        if (mode >= Tier) {
            return SimpleCheckRecipeResult.ofFailure("bin_tier_low");
        }

        if (mode == 3) {
            CheckRecipeResult result = doCheckRecipe();
            result = postCheckRecipe(result, processingLogic);
            updateSlots();
            if (!result.wasSuccessful()) return result;
            mEfficiency = 10000;
            mEfficiencyIncrease = 10000;
            mMaxProgresstime = processingLogic.getDuration();
            mOutputItems = processingLogic.getOutputItems();
            mOutputFluids = processingLogic.getOutputFluids();
            setEnergyUsage(processingLogic);
            return result;
        }

        if (mode == 0) {
            ItemStack[] itemStack = getStoredInputsNoSeparation().toArray(new ItemStack[0]);
            FluidStack[] fluidStack = getStoredFluids().toArray(new FluidStack[0]);
            boolean hasInput = false;
            for (ItemStack item : itemStack) {
                if (item != null && item.stackSize > 0) {
                    hasInput = true;
                    item.stackSize = 0;
                }
            }
            for (FluidStack fluid : fluidStack) {
                if (fluid != null && fluid.amount > 0) {
                    hasInput = true;
                    fluid.amount = 0;
                }
            }
            if (!hasInput) {
                return CheckRecipeResultRegistry.NO_RECIPE;
            }
            mEUt = 0;
            mMaxProgresstime = getBaseProgressingTick();
            mEfficiency = 10000;
            mEfficiencyIncrease = 10000;
            return CheckRecipeResultRegistry.SUCCESSFUL;
        }

        if (mode == 1) {
            ItemStack[] itemStack = getStoredInputsNoSeparation().toArray(new ItemStack[0]);
            boolean hasInput = false;
            for (ItemStack item : itemStack) {
                if (item == null || item.stackSize <= 0) continue;
                hasInput = true;
                int a;
                if (item.stackSize <= getMaxParallelRecipes()) {
                    a = item.stackSize;
                    item.stackSize = 0;
                } else {
                    a = getMaxParallelRecipes();
                    item.stackSize -= a;
                }
                mEUt = 30 * a;
                mOutputItems = new ItemStack[] { setStackSize(ItemList.IC2_Scrap.get(1), (int) Math.floor(a * 0.5)) };
            }
            if (!hasInput) {
                return CheckRecipeResultRegistry.NO_RECIPE;
            }
            mMaxProgresstime = getBaseProgressingTick();
            mEfficiency = 10000;
            mEfficiencyIncrease = 10000;
            return CheckRecipeResultRegistry.SUCCESSFUL;
        }

        if (mode == 2) {
            int baseEut = 120;
            ItemStack[] itemStack = getStoredInputsNoSeparation().toArray(new ItemStack[0]);
            boolean hasInput = false;
            for (ItemStack item : itemStack) {
                if (item == null || item.stackSize <= 0) continue;
                hasInput = true;
                if (item.stackSize >= 256000) {
                    mSA += 256000;
                    item.stackSize -= 256000;
                } else {
                    mSA += item.stackSize;
                    item.stackSize = 0;
                }
                if (mSA >= 256000) {
                    mOutputItems = new ItemStack[] {
                        GTModHandler.getModItem(AppliedEnergistics2.ID, "item.ItemMultiMaterial", 1, 47) };
                    mSA -= 256000;
                }
            }
            if (!hasInput) {
                return CheckRecipeResultRegistry.NO_RECIPE;
            }
            if (getMaxInputEu() <= 0) {
                return CheckRecipeResultRegistry.insufficientPower(120);
            }
            mMaxProgresstime = Math.max(1, getBaseProgressingTick() / (int) (getMaxInputEu() / baseEut));
            mEfficiency = 10000;
            mEfficiencyIncrease = 10000;
            return CheckRecipeResultRegistry.SUCCESSFUL;
        }

        return CheckRecipeResultRegistry.NO_RECIPE;
    }

    @Override
    public boolean onRunningTick(ItemStack aStack) {
        return true;
    }

    // ===================== Structure =====================

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        repairMachine();
        Tier = Math.max(1, Math.min(4, Tier));
        if (Tier == 1 && !checkPiece(Tier1, 2, 3, 1, errors)) return;
        if (Tier == 2 && !checkPiece(Tier2, 4, 9, 2, errors)) return;
        if (Tier == 3 && !checkPiece(Tier3, 7, 18, 3, errors)) return;
        if (Tier == 4 && !checkPiece(Tier4, 9, 27, 1, errors)) return;
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        repairMachine();
        Tier = Math.max(1, Math.min(4, stackSize.stackSize));
        if (Tier == 1) {
            buildPiece(Tier1, stackSize, hintsOnly, 2, 3, 1);
        } else if (Tier == 2) {
            buildPiece(Tier2, stackSize, hintsOnly, 4, 9, 2);
        } else if (Tier == 3) {
            buildPiece(Tier3, stackSize, hintsOnly, 7, 18, 3);
        } else {
            buildPiece(Tier4, stackSize, hintsOnly, 9, 27, 1);
        }
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, IItemSource source, EntityPlayerMP actor) {
        if (mMachine) return -1;
        Tier = Math.max(1, Math.min(4, stackSize.stackSize));
        return Tier == 1 ? survivalBuildPiece(Tier1, stackSize, 2, 3, 1, elementBudget, source, actor, false, true)
            : Tier == 2 ? survivalBuildPiece(Tier2, stackSize, 4, 9, 2, elementBudget, source, actor, false, true)
                : Tier == 3 ? survivalBuildPiece(Tier3, stackSize, 7, 18, 3, elementBudget, source, actor, false, true)
                    : survivalBuildPiece(Tier4, stackSize, 9, 27, 1, elementBudget, source, actor, false, true);
    }

    @Override
    public String[] getStructureDescription(ItemStack stackSize) {
        return new String[] { EnumChatFormatting.AQUA + OTHLocalization.text("otht.con") + ":",
            OTHLocalization.text("ote.cm.bin.0"),
            // Power Casing
        };
    }

    @Override
    public IStructureDefinition<OTELargeBin> getStructureDefinition() {
        return STRUCTURE_DEFINITION;
    }

    // ===================== Tooltip =====================

    @Override
    public MultiblockTooltipBuilder createTooltip() {
        final MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        tt.addMachineType(OTHLocalization.text("ote.tm.bin.0"))
            .addInfo(OTHLocalization.text("ote.tm.bin.1"))
            .addInfo(OTHLocalization.text("ote.tm.bin.2"))
            .addInfo(OTHLocalization.text("ote.tm.bin.3"))
            .addInfo(OTHLocalization.text("ote.tm.bin.4"))
            .addInfo(OTHLocalization.text("ote.tm.bin.5"))
            .addInfo(OTHLocalization.text("ote.tm.bin.6"))
            .addTecTechHatchInfo()
            .addSeparator()
            .addInfo("§a123Technology - JUST A WASTE BIN")
            .beginVariableStructureBlock(5, 19, 5, 31, 5, 19, false)
            .addController(OTHLocalization.text("ote.tm.bin.12"))
            .addCasingInfoMin(OTHLocalization.text("ote.tm.bin.13"), 5, false)
            .addEnergyHatch(OTHLocalization.text("ote.tm.bin.14"), 1)
            .toolTipFinisher();
        return tt;
    }

    // ===================== Standard Overrides =====================

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new OTELargeBin(mName);
    }

    // ===================== Textures =====================

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection facing,
        int colorIndex, boolean aActive, boolean aRedstone) {
        if (side == facing) {
            return new ITexture[] {
                Textures.BlockIcons.getCasingTextureForId(GTUtility.getCasingTextureIndex(sBlockCasings2, 0)),
                new TTRenderedExtendedFacingTexture(aActive ? ScreenON : ScreenOFF) };
        }
        return new ITexture[] {
            Textures.BlockIcons.getCasingTextureForId(GTUtility.getCasingTextureIndex(sBlockCasings2, 0)) };
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister aBlockIconRegister) {
        ScreenOFF = Textures.BlockIcons.custom("iconsets/EM_CONTROLLER");
        ScreenON = Textures.BlockIcons.custom("iconsets/EM_CONTROLLER_ACTIVE");
        super.registerIcons(aBlockIconRegister);
    }

    @Override
    protected SoundResource getActivitySoundLoop() {
        return SoundResource.TECTECH_MACHINES_NOISE;
    }

    // ===================== Misc =====================

    @Override
    public void getWailaNBTData(EntityPlayerMP player, TileEntity tile, NBTTagCompound tag, World world, int x, int y,
        int z) {
        super.getWailaNBTData(player, tile, tag, world, x, y, z);
        final IGregTechTileEntity tileEntity = getBaseMetaTileEntity();
        if (tileEntity != null) {
            String Mode = GTUtility.formatShortenedLong(this.mode);
            tag.setString("Mode", Mode);
            tag.setLong("MM", mSA);
            tag.setInteger("Tier", Tier);
        }
    }

    @Override
    public void getWailaBody(ItemStack itemStack, List<String> currentTip, IWailaDataAccessor accessor,
        IWailaConfigHandler config) {
        super.getWailaBody(itemStack, currentTip, accessor, config);
        final NBTTagCompound tag = accessor.getNBTData();
        currentTip.add(
            translateToLocal("otht.waila.mode") + EnumChatFormatting.RESET
                + ": "
                + EnumChatFormatting.GOLD
                + tag.getString("Mode")
                + EnumChatFormatting.RESET);
        currentTip.add(
            translateToLocal("otht.waila.bin.input") + EnumChatFormatting.RESET
                + ": "
                + EnumChatFormatting.GOLD
                + tag.getLong("MM")
                + EnumChatFormatting.RESET);
        currentTip.add(
            translateToLocal("otht.waila.tier") + EnumChatFormatting.RESET
                + ": "
                + EnumChatFormatting.GOLD
                + tag.getLong("Tier")
                + EnumChatFormatting.RESET);
    }

    @Override
    public void onRemoval() {
        super.onRemoval();
    }

    @Override
    protected @NotNull MTEMultiBlockBaseGui<?> getGui() {
        return new OTHPrimaryModeGui<>(
            this,
            "large_bin",
            4,
            () -> mode,
            this::cyclePrimaryMode,
            index -> "ote.tm.bin.mode." + index);
    }

    private void cyclePrimaryMode() {
        IGregTechTileEntity base = getBaseMetaTileEntity();
        if (base == null || !base.isServerSide()) return;
        mode = (mode + 1) % 4;
        setSingleRecipeCheck(null);
        scheduleRecipeCheckImmediate();
        base.markDirty();
    }

    protected int getBaseProgressingTick() {
        return progressingTick[progressingTickIndex];
    }

    @Override
    public boolean onWireCutterRightClick(ForgeDirection side, ForgeDirection wrenchingSide, EntityPlayer aPlayer,
        float aX, float aY, float aZ, ItemStack aTool) {
        if (getBaseMetaTileEntity().isServerSide()) {
            this.progressingTickIndex = (byte) ((this.progressingTickIndex + 1) % 10);
            aPlayer
                .addChatMessage(new ChatComponentTranslation("ote.bin.chat.processing_time", getBaseProgressingTick()));

            return true;
        }
        return false;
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
