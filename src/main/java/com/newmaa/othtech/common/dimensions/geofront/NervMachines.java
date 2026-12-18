package com.newmaa.othtech.common.dimensions.geofront;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.ChunkPosition;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.util.ForgeDirection;

import com.newmaa.othtech.common.dimensions.geofront.NervMachineSite.Kind;

import gregtech.api.GregTechAPI;
import gregtech.api.enums.MetaTileEntityIDs;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.metatileentity.BaseMetaTileEntity;
import gregtech.api.metatileentity.implementations.MTEBasicBatteryBuffer;
import gregtech.api.metatileentity.implementations.MTEBasicMachineWithRecipe;
import gregtech.api.recipe.RecipeMaps;
import tectech.thing.metaTileEntity.hatch.MTEHatchRack;

/** Only called on a newly constructed underground chunk, never on load or populate. */
public final class NervMachines {

    private static final int IV = 5;

    private NervMachines() {}

    public static void install(World world, Chunk chunk) {
        for (NervMachineSite site : NervMachineSite
            .inChunk(world.provider.dimensionId, chunk.xPosition, chunk.zPosition)) {
            install(world, chunk, site);
        }
    }

    private static void install(World world, Chunk chunk, NervMachineSite site) {
        int x = site.x & 15, y = site.y, z = site.z & 15;
        boolean rack = site.kind == Kind.RACK;
        if (chunk.getBlock(x, y, z) != (rack ? Blocks.iron_block : Blocks.stained_hardened_clay)
            || chunk.getBlockMetadata(x, y, z) != (rack ? 0 : NervMachineSite.PAD_META)
            || chunk.chunkTileEntityMap.containsKey(new ChunkPosition(x, y, z))) return;

        Block machine = GregTechAPI.sBlockMachines;
        short id = (short) machineId(site.kind);
        if (machine == null || id <= 0 || id >= GregTechAPI.METATILEENTITIES.length) return;
        IMetaTileEntity prototype = GregTechAPI.METATILEENTITIES[id];
        if (!matches(site.kind, prototype)) return;
        int meta = prototype.getTileEntityBaseType();
        if (!machine.hasTileEntity(meta) || !(machine.createTileEntity(world, meta) instanceof BaseMetaTileEntity tile))
            return;

        // Loading both facings avoids rotation callbacks and neighbour updates during generation.
        ForgeDirection facing = site.kind == Kind.BUFFER ? ForgeDirection.SOUTH : ForgeDirection.NORTH;
        NBTTagCompound tag = new NBTTagCompound();
        tag.setShort("mFacing", (short) facing.ordinal());
        if (rack) {
            tag.setFloat("eOverClock", 1.0F);
            tag.setFloat("eOverVolt", 1.0F);
        } else if (prototype instanceof MTEBasicMachineWithRecipe) {
            // Basic machines use mFacing for output. Missing keys would also clear these GT defaults.
            tag.setInteger("mMainFacing", ForgeDirection.SOUTH.ordinal());
            tag.setBoolean("mAllowInputFromOutputSide", true);
            tag.setBoolean("mDisableFilter", true);
            tag.setBoolean("mDisableMultiStack", true);
        }
        tile.setInitialValuesAsNBT(tag, id);
        IMetaTileEntity instance = tile.getMetaTileEntity();
        if (!matches(site.kind, instance) || tile.getFrontFacing() != facing
            || instance instanceof MTEBasicMachineWithRecipe basic && basic.mMainFacing != ForgeDirection.SOUTH) return;

        // The MAGI racks sit on chunk edges. Do not use World setters or read adjacent chunks.
        var section = chunk.getBlockStorageArray()[y >> 4];
        section.func_150818_a(x, y & 15, z, machine);
        section.setExtBlockMetadata(x, y & 15, z, meta);
        chunk.func_150812_a(x, y, z, tile);
        chunk.setChunkModified();
    }

    private static int machineId(Kind kind) {
        return switch (kind) {
            case RACK -> MetaTileEntityIDs.ComputerRack.ID;
            case HAMMER -> MetaTileEntityIDs.FORGE_HAMMER_IV.ID;
            case BENDER -> MetaTileEntityIDs.BENDING_MACHINE_IV.ID;
            case PRESS -> MetaTileEntityIDs.FORMING_PRESS_IV.ID;
            case CUTTER -> MetaTileEntityIDs.CUTTING_MACHINE_IV.ID;
            case LATHE -> MetaTileEntityIDs.LATHE_IV.ID;
            case EXTRUDER -> MetaTileEntityIDs.EXTRUDER_IV.ID;
            case COMPRESSOR -> MetaTileEntityIDs.COMPRESSOR_IV.ID;
            case ALLOY_SMELTER -> MetaTileEntityIDs.ALLOY_SMELTER_IV.ID;
            case WIREMILL -> MetaTileEntityIDs.WIREMILL_IV.ID;
            case ASSEMBLER -> MetaTileEntityIDs.ASSEMBLER_IV.ID;
            case ENGRAVER -> MetaTileEntityIDs.LASER_ENGRAVER_IV.ID;
            case CIRCUIT_ASSEMBLER -> MetaTileEntityIDs.CIRCUIT_ASSEMBLER_IV.ID;
            case POLARIZER -> MetaTileEntityIDs.POLARIZER_IV.ID;
            case ARC_FURNACE -> MetaTileEntityIDs.ARC_FURNACE_IV.ID;
            case MACERATOR -> MetaTileEntityIDs.MACERATOR_IV.ID;
            case CENTRIFUGE -> MetaTileEntityIDs.CENTRIFUGE_IV.ID;
            case MIXER -> MetaTileEntityIDs.MIXER_IV.ID;
            case CHEMICAL_BATH -> MetaTileEntityIDs.CHEMICAL_BATH_IV.ID;
            case REACTOR -> MetaTileEntityIDs.CHEMICAL_REACTOR_IV.ID;
            case ELECTROLYSER -> MetaTileEntityIDs.ELECTROLYSER_IV.ID;
            case DISTILLERY -> MetaTileEntityIDs.DISTILLERY_IV.ID;
            case FLUID_EXTRACTOR -> MetaTileEntityIDs.FLUID_EXTRACTOR_IV.ID;
            case SOLIDIFIER -> MetaTileEntityIDs.FLUID_SOLIDIFIER_IV.ID;
            case CANNER -> MetaTileEntityIDs.CANNER_IV.ID;
            case BUFFER -> MetaTileEntityIDs.BATTERY_BUFFER_1_BY_1_IV.ID;
        };
    }

    private static boolean matches(Kind kind, IMetaTileEntity machine) {
        if (kind == Kind.RACK) return machine instanceof MTEHatchRack rack && rack.getRealInventory().length == 4;
        if (kind == Kind.BUFFER) return machine instanceof MTEBasicBatteryBuffer buffer && buffer.mTier == IV
            && buffer.getRealInventory().length == 1;
        if (!(machine instanceof MTEBasicMachineWithRecipe basic) || basic.mTier != IV) return false;
        return basic.getRecipeMap() == switch (kind) {
            case HAMMER -> RecipeMaps.hammerRecipes;
            case BENDER -> RecipeMaps.benderRecipes;
            case PRESS -> RecipeMaps.formingPressRecipes;
            case CUTTER -> RecipeMaps.cutterRecipes;
            case LATHE -> RecipeMaps.latheRecipes;
            case EXTRUDER -> RecipeMaps.extruderRecipes;
            case COMPRESSOR -> RecipeMaps.compressorRecipes;
            case ALLOY_SMELTER -> RecipeMaps.alloySmelterRecipes;
            case WIREMILL -> RecipeMaps.wiremillRecipes;
            case ASSEMBLER -> RecipeMaps.assemblerRecipes;
            case ENGRAVER -> RecipeMaps.laserEngraverRecipes;
            case CIRCUIT_ASSEMBLER -> RecipeMaps.circuitAssemblerRecipes;
            case POLARIZER -> RecipeMaps.polarizerRecipes;
            case ARC_FURNACE -> RecipeMaps.arcFurnaceRecipes;
            case MACERATOR -> RecipeMaps.maceratorRecipes;
            case CENTRIFUGE -> RecipeMaps.centrifugeRecipes;
            case MIXER -> RecipeMaps.mixerRecipes;
            case CHEMICAL_BATH -> RecipeMaps.chemicalBathRecipes;
            case REACTOR -> RecipeMaps.chemicalReactorRecipes;
            case ELECTROLYSER -> RecipeMaps.electrolyzerRecipes;
            case DISTILLERY -> RecipeMaps.distilleryRecipes;
            case FLUID_EXTRACTOR -> RecipeMaps.fluidExtractionRecipes;
            case SOLIDIFIER -> RecipeMaps.fluidSolidifierRecipes;
            case CANNER -> RecipeMaps.cannerRecipes;
            case RACK, BUFFER -> throw new AssertionError(kind);
        };
    }
}
