package com.newmaa.othtech.common.machine.machineclass.blacksun;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofChain;
import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.enums.HatchElement.InputBus;
import static gregtech.api.enums.HatchElement.InputHatch;
import static gregtech.api.enums.HatchElement.OutputHatch;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.ObjIntConsumer;
import java.util.function.Supplier;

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
import com.newmaa.othtech.common.blocks.solar.SolarCasing;
import com.newmaa.othtech.common.blocks.solar.SolarMachineBlockLoader;
import com.newmaa.othtech.common.machine.machineclass.OTHBlackSunMachineBase;
import com.newmaa.othtech.utils.ShapeLoader;

import bartworks.common.tileentities.tiered.MTEGiantOutputHatch;
import bartworks.common.tileentities.tiered.MTEHumongousInputHatch;
import gregtech.api.GregTechAPI;
import gregtech.api.casing.Casings;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.metatileentity.implementations.MTEHatchEnergyDebug;
import gregtech.api.metatileentity.implementations.MTEHatchInput;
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
    private final String[][] blueprints;
    private volatile IStructureDefinition<T> definition;
    private final Map<String, Piece> pieces = new HashMap<>();
    private final List<Port> panel = new ArrayList<>();

    public BlackSunStructure(Class<T> machineClass, Layout layout, String[]... blueprints) {
        this.machineClass = machineClass;
        this.layout = layout;
        this.blueprints = blueprints;
    }

    public BlackSunFrame<T> createFrame(OTHBlackSunMachineBase<T> machine) {
        return new BlackSunFrame<>(machineClass.cast(machine), this);
    }

    // NEI can initialize on a worker. Publish the definition only once every offset is available.
    public IStructureDefinition<T> definition(Supplier<IStructureDefinition<T>> factory) {
        if (definition == null) initialize(factory);
        return definition;
    }

    private synchronized void initialize(Supplier<IStructureDefinition<T>> factory) {
        if (definition != null) return;
        pieces.clear();
        panel.clear();
        IStructureDefinition<T> built = factory.get();
        for (String[] blueprint : blueprints) {
            for (String name : blueprint) {
                if (!pieces.containsKey(name)) throw new IllegalStateException("Missing piece: " + name);
            }
        }
        definition = built;
    }

    public String[][] load(String name) {
        String[][] shape = ShapeLoader.loadCompressed(DIRECTORY + name + ".shape.gz");
        Piece origin = controller(name, shape);
        pieces.put(name, origin);
        if (name.equals(blueprints[0][0])) panel.addAll(ports(origin, shape));
        return shape;
    }

    public void atBaseOffset(String name, int a, int b, int c) {
        Piece origin = basePiece();
        pieces.put(name, new Piece(name, origin.a - a, origin.b - b, origin.c - c));
    }

    Piece basePiece() {
        return pieces.get(blueprints[0][0]);
    }

    // A probe checks the final piece of its tier; locked lower tiers are checked separately.
    Piece upgradePiece(int tier) {
        String[] blueprint = blueprints[tier];
        return pieces.get(blueprint[blueprint.length - 1]);
    }

    int buildSteps(int selectedTier) {
        return blueprints[selectedTier].length;
    }

    Piece buildStep(int step, int selectedTier) {
        return pieces.get(blueprints[selectedTier][step]);
    }

    List<Port> panel() {
        return panel;
    }

    Layout layout() {
        return layout;
    }

    public int highestTier() {
        return blueprints.length - 1;
    }

    // Index each material under the first blueprint that actually contains it.
    void describeUpgrades(IStructureDefinition<T> shapes, ObjIntConsumer<ItemStack> upgrade) {
        Set<Cell<?>> seen = new HashSet<>();
        for (int i = 0; i <= highestTier(); i++) {
            for (IStructureElement<T> element : shapes.getStructureFor(upgradePiece(i).name)) {
                if (element instanceof Cell<?>cell && seen.add(cell) && i > 0) {
                    upgrade.accept(new ItemStack(cell.block, 1, cell.meta), i + 1);
                }
            }
        }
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

    public static int controllerTexture() {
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

    public IStructureElement<T> solar(SolarCasing casing) {
        return block(SolarMachineBlockLoader.casing, casing.meta);
    }

    public IStructureElement<T> block(Block block, int meta) {
        return new Cell<>(block, meta, ofChain(ofBlock(block, meta)));
    }

    public static boolean accepts(IMetaTileEntity hatch) {
        if (hatch == null) return false;
        Class<?> type = hatch.getClass();
        return type == MTEHatchInput.class || type == MTEHatchOutput.class
            || type == MTEHatchInputDebug.class
            || type == MTEHatchInputBusDebug.class
            || type == MTEHatchEnergyDebug.class
            || type == MTEHumongousInputHatch.class
            || type == MTEGiantOutputHatch.class
            || hatch instanceof MTEHatchMultiInput
            || hatch instanceof MTEHatchInputME
            || hatch instanceof MTEHatchOutputME;
    }

    public IStructureElement<T> hatch(char symbol, Block block, int meta) {
        // Probing a higher tier must never add hatches to a lower tier or subscribe to their networks.
        return new Cell<>(
            block,
            meta,
            buildHatchAdder(machineClass).anyOf(InputHatch, OutputHatch, InputBus, Energy)
                .adder((machine, base, texture) -> machine.acceptsHatch(base.getMetaTileEntity()))
                .hatchItemFilterAnd(machine -> stack -> machine.acceptsHatch(ItemMachines.getMetaTileEntity(stack)))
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
