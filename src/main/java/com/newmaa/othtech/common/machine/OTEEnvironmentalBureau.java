package com.newmaa.othtech.common.machine;

import static com.newmaa.othtech.common.machine.bureau.BureauStructure.MAIN;
import static com.newmaa.othtech.common.machine.bureau.BureauStructure.PORCH;
import static com.newmaa.othtech.common.machine.bureau.BureauStructure.X;
import static com.newmaa.othtech.common.machine.bureau.BureauStructure.Y;
import static com.newmaa.othtech.common.machine.bureau.BureauStructure.Z;
import static com.newmaa.othtech.utils.OTHChatFormatting.*;
import static com.newmaa.othtech.utils.OTHLocalization.text;

import java.util.Collection;
import java.util.Collections;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.jetbrains.annotations.NotNull;

import com.gtnewhorizon.structurelib.alignment.IAlignmentLimits;
import com.gtnewhorizon.structurelib.alignment.enumerable.Flip;
import com.gtnewhorizon.structurelib.alignment.enumerable.Rotation;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.newmaa.othtech.common.machine.bureau.BureauCycle;
import com.newmaa.othtech.common.machine.bureau.BureauDistrict;
import com.newmaa.othtech.common.machine.bureau.BureauEnforcement;
import com.newmaa.othtech.common.machine.bureau.BureauEvidence;
import com.newmaa.othtech.common.machine.bureau.BureauOutputs;
import com.newmaa.othtech.common.machine.bureau.BureauRecipes;
import com.newmaa.othtech.common.machine.bureau.BureauStructure;
import com.newmaa.othtech.common.machine.gui.OTEEnvironmentalBureauGui;
import com.newmaa.othtech.common.machine.machineclass.OTHMultiMachineBase;
import com.newmaa.othtech.utils.OTHMachineTooltip;

import gregtech.api.enums.ItemList;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.render.TextureFactory;
import gregtech.api.structure.error.StructureError;
import gregtech.api.structure.error.StructureErrors;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.shutdown.ShutDownReason;
import gregtech.api.util.shutdown.ShutDownReasonRegistry;
import gregtech.common.gui.modularui.multiblock.base.MTEMultiBlockBaseGui;
import gregtech.common.pollution.Pollution;

@IMetaTileEntity.SkipGenerateDescription
public class OTEEnvironmentalBureau extends OTHMultiMachineBase<OTEEnvironmentalBureau> {

    // ===================== Tuning Constants =====================

    public static final int POWER = 12;
    public static final int CIRCUIT = 24;
    private int casingTier = BureauDistrict.MIN_TIER;
    private int detectedTier;
    private BureauDistrict district = new BureauDistrict(casingTier);
    private boolean surveyDue = true;
    private boolean inspecting;
    private final BureauCycle cycle = new BureauCycle();
    private final BureauOutputs outputs = new BureauOutputs();
    private String status = "idle";
    private boolean interrupted;
    private boolean closeOffice;
    private int rewardProblem;
    private long requestedCase;
    private String feedback = "";

    // ===================== Constructors =====================

    public OTEEnvironmentalBureau(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public OTEEnvironmentalBureau(String aName) {
        super(aName);
    }

    // ===================== NBT =====================

    @Override
    public void saveNBTData(NBTTagCompound tag) {
        super.saveNBTData(tag);
        cycle.save(tag);
        outputs.save(tag);
    }

    @Override
    public void loadNBTData(NBTTagCompound tag) {
        super.loadNBTData(tag);
        cycle.load(tag);
        outputs.load(tag);
        // The floor is read from the next structure check. Only an open case can override it.
        casingTier = BureauDistrict.MIN_TIER;
        refreshDistrict();
        surveyDue = true;
        inspecting = false;
        // The file and the five-minute clock survive. A pending click and the final countdown do not.
        feedback = "";
        closeOffice = interrupted = false;
        idle("idle");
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
    public Collection<RecipeMap<?>> getAvailableRecipeMaps() {
        return Collections.singletonList(BureauRecipes.MAP);
    }

    @Override
    protected float getSpeedBonus() {
        return 1F;
    }

    @Override
    public int getPollutionPerSecond(ItemStack stack) {
        return 0;
    }

    @Override
    public boolean supportsBatchMode() {
        return false;
    }

    @Override
    public boolean supportsInputSeparation() {
        return false;
    }

    @Override
    public boolean supportsSingleRecipeLocking() {
        return false;
    }

    @Override
    public boolean supportsVoidProtection() {
        return false;
    }

    // ===================== Processing Logic =====================

    @Override
    public @NotNull CheckRecipeResult checkProcessing() {
        // There is no consumable recipe. Power loss pauses regulation and cancels an armed countdown.
        return CheckRecipeResultRegistry.NO_RECIPE;
    }

    private boolean armed() {
        ItemStack stack = getControllerSlot();
        return stack != null && stack.stackSize > 0
            && stack.getItemDamage() == CIRCUIT
            && stack.getItem() == ItemList.Circuit_Integrated.getItem();
    }

    private void idle(String reason) {
        requestedCase = 0;
        interrupted |= cycle.countdown() > 0;
        cycle.interrupt();
        status = reason;
        lEUt = 0;
        mMaxProgresstime = mProgresstime = 0;
    }

    @Override
    public void stopMachine(ShutDownReason reason) {
        idle("idle");
        // GT normally flips the work switch off on a broken structure. A pending inspection must retry on repair.
        if (reason == ShutDownReasonRegistry.STRUCTURE_INCOMPLETE && (armed() || cycle.active() || cycle.committed()))
            return;
        super.stopMachine(reason);
    }

    @Override
    public void onUnload() {
        idle("idle");
        super.onUnload();
    }

    @Override
    public void onPostTick(IGregTechTileEntity base, long tick) {
        super.onPostTick(base, tick);
        if (!base.isServerSide()) return;
        if (!mMachine) idle("idle");
        // MTEMultiBlockBase still updates its mufflers after runMachine. Remove the office only after that pass.
        if (closeOffice && mMachine && checkStructure(true, base)) {
            closeOffice = false;
            BureauEnforcement.closeOffice(
                base,
                mMufflerHatches.get(0)
                    .getBaseMetaTileEntity());
        }
    }

    @Override
    protected void runMachine(IGregTechTileEntity base, long tick) {
        World world = base.getWorld();
        // Ordinary stone does not send a GT machine update. Never run a transaction on a removed floor.
        if (BureauStructure.casingTier(world, base.getXCoord(), base.getYCoord() - 1, base.getZCoord()) != casingTier
            && !checkStructure(true, base)) {
            idle("idle");
            return;
        }
        if (cycle.committed()) {
            finishInspection(base);
            return;
        }
        if (!base.isAllowedToWork()) {
            inspecting = false;
            if (tick % BureauCycle.SECOND == 0) readPollution(base);
            idle("idle");
            return;
        }
        boolean inspection = cycle.inspect(armed());
        if (inspection
            && (requestedCase != 0 || cycle.countdown() == BureauCycle.COUNTDOWN - 1
                || mStructureChanged
                || mUpdate > 0)
            && !checkStructure(true, base)) {
            idle("idle");
            return;
        }
        // At LuV a survey reads 4,225 GT records. Reuse the same tick's snapshot for redistribution.
        boolean dailyDue = !inspection && cycle.dailyTicks() == BureauCycle.SECOND - 1;
        boolean poll = tick % BureauCycle.SECOND == 0;
        boolean survey = surveyDue || dailyDue
            || (poll && (inspection || "power".equals(status)))
            || (inspection && (!inspecting || requestedCase != 0
                || cycle.countdown() == BureauCycle.COUNTDOWN - 1
                || (districtTier() == BureauDistrict.MIN_TIER && (!cycle.active() || cycle.overdue()))));
        inspecting = inspection;
        // Waiting offices can only open an irrevocable case on fresh pollution and output readings.
        if (inspection && !cycle.active() && !survey) return;
        if (survey) {
            readPollution(base);
            surveyDue = false;
        }
        if (survey || (inspection && cycle.overdue())) {
            rewardProblem = outputs.rewardProblem(mOutputHatches, mOutputBusses);
        }
        if (inspection && (district.total() < (cycle.active() ? 1 : BureauDistrict.LIMIT) || rewardProblem != 0)) {
            idle(rewardProblem != 0 ? "storage" : "clean");
            return;
        }
        if (!drainEnergyInput(POWER)) {
            idle("power");
            return;
        }
        mEfficiency = 10000;
        lEUt = -POWER;
        if (inspection) {
            inspect(base);
            return;
        }

        interrupted = false;
        mMaxProgresstime = BureauCycle.SECOND;
        boolean due = cycle.dailyTick();
        mProgresstime = cycle.dailyTicks();
        if (!"full".equals(status)) status = "daily";
        if (!due) return;
        boolean blocked = district.regulate(
            (x, z, delta) -> Pollution.addPollution(world, x, z, delta),
            amount -> outputs.fillSmog(mOutputHatches, amount));
        if (blocked) {
            BureauEvidence.inspect(base, districtTier())
                .halt();
            if (!"full".equals(status)) announce(base, "full");
        }
        status = blocked ? "full" : "daily";
    }

    private long readPollution(IGregTechTileEntity base) {
        World world = base.getWorld();
        return district
            .read(base.getXCoord() >> 4, base.getZCoord() >> 4, (x, z) -> Pollution.getPollution(world, x, z));
    }

    private void announce(IGregTechTileEntity base, String key) {
        BureauEnforcement.announce(base, districtTier(), key, BureauDistrict.span(districtTier()));
    }

    private void inspect(IGregTechTileEntity base) {
        if (!cycle.active()) {
            cycle.issue(
                BureauEvidence.inspect(base, districtTier())
                    .candidates(),
                base.getWorld().rand,
                districtTier());
            base.markDirty();
            feedback = "";
            interrupted = false;
            announce(base, cycle.overdue() ? "direct" : "filed");
        } else if (!cycle.overdue()) {
            if (requestedCase != 0) {
                int result = cycle.check(requestedCase, target -> BureauEvidence.check(base, target));
                requestedCase = 0;
                if (result == 0) {
                    settle(base, true);
                    return;
                }
                feedback = "ote.eb.paper.fail." + result;
            }
            boolean expired = cycle.deadlineTick();
            if (cycle.remaining() % BureauCycle.SECOND == 0) base.markDirty();
            if (cycle.remaining() == 60 * BureauCycle.SECOND) announce(base, "minute");
            if (expired) {
                feedback = "";
                status = "countdown";
                mMaxProgresstime = BureauCycle.COUNTDOWN;
                mProgresstime = 0;
                announce(base, "start");
                return;
            }
        }
        if (!cycle.overdue()) {
            status = "rectify";
            mMaxProgresstime = BureauCycle.DEADLINE;
            mProgresstime = BureauCycle.DEADLINE - cycle.remaining();
            return;
        }
        if (interrupted) {
            announce(base, "retry");
            interrupted = false;
        }
        status = "countdown";
        boolean due = cycle.countdownTick();
        mMaxProgresstime = BureauCycle.COUNTDOWN;
        mProgresstime = cycle.countdown();
        if (due) settle(base, false);
    }

    private void settle(IGregTechTileEntity base, boolean passed) {
        // A five-minute-old order is never evidence for demolition. Freeze fresh evidence before any breaker trips.
        BureauEvidence.Snapshot snapshot = passed ? null : BureauEvidence.inspect(base, districtTier());
        if (readPollution(base) <= 0 || outputs.rewardProblem(mOutputHatches, mOutputBusses) != 0) {
            idle("idle");
            return;
        }
        long removed = district.clearFiled((x, z, delta) -> Pollution.addPollution(base.getWorld(), x, z, delta));
        if (!cycle.commit(passed, removed)) return;
        feedback = "";
        outputs.beginReward();
        base.markDirty();
        if (!passed) {
            BureauEnforcement.enforce(
                base,
                snapshot,
                mMufflerHatches.get(0)
                    .getBaseMetaTileEntity());
        }
        finishInspection(base);
    }

    private void finishInspection(IGregTechTileEntity base) {
        lEUt = 0;
        if (outputs.pending()) {
            boolean delivered = outputs.deliver(mOutputHatches, mOutputBusses);
            base.markDirty();
            if (!delivered) {
                rewardProblem = outputs.rewardProblem(mOutputHatches, mOutputBusses);
                idle("pending");
                return;
            }
            if (armed()) {
                ItemStack circuit = getControllerSlot();
                mOutputBusses.get(0)
                    .storePartial(circuit, false);
                // On successful review the owner can retrieve any remainder from the controller.
                if (circuit.stackSize == 0) mInventory[getControllerSlotIndex()] = null;
            }
        }
        rewardProblem = 0;
        if (cycle.compliant()) {
            cycle.completeReview(armed());
            feedback = "ote.eb.paper.passed";
            idle("passed");
            announce(base, "passed");
            refreshDistrict();
            base.markDirty();
            return;
        }
        status = "review";
        mMaxProgresstime = BureauCycle.REVIEW;
        mProgresstime = cycle.reviewTick(outputs.pending());
        if (mProgresstime == 1) announce(base, "success");
        if (mProgresstime == 2 * BureauCycle.SECOND) announce(base, "review");
        if (mProgresstime == BureauCycle.REVIEW) closeOffice = true;
        base.markDirty();
    }

    // ===================== GUI =====================

    @Override
    protected @NotNull MTEMultiBlockBaseGui<?> getGui() {
        return new OTEEnvironmentalBureauGui(this);
    }

    public String noticeData() {
        return cycle.documentData();
    }

    public boolean overdue() {
        return cycle.overdue();
    }

    public String reviewKey() {
        if (!cycle.active() && !cycle.documentData()
            .isEmpty()) return "ote.eb.paper.passed";
        if (cycle.active()) {
            if ("power".equals(status) || "idle".equals(status)) return "ote.eb.paper.paused";
            if ("storage".equals(status)) return "ote.eb.paper.storage";
            if ("clean".equals(status)) return "ote.eb.paper.clean";
        }
        return feedback;
    }

    // Only queue a request for the file the reader actually saw. The next machine tick checks all prerequisites.
    public void requestReview(long id) {
        IGregTechTileEntity base = getBaseMetaTileEntity();
        if (base != null && base.isServerSide() && base.getMetaTileEntity() == this && cycle.accepts(id)) {
            requestedCase = id;
        }
    }

    public String statusKey() {
        return "ote.eb.gui." + status;
    }

    public String outputKey() {
        return "ote.eb.output." + rewardProblem;
    }

    public int secondsLeft() {
        int ticks = cycle.overdue() ? BureauCycle.COUNTDOWN - cycle.countdown() : cycle.remaining();
        return (ticks + BureauCycle.SECOND - 1) / BureauCycle.SECOND;
    }

    public long districtPollution() {
        return district.total();
    }

    public int lastSmog() {
        return district.lastSmog();
    }

    // ===================== Structure =====================

    public int districtTier() {
        return district.tier;
    }

    public void setCasingTier(int tier) {
        detectedTier = tier;
    }

    private void refreshDistrict() {
        int tier = cycle.districtTier(casingTier);
        if (tier != district.tier) {
            district = new BureauDistrict(tier);
            surveyDue = true;
        }
    }

    @Override
    public void checkMachine(IGregTechTileEntity base, ItemStack stack, List<StructureError> errors) {
        detectedTier = 0;
        if (!checkPiece(MAIN, X, Y, Z, errors)) return;
        if (!BureauDistrict.validTier(detectedTier) || !BureauStructure.hasRequiredHatches(this)) {
            errors.add(StructureErrors.of("ote.cm.eb.5"));
            return;
        }
        casingTier = detectedTier;
        refreshDistrict();
        repairMachine();
    }

    @Override
    protected IAlignmentLimits getInitialAlignmentLimits() {
        return (direction, rotation, flip) -> direction != ForgeDirection.UNKNOWN && direction.offsetY == 0
            && rotation == Rotation.NORMAL
            && flip == Flip.NONE;
    }

    @Override
    public void construct(ItemStack stack, boolean hintsOnly) {
        repairMachine();
        buildPiece(MAIN, stack, hintsOnly, X, Y, Z);
        buildPiece(PORCH, stack, hintsOnly, X, Y, Z);
    }

    @Override
    public int survivalConstruct(ItemStack stack, int elementBudget, ISurvivalBuildEnvironment env) {
        int budget = elementBudget >= 200 ? elementBudget : Math.min(200, elementBudget * 5);
        int placed = survivalBuildPiece(MAIN, stack, X, Y, Z, budget, env, false, true);
        if (placed >= 0) return placed;
        return survivalBuildPiece(PORCH, stack, X, Y, Z, budget, env, false, true);
    }

    private static List<String> structureHints() {
        return OTHMachineTooltip.structureHints("ote.cm.eb.");
    }

    @Override
    public String[] getStructureDescription(ItemStack trigger) {
        List<String> lines = structureHints();
        lines.add(0, AQUA + text("otht.con") + ": " + text("ote.tn.eb"));
        return lines.toArray(new String[0]);
    }

    @Override
    public IStructureDefinition<OTEEnvironmentalBureau> getStructureDefinition() {
        return BureauStructure.definition();
    }

    // ===================== Tooltip =====================

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        final MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        tt.addMachineType(text("ote.tm.eb.0"));
        OTHMachineTooltip.addInfoLines(tt, "ote.tm.eb.");
        tt.addSeparator()
            .addInfo(GREEN + "123Technology - " + GRAY + BOLD + "Environmental Protection Bureau")
            .beginStructureBlock(23, 12, 13, false)
            .addController(text("ote.tn.eb"));
        for (String hint : structureHints()) tt.addStructureInfo(hint);
        return tt.toolTipFinisher();
    }

    // ===================== Standard Overrides =====================

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity base) {
        return new OTEEnvironmentalBureau(mName);
    }

    // ===================== Textures =====================

    @Override
    public ITexture[] getTexture(IGregTechTileEntity base, ForgeDirection side, ForgeDirection facing, int colorIndex,
        boolean active, boolean redstone) {
        ITexture casing = Textures.BlockIcons.getCasingTextureForId(BureauStructure.casingIndex());
        if (side != facing) return new ITexture[] { casing };
        return new ITexture[] { casing, TextureFactory.builder()
            .addIcon(
                active ? Textures.BlockIcons.OVERLAY_FRONT_ASSEMBLY_LINE_ACTIVE
                    : Textures.BlockIcons.OVERLAY_FRONT_ASSEMBLY_LINE)
            .extFacing()
            .build() };
    }
}
