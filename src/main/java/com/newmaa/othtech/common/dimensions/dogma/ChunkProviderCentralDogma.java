package com.newmaa.othtech.common.dimensions.dogma;

import java.util.Arrays;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.util.ForgeDirection;

import com.newmaa.othtech.common.dimensions.ChunkProviderUnderground;

import gregtech.api.GregTechAPI;
import gregtech.api.metatileentity.BaseMetaTileEntity;
import tectech.thing.metaTileEntity.hatch.MTEHatchRack;

final class ChunkProviderCentralDogma extends ChunkProviderUnderground {

    private static final short RACK = 15450;
    private static final int RACK_Y = 221;

    ChunkProviderCentralDogma(World world) {
        super(world);
    }

    @Override
    protected void generate(Block[] blocks, byte[] metadata, int x, int z) {
        Arrays.fill(blocks, Blocks.stone);
        for (int column = 0; column < blocks.length; column += 256) {
            blocks[column] = blocks[column + 255] = Blocks.bedrock;
        }
        CommandFloor.stamp(blocks, metadata, x, z);
        CentralDogmaPassage.hub(blocks, x, z);
        CentralDogmaPassage.stamp(blocks, metadata, x, z, true);
    }

    @Override
    public Chunk provideChunk(int x, int z) {
        Chunk chunk = super.provideChunk(x, z);
        // Rack centres are on the west edge of three chunks. Never query World for a neighbour.
        if (x < -15 || x > -13 || z != (x == -14 ? 7 : 6) || chunk.getBlock(0, RACK_Y, 4) != Blocks.iron_block)
            return chunk;
        Block machine = GregTechAPI.sBlockMachines;
        if (machine == null || !(GregTechAPI.METATILEENTITIES[RACK] instanceof MTEHatchRack rack)) return chunk;
        int meta = rack.getTileEntityBaseType();
        if (!(machine.createTileEntity(world, meta) instanceof BaseMetaTileEntity tile)) return chunk;
        // Use the NBT path to set both facings without issuing machine updates during generation.
        NBTTagCompound tag = new NBTTagCompound();
        tag.setShort("mFacing", (short) ForgeDirection.NORTH.ordinal());
        tag.setFloat("eOverClock", 1.0F);
        tag.setFloat("eOverVolt", 1.0F);
        tile.setInitialValuesAsNBT(tag, RACK);
        if (!(tile.getMetaTileEntity() instanceof MTEHatchRack)) return chunk;
        var section = chunk.getBlockStorageArray()[RACK_Y >> 4];
        section.func_150818_a(0, RACK_Y & 15, 4, machine);
        section.setExtBlockMetadata(0, RACK_Y & 15, 4, meta);
        chunk.func_150812_a(0, RACK_Y, 4, tile);
        chunk.setChunkModified();
        return chunk;
    }
}
