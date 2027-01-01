package com.newmaa.othtech.common.machine.icecream;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.isAir;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlocksTiered;
import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.enums.HatchElement.InputBus;
import static gregtech.api.enums.HatchElement.OutputBus;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.ofFrame;

import java.util.Arrays;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;

import org.apache.commons.lang3.tuple.Pair;

import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.IStructureElement;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;
import com.newmaa.othtech.common.machine.OTEIceCreamMachine;
import com.newmaa.othtech.utils.ShapeLoader;

import cpw.mods.fml.common.registry.GameRegistry;
import gregtech.api.GregTechAPI;
import gregtech.api.enums.Materials;
import gregtech.api.enums.Mods;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.metatileentity.implementations.MTEHatchEnergy;
import gregtech.api.metatileentity.implementations.MTEHatchInputBus;
import gregtech.api.metatileentity.implementations.MTEHatchOutputBus;
import gregtech.api.util.GTUtility;
import gregtech.common.blocks.ItemMachines;

/**
 * The awning occupies the first depth slice. The six H positions beside the controller are for item buses.
 * The sole energy hatch (R) sits directly opposite the controller on the rear wall.
 */
public final class IceShopStructure {

    public static final String MAIN = "main";
    public static final int X = 3;
    public static final int Y = 3;
    public static final int Z = 1;

    private IceShopStructure() {}

    public static int casingIndex() {
        return GTUtility.getCasingTextureIndex(GregTechAPI.sBlockCasings1, 1);
    }

    public static IStructureDefinition<OTEIceCreamMachine> definition() {
        return Definition.INSTANCE;
    }

    private static final class Definition {

        // Resolve the palette only once, after the Chisel variants and GT blocks are registered.
        private static final Pair<Block, Integer> SPRUCE = trim("spruce_planks", 3, Blocks.planks, 1);
        private static final IStructureDefinition<OTEIceCreamMachine> INSTANCE = StructureDefinition
            .<OTEIceCreamMachine>builder()
            .addElement('-', isAir())
            .addShape(
                MAIN,
                ShapeLoader
                    .loadCompressed("/assets/123technology/structures/ote/OTEIceCreamMachine_shapeMain.shape.gz"))
            .addElement('A', decor(SPRUCE, trim("oak_planks", 3, Blocks.planks, 0)))
            .addElement('B', fixed(trim("oak_planks", 9, Blocks.planks, 0)))
            .addElement('C', ofBlock(Blocks.stonebrick, 0))
            .addElement('D', ofBlock(IceServiceCover.INSTANCE, 0))
            .addElement('E', ofBlock(GregTechAPI.sBlockCasings1, 1))
            .addElement('F', decor(trim("oak_planks", 5, Blocks.planks, 0), trim("oak_planks", 6, Blocks.planks, 2)))
            .addElement('G', decor(SPRUCE, trim("birch_planks", 3, Blocks.planks, 2)))
            .addElement(
                'H',
                buildHatchAdder(OTEIceCreamMachine.class).atLeast(InputBus, OutputBus)
                    .adder(
                        (machine, tile, index) -> itemBus(tile.getMetaTileEntity())
                            && machine.addToMachineList(tile, index))
                    .hatchItemFilterAnd(machine -> stack -> itemBus(ItemMachines.getMetaTileEntity(stack)))
                    .casingIndex(casingIndex())
                    .hint(1)
                    .buildAndChain(Blocks.stonebrick, 0))
            .addElement('I', decor(trim("glass", 6, Blocks.glass, 0), trim("glass", 5, Blocks.stained_glass, 6)))
            .addElement('J', decor(trim("sandstone", 8, Blocks.sandstone, 2), trim("marble", 5, Blocks.wool, 0)))
            .addElement('K', ofFrame(Materials.Iron))
            .addElement('L', fixed(trim("marble", 3, Blocks.stonebrick, 3)))
            .addElement(
                'M',
                decor(trim("sandstone", 12, Blocks.sandstone, 0), trim("birch_planks", 9, Blocks.planks, 2)))
            .addElement('N', ofBlock(Blocks.wool, 14))
            .addElement('O', ofBlock(Blocks.wool, 0))
            .addElement('P', decor(trim("spruce_planks", 9, Blocks.planks, 1), Pair.of(Blocks.wool, 6)))
            .addElement('Q', decor(trim("brickCustom", 1, Blocks.brick_block, 0), trim("marble", 13, Blocks.wool, 0)))
            .addElement(
                'R',
                buildHatchAdder(OTEIceCreamMachine.class).anyOf(Energy)
                    .adder(
                        (machine, tile, index) -> energyHatch(tile.getMetaTileEntity())
                            && machine.addToMachineList(tile, index))
                    .hatchItemFilterAnd(machine -> stack -> energyHatch(ItemMachines.getMetaTileEntity(stack)))
                    .casingIndex(casingIndex())
                    .hint(2)
                    .exclusive()
                    .build())
            .build();
    }

    private static boolean itemBus(IMetaTileEntity tile) {
        // Virtual inputs do not own the stacks that the shop debits. Ordinary output and ME output use GT's delivery.
        return tile != null && (tile.getClass() == MTEHatchInputBus.class || tile instanceof MTEHatchOutputBus);
    }

    private static boolean energyHatch(IMetaTileEntity tile) {
        return tile != null && tile.getClass() == MTEHatchEnergy.class;
    }

    private static Pair<Block, Integer> trim(String name, int meta, Block fallback, int fallbackMeta) {
        Block block = GameRegistry.findBlock(Mods.Chisel.ID, name);
        return block == null ? Pair.of(fallback, fallbackMeta) : Pair.of(block, meta);
    }

    private static IStructureElement<OTEIceCreamMachine> fixed(Pair<Block, Integer> block) {
        return ofBlock(block.getLeft(), block.getRight());
    }

    private static IStructureElement<OTEIceCreamMachine> decor(Pair<Block, Integer> cocoa,
        Pair<Block, Integer> sorbet) {
        // The same spruce trim maps to different counterparts in the floor and in the pillars.
        return ofBlocksTiered((block, meta) -> {
            if (block == cocoa.getLeft() && meta == cocoa.getRight()) return 1;
            if (block == sorbet.getLeft() && meta == sorbet.getRight()) return 2;
            return null;
        }, Arrays.asList(cocoa, sorbet), 0, (machine, tier) -> machine.decorTier = tier, machine -> machine.decorTier);
    }
}
