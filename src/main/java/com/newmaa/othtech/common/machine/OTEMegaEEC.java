package com.newmaa.othtech.common.machine;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.*;
import static com.newmaa.othtech.utils.OTHChatFormatting.*;
import static gregtech.api.GregTechAPI.*;
import static gregtech.api.enums.HatchElement.*;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_DTPF_OFF;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_DTPF_ON;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FUSION1_GLOW;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.ofFrame;
import static tectech.thing.casing.TTCasingsContainer.sBlockCasingsTT;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import net.minecraft.world.WorldProviderHell;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.Constants.NBT;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.NotNull;

import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;
import com.kuba6000.mobsinfo.api.IChanceModifier;
import com.kuba6000.mobsinfo.api.MobDrop;
import com.kuba6000.mobsinfo.api.utils.FastRandom;
import com.mojang.authlib.GameProfile;
import com.newmaa.othtech.common.machine.machineclass.OTHMobHandlerLoader;
import com.newmaa.othtech.common.machine.machineclass.OTHMultiMachineBase;
import com.newmaa.othtech.common.machine.machineclass.OTHProcessingLogic;
import com.newmaa.othtech.common.machine.machineclass.SoulPrisonOutput;
import com.newmaa.othtech.utils.OTHLocalization;
import com.newmaa.othtech.utils.ShapeLoader;

import bartworks.API.BorosilicateGlass;
import crazypants.enderio.EnderIO;
import gregtech.api.GregTechAPI;
import gregtech.api.enums.Materials;
import gregtech.api.enums.SoundResource;
import gregtech.api.enums.Textures;
import gregtech.api.enums.TierEU;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.ProcessingLogic;
import gregtech.api.metatileentity.implementations.MTEHatchInputBus;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.recipe.check.SimpleCheckRecipeResult;
import gregtech.api.render.TextureFactory;
import gregtech.api.structure.error.ErrorType;
import gregtech.api.structure.error.StructureError;
import gregtech.api.structure.error.StructureErrors;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gtPlusPlus.core.material.MaterialsAlloy;
import tectech.thing.block.BlockQuantumGlass;

@IMetaTileEntity.SkipGenerateDescription
public class OTEMegaEEC extends OTHMultiMachineBase<OTEMegaEEC> {

    private static final Logger LOG_PREVIEW = LogManager.getLogger("123Technology/MegaEECPreview");

    /** NEI 预览的 DummyWorld；同一个预览世界只整体建造一次 */
    private static World sPreviewBuiltWorld = null;

    private byte glassTier = 0;

    private static final Item poweredSpawnerItem = Item.getItemFromBlock(EnderIO.blockPoweredSpawner);
    private static final int MAX_INPUT_BUS_TIER = 3;
    private static final int PARALLELS_PER_SPAWNER = 134217728;
    private static final int LOOTING_LEVEL = 32;
    private static final int MAX_OUTPUT_STACKS = 16384;
    private static final String LOCKED_SPAWNERS = "oth.eec.lockedSpawners";
    private static final String RUNNING_SPAWNERS = "oth.eec.runningSpawners";

    private final SoulPrisonOutput waiting = new SoulPrisonOutput();
    private List<String> lockedSpawners = Collections.emptyList();
    private List<String> runningSpawners = Collections.emptyList();

    public final Random rand = new FastRandom();

    private static final String STRUCTURE_PIECE_MAIN = "main";

    private final int horizontalOffSet = 25;

    private final int verticalOffSet = 55;

    private final int depthOffSet = 26;

    private static IStructureDefinition<OTEMegaEEC> STRUCTURE_DEFINITION = null;

    private static final String[][] shapeMain = ShapeLoader
        .loadCompressed("/assets/123technology/structures/ote/OTEMegaEEC_main.shape.gz");

    public OTEMegaEEC.EECFakePlayer EECPlayer = null;

    private static class EECFakePlayer extends FakePlayer {

        OTEMegaEEC mte;
        ItemStack currentWeapon;

        public EECFakePlayer(OTEMegaEEC mte) {
            super(
                (WorldServer) mte.getBaseMetaTileEntity()
                    .getWorld(),
                new GameProfile(
                    UUID.nameUUIDFromBytes("[EEC Fake Player]".getBytes(StandardCharsets.UTF_8)),
                    "[EEC Fake Player]"));
            this.mte = mte;
        }

        @Override
        public void renderBrokenItemStack(ItemStack p_70669_1_) {}

        @Override
        public void destroyCurrentEquippedItem() {}

        @Override
        public ItemStack getCurrentEquippedItem() {
            return currentWeapon;
        }

        @Override
        public ItemStack getHeldItem() {
            return currentWeapon;
        }
    }

    // ===================== Constructors =====================

    public OTEMegaEEC(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public OTEMegaEEC(String aName) {
        super(aName);
    }

    // ===================== NBT =====================

    @Override
    public void saveNBTData(NBTTagCompound aNBT) {
        super.saveNBTData(aNBT);
        aNBT.setByte("glassTier", glassTier);
        waiting.save(aNBT);
        saveSpawners(aNBT, LOCKED_SPAWNERS, lockedSpawners);
        if (mMaxProgresstime > 0) saveSpawners(aNBT, RUNNING_SPAWNERS, runningSpawners);
    }

    @Override
    public void loadNBTData(final NBTTagCompound aNBT) {
        super.loadNBTData(aNBT);
        glassTier = aNBT.getByte("glassTier");
        waiting.load(aNBT);
        lockedSpawners = isRecipeLockingEnabled() ? loadSpawners(aNBT, LOCKED_SPAWNERS) : Collections.emptyList();
        runningSpawners = mMaxProgresstime > 0 ? loadSpawners(aNBT, RUNNING_SPAWNERS) : Collections.emptyList();
    }

    @Override
    public void setItemNBT(NBTTagCompound tag) {
        super.setItemNBT(tag);
        waiting.save(tag);
    }

    private static void saveSpawners(NBTTagCompound tag, String key, List<String> names) {
        NBTTagList list = new NBTTagList();
        for (String name : names) list.appendTag(new NBTTagString(name));
        tag.setTag(key, list);
    }

    private static List<String> loadSpawners(NBTTagCompound tag, String key) {
        NBTTagList list = tag.getTagList(key, NBT.TAG_STRING);
        List<String> names = new ArrayList<>(list.tagCount());
        for (int i = 0; i < list.tagCount(); i++) names.add(list.getStringTagAt(i));
        return names;
    }

    @Override
    public void setRecipeLocking(boolean enabled) {
        boolean changed = enabled != isRecipeLockingEnabled();
        super.setRecipeLocking(enabled);
        if (changed) updateSpawnerLock();
    }

    @Override
    public void onScrewdriverRightClick(ForgeDirection side, EntityPlayer player, float x, float y, float z,
        ItemStack tool) {
        // The GT screwdriver path changes the flag directly, bypassing setRecipeLocking().
        super.onScrewdriverRightClick(side, player, x, y, z, tool);
        updateSpawnerLock();
        scheduleRecipeCheckImmediate();
    }

    private void updateSpawnerLock() {
        lockedSpawners = isRecipeLockingEnabled() && mMaxProgresstime > 0 ? runningSpawners : Collections.emptyList();
        if (getBaseMetaTileEntity().isServerSide()) markDirty();
    }

    // ===================== Machine Parameters =====================

    @Override
    protected boolean isEnablePerfectOverclock() {
        return true;
    }

    public int getMaxParallelRecipes() {
        return 134217728;
    }

    protected float getSpeedBonus() {
        return 1 / 3.5F;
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
                setOverclock(isEnablePerfectOverclock() ? 4 : 2, 4);
                return super.process();
            }

            @NotNull
            @Override
            protected CheckRecipeResult validateRecipe(@NotNull GTRecipe recipe) {
                return CheckRecipeResultRegistry.SUCCESSFUL;
            }

        }.setMaxParallelSupplier(this::getMaxParallelRecipes);
    }

    @Override
    @NotNull
    public CheckRecipeResult checkProcessing() {
        if (getBaseMetaTileEntity().isClientSide()) return CheckRecipeResultRegistry.NO_RECIPE;
        if (waiting.hasItems() || waiting.hasExperience()) {
            waiting.sendItems(this);
            waiting.sendExperience(this);
            markDirty();
            if (waiting.hasItems()) return CheckRecipeResultRegistry.ITEM_OUTPUT_FULL;
            if (waiting.hasExperience()) return SimpleCheckRecipeResult.ofFailure("oth.eec.xp_full");
        }
        List<OTHMobHandlerLoader.MobEECRecipe> spawners = new ArrayList<>();
        List<String> names = new ArrayList<>();
        boolean foundInvalidSpawner = false;
        boolean foundPeacefulMob = false;
        World world = getBaseMetaTileEntity().getWorld();
        for (MTEHatchInputBus bus : GTUtility.validMTEList(mInputBusses)) {
            if (bus.getTierForStructure() > MAX_INPUT_BUS_TIER) continue;
            for (int slot = 0; slot < bus.getCircuitSlot(); slot++) {
                ItemStack stack = bus.getStackInSlot(slot);
                if (stack == null || stack.stackSize <= 0 || stack.getItem() != poweredSpawnerItem) continue;
                NBTTagCompound tag = stack.getTagCompound();
                String spawnerType = tag == null ? "" : tag.getString("mobType");
                String mobType = spawnerType;
                if (mobType.isEmpty()) {
                    foundInvalidSpawner = true;
                    continue;
                }
                if (mobType.equals("Skeleton") && world.provider instanceof WorldProviderHell && rand.nextInt(5) > 0)
                    mobType = "witherSkeleton";
                OTHMobHandlerLoader.MobEECRecipe recipe = OTHMobHandlerLoader.recipeMap.get(mobType);
                if (recipe == null) {
                    foundInvalidSpawner = true;
                    continue;
                }
                if (!recipe.recipe.isPeacefulAllowed && world.difficultySetting == EnumDifficulty.PEACEFUL) {
                    foundPeacefulMob = true;
                    continue;
                }
                spawners.add(recipe);
                names.add(spawnerType);
            }
        }
        if (spawners.isEmpty()) {
            if (foundPeacefulMob) return SimpleCheckRecipeResult.ofFailure("EEC_peaceful");
            if (foundInvalidSpawner) return SimpleCheckRecipeResult.ofFailure("EEC_invalidspawner");
            return SimpleCheckRecipeResult.ofFailure("EEC_nospawner");
        }
        // Lock the multiset of powered spawners, not their positions or random Nether skeleton variants.
        names.sort(String::compareTo);
        if (isRecipeLockingEnabled() && !lockedSpawners.isEmpty() && !lockedSpawners.equals(names))
            return SimpleCheckRecipeResult.ofFailure("oth.eec.locked");
        if (EECPlayer == null) EECPlayer = new EECFakePlayer(this);
        EECPlayer.currentWeapon = null;
        ItemStack[] outputs = generateSpawnerOutputs(spawners);
        if (outputs == null || !SoulPrisonOutput.canStartItems(this, outputs))
            return CheckRecipeResultRegistry.ITEM_OUTPUT_FULL;
        FluidStack xp = FluidRegistry.getFluidStack("xpjuice", Integer.MAX_VALUE);
        if (!SoulPrisonOutput.canStartExperience(this, xp)) return SimpleCheckRecipeResult.ofFailure("oth.eec.xp_full");
        runningSpawners = names;
        if (isRecipeLockingEnabled() && lockedSpawners.isEmpty()) lockedSpawners = names;
        mOutputItems = outputs;
        lEUt = -(TierEU.MAX * 64L * spawners.size());
        mMaxProgresstime = 20;
        mOutputFluids = xp == null ? null : new FluidStack[] { xp };
        this.mEfficiency = (10000 - (getIdealStatus() - getRepairStatus()) * 1000);
        this.mEfficiencyIncrease = 10000;
        this.updateSlots();
        return CheckRecipeResultRegistry.SUCCESSFUL;
    }

    @Override
    public boolean addItemOutputs(@NotNull ItemStack[] outputItems) {
        return waiting.finishItems(this, outputItems);
    }

    @Override
    protected boolean addFluidOutputs(@NotNull FluidStack[] outputFluids) {
        if (outputFluids.length != 1) return super.addFluidOutputs(outputFluids);
        return waiting.finishExperience(this, outputFluids[0]);
    }

    @Override
    protected boolean shouldCheckRecipeThisTick(long tick) {
        return super.shouldCheckRecipeThisTick(tick)
            || (waiting.hasItems() || waiting.hasExperience()) && tick % 20 == 0;
    }

    private ItemStack[] generateSpawnerOutputs(List<OTHMobHandlerLoader.MobEECRecipe> spawners) {
        Map<GTUtility.ItemId, ItemStack> samples = new LinkedHashMap<>();
        Map<GTUtility.ItemId, Long> amounts = new LinkedHashMap<>();
        for (OTHMobHandlerLoader.MobEECRecipe recipe : spawners) {
            List<ItemStack> modifierDrops = new ArrayList<>();
            recipe.entityCopy.setPosition(
                getBaseMetaTileEntity().getXCoord(),
                getBaseMetaTileEntity().getYCoord(),
                getBaseMetaTileEntity().getZCoord());
            for (MobDrop drop : recipe.mOutputs) {
                if (drop.stack == null || drop.damages != null || drop.enchantable != null) continue;
                double chancePercent = drop.chance / 100D;
                for (IChanceModifier modifier : drop.chanceModifiers) {
                    chancePercent = modifier.apply(
                        chancePercent,
                        getBaseMetaTileEntity().getWorld(),
                        modifierDrops,
                        EECPlayer,
                        recipe.entityCopy);
                }
                if (drop.playerOnly) chancePercent *= kubatech.config.Config.MobHandler.playerOnlyDropsModifier;
                if (!Double.isFinite(chancePercent) || chancePercent <= 0D) continue;
                double expected = (chancePercent / 100D) * drop.stack.stackSize
                    * PARALLELS_PER_SPAWNER
                    * (1D + LOOTING_LEVEL * 0.5D);
                if (expected <= 0D) continue;
                long count = expected >= Long.MAX_VALUE ? Long.MAX_VALUE : (long) expected;
                if (count < Long.MAX_VALUE && rand.nextDouble() < expected - count) count++;
                if (count <= 0) continue;
                GTUtility.ItemId id = GTUtility.ItemId.createNoCopy(drop.stack);
                samples.putIfAbsent(id, drop.stack);
                amounts
                    .merge(id, count, (left, right) -> left > Long.MAX_VALUE - right ? Long.MAX_VALUE : left + right);
                modifierDrops.add(drop.stack);
            }
        }
        long outputStacks = 0;
        for (Map.Entry<GTUtility.ItemId, Long> entry : amounts.entrySet()) {
            outputStacks += 1 + (entry.getValue() - 1) / Integer.MAX_VALUE;
            if (outputStacks > MAX_OUTPUT_STACKS) return null;
        }
        List<ItemStack> outputs = new ArrayList<>((int) outputStacks);
        for (Map.Entry<GTUtility.ItemId, Long> entry : amounts.entrySet()) {
            ItemStack sample = samples.get(entry.getKey());
            long remaining = entry.getValue();
            while (remaining > 0) {
                int count = (int) Math.min(Integer.MAX_VALUE, remaining);
                outputs.add(GTUtility.copyAmountUnsafe(count, sample));
                remaining -= count;
            }
        }
        return outputs.toArray(new ItemStack[0]);
    }

    @Override
    public boolean onRunningTick(ItemStack aStack) {
        // this.addOutput(recipeMap.get();
        if (!super.onRunningTick(aStack)) return false;
        this.updateSlots();
        return true;
    }

    // ===================== Structure =====================

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        if (!checkPiece(STRUCTURE_PIECE_MAIN, horizontalOffSet, verticalOffSet, depthOffSet, errors)) return;
        if (mInputBusses.size() > 1) {
            errors.add(StructureErrors.hatchCount(ErrorType.TOO_MANY, InputBus, mInputBusses.size(), 1));
            return;
        }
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
        if (this.isPreviewWorld()) {
            World world = this.getBaseMetaTileEntity()
                .getWorld();
            if (sPreviewBuiltWorld != world) {
                sPreviewBuiltWorld = world;
                long t0 = System.nanoTime();
                try {
                    this.buildPiece(
                        STRUCTURE_PIECE_MAIN,
                        stackSize,
                        false,
                        horizontalOffSet,
                        verticalOffSet,
                        depthOffSet);
                } catch (Throwable t) {
                    LOG_PREVIEW.error("Soul Devouring Prison (Mega EEC): Full structure preview build failed", t);
                }
                LOG_PREVIEW.info(
                    "Soul Devouring Prison (Mega EEC): Full structure preview build finished in {} ms",
                    (System.nanoTime() - t0) / 1000000L);
            }
            return 0;
        }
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
        return new String[] { AQUA + OTHLocalization.text("otht.con") + ":", OTHLocalization.text("ote.cm.eec.0") };
    }

    @Override
    public IStructureDefinition<OTEMegaEEC> getStructureDefinition() {
        if (STRUCTURE_DEFINITION == null) {
            STRUCTURE_DEFINITION = StructureDefinition.<OTEMegaEEC>builder()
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
                .addElement('B', ofBlock(MaterialsAlloy.BOTMIUM.getBlock(), 0))
                .addElement(
                    'C',
                    buildHatchAdder(OTEMegaEEC.class)
                        .atLeast(Energy.or(ExoticEnergy), InputBus, OutputBus, InputHatch, OutputHatch)
                        .adder(OTEMegaEEC::addToMachineList)
                        .hint(1)
                        .casingIndex(12)
                        .buildAndChain(sBlockCasings1, 12))
                .addElement('D', ofBlock(sBlockCasings1, 13))
                .addElement('E', ofBlock(sBlockCasings1, 14))
                .addElement('F', ofBlock(sBlockCasings2, 0))
                .addElement('G', ofBlock(sBlockCasings8, 10))
                .addElement('H', ofBlock(sBlockCasingsSE, 1))
                .addElement('I', ofBlock(sBlockCasingsTT, 4))
                .addElement('J', ofBlock(sBlockCasingsTT, 6))
                .addElement('K', ofBlock(sBlockCasingsTT, 9))
                .addElement('L', ofBlock(EnderIO.blockDarkIronBars, 0))
                .addElement('M', isAir())
                .addElement('N', ofBlock(Blocks.soul_sand, 0))
                .addElement('O', ofBlock(Blocks.obsidian, 0))
                .addElement('R', ofBlock(Blocks.obsidian, 0))
                .addElement('S', ofBlock(Blocks.obsidian, 0))
                .addElement('Q', ofBlock(BlockQuantumGlass.INSTANCE, 0))
                .addElement('P', ofBlock(Blocks.obsidian, 0))
                .addElement('T', ofFrame(Materials.Steel))
                .build();
        }
        return STRUCTURE_DEFINITION;
    }

    @Override
    public boolean addToMachineList(IGregTechTileEntity aTileEntity, int aBaseCasingIndex) {
        if (aTileEntity != null && aTileEntity.getMetaTileEntity() instanceof MTEHatchInputBus bus
            && bus.getTierForStructure() > MAX_INPUT_BUS_TIER) return false;
        return super.addToMachineList(aTileEntity, aBaseCasingIndex)
            || addExoticEnergyInputToMachineList(aTileEntity, aBaseCasingIndex);
    }

    // ===================== Tooltip =====================

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        final MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        tt.addMachineType(YELLOW + BOLD + OTHLocalization.text("ote.tm.eec.0"))
            .addInfo(BOLD + DARK_RED + OTHLocalization.text("ote.tm.eec.1"))
            .addInfo(BOLD + DARK_RED + OTHLocalization.text("ote.tm.eec.2"))
            .addInfo(UNDERLINE + AQUA + OTHLocalization.text("ote.tm.eec.3"))
            .addInfo(OTHLocalization.text("ote.tm.eec.4"))
            .addTecTechHatchInfo()
            .addSeparator()
            .addInfo(GREEN + "123Technology - " + DARK_RED + "EEC")
            .addController(OTHLocalization.text("ote.tn.eec"))
            .beginStructureBlock(50, 143, 56, false)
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
        return new OTEMegaEEC(this.mName);
    }

    // ===================== Textures =====================

    @Override
    public ITexture[] getTexture(final IGregTechTileEntity baseMetaTileEntity, final ForgeDirection sideDirection,
        final ForgeDirection facing, final int aColorIndex, final boolean active, final boolean aRedstone) {

        if (sideDirection == facing) {
            if (active) return new ITexture[] {
                Textures.BlockIcons
                    .getCasingTextureForId(GTUtility.getCasingTextureIndex(GregTechAPI.sBlockCasings1, 12)),
                TextureFactory.builder()
                    .addIcon(OVERLAY_DTPF_ON)
                    .extFacing()
                    .build(),
                TextureFactory.builder()
                    .addIcon(OVERLAY_FUSION1_GLOW)
                    .extFacing()
                    .build() };
            return new ITexture[] {
                Textures.BlockIcons
                    .getCasingTextureForId(GTUtility.getCasingTextureIndex(GregTechAPI.sBlockCasings1, 12)),
                TextureFactory.builder()
                    .addIcon(OVERLAY_DTPF_OFF)
                    .extFacing()
                    .build(),
                TextureFactory.builder()
                    .addIcon(OVERLAY_DTPF_OFF)
                    .extFacing()
                    .glow()
                    .build() };
        }
        return new ITexture[] { Textures.BlockIcons
            .getCasingTextureForId(GTUtility.getCasingTextureIndex(GregTechAPI.sBlockCasings1, 12)) };
    }

    @Override
    protected SoundResource getProcessStartSound() {
        return SoundResource.GT_MACHINES_DISTILLERY_LOOP;
    }

    // ===================== Misc =====================

    /** BlockRenderer6343 的预览世界类名带 Dummy / Observer / Tracked（与迪普西科同一套判据）。 */
    private boolean isPreviewWorld() {
        IGregTechTileEntity base = this.getBaseMetaTileEntity();
        if (base == null || base.getWorld() == null) return false;
        String name = base.getWorld()
            .getClass()
            .getName();
        return name.contains("Dummy") || name.contains("Observer") || name.contains("Tracked");
    }
}
