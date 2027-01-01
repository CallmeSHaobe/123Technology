package com.newmaa.othtech.common.machine;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlocksTiered;
import static com.newmaa.othtech.common.machine.machineclass.NuclearBlastCalculator.EV;
import static com.newmaa.othtech.common.machine.machineclass.NuclearBlastCalculator.UHV;
import static com.newmaa.othtech.utils.OTHChatFormatting.*;
import static com.newmaa.othtech.utils.OTHLocalization.format;
import static com.newmaa.othtech.utils.OTHLocalization.text;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

import org.apache.commons.lang3.tuple.Pair;
import org.jetbrains.annotations.NotNull;

import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;
import com.newmaa.othtech.common.item.itemMisc.ItemNuclearBlastBattery;
import com.newmaa.othtech.common.machine.machineclass.NuclearBlastCalculator;
import com.newmaa.othtech.common.machine.machineclass.NuclearBlastFuel;
import com.newmaa.othtech.common.machine.machineclass.OTHMultiMachineBase;
import com.newmaa.othtech.utils.ShapeLoader;

import gregtech.api.GregTechAPI;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.recipe.check.SimpleCheckRecipeResult;
import gregtech.api.render.TextureFactory;
import gregtech.api.structure.error.StructureError;
import gregtech.api.structure.error.StructureErrors;
import gregtech.api.util.MultiblockTooltipBuilder;
import ic2.api.item.ElectricItem;
import ic2.api.item.IElectricItem;
import ic2.core.ExplosionIC2;
import ic2.core.Ic2Items;
import ic2.core.block.reactor.tileentity.TileEntityNuclearReactorElectric;
import ic2.core.init.MainConfig;
import ic2.core.util.ConfigUtil;

@IMetaTileEntity.SkipGenerateDescription
public class OTENuclearBlastGenerator extends OTHMultiMachineBase<OTENuclearBlastGenerator> {

    // ===================== Tuning Constants =====================

    private static final int POLLUTION_PER_SECOND = 0;
    private int casingTier;

    // ===================== Constructors =====================

    public OTENuclearBlastGenerator(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public OTENuclearBlastGenerator(String aName) {
        super(aName);
    }

    // ===================== Machine Parameters =====================

    @Override
    protected boolean isEnablePerfectOverclock() {
        return false;
    }

    @Override
    public int getMaxParallelRecipes() {
        return 1;
    }

    @Override
    protected float getSpeedBonus() {
        return 1F;
    }

    @Override
    public int getPollutionPerSecond(ItemStack stack) {
        return POLLUTION_PER_SECOND;
    }

    @Override
    public float getExplosionResistance(ForgeDirection side) {
        // BlockMachines queries this per tile. Protect just the controller, including its charging slot.
        return Float.MAX_VALUE;
    }

    // ===================== Processing Logic =====================

    @Override
    protected boolean shouldCheckRecipeThisTick(long tick) {
        // The IC2 reactor's own inventory changes do not notify a GT controller.
        return super.shouldCheckRecipeThisTick(tick) || tick % 20 == 0;
    }

    @Override
    @NotNull
    public CheckRecipeResult checkProcessing() {
        // GT requests the next cycle immediately after outputAfterRecipe, even if this blast broke the shell.
        if (!mMachine) return CheckRecipeResultRegistry.NO_RECIPE;
        ItemStack target = getControllerSlot();
        if (!canCharge(target)) return SimpleCheckRecipeResult.ofFailure("nbg.no_target");
        TileEntityNuclearReactorElectric reactor = findReactor(getBaseMetaTileEntity());
        if (reactor == null) return CheckRecipeResultRegistry.NO_FUEL_FOUND;
        NuclearBlastFuel batch = NuclearBlastFuel.scan(reactor);
        if (batch.isEmpty()) return CheckRecipeResultRegistry.NO_FUEL_FOUND;
        if (batch.requiredEU() > 0 && !isBattery(target)) return SimpleCheckRecipeResult.ofFailure("nbg.no_battery");

        // GT persists both progress counters. Do not reserve rods or snapshot the charging slot at startup.
        lEUt = 0;
        mEfficiency = 10000;
        mMaxProgresstime = NuclearBlastCalculator.DURATION_TICKS;
        return CheckRecipeResultRegistry.GENERATING;
    }

    @Override
    protected void outputAfterRecipe() {
        IGregTechTileEntity base = getBaseMetaTileEntity();
        if (!base.isServerSide() || !checkStructure(true, base)) return;
        TileEntityNuclearReactorElectric reactor = findReactor(base);
        if (reactor == null) return;

        NuclearBlastFuel batch = NuclearBlastFuel.scan(reactor);
        if (batch.isEmpty()) return;
        // Pay before crediting ordinary rods, even in a mixed batch. Re-read the slot after the fuse.
        if (batch.requiredEU() > 0 && !payForGlowstone(batch.requiredEU())) {
            NuclearBlastFuel.destroyFuel(reactor);
            reactor.markDirty();
            base.markDirty();
            base.getWorld()
                .playSoundEffect(
                    base.getXCoord() + 0.5D,
                    base.getYCoord() + 0.5D,
                    base.getZCoord() + 0.5D,
                    "123technology:machines.abstract_sanctum",
                    1.0F,
                    1.0F);
            return;
        }
        batch.deplete(reactor);
        reactor.markDirty();
        chargeControllerItem(batch.recoveredEU(casingTier));
        base.markDirty();

        if (casingTier == UHV || !ConfigUtil.getBool(MainConfig.get(), "protection/enableNuke")) return;
        float power = batch.explosionPower(casingTier);
        if (power > 0) {
            // The machine already ran its 100-tick fuse. The nuclear overload defaults to zero radiation.
            new ExplosionIC2(
                base.getWorld(),
                null,
                reactor.xCoord + 0.5D,
                reactor.yCoord + 0.5D,
                reactor.zCoord + 0.5D,
                power,
                0.05F,
                ExplosionIC2.Type.Nuclear).doExplosion();
            checkStructure(true, base);
        }
    }

    private static boolean isBattery(ItemStack stack) {
        return stack != null && stack.stackSize == 1
            && stack.getItem() instanceof IElectricItem item
            && item.canProvideEnergy(stack);
    }

    private boolean payForGlowstone(long requiredEU) {
        ItemStack stack = getControllerSlot();
        // Swapping in a tool during the fuse cannot pay for the rods or destroy the tool.
        if (!isBattery(stack) || !canCharge(stack)) return false;
        if (ElectricItem.manager.discharge(stack, requiredEU, Integer.MAX_VALUE, true, true, false) >= requiredEU) {
            return true;
        }
        setInventorySlotContents(getControllerSlotIndex(), null);
        return false;
    }

    private boolean canCharge(ItemStack stack) {
        if (stack == null || stack.stackSize != 1 || !(stack.getItem() instanceof IElectricItem item)) return false;
        int tier = item.getTier(stack);
        return tier != Integer.MAX_VALUE && item.getMaxCharge(stack) > 0
            && NuclearBlastCalculator.acceptsTier(casingTier, tier);
    }

    private void chargeControllerItem(long recoveredEU) {
        ItemStack stack = getControllerSlot();
        // Removing the target while the fuse runs wastes the charge but never cancels the blast.
        if (!canCharge(stack) || recoveredEU <= 0) return;
        if (stack.getItem() instanceof ItemNuclearBlastBattery battery) {
            battery.chargeFromBlast(stack, recoveredEU);
            return;
        }
        IElectricItem item = (IElectricItem) stack.getItem();
        double room = item.getMaxCharge(stack) - ElectricItem.manager.getCharge(stack);
        if (room > 0) {
            ElectricItem.manager.charge(
                stack,
                Math.min(room, recoveredEU),
                casingTier == UHV ? Integer.MAX_VALUE : casingTier,
                true,
                false);
        }
    }

    @Override
    protected boolean supportsSlotAutomation(int slot) {
        return slot == getControllerSlotIndex();
    }

    @Override
    public boolean allowPutStack(IGregTechTileEntity base, int slot, ForgeDirection side, ItemStack stack) {
        return supportsSlotAutomation(slot) && canCharge(stack);
    }

    // ===================== Structure =====================

    private static final String STRUCTURE_PIECE_MAIN = "main";
    private static final String STRUCTURE_PIECE_REACTOR = "reactor";
    private static final int H_OFFSET = 2;
    private static final int V_OFFSET = 3;
    private static final int D_OFFSET = 0;
    // The single-block placement pass starts at (2, 2, 2) in the main shape.
    private static final int REACTOR_H_OFFSET = H_OFFSET - 2;
    private static final int REACTOR_V_OFFSET = V_OFFSET - 2;
    private static final int REACTOR_D_OFFSET = D_OFFSET - 2;
    private static IStructureDefinition<OTENuclearBlastGenerator> STRUCTURE_DEFINITION;

    @Override
    public void checkMachine(IGregTechTileEntity base, ItemStack stack, List<StructureError> errors) {
        casingTier = 0;
        if (!checkPiece(STRUCTURE_PIECE_MAIN, H_OFFSET, V_OFFSET, D_OFFSET, errors)) return;
        if (findReactor(base) == null) {
            errors.add(StructureErrors.of("ote.cm.nbg.1"));
            return;
        }
        repairMachine();
    }

    private TileEntityNuclearReactorElectric findReactor(IGregTechTileEntity base) {
        int[] offset = new int[3];
        getExtendedFacing()
            .getWorldOffset(new int[] { -REACTOR_H_OFFSET, -REACTOR_V_OFFSET, -REACTOR_D_OFFSET }, offset);
        TileEntity tile = base.getWorld()
            .getTileEntity(base.getXCoord() + offset[0], base.getYCoord() + offset[1], base.getZCoord() + offset[2]);
        return tile instanceof TileEntityNuclearReactorElectric reactor && !reactor.isInvalid()
            && reactor.getReactorSize() == 9 ? reactor : null;
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        repairMachine();
        buildPiece(STRUCTURE_PIECE_MAIN, stackSize, hintsOnly, H_OFFSET, V_OFFSET, D_OFFSET);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        if (mMachine) return -1;
        if (elementBudget <= 0) return 0;
        int realBudget = elementBudget >= 200 ? elementBudget : Math.min(200, elementBudget * 5);
        // NEI also uses survival placement. IC2 rejects the first chamber in scan order until its core exists.
        int reactorBuilt = survivalBuildPiece(
            STRUCTURE_PIECE_REACTOR,
            stackSize,
            REACTOR_H_OFFSET,
            REACTOR_V_OFFSET,
            REACTOR_D_OFFSET,
            realBudget,
            env,
            false);
        if (reactorBuilt == 0) return 0;
        // A completed piece returns -1. The main pass skips the installed reactor.
        int mainBuilt = survivalBuildPiece(
            STRUCTURE_PIECE_MAIN,
            stackSize,
            H_OFFSET,
            V_OFFSET,
            D_OFFSET,
            realBudget - Math.max(0, reactorBuilt),
            env,
            false);
        int built = reactorBuilt > 0 ? reactorBuilt + Math.max(0, mainBuilt) : mainBuilt;
        if (built > 0) checkStructure(true, getBaseMetaTileEntity());
        return built;
    }

    @Override
    public String[] getStructureDescription(ItemStack stackSize) {
        return new String[] { AQUA + text("otht.con") + ":", text("ote.cm.nbg.0"), text("ote.cm.nbg.1"),
            text("ote.cm.nbg.2") };
    }

    @Override
    public IStructureDefinition<OTENuclearBlastGenerator> getStructureDefinition() {
        if (STRUCTURE_DEFINITION == null) {
            List<Pair<Block, Integer>> casings = new ArrayList<>();
            for (int tier = EV; tier <= UHV; tier++) casings.add(Pair.of(GregTechAPI.sBlockCasings1, tier));
            STRUCTURE_DEFINITION = StructureDefinition.<OTENuclearBlastGenerator>builder()
                .addShape(STRUCTURE_PIECE_REACTOR, new String[][] { { "C" } })
                .addShape(
                    STRUCTURE_PIECE_MAIN,
                    ShapeLoader.loadCompressed(
                        "/assets/123technology/structures/ote/OTENuclearBlastGenerator_shapeMain.shape.gz"))
                .addElement('A', ofBlock(GregTechAPI.sBlockReinforced, 13))
                .addElement('B', ofBlock(GregTechAPI.sBlockCasings2, 0))
                .addElement('G', ofBlock(GregTechAPI.sBlockGlass1, 10))
                .addElement('V', ofBlock(GregTechAPI.sBlockCasings3, 11))
                .addElement(
                    'T',
                    ofBlocksTiered(
                        (block, meta) -> block == GregTechAPI.sBlockCasings1 && meta >= EV && meta <= UHV ? meta : null,
                        casings,
                        0,
                        (machine, tier) -> machine.casingTier = tier,
                        machine -> machine.casingTier))
                .addElement(
                    'C',
                    ofBlock(
                        Block.getBlockFromItem(Ic2Items.nuclearReactor.getItem()),
                        Ic2Items.nuclearReactor.getItemDamage()))
                .addElement(
                    'H',
                    ofBlock(
                        Block.getBlockFromItem(Ic2Items.reactorChamber.getItem()),
                        Ic2Items.reactorChamber.getItemDamage()))
                .build();
        }
        return STRUCTURE_DEFINITION;
    }

    // ===================== Tooltip =====================

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        return new MultiblockTooltipBuilder().addMachineType(text("ote.tm.nbg.0"))
            .addInfo(text("ote.tm.nbg.1"))
            .addInfo(text("ote.tm.nbg.2"))
            .addInfo(RED + text("ote.tm.nbg.3"))
            .addInfo(text("ote.tm.nbg.4"))
            .addInfo(GRAY + text("ote.tm.nbg.5"))
            .addInfo(YELLOW + format("ote.tm.nbg.6", NuclearBlastFuel.GLOWSTONE_ROD_EU))
            .addInfo(RED + text("ote.tm.nbg.7"))
            .addPollutionAmount(POLLUTION_PER_SECOND)
            .addSeparator()
            .addInfo(GREEN + "123Technology - " + DARK_RED + "Nuclear Blast Generator")
            .beginStructureBlock(5, 5, 5, false)
            .addController(text("ote.tn.nbg"))
            .addStructureInfo(text("ote.cm.nbg.0"))
            .addStructureInfo(text("ote.cm.nbg.1"))
            .addStructureInfo(text("ote.cm.nbg.2"))
            .addStructureInfo(text("ote.cm.nbg.3"))
            .addStructureInfo(text("ote.cm.nbg.4"))
            .toolTipFinisher();
    }

    // ===================== Standard Overrides =====================

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity base) {
        return new OTENuclearBlastGenerator(mName);
    }

    // ===================== Textures =====================

    @Override
    public ITexture[] getTexture(IGregTechTileEntity base, ForgeDirection side, ForgeDirection facing, int colorIndex,
        boolean active, boolean redstone) {
        ITexture casing = TextureFactory.of(
            Block.getBlockFromItem(Ic2Items.nuclearReactor.getItem()),
            Ic2Items.nuclearReactor.getItemDamage(),
            side);
        if (side != facing) return new ITexture[] { casing };
        return new ITexture[] { casing, TextureFactory.builder()
            .addIcon(
                active ? Textures.BlockIcons.OVERLAY_FRONT_NUCLEAR_REACTOR_ACTIVE
                    : Textures.BlockIcons.OVERLAY_FRONT_NUCLEAR_REACTOR)
            .extFacing()
            .build() };
    }
}
