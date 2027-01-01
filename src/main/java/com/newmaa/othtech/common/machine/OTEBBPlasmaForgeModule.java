package com.newmaa.othtech.common.machine;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static com.newmaa.othtech.utils.OTHChatFormatting.*;
import static gregtech.api.GregTechAPI.sBlockCasingsDyson;
import static gregtech.api.enums.HatchElement.*;
import static gregtech.api.util.GTStructureUtility.activeCoils;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.ofCoil;
import static tectech.thing.casing.TTCasingsContainer.SpacetimeCompressionFieldGenerators;
import static tectech.thing.casing.TTCasingsContainer.StabilisationFieldGenerators;
import static tectech.thing.casing.TTCasingsContainer.sBlockCasingsBA0;
import static tectech.thing.casing.TTCasingsContainer.sBlockCasingsTT;

import java.util.List;

import net.minecraft.item.ItemStack;

import org.jetbrains.annotations.NotNull;

import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;
import com.newmaa.othtech.common.recipemap.Recipemaps;
import com.newmaa.othtech.utils.OTHLocalization;
import com.newmaa.othtech.utils.ShapeLoader;

import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.SimpleCheckRecipeResult;
import gregtech.api.structure.error.StructureError;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.common.misc.GTStructureChannels;
import tectech.thing.block.BlockQuantumGlass;

/** BB orbital ring controller. Processing and machine parameters come from the standalone forge. */
@IMetaTileEntity.SkipGenerateDescription
public final class OTEBBPlasmaForgeModule extends OTEBBPlasmaForge {

    // ===================== Constants =====================

    public static final String NAME_KEY = "ote.tn.bbpf_module";
    // ISA controller (32,46,19) -> centre of the front pair of globe hoops (32,11,20), h/v/b.
    static final int ISA_TO_MODULE_H = 0;
    static final int ISA_TO_MODULE_V = -35;
    static final int ISA_TO_MODULE_B = 1;

    private static final int H_OFFSET = 24;
    private static final int V_OFFSET = 3;
    private static final int B_OFFSET = 12;
    private static final String SHAPE = "/assets/123technology/structures/ote/OTEBBPlasmaForgeModule_shapeMain.shape.gz";
    private static IStructureDefinition<OTEBBPlasmaForge> moduleDefinition;

    // ===================== Module State =====================

    // Derived from the loaded, formed ISA controller; no cross-controller link is persisted.
    private OTEMegaIsaForge host;

    // ===================== Constructors =====================

    public OTEBBPlasmaForgeModule(int id, String name, String regionalName) {
        super(id, name, regionalName);
    }

    private OTEBBPlasmaForgeModule(String name) {
        super(name);
    }

    // ===================== Machine Parameters =====================

    @Override
    public RecipeMap<?> getRecipeMap() {
        return Recipemaps.BBPF;
    }

    // ===================== ISA Link Lifecycle =====================

    void connectToIsa(OTEMegaIsaForge isa) {
        if (host == isa) return;
        host = isa;
        // Like NAC, recheck our own hatches and shape on a new attachment, not the host's hatches.
        IGregTechTileEntity tile = getBaseMetaTileEntity();
        if (tile != null && tile.isServerSide()) checkStructure(true, tile);
    }

    public OTEMegaIsaForge.BBModuleStatus getIsaLinkStatus() {
        OTEMegaIsaForge isa = host;
        return isa == null ? OTEMegaIsaForge.BBModuleStatus.UNLINKED : isa.getBBModuleStatus(this);
    }

    void onIsaRevalidated() {
        scheduleRecipeCheckImmediate();
    }

    void disconnectFromIsa(OTEMegaIsaForge isa) {
        if (host == isa) host = null;
    }

    private void detachFromIsa() {
        OTEMegaIsaForge previous = host;
        host = null;
        if (previous != null) previous.forgetBBModule(this);
    }

    @Override
    public void onRemoval() {
        detachFromIsa();
        super.onRemoval();
    }

    @Override
    public void onUnload() {
        detachFromIsa();
        super.onUnload();
    }

    // ===================== Processing Logic =====================

    @Override
    public @NotNull CheckRecipeResult checkProcessing() {
        // Check before the BB logic can consume any inputs or charge the wireless network.
        // Already-started batches may finish locally while the host is down.
        if (host == null || !host.isBBModuleConnected(this)) {
            return SimpleCheckRecipeResult.ofFailure("oth_bbpf_module_no_isa");
        }
        return super.checkProcessing();
    }

    // ===================== Structure =====================

    @Override
    protected boolean checkForgeStructure(List<StructureError> errors) {
        return checkPiece(STRUCTURE_PIECE_MAIN, H_OFFSET, V_OFFSET, B_OFFSET, errors);
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        buildPiece(STRUCTURE_PIECE_MAIN, stackSize, hintsOnly, H_OFFSET, V_OFFSET, B_OFFSET);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        if (mMachine) return -1;
        int budget = elementBudget >= 200 ? elementBudget : Math.min(200, elementBudget * 5);
        return survivalBuildPiece(
            STRUCTURE_PIECE_MAIN,
            stackSize,
            H_OFFSET,
            V_OFFSET,
            B_OFFSET,
            budget,
            env,
            false,
            true);
    }

    @Override
    public IStructureDefinition<OTEBBPlasmaForge> getStructureDefinition() {
        if (moduleDefinition == null) {
            moduleDefinition = StructureDefinition.<OTEBBPlasmaForge>builder()
                .addShape(STRUCTURE_PIECE_MAIN, ShapeLoader.loadCompressed(SHAPE))
                .addElement('B', ofBlock(sBlockCasingsBA0, 12))
                .addElement(
                    'P',
                    buildHatchAdder(OTEBBPlasmaForge.class)
                        .atLeast(InputHatch, OutputHatch, InputBus, OutputBus, Energy.or(ExoticEnergy), Maintenance)
                        .casingIndex(1024 + 12)
                        .hint(1)
                        .buildAndChain(sBlockCasingsTT, 12))
                .addElement(
                    'D',
                    GTStructureChannels.HEATING_COIL
                        .use(activeCoils(ofCoil(OTEBBPlasmaForge::setCoilLevel, OTEBBPlasmaForge::getCoilLevel))))
                .addElement('F', ofBlock(SpacetimeCompressionFieldGenerators, 8))
                .addElement('G', ofBlock(StabilisationFieldGenerators, 8))
                .addElement('J', ofBlock(sBlockCasingsDyson, 1))
                .addElement('K', ofBlock(sBlockCasingsDyson, 5))
                .addElement('M', ofBlock(BlockQuantumGlass.INSTANCE, 0))
                .addElement('V', ofBlock(sBlockCasingsTT, 10))
                .build();
        }
        return moduleDefinition;
    }

    // ===================== Tooltip =====================

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        tt.addMachineType(LIGHT_PURPLE + BOLD + OTHLocalization.text("ote.bbpf.0"))
            .addInfo(OTHLocalization.format("ote.bbpf.1", RED))
            .addInfo(OTHLocalization.text("ote.bbpf.8"))
            .addSeparator()
            .addInfo(BOLD + OTHLocalization.text("ote.bbpf.2"))
            .addInfo(GRAY + OTHLocalization.format("ote.bbpf.9", RED, GRAY, GREEN))
            .addInfo(GRAY + OTHLocalization.format("ote.bbpf.10", WHITE, GRAY))
            .addInfo(OTHLocalization.text("ote.bbpf.3"))
            .addSeparator()
            .addInfo(GREEN + OTHLocalization.format("ote.bbpf.4", RED, RESET + GREEN))
            .addInfo(GRAY + OTHLocalization.format("ote.bbpf.11", RED, GRAY))
            .addInfo(OTHLocalization.format("ote.bbpf.6", RED))
            .addSeparator()
            .addInfo(RED + OTHLocalization.text("ote.bbpf.7"))
            .addSeparator()
            .addInfo(GREEN + "123Technology - PlasmaForge")
            .addController(LIGHT_PURPLE + BOLD + OTHLocalization.text("ote.bbpf.0"))
            .beginStructureBlock(47, 11, 47, false)
            .addInputBus(OTHLocalization.text("oth.hint.any_input_bus"), 1)
            .addOutputBus(OTHLocalization.text("oth.hint.any_output_bus"), 1)
            .addInputHatch(OTHLocalization.text("oth.hint.any_input_hatch"), 1)
            .addOutputHatch(OTHLocalization.text("oth.hint.any_output_hatch"), 1)
            .addEnergyHatch(OTHLocalization.text("oth.hint.any_energy_hatch"), 1)
            .addSubChannelUsage(GTStructureChannels.HEATING_COIL)
            .toolTipFinisher();
        return tt;
    }

    // ===================== Standard Overrides =====================

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity tile) {
        return new OTEBBPlasmaForgeModule(mName);
    }
}
