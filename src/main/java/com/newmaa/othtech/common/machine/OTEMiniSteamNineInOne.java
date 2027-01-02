package com.newmaa.othtech.common.machine;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofChain;
import static com.newmaa.othtech.utils.OTHChatFormatting.*;
import static gregtech.api.GregTechAPI.sBlockCasings1;
import static gregtech.api.GregTechAPI.sBlockCasings2;
import static gregtech.api.GregTechAPI.sBlockCasings3;
import static gregtech.api.enums.HatchElement.InputBus;
import static gregtech.api.enums.HatchElement.InputHatch;
import static gregtech.api.enums.HatchElement.Muffler;
import static gregtech.api.enums.HatchElement.OutputBus;
import static gregtech.api.enums.HatchElement.OutputHatch;
import static gregtech.api.enums.ItemList.Circuit_Integrated;
import static gregtech.api.enums.Textures.BlockIcons.MACHINE_BRONZE_SIDE;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTUtility.validMTEList;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;

import org.jetbrains.annotations.NotNull;

import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;
import com.newmaa.othtech.common.machine.gui.OTHPrimaryModeGui;
import com.newmaa.othtech.common.machine.machineclass.OTHSteamMultiBase;
import com.newmaa.othtech.common.recipemap.Recipemaps;
import com.newmaa.othtech.utils.ModsEnum;
import com.newmaa.othtech.utils.OTHLocalization;

import gregtech.api.GregTechAPI;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.Materials;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.ProcessingLogic;
import gregtech.api.metatileentity.implementations.MTEHatch;
import gregtech.api.metatileentity.implementations.MTEHatchInputBus;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.render.TextureFactory;
import gregtech.api.structure.error.StructureError;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.OverclockCalculator;
import gregtech.api.util.ParallelHelper;
import gregtech.common.blocks.BlockCasings1;
import gregtech.common.gui.modularui.multiblock.base.MTEMultiBlockBaseGui;
import gregtech.common.tileentities.machines.IDualInputInventoryWithPattern;
import gtPlusPlus.xmod.gregtech.api.metatileentity.implementations.MTEHatchSteamBusInput;
import gtPlusPlus.xmod.gregtech.api.metatileentity.implementations.base.MTEHatchCustomFluidBase;
import gtPlusPlus.xmod.gregtech.common.blocks.textures.TexturesGtBlock;

@IMetaTileEntity.SkipGenerateDescription
public class OTEMiniSteamNineInOne extends OTHSteamMultiBase<OTEMiniSteamNineInOne> implements ISurvivalConstructable {

    private boolean IS_FURNACE_MODE = false;

    private int mCountCasing = 0;

    private static final long RECIPE_EUT = 4;

    protected int mInternalMode = 0;

    private static final int MODE_PUMP = 0;

    private static final int MODE_ALLOY_FURNACE = 1;

    private static final int MODE_EXTRACTOR = 2;

    private static final int MODE_ORE_WASHING = 3;

    private static final int MODE_CRACKING = 4;

    private static final int MODE_HAMMER = 5;

    private static final int MODE_COMPRESSOR = 6;

    private static final int MODE_MIXER = 7;

    private static final int MODE_CENTRIFUGE = 8;

    private static final int[][] MODE_MAP = new int[][] { { 0, 1, 2 }, { 3, 4, 5 }, { 6, 7, 8 } };

    private static final String STRUCTURE_PIECE_MAIN = "main";

    private final int horizontalOffSet = 2;

    private final int verticalOffSet = 1;

    private final int depthOffSet = 0;

    private static IStructureDefinition<OTEMiniSteamNineInOne> STRUCTURE_DEFINITION = null;

    // spotless:off
        private final String[][] shapeMain = com.newmaa.othtech.utils.ShapeLoader.loadCompressed("/assets/123technology/structures/ote/OTEMiniSteamNineInOne_shapeMain.shape.gz");

    // ===================== Constructors =====================

    public OTEMiniSteamNineInOne(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public OTEMiniSteamNineInOne(String aName) {
        super(aName);
    }

    // ===================== NBT =====================

    @Override
    public void saveNBTData(NBTTagCompound aNBT) {
        super.saveNBTData(aNBT);
        aNBT.setInteger("mInternalMode", mInternalMode);

    }

    @Override
    public void loadNBTData(final NBTTagCompound aNBT) {
        super.loadNBTData(aNBT);
        int savedMode = aNBT.getInteger("mInternalMode");
        this.mInternalMode = savedMode >= 0 && savedMode < MODE_MAP.length ? savedMode : 0;

    }

    // ===================== Machine Parameters =====================

    @Override
    public int getMaxParallelRecipes() {
        return 256;
    }

    protected float getEuModifier() {
        return 1F;
    }

    @Override
    public RecipeMap<?> getRecipeMap() {
        return null;
    }

    private static RecipeMap<?> getRecipeMap(int aMode) {
        if (aMode == MODE_PUMP) {
            return Recipemaps.STEAM_PUMP;
        } else if (aMode == MODE_ALLOY_FURNACE) {
            return RecipeMaps.alloySmelterRecipes;
        } else if (aMode == MODE_EXTRACTOR) {
            return RecipeMaps.extractorRecipes;
        } else if (aMode == MODE_ORE_WASHING) {
            return RecipeMaps.oreWasherRecipes;
        } else if (aMode == MODE_CRACKING) {
            return RecipeMaps.maceratorRecipes;
        } else if (aMode == MODE_HAMMER) {
            return RecipeMaps.hammerRecipes;
        } else if (aMode == MODE_COMPRESSOR) {
            return RecipeMaps.compressorRecipes;
        } else if (aMode == MODE_MIXER) {
            return RecipeMaps.mixerNonCellRecipes;
        } else if (aMode == MODE_CENTRIFUGE) {
            return RecipeMaps.centrifugeNonCellRecipes;
        } else return null;
    }

    @NotNull
    @Override
    public Collection<RecipeMap<?>> getAvailableRecipeMaps() {
        return Arrays.asList(
            Recipemaps.STEAM_PUMP,
            RecipeMaps.alloySmelterRecipes,
            RecipeMaps.extractorRecipes,
            RecipeMaps.oreWasherRecipes,
            RecipeMaps.maceratorRecipes,
            RecipeMaps.hammerRecipes,
            RecipeMaps.compressorRecipes,
            RecipeMaps.mixerNonCellRecipes,
            RecipeMaps.centrifugeNonCellRecipes);
    }

    @Override
    public int getPollutionPerSecond(final ItemStack aStack) {
        return 233;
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

        /* @Override
        public boolean supportsVoidProtection() {
            return true;
        } */
        @Override
        public boolean supportsInputSeparation() {
            return false;
        }

    // ===================== Processing Logic =====================

    @Override
    protected ProcessingLogic createProcessingLogic() {
        return new ProcessingLogic() {

            private ItemStack lastCircuit = null;
            private int cachedGroup = -1;

            private void refreshGroupCache() {
                // The controller has no fixed recipe map; GT cannot spot a group change itself.
                if (cachedGroup == mInternalMode) return;
                cachedGroup = mInternalMode;
                lastCircuit = null;
                lastRecipe = null;
                activeDualInv = null;
                dualInvWithPatternToRecipeCache.clear();
            }

            @Override
            public boolean tryCachePossibleRecipesFromPattern(IDualInputInventoryWithPattern inv) {
                refreshGroupCache();
                return super.tryCachePossibleRecipesFromPattern(inv);
            }

            @NotNull
            @Override
            public CheckRecipeResult process() {
                refreshGroupCache();

                setEuModifier(getEuModifier());
                setSpeedBonus(0.85f);
                return super.process();
            }

            @Nonnull
            @Override
            protected Stream<GTRecipe> findRecipeMatches(@Nullable RecipeMap<?> map) {
                ItemStack circuit = getCircuit(inputItems);
                if (circuit == null) {
                    return Stream.empty();
                }
                if (!GTUtility.areStacksEqual(circuit, lastCircuit)) {
                    lastRecipe = null;
                    lastCircuit = circuit;
                }
                RecipeMap<?> foundMap = getRecipeMap(getCircuitID(circuit));
                if (foundMap == null) {
                    return Stream.empty();
                }
                return super.findRecipeMatches(foundMap);
            }

            @Nonnull
            @Override
            protected CheckRecipeResult validateRecipe(@Nonnull GTRecipe recipe) {
                if (availableVoltage < recipe.mEUt) {
                    return CheckRecipeResultRegistry.insufficientPower(recipe.mEUt);
                }
                if (hasGtnlSteamInput()) {
                    // Preview the actual parallel load before GT consumes inputs, even for ME patterns.
                    OverclockCalculator calculator = createOverclockCalculator(recipe);
                    ParallelHelper preview = createParallelHelper(recipe).setCalculator(calculator)
                        .setItemInputs(inputItems == null ? null : Arrays.stream(inputItems)
                            .filter(Objects::nonNull).toArray(ItemStack[]::new))
                        .setFluidInputs(inputFluids == null ? null : Arrays.stream(inputFluids)
                            .filter(Objects::nonNull).toArray(FluidStack[]::new))
                        .setRecipeLocked(null, false)
                        .setConsumption(false)
                        .setOutputCalculation(false)
                        .build();
                    if (!preview.getResult().wasSuccessful()) return preview.getResult();
                    if (calculator.getConsumption() == Long.MAX_VALUE) return CheckRecipeResultRegistry.POWER_OVERFLOW;
                    if (calculator.getDuration() == Integer.MAX_VALUE) return CheckRecipeResultRegistry.DURATION_OVERFLOW;
                    int efficiency = 10000 - (getIdealStatus() - getRepairStatus()) * 1000;
                    if (!drainGtnlSteam(steamUsage(calculator.getConsumption(), efficiency), false)) {
                        return CheckRecipeResultRegistry.NO_FUEL_FOUND;
                    }
                }
                return CheckRecipeResultRegistry.SUCCESSFUL;
            }

        }.setMaxParallelSupplier(this::getTrueParallel);

    }

    // ===================== Structure =====================

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        if (!checkPiece(STRUCTURE_PIECE_MAIN, horizontalOffSet, verticalOffSet, depthOffSet, errors)) return;
        if (hasSteamInput()) updateHatchTexture();
        checkHasSteamInput(errors);
        checkHasAnyInput(errors);
        checkHasAnyOutput(errors);
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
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
        return new String[] {
            AQUA + OTHLocalization.text("otht.con") + ":", OTHLocalization.text("ote.cm.s9in1.0"),
            LIGHT_PURPLE + OTHLocalization.text("ote.cm.s9in1.1"),
            GOLD + OTHLocalization.text("ote.cm.s9in1.2") };
    }

    @Override
    public IStructureDefinition<OTEMiniSteamNineInOne> getStructureDefinition() {
        if (STRUCTURE_DEFINITION == null) {
            STRUCTURE_DEFINITION = StructureDefinition.<OTEMiniSteamNineInOne>builder()
                .addShape(STRUCTURE_PIECE_MAIN, shapeMain)
                .addElement('A', ofBlock(sBlockCasings2, 0))
                .addElement('B', ofBlock(sBlockCasings2, 2))
                .addElement('C', ofBlock(sBlockCasings2, 3))
                .addElement('D', ofBlock(sBlockCasings2, 12))
                .addElement('E', ofBlock(sBlockCasings2, 13))
                .addElement('F', ofBlock(sBlockCasings3, 13))
                .addElement('G', ofBlock(sBlockCasings1, 10))
                .addElement(
                    'H',
                    ofChain(
                        buildSteamInput(OTEMiniSteamNineInOne.class).casingIndex(10)
                            .hint(1)
                            .build(),
                        buildHatchAdder(OTEMiniSteamNineInOne.class)
                            .atLeast(
                                SteamHatchElement.InputBus_Steam,
                                SteamHatchElement.OutputBus_Steam,
                                InputHatch,
                                InputBus,
                                OutputHatch,
                                OutputBus,
                                Muffler)
                            .casingIndex(10)
                            .hint(1)
                            .buildAndChain(),
                        ofBlock(sBlockCasings1, 10)))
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
            tt.addMachineType(BOLD + OTHLocalization.text("ote.tm.s9in1.0"))
                .addSeparator()
                .addInfo(GRAY + ITALIC + UNDERLINE + OTHLocalization.text("ote.tm.s9in1.1"))
                .addInfo(GRAY + ITALIC + UNDERLINE + OTHLocalization.text("ote.tm.s9in1.2"))
                .addInfo(GRAY + ITALIC + UNDERLINE + OTHLocalization.text("ote.tm.s9in1.3"))
                .addInfo(GRAY + ITALIC + UNDERLINE + OTHLocalization.text("ote.tm.s9in1.4"))
                .addInfo(GRAY + ITALIC + UNDERLINE + OTHLocalization.text("ote.tm.s9in1.5"))
                .addInfo(GRAY + ITALIC + UNDERLINE + OTHLocalization.text("ote.tm.s9in1.6"))
                .addSeparator()
                .addInfo(BOLD + AQUA + OTHLocalization.text("ote.tm.s9in1.7"))
                .addInfo(RED + OTHLocalization.text("ote.tm.s9in1.8"))
                .addInfo(OTHLocalization.format("ote.tm.s9in1.9", RED))
                .addInfo(OTHLocalization.format("ote.tm.s9in1.10", RED))
                .addInfo(OTHLocalization.format("ote.tm.s9in1.11", RED))
                .addInfo(OTHLocalization.text("ote.tm.s9in1.12"))
                .addInfo(OTHLocalization.text("ote.tm.s9in1.13"));
            if (ModsEnum.GTNL.isModLoaded()) tt.addInfo(OTHLocalization.text("ote.tm.s9in1.14"));
            tt.addPollutionAmount(233)
                .addSeparator()
                .addInfo(GREEN + "123Technology - For The Machines of the Past")
                .addController(OTHLocalization.text("ote.tn.s9in1"))
                .beginStructureBlock(5, 3, 3, false)
                .addInputBus(OTHLocalization.text("oth.hint.any_input_bus"), 1)
                .addOutputBus(OTHLocalization.text("oth.hint.any_output_bus"), 1)
                .addInputHatch(OTHLocalization.text("oth.hint.any_input_hatch"), 1)
                .addOutputHatch(OTHLocalization.text("oth.hint.any_output_hatch"), 1)
                .addEnergyHatch(OTHLocalization.text("oth.hint.any_energy_hatch"), 1)
                .addMufflerHatch(OTHLocalization.text("oth.hint.any_muffler_hatch"), 1)
                .toolTipFinisher();
            return tt;
        }

    // ===================== Standard Overrides =====================

        @Override
        public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
            return new OTEMiniSteamNineInOne(this.mName);
        }

    // ===================== Textures =====================

        @Override
        public ITexture[] getTexture(final IGregTechTileEntity baseMetaTileEntity, final ForgeDirection sideDirection,
                                     final ForgeDirection facing, final int aColorIndex, final boolean active, final boolean aRedstone) {

            if (sideDirection == facing) {
                if (active) return new ITexture[] {
                    TextureFactory.of(MACHINE_BRONZE_SIDE),
                    TextureFactory.builder()
                        .addIcon(TexturesGtBlock.Overlay_Machine_Controller_Advanced_Active)
                        .extFacing()
                        .build() };
                return new ITexture[] {
                    TextureFactory.of(MACHINE_BRONZE_SIDE),
                    TextureFactory.builder()
                        .addIcon(TexturesGtBlock.Overlay_Machine_Controller_Advanced)
                        .extFacing()
                        .glow()
                        .build() };
            }
            return new ITexture[] { TextureFactory.of(MACHINE_BRONZE_SIDE) };
        }

    // ===================== Misc =====================

    @Override
    public String getMachineType() {
        return null;
    }

    private ItemStack getCircuit(ItemStack[] t) {
        for (ItemStack j : t) {
            if (j.getItem() == Circuit_Integrated.getItem()) {
                if (j.getItemDamage() >= 20 && j.getItemDamage() <= 22) {
                    return j;
                }
            }
        }
        return null;
    }

    private int getCircuitID(ItemStack circuit) {
        int H = circuit.getItemDamage();
        int T = (H == 20 ? 0 : (H == 21 ? 1 : (H == 22 ? 2 : -1)));
        return MODE_MAP[this.mInternalMode][T];
    }

    @Override
    protected @NotNull MTEMultiBlockBaseGui<?> getGui() {
        return new OTHPrimaryModeGui<>(
            this,
            "steam9",
            MODE_MAP.length,
            this::getPrimaryMode,
            this::cyclePrimaryMode,
            index -> "ote.tm.s9in1.mode." + index);
    }

    private int getPrimaryMode() {
        return mInternalMode;
    }

    private void cyclePrimaryMode() {
        IGregTechTileEntity base = getBaseMetaTileEntity();
        if (base == null || !base.isServerSide()) return;
        mInternalMode = (mInternalMode + 1) % MODE_MAP.length;
        setSingleRecipeCheck(null);
        scheduleRecipeCheckImmediate();
        base.markDirty();
    }

    @Override
    protected ITexture getFrontOverlay() {
        return TextureFactory.builder()
            .addIcon(TexturesGtBlock.Overlay_Machine_Controller_Advanced)
            .extFacing()
            .build();
    }

    @Override
    protected ITexture getFrontOverlayActive() {
        return TextureFactory.builder()
            .addIcon(TexturesGtBlock.Overlay_Machine_Controller_Advanced_Active)
            .extFacing()
            .build();
    }

    @Override
    public int getTierRecipes() {
        return 2;
    }

    @Override
    public void updateSlots() {
        for (MTEHatchCustomFluidBase tHatch : validMTEList(mSteamInputFluids)) tHatch.updateSlots();
        for (MTEHatchSteamBusInput tHatch : validMTEList(mSteamInputs)) tHatch.updateSlots();
        for (MTEHatchInputBus tHatch : validMTEList(mInputBusses)) tHatch.updateSlots();
    }

    protected void updateHatchTexture() {
        for (MTEHatch h : mSteamInputs) h.updateTexture(getCasingTextureID());
        for (MTEHatch h : mInputBusses) h.updateTexture(getCasingTextureID());
        for (MTEHatch h : mSteamOutputs) h.updateTexture(getCasingTextureID());
        for (MTEHatch h : mOutputBusses) h.updateTexture(getCasingTextureID());
        for (MTEHatch h : mSteamInputFluids) h.updateTexture(getCasingTextureID());
    }

    private int getCasingTextureID() {
        return ((BlockCasings1) GregTechAPI.sBlockCasings1).getTextureIndex(10);
    }

     @Override
     public boolean isInputSeparationEnabled() {
        return true;
     }

    @Override
    public boolean getDefaultInputSeparationMode() {
        return true;
    }

    public static void loadRecipes() {
        GTValues.RA.stdBuilder()
            .itemInputsUnsafe(
                GTUtility.getIntegratedCircuit(1)
            )
            .fluidOutputs(
                Materials.Water.getFluid(12300)
            )
            .duration(20)
            .eut(30)
            .addTo(Recipemaps.STEAM_PUMP);
    }
}
//spotless:on
