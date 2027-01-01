package com.newmaa.othtech.common.machine;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlocksTiered;
import static com.newmaa.othtech.utils.OTHChatFormatting.*;
import static com.newmaa.othtech.utils.OTHLocalization.text;
import static goodgenerator.loader.Loaders.componentAssemblylineCasing;
import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.enums.HatchElement.ExoticEnergy;
import static gregtech.api.enums.HatchElement.InputBus;
import static gregtech.api.enums.HatchElement.InputHatch;
import static gregtech.api.enums.HatchElement.OutputBus;
import static gregtech.api.enums.HatchElement.OutputHatch;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.chainAllGlasses;
import static gregtech.api.util.GTStructureUtility.ofCoil;
import static tectech.thing.casing.TTCasingsContainer.sBlockCasingsBA0;
import static tectech.thing.casing.TTCasingsContainer.sBlockCasingsTT;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraftforge.common.util.ForgeDirection;

import org.apache.commons.lang3.tuple.Pair;

import com.google.common.io.ByteArrayDataInput;
import com.gtnewhorizon.structurelib.alignment.IAlignmentLimits;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.IStructureElement;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;
import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.client.effects.MachineEffects;
import com.newmaa.othtech.client.effects.WireChamberRenderer;
import com.newmaa.othtech.common.machine.gui.OTESuperconductorWireGui;
import com.newmaa.othtech.common.machine.machineclass.OTHMultiMachineBase;
import com.newmaa.othtech.common.machine.machineclass.OTHProcessingLogic;
import com.newmaa.othtech.common.recipemap.Recipemaps;
import com.newmaa.othtech.utils.ShapeLoader;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.casing.Casings;
import gregtech.api.enums.HeatingCoilLevel;
import gregtech.api.enums.Textures;
import gregtech.api.enums.VoltageIndex;
import gregtech.api.interfaces.IIconContainer;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.ProcessingLogic;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.SimpleCheckRecipeResult;
import gregtech.api.render.TextureFactory;
import gregtech.api.structure.error.StructureError;
import gregtech.api.structure.error.StructureErrors;
import gregtech.api.util.GTByteBuffer;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.common.misc.GTStructureChannels;
import gregtech.common.render.IMTERenderer;
import io.netty.buffer.ByteBuf;
import tectech.thing.casing.BlockGTCasingsTT;

@IMetaTileEntity.SkipGenerateDescription
@IMetaTileEntity.SkipGenerateName
public class OTESuperconductorWire extends OTHMultiMachineBase<OTESuperconductorWire> implements IMTERenderer {

    // ===================== Tuning Constants =====================

    private static final int MIN_COMPONENT_TIER = VoltageIndex.UV;
    private static final int UV_PARALLEL = 1024;
    private static final int PERFECT_COMPONENT_TIER = VoltageIndex.UMV;
    private static final int PERFECT_COIL_TIER = 14;
    private static final int DURATION_REDUCTION_PERCENT = 6;

    // ===================== Constructors =====================

    public OTESuperconductorWire(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public OTESuperconductorWire(String aName) {
        super(aName);
    }

    // ===================== NBT =====================

    private boolean animationDisabled;

    @Override
    public void saveNBTData(NBTTagCompound nbt) {
        super.saveNBTData(nbt);
        nbt.setBoolean("wireAnimationDisabled", animationDisabled);
        if (mMaxProgresstime > 0 && recipeDisplay != null) nbt.setTag("wireRecipeDisplay", recipeDisplay);
    }

    @Override
    public void loadNBTData(NBTTagCompound nbt) {
        super.loadNBTData(nbt);
        animationDisabled = nbt.getBoolean("wireAnimationDisabled");
        recipeDisplay = nbt.hasKey("wireRecipeDisplay") ? nbt.getCompoundTag("wireRecipeDisplay") : null;
    }

    // ===================== Machine Parameters =====================

    private int coilTier() {
        // GT counts from zero. The hologram channel starts at 1 for Cupronickel.
        return Math.max(0, coilLevel.getTier() + 1);
    }

    @Override
    protected boolean isEnablePerfectOverclock() {
        return componentTier >= PERFECT_COMPONENT_TIER && coilTier() >= PERFECT_COIL_TIER;
    }

    @Override
    public int getMaxParallelRecipes() {
        // Each tier above UV quadruples capacity. MAX reaches 4,194,304.
        return componentTier < MIN_COMPONENT_TIER ? 0 : UV_PARALLEL << (2 * (componentTier - MIN_COMPONENT_TIER));
    }

    @Override
    protected float getSpeedBonus() {
        return (100 - coilTier() * DURATION_REDUCTION_PERCENT) / 100F;
    }

    @Override
    public RecipeMap<?> getRecipeMap() {
        return Recipemaps.FAST_SUPERCONDUCTOR;
    }

    // ===================== Recipe Processing and Display =====================

    private GTRecipe displayedRecipe;
    private NBTTagCompound recipeDisplay;

    @Override
    protected ProcessingLogic createProcessingLogic() {
        return new OTHProcessingLogic() {

            @Override
            public CheckRecipeResult process() {
                setEuModifier(getEuModifier());
                setSpeedBonus(getSpeedBonus());
                setOverclock(isEnablePerfectOverclock() ? 4 : 2, 4);
                return super.process();
            }

            @Override
            protected CheckRecipeResult validateRecipe(GTRecipe recipe) {
                // chainAllGlasses supplies the block's voltage tier. Channel indices also include lower-tier variants.
                if (GTUtility.getTier(recipe.mEUt) > glassTier) return SimpleCheckRecipeResult.ofFailure("glassErr");
                return super.validateRecipe(recipe);
            }

            @Override
            protected CheckRecipeResult onRecipeStart(GTRecipe recipe) {
                // Capture only a successful match, including locked recipes and ME inputs.
                if (displayedRecipe != recipe) {
                    displayedRecipe = recipe;
                    recipeDisplay = new NBTTagCompound();
                    // The three moving parts are the base wire, tiny pipe and pump.
                    int slot = 0;
                    for (ItemStack input : recipe.mInputs) {
                        if (input == null || GTUtility.isAnyIntegratedCircuit(input)) continue;
                        recipeDisplay.setTag("input" + slot++, input.writeToNBT(new NBTTagCompound()));
                        if (slot == 3) break;
                    }
                    ItemStack output = recipe.getOutput(0);
                    if (output != null) recipeDisplay.setTag("output", output.writeToNBT(new NBTTagCompound()));
                    var fluid = recipe.getRepresentativeFluidInput(0);
                    if (fluid != null) recipeDisplay.setTag("bath", fluid.writeToNBT(new NBTTagCompound()));
                }
                return super.onRecipeStart(recipe);
            }
        }.setMaxParallelSupplier(this::getLimitedMaxParallel);
    }

    // ===================== Animation =====================

    private static final int CHAMBER_DEPTH = 11;
    private static final int MIN_ANIMATION_TICKS = 20;
    private static final int FULL_ANIMATION_TICKS = 40;
    private static final int FILL_TICKS = 48;
    private static final int FINISH_TICKS = 80;
    private static final int NORMAL_TICKS = FILL_TICKS + FINISH_TICKS;
    private static final int SYNC_INTERVAL = 20;
    private boolean chamberVisible;
    private NBTTagCompound visibleRecipe;
    private long animationStart;
    private int animationDuration;

    @SideOnly(Side.CLIENT)
    private long clientStart;
    @SideOnly(Side.CLIENT)
    private boolean waitingForFinish;
    @SideOnly(Side.CLIENT)
    private WireChamberRenderer.Workpiece workpiece;
    @SideOnly(Side.CLIENT)
    private long lastRenderSync;

    @Override
    protected OTESuperconductorWireGui getGui() {
        return new OTESuperconductorWireGui(this);
    }

    public boolean isAnimationEnabled() {
        return !animationDisabled;
    }

    public void setAnimationEnabled(boolean enabled) {
        animationDisabled = !enabled;
        markDirty();
    }

    @Override
    public void onPostTick(IGregTechTileEntity base, long tick) {
        super.onPostTick(base, tick);
        if (!base.isServerSide()) return;
        if (mMaxProgresstime <= 0) {
            displayedRecipe = null;
            recipeDisplay = null;
        }
        boolean visible = mMachine && isAnimationEnabled();
        boolean changed = visible != chamberVisible;
        chamberVisible = visible;
        // A stream of very short batches shares one readable absorption shot. Sample the live
        // recipe at the next boundary instead of queuing an animation for every completed batch.
        long elapsed = tick - animationStart;
        boolean finishingShot = visibleRecipe != null && elapsed < MIN_ANIMATION_TICKS;
        NBTTagCompound running = base.isActive() ? recipeDisplay : null;
        if (!visible || (!finishingShot && running == null)) {
            changed |= visibleRecipe != null;
            visibleRecipe = null;
            animationDuration = 0;
        } else if (!finishingShot && (visibleRecipe != running || elapsed >= animationDuration)) {
            visibleRecipe = running;
            animationStart = tick;
            animationDuration = Math.max(MIN_ANIMATION_TICKS, mMaxProgresstime - mProgresstime);
            changed = true;
        }
        // Release the full chamber on the server's timeline, even if the server is running slowly.
        boolean finish = animationDuration > NORMAL_TICKS && elapsed == animationDuration - FINISH_TICKS;
        if (changed || finish || (visible && tick % SYNC_INTERVAL == 0)) sendRenderDataToClient(this);
    }

    @Override
    public void encodeRenderData(ByteBuf data) {
        data.writeBoolean(chamberVisible);
        data.writeInt(animationDuration);
        if (visibleRecipe != null) {
            data.writeInt((int) (getBaseMetaTileEntity().getTimer() - animationStart));
            ByteBufUtils.writeTag(data, visibleRecipe);
            data.writeLong(animationStart);
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void decodeRenderData(ByteArrayDataInput data) {
        lastRenderSync = MachineEffects.clientTicks();
        chamberVisible = data.readBoolean();
        animationDuration = data.readInt();
        if (animationDuration == 0) {
            workpiece = null;
            waitingForFinish = false;
            return;
        }
        int elapsed = data.readInt();
        NBTTagCompound snapshot = GTByteBuffer.readCompoundTagFromGreggyByteBuf(data);
        long cycle = data.readLong();
        boolean hold = animationDuration > NORMAL_TICKS && elapsed < animationDuration - FINISH_TICKS;
        // Only a new shot or the end of a hold can set the clock. Heartbeats never rewind motion.
        if (workpiece == null || cycle != animationStart) {
            animationStart = cycle;
            clientStart = lastRenderSync - elapsed;
            workpiece = new WireChamberRenderer.Workpiece(snapshot);
        } else if (waitingForFinish && !hold) {
            clientStart = lastRenderSync - elapsed;
        }
        waitingForFinish = hold;
    }

    // Map game ticks to the original poses. The bath is full at .35 and the arms start merging at .41.
    private double animationProgress(double elapsed) {
        if (animationDuration == 0) return 0;
        if (animationDuration > NORMAL_TICKS) {
            if (waitingForFinish) return Math.min(elapsed, FILL_TICKS) / NORMAL_TICKS;
            elapsed -= animationDuration - NORMAL_TICKS;
        }
        int duration = Math.min(animationDuration, NORMAL_TICKS);
        if (elapsed >= duration) return 0;
        // Leave the product enough time to appear and clear, even on a one-second shot.
        double reveal = Math.max(7, duration * .10);
        double processing = duration - reveal;
        if (elapsed >= processing) return .90 + .10 * (elapsed - processing) / reveal;
        double start = duration < FULL_ANIMATION_TICKS ? .55 : 0;
        return start + (.90 - start) * elapsed / processing;
    }

    @Override
    public AxisAlignedBB getRenderBoundingBox(int x, int y, int z) {
        ForgeDirection front = getBaseMetaTileEntity().getFrontFacing();
        int cx = x - front.offsetX * CHAMBER_DEPTH;
        int cz = z - front.offsetZ * CHAMBER_DEPTH;
        return AxisAlignedBB.getBoundingBox(cx - 3, y + 4, cz - 3, cx + 4, y + 11, cz + 4);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void renderTESR(double x, double y, double z, float partialTicks) {
        if (!chamberVisible) return;
        var base = getBaseMetaTileEntity();
        // A player outside the sync radius may have missed the stop or disassembly packet.
        long now = MachineEffects.clientTicks();
        if (now - lastRenderSync > 3 * SYNC_INTERVAL) return;
        var front = base.getFrontFacing();
        double progress = animationProgress(now - clientStart + (double) partialTicks);
        WireChamberRenderer.INSTANCE.render(
            x + .5 - front.offsetX * CHAMBER_DEPTH,
            y + 7.5,
            z + .5 - front.offsetZ * CHAMBER_DEPTH,
            progress,
            animationDuration < FULL_ANIMATION_TICKS,
            workpiece);
    }

    // ===================== Structure =====================

    private static final String STRUCTURE_PIECE_MAIN = "main";
    private static final int HORIZONTAL_OFFSET = 15;
    private static final int VERTICAL_OFFSET = 13;
    private static final int DEPTH_OFFSET = 0;
    private static IStructureDefinition<OTESuperconductorWire> structureDefinition;
    private int glassTier = -1;
    private int componentTier = -1;
    private HeatingCoilLevel coilLevel = HeatingCoilLevel.None;

    @Override
    protected IAlignmentLimits getInitialAlignmentLimits() {
        // The chamber is always upright.
        return (direction, rotation, flip) -> direction != ForgeDirection.UNKNOWN && direction.offsetY == 0
            && rotation.isNotRotated()
            && flip.isNotFlipped();
    }

    @Override
    public void checkMachine(IGregTechTileEntity tile, ItemStack stack, List<StructureError> errors) {
        glassTier = -1;
        componentTier = -1;
        coilLevel = HeatingCoilLevel.None;
        if (!checkPiece(STRUCTURE_PIECE_MAIN, HORIZONTAL_OFFSET, VERTICAL_OFFSET, DEPTH_OFFSET, errors)) return;
        if (componentTier < MIN_COMPONENT_TIER) errors.add(StructureErrors.of("ote.cm.swc.minimum_casing"));
        checkHasAnyEnergy(errors);
        checkHasInputBus(errors);
        checkHasInputHatch(errors);
        checkHasOutputBus(errors);
        if (!errors.isEmpty()) return;
        repairMachine();
        mSoftMallet = true;
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        repairMachine();
        buildPiece(STRUCTURE_PIECE_MAIN, stackSize, hintsOnly, HORIZONTAL_OFFSET, VERTICAL_OFFSET, DEPTH_OFFSET);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        if (this.mMachine) return -1;
        int realBudget = elementBudget >= 200 ? elementBudget : Math.min(200, elementBudget * 5);

        return this.survivalBuildPiece(
            STRUCTURE_PIECE_MAIN,
            stackSize,
            HORIZONTAL_OFFSET,
            VERTICAL_OFFSET,
            DEPTH_OFFSET,
            realBudget,
            env,
            false,
            true);
    }

    private static IStructureElement<OTESuperconductorWire> componentCasings() {
        // Distinct previews let the projector enumerate every tier. The UV minimum applies only to formation.
        List<Pair<Block, Integer>> casings = new ArrayList<>(VoltageIndex.MAX);
        for (int tier = 1; tier <= VoltageIndex.MAX; tier++) {
            casings.add(Pair.of(componentAssemblylineCasing, tier - 1));
        }
        return GTStructureChannels.COMPONENT_ASSEMBLYLINE_CASING.use(ofBlocksTiered((block, meta) -> {
            int tier = meta + 1;
            return block == componentAssemblylineCasing && tier >= 1 && tier <= VoltageIndex.MAX ? tier : null;
        }, casings, -1, (machine, tier) -> machine.componentTier = tier, machine -> machine.componentTier));
    }

    private boolean setCoilLevel(HeatingCoilLevel level) {
        if (level == null || level.getTier() < 0) return false;
        coilLevel = level;
        return true;
    }

    @Override
    public IStructureDefinition<OTESuperconductorWire> getStructureDefinition() {
        if (structureDefinition == null) {
            // Arc is stored as [depth][top-down row][width]. StructureLib checks '-' as air.
            String[][] arc = ShapeLoader
                .loadCompressed("/assets/123technology/structures/ote/OTESuperconductorWire_shapeArc.shape.gz");
            // Split only the two hatch layers. The same blocks elsewhere remain fixed casings.
            for (String[] rows : arc) {
                rows[rows.length - 1] = rows[rows.length - 1].replace('B', 'E');
                rows[rows.length - 3] = rows[rows.length - 3].replace('M', 'I');
            }
            structureDefinition = StructureDefinition.<OTESuperconductorWire>builder()
                .addShape(STRUCTURE_PIECE_MAIN, arc)
                .addChannel(GTStructureChannels.COMPONENT_ASSEMBLYLINE_CASING.get(), 1, VoltageIndex.MAX)
                .addElement('B', ofBlock(sBlockCasingsBA0, 6))
                .addElement('C', componentCasings())
                .addElement(
                    'E',
                    buildHatchAdder(OTESuperconductorWire.class).atLeast(Energy.or(ExoticEnergy))
                        .casingIndex(Casings.TeslaBaseCasing.getTextureId())
                        .hint(1)
                        .buildAndChain(sBlockCasingsBA0, 6))
                .addElement(
                    'G',
                    chainAllGlasses(-1, (machine, tier) -> machine.glassTier = tier, machine -> machine.glassTier))
                .addElement('H', ofBlock(sBlockCasingsTT, 0))
                .addElement(
                    'I',
                    buildHatchAdder(OTESuperconductorWire.class).atLeast(InputBus, InputHatch, OutputBus, OutputHatch)
                        .casingIndex(Casings.MolecularCasing.getTextureId())
                        .hint(2)
                        .buildAndChain(sBlockCasingsTT, 4))
                .addElement(
                    'K',
                    GTStructureChannels.HEATING_COIL
                        .use(ofCoil(OTESuperconductorWire::setCoilLevel, machine -> machine.coilLevel)))
                .addElement('M', ofBlock(sBlockCasingsTT, 4))
                .addElement('P', ofBlock(sBlockCasingsTT, 0))
                .addElement('S', ofBlock(sBlockCasingsBA0, 8))
                .addElement('T', ofBlock(sBlockCasingsBA0, 7))
                .addElement('W', ofBlock(sBlockCasingsBA0, 5))
                .build();
        }
        return structureDefinition;
    }

    @Override
    public String[] getStructureDescription(ItemStack stackSize) {
        return new String[] { AQUA + text("otht.con") + ":", text("ote.cm.swc.0"), text("ote.cm.swc.1"),
            text("ote.cm.swc.2"), text("ote.cm.swc.3"), text("ote.cm.swc.4"), text("ote.cm.swc.5"),
            text("ote.cm.swc.6"), text("ote.cm.swc.7") };
    }

    // ===================== Tooltip =====================

    @Override
    public String getLocalNameKey() {
        return "ote.tn.swc";
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        final MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        tt.addMachineType(BOLD + text("ote.tm.swc.0"))
            .addInfo(AQUA + ITALIC + BOLD + text("ote.tm.swc.1"))
            .addInfo(AQUA + ITALIC + BOLD + text("ote.tm.swc.7"))
            .addInfo(text("ote.tm.swc.6"))
            .addInfo(text("ote.tm.swc.2"))
            .addInfo(text("ote.tm.swc.3"))
            .addInfo(text("ote.tm.swc.4"))
            .addTecTechHatchInfo()
            .addSeparator()
            .addInfo(GREEN + "123Technology - " + AQUA + "Spinning Jenny - Superconductor Edition")
            .addController(getLocalName())
            .beginStructureBlock(31, 15, 28, false)
            .addStructureInfo(text("ote.cm.swc.0"))
            .addStructureInfo(text("ote.cm.swc.1"))
            .addStructureInfo(text("ote.cm.swc.2"))
            .addStructureInfo(text("ote.cm.swc.3"))
            .addStructureInfo(text("ote.cm.swc.4"))
            .addStructureInfo(text("ote.cm.swc.5"))
            .addEnergyHatch("1+", text("ote.cm.swc.6"), 1)
            .addInputBus("1+", text("ote.cm.swc.7"), 2)
            .addInputHatch("1+", text("ote.cm.swc.7"), 2)
            .addOutputBus("1+", text("ote.cm.swc.7"), 2)
            .addOutputHatch("0+", text("ote.cm.swc.7"), 2)
            .addSubChannel(GTStructureChannels.BOROGLASS)
            .addSubChannel(GTStructureChannels.COMPONENT_ASSEMBLYLINE_CASING)
            .addSubChannel(GTStructureChannels.HEATING_COIL)
            .toolTipFinisher();
        return tt;
    }

    // ===================== Standard Overrides =====================

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new OTESuperconductorWire(this.mName);
    }

    // ===================== Textures =====================

    private static IIconContainer idleFront;
    private static IIconContainer activeFront;

    @SideOnly(Side.CLIENT)
    @Override
    public void registerIcons(IIconRegister iconRegister) {
        idleFront = Textures.BlockIcons.custom(OTHTechnology.MODID, "iconsets/OVERLAY_FRONT_SPINNING_JENNY");
        activeFront = Textures.BlockIcons.custom(OTHTechnology.MODID, "iconsets/OVERLAY_FRONT_SPINNING_JENNY_ACTIVE");
        super.registerIcons(iconRegister);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public ITexture[] getTexture(IGregTechTileEntity tile, ForgeDirection side, ForgeDirection facing, int colorIndex,
        boolean active, boolean redstone) {
        ITexture casing = Textures.BlockIcons.casingTexturePages[BlockGTCasingsTT.texturePage][0];
        if (side != facing) return new ITexture[] { casing };
        return new ITexture[] { casing, TextureFactory.builder()
            .addIcon(active ? activeFront : idleFront)
            .extFacing()
            .build() };
    }
}
