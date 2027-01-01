package com.newmaa.othtech.common.machine;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofChain;
import static com.newmaa.othtech.common.blocks.hyperology.BlockCasingsHypero.GADOLINIUM_BERYLLIUM;
import static com.newmaa.othtech.common.blocks.hyperology.BlockCasingsHypero.RODIN_UHV;
import static com.newmaa.othtech.common.blocks.hyperology.HyperologyCasings.divineAntimonyCrownCasing;
import static com.newmaa.othtech.common.blocks.hyperology.HyperologyCasings.hyperologyCasings;
import static com.newmaa.othtech.utils.OTHChatFormatting.*;
import static com.newmaa.othtech.utils.OTHLocalization.format;
import static com.newmaa.othtech.utils.OTHLocalization.text;
import static gregtech.api.enums.HatchElement.*;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Set;

import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.gtnewhorizon.structurelib.alignment.IAlignmentLimits;
import com.gtnewhorizon.structurelib.structure.AutoPlaceEnvironment;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.IStructureElement;
import com.gtnewhorizon.structurelib.structure.IStructureElementChain;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;
import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.common.machine.gui.HyperologyStarGui;
import com.newmaa.othtech.common.machine.hatch.OTEAntimonyFieldReceiverHatch;
import com.newmaa.othtech.common.machine.hatch.OTEAntimonyFieldTransmitterHatch;
import com.newmaa.othtech.common.machine.machineclass.OTHCreativeBuild;
import com.newmaa.othtech.common.machine.machineclass.OTHMultiMachineBase;
import com.newmaa.othtech.common.machine.machineclass.hyperology.HyperologyLedger;
import com.newmaa.othtech.common.machine.machineclass.hyperology.HyperologyTooltip;
import com.newmaa.othtech.common.machine.machineclass.hyperology.ProbabilityInterference;
import com.newmaa.othtech.common.machine.machineclass.hyperology.StarPart;
import com.newmaa.othtech.utils.ShapeLoader;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.casing.Casings;
import gregtech.api.enums.Textures;
import gregtech.api.enums.VoidingMode;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.render.TextureFactory;
import gregtech.api.structure.error.StructureError;
import gregtech.api.structure.error.StructureErrors;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.client.iconContainers.blocks.GTCustomAlphaBlockIconContainer;
import gregtech.common.gui.modularui.multiblock.base.MTEMultiBlockBaseGui;
import gregtech.common.misc.GTStructureChannels;
import gtnhlanth.common.hatch.MTEHatchInputBeamline;
import gtnhlanth.common.hatch.MTEHatchOutputBeamline;

/** The core owns the islands. A tower supplies only its own blocks and hatches. */
public abstract class OTEHyperologyPart<T extends OTEHyperologyPart<T>> extends OTHMultiMachineBase<T> {

    public final StarPart part;
    protected final List<OTEAntimonyFieldReceiverHatch> receivers = new ArrayList<>();
    protected final List<OTEAntimonyFieldTransmitterHatch> senders = new ArrayList<>();
    final List<MTEHatchInputBeamline> beamInputs = new ArrayList<>();
    final List<MTEHatchOutputBeamline> beamOutputs = new ArrayList<>();
    private final Layout<T> layout;

    // ===================== Constructors =====================
    protected OTEHyperologyPart(int id, String name, String local, StarPart part, Class<T> type) {
        super(id, name, local);
        this.part = part;
        layout = new Layout<>(type);
    }

    protected OTEHyperologyPart(OTEHyperologyPart<T> prototype) {
        super(prototype.mName);
        part = prototype.part;
        layout = prototype.layout;
    }

    // ===================== Machine Parameters =====================
    @Override
    protected boolean isEnablePerfectOverclock() {
        return true;
    }

    @Override
    protected float getSpeedBonus() {
        return 1;
    }

    @Override
    public int getMaxParallelRecipes() {
        return 1;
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
        return true;
    }

    @Override
    public Set<VoidingMode> getAllowedVoidingModes() {
        return Collections.singleton(VoidingMode.VOID_NONE);
    }

    @Override
    public boolean protectsExcessItem() {
        return true;
    }

    @Override
    public boolean protectsExcessFluid() {
        return true;
    }

    // ===================== Structure =====================
    private static final String MAIN = "main";

    private static final class Layout<M extends OTEHyperologyPart<M>> {

        private final Class<M> type;
        private IStructureDefinition<M> definition;
        private IStructureElementChain<M> service;
        private IStructureElement<M> casing;

        Layout(Class<M> type) {
            this.type = type;
        }

        IStructureDefinition<M> get(StarPart part) {
            if (definition != null) return definition;
            int texture = hyperologyCasings.getTextureIndex(GADOLINIUM_BERYLLIUM);
            casing = ofBlock(hyperologyCasings, GADOLINIUM_BERYLLIUM);
            var hatch = buildHatchAdder(type).casingIndex(texture)
                .hint(1);
            service = switch (part) {
                case CORE -> hatch.atLeast(Energy.or(ExoticEnergy))
                    .buildAndChain(
                        buildHatchAdder(type).hatchClass(OTEAntimonyFieldReceiverHatch.class)
                            .adder((machine, tile, id) -> machine.attach(tile, id))
                            .description(() -> "ote.tn.wafr")
                            .casingIndex(texture)
                            .hint(1)
                            .shouldReject(machine -> true)
                            .build(),
                        casing);
                case EMIT -> hatch.atLeast(InputHatch)
                    .buildAndChain(
                        buildHatchAdder(type).hatchClass(OTEAntimonyFieldTransmitterHatch.class)
                            .adder((machine, tile, id) -> machine.attach(tile, id))
                            .description(() -> "ote.tn.waft")
                            .casingIndex(texture)
                            .hint(1)
                            .shouldReject(machine -> true)
                            .build(),
                        casing);
                case BEAM -> hatch.hatchClass(MTEHatchOutputBeamline.class)
                    .adder((machine, tile, id) -> machine.attach(tile, id))
                    .description(() -> "GT5U.MBTT.BeamlineOutputHatch")
                    .shouldReject(machine -> true)
                    .buildAndChain(casing);
                case COLLIDE -> hatch.hatchClass(MTEHatchInputBeamline.class)
                    .adder((machine, tile, id) -> machine.attach(tile, id))
                    .description(() -> "GT5U.MBTT.BeamlineInputHatch")
                    .shouldReject(machine -> true)
                    .buildAndChain(
                        buildHatchAdder(type).hatchClass(MTEHatchOutputBeamline.class)
                            .adder((machine, tile, id) -> machine.attach(tile, id))
                            .description(() -> "GT5U.MBTT.BeamlineOutputHatch")
                            .casingIndex(texture)
                            .hint(1)
                            .shouldReject(machine -> true)
                            .build(),
                        buildHatchAdder(type).atLeast(OutputHatch)
                            .casingIndex(texture)
                            .hint(1)
                            .build(),
                        casing);
                case BUILD -> hatch.atLeast(OutputBus.or(OutputHatch))
                    .buildAndChain(casing);
                case SPLIT -> hatch.atLeast(InputBus.or(InputHatch))
                    .buildAndChain(casing);
                case OBSERVE -> hatch.atLeast(InputHatch, OutputHatch)
                    .buildAndChain(casing);
                case POLYMERIZE -> hatch.atLeast(InputBus, InputHatch, OutputHatch)
                    .buildAndChain(casing);
                case REACT -> hatch.atLeast(InputBus, InputHatch, OutputBus, OutputHatch)
                    .buildAndChain(casing);
            };
            var builder = StructureDefinition.<M>builder()
                .addShape(MAIN, ShapeLoader.loadCompressed(part.resource()));
            // Keep the winding texture static even when a tower is running.
            for (int i = 0; i < 16; i++) {
                builder.addElement("0123456789ABCDEF".charAt(i), ofBlock(hyperologyCasings, i));
            }
            IStructureElement<M> stabilizer = Casings.NeutroniumStabilizationCasing.asElement();
            if (part == StarPart.CORE) {
                builder.addElement('P', controllerSlot(stabilizer))
                    .addElement('L', lamp(stabilizer))
                    .addElement('M', lamp(Casings.LaserContainmentCasing.asElement()))
                    .addElement('N', lamp(casing))
                    .addElement('O', lamp(ofBlock(hyperologyCasings, RODIN_UHV)));
            }
            definition = builder.addElement('I', stabilizer)
                .addElement('J', ofBlock(divineAntimonyCrownCasing, 0))
                .addElement('K', Casings.ActiveNeutroniumCasing.asElement())
                .addElement('H', service)
                .build();
            return definition;
        }

        // A raised socket belongs to the core even before its tower has been built.
        private IStructureElement<M> controllerSlot(IStructureElement<M> stabilizer) {
            return new IStructureElement<>() {

                @Override
                public boolean check(M machine, World world, int x, int y, int z) {
                    return stabilizer.check(machine, world, x, y, z) || moduleAt(world, x, y, z) != null;
                }

                @Override
                public boolean couldBeValid(M machine, World world, int x, int y, int z, ItemStack trigger) {
                    return check(machine, world, x, y, z);
                }

                @Override
                public boolean spawnHint(M machine, World world, int x, int y, int z, ItemStack trigger) {
                    return !check(machine, world, x, y, z) && stabilizer.spawnHint(machine, world, x, y, z, trigger);
                }

                @Override
                public boolean placeBlock(M machine, World world, int x, int y, int z, ItemStack trigger) {
                    return check(machine, world, x, y, z) || stabilizer.placeBlock(machine, world, x, y, z, trigger);
                }

                @Override
                public PlaceResult survivalPlaceBlock(M machine, World world, int x, int y, int z, ItemStack trigger,
                    AutoPlaceEnvironment env) {
                    return check(machine, world, x, y, z) ? PlaceResult.SKIP
                        : stabilizer.survivalPlaceBlock(machine, world, x, y, z, trigger, env);
                }

                @Override
                public BlocksToPlace getBlocksToPlace(M machine, World world, int x, int y, int z, ItemStack trigger,
                    AutoPlaceEnvironment env) {
                    return stabilizer.getBlocksToPlace(machine, world, x, y, z, trigger, env);
                }

                @Override
                public List<String> getDescription(M machine) {
                    return stabilizer.getDescription(machine);
                }
            };
        }

        // Build only glowstone. Each position also accepts its exact old casing, including during repairs.
        private IStructureElement<M> lamp(IStructureElement<M> legacy) {
            IStructureElement<M> light = ofBlock(Blocks.glowstone, 0);
            var alternatives = ofChain(light, legacy.noPlacement());
            return new IStructureElementChain<M>() {

                @Override
                public IStructureElement<M>[] fallbacks() {
                    return alternatives.fallbacks();
                }

                @Override
                public boolean check(M machine, World world, int x, int y, int z) {
                    if (!light.check(machine, world, x, y, z)) return legacy.check(machine, world, x, y, z);
                    if (machine instanceof OTEHyperologyGodMachine hub
                        && world.getSavedLightValue(EnumSkyBlock.Block, x, y, z) < 15) hub.needsRelight = true;
                    return true;
                }

                @Override
                public PlaceResult survivalPlaceBlock(M machine, World world, int x, int y, int z, ItemStack trigger,
                    AutoPlaceEnvironment env) {
                    if (legacy.check(machine, world, x, y, z)) return PlaceResult.SKIP;
                    return light.survivalPlaceBlock(machine, world, x, y, z, trigger, env);
                }
            };
        }
    }

    static OTEStarSatellite<?> moduleAt(World world, int x, int y, int z) {
        if (world.blockExists(x, y, z) && world.getTileEntity(x, y, z) instanceof IGregTechTileEntity tile
            && !tile.isDead()
            && tile.getMetaTileEntity() instanceof OTEStarSatellite<?>module
            && module.getBaseMetaTileEntity() == tile) return module;
        return null;
    }

    final boolean attach(IGregTechTileEntity tile, int id) {
        if (part == StarPart.COLLIDE && tile.getMetaTileEntity() instanceof MTEHatchInputBeamline in) {
            in.updateTexture(id);
            in.updateCraftingIcon(getMachineCraftingIcon(), getBaseMetaTileEntity());
            return beamInputs.add(in);
        }
        if ((part == StarPart.BEAM || part == StarPart.COLLIDE)
            && tile.getMetaTileEntity() instanceof MTEHatchOutputBeamline out) {
            out.updateTexture(id);
            out.updateCraftingIcon(getMachineCraftingIcon(), getBaseMetaTileEntity());
            return beamOutputs.add(out);
        }
        if (part == StarPart.CORE && tile.getMetaTileEntity() instanceof OTEAntimonyFieldReceiverHatch hatch) {
            hatch.setStructureCasing(id);
            hatch.updateCraftingIcon(getMachineCraftingIcon(), getBaseMetaTileEntity());
            return receivers.add(hatch);
        }
        if (part == StarPart.EMIT && tile.getMetaTileEntity() instanceof OTEAntimonyFieldTransmitterHatch hatch) {
            hatch.setStructureCasing(id);
            hatch.updateCraftingIcon(getMachineCraftingIcon(), getBaseMetaTileEntity());
            return senders.add(hatch);
        }
        return false;
    }

    @Override
    public void clearHatches() {
        for (var hatch : receivers) hatch.setStructureCasing(0);
        for (var hatch : senders) {
            hatch.disconnect();
            hatch.setStructureCasing(0);
        }
        clearCraftingIcons(beamInputs);
        clearCraftingIcons(beamOutputs);
        beamInputs.clear();
        beamOutputs.clear();
        clearCraftingIcons(receivers);
        clearCraftingIcons(senders);
        receivers.clear();
        senders.clear();
        super.clearHatches();
    }

    @Override
    public IStructureDefinition<T> getStructureDefinition() {
        return layout.get(part);
    }

    @Override
    protected IAlignmentLimits getInitialAlignmentLimits() {
        return (d, r, f) -> d != ForgeDirection.UNKNOWN && d.offsetY == 0 && r.isNotRotated() && f.isNotFlipped();
    }

    @Override
    public void checkMachine(IGregTechTileEntity tile, ItemStack stack, List<StructureError> errors) {
        if (!checkPiece(MAIN, part.a, part.b, part.c, errors)) return;
        if (part == StarPart.CORE && getExoticAndNormalEnergyHatchList().isEmpty())
            errors.add(StructureErrors.missingHatch(Energy));
        if (part == StarPart.SPLIT && InputBus.count(this) == 0
            && InputHatch.count(this) == 0
            && mDualInputHatches.isEmpty()) errors.add(StructureErrors.of("ote.cm.hasp.error"));
        if (part == StarPart.BUILD && OutputBus.count(this) == 0 && OutputHatch.count(this) == 0)
            errors.add(StructureErrors.of("ote.cm.haco.error"));
        if (part == StarPart.REACT || part == StarPart.POLYMERIZE)
            if (InputBus.count(this) == 0 && mDualInputHatches.isEmpty())
                errors.add(StructureErrors.missingHatch(InputBus));
        if (part == StarPart.EMIT || part == StarPart.REACT || part.logModule())
            if (InputHatch.count(this) == 0) errors.add(StructureErrors.missingHatch(InputHatch));
        if (part == StarPart.REACT && OutputBus.count(this) == 0) errors.add(StructureErrors.missingHatch(OutputBus));
        if ((part == StarPart.REACT || part.logModule()) && OutputHatch.count(this) == 0)
            errors.add(StructureErrors.missingHatch(OutputHatch));
        if (part == StarPart.BEAM && (beamOutputs.isEmpty() || beamOutputs.size() > 8))
            errors.add(StructureErrors.of("ote.cm.hbbm.error"));
        if (part == StarPart.COLLIDE && (beamInputs.size() != 2 || beamOutputs.size() > 2
            || (beamOutputs.isEmpty() && OutputHatch.count(this) == 0)))
            errors.add(StructureErrors.of("ote.cm.hpcm.error"));
        if (errors.isEmpty()) repairMachine();
    }

    @Override
    public void construct(ItemStack trigger, boolean hints) {
        repairMachine();
        if (!hints && OTHCreativeBuild.submit(getThis(), trigger, MAIN, part.a, part.b, part.c, new Placement(trigger)))
            return;
        buildPiece(MAIN, trigger, hints, part.a, part.b, part.c);
    }

    private T getThis() {
        return layout.type.cast(this);
    }

    private final class Placement implements OTHCreativeBuild.Placement<T> {

        private int attempts;

        Placement(ItemStack stack) {
            if (stack != null && GTStructureChannels.HATCH.hasValue(stack)) attempts = switch (part) {
                case BEAM, COLLIDE -> 0;
                case REACT -> 4;
                case POLYMERIZE -> 3;
                case OBSERVE -> 2;
                default -> 1;
            };
        }

        @Override
        public void place(IStructureElement<T> element, World world, int x, int y, int z, ItemStack stack) {
            if (element == layout.service) {
                if (attempts > 0 && world.isAirBlock(x, y, z)) {
                    attempts--;
                    if (layout.service.fallbacks()[0].placeBlock(getThis(), world, x, y, z, stack)) return;
                }
                element = layout.casing;
            }
            element.placeBlock(getThis(), world, x, y, z, stack);
        }
    }

    @Override
    public int survivalConstruct(ItemStack trigger, int budget, ISurvivalBuildEnvironment env) {
        if (mMachine) return -1;
        return survivalBuildPiece(
            MAIN,
            trigger,
            part.a,
            part.b,
            part.c,
            budget >= 200 ? budget : Math.min(200, budget * 5),
            env,
            false,
            true);
    }

    // ===================== Tooltip =====================
    @Override
    public String[] getStructureDescription(ItemStack stack) {
        String title = AQUA + text("otht.con") + ":";
        String key = "ote.cm." + part.key + ".";
        if (part == StarPart.CORE) return new String[] { title, WHITE + text(key + "0"), WHITE + text(key + "1"),
            LIGHT_PURPLE + text("ote.cm.mnio.1"), GOLD + text(key + "quip") };
        return new String[] { title, WHITE + format("ote.cm.hgm.hint", text(key + "0")), GOLD + text(key + "quip") };
    }

    private String machineTypeColor() {
        return switch (part) {
            case CORE -> DARK_PURPLE;
            case SPLIT, BUILD, BEAM -> AQUA;
            case REACT, EMIT, COLLIDE -> GOLD;
            case POLYMERIZE, OBSERVE -> LIGHT_PURPLE;
        };
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        String key = "ote.tm." + part.key + ".";
        var tooltip = new MultiblockTooltipBuilder().addMachineType(machineTypeColor() + BOLD + text(key + "0"));
        if (part == StarPart.CORE || part == StarPart.OBSERVE) tooltip.addInfo(GRAY + ITALIC + text(key + "motto"));
        if (part == StarPart.CORE) tooltip.addInfo(GOLD + ITALIC + text(key + "1"));
        if (part == StarPart.EMIT) tooltip.addInfo(RAINBOW + ITALIC + text(key + "motto"));
        tooltip.addInfo(text(key + "intro.1"))
            .addInfo(text(key + "intro.2"));
        if (part == StarPart.OBSERVE) tooltip.addInfo(
            AQUA + format(
                key + "rp",
                NumberFormat.getIntegerInstance()
                    .format(ProbabilityInterference.OBSERVATION)));
        if (part == StarPart.CORE) tooltip.addInfo(LIGHT_PURPLE + text(key + "intro.3"))
            .addInfo(LIGHT_PURPLE + BOLD + text(key + "intro.4"));
        if (part == StarPart.CORE || part == StarPart.SPLIT || part == StarPart.EMIT) {
            tooltip.addInfo(AQUA + text(key + "formula"));
        } else if (part == StarPart.BUILD || part == StarPart.REACT) {
            var numbers = NumberFormat.getIntegerInstance();
            boolean atomic = part == StarPart.BUILD;
            tooltip.addInfo(
                GOLD + format(
                    "ote.tm.hgm.parallel",
                    numbers.format(HyperologyLedger.parallel(atomic ? 9 : 11, atomic)),
                    numbers.format(HyperologyLedger.parallel(13, atomic))));
        }
        tooltip.addSeparator()
            .addInfo(HyperologyTooltip.signature(part));
        HyperologyTooltip.addStarStructure(tooltip, part);
        return tooltip.toolTipFinisher();
    }

    // ===================== GUI =====================
    @Override
    protected MTEMultiBlockBaseGui<?> getGui() {
        return new HyperologyStarGui(this);
    }

    public abstract boolean isFieldUnstable();

    public long metric(int index) {
        return 0;
    }

    public int option(int index) {
        return 0;
    }

    public void configure(int index, int value) {}

    public boolean online() {
        return isValid() && mMachine && getBaseMetaTileEntity().isAllowedToWork();
    }

    // ===================== Textures =====================
    private static final EnumMap<StarPart, Panel> PANELS = new EnumMap<>(StarPart.class);

    private static final class Panel {

        private final ITexture casing, idle, running, glow;

        Panel(ITexture casing, String name) {
            this.casing = casing;
            idle = front(name + "_off", false);
            running = front(name + "_on", false);
            glow = front(name + "_on_glow", true);
        }
    }

    @SideOnly(Side.CLIENT)
    public static void registerFronts() {
        // Match the blocks immediately beside the controller (9 on the core, I on each tower).
        ITexture core = Textures.BlockIcons
            .getCasingTextureForId(hyperologyCasings.getTextureIndex(GADOLINIUM_BERYLLIUM));
        ITexture tower = Textures.BlockIcons
            .getCasingTextureForId(Casings.NeutroniumStabilizationCasing.getTextureId());
        for (StarPart part : StarPart.values()) {
            PANELS.put(part, new Panel(part == StarPart.CORE ? core : tower, "hyperology/controller/" + part.key));
        }
    }

    @SideOnly(Side.CLIENT)
    private static ITexture front(String path, boolean glow) {
        var builder = TextureFactory.builder()
            .addIcon(GTCustomAlphaBlockIconContainer.create(OTHTechnology.MODID, path))
            .extFacing();
        return (glow ? builder.glow() : builder).build();
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity base, ForgeDirection side, ForgeDirection facing, int color,
        boolean active, boolean redstone) {
        Panel panel = PANELS.get(part);
        if (side != facing) return new ITexture[] { panel.casing };
        return active ? new ITexture[] { panel.casing, panel.running, panel.glow }
            : new ITexture[] { panel.casing, panel.idle };
    }
}
