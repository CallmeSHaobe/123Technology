package com.newmaa.othtech.machine.machineclass.blacksun;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofChain;
import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.enums.HatchElement.InputBus;
import static gregtech.api.enums.HatchElement.InputHatch;
import static gregtech.api.enums.HatchElement.OutputHatch;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.ObjIntConsumer;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IChatComponent;
import net.minecraft.world.World;

import com.gtnewhorizon.structurelib.structure.AutoPlaceEnvironment;
import com.gtnewhorizon.structurelib.structure.IItemSource;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.IStructureElement;
import com.gtnewhorizon.structurelib.structure.IStructureElementChain;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;
import com.newmaa.othtech.common.blocks.solar.SolarCasing;
import com.newmaa.othtech.common.blocks.solar.SolarMachineBlockLoader;
import com.newmaa.othtech.machine.machineclass.OTHBlackSunMachineBase;
import com.newmaa.othtech.utils.ShapeLoader;

import bartworks.common.loaders.ItemRegistry;
import bartworks.common.tileentities.tiered.MTEGiantOutputHatch;
import bartworks.common.tileentities.tiered.MTEHumongousInputHatch;
import goodgenerator.loader.Loaders;
import gregtech.api.GregTechAPI;
import gregtech.api.casing.Casings;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.metatileentity.implementations.MTEHatchEnergyDebug;
import gregtech.api.metatileentity.implementations.MTEHatchInput;
import gregtech.api.metatileentity.implementations.MTEHatchInputBus;
import gregtech.api.metatileentity.implementations.MTEHatchInputBusDebug;
import gregtech.api.metatileentity.implementations.MTEHatchInputDebug;
import gregtech.api.metatileentity.implementations.MTEHatchMultiInput;
import gregtech.api.metatileentity.implementations.MTEHatchOutput;
import gregtech.api.util.GTUtility;
import gregtech.common.blocks.ItemMachines;
import gregtech.common.tileentities.machines.MTEHatchInputME;
import gregtech.common.tileentities.machines.outputme.MTEHatchOutputME;

/** GTStructure exports including the manual layers. A = +X, B = -Y, C = -Z when facing south. */
public final class BlackSunStructure<T extends OTHBlackSunMachineBase<T>> {

    // Stable index shared by processing, translations, client effects and persisted frame keys.
    public enum Layout {

        SIPHON(0),
        BREEDER(1),
        ANNIHILATOR(2),
        POLARIZER(3);

        private final int index;

        Layout(int index) {
            this.index = index;
        }

        public int index() {
            return index;
        }

        boolean requiresInput() {
            return this != SIPHON;
        }

        boolean acceptsSeedBus() {
            return this == ANNIHILATOR;
        }
    }

    private static final String DIRECTORY = "/assets/123technology/structures/ote/blacksun/";

    static final class Piece {

        final String name;
        final int a;
        final int b;
        final int c;

        Piece(String name, int a, int b, int c) {
            this.name = name;
            this.a = a;
            this.b = b;
            this.c = c;
        }
    }

    static final class Port {

        final int a;
        final int b;
        final int texture;

        Port(int a, int b, int texture) {
            this.a = a;
            this.b = b;
            this.texture = texture;
        }

    }

    private final Class<T> machineClass;
    private final Layout layout;
    private final String[] resources;
    private volatile IStructureDefinition<T> definition;
    private final Piece[] pieces;
    private final Piece[] cores = new Piece[2];
    private final List<Port> panel = new ArrayList<>();

    public BlackSunStructure(Class<T> machineClass, Layout layout, String... resources) {
        this.machineClass = machineClass;
        this.layout = layout;
        this.resources = resources;
        pieces = new Piece[resources.length];
    }

    public BlackSunFrame<T> createFrame(OTHBlackSunMachineBase<T> machine) {
        return new BlackSunFrame<>(machineClass.cast(machine), this);
    }

    public IStructureDefinition<T> definition() {
        if (definition == null) initialize();
        return definition;
    }

    Piece piece(int index) {
        definition();
        return pieces[index];
    }

    Piece upgradePiece(int tier) {
        definition();
        return layout == Layout.POLARIZER ? cores[tier] : pieces[tier];
    }

    int lastBuildStep(int selectedTier) {
        return switch (layout) {
            case BREEDER -> 0; // The upgrade goes into the controller, not the world.
            case POLARIZER -> 1; // Always build the shell and exactly one core.
            default -> selectedTier;
        };
    }

    Piece buildStep(int step, int selectedTier) {
        if (step == 0) return piece(0);
        return upgradePiece(layout == Layout.POLARIZER ? selectedTier : step);
    }

    List<Port> panel() {
        definition();
        return panel;
    }

    Layout layout() {
        return layout;
    }

    int highestTier() {
        return layout == Layout.BREEDER || layout == Layout.POLARIZER ? 1 : pieces.length - 1;
    }

    // Index an upgrade-only block under the first blueprint that actually contains it. The same
    // element is shared by all occurrences of a shape symbol, including across additive pieces.
    void describeUpgrades(ObjIntConsumer<ItemStack> upgrade) {
        IStructureDefinition<T> shapes = definition();
        Set<Cell<?>> seen = new HashSet<>();
        for (int i = 0; i <= highestTier(); i++) {
            Piece piece = upgradePiece(i);
            for (IStructureElement<T> element : shapes.getStructureFor(piece.name)) {
                if (element instanceof Cell<?>cell && seen.add(cell) && i > 0) {
                    upgrade.accept(new ItemStack(cell.block, 1, cell.meta), i + 1);
                }
            }
        }
    }

    // NEI may initialize the same definition from a scan worker. Publish only once all offsets are ready.
    private synchronized void initialize() {
        if (definition != null) return;
        StructureDefinition.Builder<T> builder = StructureDefinition.builder();
        for (int i = 0; i < resources.length; i++) {
            String name = resources[i];
            String[][] shape = ShapeLoader.loadCompressed(DIRECTORY + name + ".shape.gz");
            pieces[i] = controller(name, shape);
            if (i == 0) {
                panel.clear();
                panel.addAll(ports(pieces[i], shape));
                if (layout == Layout.POLARIZER) extractCore(builder, shape, pieces[i]);
            }
            // Upgrade resources contain only the new cells, relative to their own controller marker.
            builder.addShape(name, shape);
        }

        Block fusion = Casings.FusionMachineCasingMKIV.getBlock();
        Casings stellar = Casings.StellarEnergySiphonCasing;
        Casings heliocast = Casings.HeliocastReinforcementCasing;
        builder.addElement('A', block(Loaders.gravityStabilizationCasing, 0))
            .addElement('B', block(Loaders.magneticFluxCasing, 0))
            .addElement('C', block(ItemRegistry.bw_realglas, 8))
            .addElement('D', block(Loaders.antimatterContainmentCasing, 0))
            .addElement('E', block(stellar.getBlock(), stellar.getBlockMeta()))
            .addElement('F', block(GregTechAPI.sBlockCasingsBEC, 0))
            .addElement('G', block(heliocast.getBlock(), heliocast.getBlockMeta()))
            .addElement('H', block(GregTechAPI.sBlockCasings8, 2))
            .addElement('I', block(fusion, 0))
            .addElement('J', solar(SolarCasing.SOLARON_FLUX_YOKE))
            .addElement('K', solar(SolarCasing.SOLARON_FLOW_CONDUIT))
            .addElement('L', block(SolarMachineBlockLoader.window, 0))
            .addElement('M', solar(SolarCasing.SOLAR_PHASE_SEPARATOR))
            .addElement('N', solar(SolarCasing.ANTIMATTER_CELL))
            .addElement('O', solar(SolarCasing.PHASE_CONJUGATE))
            .addElement('P', solar(SolarCasing.CRYSTAL_LIGHTGUIDE))
            .addElement('Q', solar(SolarCasing.SINGULARITY_CONTAINMENT))
            .addElement('R', solar(SolarCasing.GRAVITATIONAL_LENS))
            .addElement('S', solar(SolarCasing.LAGRANGE_STABILIZER))
            .addElement('T', solar(SolarCasing.POLARIZATION_GRILLE))
            .addElement('U', solar(SolarCasing.POLARIZATION_CORE_UMV))
            .addElement('V', solar(SolarCasing.POLARIZATION_CORE_UXV))
            .addElement('W', solar(SolarCasing.LAGRANGE_PHASE_LOCKER))
            .addElement('X', solar(SolarCasing.EVENT_HORIZON_CONFLUENCE_VALVE));
        switch (layout) {
            case SIPHON -> builder.addElement('a', hatch('a', stellar.getBlock(), stellar.getBlockMeta()));
            case BREEDER -> builder.addElement('b', hatch('b', fusion, 0));
            case ANNIHILATOR, POLARIZER -> builder
                .addElement('c', hatch('c', SolarMachineBlockLoader.casing, SolarCasing.SOLARON_FLUX_YOKE.meta));
        }
        definition = builder.build();
    }

    // The two polarizers have one interchangeable core. Derive its offsets from the template
    // rather than storing or iterating a second copy of the machine.
    private void extractCore(StructureDefinition.Builder<T> builder, String[][] shape, Piece origin) {
        for (int c = 0; c < shape.length; c++) {
            for (int b = 0; b < shape[c].length; b++) {
                String row = shape[c][b];
                int a = row.indexOf('U');
                if (a < 0) continue;
                if (cores[0] != null || a != row.lastIndexOf('U'))
                    throw new IllegalStateException("Multiple polarizer cores");
                shape[c][b] = row.replace('U', ' ');
                for (int i = 0; i < 2; i++) {
                    String name = i == 0 ? "CoreUMV" : "CoreUXV";
                    cores[i] = new Piece(name, origin.a - a, origin.b - b, origin.c - c);
                    builder.addShape(name, new String[][] { { i == 0 ? "U" : "V" } });
                }
            }
        }
        if (cores[0] == null) throw new IllegalStateException("Missing polarizer core");
    }

    private static Piece controller(String name, String[][] shape) {
        for (int c = 0; c < shape.length; c++) {
            for (int b = 0; b < shape[c].length; b++) {
                int a = shape[c][b].indexOf('~');
                if (a >= 0) return new Piece(name, a, b, c);
            }
        }
        throw new IllegalStateException("Missing Black Sun controller in " + name);
    }

    private static List<Port> ports(Piece piece, String[][] shape) {
        List<Port> ports = new ArrayList<>();
        String[] face = shape[piece.c];
        for (int b = 0; b < face.length; b++) {
            for (int a = 0; a < face[b].length(); a++) {
                char symbol = face[b].charAt(a);
                if (symbol >= 'a' && symbol <= 'c') {
                    ports.add(new Port(a - piece.a, b - piece.b, texture(symbol)));
                }
            }
        }
        return ports;
    }

    static int controllerTexture() {
        return GTUtility.getCasingTextureIndex(SolarMachineBlockLoader.casing, SolarCasing.SOLARON_FLUX_YOKE.meta);
    }

    private static int texture(char symbol) {
        return switch (symbol) {
            case 'a' -> Casings.StellarEnergySiphonCasing.getTextureId();
            case 'b' -> Casings.FusionMachineCasingMKIV.getTextureId();
            case 'c' -> controllerTexture();
            default -> throw new IllegalArgumentException("Unknown Black Sun panel: " + symbol);
        };
    }

    private IStructureElement<T> solar(SolarCasing casing) {
        return block(SolarMachineBlockLoader.casing, casing.meta);
    }

    private IStructureElement<T> block(Block block, int meta) {
        return new Cell<>(block, meta, ofChain(ofBlock(block, meta)));
    }

    boolean accepts(IMetaTileEntity hatch) {
        if (hatch == null) return false;
        Class<?> type = hatch.getClass();
        return type == MTEHatchInput.class || type == MTEHatchOutput.class
            || type == MTEHatchInputDebug.class
            || type == MTEHatchInputBusDebug.class
            || type == MTEHatchEnergyDebug.class
            || (layout.acceptsSeedBus() && type == MTEHatchInputBus.class)
            || type == MTEHumongousInputHatch.class
            || type == MTEGiantOutputHatch.class
            || hatch instanceof MTEHatchMultiInput
            || hatch instanceof MTEHatchInputME
            || hatch instanceof MTEHatchOutputME;
    }

    private IStructureElement<T> hatch(char symbol, Block block, int meta) {
        // Probing a higher tier must never add hatches to a lower tier or subscribe to their networks.
        return new Cell<>(
            block,
            meta,
            buildHatchAdder(machineClass).anyOf(InputHatch, OutputHatch, InputBus, Energy)
                .adder((machine, base, texture) -> accepts(base.getMetaTileEntity()))
                .hatchItemFilterAnd(machine -> stack -> accepts(ItemMachines.getMetaTileEntity(stack)))
                .casingIndex(texture(symbol))
                .hint(1)
                .buildAndChain(block, meta));
    }

    /** StructureLib's standard creative placement overwrites blocks. Even replaceable blocks must survive upgrades. */
    private static final class Cell<T> implements IStructureElementChain<T> {

        private final Block block;
        private final int meta;
        private final IStructureElementChain<T> delegate;

        private Cell(Block block, int meta, IStructureElementChain<T> delegate) {
            this.block = block;
            this.meta = meta;
            this.delegate = delegate;
        }

        @Override
        public IStructureElement<T>[] fallbacks() {
            // BlockRenderer walks chains when discovering hatch dots and replacement options for NEI.
            return delegate.fallbacks();
        }

        @Override
        public boolean check(T machine, World world, int x, int y, int z) {
            if (world.getBlock(x, y, z) == block) return world.getBlockMetadata(x, y, z) == meta;
            return delegate.check(machine, world, x, y, z);
        }

        @Override
        public boolean couldBeValid(T machine, World world, int x, int y, int z, ItemStack trigger) {
            return check(machine, world, x, y, z);
        }

        @Override
        public boolean placeBlock(T machine, World world, int x, int y, int z, ItemStack trigger) {
            // ObserverWorld probes consecutive tiers on one shared preview grid, including the swappable core.
            if (!GregTechAPI.isDummyWorld(world)) {
                if (!world.blockExists(x, y, z)) return false;
                if (world.getBlock(x, y, z) != Blocks.air) return check(machine, world, x, y, z);
            }
            return world.setBlock(x, y, z, block, meta, 2);
        }

        @Override
        public PlaceResult survivalPlaceBlock(T machine, World world, int x, int y, int z, ItemStack trigger,
            AutoPlaceEnvironment env) {
            if (!world.blockExists(x, y, z)) return PlaceResult.REJECT;
            if (world.getBlock(x, y, z) != Blocks.air) {
                return check(machine, world, x, y, z) ? PlaceResult.SKIP : PlaceResult.REJECT;
            }
            return delegate.survivalPlaceBlock(machine, world, x, y, z, trigger, env);
        }

        @Override
        @Deprecated
        public PlaceResult survivalPlaceBlock(T machine, World world, int x, int y, int z, ItemStack trigger,
            IItemSource source, EntityPlayerMP actor, Consumer<IChatComponent> chatter) {
            return survivalPlaceBlock(
                machine,
                world,
                x,
                y,
                z,
                trigger,
                AutoPlaceEnvironment.fromLegacy(source, actor, chatter));
        }
    }
}
