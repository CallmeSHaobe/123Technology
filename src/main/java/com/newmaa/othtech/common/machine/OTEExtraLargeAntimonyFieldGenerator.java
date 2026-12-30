package com.newmaa.othtech.common.machine;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static com.newmaa.othtech.common.blocks.hyperology.BlockCasingsHypero.*;
import static com.newmaa.othtech.common.blocks.hyperology.HyperologyCasings.hyperologyCasings;
import static com.newmaa.othtech.common.machine.machineclass.hyperology.HyperologyTooltip.casing;
import static com.newmaa.othtech.common.machine.machineclass.hyperology.HyperologyTooltip.signature;
import static com.newmaa.othtech.utils.OTHChatFormatting.*;
import static com.newmaa.othtech.utils.OTHLocalization.text;
import static gregtech.api.enums.HatchElement.*;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static tectech.thing.casing.TTCasingsContainer.sBlockCasingsBA0;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.List;

import javax.annotation.Nonnull;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;

import com.google.common.io.ByteArrayDataInput;
import com.gtnewhorizon.structurelib.alignment.IAlignmentLimits;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.IStructureElement;
import com.gtnewhorizon.structurelib.structure.IStructureElementChain;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;
import com.newmaa.othtech.common.machine.gui.ExtraLargeAntimonyFieldGeneratorGui;
import com.newmaa.othtech.common.machine.hatch.OTEAntimonyFieldTransmitterHatch;
import com.newmaa.othtech.common.machine.machineclass.AntimonyFieldGenerator;
import com.newmaa.othtech.common.machine.machineclass.AntimonyFieldGenerator.Costs;
import com.newmaa.othtech.common.machine.machineclass.OTHCreativeBuild;
import com.newmaa.othtech.common.machine.machineclass.OTHMultiMachineBase;
import com.newmaa.othtech.common.machine.machineclass.OTHSingleMachineBase;
import com.newmaa.othtech.common.materials.BWMaterials;
import com.newmaa.othtech.utils.ShapeLoader;

import bartworks.common.loaders.ItemRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import goodgenerator.loader.Loaders;
import gregtech.api.casing.Casings;
import gregtech.api.enums.Materials;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.recipe.check.SimpleCheckRecipeResult;
import gregtech.api.structure.error.StructureError;
import gregtech.api.structure.error.StructureErrors;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.shutdown.ShutDownReason;
import gregtech.api.util.shutdown.ShutDownReasonRegistry;
import gregtech.common.gui.modularui.multiblock.base.MTEMultiBlockBaseGui;
import gregtech.common.misc.GTStructureChannels;
import gregtech.common.render.IMTERenderer;
import io.netty.buffer.ByteBuf;

@IMetaTileEntity.SkipGenerateDescription
public class OTEExtraLargeAntimonyFieldGenerator extends OTHMultiMachineBase<OTEExtraLargeAntimonyFieldGenerator>
    implements IMTERenderer {

    private final AntimonyFieldGenerator field = new AntimonyFieldGenerator();
    private int transmittedBs;
    private int clientBs;
    private int lastSentBs;
    private int retryTicks;
    private IdentityHashMap<FluidStack, Integer> pendingDraw;

    // ===================== Constructors =====================

    public OTEExtraLargeAntimonyFieldGenerator(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public OTEExtraLargeAntimonyFieldGenerator(String aName) {
        super(aName);
    }

    // ===================== NBT =====================

    @Override
    public void saveNBTData(NBTTagCompound tag) {
        super.saveNBTData(tag);
        tag.setInteger("sbTarget", getStrength());
        tag.setLong("sbIgnitionEU", field.storedEU());
        tag.setBoolean("sbIgnited", field.isIgnited());
    }

    @Override
    public void loadNBTData(NBTTagCompound tag) {
        super.loadNBTData(tag);
        field.restore(tag.getInteger("sbTarget"), tag.getLong("sbIgnitionEU"), tag.getBoolean("sbIgnited"));
        // 读档后先验结构并支付本 tick 维持费，不能从存档恢复无线信号。
        mMaxProgresstime = mProgresstime = 0;
        lEUt = 0;
        transmittedBs = 0;
    }

    // ===================== Machine Parameters =====================

    public int getStrength() {
        return field.costs().strengthBs;
    }

    public int getTransmittedBs() {
        return transmittedBs;
    }

    public long getStoredIgnitionEU() {
        return field.storedEU();
    }

    public void setStrength(int value) {
        if (!getBaseMetaTileEntity().isServerSide() || value == getStrength()
            || value < -AntimonyFieldGenerator.LIMIT_BS
            || value > AntimonyFieldGenerator.LIMIT_BS) return;
        collapse();
        field.configure(value);
        markDirty();
    }

    @Override
    public boolean supportsBatchMode() {
        return false;
    }

    @Override
    public boolean supportsSingleRecipeLocking() {
        return false;
    }

    @Override
    public boolean supportsInputSeparation() {
        return false;
    }

    @Override
    public boolean supportsVoidProtection() {
        return false;
    }

    @Override
    protected boolean isEnablePerfectOverclock() {
        return true;
    }

    @Override
    public int getMaxParallelRecipes() {
        return 1;
    }

    @Override
    protected float getSpeedBonus() {
        return 1F;
    }

    // ===================== Processing Logic =====================

    // 采用连续供电，点火只走一次 GT 的仓室事务，不按配方周期反复点火。
    @Override
    protected void runMachine(IGregTechTileEntity base, long tick) {
        if (!base.isAllowedToWork() || getStrength() == 0) {
            collapse();
            if (base.isAllowedToWork()) checkRecipeResult = SimpleCheckRecipeResult.ofFailure("xlafg_off");
            return;
        }
        Costs costs = field.costs();
        long inputEUt = getMaxInputEu();
        if (field.isIgnited()) {
            if (inputEUt < costs.maintenanceEUt || !drainEnergyInput(costs.maintenanceEUt)) {
                stopMachine(ShutDownReasonRegistry.POWER_LOSS);
                return;
            }
        } else {
            if (inputEUt < costs.maintenanceEUt) {
                checkRecipeResult = CheckRecipeResultRegistry.insufficientPower(costs.maintenanceEUt);
                return;
            }
            if (field.chargeNeeded() > 0) {
                chargeIgnitionBuffer(inputEUt);
                if (!field.ready()) {
                    checkRecipeResult = SimpleCheckRecipeResult.ofFailure("xlafg_charging");
                    return;
                }
            }
            if (retryTicks > 0) {
                retryTicks--;
                return;
            }
            // 等 ME 仓的 endRecipeProcessing 也成功后，再扣点火电量并发出首个信号。
            if (!tryIgnition()) {
                retryTicks = 19;
                return;
            }
        }
        checkRecipeResult = CheckRecipeResultRegistry.SUCCESSFUL;
        mEfficiency = 10000;
        mMaxProgresstime = 1;
        lEUt = -costs.maintenanceEUt;
        transmittedBs = costs.strengthBs;
        broadcastField(transmittedBs);
    }

    private void chargeIgnitionBuffer(long inputEUt) {
        long budget = Math.min(inputEUt, field.chargeNeeded());
        for (var hatch : getExoticAndNormalEnergyHatchList()) {
            if (budget <= 0) break;
            if (!hatch.isValid()) continue;
            IGregTechTileEntity tile = hatch.getBaseMetaTileEntity();
            long draw = Math.min(budget, tile.getStoredEU());
            if (draw > 0 && tile.decreaseStoredEnergyUnits(draw, false)) {
                field.charge(draw);
                budget -= draw;
                markDirty();
            }
        }
    }

    private boolean tryIgnition() {
        pendingDraw = new IdentityHashMap<>();
        boolean committed = false;
        try {
            if (!checkRecipe() || !field.ignite()) return false;
            committed = true;
            updateSlots();
            for (var hatch : mInputHatches) {
                if (hatch.isValid()) hatch.markDirty();
            }
            markDirty();
            return true;
        } finally {
            // GT 在 checkProcessing 返回后才结算 ME。结算失败时恢复普通仓和样板内的流体堆。
            if (!committed) pendingDraw.forEach((stack, amount) -> stack.amount += amount);
            pendingDraw = null;
        }
    }

    @Nonnull
    @Override
    public CheckRecipeResult checkProcessing() {
        if (pendingDraw == null || !pendingDraw.isEmpty()
            || !field.ready()
            || !mMachine
            || !getBaseMetaTileEntity().isAllowedToWork()) {
            return CheckRecipeResultRegistry.NO_RECIPE;
        }
        Costs costs = field.costs();
        FluidStack[] fuels = { Materials.Boron.getMolten(costs.boronL), Materials.Sulfur.getPlasma(costs.sulfurL),
            BWMaterials.ExcitedAntimony.getFluidOrGas(costs.excitedAntimonyL) };
        // 每个样板独立供齐三种流体，普通和 ME 存储仓则可以跨仓凑齐。
        for (var hatch : mDualInputHatches) {
            for (var it = hatch.inventories(); it.hasNext();) {
                var inventory = it.next();
                if (inventory.isEmpty()) continue;
                FluidStack[] fluids = inventory.getFluidInputs();
                if (fluids != null && drawIgnitionFluids(Arrays.asList(fluids), fuels)) {
                    return CheckRecipeResultRegistry.SUCCESSFUL;
                }
            }
        }
        if (!drawIgnitionFluids(getStoredFluids(), fuels)) return SimpleCheckRecipeResult.ofFailure("xlafg_fuel");
        return CheckRecipeResultRegistry.SUCCESSFUL;
    }

    private boolean drawIgnitionFluids(List<FluidStack> inputs, FluidStack[] fuels) {
        // 同一堆可能经多个虚拟槽暴露，按引用去重。三项全部通过后才改动仓中实际堆。
        var plan = new IdentityHashMap<FluidStack, Integer>();
        for (FluidStack fuel : fuels) {
            if (fuel == null) return false;
            int remaining = fuel.amount;
            for (FluidStack stack : inputs) {
                if (stack == null || stack.amount <= 0 || !fuel.isFluidEqual(stack) || plan.containsKey(stack))
                    continue;
                int take = Math.min(remaining, stack.amount);
                plan.put(stack, take);
                remaining -= take;
                if (remaining == 0) break;
            }
            if (remaining > 0) return false;
        }
        pendingDraw.putAll(plan);
        pendingDraw.forEach((stack, amount) -> stack.amount -= amount);
        return true;
    }

    private void collapse() {
        if (field.isIgnited()) markDirty();
        field.collapse();
        retryTicks = 0;
        if (transmittedBs != 0) broadcastField(0);
        transmittedBs = 0;
        mMaxProgresstime = mProgresstime = 0;
        lEUt = 0;
    }

    // ===================== Wireless Field =====================

    private final List<OTEAntimonyFieldTransmitterHatch> transmitters = new ArrayList<>();

    // 由点火和维持逻辑在每次实际供电成功后调用。负 Bs 表示铌场。
    private void broadcastField(int signedBs) {
        if (signedBs != 0 && (!mMachine || !isValid() || !getBaseMetaTileEntity().isAllowedToWork())) signedBs = 0;
        for (var hatch : transmitters) {
            if (signedBs == 0) hatch.disconnect();
            else hatch.broadcast(signedBs);
        }
    }

    @Override
    public void stopMachine(ShutDownReason reason) {
        collapse();
        super.stopMachine(reason);
    }

    @Override
    public void onDisableWorking() {
        if (getBaseMetaTileEntity().isServerSide()) collapse();
        super.onDisableWorking();
    }

    // ===================== GUI and Field Rendering =====================

    @Override
    protected MTEMultiBlockBaseGui<?> getGui() {
        return new ExtraLargeAntimonyFieldGeneratorGui(this);
    }

    @Override
    public void onPostTick(IGregTechTileEntity base, long tick) {
        super.onPostTick(base, tick);
        if (!base.isServerSide()) return;
        if (!base.isAllowedToWork() && field.isIgnited()) collapse();
        if (transmittedBs != lastSentBs || tick % 40 == 0 && transmittedBs != 0) {
            lastSentBs = transmittedBs;
            sendRenderDataToClient(this);
        }
    }

    @Override
    public void encodeRenderData(ByteBuf data) {
        data.writeInt(transmittedBs);
    }

    @Override
    public void decodeRenderData(ByteArrayDataInput data) {
        clientBs = data.readInt();
    }

    @Override
    public AxisAlignedBB getRenderBoundingBox(int x, int y, int z) {
        ForgeDirection front = getBaseMetaTileEntity().getFrontFacing();
        int cx = x - 40 * front.offsetX;
        int cz = z - 40 * front.offsetZ;
        return AxisAlignedBB.getBoundingBox(cx - 40, y, cz - 40, cx + 41, y + 73, cz + 41);
    }

    @Override
    public double getMaxRenderDistanceSquared() {
        return 192 * 192;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void renderTESR(double x, double y, double z, float partialTicks) {
        if (clientBs == 0) return;
        var base = getBaseMetaTileEntity();
        var front = base.getFrontFacing();
        // 蓝图中心 (40,36,40)。球体半径 14.4 格，外层辉光和高强度颤动也留在玻璃内。
        com.newmaa.othtech.client.AntimonyFieldRenderer.renderGenerator(
            x + 0.5 - front.offsetX * 40,
            y + 36.5,
            z + 0.5 - front.offsetZ * 40,
            clientBs,
            base.getWorld()
                .getTotalWorldTime(),
            partialTicks);
    }

    // ===================== Structure =====================

    private static final String STRUCTURE_PIECE_MAIN = "main";

    // 八塔蓝图按 [深度][高度][宽度] 存储。正面底层中央的一格钚锑管道换为控制器。
    private static final int horizontalOffSet = 40;
    private static final int verticalOffSet = 72;
    private static final int depthOffSet = 0;

    private static IStructureDefinition<OTEExtraLargeAntimonyFieldGenerator> STRUCTURE_DEFINITION;

    private boolean addTransmitter(IGregTechTileEntity tile, int texture) {
        if (!(tile.getMetaTileEntity() instanceof OTEAntimonyFieldTransmitterHatch hatch)) return false;
        hatch.setStructureCasing(texture);
        hatch.updateCraftingIcon(getMachineCraftingIcon(), getBaseMetaTileEntity());
        return transmitters.add(hatch);
    }

    private void clearTransmitters() {
        broadcastField(0);
        for (var hatch : transmitters) hatch.setStructureCasing(0);
        clearCraftingIcons(transmitters);
        transmitters.clear();
    }

    @Override
    protected void onStructureCheckFinished(IGregTechTileEntity tile) {
        super.onStructureCheckFinished(tile);
        if (!mMachine) {
            collapse();
            clearTransmitters();
        }
    }

    @Override
    public void clearHatches() {
        clearTransmitters();
        super.clearHatches();
    }

    @Override
    protected IAlignmentLimits getInitialAlignmentLimits() {
        return (direction, rotation, flip) -> direction != ForgeDirection.UNKNOWN && direction.offsetY == 0
            && rotation.isNotRotated()
            && flip.isNotFlipped();
    }

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        if (!checkPiece(STRUCTURE_PIECE_MAIN, horizontalOffSet, verticalOffSet, depthOffSet, errors)) return;
        if (getExoticAndNormalEnergyHatchList().isEmpty()) errors.add(StructureErrors.missingHatch(Energy));
        if (InputHatch.count(this) == 0) errors.add(StructureErrors.missingHatch(InputHatch));
        if (errors.isEmpty()) repairMachine();
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        repairMachine();
        if (!hintsOnly && OTHCreativeBuild.submit(
            this,
            stackSize,
            STRUCTURE_PIECE_MAIN,
            horizontalOffSet,
            verticalOffSet,
            depthOffSet,
            new CreativePlacement(stackSize))) return;
        buildPiece(STRUCTURE_PIECE_MAIN, stackSize, hintsOnly, horizontalOffSet, verticalOffSet, depthOffSet);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        if (this.mMachine) return -1;
        int realBudget = elementBudget >= 200 ? elementBudget : Math.min(200, elementBudget * 5);
        return survivalBuildPiece(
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
        return new String[] { AQUA + text("otht.con") + ":", WHITE + text("ote.cm.xlafg.2"),
            LIGHT_PURPLE + text("ote.cm.xlafg.quip"), GOLD + text("ote.cm.xlafg.0") };
    }

    // GT 的仓室 placeBlock 即使拒绝放置也会强制整机复检。普通创造搭建直接复用链尾机壳。
    private static final class ServicePosition {

        static final IStructureElement<OTEExtraLargeAntimonyFieldGenerator> CASING = ofBlock(
            hyperologyCasings,
            GADOLINIUM_BERYLLIUM);
        static final IStructureElementChain<OTEExtraLargeAntimonyFieldGenerator> ELEMENT = buildHatchAdder(
            OTEExtraLargeAntimonyFieldGenerator.class).atLeast(Energy.or(ExoticEnergy), InputHatch)
                .casingIndex(hyperologyCasings.getTextureIndex(GADOLINIUM_BERYLLIUM))
                .hint(1)
                .buildAndChain(
                    buildHatchAdder(OTEExtraLargeAntimonyFieldGenerator.class)
                        .hatchClass(OTEAntimonyFieldTransmitterHatch.class)
                        .adder(OTEExtraLargeAntimonyFieldGenerator::addTransmitter)
                        .description(() -> "ote.tn.waft")
                        .casingIndex(hyperologyCasings.getTextureIndex(GADOLINIUM_BERYLLIUM))
                        .hint(1)
                        // 发功器手动安装，避免自动搭建把整座塔换成仓室。
                        .shouldReject(machine -> true)
                        .build(),
                    CASING);
    }

    private final class CreativePlacement implements OTHCreativeBuild.Placement<OTEExtraLargeAntimonyFieldGenerator> {

        // 两个必需仓最多尝试两次。发功器始终手动安装。
        private int attempts;

        CreativePlacement(ItemStack trigger) {
            attempts = trigger != null && GTStructureChannels.HATCH.hasValue(trigger) ? 2 : 0;
        }

        @Override
        public void place(IStructureElement<OTEExtraLargeAntimonyFieldGenerator> element, World world, int x, int y,
            int z, ItemStack trigger) {
            var machine = OTEExtraLargeAntimonyFieldGenerator.this;
            if (element == ServicePosition.ELEMENT) {
                if (attempts > 0 && world.isAirBlock(x, y, z)) {
                    if (getExoticAndNormalEnergyHatchList().isEmpty() || InputHatch.count(machine) == 0) {
                        attempts--;
                        if (ServicePosition.ELEMENT.fallbacks()[0].placeBlock(machine, world, x, y, z, trigger)) return;
                    } else {
                        attempts = 0;
                    }
                }
                element = ServicePosition.CASING;
            }
            element.placeBlock(machine, world, x, y, z, trigger);
        }
    }

    @Override
    public IStructureDefinition<OTEExtraLargeAntimonyFieldGenerator> getStructureDefinition() {
        if (STRUCTURE_DEFINITION == null) {
            STRUCTURE_DEFINITION = StructureDefinition.<OTEExtraLargeAntimonyFieldGenerator>builder()
                .addShape(
                    STRUCTURE_PIECE_MAIN,
                    ShapeLoader.loadCompressed(
                        "/assets/123technology/structures/ote/OTEExtraLargeAntimonyFieldGenerator_shapeMain.shape.gz"))
                .addElement('0', ofBlock(hyperologyCasings, RODIN_IV))
                .addElement('1', ofBlock(hyperologyCasings, RODIN_LUV))
                .addElement('2', ofBlock(hyperologyCasings, RODIN_ZPM))
                .addElement('3', ofBlock(hyperologyCasings, PLUTONIUM_ANTIMONY))
                .addElement('4', ofBlock(hyperologyCasings, PLUTONIUM_ANTIMONY_PIPE))
                .addElement('5', ofBlock(hyperologyCasings, EXCITATION))
                .addElement('6', ofBlock(hyperologyCasings, CONCENTRATOR))
                .addElement('7', ofBlock(hyperologyCasings, ELECTRON_GENERATOR))
                .addElement('8', ofBlock(hyperologyCasings, COLLIMATOR))
                .addElement('9', ServicePosition.ELEMENT)
                .addElement('A', Casings.IntegralFrameworkZPM.asElement())
                .addElement('B', Casings.ComputerCasing.asElement())
                .addElement('C', ofBlock(Loaders.componentAssemblylineCasing, 6))
                // GT5U 5.09.54.265 的 ZPM 绕组枚举指向基座，实际绕组为 BA0:9。
                .addElement('D', ofBlock(sBlockCasingsBA0, 9))
                .addElement('E', Casings.TriniumCoilBlock.asElement())
                .addElement('F', Casings.VanadiumRedoxPowerCellZPM.asElement())
                .addElement('G', ofBlock(ItemRegistry.bw_glasses[0], 5))
                .addElement('H', Casings.FusionMachineCasingMKII.asElement())
                .build();
        }
        return STRUCTURE_DEFINITION;
    }

    // ===================== Tooltip =====================

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        final MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        tt.addMachineType(DARK_PURPLE + BOLD + text("ote.tm.xlafg.0"))
            .addInfo(AQUA + STRIKETHROUGH + text("ote.tm.xlafg.1"))
            .addInfo(RED + text("ote.tm.xlafg.2"))
            .addInfo(RED + text("ote.tm.xlafg.4"))
            .addInfo(YELLOW + text("ote.tm.xlafg.formula"))
            .addSeparator()
            .addInfo(signature("ExtraLargeAntimonyFieldGenerator"))
            .addStructureInfo(AQUA + text("ote.tn.xlafg"))
            .beginStructureBlock(81, 73, 81, false)
            .addController(RED + text("oth.hint.bottom_center"))
            .addCasing("256", casing(RODIN_IV), false)
            .addCasing("128", casing(RODIN_LUV), false)
            .addCasing("512", casing(RODIN_ZPM), false)
            .addCasing("8812", casing(PLUTONIUM_ANTIMONY), false)
            .addCasing("24107", casing(PLUTONIUM_ANTIMONY_PIPE), false)
            .addCasing("2624", casing(EXCITATION), false)
            .addCasing("32", casing(CONCENTRATOR), false)
            .addCasing("312", casing(ELECTRON_GENERATOR), false)
            .addCasing("1416", casing(COLLIMATOR), false)
            .addCasing("2000", Casings.IntegralFrameworkZPM.getLocalizedName(), false)
            .addCasing("512", Casings.ComputerCasing.getLocalizedName(), false)
            .addCasing("32", new ItemStack(Loaders.componentAssemblylineCasing, 1, 6).getDisplayName(), false)
            .addCasing("1232", new ItemStack(sBlockCasingsBA0, 1, 9).getDisplayName(), false)
            .addCasing("64", Casings.TriniumCoilBlock.getLocalizedName(), false)
            .addCasing("32", Casings.VanadiumRedoxPowerCellZPM.getLocalizedName(), false)
            .addCasing("6026", new ItemStack(ItemRegistry.bw_glasses[0], 1, 5).getDisplayName(), false)
            .addCasing("512", Casings.FusionMachineCasingMKII.getLocalizedName(), false)
            .addCasing("0-16994", casing(GADOLINIUM_BERYLLIUM), false)
            .addEnergyHatch("1-16995", text("ote.cm.xlafg.power"), 1)
            .addInputHatch("1-16995", casing(GADOLINIUM_BERYLLIUM), 1)
            .addOtherStructurePart(text("ote.tn.waft"), text("ote.cm.xlafg.1"), 1)
            .toolTipFinisher();
        return tt;
    }

    // ===================== Standard Overrides =====================

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new OTEExtraLargeAntimonyFieldGenerator(this.mName);
    }

    // ===================== Textures =====================

    private static final ITexture FRONT = OTHSingleMachineBase.othFrontOverlay("hyperology", false);
    private static final ITexture FRONT_ACTIVE = OTHSingleMachineBase.othFrontOverlay("hyperology", true);

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection facing,
        int colorIndex, boolean aActive, boolean aRedstone) {
        ITexture casing = Textures.BlockIcons
            .getCasingTextureForId(hyperologyCasings.getTextureIndex(GADOLINIUM_BERYLLIUM));
        return side == facing ? new ITexture[] { casing, aActive ? FRONT_ACTIVE : FRONT } : new ITexture[] { casing };
    }
}
