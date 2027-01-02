package com.newmaa.othtech.common.machine.mint;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.enums.HatchElement.InputBus;
import static gregtech.api.enums.HatchElement.OutputBus;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;

import net.minecraft.init.Blocks;

import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;
import com.newmaa.othtech.common.machine.OTECounterfeitMint;
import com.newmaa.othtech.utils.ShapeLoader;

import gregtech.api.GregTechAPI;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.metatileentity.implementations.MTEHatchEnergy;
import gregtech.api.metatileentity.implementations.MTEHatchInputBus;
import gregtech.api.metatileentity.implementations.MTEHatchOutputBus;
import gregtech.api.util.GTUtility;
import gregtech.common.blocks.ItemMachines;
import gregtech.common.tileentities.machines.MTEHatchCraftingInputME;
import gtPlusPlus.xmod.gregtech.api.metatileentity.implementations.MTEHatchSteamBusOutput;

/** One complete bank, including the stairs, portico, interior and roof. Only the rear wall accepts hatches. */
public final class MintStructure {

    // GTStructure SOUTH: (x,y,z) -> (A,B,C) = (x,15-y,20-z). The vault controller replaces (10,5,14).
    public static final int HORIZONTAL = 10;
    public static final int VERTICAL = 10;
    public static final int DEPTH = 6;

    private MintStructure() {}

    public static int casingIndex() {
        return GTUtility.getCasingTextureIndex(GregTechAPI.sBlockCasings2, 2);
    }

    public static IStructureDefinition<OTECounterfeitMint> definition() {
        return Definition.INSTANCE;
    }

    private static final class Definition {

        private static final IStructureDefinition<OTECounterfeitMint> INSTANCE = StructureDefinition
            .<OTECounterfeitMint>builder()
            .addShape(
                "main",
                ShapeLoader
                    .loadCompressed("/assets/123technology/structures/ote/OTECounterfeitMint_shapeMain.shape.gz"))
            .addElement('A', ofBlock(Blocks.quartz_block, 0))
            .addElement('B', ofBlock(Blocks.quartz_block, 2))
            .addElement('C', ofBlock(Blocks.iron_block, 0))
            // Oak leaves have item damage 0 and the persistence bit set in the world.
            .addElement('D', ofBlock(Blocks.leaves, 0, Blocks.leaves, 4))
            .addElement('E', ofBlock(Blocks.glowstone, 0))
            .addElement('F', ofBlock(Blocks.planks, 5))
            .addElement('G', ofBlock(Blocks.wool, 14))
            .addElement(
                'H',
                buildHatchAdder(OTECounterfeitMint.class).atLeast(InputBus, OutputBus, Energy)
                    .adder(
                        (machine, tile, index) -> allowed(tile.getMetaTileEntity())
                            && machine.addToMachineList(tile, index))
                    .hatchItemFilterAnd(machine -> stack -> allowed(ItemMachines.getMetaTileEntity(stack)))
                    .casingIndex(casingIndex())
                    .hint(1)
                    .buildAndChain(GregTechAPI.sBlockStones, 3))
            .addElement('I', ofBlock(GregTechAPI.sBlockCasings2, 12))
            .addElement('J', ofBlock(GregTechAPI.sBlockCasings2, 13))
            .addElement('K', ofBlock(GregTechAPI.sBlockCasings2, 2))
            .addElement('L', ofBlock(GregTechAPI.sBlockCasings2, 3))
            .addElement('M', ofBlock(GregTechAPI.sBlockMetal2, 0))
            .addElement('N', ofBlock(GregTechAPI.sBlockCasings1, 10))
            .addElement('O', ofBlock(GregTechAPI.sBlockTintedGlass, 10))
            .addElement('P', ofBlock(GregTechAPI.sBlockTintedGlass, 11))
            .addElement('Q', ofBlock(GregTechAPI.sBlockMetal1, 15))
            .addElement('R', ofBlock(GregTechAPI.sBlockStones, 3))
            .addElement('S', ofBlock(GregTechAPI.sBlockStones, 6))
            .addElement('T', ofBlock(GregTechAPI.sBlockStones, 7))
            .addElement('U', ofBlock(GregTechAPI.sBlockStones, 11))
            .addElement('V', ofBlock(GregTechAPI.sBlockGranites, 3))
            .addElement('W', ofBlock(GregTechAPI.sBlockGranites, 11))
            .addElement('X', ofBlock(GregTechAPI.sBlockConcretes, 11))
            .addElement('Y', ofBlock(GregTechAPI.sBlockConcretes, 15))
            .build();
    }

    private static boolean allowed(IMetaTileEntity tile) {
        // Only ordinary buses and crafting buffers expose inputs owned by this operation. Exclude ME stocking buses.
        if (tile == null || tile instanceof MTEHatchSteamBusOutput) return false;
        return tile.getClass() == MTEHatchInputBus.class || tile instanceof MTEHatchCraftingInputME
            || tile instanceof MTEHatchOutputBus
            || tile.getClass() == MTEHatchEnergy.class;
    }
}
