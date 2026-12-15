package com.newmaa.othtech.machine;

import static com.gtnewhorizon.cropsnh.utility.ModUtils.ModIDs.GregTech;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlockUnlocalizedName;
import static com.newmaa.othtech.utils.ModsEnum.ThaumicBases;
import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.enums.HatchElement.ExoticEnergy;
import static gregtech.api.enums.HatchElement.InputBus;
import static gregtech.api.enums.HatchElement.InputHatch;
import static gregtech.api.enums.HatchElement.OutputBus;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_ASSEMBLY_LINE;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_ASSEMBLY_LINE_ACTIVE;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_ASSEMBLY_LINE_ACTIVE_GLOW;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_ASSEMBLY_LINE_GLOW;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.chainAllGlasses;
import static net.minecraft.util.StatCollector.translateToLocal;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.oredict.OreDictionary;

import org.jetbrains.annotations.NotNull;

import com.cleanroommc.modularui.utils.item.ItemStackHandler;
import com.dreammaster.block.BlockList;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.IStructureElement;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;
import com.newmaa.othtech.Config;
import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.common.blocks.nailong.NailongCasings;
import com.newmaa.othtech.common.materials.AbstractSanctumContent;
import com.newmaa.othtech.common.recipemap.Recipemaps;
import com.newmaa.othtech.machine.gui.OTEAbstractSanctumGui;
import com.newmaa.othtech.machine.machineclass.ForcedCompletionSoundLoop;
import com.newmaa.othtech.machine.machineclass.OTHMultiMachineBase;
import com.newmaa.othtech.machine.machineclass.OTHProcessingLogic;
import com.newmaa.othtech.recipe.RecipesAbstractSanctum;
import com.newmaa.othtech.utils.OTHLocalization;
import com.newmaa.othtech.utils.ShapeLoader;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import fox.spiteful.avaritia.items.LudicrousItems;
import gregtech.api.enums.VoltageIndex;
import gregtech.api.interfaces.IIconContainer;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.ProcessingLogic;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.recipe.check.SingleRecipeCheck;
import gregtech.api.render.TextureFactory;
import gregtech.api.structure.error.StructureError;
import gregtech.api.structure.error.StructureErrors;
import gregtech.api.util.ExoticEnergyInputHelper;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.api.util.GlassTier;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.OverclockCalculator;
import gregtech.api.util.ParallelHelper;
import gregtech.common.gui.modularui.multiblock.base.MTEMultiBlockBaseGui;
import gregtech.common.tileentities.machines.IDualInputInventoryWithPattern;
import tectech.thing.metaTileEntity.hatch.MTEHatchEnergyMulti;
import tectech.thing.metaTileEntity.hatch.MTEHatchEnergyTunnel;
import tectech.thing.metaTileEntity.hatch.MTEHatchWirelessMulti;
import thaumcraft.common.config.ConfigBlocks;
import thaumcraft.common.items.wands.ItemWandCasting;
import vazkii.botania.common.block.ModBlocks;
import vazkii.botania.common.block.ModFluffBlocks;

@IMetaTileEntity.SkipGenerateDescription
public class OTEAbstractSanctum extends OTHMultiMachineBase<OTEAbstractSanctum> {

    private static final String STRUCTURE_PIECE_MAIN = "main";

    private static final String STRUCTURE_RESOURCE = "/assets/123technology/structures/ote/OTEAbstractSanctum_main.shape.gz";

    /** Controller location in StructureLib coordinates: A=column, B=row, C=layer. */
    private static final int CONTROLLER_HORIZONTAL_OFFSET = 20;

    private static final int CONTROLLER_VERTICAL_OFFSET = 22;

    private static final int CONTROLLER_DEPTH_OFFSET = 20;

    private static final int CRAFT_TICKS = 40 * 20;

    private static final int DUPLICATE_TICKS = 64 * 20 / 10;

    private static final int DUPLICATE_BASE_PARALLEL = 64;

    private static final int OGANESSON_PER_RUN = 144;

    private static final int VIRTUAL_UPGRADE_RESOURCE_AMOUNT = 1_000_000;

    private static final int MANA_UPGRADE_SLOT = 0;

    private static final int SALT_UPGRADE_SLOT = 1;

    private static final int BLOOD_UPGRADE_SLOT = 2;

    private static IStructureDefinition<OTEAbstractSanctum> STRUCTURE_DEFINITION;

    private int glassTier = -1;

    private double manaMultiplier = 1.0D;

    private double saltMultiplier = 1.0D;

    private double bloodMultiplier = 1.0D;

    private int overclocksThisCheck;

    private int oganessonParallelThisCheck;

    private FluidStack oganessonThisCheck;

    private final ItemStackHandler upgradeInventory = new UpgradeItemStackHandler();

    private static final String[][] shapeMain = ShapeLoader.loadCompressed(STRUCTURE_RESOURCE);

    private final class UpgradeItemStackHandler extends ItemStackHandler {

        private UpgradeItemStackHandler() {
            super(3);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return isUpgradeItem(slot, stack);
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        protected void onContentsChanged(int slot) {
            invalidateRecipeCosts();
        }

        @Override
        protected void onLoad() {
            for (int slot = 0; slot < getSlots(); slot++) {
                if (!isItemValid(slot, getStackInSlot(slot))) {
                    setStackInSlot(slot, null);
                }
            }
        }
    }

    // ===================== Constructors =====================

    public OTEAbstractSanctum(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
        alwaysMaxParallel = true;
    }

    public OTEAbstractSanctum(String aName) {
        super(aName);
        alwaysMaxParallel = true;
    }

    // ===================== NBT =====================

    @Override
    public void saveNBTData(NBTTagCompound tag) {
        super.saveNBTData(tag);
        saveUpgradeData(tag);
    }

    @Override
    public void setItemNBT(NBTTagCompound tag) {
        super.setItemNBT(tag);
        saveUpgradeData(tag);
    }

    private void saveUpgradeData(NBTTagCompound tag) {
        tag.setBoolean("abstractSanctumScaledLock", true);
        tag.setDouble("manaMultiplier", manaMultiplier);
        tag.setDouble("saltMultiplier", saltMultiplier);
        tag.setDouble("bloodMultiplier", bloodMultiplier);
        tag.setTag("abstractSanctumUpgrades", upgradeInventory.serializeNBT());
    }

    @Override
    public void loadNBTData(NBTTagCompound tag) {
        super.loadNBTData(tag);
        alwaysMaxParallel = true;
        powerPanelMaxParallel = Math.max(1, getMaxParallelRecipes());
        manaMultiplier = clampMultiplier(tag.getDouble("manaMultiplier"));
        saltMultiplier = clampMultiplier(tag.getDouble("saltMultiplier"));
        bloodMultiplier = clampMultiplier(tag.getDouble("bloodMultiplier"));
        if (!tag.getBoolean("abstractSanctumScaledLock") && getSingleRecipeCheck() != null) {
            // Old saves can contain a resolved output or costs from a different multiplier.
            setSingleRecipeCheck(null);
        }
        if (tag.hasKey("abstractSanctumUpgrades")) {
            upgradeInventory.deserializeNBT(tag.getCompoundTag("abstractSanctumUpgrades"));
        }
    }

    // ===================== Machine Parameters =====================

    @Override
    protected boolean isEnablePerfectOverclock() {
        return machineMode == 1;
    }

    @Override
    public int getMaxParallelRecipes() {
        return getMaxParallelForOverclocks(overclocksThisCheck, oganessonThisCheck != null);
    }

    @Override
    protected float getSpeedBonus() {
        if (machineMode != 0) return 1.0F;
        return (float) (1.0D / getAccelerationFactor());
    }

    @Override
    public RecipeMap<?> getRecipeMap() {
        return machineMode == 1 ? Recipemaps.ABSTRACT_SANCTUM_DUPLICATE : Recipemaps.ABSTRACT_SANCTUM_CRAFT;
    }

    @Override
    public Collection<RecipeMap<?>> getAvailableRecipeMaps() {
        return Arrays.asList(Recipemaps.ABSTRACT_SANCTUM_CRAFT, Recipemaps.ABSTRACT_SANCTUM_DUPLICATE);
    }

    @Override
    public int getPollutionPerSecond(ItemStack stack) {
        return 0;
    }

    @Override
    public int totalMachineMode() {
        return 2;
    }

    @Override
    public String getMachineModeName(int mode) {
        return translateToLocal(mode == 1 ? "ote.abstract_sanctum.mode.duplicate" : "ote.abstract_sanctum.mode.craft");
    }

    @Override
    public void setMachineMode(int mode) {
        if (mode < 0 || mode >= totalMachineMode()) return;
        // Do not let an in-flight crafting/duplication operation continue under the other mode.
        if (mode != machineMode && mMaxProgresstime > 0 && mMachine) return;

        int previousMode = machineMode;
        super.setMachineMode(mode);
        if (machineMode != previousMode && getBaseMetaTileEntity() != null && getBaseMetaTileEntity().isServerSide()) {
            mProgresstime = 0;
            mMaxProgresstime = 0;
            if (processingLogic != null) processingLogic.clear();
        }
    }

    // ===================== Processing Logic =====================

    @Override
    protected ProcessingLogic createProcessingLogic() {
        return new OTHProcessingLogic() {

            private boolean useOganesson;
            private final Map<GTRecipe, Integer> runtimeCenters = new IdentityHashMap<>();
            private RecipeMap<?> fallbackMap;
            private final Map<Integer, List<GTRecipe>> fallbackByCircuit = new HashMap<>();

            @Override
            public boolean tryCachePossibleRecipesFromPattern(IDualInputInventoryWithPattern inv) {
                // A shared manual slot and its NBT can change without invalidating the encoded pattern.
                return true;
            }

            @NotNull
            @Override
            public CheckRecipeResult process() {
                isRecipeLocked = machineMode == 0 && !hasAnyUpgradeInstalled() && isRecipeLockingEnabled();
                setSpeedBonus(getSpeedBonus());
                setEuModifier(getEuModifier());
                setOverclock(isEnablePerfectOverclock() ? 4 : 2, 4);
                try {
                    return super.process();
                } finally {
                    runtimeCenters.clear();
                }
            }

            @NotNull
            @Override
            protected Stream<GTRecipe> findRecipeMatches(RecipeMap<?> map) {
                if (map == null || inputItems.length == 0) return Stream.empty();
                int circuits = circuitMask(inputItems);
                if (circuits == 0) return Stream.empty();
                ItemStack[] queryItems = inputItems;
                FluidStack[] queryFluids = inputFluids;
                if (isUpgradeInstalled(SALT_UPGRADE_SLOT)) {
                    queryItems = Arrays.copyOf(inputItems, inputItems.length + 1);
                    queryItems[inputItems.length] = RecipesAbstractSanctum
                        .getWorldSaltStack(VIRTUAL_UPGRADE_RESOURCE_AMOUNT);
                }
                if (isUpgradeInstalled(MANA_UPGRADE_SLOT)) {
                    queryFluids = appendVirtualFluid(
                        queryFluids,
                        AbstractSanctumContent.getManaStack(VIRTUAL_UPGRADE_RESOURCE_AMOUNT));
                }
                if (isUpgradeInstalled(BLOOD_UPGRADE_SLOT)) {
                    queryFluids = appendVirtualFluid(
                        queryFluids,
                        AbstractSanctumContent.getBloodStack(VIRTUAL_UPGRADE_RESOURCE_AMOUNT));
                }

                List<GTRecipe> indexed = map.findRecipeQuery()
                    .caching(recipeCaching)
                    .items(queryItems)
                    .fluids(queryFluids)
                    .specialSlot(specialSlotItem)
                    .cachedRecipe(lastRecipe)
                    .findAll()
                    .filter(this::isRegularRecipe)
                    .collect(java.util.stream.Collectors.toList());
                Stream<GTRecipe> regular = indexed.isEmpty() ? fallbackMatches(map, circuits, queryItems, queryFluids)
                    : indexed.stream();
                if (machineMode == 1) return regular;

                Stream<GTRecipe> runtime = Stream
                    .of(
                        RecipesAbstractSanctum.getDynamicInfusionRuntimeRecipes(),
                        RecipesAbstractSanctum.getWandAugmentationRuntimeRecipes(),
                        RecipesAbstractSanctum.getEnchantmentRuntimeRecipes(),
                        RecipesAbstractSanctum.getAlternativeRuntimeRecipes())
                    .flatMap(Collection::stream)
                    .filter(
                        recipe -> recipe.mEnabled && !recipe.mFakeRecipe
                            && (circuits & circuitMask(recipe.mInputs)) != 0)
                    .map(this::resolveRuntimeRecipe)
                    .filter(Objects::nonNull);
                return Stream.concat(regular, runtime);
            }

            private boolean isRegularRecipe(GTRecipe recipe) {
                if (isRuntimeRecipe(recipe)) return false;
                if (machineMode == 1 && hasIntegratedCircuit(recipe, 24)) {
                    // The sole salt in this recipe is a physical seed, never the waived machine fee.
                    for (ItemStack stack : inputItems) {
                        if (stack != null && stack.stackSize > 0 && RecipesAbstractSanctum.isWorldSalt(stack))
                            return true;
                    }
                    return false;
                }
                return true;
            }

            private Stream<GTRecipe> fallbackMatches(RecipeMap<?> map, int circuits, ItemStack[] items,
                FluidStack[] fluids) {
                if (fallbackMap != map) {
                    fallbackMap = map;
                    fallbackByCircuit.clear();
                    for (GTRecipe recipe : map.getAllRecipes()) {
                        if (isRuntimeRecipe(recipe)) continue;
                        int mask = circuitMask(recipe.mInputs);
                        fallbackByCircuit.computeIfAbsent(mask, ignored -> new ArrayList<>())
                            .add(recipe);
                    }
                }
                // Cache only candidates. Counts, NBT, and upgrade exemptions are resolved against live inputs.
                return fallbackByCircuit.entrySet()
                    .stream()
                    .filter(entry -> (circuits & entry.getKey()) != 0)
                    .flatMap(
                        entry -> entry.getValue()
                            .stream())
                    .filter(recipe -> recipe.mEnabled && !recipe.mFakeRecipe && isRegularRecipe(recipe))
                    .filter(recipe -> recipe.isRecipeInputEqual(false, false, fluids, items));
            }

            private GTRecipe resolveRuntimeRecipe(GTRecipe source) {
                if (source.mInputs == null || source.mInputs.length == 0 || source.mInputs[0] == null) return null;
                if (RecipesAbstractSanctum.isAlternativeRuntimeRecipe(source)) {
                    GTRecipe resolved = scaleRecipeCosts(source);
                    if (reserveInputs(resolved, inputItems, inputFluids, -1, 1) == null) return null;
                    runtimeCenters.put(resolved, -1);
                    return resolved;
                }

                int enchantment = source.getMetadataOrDefault(RecipesAbstractSanctum.INFUSION_ENCHANTMENT_EFFECT, -1);
                var wand = RecipesAbstractSanctum.getWandAugmentation(source);
                var infusion = source.getMetadata(RecipesAbstractSanctum.DYNAMIC_INFUSION_OUTPUT);
                ItemStack template = source.mInputs[0];
                for (int slot = 0; slot < inputItems.length; slot++) {
                    ItemStack actual = inputItems[slot];
                    if (actual == null || actual.stackSize < Math.max(1, template.stackSize)) continue;
                    if (enchantment >= 0) {
                        if (!matchesEnchantmentTool(source, actual)) continue;
                    } else if (wand != null) {
                        if (!(actual.getItem() instanceof ItemWandCasting) || actual.getItem() != template.getItem())
                            continue;
                    } else if (infusion == null || !GTUtility.areStacksEqual(template, actual, true)) continue;

                    // Bind the actual slot and only the amount needed for one operation. Never pass an ME
                    // network's entire simulated stock to a recipe that copies the center stack to its result.
                    ItemStack center = actual.copy();
                    center.stackSize = Math.max(1, template.stackSize);
                    GTRecipe bound = source.copyShallow();
                    bound.mInputs = source.mInputs.clone();
                    bound.mInputs[0] = center;
                    if (bound instanceof GTRecipe.GTRecipe_WithAlt alt && alt.mOreDictAlt != null
                        && alt.mOreDictAlt.length > 0) {
                        alt.mOreDictAlt = alt.mOreDictAlt.clone();
                        alt.mOreDictAlt[0] = new ItemStack[] { center };
                    }
                    GTRecipe resolved = scaleRecipeCosts(bound);
                    if (reserveInputs(resolved, inputItems, inputFluids, slot, 1) == null) continue;
                    ItemStack output;
                    if (enchantment >= 0) {
                        output = enchant(center, enchantment);
                    } else if (wand != null) {
                        output = augmentWand(center, wand);
                    } else {
                        output = infusion.resolve(center.copy());
                    }
                    if (output == null || output.stackSize <= 0) continue;
                    resolved.mCanBeBuffered = false;
                    resolved.isNBTSensitive = true;
                    resolved.mOutputs = new ItemStack[] { output };
                    runtimeCenters.put(resolved, slot);
                    return resolved;
                }
                return null;
            }

            @NotNull
            @Override
            protected ParallelHelper createParallelHelper(@NotNull GTRecipe recipe) {
                Integer center = runtimeCenters.get(recipe);
                boolean single = center != null && center >= 0;
                GTRecipe effectiveRecipe = center == null ? scaleRecipeCosts(recipe) : recipe;
                if (machineMode == 1) effectiveRecipe = hideDuplicateCatalysts(effectiveRecipe);
                useOganesson = !single && oganessonThisCheck != null
                    && !usesOganesson(effectiveRecipe, oganessonThisCheck);
                int overclocks = calculateRecipeOverclocks(effectiveRecipe);
                ParallelHelper helper = super.createParallelHelper(effectiveRecipe)
                    .setMaxParallel(single ? 1 : getMaxParallelForOverclocks(overclocks, useOganesson))
                    .setConsumption(true);
                if (center != null) {
                    if (single) helper.enableBatchMode(1);
                    RuntimeConsumption plan = new RuntimeConsumption(center);
                    helper.setRecipeLocked(null, false)
                        .setMaxParallelCalculator(plan::calculate)
                        .setInputConsumer(plan::consume);
                } else if (isRecipeLocked && getSingleRecipeCheck() == null) {
                    // Keep the registry recipe for GT's save/load identity, but measure actual scaled costs.
                    helper.setRecipeLocked(null, false)
                        .setInputConsumer((effective, count, fluids, items) -> {
                            if (count <= 0) return;
                            if (getSingleRecipeCheck() == null) {
                                var builder = SingleRecipeCheck.builder(getRecipeMap())
                                    .setRecipe(recipe)
                                    .setBefore(items, fluids);
                                effective.consumeInput(1, fluids, items);
                                setSingleRecipeCheck(
                                    builder.setAfter(items, fluids)
                                        .build());
                                count--;
                            }
                            if (count > 0) effective.consumeInput(count, fluids, items);
                        });
                }
                return helper;
            }

            @NotNull
            @Override
            protected CheckRecipeResult onRecipeStart(@NotNull GTRecipe recipe) {
                CheckRecipeResult result = super.onRecipeStart(recipe);
                if (!result.wasSuccessful() || !useOganesson) return result;
                if (depleteInput(oganessonThisCheck, true) && depleteInput(oganessonThisCheck)) {
                    return result;
                }
                OTHTechnology.LOG.warn("AbstractSanctum could not collect the Oganesson parallel surcharge");
                return CheckRecipeResultRegistry.NO_RECIPE;
            }

            private int calculateRecipeOverclocks(GTRecipe recipe) {
                try {
                    OverclockCalculator calculator = createOverclockCalculator(recipe).calculate();
                    return calculator.getPerformedOverclocks();
                } catch (RuntimeException ignored) {
                    return overclocksThisCheck;
                }
            }
        }.setMaxParallelSupplier(this::getTrueParallel);
    }

    @Override
    public gregtech.api.recipe.check.CheckRecipeResult checkProcessing() {
        int energyTier = GTUtility.getTier(getMaxInputVoltage());
        overclocksThisCheck = Math.max(0, energyTier - VoltageIndex.LuV);
        FluidStack oganesson = AbstractSanctumContent.getOganessonStack(OGANESSON_PER_RUN);
        // Simulate the same fluid-input drain used at recipe start; ME pattern buffers are not part of it.
        oganessonThisCheck = oganesson != null && depleteInput(oganesson, true) ? oganesson : null;
        oganessonParallelThisCheck = machineMode == 1 ? DUPLICATE_BASE_PARALLEL : 4;
        alwaysMaxParallel = true;
        powerPanelMaxParallel = Math.max(1, getMaxParallelRecipes());

        gregtech.api.recipe.check.CheckRecipeResult result = super.checkProcessing();
        if (result.wasSuccessful()) {
            mMaxProgresstime = Math.max(1, mMaxProgresstime);
        }
        return result;
    }

    // ===================== Structure =====================

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        readTopGlassTier(aBaseMetaTileEntity);
        if (!checkPiece(
            STRUCTURE_PIECE_MAIN,
            CONTROLLER_HORIZONTAL_OFFSET,
            CONTROLLER_VERTICAL_OFFSET,
            CONTROLLER_DEPTH_OFFSET,
            errors)) return;
        for (Object hatch : getExoticEnergyHatches()) {
            if (!(hatch instanceof IMetaTileEntity meta)) continue;
            if (meta instanceof MTEHatchWirelessMulti) {
                errors.add(StructureErrors.glassTierNotEnough(VoltageIndex.UIV));
                return;
            }
            int requiredGlassTier = requiredGlassTierFor(meta);
            if (requiredGlassTier >= 0 && glassTier < requiredGlassTier) {
                errors.add(StructureErrors.glassTierNotEnough(requiredGlassTier));
                return;
            }
        }
        repairMachine();
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        if (isPreviewWorld()) {
            buildPreviewPieceOnce(stackSize, hintsOnly);
            return;
        }
        repairMachine();
        buildPiece(
            STRUCTURE_PIECE_MAIN,
            stackSize,
            hintsOnly,
            CONTROLLER_HORIZONTAL_OFFSET,
            CONTROLLER_VERTICAL_OFFSET,
            CONTROLLER_DEPTH_OFFSET);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        if (mMachine) return -1;
        if (isPreviewWorld()) {
            buildPreviewPieceOnce(stackSize, false);
            return 0;
        }
        return survivalBuildPiece(
            STRUCTURE_PIECE_MAIN,
            stackSize,
            CONTROLLER_HORIZONTAL_OFFSET,
            CONTROLLER_VERTICAL_OFFSET,
            CONTROLLER_DEPTH_OFFSET,
            Math.max(1, elementBudget),
            env,
            false,
            true);
    }

    @Override
    public IStructureDefinition<OTEAbstractSanctum> getStructureDefinition() {
        if (STRUCTURE_DEFINITION == null) {
            STRUCTURE_DEFINITION = StructureDefinition.<OTEAbstractSanctum>builder()
                .addShape(STRUCTURE_PIECE_MAIN, shapeMain)
                // A：玻璃。
                .addElement(
                    'A',
                    chainAllGlasses(-1, (machine, tier) -> machine.glassTier = tier, machine -> machine.glassTier))
                // B：血腥灵宝块。
                .addElement('B', ofBlock(BlockList.BloodyIchorium.block, 0))
                // C：盖亚之魂块。
                .addElement('C', ofBlock(BlockList.Gaia.block, 0))
                // D-H：神秘时代蜡烛、透明装饰方块与奥术石。
                .addElement('D', ofBlock(ConfigBlocks.blockCandle, 4))
                .addElement('E', ofBlock(ConfigBlocks.blockCosmeticOpaque, 0))
                .addElement('F', ofBlock(ConfigBlocks.blockCosmeticOpaque, 1))
                .addElement('G', ofBlock(ConfigBlocks.blockCosmeticSolid, 6))
                .addElement('H', ofBlock(ConfigBlocks.blockCosmeticSolid, 7))
                // I/J、L、S、T、V：血魔法符文与仪式石。
                .addElement('I', ofBlock(WayofTime.alchemicalWizardry.ModBlocks.bloodRune, 0))
                .addElement('J', ofBlock(WayofTime.alchemicalWizardry.ModBlocks.bloodRune, 4))
                // K：原黄色染色陶瓦位置，替换为黄桃罐头机械方块，不参与仓室替换。
                .addElement('K', ofBlock(NailongCasings.nailongCasing, 1))
                .addElement('L', ofBlock(WayofTime.alchemicalWizardry.ModBlocks.runeOfSelfSacrifice, 0))
                // M-R：原版石英及植物魔法特殊石英。
                .addElement('M', ofBlock(Blocks.quartz_block, 0))
                .addElement('N', ofBlock(ModFluffBlocks.darkQuartzSlab, 0))
                .addElement('O', ofBlock(ModFluffBlocks.sunnyQuartzSlab, 0))
                .addElement('P', ofBlock(ModFluffBlocks.elfQuartz, 0))
                .addElement('Q', ofBlock(ModFluffBlocks.sunnyQuartz, 0))
                .addElement('R', ofBlock(ModFluffBlocks.sunnyQuartz, 1))
                .addElement('S', ofBlock(WayofTime.alchemicalWizardry.ModBlocks.ritualStone, 0))
                .addElement('T', ofBlock(WayofTime.alchemicalWizardry.ModBlocks.runeOfSelfSacrifice, 0))
                // U：原砂岩位置，替换为奈隆机械方块，也允许放置仓室。
                .addElement('U', nailongCasingWithHatches(0))
                .addElement('V', ofBlock(WayofTime.alchemicalWizardry.ModBlocks.speedRune, 0))
                // W：神秘基础学虚空方块。
                .addElement(
                    'W',
                    ThaumicBases.isModLoaded() ? ofBlockUnlocalizedName("thaumicbases", "voidBlock", 0)
                        : ofBlock(Blocks.stone, 0))
                // X/Z：神秘时代魔杖基座和普通基座。
                .addElement('X', ofBlock(ConfigBlocks.blockStoneDevice, 5))
                // Y：原 GT 仓室位置；允许仓室，也可用奈隆机械方块。
                .addElement('Y', nailongCasingWithHatches(0))
                .addElement('Z', ofBlock(ConfigBlocks.blockStoneDevice, 1))
                .build();
        }
        return STRUCTURE_DEFINITION;
    }

    @Override
    public boolean addToMachineList(IGregTechTileEntity aTileEntity, int aBaseCasingIndex) {
        IMetaTileEntity meta = aTileEntity == null ? null : aTileEntity.getMetaTileEntity();
        if (meta instanceof MTEHatchWirelessMulti) return false;
        int requiredGlassTier = requiredGlassTierFor(meta);
        if (requiredGlassTier >= 0 && glassTier < requiredGlassTier) return false;
        return super.addToMachineList(aTileEntity, aBaseCasingIndex);
    }

    // ===================== Tooltip =====================

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        final MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        tt.addMachineType(OTHLocalization.text("ote.abstract_sanctum.tooltip.0"))
            .addInfo(OTHLocalization.text("ote.abstract_sanctum.tooltip.1"))
            .addInfo(OTHLocalization.text("ote.abstract_sanctum.tooltip.2"))
            .addInfo(OTHLocalization.text("ote.abstract_sanctum.tooltip.3"))
            .addInfo(OTHLocalization.text("ote.abstract_sanctum.tooltip.4"))
            .addInfo(OTHLocalization.text("ote.abstract_sanctum.tooltip.5"))
            .addInfo(OTHLocalization.text("ote.abstract_sanctum.tooltip.6"))
            .addInfo(OTHLocalization.text("ote.abstract_sanctum.tooltip.7"))
            .addInfo(OTHLocalization.text("ote.abstract_sanctum.tooltip.8"))
            .addInfo(OTHLocalization.text("ote.abstract_sanctum.tooltip.9"))
            .addInfo(OTHLocalization.text("ote.abstract_sanctum.tooltip.10"))
            .addInfo(OTHLocalization.text("ote.abstract_sanctum.tooltip.11"))
            .addInfo(OTHLocalization.text("ote.abstract_sanctum.tooltip.12"))
            .addInfo(OTHLocalization.text("ote.abstract_sanctum.tooltip.13"))
            .addInfo(OTHLocalization.text("ote.abstract_sanctum.tooltip.14"))
            .addInfo(OTHLocalization.text("ote.abstract_sanctum.tooltip.15"))
            .addInfo(OTHLocalization.text("ote.abstract_sanctum.tooltip.16"))
            .addInfo(OTHLocalization.text("ote.abstract_sanctum.tooltip.17"))
            .addInfo(OTHLocalization.text("ote.abstract_sanctum.tooltip.18"))
            .addInfo(OTHLocalization.text("ote.abstract_sanctum.tooltip.20"))
            .addInfo(OTHLocalization.text("ote.abstract_sanctum.tooltip.21"))
            .addInfo(OTHLocalization.text("ote.abstract_sanctum.tooltip.19"))
            .addSeparator()
            .addInfo("§a123Technology - AbstractSanctum")

            .addController(OTHLocalization.text("ote.tn.abstract_sanctum"))
            .beginStructureBlock(41, 27, 41, false)
            .addInputBus(OTHLocalization.text("oth.hint.input_bus"), 1)
            .addOutputBus(OTHLocalization.text("oth.hint.output_bus"), 1)
            .addInputHatch(OTHLocalization.text("oth.hint.fluid_input_hatch"), 1)
            .addEnergyHatch(OTHLocalization.text("oth.hint.energy_hatch"), 1)
            .toolTipFinisher();
        return tt;
    }

    // ===================== Standard Overrides =====================

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new OTEAbstractSanctum(mName);
    }

    // ===================== Textures =====================

    // Casing meta 0 is opaque, although the shared casing block renders in the translucent pass for its glass variants.
    // Use its atlas icon directly so the controller base and front overlays draw in the same pass, in layer order.
    private static final ITexture CONTROLLER_CASING = TextureFactory.of(new IIconContainer() {

        @Override
        public IIcon getIcon() {
            return NailongCasings.nailongCasing.getIcon(ForgeDirection.SOUTH.ordinal(), 0);
        }

        @Override
        public IIcon getOverlayIcon() {
            return null;
        }

        @Override
        public ResourceLocation getTextureFile() {
            return TextureMap.locationBlocksTexture;
        }
    });

    @Override
    public ITexture[] getTexture(IGregTechTileEntity baseMetaTileEntity, ForgeDirection sideDirection,
        ForgeDirection facing, int colorIndex, boolean active, boolean redstone) {
        if (sideDirection == facing) {
            if (active) return new ITexture[] { CONTROLLER_CASING, TextureFactory.builder()
                .addIcon(OVERLAY_FRONT_ASSEMBLY_LINE_ACTIVE)
                .extFacing()
                .build(),
                TextureFactory.builder()
                    .addIcon(OVERLAY_FRONT_ASSEMBLY_LINE_ACTIVE_GLOW)
                    .extFacing()
                    .glow()
                    .build() };
            return new ITexture[] { CONTROLLER_CASING, TextureFactory.builder()
                .addIcon(OVERLAY_FRONT_ASSEMBLY_LINE)
                .extFacing()
                .build(),
                TextureFactory.builder()
                    .addIcon(OVERLAY_FRONT_ASSEMBLY_LINE_GLOW)
                    .extFacing()
                    .glow()
                    .build() };
        }
        return new ITexture[] { CONTROLLER_CASING };
    }

    // ===================== Misc =====================

    private int getMaxParallelForOverclocks(int overclockCount, boolean useOganesson) {
        long parallel;
        if (machineMode == 1) {
            int shift = Math.min(Math.max(0, overclockCount), 24);
            parallel = (long) DUPLICATE_BASE_PARALLEL << shift;
        } else {
            parallel = 1L + 2L * Math.max(0, overclockCount);
        }
        parallel += useOganesson ? oganessonParallelThisCheck : 0;
        return (int) Math.min(Integer.MAX_VALUE, Math.max(1L, parallel));
    }

    private static boolean usesOganesson(GTRecipe recipe, FluidStack oganesson) {
        // Never let a recipe use the Og that was counted for its parallel surcharge.
        if (containsFluid(recipe.mFluidInputs, oganesson)) return true;
        if (recipe.mAltFluidInputs != null) {
            for (FluidStack[] alternatives : recipe.mAltFluidInputs) {
                if (containsFluid(alternatives, oganesson)) return true;
            }
        }
        return false;
    }

    private static boolean containsFluid(FluidStack[] fluids, FluidStack target) {
        if (fluids == null) return false;
        for (FluidStack fluid : fluids) {
            if (fluid != null && fluid.amount > 0 && fluid.isFluidEqual(target)) return true;
        }
        return false;
    }

    private GTRecipe scaleRecipeCosts(GTRecipe source) {
        GTRecipe recipe = source.copy();
        if (recipe.mFluidInputs != null) {
            FluidStack[] fluids = new FluidStack[recipe.mFluidInputs.length];
            for (int i = 0; i < fluids.length; i++) {
                FluidStack input = recipe.mFluidInputs[i];
                if (input == null) continue;
                fluids[i] = scaleFluidCost(input);
            }
            recipe.mFluidInputs = fluids;
            if (recipe.mAltFluidInputs != null) {
                FluidStack[][] altFluids = new FluidStack[recipe.mAltFluidInputs.length][];
                for (int i = 0; i < altFluids.length; i++) {
                    FluidStack[] alternatives = recipe.mAltFluidInputs[i];
                    if (alternatives == null) continue;
                    altFluids[i] = new FluidStack[alternatives.length];
                    for (int j = 0; j < alternatives.length; j++) {
                        FluidStack alternative = alternatives[j];
                        if (alternative != null) altFluids[i][j] = scaleFluidCost(alternative);
                    }
                }
                recipe.mAltFluidInputs = altFluids;
            }
        }

        if (recipe.mInputs != null) {
            List<ItemStack> items = new ArrayList<>();
            List<Integer> sourceIndexes = new ArrayList<>();
            boolean ignoreSalt = isUpgradeInstalled(SALT_UPGRADE_SLOT);
            int resourceSaltIndex = findResourceSaltIndex(recipe);
            for (int i = 0; i < recipe.mInputs.length; i++) {
                ItemStack input = recipe.mInputs[i];
                if (input == null) continue;
                if (ignoreSalt && i == resourceSaltIndex) continue;

                ItemStack scaled = input.copy();
                if (RecipesAbstractSanctum.isNonConsumedInfusionCatalyst(input)) {
                    scaled.stackSize = 0;
                } else if (machineMode == 0 && i == resourceSaltIndex) {
                    scaled.stackSize = Math.max(1, (int) Math.floor(input.stackSize * saltMultiplier));
                }
                items.add(scaled);
                sourceIndexes.add(i);
            }
            replaceItemInputs(
                recipe,
                items.toArray(new ItemStack[0]),
                sourceIndexes.stream()
                    .mapToInt(Integer::intValue)
                    .toArray());
        }
        return recipe;
    }

    private static int findResourceSaltIndex(GTRecipe recipe) {
        if (recipe.mInputs == null) return -1;
        for (int i = recipe.mInputs.length - 1; i >= 0; i--) {
            if (RecipesAbstractSanctum.isWorldSalt(recipe.mInputs[i])) return i;
        }
        return -1;
    }

    private FluidStack scaleFluidCost(FluidStack input) {
        String name = input.getFluid()
            .getName();
        boolean mana = isManaFluid(input);
        if (mana && isUpgradeInstalled(MANA_UPGRADE_SLOT)) {
            FluidStack free = input.copy();
            free.amount = 0;
            return free;
        }
        if (AbstractSanctumContent.BLOOD_FLUID.equalsIgnoreCase(name) && isUpgradeInstalled(BLOOD_UPGRADE_SLOT)) {
            FluidStack free = input.copy();
            free.amount = 0;
            return free;
        }

        if (machineMode == 1) return input.copy();
        double multiplier = 1.0D;
        if (mana) multiplier = manaMultiplier;
        else if (AbstractSanctumContent.BLOOD_FLUID.equalsIgnoreCase(name)) multiplier = bloodMultiplier;
        FluidStack scaled = input.copy();
        scaled.amount = Math.max(1, (int) Math.floor(input.amount * multiplier));
        return scaled;
    }

    private static GTRecipe hideDuplicateCatalysts(GTRecipe source) {
        if (source.mInputs == null || source.mInputs.length == 0) return source;

        GTRecipe recipe = source.copy();
        boolean duplicateWorldSalt = hasIntegratedCircuit(recipe, 24);
        List<ItemStack> keptInputs = new ArrayList<>();
        List<Integer> sourceIndexes = new ArrayList<>();
        for (int i = 0; i < recipe.mInputs.length; i++) {
            ItemStack input = recipe.mInputs[i];
            if (input == null) continue;
            boolean keep = GTUtility.isAnyIntegratedCircuit(input)
                || (!duplicateWorldSalt && RecipesAbstractSanctum.isWorldSalt(input));
            if (!keep) continue;

            keptInputs.add(input.copy());
            sourceIndexes.add(i);
        }
        replaceItemInputs(
            recipe,
            keptInputs.toArray(new ItemStack[0]),
            sourceIndexes.stream()
                .mapToInt(Integer::intValue)
                .toArray());
        return recipe;
    }

    private static void replaceItemInputs(GTRecipe recipe, ItemStack[] inputs, int[] sourceIndexes) {
        int[] inputChances = null;
        if (recipe.mInputChances != null) {
            inputChances = new int[sourceIndexes.length];
            for (int i = 0; i < sourceIndexes.length; i++) {
                inputChances[i] = recipe.getInputChance(sourceIndexes[i]);
            }
        }

        ItemStack[][] alternatives = null;
        int[] oreDictIds = null;
        if (recipe instanceof GTRecipe.GTRecipe_WithAlt withAlt) {
            if (withAlt.mOreDictAlt != null) {
                alternatives = new ItemStack[sourceIndexes.length][];
                for (int i = 0; i < sourceIndexes.length; i++) {
                    int sourceIndex = sourceIndexes[i];
                    if (sourceIndex < withAlt.mOreDictAlt.length) {
                        alternatives[i] = withAlt.mOreDictAlt[sourceIndex];
                    }
                }
            }
            if (withAlt.mOreDictIds != null) {
                oreDictIds = new int[sourceIndexes.length];
                for (int i = 0; i < sourceIndexes.length; i++) {
                    int sourceIndex = sourceIndexes[i];
                    oreDictIds[i] = sourceIndex < withAlt.mOreDictIds.length ? withAlt.mOreDictIds[sourceIndex] : -1;
                }
            }
        }

        recipe.mInputs = inputs;
        recipe.mInputChances = inputChances;
        if (recipe instanceof GTRecipe.GTRecipe_WithAlt withAlt) {
            withAlt.mOreDictAlt = alternatives;
            withAlt.mOreDictIds = oreDictIds;
        }
    }

    private static boolean hasIntegratedCircuit(GTRecipe recipe, int circuit) {
        if (recipe.mInputs == null) return false;
        for (ItemStack input : recipe.mInputs) {
            if (input != null && GTUtility.isAnyIntegratedCircuit(input) && input.getItemDamage() == circuit)
                return true;
        }
        return false;
    }

    private static FluidStack[] appendVirtualFluid(FluidStack[] inputs, FluidStack virtualFluid) {
        if (virtualFluid == null) return inputs;
        FluidStack[] result = Arrays.copyOf(inputs, inputs.length + 1);
        result[result.length - 1] = virtualFluid;
        return result;
    }

    private static boolean isRuntimeRecipe(GTRecipe recipe) {
        return recipe.getMetadata(RecipesAbstractSanctum.DYNAMIC_INFUSION_OUTPUT) != null
            || recipe.getMetadataOrDefault(RecipesAbstractSanctum.WAND_AUGMENTATION_RECIPE, false)
            || recipe.getMetadataOrDefault(RecipesAbstractSanctum.INFUSION_ENCHANTMENT_EFFECT, -1) >= 0
            || RecipesAbstractSanctum.isAlternativeRuntimeRecipe(recipe);
    }

    private static int circuitMask(ItemStack[] items) {
        int mask = 0;
        for (ItemStack item : items) {
            if (GTUtility.isAnyIntegratedCircuit(item)) mask |= 1 << item.getItemDamage();
        }
        return mask;
    }

    private static ItemStack enchant(ItemStack center, int id) {
        if (id < 0 || id >= Enchantment.enchantmentsList.length) return null;
        Enchantment effect = Enchantment.enchantmentsList[id];
        if (effect == null) return null;
        try {
            if (!center.getItem()
                .isItemTool(center) || !effect.canApply(center)) return null;
            int level = EnchantmentHelper.getEnchantmentLevel(id, center);
            if (level >= effect.getMaxLevel()) return null;
            Map<Integer, Integer> existing = EnchantmentHelper.getEnchantments(center);
            for (int otherId : existing.keySet()) {
                if (id == otherId) continue;
                if (otherId < 0 || otherId >= Enchantment.enchantmentsList.length) return null;
                Enchantment other = Enchantment.enchantmentsList[otherId];
                if (other == null || !effect.canApplyTogether(other) || !other.canApplyTogether(effect)) return null;
            }
            ItemStack output = center.copy();
            output.stackSize = 1;
            existing.put(id, level + 1);
            EnchantmentHelper.setEnchantments(existing, output);
            return output;
        } catch (RuntimeException ignored) {
            // Some modded tools reject invalid metadata.
            return null;
        }
    }

    private static ItemStack augmentWand(ItemStack center, RecipesAbstractSanctum.WandAugmentationSpec spec) {
        ItemStack output = center.copy();
        output.stackSize = 1;
        if (!output.hasTagCompound()) output.setTagCompound(new NBTTagCompound());
        NBTTagCompound tag = output.getTagCompound();
        NBTTagList current = tag.getTagList("Augmentations", 8);
        if (containsAugmentation(current, spec.id)) return null;
        for (String required : spec.prerequisites) {
            if (!containsAugmentation(current, required)) return null;
        }
        current.appendTag(new NBTTagString(spec.id));
        tag.setTag("Augmentations", current);
        return output;
    }

    private static boolean matchesEnchantmentTool(GTRecipe recipe, ItemStack actual) {
        // For ordinary tools the damage field is durability, not a subtype discriminator.
        if (!actual.isItemStackDamageable() || actual.getItem()
            .getHasSubtypes()) return matchesOption(recipe, 0, actual);
        if (recipe.mInputs[0].getItem() == actual.getItem()) return true;
        if (recipe instanceof GTRecipe.GTRecipe_WithAlt alt && alt.mOreDictAlt != null
            && alt.mOreDictAlt.length > 0
            && alt.mOreDictAlt[0] != null) {
            for (ItemStack tool : alt.mOreDictAlt[0]) {
                if (tool != null && tool.getItem() == actual.getItem()) return true;
            }
        }
        return false;
    }

    private static boolean matchesOption(GTRecipe recipe, int index, ItemStack actual) {
        if (recipe instanceof GTRecipe.GTRecipe_WithAlt alt) {
            if (alt.mOreDictIds != null && index < alt.mOreDictIds.length && alt.mOreDictIds[index] >= 0) {
                for (int id : OreDictionary.getOreIDs(actual)) {
                    if (id == alt.mOreDictIds[index]) return true;
                }
            }
            if (alt.mOreDictAlt != null && index < alt.mOreDictAlt.length && alt.mOreDictAlt[index] != null) {
                for (ItemStack choice : alt.mOreDictAlt[index]) {
                    if (GTUtility.areStacksEqual(choice, actual, !recipe.isNBTSensitive)) return true;
                }
            }
        }
        ItemStack required = recipe.mInputs[index];
        return GTUtility.areStacksEqual(required, actual, !required.hasTagCompound());
    }

    // These recipes have deterministic costs. Simulation reserves each stack only once. The consumer
    // applies the exact per-slot deltas accepted by the parallel calculator, including partial ME stacks.
    private static final class Reservation {

        private final int[] items;
        private final int[] fluids;

        private Reservation(int[] items, int[] fluids) {
            this.items = items;
            this.fluids = fluids;
        }
    }

    private static Reservation reserveInputs(GTRecipe recipe, ItemStack[] items, FluidStack[] fluids, int center,
        int runs) {
        int[] taken = new int[items.length];
        // Reserve exact inputs first so a flexible slot cannot take the only exact ingredient.
        int slots = recipe.mInputs.length;
        for (int pos = 0; pos < slots * 2; pos++) {
            int i = pos % slots;
            ItemStack required = recipe.mInputs[i];
            if (required == null) continue;
            boolean flexible = !(i == 0 && center >= 0) && (required.getItemDamage() == OreDictionary.WILDCARD_VALUE
                || recipe instanceof GTRecipe.GTRecipe_WithAlt alt && alt.mOreDictAlt != null
                    && alt.mOreDictAlt.length > i
                    && alt.mOreDictAlt[i] != null
                    && alt.mOreDictAlt[i].length > 1);
            if (flexible != (pos >= slots)) continue;
            if (i == 0 && center >= 0) {
                ItemStack selected = items[center];
                if (selected == null || selected.getItem() != required.getItem()
                    || selected.getItemDamage() != required.getItemDamage()
                    || !ItemStack.areItemStackTagsEqual(selected, required)
                    || selected.stackSize < Math.max(1, required.stackSize)) return null;
                taken[center] = required.stackSize;
                continue;
            }
            long needed = (long) Math.max(1, required.stackSize) * (required.stackSize > 0 ? runs : 1);
            for (int j = 0; j < items.length && needed > 0; j++) {
                ItemStack available = items[j];
                if (available == null || !matchesOption(recipe, i, available)) continue;
                if (required.stackSize == 0) {
                    if (GTUtility.isAnyIntegratedCircuit(available) || available.stackSize > taken[j]) needed = 0;
                    continue;
                }
                int amount = (int) Math.min(needed, Math.max(0, available.stackSize - taken[j]));
                taken[j] += amount;
                needed -= amount;
            }
            if (needed > 0) return null;
        }

        int[] drained = new int[fluids.length];
        for (FluidStack required : recipe.mFluidInputs) {
            if (required == null || required.amount <= 0) continue;
            long needed = (long) required.amount * runs;
            for (int i = 0; i < fluids.length && needed > 0; i++) {
                FluidStack available = fluids[i];
                if (available == null || !available.isFluidEqual(required)) continue;
                int amount = (int) Math.min(needed, Math.max(0, available.amount - drained[i]));
                drained[i] += amount;
                needed -= amount;
            }
            if (needed > 0) return null;
        }
        return new Reservation(taken, drained);
    }

    private static final class RuntimeConsumption {

        private final int center;
        private Reservation accepted;

        private RuntimeConsumption(int center) {
            this.center = center;
        }

        private double calculate(GTRecipe recipe, int maxParallel, FluidStack[] fluids, ItemStack[] items) {
            int low = 0;
            int high = center >= 0 ? Math.min(1, maxParallel) : maxParallel;
            accepted = null;
            while (low < high) {
                int runs = low + (int) (((long) high - low + 1) / 2);
                Reservation candidate = reserveInputs(recipe, items, fluids, center, runs);
                if (candidate == null) {
                    high = runs - 1;
                } else {
                    accepted = candidate;
                    low = runs;
                }
            }
            return low;
        }

        private void consume(GTRecipe recipe, int count, FluidStack[] fluids, ItemStack[] items) {
            if (count <= 0) return;
            for (int i = 0; i < items.length; i++) {
                if (accepted.items[i] > 0) items[i].stackSize -= accepted.items[i];
            }
            for (int i = 0; i < fluids.length; i++) {
                if (accepted.fluids[i] > 0) fluids[i].amount -= accepted.fluids[i];
            }
            accepted = null;
        }
    }

    private static boolean containsAugmentation(NBTTagList augmentations, String augmentation) {
        for (int i = 0; i < augmentations.tagCount(); i++) {
            if (augmentation.equals(augmentations.getStringTagAt(i))) return true;
        }
        return false;
    }

    /** Liquid Mana is TST's fluid, so compare against the fluid instance instead of a name. */
    private static boolean isManaFluid(FluidStack input) {
        Fluid mana = AbstractSanctumContent.getManaFluid();
        return input != null && mana != null && input.getFluid() == mana;
    }

    public double getAccelerationFactor() {
        double integralMana = integrateQ(160.0D, 1.05D, manaMultiplier);
        double integralSalt = integrateQ(8.0D, 3.50D, saltMultiplier);
        double integralBlood = integrateQ(40.0D, 1.20D, bloodMultiplier);
        return Math.round((1.0D + 3.23D * (integralMana + integralSalt + integralBlood)) * 100.0D) / 100.0D;
    }

    private static double integrateQ(double k, double center, double value) {
        double t = Math.max(1.0D, value);
        double base = t - 1.0D;
        double logistic = (softplus(k * (t - center)) - softplus(k * (1.0D - center))) / k;
        return 0.01D * base + base - logistic;
    }

    private static double softplus(double value) {
        if (value > 0.0D) return value + Math.log1p(Math.exp(-value));
        return Math.log1p(Math.exp(value));
    }

    public int getMaxInputVoltageTier() {
        return GTUtility.getTier(getMaxInputVoltage());
    }

    public int getCurrentParallelCount() {
        return processingLogic == null ? 0 : processingLogic.getCurrentParallels();
    }

    public ItemStackHandler getUpgradeInventory() {
        return upgradeInventory;
    }

    private static double clampMultiplier(double value) {
        if (Double.isNaN(value) || value < 1.0D) return 1.0D;
        return Math.min(10.0D, Math.round(value * 10.0D) / 10.0D);
    }

    public double getManaMultiplier() {
        return manaMultiplier;
    }

    public double getSaltMultiplier() {
        return saltMultiplier;
    }

    public double getBloodMultiplier() {
        return bloodMultiplier;
    }

    public void setManaMultiplier(double value) {
        double next = clampMultiplier(value);
        if (manaMultiplier == next) return;
        manaMultiplier = next;
        invalidateRecipeCosts();
    }

    public void setSaltMultiplier(double value) {
        double next = clampMultiplier(value);
        if (saltMultiplier == next) return;
        saltMultiplier = next;
        invalidateRecipeCosts();
    }

    public void setBloodMultiplier(double value) {
        double next = clampMultiplier(value);
        if (bloodMultiplier == next) return;
        bloodMultiplier = next;
        invalidateRecipeCosts();
    }

    private void invalidateRecipeCosts() {
        IGregTechTileEntity base = getBaseMetaTileEntity();
        if (base == null || !base.isServerSide()) return;
        setSingleRecipeCheck(null);
        scheduleRecipeCheckImmediate();
        base.markDirty();
    }

    private boolean isUpgradeInstalled(int slot) {
        ItemStack stack = upgradeInventory.getStackInSlot(slot);
        return isUpgradeItem(slot, stack);
    }

    private boolean hasAnyUpgradeInstalled() {
        for (int slot = 0; slot < upgradeInventory.getSlots(); slot++) {
            if (isUpgradeInstalled(slot)) return true;
        }
        return false;
    }

    private static boolean isUpgradeItem(int slot, ItemStack stack) {
        if (stack == null || stack.getItem() == null) return false;
        if (slot == MANA_UPGRADE_SLOT) {
            return ModBlocks.pool != null && stack.getItem() == net.minecraft.item.Item.getItemFromBlock(ModBlocks.pool)
                && stack.getItemDamage() == 1;
        }
        if (slot == SALT_UPGRADE_SLOT) {
            return LudicrousItems.akashic_record != null && stack.getItem() == LudicrousItems.akashic_record;
        }
        if (slot == BLOOD_UPGRADE_SLOT) {
            return LudicrousItems.armok_orb != null && stack.getItem() == LudicrousItems.armok_orb;
        }
        return false;
    }

    private void readTopGlassTier(IGregTechTileEntity base) {
        glassTier = -1;
        if (base == null || base.getWorld() == null) return;

        // Relative ABC offset from the bottom-fifth-row controller to the center glass at
        // layer 25, row 25, column 21. Convert it to world coordinates so rotation works.
        int[] worldOffset = new int[3];
        getExtendedFacing().getWorldOffset(new int[] { 0, 2, 4 }, worldOffset);
        int x = base.getXCoord() + worldOffset[0];
        int y = base.getYCoord() + worldOffset[1];
        int z = base.getZCoord() + worldOffset[2];
        Block block = base.getWorld()
            .getBlock(x, y, z);
        Integer tier = GlassTier.getGlassBlockTier(
            block,
            base.getWorld()
                .getBlockMetadata(x, y, z));
        if (tier != null) glassTier = tier;
    }

    /** BlockRenderer6343 creates a preview world whose class name contains one of these markers. */
    private boolean isPreviewWorld() {
        IGregTechTileEntity base = getBaseMetaTileEntity();
        if (base == null || base.getWorld() == null) return false;
        String name = base.getWorld()
            .getClass()
            .getName();
        return name.contains("Dummy") || name.contains("Observer") || name.contains("Tracked");
    }

    /**
     * BlockRenderer may invoke construct multiple times for tier estimation and preview placement.
     * The full sanctum has over 45k shape cells, so rebuilding it for every pass is prohibitively slow.
     */
    private void buildPreviewPieceOnce(ItemStack stackSize, boolean hintsOnly) {
        IGregTechTileEntity base = getBaseMetaTileEntity();
        World world = base.getWorld();
        int[] anchorOffset = new int[3];
        getExtendedFacing().getWorldOffset(
            new int[] { CONTROLLER_HORIZONTAL_OFFSET, CONTROLLER_VERTICAL_OFFSET + 1, CONTROLLER_DEPTH_OFFSET },
            anchorOffset);
        int anchorX = base.getXCoord() + anchorOffset[0];
        int anchorY = base.getYCoord() + anchorOffset[1];
        int anchorZ = base.getZCoord() + anchorOffset[2];
        if (!world.isAirBlock(anchorX, anchorY, anchorZ)) return;

        buildPiece(
            STRUCTURE_PIECE_MAIN,
            stackSize,
            hintsOnly,
            CONTROLLER_HORIZONTAL_OFFSET,
            CONTROLLER_VERTICAL_OFFSET,
            CONTROLLER_DEPTH_OFFSET);
    }

    @Override
    @SideOnly(Side.CLIENT)
    protected void startActivitySound() {
        if (activitySoundLoop != null && activitySoundLoop.isDonePlaying()) {
            activitySoundLoop = null;
        }

        boolean active = getBaseMetaTileEntity().isActive() && !getBaseMetaTileEntity().isMuffled();
        if (active && activitySoundLoop == null) {
            ForcedCompletionSoundLoop sound = Config.is_Abstract_Sanctum_HAHAHAH
                ? new ForcedCompletionSoundLoop(
                    new ResourceLocation("123technology:machines.abstract_sanctum"),
                    getBaseMetaTileEntity())
                : new ForcedCompletionSoundLoop(
                    new ResourceLocation(GregTech + ":" + "machines.DistilleryLoop"),
                    getBaseMetaTileEntity());
            activitySoundLoop = sound;
            Minecraft.getMinecraft()
                .getSoundHandler()
                .playSound(sound);
        } else if (activitySoundLoop instanceof ForcedCompletionSoundLoop sound) {
            sound.setMachineActive(active);
        }
    }

    private static IStructureElement<OTEAbstractSanctum> nailongCasingWithHatches(int meta) {
        return buildHatchAdder(OTEAbstractSanctum.class)
            .atLeast(Energy.or(ExoticEnergy), InputBus, OutputBus, InputHatch)
            .adder(OTEAbstractSanctum::addToMachineList)
            .hint(1)
            .casingIndex(NailongCasings.nailongCasing.getTextureIndex(meta))
            .buildAndChain(ofBlock(NailongCasings.nailongCasing, meta));
    }

    private static Block findBlockByUnlocalizedName(String unlocalizedName) {
        for (Object entry : Block.blockRegistry) {
            if (entry instanceof Block block && unlocalizedName.equals(block.getUnlocalizedName())) {
                return block;
            }
        }
        throw new IllegalStateException("Missing required AbstractSanctum structure block: " + unlocalizedName);
    }

    private static int requiredGlassTierFor(IMetaTileEntity meta) {
        if (meta instanceof MTEHatchEnergyTunnel) return VoltageIndex.UIV;
        if (meta instanceof MTEHatchEnergyMulti) return VoltageIndex.ZPM;
        if (ExoticEnergyInputHelper.isExoticEnergyInput(meta)) return VoltageIndex.UIV;
        return -1;
    }

    @Override
    protected @NotNull MTEMultiBlockBaseGui<?> getGui() {
        return new OTEAbstractSanctumGui(this);
    }

}
