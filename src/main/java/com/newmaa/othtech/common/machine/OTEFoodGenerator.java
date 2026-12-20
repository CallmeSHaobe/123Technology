package com.newmaa.othtech.common.machine;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.*;
import static gregtech.api.GregTechAPI.*;
import static gregtech.api.enums.HatchElement.*;
import static gregtech.api.enums.Mods.IndustrialCraft2;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.ofCoil;
import static net.minecraft.util.StatCollector.translateToLocal;

import java.util.List;
import java.util.Objects;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.apache.commons.lang3.tuple.Pair;
import org.jetbrains.annotations.NotNull;

import com.google.common.collect.ImmutableList;
import com.gtnewhorizon.structurelib.alignment.constructable.IConstructable;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;
import com.newmaa.othtech.common.machine.machineclass.OTHTTMultiMachineBaseEM;
import com.newmaa.othtech.utils.OTHLocalization;
import com.newmaa.othtech.utils.Utils;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.GregTechAPI;
import gregtech.api.enums.HeatingCoilLevel;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.IIconContainer;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEHatchDynamo;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.render.TextureFactory;
import gregtech.api.structure.error.StructureError;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.common.blocks.BlockCasings1;
import gregtech.common.blocks.BlockCasings2;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;
import squeek.applecore.api.food.FoodValues;
import tectech.thing.metaTileEntity.hatch.MTEHatchDynamoMulti;

@IMetaTileEntity.SkipGenerateDescription
public class OTEFoodGenerator extends OTHTTMultiMachineBaseEM implements IConstructable, ISurvivalConstructable {

    public int valveFood = 0;

    public int casingTier = 1;

    private long tStored;

    private HeatingCoilLevel coilLevel;

    private static final String STRUCTURE_PIECE_MAIN = "main";

    private final int horizontalOffSet = 7;

    private final int verticalOffSet = 12;

    private final int depthOffSet = 0;

    private static IStructureDefinition<OTEFoodGenerator> STRUCTURE_DEFINITION = null;

    private final String[][] shapeMain = com.newmaa.othtech.utils.ShapeLoader
        .loadCompressed("/assets/123technology/structures/ote/OTEFoodGenerator_shapeMain.shape.gz");

    private static IIconContainer ScreenON;

    // ===================== Constructors =====================

    public OTEFoodGenerator(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public OTEFoodGenerator(String aName) {
        super(aName);
    }

    // ===================== NBT =====================

    @Override
    public void saveNBTData(NBTTagCompound aNBT) {
        aNBT.setInteger("valveFood", valveFood);

        super.saveNBTData(aNBT);
    }

    @Override
    public void loadNBTData(final NBTTagCompound aNBT) {
        valveFood = aNBT.getInteger("valveFood");

        super.loadNBTData(aNBT);
    }

    // ===================== Machine Parameters =====================

    public int getMaxParallelRecipes() {
        return 64;
    }

    protected float getSpeedBonus() {
        return 1;
    }

    @Override
    public int getPollutionPerSecond(final ItemStack aStack) {
        return 100000;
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
    public @NotNull CheckRecipeResult checkProcessing_EM() {
        List<ItemStack> inputStacks = getStoredInputs();

        if (inputStacks == null || inputStacks.isEmpty()) {
            return CheckRecipeResultRegistry.NO_RECIPE;
        }

        for (int i = 0; i < inputStacks.size(); i++) {
            ItemStack itemStack = inputStacks.get(i);

            if (itemStack == null || itemStack.stackSize <= 0) {
                inputStacks.set(i, null);
                continue;
            }

            FoodValues foodValues = FoodValues.get(itemStack);
            if (foodValues == null) {
                continue;
            }

            valveFood = (int) Math.min(Math.pow(foodValues.hunger, 2), Integer.MAX_VALUE);

            long generatedEU = (long) ((long) valveFood * getCoilTier() * itemStack.stackSize * casingTier * 2);
            mEUt = (int) Math.min(generatedEU, Integer.MAX_VALUE);
            itemStack.stackSize = 0;
            inputStacks.set(i, null);

            updateSlots();

            break;
        }

        inputStacks.removeIf(item -> item == null || item.stackSize <= 0);

        if (mEUt == 0) {
            return CheckRecipeResultRegistry.NO_RECIPE;
        }

        tStored = mEUt;
        mEfficiency = 10000;
        mMaxProgresstime = 1;
        updateSlots();

        return CheckRecipeResultRegistry.GENERATING;
    }

    @Override
    public boolean onRunningTick(ItemStack stack) {
        if (tStored > 0) {
            // push eu to dynamo
            for (MTEHatchDynamo eDynamo : super.mDynamoHatches) {
                if (eDynamo == null || !eDynamo.isValid()) {
                    continue;
                }
                final long power = eDynamo.maxEUStore() - eDynamo.getEUVar();
                if (tStored >= power) {
                    eDynamo.setEUVar(eDynamo.getEUVar() + power);
                    tStored -= power;
                } else {
                    eDynamo.setEUVar(eDynamo.getEUVar() + tStored);
                    tStored = 0L;
                }
            }

            for (MTEHatchDynamoMulti eDynamo : eDynamoMulti) {
                if (eDynamo == null || !eDynamo.isValid()) {
                    continue;
                }
                final long power = eDynamo.maxEUStore() - eDynamo.getEUVar();
                if (tStored >= power) {
                    eDynamo.setEUVar(eDynamo.getEUVar() + power);
                    tStored -= power;
                } else {
                    eDynamo.setEUVar(eDynamo.getEUVar() + tStored);
                    tStored = 0L;
                }
            }
        }

        return true;
    }

    // ===================== Structure =====================

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        if (!checkPiece(STRUCTURE_PIECE_MAIN, horizontalOffSet, verticalOffSet, depthOffSet, errors)) return;
        repairMachine();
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
        return new String[] { EnumChatFormatting.AQUA + OTHLocalization.text("otht.con") + ":",
            OTHLocalization.text("ote.cm.food.0") + ":", OTHLocalization.text("ote.cm.food.1") };
    }

    @Override
    public IStructureDefinition<OTEFoodGenerator> getStructure_EM() {
        if (STRUCTURE_DEFINITION == null) {
            STRUCTURE_DEFINITION = StructureDefinition.<OTEFoodGenerator>builder()
                .addShape(STRUCTURE_PIECE_MAIN, shapeMain)
                .addElement(
                    'C',
                    buildHatchAdder(OTEFoodGenerator.class)
                        .atLeast(InputBus, OutputBus, InputHatch, OutputHatch, Muffler)
                        .adder(OTEFoodGenerator::addToMachineList)
                        .hint(1)
                        .casingIndex(((BlockCasings2) GregTechAPI.sBlockCasings2).getTextureIndex(0))
                        .buildAndChain(sBlockCasings2, 0))
                .addElement(
                    'A',
                    ofBlock(Objects.requireNonNull(Block.getBlockFromName(IndustrialCraft2.ID + ":blockFenceIron")), 0))
                .addElement(
                    'B',
                    withChannel(
                        "casing",
                        ofBlocksTiered(
                            OTEFoodGenerator::getBlockCasings,
                            ImmutableList.of(
                                Pair.of(sBlockCasings1, 1),
                                Pair.of(sBlockCasings1, 2),
                                Pair.of(sBlockCasings1, 3),
                                Pair.of(sBlockCasings1, 4),
                                Pair.of(sBlockCasings1, 5),
                                Pair.of(sBlockCasings1, 6),
                                Pair.of(sBlockCasings1, 7),
                                Pair.of(sBlockCasings1, 8),
                                Pair.of(sBlockCasings1, 9),
                                Pair.of(sBlockCasingsNH, 10),
                                Pair.of(sBlockCasingsNH, 11),
                                Pair.of(sBlockCasingsNH, 12),
                                Pair.of(sBlockCasingsNH, 13),
                                Pair.of(sBlockCasingsNH, 14)),
                            1,
                            (t, meta) -> t.casingTier = meta,
                            t -> t.casingTier)))
                .addElement('D', ofBlock(sBlockCasings3, 14))
                .addElement(
                    'E',
                    withChannel("coil", ofCoil(OTEFoodGenerator::setCoilLevel, OTEFoodGenerator::getCoilLevel)))
                .addElement(
                    'F',
                    buildHatchAdder(OTEFoodGenerator.class).atLeast(Dynamo)
                        .adder(OTEFoodGenerator::addToMachineList)
                        .hint(2)
                        .casingIndex(((BlockCasings1) GregTechAPI.sBlockCasings1).getTextureIndex(9))
                        .buildAndChain(sBlockCasings2, 0))
                .addElement('G', ofBlock(Blocks.iron_block, 0))
                .addElement('H', ofBlock(Blocks.wool, 15))
                .addElement('I', ofBlock(Blocks.glass, 0))
                .addElement('J', ofBlock(Blocks.obsidian, 0))
                .addElement('K', ofBlock(sBlockMetal8, 8))
                .build();
        }
        return STRUCTURE_DEFINITION;
    }

    // ===================== Tooltip =====================

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        final MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        tt.addMachineType(OTHLocalization.text("ote.tm.food.0"))
            .addInfo(OTHLocalization.text("ote.tm.food.1"))
            .addInfo(OTHLocalization.text("ote.tm.food.2"))
            .addInfo(OTHLocalization.text("ote.tm.food.3"))
            .addInfo(OTHLocalization.text("ote.tm.food.4"))
            .addInfo(OTHLocalization.text("ote.tm.food.5"))
            .addPollutionAmount(100000)
            .addTecTechHatchInfo()
            .addSeparator()
            .addInfo("§a123Technology - FoodGenerator")
            .addController(OTHLocalization.text("ote.tn.food"))
            .beginStructureBlock(15, 15, 20, false)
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
        return new OTEFoodGenerator(this.mName);
    }

    // ===================== Textures =====================

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection facing,
        int colorIndex, boolean aActive, boolean aRedstone) {
        if (side == facing) {
            return new ITexture[] {
                Textures.BlockIcons
                    .getCasingTextureForId(GTUtility.getCasingTextureIndex(GregTechAPI.sBlockCasings2, 0)),
                TextureFactory.builder()
                    .addIcon(ScreenON)
                    .extFacing()
                    .build(),
                TextureFactory.builder()
                    .addIcon(ScreenON)
                    .extFacing()
                    .glow()
                    .build() };
        }
        return new ITexture[] {
            Textures.BlockIcons.getCasingTextureForId(GTUtility.getCasingTextureIndex(GregTechAPI.sBlockCasings2, 0)) };
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister aBlockIconRegister) {
        ScreenON = Textures.BlockIcons.custom("123technology:iconSetOTH/LEEK");
        super.registerIcons(aBlockIconRegister);
    }

    // ===================== Misc =====================

    @Override
    public void getWailaNBTData(EntityPlayerMP player, TileEntity tile, NBTTagCompound tag, World world, int x, int y,
        int z) {
        super.getWailaNBTData(player, tile, tag, world, x, y, z);
        final IGregTechTileEntity tileEntity = getBaseMetaTileEntity();
        if (tileEntity != null) {
            String bonus = GTUtility.formatShortenedLong(mEUt);
            tag.setString("bonus", bonus);
        }
    }

    @Override
    public void getWailaBody(ItemStack itemStack, List<String> currentTip, IWailaDataAccessor accessor,
        IWailaConfigHandler config) {
        super.getWailaBody(itemStack, currentTip, accessor, config);
        final NBTTagCompound tag = accessor.getNBTData();
        currentTip.add(
            translateToLocal("otht.waila.gen") + EnumChatFormatting.RESET
                + ": "
                + EnumChatFormatting.GOLD
                + tag.getString("bonus")
                + EnumChatFormatting.GOLD
                + "EU/t"
                + EnumChatFormatting.RESET);
    }

    public static int getBlockCasings(Block block, int meta) {
        if (block == sBlockCasingsNH) {
            return switch (meta) {
                case 10 -> 10;
                case 11 -> 11;
                case 12 -> 12;
                case 13 -> 13;
                case 14 -> 14;
                default -> 15;
            };
        }
        if (block == sBlockCasings1) {
            return meta + 1;
        }
        return 0;
    }
}
